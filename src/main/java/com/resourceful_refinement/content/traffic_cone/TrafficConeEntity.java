package com.resourceful_refinement.content.traffic_cone;

import com.resourceful_refinement.registry.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * A cone that can be shoved, knocked around and stacked, like one of Create's packages. Unlike a package it survives
 * weak hits, and resists some of their knockback. Being a {@link LivingEntity} gives it physics, and lets it ride
 * belts, boats and minecarts.
 */
public class TrafficConeEntity extends LivingEntity {
    private static final double MAX_HEALTH = 4;
    private static final double KNOCKBACK_RESISTANCE = 0.5;
    /** Ticks to recover one point of health, so that occasional knocks never add up to breaking it. */
    private static final int HEAL_INTERVAL = 40;
    /** How far a cone can sink into the one below it and still rest on top. */
    private static final double STACKING_TOLERANCE = 0.025;

    public TrafficConeEntity(EntityType<? extends TrafficConeEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return LivingEntity.createLivingAttributes()
                .add(Attributes.MAX_HEALTH, MAX_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE)
                .add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, KNOCKBACK_RESISTANCE);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && tickCount % HEAL_INTERVAL == 0) heal(1);
    }

    private ItemStack asItem() {
        ItemStack stack = new ItemStack(ModItems.TRAFFIC_CONE.get());
        stack.set(DataComponents.CUSTOM_NAME, getCustomName());
        return stack;
    }

    /** Picked up with an empty hand, or onto a stack of cones. */
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        ItemStack cone = asItem();
        boolean stacks = ItemStack.isSameItemSameComponents(held, cone) && held.getCount() < held.getMaxStackSize();
        if (isRemoved() || !held.isEmpty() && !stacks) return super.interact(player, hand);
        if (!level().isClientSide) {
            player.setItemInHand(hand, cone.copyWithCount(held.getCount() + 1));
            level().playSound(null, this, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2f, 0.75f + random.nextFloat());
            discard();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    /** Hits, explosions and fire hurt it. Falling, drowning, cramming and the like don't. */
    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        boolean harmful = source.getEntity() != null || source.getDirectEntity() != null || source.is(DamageTypeTags.IS_EXPLOSION)
                || source.is(DamageTypeTags.IS_FIRE) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY);
        return !harmful || super.isInvulnerableTo(source);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Player player && !player.mayBuild()) return false;
        return super.hurt(source, amount);
    }

    /** Pops straight into an item, without the falling over that other living entities do. */
    @Override
    public void die(DamageSource source) {
        if (isRemoved() || !(level() instanceof ServerLevel level)) return;
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, asItem()), getX(), getY(0.5), getZ(), 12, 0.15, 0.2, 0.15, 0.05);
        if (!source.isCreativePlayer()) spawnAtLocation(asItem());
        remove(RemovalReason.KILLED);
    }

    @Override
    public boolean canCollideWith(Entity other) {
        return other instanceof TrafficConeEntity && other.getBoundingBox().maxY < getBoundingBox().minY + STACKING_TOLERANCE
                || super.canCollideWith(other);
    }

    /** Others can shove the cone, but it never shoves them. */
    @Override
    protected void doPush(Entity entity) {}

    /** Hides it from the Wither, which otherwise targets anything living. Players can still hit it. */
    @Override
    public boolean attackable() {
        return false;
    }

    @Override
    public boolean isAffectedByPotions() {
        return false;
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        return false;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.CANDLE_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.CANDLE_BREAK;
    }

    @Override
    public Fallsounds getFallSounds() {
        return new Fallsounds(SoundEvents.CANDLE_FALL, SoundEvents.CANDLE_FALL);
    }

    @Override
    public ItemStack getPickResult() {
        return asItem();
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
