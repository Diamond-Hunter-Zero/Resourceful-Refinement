package com.resourceful_refinement.ponders;

import com.mojang.math.Axis;
import com.resourceful_refinement.content.hessian_sack.HessianSackBlockEntity;
import com.resourceful_refinement.content.textiles.JuteBlock;
import com.resourceful_refinement.content.textiles.JutePart;
import com.resourceful_refinement.content.textiles.WaddingBlock;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.press.PressingBehaviour;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

import java.util.ArrayList;
import java.util.List;


public class TextilePonders {

    public static void juteScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("jute", "Growing and Processing Jute");

        scene.configureBasePlate(0, 0, 5);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1f);
        scene.setSceneOffsetY(-1);

        // ---- Section & location map ----
        BlockPos plantPos = util.grid().at(2, 1, 2);
        Selection plantSegment = util.select().fromTo(2, 1, 2, 2, 3, 2);

        BlockPos handPlantPos = util.grid().at(1, 1, 2);                         // planted and harvested by hand
        Selection handPlantSegment = util.select().fromTo(1, 1, 2, 1, 3, 2);
        BlockPos sawPlantPos = util.grid().at(3, 1, 2);                          // planted by hand, harvested by the saw
        Selection sawPlantSegment = util.select().fromTo(3, 1, 2, 3, 3, 2);
        Selection farmSegment = util.select().fromTo(1, 1, 2, 3, 3, 2);

        BlockPos sawPos = util.grid().at(3, 2, 3);
        Selection sawCasingSegment = util.select().fromTo(3, 1, 3, 3, 1, 4);
        Selection sawKineticSegment = util.select().fromTo(3, 2, 3, 3, 2, 4);

        BlockPos pressBasinPos = util.grid().at(1, 1, 3);
        Selection pressBasinSegment = util.select().position(pressBasinPos);
        BlockPos pressPos = util.grid().at(1, 3, 3);
        Selection pressSegment = util.select().fromTo(1, 3, 3, 1, 3, 4);

        BlockPos tablePos = util.grid().at(1, 1, 1);
        Selection tableSegment = util.select().position(tablePos);

        BlockPos mixerBasinPos = util.grid().at(3, 1, 1);
        Selection mixerBasinSegment = util.select().position(mixerBasinPos);
        BlockPos mixerPos = util.grid().at(3, 3, 1);
        Selection mixerSegment = util.select().position(mixerPos);
        Selection mixerCogSegment = util.select().position(4, 3, 1);

        ItemStack seeds = ModItems.JUTE_SEEDS.toStack();
        ItemStack stalks = ModItems.JUTE_STALKS.toStack();
        ItemStack fibre = ModItems.JUTE_FIBRE.toStack();
        ItemStack sheet = ModItems.HESSIAN_SHEET.toStack();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        PonderUtils.revealForText(scene, plantSegment);


        // --- Page 1: Jute ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.jute.text_1")
                .pointAt(plantPos.above().getCenter());
        PonderUtils.idleAfterText(scene, 100);


        // --- Page 2: Farming ---
        scene.addKeyframe();
        scene.overlay().showControls(handPlantPos.getCenter(), Pointing.DOWN, 30).rightClick().withItem(seeds);
        scene.idle(10);
        scene.world().showSection(handPlantSegment, Direction.UP);
        scene.idle(5);
        scene.world().showSection(sawPlantSegment, Direction.UP);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.jute.text_2")
                .pointAt(util.vector().topOf(handPlantPos.below()));
        scene.idle(30);
        for (int height = 2; height <= JuteBlock.MAX_HEIGHT; height++) {
            setPlant(scene, handPlantPos, height);
            scene.idle(10);
            setPlant(scene, sawPlantPos, height);
            scene.idle(15);
        }
        scene.idle(40);


        // --- Page 3: Harvesting ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.jute.text_3")
                .pointAt(handPlantPos.above().getCenter());
        scene.idle(20);
        scene.overlay().showControls(handPlantPos.above().getCenter().add(-0.25, 0, 0), Pointing.LEFT, 30).leftClick();
        scene.idle(15);
        List<ElementLink<EntityElement>> drops = new ArrayList<>(harvest(scene, handPlantPos, stalks));
        scene.idle(15);
        drops.addAll(harvest(scene, plantPos, stalks));                         // also clears the view of the saw
        scene.idle(70);

        scene.addKeyframe();
        scene.world().showSection(sawCasingSegment, Direction.DOWN);
        scene.idle(5);
        PonderUtils.revealForText(scene, sawKineticSegment);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.jute.text_4")
                .pointAt(sawPos.getCenter());
        scene.world().setKineticSpeed(sawKineticSegment, 32);
        scene.idle(20);
        for (int i = 0; i < 10; i++) {                                          // the 10th breaks the block
            scene.world().incrementBlockBreakingProgress(sawPlantPos.above());
            scene.idle(3);
        }
        drops.addAll(harvest(scene, sawPlantPos, stalks));
        scene.idle(50);


        // --- Page 4: Compacting into Fibre ---
        scene.addKeyframe();
        scene.world().hideSection(sawKineticSegment, Direction.UP);
        scene.world().hideSection(sawCasingSegment, Direction.UP);
        scene.world().hideSection(farmSegment, Direction.UP);
        drops.forEach(drop -> PonderUtils.discard(scene, drop));
        scene.idle(20);
        scene.world().setBlocks(util.select().fromTo(1, 0, 2, 3, 0, 2), Blocks.WHITE_CONCRETE.defaultBlockState(), false);
        scene.world().setBlock(util.grid().at(2, 0, 2), Blocks.SNOW_BLOCK.defaultBlockState(), false);

        scene.world().showSection(pressBasinSegment, Direction.DOWN);
        scene.idle(10);
        PonderUtils.revealForText(scene, pressSegment);

        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.jute.text_5")
                .pointAt(pressBasinPos.getCenter());
        scene.world().setKineticSpeed(pressSegment, 32);
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(pressBasinPos), Pointing.LEFT, 30).withItem(stalks);
        scene.idle(10);
        fillBasin(scene, pressBasinPos, stalks.copyWithCount(2));
        scene.idle(20);
        press(scene, pressPos, PressingBehaviour.Mode.BASIN);
        scene.idle(30);
        emptyBasin(scene, pressBasinPos);
        ElementLink<EntityElement> fibreDrop = dropItem(scene, new Vec3(0.6, 1.2, 2.4), fibre);
        scene.idle(60);


        // --- Page 5: Hessian Sheets ---
        scene.addKeyframe();
        scene.world().setKineticSpeed(pressSegment, 0);
        PonderUtils.discard(scene, fibreDrop);
        scene.world().showSection(tableSegment, Direction.DOWN);
        scene.idle(15);
        List<ElementLink<EntityElement>> grid = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            grid.add(layOnTable(scene, tablePos, fibre, i % 2 - 0.5, i / 2 - 0.5, 0.3f));
            scene.idle(3);
        }
        scene.idle(10);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.jute.text_6")
                .pointAt(util.vector().topOf(tablePos));
        scene.overlay().showControls(util.vector().topOf(tablePos), Pointing.DOWN, 30).withItem(fibre);
        scene.idle(40);
        scene.overlay().showControls(util.vector().topOf(tablePos), Pointing.DOWN, 50).withItem(sheet);
        grid.forEach(item -> PonderUtils.discard(scene, item));
        ElementLink<EntityElement> sheetOnTable = layOnTable(scene, tablePos, sheet, 0, 0, 0.6f);
        scene.effects().indicateSuccess(tablePos);
        scene.idle(70);


        // --- Page 6: Bundled Textiles ---
        scene.addKeyframe();
        scene.world().showSection(mixerBasinSegment, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(mixerSegment, Direction.DOWN);
        scene.idle(5);
        PonderUtils.revealForText(scene, mixerCogSegment);

        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.jute.text_7")
                .pointAt(mixerBasinPos.getCenter());
        scene.world().setKineticSpeed(mixerSegment, 64);
        scene.world().setKineticSpeed(mixerCogSegment, -64);
        scene.idle(10);
        PonderUtils.discard(scene, sheetOnTable);
        scene.overlay().showControls(util.vector().topOf(mixerBasinPos), Pointing.LEFT, 30).withItem(sheet);
        scene.overlay().showControls(util.vector().topOf(mixerBasinPos), Pointing.RIGHT, 30).withItem(fibre);
        scene.idle(10);
        fillBasin(scene, mixerBasinPos, sheet.copyWithCount(3), fibre.copyWithCount(2));
        scene.idle(20);
        scene.world().modifyBlockEntity(mixerPos, MechanicalMixerBlockEntity.class, MechanicalMixerBlockEntity::startProcessingBasin);
        scene.idle(60);
        emptyBasin(scene, mixerBasinPos);
        dropItem(scene, new Vec3(2.4, 1.2, 0.6), ModItems.BUNDLED_TEXTILES.toStack());
        scene.idle(50);


        scene.markAsFinished();
    }

    public static void hessianSackScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("hessian_sack", "Storing Items in Hessian Sacks");

        scene.configureBasePlate(0, 0, 5);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(1.25f);

        // ---- Section & location map ----
        BlockPos tablePos = util.grid().at(1, 1, 3);
        Selection tableSegment = util.select().position(tablePos);

        BlockPos sackPos = util.grid().at(2, 1, 2);
        Selection sackSegment = util.select().position(sackPos);
        BlockPos movedSackPos = util.grid().at(3, 1, 1);                         // saved with the same items as page 2 adds
        Selection movedSackSegment = util.select().position(movedSackPos);

        ItemStack sheet = ModItems.HESSIAN_SHEET.toStack();
        ItemStack string = Items.STRING.getDefaultInstance();
        ItemStack sack = ModItems.HESSIAN_SACK_ITEM.toStack();
        List<ItemStack> contents = List.of(ModItems.JUTE_STALKS.toStack(64), new ItemStack(Items.CARROT, 64),
                new ItemStack(Items.COBBLESTONE, 64), new ItemStack(Items.WHEAT, 64));

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        scene.world().showSection(tableSegment, Direction.DOWN);
        scene.idle(15);
        List<ElementLink<EntityElement>> grid = new ArrayList<>();
        ItemStack[] recipe = {string, null, string, sheet, ModItems.GLUE_POT.toStack(), sheet, sheet, sheet, sheet};
        for (int i = 0; i < recipe.length; i++) {
            if (recipe[i] == null) continue;
            grid.add(layOnTable(scene, tablePos, recipe[i], i % 3 - 1, i / 3 - 1, 0.22f));
            scene.idle(2);
        }
        scene.idle(PonderUtils.LEAD_IN);


        // --- Page 1: Crafting ---
        scene.addKeyframe();
        scene.overlay().showText(100)
                .text("resourceful_refinement.ponder.hessian_sack.text_1")
                .pointAt(util.vector().topOf(tablePos));
        scene.overlay().showControls(util.vector().topOf(tablePos), Pointing.DOWN, 40).withItem(sheet);
        scene.idle(50);
        grid.forEach(item -> PonderUtils.discard(scene, item));
        scene.effects().indicateSuccess(tablePos);
        ElementLink<EntityElement> craftedSack = scene.world().createItemEntity(util.vector().topOf(tablePos).add(0, 0.1, 0), Vec3.ZERO, sack);
        scene.idle(70);


        // --- Page 2: Storing items ---
        scene.addKeyframe();
        PonderUtils.discard(scene, craftedSack);
        scene.world().hideSection(tableSegment, Direction.UP);
        scene.idle(10);
        PonderUtils.revealForText(scene, sackSegment);

        scene.overlay().showText(120)
                .text("resourceful_refinement.ponder.hessian_sack.text_2")
                .pointAt(util.vector().topOf(sackPos));
        scene.idle(20);
        scene.overlay().showControls(util.vector().topOf(sackPos), Pointing.DOWN, 60).rightClick();
        scene.idle(10);
        for (int i = 0; i < contents.size(); i++) {
            int slot = i;
            scene.world().modifyBlockEntity(sackPos, HessianSackBlockEntity.class, be -> be.setItem(slot, contents.get(slot).copy()));
            scene.idle(12);
        }
        scene.idle(62);


        // --- Page 3: Picking up ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.hessian_sack.text_3")
                .pointAt(sackPos.getCenter());
        scene.idle(20);
        scene.overlay().showControls(sackPos.getCenter().add(-0.5, 0, 0), Pointing.LEFT, 30).leftClick();
        scene.idle(15);
        scene.world().destroyBlock(sackPos);
        ElementLink<EntityElement> droppedSack = scene.world().createItemEntity(sackPos.getCenter(), new Vec3(0, 0.1, 0), sack);
        scene.idle(75);


        // --- Page 4: Placing again ---
        scene.addKeyframe();
        PonderUtils.discard(scene, droppedSack);
        scene.overlay().showControls(movedSackPos.getCenter(), Pointing.DOWN, 30).rightClick().withItem(sack);
        scene.idle(10);
        PonderUtils.revealForText(scene, movedSackSegment);

        scene.overlay().showText(80)
                .text("resourceful_refinement.ponder.hessian_sack.text_4")
                .pointAt(util.vector().topOf(movedSackPos));
        PonderUtils.idleAfterText(scene, 80);


        scene.markAsFinished();
    }

    public static void waddingScene(SceneBuilder builder, SceneBuildingUtil util) {

        //Build scene
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("wadding", "Absorbing Water with Wadding");

        scene.configureBasePlate(0, 0, 7);
        scene.removeShadow();
        scene.rotateCameraY(0);
        scene.scaleSceneView(0.9f);

        // ---- Section & location map ----
        BlockPos waddingPos = util.grid().at(3, 1, 3);
        Selection waddingSegment = util.select().position(waddingPos);

        Selection poolSegment = util.select().fromTo(0, 1, 0, 6, 1, 6);
        Selection waterSegment = util.select().fromTo(1, 1, 1, 5, 1, 5);
        int radius = WaddingBlock.ABSORB_RADIUS;
        Selection absorbedSegment = util.select().cuboid(waddingPos.offset(-radius, -radius, -radius), new BlockPos(2 * radius, 2 * radius, 2 * radius));
        Object absorbHighlight = new Object();

        // The press waits behind the base plate, and slides to the middle when it appears
        BlockPos depotPos = util.grid().at(3, 1, 8);
        Selection depotSegment = util.select().position(depotPos);
        BlockPos pressPos = util.grid().at(3, 3, 8);
        Selection pressSegment = util.select().fromTo(3, 3, 8, 3, 3, 9);
        Vec3 pressOffset = Vec3.atLowerCornerOf(waddingPos.subtract(depotPos));

        BlockState wadding = ModBlocks.WADDING_BLOCK.get().defaultBlockState();
        BlockState dampWadding = ModBlocks.DAMP_WADDING_BLOCK.get().defaultBlockState();

        // ---- Opening ----
        scene.showBasePlate();
        scene.idle(PonderUtils.OPENING_SETTLE);

        PonderUtils.revealForText(scene, waddingSegment);


        // --- Page 1: Wadding ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.wadding.text_1")
                .pointAt(waddingPos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 2: Absorbing water ---
        scene.addKeyframe();
        scene.world().hideSection(waddingSegment, Direction.UP);
        scene.idle(20);
        scene.world().setBlock(waddingPos, Blocks.WATER.defaultBlockState(), false);
        scene.world().showSection(poolSegment, Direction.DOWN);
        scene.idle(20);
        scene.overlay().showOutline(PonderPalette.INPUT, absorbHighlight, absorbedSegment, 130);
        scene.idle(10);

        scene.overlay().showText(110)
                .text("resourceful_refinement.ponder.wadding.text_2")
                .pointAt(util.vector().topOf(waddingPos));
        scene.idle(40);
        scene.overlay().showControls(util.vector().topOf(waddingPos), Pointing.DOWN, 30).rightClick().withItem(new ItemStack(ModBlocks.WADDING_BLOCK.get()));
        scene.idle(15);
        scene.world().setBlock(waddingPos, wadding, false);
        scene.idle(5);
        scene.world().replaceBlocks(waterSegment, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlock(waddingPos, dampWadding, false);
        scene.effects().emitParticles(util.vector().topOf(waddingPos),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.SPLASH, Vec3.ZERO), 10, 4);
        scene.idle(70);


        // --- Page 3: Damp Wadding ---
        scene.addKeyframe();
        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.wadding.text_3")
                .pointAt(waddingPos.getCenter());
        PonderUtils.idleAfterText(scene, 90);


        // --- Page 4: Drying ---
        scene.addKeyframe();
        scene.world().hideSection(poolSegment, Direction.UP);
        scene.idle(20);
        ElementLink<WorldSectionElement> depotLink = scene.world().showIndependentSection(depotSegment, Direction.DOWN);
        scene.world().moveSection(depotLink, pressOffset, 0);
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(ModBlocks.DAMP_WADDING_BLOCK.get()));
        scene.idle(10);
        ElementLink<WorldSectionElement> pressLink = scene.world().showIndependentSection(pressSegment, Direction.DOWN);
        scene.world().moveSection(pressLink, pressOffset, 0);
        scene.idle(PonderUtils.LEAD_IN);

        scene.overlay().showText(90)
                .text("resourceful_refinement.ponder.wadding.text_4")
                .pointAt(waddingPos.getCenter());
        scene.world().setKineticSpeed(pressSegment, 32);
        scene.idle(20);
        press(scene, pressPos, PressingBehaviour.Mode.BELT);
        scene.idle(30);
        scene.world().removeItemsFromBelt(depotPos);
        scene.world().createItemOnBeltLike(depotPos, Direction.UP, new ItemStack(ModBlocks.WADDING_BLOCK.get()));
        scene.effects().emitParticles(util.vector().topOf(waddingPos),
                scene.effects().particleEmitterWithinBlockSpace(ParticleTypes.SPLASH, Vec3.ZERO), 6, 3);
        scene.idle(60);


        scene.markAsFinished();
    }

    /** Sets a plant to the given height, with the right sprite for each section. */
    private static void setPlant(CreateSceneBuilder scene, BlockPos base, int height) {
        BlockState jute = ModBlocks.JUTE.get().defaultBlockState();
        for (int i = 0; i < height; i++) {
            scene.world().setBlock(base.above(i), jute.setValue(JuteBlock.PART, JutePart.of(i > 0, i < height - 1)), false);
        }
    }

    /** Breaks everything above the base of a full plant, and drops two stalks beside it. */
    private static List<ElementLink<EntityElement>> harvest(CreateSceneBuilder scene, BlockPos base, ItemStack stalks) {
        scene.world().destroyBlock(base.above());
        scene.world().destroyBlock(base.above(2));
        setPlant(scene, base, 1);
        return List.of(dropItem(scene, base.getCenter().add(0.1, 0.8, -0.8), stalks), dropItem(scene, base.getCenter().add(-0.3, 1.3, -0.9), stalks));
    }

    private static ElementLink<EntityElement> dropItem(CreateSceneBuilder scene, Vec3 pos, ItemStack stack) {
        return scene.world().createItemEntity(pos, Vec3.ZERO, stack);
    }

    /** Lays an item flat on a crafting table. {@code column} and {@code row} count grid cells from its middle. */
    private static ElementLink<EntityElement> layOnTable(CreateSceneBuilder scene, BlockPos table, ItemStack stack, double column, double row, float scale) {
        Vec3 pos = Vec3.atBottomCenterOf(table).add(-column * scale * 1.1, 1.02, -row * scale * 1.1);      // reads upright from the camera
        return PonderUtils.spawnItemDisplay(scene, stack, pos, scale, Axis.XP.rotationDegrees(90));
    }

    private static void press(CreateSceneBuilder scene, BlockPos pos, PressingBehaviour.Mode mode) {
        scene.world().modifyBlockEntity(pos, MechanicalPressBlockEntity.class, be -> be.getPressingBehaviour().start(mode));
    }

    private static void fillBasin(CreateSceneBuilder scene, BlockPos pos, ItemStack... items) {
        scene.world().modifyBlockEntity(pos, BasinBlockEntity.class, be -> {
            for (int i = 0; i < items.length; i++) be.getInputInventory().setStackInSlot(i, items[i].copy());
            be.sendData();
        });
    }

    /** Uses up everything in a basin, including its fluid. */
    private static void emptyBasin(CreateSceneBuilder scene, BlockPos pos) {
        scene.world().modifyBlockEntity(pos, BasinBlockEntity.class, be -> {
            for (int i = 0; i < be.getInputInventory().getSlots(); i++) be.getInputInventory().setStackInSlot(i, ItemStack.EMPTY);
            be.inputTank.getPrimaryHandler().setFluid(FluidStack.EMPTY);
            be.sendData();
        });
    }
}
