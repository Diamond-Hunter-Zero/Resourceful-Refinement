package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity;
import com.resourceful_refinement.content.drill_pylon.DrillPylonKineticProxyBlock;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.phys.Vec3;

/**
 * Drill Pylon scenes. Assembly and drilling are server logic, so the assembled pylon is staged by swapping the
 * raw blocks for invisible proxies and flagging the head {@code Assembled}; its renderer then draws the whole
 * structure. Drilling is the head's {@code Drilling} flag, which drives the bit animation and debris particles.
 */
public class DrillPylonPonders {

    public static void drillPylonHeadScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("drill_pylon_head", "The Drill Pylon Head");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // The schematic stores the bearing arm as a contraption entity, which Ponder doesn't load. It is
        // rebuilt from placed blocks, as world sections that turn with rotateSection alongside rotateBearing.

        // ---- Section & location map ----
        BlockPos motorPos = util.grid().at(3, 0, 3);                              // part of the plate
        BlockPos bearingPos = util.grid().at(3, 1, 3);
        Selection bearingSegment = util.select().position(bearingPos);
        Selection driveSegment = bearingSegment.add(util.select().position(motorPos));

        BlockPos drillPos = util.grid().at(6, 2, 3);                              // end of the arm, facing along the swing
        Selection drillSegment = util.select().position(drillPos);
        Selection chassisSegment = util.select().fromTo(3, 2, 3, 5, 2, 3);
        Vec3 armPivot = util.vector().centerOf(bearingPos.above());

        // The arm swings east → north → west. At 90° the drill faces west with this wall in front of it.
        Selection wallSegment = util.select().fromTo(2, 1, 0, 2, 3, 1);

        // The schematic stores no blocks above the bearing, so these lie outside its world: placeBlocks
        PonderUtils.placeBlocks(scene, chassisSegment, AllBlocks.LINEAR_CHASSIS.getDefaultState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        PonderUtils.placeBlocks(scene, drillSegment, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState()
                .setValue(DrillPylonHeadBlock.FACING, Direction.NORTH));
        PonderUtils.placeBlocks(scene, wallSegment, Blocks.STONE.defaultBlockState());

        // ---- Opening ----
        // The bearing comes in with the plate so the creative motor inside the plate is never exposed
        scene.showBasePlate();
        scene.world().showSection(bearingSegment, Direction.DOWN);
        scene.idle(20);

        ElementLink<WorldSectionElement> drillLink = scene.world().showIndependentSection(drillSegment, Direction.DOWN);
        scene.world().configureCenterOfRotation(drillLink, armPivot);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.drill_pylon_head.text_1")
                .pointAt(drillPos.getCenter());
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 2: Breaking a 3x3 area on a contraption ---
        scene.addKeyframe();
        ElementLink<WorldSectionElement> chassisLink = scene.world().showIndependentSection(chassisSegment, Direction.DOWN);
        scene.world().configureCenterOfRotation(chassisLink, armPivot);
        scene.idle(10);
        PonderUtils.revealForText(scene, wallSegment, Direction.UP);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.drill_pylon_head.text_2")
                .pointAt(util.vector().centerOf(2, 2, 1));
        scene.idle(10);

        // One full turn in 100 ticks (≈ 12 RPM, the schematic's motor speed)
        scene.world().setKineticSpeed(driveSegment, 12);
        scene.world().setKineticSpeed(drillSegment, 64);                         // bit spin
        scene.world().rotateBearing(bearingPos, 360, 100);
        scene.world().rotateSection(drillLink, 0, 360, 0, 100);
        scene.world().rotateSection(chassisLink, 0, 360, 0, 100);

        // The drill reaches the wall at ~90° (tick 25): it cracks over the last few ticks and breaks
        scene.idle(16);
        for (int stage = 0; stage < 10; stage++) {
            for (BlockPos pos : wallPositions(util))
                scene.world().incrementBlockBreakingProgress(pos);
            scene.idle(1);
        }
        scene.idle(74);
        scene.world().setKineticSpeed(driveSegment, 0);
        scene.world().setKineticSpeed(drillSegment, 0);
        scene.idle(10);                                                           // text ended at +100; READ_GAP

        scene.markAsFinished();
    }


    public static void drillPylonAssemblyScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("drill_pylon_assembly", "Building a Drill Pylon");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos fissurePos = util.grid().at(3, 1, 3);
        Selection fissureSegment = util.select().position(fissurePos);

        BlockPos headPos = util.grid().at(3, 2, 3);
        Selection headSegment = util.select().position(headPos);

        Selection gearbox1Segment = util.select().position(3, 3, 3);
        Selection gearbox2Segment = util.select().position(3, 4, 3);
        Selection gearbox3Segment = util.select().position(3, 5, 3);
        Selection gearboxSegment = util.select().fromTo(3, 3, 3, 3, 5, 3);

