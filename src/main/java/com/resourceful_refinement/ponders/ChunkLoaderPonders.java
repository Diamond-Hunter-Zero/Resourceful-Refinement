package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.chunk_loader.ChunkLoaderTier;
import com.resourceful_refinement.content.chunk_loader.ChunkLoaderBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Chunk Loader scenes. A loader's status is evaluated on the server; here it is set through the {@code Status}
 * NBT key, and its client tick then runs the operating animation. Loaded areas are shown as outlines.
 */
public class ChunkLoaderPonders {

    public static void chunkLoaderIntroScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chunk_loader_intro", "Keeping Factories Loaded");

        scene.configureBasePlate(0, 0, 6);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos loaderPos = util.grid().at(2, 1, 2);
        Selection loaderSegment = util.select().position(loaderPos);

        BlockPos southBeltStart = util.grid().at(5, 1, 1);
        BlockPos westBeltStart = util.grid().at(5, 1, 5);
        BlockPos funnelPos = util.grid().at(4, 2, 5);
        Selection southBeltSegment = util.select().fromTo(5, 1, 1, 5, 1, 4);
        Selection westBeltSegment = util.select().fromTo(3, 1, 5, 5, 1, 5);
        Selection beltsSegment = southBeltSegment.add(westBeltSegment);
        Selection factorySegment = beltsSegment.copy().add(util.select().fromTo(3, 2, 5, 4, 2, 5));   // + vault and funnel

        Selection flowersSegment = util.select().position(2, 1, 1)
                .add(util.select().position(4, 1, 1))
                .add(util.select().position(1, 1, 2))
                .add(util.select().position(1, 1, 3))
                .add(util.select().position(4, 1, 3))
                .add(util.select().position(2, 1, 5));

