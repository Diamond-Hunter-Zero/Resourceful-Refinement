package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.radial.RadialMenuScreen;
import com.resourceful_refinement.client.gui.radial.RadialMenus;
import com.resourceful_refinement.client.gui.toolbar.HudToolbar;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement.Problem;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.resourceful_refinement.network.PlaceBuildableFramePayload;
import com.simibubi.create.AllKeys;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Turns input into actions while the Build Tool is held: choosing a buildable, aiming its preview, adjusting it and
 * placing it. Welding isn't handled here, because it is ordinary item use.
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
public final class BuildToolClientHandler {
    private static final long REFUSAL_MILLIS = 2000;

    /** Kept while the player holds something else. */
    private static @Nullable BuildPreviewSession session;
    private static @Nullable HudToolbar<?> toolbar;
    private static @Nullable ResourceKey<Level> sessionLevel;
    /** The game repeats a held use button as if it were clicked. Only the first click counts. */
    private static boolean clickHandled;
    private static @Nullable Component refusal;
    private static long refusedAt;

    private BuildToolClientHandler() {}

    /** The preview, or null if there is none or the player isn't holding the tool. */
    static @Nullable BuildPreviewSession activeSession() {
        return session != null && isHoldingTool() ? session : null;
    }

    static @Nullable HudToolbar<?> activeToolbar() {
        return activeSession() == null || isMenuOpen() ? null : toolbar;
    }

