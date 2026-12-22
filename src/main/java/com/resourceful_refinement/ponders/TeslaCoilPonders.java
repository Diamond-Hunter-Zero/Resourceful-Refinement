package com.resourceful_refinement.ponders;

import com.resourceful_refinement.client.fx.lightning.LightningStyle;
import com.resourceful_refinement.content.tesla_coil.TeslaCoilBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import com.simibubi.create.foundation.ponder.element.BeltItemElement;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Tesla Coil scenes. Coil-to-coil arcs, entity damage and storm lightning are server logic, so arcs are drawn
 * with {@link PonderFx#showLightning} between the heads. Belt charging uses the coil's own charge-strike renderer,
 * driven by the synced charge NBT (the charge advances client-side from the pair's RPM).
 */
public class TeslaCoilPonders {

    /** A thick white-blue bolt for storm lightning; the coil styles are too thin for a sky strike. */
    private static final LightningStyle STORM = LightningStyle.builder()
            .layer(0.5F, 0x405A8CFF, 0.0F)
            .layer(0.16F, 0xA0B4D8FF, 0.0F)
            .layer(0.05F, 0xFFFFFFFF, 0.6F)
            .segmentLength(0.5F)
            .jaggedness(0.45F)
            .maxOffset(0.8F)
            .branchDensity(1.0F)
            .branchLength(1.2F)
            .maxBranchLength(2.5F)
            .maxBranchDepth(2)
            .restrikeInterval(0.6F)
            .flicker(0.6F)
            .endpointGlow(0.4F)
            .build();

    public static void teslaCoilScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tesla_coil", "Tesla Coils");

        scene.configureBasePlate(0, 0, 8);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos coilAPos = util.grid().at(6, 4, 1);                              // powered coil
        Selection coilASegment = util.select().position(coilAPos);
        Selection upperShaftSegment = util.select().position(6, 3, 1);
        Selection lowerShaftSegment = util.select().position(6, 2, 1);
        Selection ringShaftsSegment = util.select().fromTo(6, 2, 1, 6, 3, 1);
        Selection inputSegment = util.select().fromTo(6, 1, 0, 6, 1, 1);          // shaft + gearbox
        Selection coilATrain = coilASegment.add(ringShaftsSegment).add(inputSegment);

        BlockPos coilBPos = util.grid().at(1, 6, 5);                              // unpowered coil on a tuff post
        Selection coilBSegment = util.select().fromTo(1, 1, 5, 1, 6, 5);

        BlockPos platformPos = util.grid().at(3, 3, 3);                           // spruce slab on a fence and wall
        Selection platformSegment = util.select().fromTo(3, 1, 3, 3, 3, 3);

        Vec3 headA = TeslaCoilBlockEntity.headCentre(coilAPos, Direction.UP);
        Vec3 headB = TeslaCoilBlockEntity.headCentre(coilBPos, Direction.UP);
        Vec3 sheepPos = util.vector().of(3.5, 3.5, 3.5);                         // on the slab

        // The renderer draws a ring on each shaft below a coil whether or not the shaft is shown yet,
        // so the ring shafts start as air and are restored as they are revealed.
        scene.world().setBlocks(ringShaftsSegment, Blocks.AIR.defaultBlockState(), false);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(coilASegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.tesla_coil.text_1")
                .pointAt(headA);
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 2: Shafts and secondary coils ---
        scene.addKeyframe();
        scene.world().restoreBlocks(upperShaftSegment);
        scene.world().showSection(upperShaftSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().restoreBlocks(lowerShaftSegment);
        PonderUtils.revealForText(scene, lowerShaftSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.tesla_coil.text_2")
                .pointAt(util.vector().centerOf(6, 3, 1));
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Rotation and a second coil ---
        scene.addKeyframe();
        scene.world().showSection(inputSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().setKineticSpeed(coilATrain, 32);
        scene.idle(10);
        PonderUtils.revealForText(scene, coilBSegment);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.tesla_coil.text_3")
                .pointAt(headB);
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 4: First arc ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.tesla_coil.text_4")
                .pointAt(util.vector().centerOf(1, 4, 5));
        scene.idle(40);
        ElementLink<PonderFx.FxElement> arc = PonderFx.showLightning(scene, headA, util.vector().centerOf(1, 4, 5),
                LightningStyle.ELECTRIC, 11L, 2);
        scene.idle(TeslaCoilBlockEntity.ARC_DURATION);
        PonderFx.remove(scene, arc, 4);
        PonderUtils.idleAfterText(scene, 100 - 40 - TeslaCoilBlockEntity.ARC_DURATION);


        // --- Page 5: Faster rotation, faster strikes ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(coilATrain, 96);
        scene.effects().rotationSpeedIndicator(util.grid().at(6, 3, 1));
        scene.idle(10);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.tesla_coil.text_5")
                .independent();
        scene.idle(5);
        Vec3[] targets = {headB, util.vector().centerOf(1, 3, 5), util.vector().centerOf(1, 5, 5)};
        for (int i = 0; i < targets.length; i++) {
            ElementLink<PonderFx.FxElement> strike = PonderFx.showLightning(scene, headA, targets[i],
                    LightningStyle.ELECTRIC, 31L * (i + 2), 1);
            scene.idle(15);
            PonderFx.remove(scene, strike, 3);
            scene.idle(10);
        }
        PonderUtils.idleAfterText(scene, 80 - 5 - 75);


        // --- Page 6: Strikes harm entities ---
        scene.addKeyframe();
        scene.world().showSection(platformSegment, Direction.UP);
        scene.idle(10);
        ElementLink<EntityElement> sheep = PonderUtils.spawnFrozenMob(scene, PonderUtils.FrozenSheep::new, sheepPos, 180f, null);
        scene.idle(20);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.tesla_coil.text_6")
                .pointAt(sheepPos.add(0, 0.6, 0));
        scene.idle(20);

        // An arc to the far coil's lowest ring passes straight through the sheep
        ElementLink<PonderFx.FxElement> killArc = PonderFx.showLightning(scene, headA, util.vector().centerOf(1, 3, 5),
                LightningStyle.ELECTRIC, 97L, 1);
        scene.world().modifyEntity(sheep, entity -> {
            if (entity instanceof LivingEntity living) {
                living.hurtTime = 10;
                living.hurtDuration = 10;
            }
        });
        scene.idle(15);
        PonderFx.remove(scene, killArc, 3);
        for (int i = 1; i <= 10; i++) {                                           // frozen mobs never tick: tip it over by hand
            int deathTime = i * 2;
            scene.world().modifyEntity(sheep, entity -> {
                if (entity instanceof LivingEntity living)
                    living.deathTime = deathTime;
            });
            scene.idle(1);
        }
        ParticleEmitter poof = scene.effects().simpleParticleEmitter(ParticleTypes.POOF, new Vec3(0, 0.05, 0));
        scene.effects().emitParticles(sheepPos.add(0, 0.5, 0), poof, 8, 1);
        PonderUtils.discard(scene, sheep);
        ElementLink<EntityElement> mutton = scene.world().createItemEntity(sheepPos.add(0, 0.3, 0), new Vec3(0, 0.15, 0),
                new ItemStack(Items.MUTTON));
        PonderUtils.idleAfterText(scene, 90 - 20 - 15 - 10);


        // --- Page 7: Storm lightning ---
        scene.addKeyframe();
        ParticleEmitter rain = scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.FALLING_WATER, Vec3.ZERO);
        for (int x = 0; x < 8; x += 2)
            for (int z = 0; z < 8; z += 2)
                scene.effects().emitParticles(util.vector().of(x + 0.5, 8.5, z + 0.5), rain, 0.6f, 100);
        scene.idle(10);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.tesla_coil.text_7")
                .independent();
        scene.idle(40);
        Vec3 strikePoint = util.vector().topOf(platformPos);
        ElementLink<PonderFx.FxElement> bolt = PonderFx.showLightning(scene, strikePoint.add(0.6, 10, -0.4), strikePoint,
                STORM, 203L, 1);
        PonderUtils.discard(scene, mutton);
        ParticleEmitter flash = scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.1, 0));
        scene.effects().emitParticles(strikePoint, flash, 12, 2);
        scene.idle(12);
        PonderFx.remove(scene, bolt, 4);
        ParticleEmitter smoke = scene.effects().simpleParticleEmitter(ParticleTypes.LARGE_SMOKE, new Vec3(0, 0.04, 0));
        scene.effects().emitParticles(strikePoint, smoke, 1, 20);
        PonderUtils.idleAfterText(scene, 80 - 40 - 12);

        scene.markAsFinished();
    }


    public static void teslaCoilCraftingScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("tesla_coil_crafting", "Charging Materials with Tesla Coils");

        scene.configureBasePlate(0, 0, 6);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos westCoilPos = util.grid().at(1, 2, 2);                           // facing east, unpowered
        BlockPos eastCoilPos = util.grid().at(3, 2, 2);                           // facing west, takes the rotation
        Selection coilsSegment = util.select().fromTo(0, 1, 2, 0, 2, 2)           // wall + girder shaft behind each coil
                .add(util.select().position(westCoilPos))
                .add(util.select().position(eastCoilPos))
                .add(util.select().fromTo(4, 1, 2, 4, 4, 2));

        BlockPos beltStartPos = util.grid().at(2, 1, 0);
        Selection beltSegment = util.select().fromTo(2, 1, 0, 2, 1, 4);

        BlockPos cogPos = util.grid().at(5, 2, 2);
        BlockPos largeCogPos = util.grid().at(5, 3, 1);
        Selection cogSegment = util.select().position(cogPos).add(util.select().position(largeCogPos));
        Selection smallCogTrain = util.select().position(cogPos)
                .add(util.select().position(4, 2, 2))                             // girder-encased shaft
                .add(util.select().position(eastCoilPos));

        Vec3 betweenCoils = util.vector().centerOf(2, 2, 2);
        Vec3 heldItemPos = util.vector().of(2.5, 2.0, 2.5);                       // charge strikes sag onto this point

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(coilsSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.tesla_coil_crafting.text_1")
                .pointAt(betweenCoils);
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 2: Over a belt ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, beltSegment);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.tesla_coil_crafting.text_2")
                .pointAt(util.vector().topOf(2, 1, 2));
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 3: Rotation into one coil ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, cogSegment);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.tesla_coil_crafting.text_3")
                .pointAt(cogPos.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(util.select().position(largeCogPos), 32);
        scene.world().setKineticSpeed(smallCogTrain, -64);                       // large → small cog: ×2, reversed
        scene.effects().rotationSpeedIndicator(cogPos);
        PonderUtils.idleAfterText(scene, 70 - 20);


        // --- Page 4: Charging sand into glass ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(beltSegment, 24);                           // moves items south, under the coils
        ElementLink<BeltItemElement> sand = scene.world().createItemOnBelt(beltStartPos, Direction.DOWN, new ItemStack(Items.SAND));
        scene.idle(10);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.tesla_coil_crafting.text_4")
                .pointAt(betweenCoils);
        scene.idle(30);                                                           // 2 blocks at 24 RPM ≈ 40 ticks
        scene.world().stallBeltItem(sand, true);
        setCharging(scene, util, eastCoilPos, westCoilPos, heldItemPos, true);
        scene.idle(40);                                                           // one charge (20 ref. ticks) at half rate
        setCharging(scene, util, eastCoilPos, westCoilPos, heldItemPos, false);
        scene.world().changeBeltItemTo(sand, new ItemStack(Items.GLASS, 2));
        ParticleEmitter sparks = scene.effects().simpleParticleEmitter(ParticleTypes.ELECTRIC_SPARK, new Vec3(0, 0.1, 0));
        scene.effects().emitParticles(heldItemPos, sparks, 12, 1);
        scene.world().stallBeltItem(sand, false);
        PonderUtils.idleAfterText(scene, 140 - 30 - 40);

        scene.markAsFinished();
    }


    /**
     * Starts or clears a charge on {@code controllerPos} paired with {@code partnerPos}. These keys are synced state,
     * read on every NBT load; the coil's client tick then advances the charge at the pair's RPM.
     */
    private static void setCharging(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos controllerPos,
                                    BlockPos partnerPos, Vec3 target, boolean charging) {
        scene.world().modifyBlockEntityNBT(util.select().position(controllerPos), TeslaCoilBlockEntity.class, tag -> {
            if (charging) {
                tag.putFloat("ChargeProgress", 0f);
                tag.putInt("ChargeDuration", TeslaCoilBlockEntity.chargingDuration(1));
                tag.putLong("ChargePartner", partnerPos.asLong());
                CompoundTag vec = new CompoundTag();
                vec.putDouble("X", target.x);
                vec.putDouble("Y", target.y);
                vec.putDouble("Z", target.z);
                tag.put("ProcessingTarget", vec);
            } else {
                tag.putFloat("ChargeProgress", -1f);
                tag.remove("ChargePartner");
                tag.remove("ProcessingTarget");
            }
        });
    }
}
