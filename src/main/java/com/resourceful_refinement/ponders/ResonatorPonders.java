package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.prism_cell.PrismCell;
import com.resourceful_refinement.content.prism_cell.PrismCellTier;
import com.resourceful_refinement.content.resonator.ResourceResonatorBlockEntity;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * Resource Resonator scenes. Scanning and pinging run through the server and the GUI, so the ping is
 * staged with {@link PonderFx#showPingBeam} and the Prism Cell is installed directly on the block entity.
 */
public class ResonatorPonders {

    public static void resourceResonatorScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resource_resonator", "Locating Resources");

        scene.configureBasePlate(0, 0, 10);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos resonatorPos = util.grid().at(3, 1, 3);
        Selection resonatorSegment = util.select().position(resonatorPos);

        BlockPos fissurePos = util.grid().at(1, 1, 4);
        Selection fissureSegment = util.select().position(fissurePos);
        Selection crystalSegment = util.select().fromTo(0, 1, 5, 2, 3, 6)          // chorus crystal cluster
                .add(util.select().position(0, 1, 2))
                .add(util.select().position(2, 1, 2));
        Selection depositSegment = util.select().fromTo(5, 1, 0, 8, 2, 3);        // ore deposits with dripstone and stairs
        Selection geyserSegment = util.select().fromTo(3, 1, 5, 9, 2, 9);         // geyser in its asurine pool

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(20);

        scene.world().showSection(resonatorSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Subject ---
        scene.addKeyframe();
        scene.overlay().showText(160)
                .text("resourceful_refinement.ponder.resource_resonator.text_1")
                .pointAt(resonatorPos.getCenter());
        PonderUtils.idleAfterText(scene, 160);


        // --- Page 2: What it can find ---
        scene.addKeyframe();
        scene.world().showSection(geyserSegment, Direction.UP);
        scene.idle(10);
        scene.world().showSection(crystalSegment, Direction.UP);
        scene.idle(10);
        scene.world().showSection(fissureSegment, Direction.UP);
        scene.idle(10);
        PonderUtils.revealForText(scene, depositSegment, Direction.UP);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.resource_resonator.text_2")
                .independent();
        PonderUtils.idleAfterText(scene, 140);

        scene.markAsFinished();
    }


    public static void resonatorPingScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("resource_resonator_ping", "Scanning and Pinging");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos resonatorPos = util.grid().at(5, 1, 1);
        Selection resonatorSegment = util.select().position(resonatorPos);

        BlockPos geyserPos = util.grid().at(2, 0, 4);                             // sunk into the plate
        Selection geyserPoolSegment = util.select().fromTo(1, 0, 3, 3, 0, 5);
        Selection decorSegment = util.select().fromTo(0, 1, 0, 6, 1, 6).substract(resonatorSegment);

        Object poolHighlight = new Object();

        // ---- Opening ----
        scene.showBasePlate();                                                    // includes the geyser pool
        scene.idle(10);
        scene.world().showSection(decorSegment, Direction.UP);
        scene.idle(20);

        scene.world().showSection(resonatorSegment, Direction.DOWN);
        scene.idle(20);


        // --- Page 1: Scanning from the GUI ---
        scene.addKeyframe();
        scene.overlay().showText(130)
                .text("resourceful_refinement.ponder.resource_resonator_ping.text_1")
                .pointAt(resonatorPos.getCenter());
        scene.idle(30);
        scene.overlay().showControls(resonatorPos.getCenter(), Pointing.DOWN, 50).rightClick();
        PonderUtils.idleAfterText(scene, 130 - 30);


        // --- Page 2: Prism Cell ---
        scene.addKeyframe();
        scene.overlay().showControls(resonatorPos.getCenter(), Pointing.DOWN, 50)
                .rightClick()
                .withItem(ModItems.LOW_GRADE_PRISM_CELL.toStack());
        scene.idle(10);
        setPrismCell(scene, resonatorPos, PrismCellTier.LOW.maxCharge());
        scene.idle(10);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.resource_resonator_ping.text_2")
                .pointAt(resonatorPos.getCenter());
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 3: Ping beam ---
        scene.addKeyframe();
        scene.overlay().showOutline(PonderPalette.GREEN, poolHighlight, geyserPoolSegment, 170);
        scene.idle(20);

        scene.overlay().showText(150)
                .text("resourceful_refinement.ponder.resource_resonator_ping.text_3")
                .pointAt(geyserPos.getCenter());
        scene.idle(30);
        setPrismCell(scene, resonatorPos, PrismCellTier.LOW.maxCharge() * 3 / 4);
        ElementLink<PonderFx.FxElement> beam = PonderFx.showPingBeam(scene, geyserPos.getCenter(), 1, 12, 10);
        scene.idle(100);
        PonderFx.remove(scene, beam, 15);
        PonderUtils.idleAfterText(scene, 150 - 130);


        // --- Page 4: Predictions only ---
        scene.addKeyframe();
        PonderUtils.TextStack stack = PonderUtils.textStack(scene, 240);
        stack.show("resourceful_refinement.ponder.resource_resonator_ping.text_4");
        stack.idle(160);
        stack.show("resourceful_refinement.ponder.resource_resonator_ping.text_5");
        stack.idleToEnd();

        scene.markAsFinished();
    }


    /** Installs a Low Grade Prism Cell holding {@code charge}; the renderer seats it in the core cavity. */
    private static void setPrismCell(CreateSceneBuilder scene, BlockPos resonatorPos, int charge) {
        scene.world().modifyBlockEntity(resonatorPos, ResourceResonatorBlockEntity.class, be -> {
            be.setPrismCell(new PrismCell(PrismCellTier.LOW, PrismCellTier.LOW.maxCharge(), charge));
            PonderUtils.syncToPonderClient(be);
        });
    }
}
