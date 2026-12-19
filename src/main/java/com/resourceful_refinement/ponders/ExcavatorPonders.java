package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.ParticleEmitter;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Bucket Excavator scenes. The excavator's tick returns early on the client, so its work is staged here:
 * the wheel animates whenever the block entity reports {@code isOperational()} (speed ≥ 128 and a clear
 * region), extraction output is placed on the belt, and destruction is shown with block-breaking progress.
 */
public class ExcavatorPonders {

    private static final int EXCAVATOR_RPM = 128;

    public static void excavatorMineralDepositScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("excavator_mineral_deposit", "Excavating Mineral Deposits");

        scene.configureBasePlate(0, 0, 9);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos excavatorPos = util.grid().at(6, 2, 3);
        Selection excavatorSegment = util.select().position(excavatorPos);

        BlockPos largeCogPos = util.grid().at(6, 2, 2);
        Selection largeCogSegment = util.select().position(largeCogPos);
        Selection shaftSegment = util.select().fromTo(7, 1, 0, 7, 1, 2);            // shafts + small cog
        Selection kineticSegment = shaftSegment.add(largeCogSegment);

        BlockPos funnelPos = util.grid().at(7, 2, 3);
        BlockPos beltStartPos = util.grid().at(7, 1, 3);
        Selection beltSegment = util.select().fromTo(7, 1, 3, 8, 1, 3);
        Selection outputSegment = beltSegment.add(util.select().position(funnelPos));

        BlockPos leverPos = util.grid().at(6, 3, 3);
        Selection leverSegment = util.select().position(leverPos);

        Selection rocksSegment = util.select().fromTo(0, 1, 0, 6, 1, 6);          // decorative slabs and buttons
        Selection bucketRegion = util.select().fromTo(1, 0, 3, 5, 4, 3);          // 1 wide, y ±2, 1–5 blocks in front

        Object regionHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();                                                    // deposits are part of the plate
        scene.idle(10);
        scene.world().showSection(rocksSegment, Direction.UP);
        scene.idle(20);

        scene.world().showSection(excavatorSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.excavator_mineral_deposit.text_1")
                .pointAt(excavatorPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Kinetic input ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, kineticSegment);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.excavator_mineral_deposit.text_2", BucketExcavatorBlockEntity.getMinSpeedThreshold())
                .pointAt(largeCogPos.getCenter());
        scene.idle(20);
        startExcavator(scene, excavatorPos, excavatorSegment.add(largeCogSegment), shaftSegment);
        scene.effects().rotationSpeedIndicator(largeCogPos);
        emitDepositDust(scene, util, 1, 5, 0, 3, Blocks.ANDESITE.defaultBlockState(), 80);
        scene.idle(80);


        // --- Page 3: Output on the back face (hidden in the default view) ---
        scene.addKeyframe();
        PonderUtils.rotateCamera(scene, 90);
        emitDepositDust(scene, util, 1, 5, 0, 3, Blocks.ANDESITE.defaultBlockState(), 150);
        PonderUtils.revealForText(scene, outputSegment);
        scene.world().setKineticSpeed(beltSegment, -2 * EXCAVATOR_RPM);           // driven by the small cog; moves items east

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.excavator_mineral_deposit.text_3")
                .pointAt(funnelPos.getCenter());
        scene.idle(20);
        for (int i = 0; i < 3; i++) {
            scene.world().flapFunnel(funnelPos, true);
            scene.world().createItemOnBelt(beltStartPos, Direction.UP, ModItems.CRUSHED_ANDESITE.toStack());
            scene.idle(i < 2 ? 25 : 20);
        }

        PonderUtils.rotateCamera(scene, -90);
        scene.world().removeItemsFromBelt(beltStartPos);


        // --- Page 4: Redstone halt ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, leverSegment);

        scene.overlay().showText(70)
                .text("resourceful_refinement.ponder.excavator_mineral_deposit.text_4")
                .pointAt(leverPos.getCenter());
        scene.idle(20);
        PonderUtils.setLever(scene, leverPos, true);
        scene.effects().indicateRedstone(excavatorPos);
        setExcavatorRunning(scene, excavatorPos, false);                          // wheel stops; the drivetrain keeps turning
        scene.idle(70);


        // --- Page 5: Bucket regions may not overlap ---
        scene.addKeyframe();
        PonderUtils.setLever(scene, leverPos, false);
        setExcavatorRunning(scene, excavatorPos, true);
        emitDepositDust(scene, util, 1, 5, 0, 3, Blocks.ANDESITE.defaultBlockState(), 120);
        scene.idle(10);

        scene.overlay().showOutline(PonderPalette.RED, regionHighlight, bucketRegion, 110);
        scene.idle(10);
        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.excavator_mineral_deposit.text_5")
                .pointAt(util.vector().centerOf(3, 2, 3));
        PonderUtils.idleAfterText(scene, 80);

        scene.markAsFinished();
    }


