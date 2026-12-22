package com.resourceful_refinement.ponders;

import com.resourceful_refinement.content.prism_cell.PrismCell;
import com.resourceful_refinement.content.prism_cell.PrismCellTier;
import com.resourceful_refinement.content.resonator.ResourceResonatorBlockEntity;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Prism Cell scenes. Inventory clicks can't be shown in Ponder, so the items are floating item displays and a cell
 * "entering" or "leaving" one is a small cell display gliding in or out ({@link PonderUtils#slideEntity}).
 * The Resource Resonator renders its installed cell itself, so the block demo sets the cell on the block entity.
 */
public class PrismCellPonders {

    /** Item display scale for loose cells in the row; installed cells render at the Resonator's own 0.6. */
    private static final float CELL_SCALE = 1.15f;
    private static final float EQUIPMENT_SCALE = 1.5f;
    /** Facing for flat item sprites, turned towards the default camera. */
    private static final float ITEM_YAW = 45f;
    private static final int SLIDE_TICKS = 10;

    public static void prismCellScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("prism_cell", "Powering Equipment with Prism Cells");

        scene.configureBasePlate(0, -2, 9);                                       // 9 x 5 plate, centred on z = 2.5
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);

        // ---- Section & location map ----
        BlockPos resonatorPos = util.grid().at(7, 1, 2);
        Selection resonatorSegment = util.select().position(resonatorPos);
        Vec3 resonatorCellPos = Vec3.atBottomCenterOf(resonatorPos).add(0, 0.55, 0);  // seated in the core cavity
        Vec3 resonatorTopPos = resonatorCellPos.add(0, 1.25, 0);

        double rowY = 1.75;                                                       // floating row of item displays
        Vec3 cellPos = new Vec3(4.5, rowY, 2.5);                                  // subject, then the middle tier
        Vec3 lowCellPos = new Vec3(3.25, rowY, 2.5);
        Vec3 highCellPos = new Vec3(5.75, rowY, 2.5);

        Vec3 hoverpackPos = new Vec3(2.25, rowY, 2.5);
        Vec3 railgunPos = new Vec3(4.75, rowY, 2.5);
        Vec3 aboveHoverpackPos = hoverpackPos.add(0, 1, 0);
        Vec3 aboveRailgunPos = railgunPos.add(0, 1, 0);
        Vec3 emptySlotPos = hoverpackPos.add(0, 0, -1);                           // where a removed cell lands

        ItemStack lowCell = ModItems.LOW_GRADE_PRISM_CELL.toStack();
        ItemStack midCell = ModItems.MID_GRADE_PRISM_CELL.toStack();
        ItemStack highCell = ModItems.HIGH_GRADE_PRISM_CELL.toStack();
        ItemStack hoverpack = ModItems.HOVERPACK.toStack();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        var lowCellLink = PonderUtils.spawnItemDisplay(scene, lowCell, cellPos, CELL_SCALE, ITEM_YAW);
        scene.idle(PonderUtils.LEAD_IN);


        // --- Page 1: What a Prism Cell is ---
        scene.addKeyframe();
        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.prism_cell.text_1")
                .pointAt(cellPos);
        PonderUtils.idleAfterText(scene, 140);


        // --- Page 2: Charge and tiers ---
        scene.addKeyframe();
        PonderUtils.TextStack chargeText = PonderUtils.textStack(scene, 250);
        chargeText.show("resourceful_refinement.ponder.prism_cell.text_2");
        chargeText.idle(100);

        PonderUtils.slideEntity(scene, lowCellLink, cellPos, lowCellPos, SLIDE_TICKS);
        chargeText.advance(SLIDE_TICKS);
        var midCellLink = PonderUtils.spawnItemDisplay(scene, midCell, cellPos, CELL_SCALE, ITEM_YAW);
        chargeText.idle(5);
        var highCellLink = PonderUtils.spawnItemDisplay(scene, highCell, highCellPos, CELL_SCALE, ITEM_YAW);
        chargeText.idle(5);

        chargeText.show("resourceful_refinement.ponder.prism_cell.text_3");
        chargeText.idleToEnd();

        PonderUtils.discard(scene, lowCellLink);
        PonderUtils.discard(scene, midCellLink);
        PonderUtils.discard(scene, highCellLink);
        scene.idle(10);


        // --- Page 3: Items that use cells ---
        scene.addKeyframe();
        var hoverpackLink = PonderUtils.spawnItemDisplay(scene, hoverpack, hoverpackPos, EQUIPMENT_SCALE, ITEM_YAW);
        scene.idle(10);
        var railgunLink = PonderUtils.spawnItemDisplay(scene, ModItems.RAILGUN.toStack(), railgunPos, EQUIPMENT_SCALE, ITEM_YAW);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.prism_cell.text_4")
                .independent();
        PonderUtils.idleAfterText(scene, 120);


        // --- Page 4: Inserting a cell into an item ---
        scene.addKeyframe();
        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.prism_cell.text_5")
                .pointAt(hoverpackPos);
        scene.idle(20);
        insertIntoItem(scene, aboveHoverpackPos, hoverpackPos, lowCell);          // 20 ticks
        scene.idle(10);
        insertIntoItem(scene, aboveRailgunPos, railgunPos, midCell);              // 20 ticks
        PonderUtils.idleAfterText(scene, 120 - 70);


        // --- Page 5: Removing a cell from an item ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.prism_cell.text_6")
                .pointAt(hoverpackPos);
        scene.idle(20);
        scene.overlay().showControls(emptySlotPos, Pointing.DOWN, 40)
                .rightClick()
                .withItem(hoverpack);
        scene.idle(10);
        var removedCellLink = PonderUtils.spawnItemDisplay(scene, lowCell, hoverpackPos, CELL_SCALE, ITEM_YAW);
        PonderUtils.slideEntity(scene, removedCellLink, hoverpackPos, emptySlotPos, SLIDE_TICKS);
        PonderUtils.idleAfterText(scene, 100 - 40);

        PonderUtils.discard(scene, removedCellLink);
        PonderUtils.discard(scene, hoverpackLink);
        PonderUtils.discard(scene, railgunLink);
        scene.idle(10);


        // --- Page 6: Blocks that use cells ---
        scene.addKeyframe();
        PonderUtils.revealForText(scene, resonatorSegment);

        scene.overlay().showText(140)
                .text("resourceful_refinement.ponder.prism_cell.text_7")
                .pointAt(resonatorPos.getCenter());
        scene.idle(40);
        scene.overlay().showControls(resonatorTopPos, Pointing.DOWN, 40)
                .rightClick()
                .withItem(lowCell);
        scene.idle(10);
        var insertedCellLink = PonderUtils.spawnItemDisplay(scene, lowCell, resonatorTopPos, 0.6f, ITEM_YAW);
        PonderUtils.slideEntity(scene, insertedCellLink, resonatorTopPos, resonatorCellPos, SLIDE_TICKS);
        setResonatorCell(scene, resonatorPos, new PrismCell(PrismCellTier.LOW, PrismCellTier.LOW.maxCharge(), PrismCellTier.LOW.maxCharge()));
        PonderUtils.discard(scene, insertedCellLink);
        PonderUtils.idleAfterText(scene, 140 - 60);


        // --- Page 7: Removing a cell from a block ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.prism_cell.text_8")
                .pointAt(resonatorPos.getCenter());
        scene.idle(20);
        scene.overlay().showControls(resonatorTopPos, Pointing.DOWN, 40)
                .rightClick()
                .whileSneaking();
        scene.idle(10);
        setResonatorCell(scene, resonatorPos, null);
        var ejectedCellLink = PonderUtils.spawnItemDisplay(scene, lowCell, resonatorCellPos, 0.6f, ITEM_YAW);
        PonderUtils.slideEntity(scene, ejectedCellLink, resonatorCellPos, resonatorTopPos, SLIDE_TICKS);
        PonderUtils.idleAfterText(scene, 100 - 40);

        PonderUtils.discard(scene, ejectedCellLink);
        scene.markAsFinished();
    }

    /**
     * A held cell right-clicked onto an item: the click, then a cell gliding down into the item and vanishing.
     * Blocking: 20 ticks.
     */
    private static void insertIntoItem(CreateSceneBuilder scene, Vec3 from, Vec3 itemPos, ItemStack cell) {
        scene.overlay().showControls(from, Pointing.DOWN, 30)
                .rightClick()
                .withItem(cell);
        scene.idle(10);
        ElementLink<EntityElement> cellLink = PonderUtils.spawnItemDisplay(scene, cell, from, CELL_SCALE, ITEM_YAW);
        PonderUtils.slideEntity(scene, cellLink, from, itemPos, SLIDE_TICKS);
        PonderUtils.discard(scene, cellLink);
    }

    private static void setResonatorCell(CreateSceneBuilder scene, BlockPos resonatorPos, @Nullable PrismCell cell) {
        scene.world().modifyBlockEntity(resonatorPos, ResourceResonatorBlockEntity.class, be -> {
            be.setPrismCell(cell);
            PonderUtils.syncToPonderClient(be);
        });
    }
}
