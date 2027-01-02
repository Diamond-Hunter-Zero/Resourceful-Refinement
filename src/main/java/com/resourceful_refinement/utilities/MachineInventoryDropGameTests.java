package com.resourceful_refinement.utilities;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlock;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableFrameGameTests;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlockEntity;
import com.resourceful_refinement.content.distillery.DistilleryBlockEntity;
import com.resourceful_refinement.content.drill_pylon.CrystalFissureBudBlockEntity;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity;
import com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldBlockEntity;
import com.resourceful_refinement.content.milking_station.MilkingStationBlockEntity;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlock;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Breaks each machine with items inside and checks they all drop, exactly once. Buildables are broken by each kind of
 * block they have, and by a controller that is not assembled (older versions left items in it after disassembly).
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class MachineInventoryDropGameTests {
    /** One per slot. None of them is part of any machine, so whatever is found came from an inventory. */
    private static final Item[] CONTENTS = {Items.DIAMOND, Items.EMERALD, Items.APPLE, Items.BONE, Items.STRING, Items.PAPER};
    private static final int COUNT = 37;
    private static final BlockPos CONTROLLER = new BlockPos(8, 3, 6);
    /** Long enough for items to land. */
    private static final int SETTLE_TICKS = 40;

    private MachineInventoryDropGameTests() {}

    // ---- Bucket Excavator ----

    @GameTest(template = "empty")
    public static void bucketExcavatorDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 8);
        helper.setBlock(pos, ModBlocks.BUCKET_EXCAVATOR.get().defaultBlockState().setValue(BucketExcavatorBlock.FACING, Direction.NORTH));
        BucketExcavatorBlockEntity excavator = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), excavator.outputInv);
    }

    // ---- Drill Pylon ----

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.DRILL_PYLON.get());
        DrillPylonHeadBlockEntity drillPylon = controller(context);
        breakAndCheck(helper, cell(context, CellKind.PROXY), drillPylon.outputInv);
    }

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenShaftInputBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.DRILL_PYLON.get());
        DrillPylonHeadBlockEntity drillPylon = controller(context);
        breakAndCheck(helper, cell(context, CellKind.KINETIC), drillPylon.outputInv);
    }

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenControllerBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.DRILL_PYLON.get());
        DrillPylonHeadBlockEntity drillPylon = controller(context);
        breakAndCheck(helper, cell(context, CellKind.CONTROLLER), drillPylon.outputInv);
    }

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenReplaced(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.DRILL_PYLON.get());
        DrillPylonHeadBlockEntity drillPylon = controller(context);
        checkDropsAfter(helper, () -> context.level().setBlock(cell(context, CellKind.PROXY), Blocks.STONE.defaultBlockState(), 3), drillPylon.outputInv);
    }

    @GameTest(template = "empty")
    public static void unassembledDrillPylonHeadDropsItems(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState().setValue(DrillPylonHeadBlock.FACING, Direction.DOWN));
        DrillPylonHeadBlockEntity drillPylon = helper.getBlockEntity(CONTROLLER);
        breakAndCheck(helper, helper.absolutePos(CONTROLLER), drillPylon.outputInv);
    }

    // ---- Cyclotron ----

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.CYCLOTRON_FORGE.get());
        CyclotronControllerBlockEntity cyclotron = controller(context);
        breakAndCheck(helper, cell(context, CellKind.PROXY), cyclotron.inputInv, cyclotron.outputInv);
    }

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenShaftInputBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.CYCLOTRON_FORGE.get());
        CyclotronControllerBlockEntity cyclotron = controller(context);
        breakAndCheck(helper, cell(context, CellKind.KINETIC), cyclotron.inputInv, cyclotron.outputInv);
    }

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenControllerBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.CYCLOTRON_FORGE.get());
        CyclotronControllerBlockEntity cyclotron = controller(context);
        breakAndCheck(helper, cell(context, CellKind.CONTROLLER), cyclotron.inputInv, cyclotron.outputInv);
    }

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenReplaced(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.CYCLOTRON_FORGE.get());
        CyclotronControllerBlockEntity cyclotron = controller(context);
        checkDropsAfter(helper, () -> context.level().setBlock(cell(context, CellKind.PROXY), Blocks.STONE.defaultBlockState(), 3), cyclotron.inputInv, cyclotron.outputInv);
    }

    @GameTest(template = "empty")
    public static void unassembledCyclotronControllerDropsItems(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.CYCLOTRON_CONTROLLER.get().defaultBlockState().setValue(CyclotronControllerBlock.FACING, Direction.NORTH));
        CyclotronControllerBlockEntity cyclotron = helper.getBlockEntity(CONTROLLER);
        breakAndCheck(helper, helper.absolutePos(CONTROLLER), cyclotron.inputInv, cyclotron.outputInv);
    }

    // ---- Fluid Refinery ----

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.FLUID_REFINERY.get());
        RefineryAccessPortBlockEntity refinery = controller(context);
        breakAndCheck(helper, cell(context, CellKind.PROXY), refinery.itemInput, refinery.fuelSlot);
    }

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenBlenderBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.FLUID_REFINERY.get());
        RefineryAccessPortBlockEntity refinery = controller(context);
        breakAndCheck(helper, cell(context, CellKind.KINETIC), refinery.itemInput, refinery.fuelSlot);
    }

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenAccessPortBreaks(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.FLUID_REFINERY.get());
        RefineryAccessPortBlockEntity refinery = controller(context);
        breakAndCheck(helper, cell(context, CellKind.CONTROLLER), refinery.itemInput, refinery.fuelSlot);
    }

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenReplaced(GameTestHelper helper) {
        BuildableContext context = assemble(helper, ModBuildables.FLUID_REFINERY.get());
        RefineryAccessPortBlockEntity refinery = controller(context);
        checkDropsAfter(helper, () -> context.level().setBlock(cell(context, CellKind.PROXY), Blocks.STONE.defaultBlockState(), 3), refinery.itemInput, refinery.fuelSlot);
    }

    @GameTest(template = "empty")
    public static void unassembledRefineryAccessPortDropsItems(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState().setValue(RefineryAccessPortBlock.FACING, Direction.NORTH));
        RefineryAccessPortBlockEntity refinery = helper.getBlockEntity(CONTROLLER);
        breakAndCheck(helper, helper.absolutePos(CONTROLLER), refinery.itemInput, refinery.fuelSlot);
    }

    @GameTest(template = "empty")
    public static void refineryDropsFilterOnceWhenStructureBreaks(GameTestHelper helper) {
        refineryDropsFilterOnce(helper, CellKind.PROXY);
    }

    @GameTest(template = "empty")
    public static void refineryDropsFilterOnceWhenAccessPortBreaks(GameTestHelper helper) {
        refineryDropsFilterOnce(helper, CellKind.CONTROLLER);
    }

    private static void refineryDropsFilterOnce(GameTestHelper helper, CellKind kind) {
        BuildableContext context = assemble(helper, ModBuildables.FLUID_REFINERY.get());
        RefineryAccessPortBlockEntity refinery = controller(context);
        installFilter(refinery);
        breakAndCheck(helper, cell(context, kind), refinery.itemInput, refinery.fuelSlot);
        requireOneFilter(helper);
    }

    @GameTest(template = "empty")
    public static void unassembledRefineryAccessPortDropsFilter(GameTestHelper helper) {
        helper.setBlock(CONTROLLER, ModBlocks.REFINERY_ACCESS_PORT.get());
        RefineryAccessPortBlockEntity refinery = helper.getBlockEntity(CONTROLLER);
        installFilter(refinery);
        breakAndCheck(helper, helper.absolutePos(CONTROLLER), refinery.itemInput, refinery.fuelSlot);
        requireOneFilter(helper);
    }

    // ---- Distillery ----

    @GameTest(template = "empty")
    public static void distilleryDropsItemsAndFilter(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.DISTILLERY.get());
        DistilleryBlockEntity distillery = helper.getBlockEntity(pos);
        installFilter(distillery);
        breakAndCheck(helper, helper.absolutePos(pos), distillery.inputInv);
        requireOneFilter(helper);
    }

    @GameTest(template = "empty")
    public static void stackedDistilleryDropsItemsWhenBottomBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        for (int y = 0; y < 3; y++) helper.setBlock(pos.above(y), ModBlocks.DISTILLERY.get());
        DistilleryBlockEntity distillery = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), distillery.inputInv);
    }

    // ---- Mechanical Sieve ----

    @GameTest(template = "empty")
    public static void sieveDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.MECHANICAL_SIEVE.get());
        MechanicalFluidSieveBlockEntity sieve = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), sieve.outputInv);
    }

    @GameTest(template = "empty")
    public static void stackedSieveDropsItemsWhenBottomBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        for (int y = 0; y < 3; y++) helper.setBlock(pos.above(y), ModBlocks.MECHANICAL_SIEVE.get());
        MechanicalFluidSieveBlockEntity sieve = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), sieve.outputInv);
    }

    // ---- Mechanical Forge Mould ----

    @GameTest(template = "empty")
    public static void forgeMouldDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 4, 8);
        helper.setBlock(pos, ModBlocks.MECHANICAL_FORGE_MOULD.get());
        MechanicalForgeMouldBlockEntity mould = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), mould.inputInv);
    }

    // ---- Milking Station ----

    @GameTest(template = "empty")
    public static void milkingStationDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.MILKING_STATION.get());
        MilkingStationBlockEntity station = helper.getBlockEntity(pos);
        breakAndCheck(helper, helper.absolutePos(pos), station.outputInv);
    }

    // ---- Helpers ----

    private static void breakAndCheck(GameTestHelper helper, BlockPos toBreak, IItemHandlerModifiable... inventories) {
        checkDropsAfter(helper, () -> helper.getLevel().destroyBlock(toBreak, false), inventories);
    }

    /**
     * Fills the inventories, breaks the machine, and checks that everything drops once and ends up in the open. Ends the
     * test, some time later.
     */
    private static void checkDropsAfter(GameTestHelper helper, Runnable breaking, IItemHandlerModifiable... inventories) {
        // Somewhere for the items to land
        BlockPos.betweenClosed(new BlockPos(0, 0, 0), new BlockPos(15, 0, 15)).forEach(pos -> helper.setBlock(pos, Blocks.STONE));
        int filled = 0;
        for (IItemHandlerModifiable inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                inventory.setStackInSlot(slot, new ItemStack(CONTENTS[filled++], COUNT));
            }
        }
        int slots = filled;
        breaking.run();

        for (IItemHandler inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                require(inventory.getStackInSlot(slot).isEmpty(), "slot " + slot + " should be empty after the machine broke");
            }
        }
        checkDrops(helper, slots);
        requireItemsInTheOpen(helper);
        helper.runAfterDelay(SETTLE_TICKS, () -> {
            checkDrops(helper, slots);
            requireItemsInTheOpen(helper);
            // Whatever is left of the machine, such as its frame, must not drop anything a second time
            BlockPos.betweenClosedStream(new BlockPos(1, 1, 1), new BlockPos(14, 14, 14)).map(BlockPos::immutable).forEach(pos ->
                    helper.getLevel().destroyBlock(helper.absolutePos(pos), false));
            checkDrops(helper, slots);
            helper.succeed();
        });
    }

    private static void requireItemsInTheOpen(GameTestHelper helper) {
        for (ItemEntity item : helper.getEntities(EntityType.ITEM)) {
            require(helper.getLevel().noCollision(item, item.getBoundingBox().deflate(0.01)), item.getItem() + " is stuck inside a block");
        }
    }

    private static void checkDrops(GameTestHelper helper, int slots) {
        for (int i = 0; i < slots; i++) {
            int dropped = count(helper, CONTENTS[i]);
            require(dropped == COUNT, "expected " + COUNT + " " + CONTENTS[i] + " to drop, got " + dropped);
        }
    }

    private static int count(GameTestHelper helper, Item item) {
        return helper.getEntities(EntityType.ITEM).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void installFilter(BlockEntity machine) {
        BlockEntityBehaviour.get(machine, FilteringBehaviour.TYPE).setFilter(new ItemStack(AllItems.FILTER.get()));
    }

    private static void requireOneFilter(GameTestHelper helper) {
        int dropped = count(helper, AllItems.FILTER.get());
        require(dropped == 1, "the filter item should drop once, but dropped " + dropped + " times");
    }

    /** Builds the smallest version of a buildable. It faces north, so it extends to the south. */
    private static BuildableContext assemble(GameTestHelper helper, BuildableDefinition definition) {
        if (definition == ModBuildables.DRILL_PYLON.get()) {
            helper.setBlock(CONTROLLER.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get());
            ((CrystalFissureBudBlockEntity) helper.getBlockEntity(CONTROLLER.below())).setSourceItem(Items.QUARTZ);
        }
        BuildableContext context = new BuildableContext(helper.getLevel(), definition, definition.sizing().min(), Direction.NORTH,
                helper.absolutePos(CONTROLLER));
        BuildableFrameGameTests.build(context);
        return context;
    }

    @SuppressWarnings("unchecked")
    private static <T extends BlockEntity> T controller(BuildableContext context) {
        return (T) context.level().getBlockEntity(context.controller());
    }

    private static BlockPos cell(BuildableContext context, CellKind kind) {
        return context.solidCells().stream().filter(cell -> cell.kind() == kind).findFirst().map(context::worldPos).orElseThrow();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
