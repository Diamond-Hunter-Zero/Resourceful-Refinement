package com.resourceful_refinement.content.lure;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * The bladder of a {@link LureBlock}, as something mobs can target. It is invisible (the block draws the bladder), never
 * moves or saves, and has no health: hits are passed to the block, which decides what they do.
 */
public class LureEntity extends LivingEntity {
    /** The bottom of the bladder, in blocks above the bottom of the lure. */
    public static final double HEIGHT_ABOVE_BLOCK = 4 / 16.0;
    /** Ticks after a hit during which others are ignored, like vanilla's invulnerability after damage. */
    public static final int HIT_COOLDOWN = 10;
    private static final int ATTRACT_INTERVAL = 10;

    private long nextHitTime;

    public LureEntity(EntityType<? extends LureEntity> type, Level level) {
        super(type, level);
    }

    /** Skips living entity ticking entirely, as nothing here moves, breathes or burns. */
    @Override
    public void tick() {
        if (!(level() instanceof ServerLevel level)) return;
        if (!(level.getBlockEntity(blockPosition()) instanceof LureBlockEntity block) || !block.owns(this)) {
            discard();
        } else if ((tickCount + getId()) % ATTRACT_INTERVAL == 0) {
            LureTargeting.attract(level, this);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        // The amount doesn't matter, so that snowballs and eggs count
        boolean isHit = source.getEntity() != null || source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION);
        return isHit && takeHit(source);
    }

    /** Potions only hurt some targets, so a harmful splash counts as a hit. Witches would otherwise never pop a lure. */
    @Override
    public boolean addEffect(MobEffectInstance effect, @Nullable Entity source) {
        if (source != null && !(source instanceof AreaEffectCloud) && effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL) {
            takeHit(damageSources().indirectMagic(source, source));
        }
        return false;
    }

    private boolean takeHit(DamageSource source) {
        if (!(level() instanceof ServerLevel level) || isRemoved() || level.getGameTime() < nextHitTime) return false;
        BlockPos pos = blockPosition();
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof LureBlock block) || !state.getValue(LureBlock.INFLATED)) return false;
        nextHitTime = level.getGameTime() + HIT_COOLDOWN;
        block.onBladderHit(level, pos, state, this, source);
        return true;
    }

    /** Solid to walk into. The block's own shape leaves the bladder out. */
    @Override
    public boolean canBeCollidedWith() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(level().getBlockState(blockPosition()).getBlock());
    }

    @Override
    public Iterable<ItemStack> getArmorSlots() {
        return List.of();
    }

    @Override
    public ItemStack getItemBySlot(EquipmentSlot slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public void setItemSlot(EquipmentSlot slot, ItemStack stack) {}

    @Override
    public HumanoidArm getMainArm() {
        return HumanoidArm.RIGHT;
    }
}
