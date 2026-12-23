package com.resourceful_refinement.client.gui.toolbar;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ClientConfig;
import com.simibubi.create.AllKeys;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.equipment.toolbox.RadialToolboxMenu;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * Shows whichever {@link HudToolbar} is wanted, and handles its input: holding Create's schematic focus key opens the
 * description, and scrolling then changes tool. What a tool does is up to whoever registered it.
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
public final class HudToolbars {
    private static final double FOCUS_MILLIS = 160;

    private static final List<Supplier<@Nullable HudToolbar<?>>> SOURCES = new CopyOnWriteArrayList<>();
    /** From 0 to 1. Kept when one toolbar replaces another, so the box doesn't close and open again. */
    private static double focus;
    private static double lastDraw;
    /** Counts down after the focus key was used. */
    private static int ticksWithoutToolbox;

    private HudToolbars() {}

    /** @param source gives the toolbar to show, or null when there is nothing to control. The first one wins. */
    public static void register(Supplier<@Nullable HudToolbar<?>> source) {
        SOURCES.add(source);
    }

    private static @Nullable HudToolbar<?> active() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.level == null) return null;
        for (Supplier<@Nullable HudToolbar<?>> source : SOURCES) {
            HudToolbar<?> toolbar = source.get();
            if (toolbar != null) return toolbar;
        }
        return null;
    }

    private static boolean isFocusKeyHeld() {
        return Minecraft.getInstance().screen == null && AllKeys.TOOL_MENU.isPressed();
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    /** Runs before other uses of scrolling, because the focus key is only held for this. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    static void onScroll(InputEvent.MouseScrollingEvent event) {
        HudToolbar<?> toolbar = event.getScrollDeltaY() == 0 || !isFocusKeyHeld() ? null : active();
        if (toolbar == null) return;
        event.setCanceled(true);
        if (toolbar.tools().size() == 1) return;
        toolbar.cycle((int) Math.signum(event.getScrollDeltaY()));
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(AllSoundEvents.SCROLL_VALUE.getMainEvent(), 1, 0.3f));
    }

    /**
     * By default Create opens its toolbox menu with the same key. It does so on any event from that key, even letting go,
     * and only a moment later.
     */
    @SubscribeEvent
    static void onKey(InputEvent.Key event) {
        if (AllKeys.TOOL_MENU.doesModifierAndCodeMatch(event.getKey())) ticksWithoutToolbox = 2;
    }

    @SubscribeEvent
    static void onScreenOpening(ScreenEvent.Opening event) {
        if (event.getNewScreen() instanceof RadialToolboxMenu && ticksWithoutToolbox > 0 && active() != null) event.setCanceled(true);
    }

    @SubscribeEvent
    static void onTick(ClientTickEvent.Post event) {
        if (ticksWithoutToolbox > 0) ticksWithoutToolbox--;
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------
    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        HudToolbar<?> toolbar = active();
        double now = Util.getNanos() / 1e6;
        double step = (now - lastDraw) / FOCUS_MILLIS;
        lastDraw = now;
        boolean focused = toolbar != null && isFocusKeyHeld();
        focus = toolbar == null ? 0 : Mth.clamp(focus + (focused ? step : -step), 0, 1);
        if (toolbar == null || Minecraft.getInstance().options.hideGui) return;
        float eased = (float) (1 - Math.pow(1 - focus, 3));
        ToolbarRenderer.draw(graphics, Minecraft.getInstance().font, toolbar, focused, eased, ClientConfig.REDUCED_MOTION.get() ? (focused ? 1 : 0) : eased);
    }

    @EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Layer {
        private Layer() {}

        /** Above the health and experience bars, which the description box covers. */
        @SubscribeEvent
        static void register(RegisterGuiLayersEvent event) {
            event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "toolbar"), HudToolbars::draw);
        }
    }
}