        Selection casing1Segment = util.select().fromTo(2, 3, 2, 4, 3, 4).substract(gearbox1Segment);
        Selection casing2Segment = util.select().fromTo(2, 4, 2, 4, 4, 4).substract(gearbox2Segment);
        Selection casing3Segment = util.select().fromTo(2, 5, 2, 4, 5, 4).substract(gearbox3Segment);
        Selection coreSegment = util.select().fromTo(2, 3, 2, 4, 5, 4);         // casings + gearboxes

        Selection pillarNWSegment = util.select().fromTo(1, 1, 1, 1, 5, 1);
        Selection pillarNESegment = util.select().fromTo(5, 1, 1, 5, 5, 1);
        Selection pillarSWSegment = util.select().fromTo(1, 1, 5, 1, 5, 5);
        Selection pillarSESegment = util.select().fromTo(5, 1, 5, 5, 5, 5);
        Selection pillarsSegment = pillarNWSegment.add(pillarNESegment).add(pillarSWSegment).add(pillarSESegment);

        // Assembled with its front to the north, so the kinetic inputs are the east and west faces of the middle layer
        Selection kineticProxySegment = util.select().fromTo(2, 4, 3, 4, 4, 3);

        Object buildHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(fissureSegment, Direction.UP);
        scene.idle(20);


        // --- Page 1: Crystal Fissures ---
        scene.addKeyframe();
        scene.overlay().showText(190)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_1")
                .pointAt(fissurePos.getCenter());
        PonderUtils.idleAfterText(scene, 190);