        Selection chunkArea = util.select().fromTo(0, 1, 0, 5, 2, 5);
        Object chunkHighlight = new Object();

        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.NEEDS_SPEED);
        BeltFactory factory = new BeltFactory(scene, southBeltStart, westBeltStart, funnelPos);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(flowersSegment, Direction.UP);
        scene.idle(10);

        scene.world().showSection(factorySegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: A factory far away ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(beltsSegment, 32);
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.chunk_loader_intro.text_1")
                .independent();
        factory.run(110);


        // --- Page 2: Only loaded chunks run ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.chunk_loader_intro.text_2")
                .independent();
        factory.run(30);
        scene.world().setKineticSpeed(beltsSegment, 0);                           // the area unloads: everything halts
        scene.overlay().showOutline(PonderPalette.RED, chunkHighlight, chunkArea, 90);
        scene.idle(90);


        // --- Page 3: Chunk Loaders ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, loaderSegment);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.chunk_loader_intro.text_3")
                .pointAt(loaderPos.getCenter());
        scene.idle(20);
        setLoaderStatus(scene, util, loaderPos, ChunkLoaderBlockEntity.Status.OPERATIONAL);
        scene.overlay().showOutline(PonderPalette.GREEN, chunkHighlight, chunkArea, 100);
        scene.world().setKineticSpeed(beltsSegment, 32);
        factory.run(120);

        scene.markAsFinished();
    }


    public static void chunkLoaderFunctionScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("chunk_loader_function", "Chunk Loader Tiers");

        scene.configureBasePlate(0, 0, 9);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos basicPos = util.grid().at(2, 2, 2);
        Selection basicSegment = util.select().position(basicPos);
        Selection basicKineticSegment = util.select().fromTo(2, 1, 0, 2, 1, 2);  // cog, shaft, gearbox under the loader
        Selection basicFuelSegment = util.select().fromTo(2, 1, 4, 2, 2, 4)       // carborax tank
                .add(util.select().fromTo(2, 3, 2, 2, 3, 4));                     // pipes and pump onto the loader's top
        BlockPos pumpPos = util.grid().at(2, 3, 3);
        Selection basicArea = util.select().fromTo(1, 0, 1, 3, 0, 3);

        BlockPos advancedPos = util.grid().at(6, 2, 2);
        Selection advancedSegment = util.select().position(advancedPos);
        Selection advancedKineticSegment = util.select().fromTo(6, 1, 0, 6, 1, 2);
        BlockPos transceiverPos = util.grid().at(6, 3, 2);
        BlockPos relayPos = util.grid().at(6, 3, 5);
        Selection luxSegment = util.select().position(transceiverPos)
                .add(util.select().fromTo(6, 1, 5, 6, 3, 5));                     // relay on its girder post
        Selection advancedArea = util.select().fromTo(4, 0, 0, 8, 0, 4);

        Object basicHighlight = new Object();
        Object advancedHighlight = new Object();

        setLoaderStatus(scene, util, basicPos, ChunkLoaderBlockEntity.Status.NEEDS_SPEED);
        setLoaderStatus(scene, util, advancedPos, ChunkLoaderBlockEntity.Status.NEEDS_SPEED);

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(basicSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Basic loader area ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.GREEN, basicHighlight, basicArea, 110);
        scene.idle(10);
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.chunk_loader_function.text_1", ChunkLoaderTier.BASIC.areaWidth())
                .pointAt(basicPos.getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Rotation and carborax ---
        scene.addKeyframe();
        scene.world().showSection(basicKineticSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, basicFuelSegment);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.chunk_loader_function.text_2", ChunkLoaderBlockEntity.getMinRpm())
                .pointAt(basicPos.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(basicKineticSegment.add(basicSegment), 64);
        scene.world().setKineticSpeed(util.select().position(pumpPos), 32);
        scene.effects().rotationSpeedIndicator(util.grid().at(2, 1, 1));
        scene.idle(20);
        setLoaderStatus(scene, util, basicPos, ChunkLoaderBlockEntity.Status.OPERATIONAL);
        PonderUtils.idleAfterText(scene, 100 - 40);


        // --- Page 3: Advanced loader area ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, advancedSegment);
        scene.overlay().showOutline(PonderPalette.GREEN, advancedHighlight, advancedArea, 100);
        scene.idle(10);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.chunk_loader_function.text_3", ChunkLoaderTier.ADVANCED.areaWidth())
                .pointAt(advancedPos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 4: Lux instead of carborax ---
        scene.addKeyframe();
        scene.world().showSection(advancedKineticSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, luxSegment);
        PonderFx.showGlareLink(scene, relayPos.getCenter(), transceiverPos.getCenter(), 15);
        scene.idle(10);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.chunk_loader_function.text_4")
                .pointAt(transceiverPos.getCenter());
        scene.idle(20);
        scene.world().setKineticSpeed(advancedKineticSegment.add(advancedSegment), 64);
        setLoaderStatus(scene, util, advancedPos, ChunkLoaderBlockEntity.Status.OPERATIONAL);
        PonderUtils.idleAfterText(scene, 80 - 20);

        scene.markAsFinished();
    }


    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private static void setLoaderStatus(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos loaderPos,
                                        ChunkLoaderBlockEntity.Status status) {
        scene.world().modifyBlockEntityNBT(util.select().position(loaderPos), ChunkLoaderBlockEntity.class,
                tag -> tag.putString("Status", status.name()));
    }

    /**
     * Keeps items flowing through the intro scene's belts: one every {@link #INTERVAL} ticks onto the south belt,
     * taken into the vault's funnel {@link #TRAVEL} ticks later (by then it is the only item on the west belt).
     * Time only advances while {@link #run} is called, so the flow pauses with the belts.
     */
    private static final class BeltFactory {
        private static final int INTERVAL = 40;
        private static final int TRAVEL = 75;                                     // 3.5 blocks south + 1.5 west at 32 RPM

        private final CreateSceneBuilder scene;
        private final BlockPos spawnPos;
        private final BlockPos westBeltPos;
        private final BlockPos funnelPos;
        private int time;
        private int spawned;

        BeltFactory(CreateSceneBuilder scene, BlockPos spawnPos, BlockPos westBeltPos, BlockPos funnelPos) {
            this.scene = scene;
            this.spawnPos = spawnPos;
            this.westBeltPos = westBeltPos;
            this.funnelPos = funnelPos;
        }

        /** <b>Blocking.</b> Runs the flow for {@code ticks}. */
        void run(int ticks) {
            for (int i = 0; i < ticks; i++, time++) {
                if (time % INTERVAL == 0) {
                    scene.world().createItemOnBelt(spawnPos, Direction.DOWN,
                            new ItemStack(spawned++ % 2 == 0 ? Items.IRON_ORE : Items.COPPER_ORE));
                }
                if (time >= TRAVEL && (time - TRAVEL) % INTERVAL == 0) {
                    scene.world().removeItemsFromBelt(westBeltPos);
                    scene.world().flapFunnel(funnelPos, false);
                }
                scene.idle(1);
            }
        }
    }
}