    public static void excavatorDestructionScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("excavator_destruction", "Excavation Modes");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos excavatorPos = util.grid().at(5, 3, 3);
        Selection excavatorSegment = util.select().position(excavatorPos);

        Selection encasedShaftSegment = util.select().position(5, 3, 2).add(util.select().position(5, 3, 4));
        Selection girderShaftSegment = util.select().position(2, 3, 2).add(util.select().position(2, 3, 4));
        Selection gantrySegment = util.select().fromTo(2, 3, 2, 4, 3, 2).add(util.select().fromTo(2, 3, 4, 4, 3, 4));
        Selection frameSegment = util.select().fromTo(5, 1, 1, 6, 5, 5)
                .substract(excavatorSegment)
                .substract(encasedShaftSegment);
        Selection supportSegment = frameSegment.copy().add(gantrySegment).add(encasedShaftSegment);
        Selection kineticSegment = excavatorSegment.add(encasedShaftSegment).add(girderShaftSegment);

        Selection rocksSegment = util.select().fromTo(0, 1, 0, 4, 1, 6);
        Selection bucketRegion = util.select().fromTo(0, 1, 3, 4, 5, 3);

        // Mode scroll slot sits on top of the excavator, towards its front (west) face
        Vec3 modeSlot = util.vector().of(excavatorPos.getX() + 0.125, excavatorPos.getY() + 1, excavatorPos.getZ() + 0.5);

        Object regionHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(rocksSegment, Direction.UP);
        scene.idle(10);
        scene.world().showSection(supportSegment, Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(excavatorSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Two modes ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(kineticSegment, EXCAVATOR_RPM);
        setExcavatorRunning(scene, excavatorPos, true);
        scene.idle(10);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.excavator_destruction.text_1")
                .pointAt(modeSlot);
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Extraction mode ---
        scene.addKeyframe();
        scene.overlay().showControls(modeSlot, Pointing.DOWN, 60)
                .rightClick()
                .showing(AllIcons.I_ROLLER_PAVE);
        scene.idle(20);

        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.excavator_destruction.text_2")
                .pointAt(modeSlot);
        PonderUtils.idleAfterText(scene, 130);


        // --- Page 3: Destruction mode ---
        scene.addKeyframe();
        scene.overlay().showControls(modeSlot, Pointing.DOWN, 60)
                .rightClick()
                .showing(AllIcons.I_TOOL_DEPLOY);
        scene.idle(20);

        scene.overlay().showOutline(PonderPalette.RED, regionHighlight, bucketRegion, 140);
        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.excavator_destruction.text_3")
                .pointAt(util.vector().topOf(2, 1, 3));
        scene.idle(10);

        // Every block in the bucket's column cracks in step and breaks on the 10th stage (120 ticks)
        emitDepositDust(scene, util, 0, 4, 1, 3, Blocks.SANDSTONE.defaultBlockState(), 120);
        for (int stage = 0; stage < 10; stage++) {
            for (int x = 0; x <= 4; x++)
                scene.world().incrementBlockBreakingProgress(util.grid().at(x, 1, 3));
            scene.idle(12);
        }
        PonderUtils.idleAfterText(scene, 140 - 10 - 120);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /** Spins the excavator (and its large cog) at 128 RPM and the small-cog train at the geared speed. */
    private static void startExcavator(CreateSceneBuilder scene, BlockPos excavatorPos, Selection excavatorTrain, Selection smallCogTrain) {
        scene.world().setKineticSpeed(excavatorTrain, EXCAVATOR_RPM);
        scene.world().setKineticSpeed(smallCogTrain, -2 * EXCAVATOR_RPM);       // large → small cog: ×2, reversed
        setExcavatorRunning(scene, excavatorPos, true);
    }

    /**
     * Starts or stops the bucket wheel without touching the drivetrain. The renderer animates the wheel only
     * while {@code isOperational()}, which also requires a clear (non-overlapping) region.
     */
    private static void setExcavatorRunning(CreateSceneBuilder scene, BlockPos excavatorPos, boolean running) {
        scene.world().modifyBlockEntity(excavatorPos, BucketExcavatorBlockEntity.class,
                be -> be.setExcavatorClear(running));
    }

    /** Dust kicked up from the top of the blocks the wheel is working, x from {@code minX} to {@code maxX}. */
    private static void emitDepositDust(CreateSceneBuilder scene, SceneBuildingUtil util, int minX, int maxX, int y, int z,
                                        BlockState state, int ticks) {
        ParticleEmitter dust = scene.effects().particleEmitterWithinBlockSpace(
                new BlockParticleOption(ParticleTypes.BLOCK, state), new Vec3(0, 0.05, 0));
        for (int x = minX; x <= maxX; x++)
            scene.effects().emitParticles(util.vector().topOf(x, y, z), dust, 0.15f, ticks);
    }
}