        // --- Page 2: Drill head ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, headSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_2")
                .pointAt(headPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 3: Gearboxes ---
        scene.addKeyframe();
        scene.world().showSection(gearbox1Segment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(gearbox2Segment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(gearbox3Segment, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, gearboxSegment, 80);
        scene.idle(10);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_3")
                .pointAt(util.vector().centerOf(3, 4, 3));
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 4: Brass casings ---
        scene.addKeyframe();
        scene.world().showSection(casing1Segment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(casing2Segment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(casing3Segment, Direction.DOWN);
        scene.idle(10);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, coreSegment, 70);
        scene.idle(10);

        scene.overlay().showText(60)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_4")
                .pointAt(util.vector().blockSurface(util.grid().at(2, 4, 3), Direction.WEST));
        PonderUtils.idleAfterText(scene, 60);


        // --- Page 5: Girder pillars ---
        scene.addKeyframe();
        scene.world().showSection(pillarNWSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pillarNESegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pillarSWSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(pillarSESegment, Direction.DOWN);
        scene.idle(5);
        scene.overlay().showOutline(PonderPalette.RED, buildHighlight, pillarsSegment, 120);
        scene.idle(10);

        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_5")
                .pointAt(util.vector().centerOf(1, 3, 1));
        PonderUtils.idleAfterText(scene, 110);


        // --- Page 6: Assemble ---
        scene.addKeyframe();
        Vec3 headFace = util.vector().blockSurface(headPos, Direction.WEST);
        scene.overlay().showControls(headFace, Pointing.RIGHT, 40).rightClick();
        scene.idle(10);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.drill_pylon_assembly.text_6")
                .pointAt(headFace);
        scene.idle(10);
        assemblePylon(scene, util, headPos, coreSegment.copy().add(pillarsSegment), kineticProxySegment);
        scene.effects().indicateSuccess(headPos);
        PonderUtils.idleAfterText(scene, 80 - 10);

        scene.markAsFinished();
    }


    public static void drillPylonOperationScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("drill_pylon_operation", "Operating a Drill Pylon");

        scene.configureBasePlate(0, 0, 9);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(0.9f);

        // ---- Section & location map ----
        BlockPos fissurePos = util.grid().at(4, 1, 4);
        Selection fissureSegment = util.select().position(fissurePos);
        Selection decorSegment = util.select().position(6, 1, 1)                 // chorus growth and sprouts
                .add(util.select().position(3, 1, 2))
                .add(util.select().position(2, 1, 3))
                .add(util.select().position(5, 1, 3))
                .add(util.select().position(5, 1, 5))
                .add(util.select().position(1, 1, 6))
                .add(util.select().position(5, 1, 7));

        BlockPos headPos = util.grid().at(4, 2, 4);
        Selection pylonSegment = util.select().position(headPos)                 // head + invisible proxies
                .add(util.select().fromTo(3, 3, 3, 5, 5, 5))
                .add(util.select().fromTo(2, 1, 2, 2, 5, 2))
                .add(util.select().fromTo(6, 1, 2, 6, 5, 2))
                .add(util.select().fromTo(2, 1, 6, 2, 5, 6))
                .add(util.select().fromTo(6, 1, 6, 6, 5, 6));

        BlockPos largeCogPos = util.grid().at(7, 3, 3);
        Selection largeCogTrain = util.select().position(largeCogPos).add(util.select().position(8, 3, 3));
        Selection smallCogTrain = util.select().fromTo(6, 4, 4, 7, 4, 4);        // shaft + cog into the east proxy
        Selection kineticSegment = largeCogTrain.copy().add(smallCogTrain);
        Selection kineticProxySegment = util.select().fromTo(3, 4, 4, 5, 4, 4);

        BlockPos funnelPos = util.grid().at(4, 3, 2);
        BlockPos beltEndPos = util.grid().at(4, 2, 2);                            // under the funnel
        Selection beltSegment = util.select().fromTo(4, 2, 0, 4, 2, 2);
        Selection outputSegment = beltSegment.add(util.select().position(funnelPos));

        BlockPos transceiverPos = util.grid().at(4, 6, 4);
        Selection transceiverSegment = util.select().position(transceiverPos);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(decorSegment, Direction.UP);
        scene.world().showSection(fissureSegment, Direction.UP);
        scene.idle(20);

        scene.world().showSection(pylonSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Kinetic input (east face, hidden in the default view) ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, 90);
        PonderUtils.revealForText(scene, kineticSegment);

        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_1", DrillPylonHeadBlockEntity.getMinRpm())
                .pointAt(util.vector().centerOf(6, 4, 4));
        scene.idle(20);
        scene.world().setKineticSpeed(largeCogTrain, 32);
        scene.world().setKineticSpeed(smallCogTrain.add(kineticProxySegment), -64);   // large → small cog: ×2, reversed
        scene.effects().rotationSpeedIndicator(util.grid().at(7, 4, 4));
        scene.idle(10);
        setDrilling(scene, util, headPos, true);
        PonderUtils.idleAfterText(scene, 160 - 30);

        PonderUtils.rotateCamera(scene, -90);


        // --- Page 2: Output from the front ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, outputSegment);
        scene.world().setKineticSpeed(beltSegment, -32);                          // moves items north, away from the pylon

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_2")
                .pointAt(funnelPos.getCenter());
        scene.idle(20);
        emitOutput(scene, funnelPos, beltEndPos, ModItems.CHORUS_CRYSTAL_SHARD.toStack());
        scene.idle(40);
        emitOutput(scene, funnelPos, beltEndPos, ModItems.CHORUS_CRYSTAL_ITEM.toStack());
        PonderUtils.idleAfterText(scene, 90 - 60);


        // --- Page 3: GLARE-enhanced fissures ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_3")
                .independent();
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 4: Lux Transceiver ---
        scene.addKeyframe();
        scene.world().removeItemsFromBelt(beltEndPos);
        PonderUtils.revealForText(scene, transceiverSegment);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_4")
                .pointAt(transceiverPos.getCenter());
        PonderUtils.idleAfterText(scene, 70);


        // --- Page 5: Linked; new resource pool ---
        scene.addKeyframe();
        // The link runs to a relay outside the scene
        PonderFx.showGlareLink(scene, transceiverPos.getCenter(), util.vector().of(-2.5, 13, 1.5), 20);
        scene.idle(20);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_5")
                .pointAt(transceiverPos.getCenter());
        scene.idle(20);
        emitOutput(scene, funnelPos, beltEndPos, ModItems.CHORUS_SLATE.toStack());
        scene.idle(40);
        emitOutput(scene, funnelPos, beltEndPos, ModItems.CHORUS_SLATE.toStack());
        PonderUtils.idleAfterText(scene, 100 - 60);


        // --- Page 6: Variable Lux draw ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.drill_pylon_operation.text_6")
                .independent();
        PonderUtils.idleAfterText(scene, 90);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static BlockPos[] wallPositions(SceneBuildingUtil util) {
        return new BlockPos[]{
                util.grid().at(2, 1, 0), util.grid().at(2, 2, 0), util.grid().at(2, 3, 0),
                util.grid().at(2, 1, 1), util.grid().at(2, 2, 1), util.grid().at(2, 3, 1)};
    }

    /**
     * Swaps the raw build for its assembled form: every member becomes an invisible proxy (kinetic proxies on
     * the input faces) and the head is flagged {@code Assembled} with a north front, so its renderer draws the pylon.
     */
    private static void assemblePylon(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos headPos,
                                      Selection members, Selection kineticProxies) {
        scene.world().setBlocks(members, ModBlocks.DRILL_PYLON_PROXY.get().defaultBlockState(), false);
        scene.world().setBlocks(kineticProxies, ModBlocks.DRILL_PYLON_KINETIC_PROXY.get().defaultBlockState()
                .setValue(DrillPylonKineticProxyBlock.AXIS, Direction.Axis.X), false);
        scene.world().modifyBlockEntityNBT(util.select().position(headPos), DrillPylonHeadBlockEntity.class, tag -> {
            tag.putBoolean("Assembled", true);
            tag.putString("Front", Direction.NORTH.getName());
        });
    }

    /** Starts or stops the drill bit (extend, spin and debris particles are all client-side from this flag). */
    private static void setDrilling(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos headPos, boolean drilling) {
        scene.world().modifyBlockEntityNBT(util.select().position(headPos),
                DrillPylonHeadBlockEntity.class, tag -> tag.putBoolean("Drilling", drilling));
    }

    /** One output stack leaving through the front funnel onto the belt below. */
    private static void emitOutput(CreateSceneBuilder scene, BlockPos funnelPos, BlockPos beltPos, ItemStack stack) {
        scene.world().flapFunnel(funnelPos, true);
        scene.world().createItemOnBelt(beltPos, Direction.UP, stack);
    }
}
