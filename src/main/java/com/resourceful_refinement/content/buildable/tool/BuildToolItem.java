package com.resourceful_refinement.content.buildable.tool;

import net.minecraft.network.chat.Component;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Welds buildable frames while the use button is held. Choosing and placing buildables happens on the client, in
 * {@link com.resourceful_refinement.content.buildable.client.BuildToolClientHandler}.
 */
public class BuildToolItem extends Item {
    /** The frame a player is welding. Looking at anything else starts a new session. */
    private static final class WeldSession {
        private final BlockPos core;
        private int ticks;
        private boolean refused;

        private WeldSession(BlockPos core) {
            this.core = core;
        }
    }

    /** The goggle tooltip of a controller that isn't part of a machine. */
    public static final Component UNASSEMBLED = Component.literal("     ").append(Component.translatable("buildable.resourceful_refinement.unassembled").withStyle(ChatFormatting.GRAY));

    /** Server thread only. */
    private static final Map<Player, WeldSession> SESSIONS = new WeakHashMap<>();

    public BuildToolItem(Properties properties) {
        super(properties);
    }

    /** What clicking a controller does when it isn't part of a machine. An empty hand gets a hint, anything else works as usual. */
    public static InteractionResult suggest(Level level, Player player, BuildableDefinition buildable) {
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) player.displayClientMessage(Component.translatable("buildable.resourceful_refinement.hint", ModItems.BUILD_TOOL.get().getDescription(), buildable.displayName()), true);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown() || context.getHand() != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!(context.getLevel().getBlockState(context.getClickedPos()).getBlock() instanceof BuildableFrameBlock)) return InteractionResult.PASS;
        if (!context.getLevel().isClientSide) SESSIONS.remove(player);
        player.startUsingItem(context.getHand());
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 72000;
    }

    /** Held out in both hands and pointed at the frame while welding. */
    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    /**
     * Keeps running after a frame is completed, and does nothing until the player looks at another one. If it stopped,
     * the button still being held would count as a new click on the finished machine and open its screen.
     */
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!(level instanceof ServerLevel server) || !(entity instanceof Player player)) return;
        BlockHitResult hit = player.pick(player.blockInteractionRange(), 1, false) instanceof BlockHitResult block
                && block.getType() == HitResult.Type.BLOCK ? block : null;
        BuildableFrameCoreBlockEntity core = hit == null ? null : BuildableFrameBlock.findCore(level, hit.getBlockPos());
        if (core == null || !level.mayInteract(player, hit.getBlockPos()) || !player.mayUseItemAt(hit.getBlockPos(), hit.getDirection(), stack)) {
            SESSIONS.remove(player);
            return;
        }

        WeldSession session = SESSIONS.get(player);
        if (session == null || !session.core.equals(core.getBlockPos())) {
            session = new WeldSession(core.getBlockPos());
            SESSIONS.put(player, session);
        }
        if (++session.ticks < ServerConfig.BUILDABLE_WELD_INTERVAL.get()) return;
        session.ticks = 0;
        BuildableWelding.Result result = BuildableWelding.weld(core, player);
        showResult(server, player, core, hit.getLocation(), result, session);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (entity instanceof Player player && !level.isClientSide) SESSIONS.remove(player);
    }

    private static void showResult(ServerLevel level, Player player, BuildableFrameCoreBlockEntity core, Vec3 at, BuildableWelding.Result result, WeldSession session) {
        switch (result) {
            case ADDED -> {
                float progress = core.instance().ledger().progress(core.instance().requirements(level.getRecipeManager()));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 6, 0.05, 0.05, 0.05, 0.4);
                play(level, at, SoundEvents.COPPER_PLACE, 0.7f + 0.8f * progress);
                session.refused = false;
            }
            case COMPLETED -> {
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, at.x, at.y, at.z, 40, 0.5, 0.5, 0.5, 1);
                play(level, at, SoundEvents.ANVIL_USE, 1.2f);
            }
            case NOTHING_TO_ADD, SITE_NOT_MET, LOCKED, UNAVAILABLE -> {
                if (session.refused) return;
                session.refused = true;
                play(level, at, SoundEvents.DISPENSER_FAIL, 0.8f);
                if (result == BuildableWelding.Result.SITE_NOT_MET) {
                    player.displayClientMessage(core.context().definition().site().requirement().copy().withStyle(ChatFormatting.RED), true);
                } else if (result == BuildableWelding.Result.LOCKED) {
                    BuildToolPlacement.lockedReason(player, core.context().definition())
                            .ifPresent(reason -> player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true));
                }
            }
        }
    }

    private static void play(ServerLevel level, Vec3 at, SoundEvent sound, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.BLOCKS, 0.6f, pitch);
    }
}
