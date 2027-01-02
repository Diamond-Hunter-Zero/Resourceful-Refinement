package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.lure.ExplosiveLureBlock;
import com.resourceful_refinement.content.lure.LureBlock;
import com.resourceful_refinement.content.lure.SignalLureBlock;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;


public class LurePonders {

    public static void lureScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("lures", "Using Lures");

        scene.configureBasePlate(0, 0, 5);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos explosivePos = util.grid().at(2, 1, 2);
        Selection explosiveSegment = util.select().position(explosivePos);
        Vec3 explosiveBladder = explosivePos.getCenter().add(0, 0.125, 0);

        BlockPos signalPos = util.grid().at(1, 1, 1);
        Selection signalSegment = util.select().position(signalPos);
        Vec3 signalBladder = signalPos.getCenter().add(0, 0.125, 0);

        Selection redstoneSegment = util.select().fromTo(1, 1, 2, 1, 1, 3);      // dust, then a lamp
        Selection circuitSegment = util.select().fromTo(1, 1, 1, 1, 1, 3);

        Vec3 zombieStart = new Vec3(2.5, 1, 4.5);
        Vec3 zombieReach = new Vec3(2.5, 1, 3.4);
        Vec3 skeletonPos = new Vec3(4.5, 1, 1.5);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        PonderUtils.revealForText(scene, explosiveSegment);


        // --- Page 1: Attracting mobs ---
        scene.addKeyframe();
        ElementLink<EntityElement> zombie = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenZombie::new, zombieStart, 180f, null);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.lures.text_1")
                .pointAt(explosiveBladder);
        scene.idle(30);
        PonderUtils.slideEntity(scene, zombie, zombieStart, zombieReach, 20);
        scene.idle(60);


        // --- Page 2: Explosive Lures ---
        // Shows every hit the server config asks for, faster if there are many, so the scene always matches the text.
        scene.addKeyframe();
        int hits = ExplosiveLureBlock.hitsToDetonate();
        int hitInterval = Mth.clamp(80 / hits, 1, 40);
        int hitDuration = (hits - 1) * hitInterval;
        scene.overlay().showText(Math.max(80, 40 + hitDuration))
                .text("resourceful_refinement.ponder.lures.text_2", hits)
                .pointAt(explosiveBladder);
        scene.idle(20);

        for (int hit = 1; hit < hits; hit++) {
            punch(scene, zombie);
            scene.effects().emitParticles(explosiveBladder.add(0, 0.4, 0),
                    scene.effects().simpleParticleEmitter(ParticleTypes.SMOKE, new Vec3(0, 0.03, 0)), 1, hitInterval);
            scene.idle(hitInterval);
        }
        punch(scene, zombie);
        scene.idle(3);

        scene.world().setBlock(explosivePos, Blocks.AIR.defaultBlockState(), false);
        scene.effects().emitParticles(explosiveBladder,
                scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION, Vec3.ZERO), 3, 1);
        PonderUtils.discard(scene, zombie);
        scene.idle(Math.max(17, 57 - hitDuration) + PonderUtils.READ_GAP);      // what is left of the text

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.lures.text_3")
                .pointAt(util.vector().topOf(explosivePos.below()));
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Signal Lures ---
        scene.addKeyframe();
        scene.world().showSection(signalSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(redstoneSegment, Direction.DOWN);
        scene.idle(10);
        ElementLink<EntityElement> skeleton = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenSkeleton::new, skeletonPos, 90f, mob -> {
            mob.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
            mob.setAggressive(true);
        });
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.lures.text_4")
                .pointAt(signalBladder);
        scene.idle(30);
        shootArrow(scene, skeletonPos.add(-0.6, 1.4, 0), signalBladder.add(0.35, 0, 0), 6);

        scene.world().modifyBlock(signalPos, s -> s.setValue(LureBlock.INFLATED, false), false);
        scene.world().toggleRedstonePower(circuitSegment);
        scene.effects().indicateRedstone(signalPos);
        scene.effects().emitParticles(signalBladder, scene.effects().simpleParticleEmitter(
                new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(ModItems.LURE_BLADDER.get())), Vec3.ZERO), 12, 1);
        scene.idle(SignalLureBlock.PULSE_TICKS);
        scene.world().toggleRedstonePower(circuitSegment);
        scene.idle(74);


        // --- Page 4: Resetting ---
        scene.addKeyframe();
        PonderUtils.discard(scene, skeleton);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.lures.text_5")
                .pointAt(util.vector().of(1.5, 1.2, 1.5));
        scene.idle(20);
        scene.overlay().showControls(signalPos.getCenter().add(0, 0.5, 0), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(ModItems.LURE_BLADDER.get()));
        scene.idle(15);
        scene.world().modifyBlock(signalPos, s -> s.setValue(LureBlock.INFLATED, true), false);
        scene.idle(65);


        scene.markAsFinished();
    }

    private static void punch(CreateSceneBuilder scene, ElementLink<EntityElement> mob) {
        scene.world().modifyEntity(mob, entity -> ((LivingEntity) entity).swing(InteractionHand.MAIN_HAND));
    }

    /** <b>Blocking</b> for {@code ticks}. Flies an arrow along the x axis, and discards it where it hits. */
    private static void shootArrow(CreateSceneBuilder scene, Vec3 from, Vec3 to, int ticks) {
        ElementLink<EntityElement> arrow = scene.world().createEntity(level -> {
            Arrow entity = new Arrow(EntityType.ARROW, level) {
                @Override public void tick() {}
            };
            Vec3 path = to.subtract(from);
            entity.setPos(from);
            entity.setYRot((float) (Mth.atan2(path.x, path.z) * Mth.RAD_TO_DEG));
            entity.setXRot((float) (Mth.atan2(path.y, path.horizontalDistance()) * Mth.RAD_TO_DEG));
            entity.yRotO = entity.getYRot();
            entity.xRotO = entity.getXRot();
            return entity;
        });
        for (int i = 1; i <= ticks; i++) {
            PonderUtils.moveEntity(scene, arrow, from.lerp(to, (double) i / ticks));
            scene.idle(1);
        }
        PonderUtils.discard(scene, arrow);
    }
}
