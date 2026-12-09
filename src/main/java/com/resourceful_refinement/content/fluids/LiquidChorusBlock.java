package com.resourceful_refinement.content.fluids;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;

/**
 * Living entities that stay submerged in Liquid Chorus for {@link #TELEPORT_DELAY_TICKS} are randomly
 * teleported, exactly as if they had eaten a chorus fruit.
 */
public class LiquidChorusBlock extends LiquidBlock {

    /** Continuous ticks an entity must spend in the fluid before teleporting (3 seconds). */
    public static final int TELEPORT_DELAY_TICKS = 60;

    private static final String TAG_TICKS = "resourceful_refinement:chorus_ticks";
    private static final String TAG_LAST_TICK = "resourceful_refinement:chorus_last_tick";

    public LiquidChorusBlock(FlowingFluid fluid, Properties properties) {
        super(fluid, properties);
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        super.entityInside(state, level, pos, entity);
        if (!(level instanceof ServerLevel serverLevel) || !(entity instanceof LivingEntity living)) return;
        if (!living.isAlive() || !PlasmaFluidBlock.isInsideFluid(level, pos, entity)) return;

        // entityInside fires once per overlapping fluid block, so count each game tick only once,
        // and restart the count if the entity left the fluid for any tick in between.
        CompoundTag data = living.getPersistentData();
        long now = level.getGameTime();
        long last = data.getLong(TAG_LAST_TICK);
        if (last == now) return;

        int ticks = (last == now - 1) ? data.getInt(TAG_TICKS) + 1 : 1;
        data.putLong(TAG_LAST_TICK, now);

        if (ticks >= TELEPORT_DELAY_TICKS) {
            data.putInt(TAG_TICKS, 0);
            chorusTeleport(serverLevel, living);
        } else {
            data.putInt(TAG_TICKS, ticks);
        }
    }

    /** Mirrors {@code ChorusFruitItem#finishUsingItem}'s teleport, without eating or the item cooldown. */
    private static void chorusTeleport(ServerLevel level, LivingEntity entity) {
        for (int i = 0; i < 16; i++) {
            double x = entity.getX() + (entity.getRandom().nextDouble() - 0.5D) * 16.0D;
            double y = Mth.clamp(
                    entity.getY() + (double) (entity.getRandom().nextInt(16) - 8),
                    level.getMinBuildHeight(),
                    level.getMinBuildHeight() + level.getLogicalHeight() - 1);
            double z = entity.getZ() + (entity.getRandom().nextDouble() - 0.5D) * 16.0D;

            if (entity.isPassenger()) {
                entity.stopRiding();
            }

            Vec3 from = entity.position();
            EntityTeleportEvent.ChorusFruit event = EventHooks.onChorusFruitTeleport(entity, x, y, z);
            if (event.isCanceled()) return;

            if (entity.randomTeleport(event.getTargetX(), event.getTargetY(), event.getTargetZ(), true)) {
                level.gameEvent(GameEvent.TELEPORT, from, GameEvent.Context.of(entity));
                SoundEvent sound = entity instanceof Fox ? SoundEvents.FOX_TELEPORT : SoundEvents.CHORUS_FRUIT_TELEPORT;
                SoundSource source = entity instanceof Fox ? SoundSource.NEUTRAL : SoundSource.PLAYERS;
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(), sound, source);
                entity.resetFallDistance();
                return;
            }
        }
    }
}