    static boolean isHoldingTool() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && BuildToolPlacement.isHoldingTool(player);
    }

    /** Why the last action was refused, for a short time afterwards. */
    static @Nullable Component recentRefusal() {
        return Util.getMillis() - refusedAt < REFUSAL_MILLIS ? refusal : null;
    }

    /** The side of the preview that the selected tool would act on. */
    static @Nullable Direction faceLookedAt() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (session == null || player == null) return null;
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
        double reach = ServerConfig.BUILDABLE_PLACEMENT_REACH.get();
        return session.mode() == BuildPreviewSession.Mode.RESIZE ? session.resizedFaceLookedAt(eye, look, reach) : session.faceLookedAt(eye, look, reach);
    }

    // -------------------------------------------------------------------------
    // Session
    // -------------------------------------------------------------------------
    private static void start(BuildableDefinition definition) {
        session = new BuildPreviewSession(definition);
        toolbar = BuildToolbars.position(session, definition);
        sessionLevel = Minecraft.getInstance().level.dimension();
        refusal = null;
        updateSession();
    }

    private static void updateSession() {
        Minecraft minecraft = Minecraft.getInstance();
        HitResult hit = minecraft.player.pick(ServerConfig.BUILDABLE_PLACEMENT_REACH.get(), 1, false);
        session.update(minecraft.level, hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block : null, minecraft.player.getDirection());
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!minecraft.options.keyUse.isDown()) clickHandled = false;
        if (minecraft.level == null || minecraft.player == null) return;
        if (session != null && minecraft.level.dimension() != sessionLevel) session = null;
        if (activeSession() == null) return;
        updateSession();
        BuildPreviewRenderer.updateOutlines(session, faceLookedAt());
    }

    @SubscribeEvent
    static void onDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        session = null;
    }

    @SubscribeEvent
    static void onRenderLevel(RenderLevelStageEvent event) {
        BuildPreviewRenderer.render(event, activeSession());
    }

    // -------------------------------------------------------------------------
    // Use button
    // -------------------------------------------------------------------------
    /** Cancelling this for the main hand also stops the off hand, and stops a chest behind the menu from opening. */
    @SubscribeEvent
    static void onUse(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) return;
        if (!clickHandled && opensResizePanel() && FrameResizeScreen.open(FrameGoggleOverlay.targetedFrame())) {
            event.setCanceled(true);
            event.setSwingHand(false);
            clickHandled = true;
            return;
        }
        if (!isHoldingTool()) return;
        if (!clickHandled && (session == null ? isLookingAtFrame() : !session.mode().usesClick())) return;
        event.setCanceled(true);
        event.setSwingHand(false);
        if (clickHandled) return;
        clickHandled = true;

        Minecraft minecraft = Minecraft.getInstance();
        if (session == null) BuildMenus.choose(BuildToolClientHandler::start).ifPresent(menu -> RadialMenus.openHeld(menu, minecraft.options.keyUse));
        else switch (session.mode()) {
            case POSITION -> {
                if (session.isPinned()) unpin();
                else pin();
            }
            case BUILD -> confirm();
            case CANCEL -> cancel();
        }
    }

    /** An empty hand, or sneaking with the tool, unless the selected tool wants the click itself. */
    private static boolean opensResizePanel() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !player.mayBuild()) return false;
        if (player.getMainHandItem().isEmpty()) return true;
        return isHoldingTool() && player.isShiftKeyDown() && (session == null || !session.mode().usesClick());
    }

    private static boolean isLookingAtFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && minecraft.level.getBlockState(hit.getBlockPos()).getBlock() instanceof BuildableFrameBlock;
    }

    private static void confirm() {
        updateSession();
        Optional<Problem> problem = session.problem();
        Optional<Component> lock = BuildToolPlacement.lockedReason(Minecraft.getInstance().player, session.placement().definition());
        if (lock.isPresent()) refuse(lock.get());
        else if (problem.isPresent()) refuse(problem.get().reason());
        else if (!BuildToolPlacement.isInReach(Minecraft.getInstance().player, session.placement())) refuse(Problem.message("too_far"));
        else {
            PacketDistributor.sendToServer(new PlaceBuildableFramePayload(session.placement()));
            session = null;
        }
    }

    private static void pin() {
        if (!session.pin()) {
            refuse(Problem.message("no_target"));
            return;
        }
        toolbar = BuildToolbars.adjust(session);
        accept(AllSoundEvents.CONTROLLER_CLICK, 0.5f, 1);
    }

    private static void unpin() {
        toolbar = BuildToolbars.position(session, session.placement().definition());
        session.unpin();
        accept(AllSoundEvents.CONTROLLER_CLICK, 0.5f, 0.8f);
    }

    private static void cancel() {
        session = null;
        accept(AllSoundEvents.CONTROLLER_CLICK, 0.5f, 0.7f);
    }

    // -------------------------------------------------------------------------
    // Adjusting
    // -------------------------------------------------------------------------
    @SubscribeEvent
    static void onScroll(InputEvent.MouseScrollingEvent event) {
        if (event.getScrollDeltaY() == 0 || activeSession() == null || !AllKeys.ctrlDown()) return;
        event.setCanceled(true);
        scroll((int) Math.signum(event.getScrollDeltaY()));
    }

    static void scroll(int steps) {
        Level level = Minecraft.getInstance().level;
        BuildPreviewSession.Mode mode = session.mode();
        Optional<Problem> problem;
        if (mode == BuildPreviewSession.Mode.MOVE) {
            // Scrolling up pushes the preview away, as with Create's schematics
            Direction face = faceLookedAt();
            if (face == null) return;
            problem = session.move(level, steps > 0 ? face.getOpposite() : face);
        } else if (mode == BuildPreviewSession.Mode.RESIZE) {
            Direction face = faceLookedAt();
            if (session.resizableAxis(face).isEmpty()) return;
            problem = session.resize(level, face, BuildPreviewSession.stepsAway(face, Minecraft.getInstance().player.getLookAngle(), steps));
        } else if (mode == BuildPreviewSession.Mode.ROTATE || mode == BuildPreviewSession.Mode.POSITION && !session.isPinned()) {
            problem = session.rotate(level, steps);
        } else return;
        if (problem.isPresent()) refuse(problem.get().reason());
        else accept(AllSoundEvents.SCROLL_VALUE, 0.3f, steps > 0 ? 1.1f : 0.9f);
    }

    // -------------------------------------------------------------------------
    // Feedback
    // -------------------------------------------------------------------------
    /** An action that worked also clears the reason the last one didn't. */
    private static void accept(AllSoundEvents.SoundEntry sound, float volume, float pitch) {
        refusal = null;
        play(sound, volume, pitch);
    }

    private static void refuse(Component reason) {
        refusal = reason;
        refusedAt = Util.getMillis();
        BuildPreviewRenderer.shake();
        play(AllSoundEvents.DENY, 0.4f, 1);
    }

    private static void play(AllSoundEvents.SoundEntry sound, float volume, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.getMainEvent(), pitch, volume));
    }

    /** Whether overlays should give way to one of the Build Tool's screens. */
    static boolean isMenuOpen() {
        return Minecraft.getInstance().screen instanceof RadialMenuScreen || Minecraft.getInstance().screen instanceof FrameResizeScreen;
    }
}
