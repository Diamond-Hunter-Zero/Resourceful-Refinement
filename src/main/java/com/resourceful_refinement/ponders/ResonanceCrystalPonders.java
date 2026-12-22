package com.resourceful_refinement.ponders;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;

/** Resonance Crystal scenes: natural crystals, and the artificial ones made in a Cyclotron Forge. */
public class ResonanceCrystalPonders {

    public static void resonanceCrystalScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resonance_crystal", "Resonance Crystals");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos crystalPos = util.grid().at(3, 1, 3);
        Selection crystalSegment = util.select().position(crystalPos);
        Selection surfaceSegment = util.select().fromTo(0, 1, 0, 6, 1, 6).substract(crystalSegment);  // grass, petals, rocks

        BlockPos emitterPos = util.grid().at(3, 2, 3);
        Selection emitterSegment = util.select().position(emitterPos);
        Selection largeCogTrain = util.select().position(3, 2, 4);
        Selection smallCogTrain = util.select().position(4, 3, 4);
        Selection kineticSegment = largeCogTrain.add(smallCogTrain);

        Object crystalHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(crystalSegment, Direction.UP);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.resonance_crystal.text_1")
                .pointAt(crystalPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Where they grow ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, surfaceSegment, Direction.UP);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.resonance_crystal.text_2")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Finding them ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.resonance_crystal.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 4: Use in place ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.RED, crystalHighlight, crystalSegment, 110);
        scene.idle(10);
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.resonance_crystal.text_4")
                .pointAt(crystalPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 5: Emitter on top ---
        scene.addKeyframe();
        scene.world().showSection(emitterSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, kineticSegment);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.resonance_crystal.text_5")
                .pointAt(emitterPos.getCenter());
        scene.idle(20);
        GlarePonders.spinEmitter(scene, util, emitterPos, largeCogTrain, smallCogTrain);
        PonderUtils.idleAfterText(scene, 130 - 20);

        scene.markAsFinished();
    }


    public static void artificialResonanceCrystalScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("artificial_resonance_crystal", "Artificial Resonance Crystals");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos crystalPos = util.grid().at(3, 2, 3);                            // on a terran crystal pedestal
        Selection crystalSegment = util.select().position(crystalPos);
        BlockPos emitterPos = util.grid().at(3, 3, 3);
        Selection emitterSegment = util.select().position(emitterPos);
        Selection surroundingsSegment = util.select().fromTo(0, 1, 0, 6, 3, 6)   // pedestal, growths, workshop
                .substract(crystalSegment)
                .substract(emitterSegment);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(surroundingsSegment, Direction.UP);
        scene.idle(20);

        scene.world().showSection(crystalSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Made in a Cyclotron Forge ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.artificial_resonance_crystal.text_1")
                .pointAt(crystalPos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 2: Overworld and Nether networks ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, emitterSegment);
        scene.world().setKineticSpeed(emitterSegment, 32);
        GlarePonders.setNbt(scene, util, emitterPos,
                com.resourceful_refinement.content.glare.emitter.GlareEmitterDishBlockEntity.class,
                tag -> tag.putBoolean("HasCrystal", true));

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.artificial_resonance_crystal.text_2")
                .pointAt(emitterPos.getCenter());
        PonderUtils.idleAfterText(scene, 130);


        // --- Page 3: Not in the End ---
        scene.addKeyframe();
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.artificial_resonance_crystal.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 80);


        // --- Page 4: Explosive ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.artificial_resonance_crystal.text_4")
                .pointAt(crystalPos.getCenter());
        scene.idle(25);
        ParticleEmitter blast = scene.effects().simpleParticleEmitter(ParticleTypes.EXPLOSION_EMITTER, util.vector().of(0, 0, 0));
        scene.effects().emitParticles(crystalPos.getCenter(), blast, 1, 1);
        scene.world().setKineticSpeed(emitterSegment, 0);
        scene.world().setBlocks(crystalSegment.copy().add(emitterSegment), Blocks.AIR.defaultBlockState(), true);
        PonderUtils.idleAfterText(scene, 70 - 25);

        scene.markAsFinished();
    }
}
