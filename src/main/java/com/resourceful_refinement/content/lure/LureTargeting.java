package com.resourceful_refinement.content.lure;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.Brain;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.MagmaCube;
import net.minecraft.world.entity.monster.Slime;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent.LivingTargetType;

/**
 * Points nearby hostile mobs at a lure. Lures look for mobs, rather than mobs being given a goal to look for lures, so
 * worlds without lures pay nothing and mobs from other mods work. Vanilla's target goals keep a target they're given, so
 * from there each mob attacks in its own way.
 */
final class LureTargeting {
    /** Mobs that lures never attract. */
    static final TagKey<EntityType<?>> IGNORES_LURES = TagKey.create(Registries.ENTITY_TYPE,
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "ignores_lures"));
    /** In blocks. Mobs with a shorter follow range must be within that instead. */
    static final double RANGE = 24;
    private static final long PIGLIN_ANGER_TICKS = 600;

    private LureTargeting() {}

    static void attract(ServerLevel level, LureEntity lure) {
        for (Mob mob : level.getEntitiesOfClass(Mob.class, lure.getBoundingBox().inflate(RANGE), LureTargeting::canBeLured)) {
            if (mob.getTarget() == lure) {
                hitOnContact(mob, lure);
            } else if (prefersLure(mob, lure)) {
                setTarget(mob, lure);
            }
        }
    }

    /** Hostile mobs, including neutral ones such as Endermen once something has angered them. */
    private static boolean canBeLured(Mob mob) {
        return mob instanceof Enemy && !mob.getType().is(IGNORES_LURES) && (!(mob instanceof NeutralMob neutral) || neutral.isAngry());
    }

    /** A lure wins over a target that is further away, unless that target attacked the mob within the last few seconds. */
    private static boolean prefersLure(Mob mob, LureEntity lure) {
        LivingEntity current = mob.getTarget();
        if (current != null && current.isAlive()) {
            if (current instanceof LureEntity || current == mob.getLastHurtByMob()
                    || mob.distanceToSqr(current) <= mob.distanceToSqr(lure)) return false;
        }
        double range = Math.min(RANGE, mob.getAttributeValue(Attributes.FOLLOW_RANGE));
        return TargetingConditions.forCombat().range(range).test(mob, lure);
    }

    private static void setTarget(Mob mob, LureEntity lure) {
        Brain<?> brain = mob.getBrain();
        if (!brain.checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.setTarget(lure);
            return;
        }
        // Piglins, Hoglins and Breezes keep their target in their brain, and setTarget does nothing for them
        if (CommonHooks.onLivingChangeTarget(mob, lure, LivingTargetType.BEHAVIOR_TARGET).isCanceled()) return;
        brain.eraseMemory(MemoryModuleType.CANT_REACH_WALK_TARGET_SINCE);
        brain.setMemory(MemoryModuleType.ATTACK_TARGET, lure);
        if (brain.checkMemory(MemoryModuleType.ANGRY_AT, MemoryStatus.REGISTERED)) {
            // Piglins drop any target they aren't angry at
            brain.setMemoryWithExpiry(MemoryModuleType.ANGRY_AT, lure.getUUID(), PIGLIN_ANGER_TICKS);
        }
    }

    /** Slimes have no attack of their own: vanilla only has them hurt players and Iron Golems on contact. */
    private static void hitOnContact(Mob mob, LureEntity lure) {
        if (mob instanceof Slime slime && (!slime.isTiny() || slime instanceof MagmaCube) && slime.isWithinMeleeAttackRange(lure)) {
            lure.hurt(lure.damageSources().mobAttack(slime), 1);
        }
    }
}
