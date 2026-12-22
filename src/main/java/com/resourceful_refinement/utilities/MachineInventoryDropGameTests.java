package com.resourceful_refinement.utilities;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlock;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity;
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
import com.resourceful_refinement.content.refinery.RefineryStructureHelper;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Breaks each machine with items inside and checks they all drop, exactly once: by a structure block, by the
 * controller, and by a controller that is not assembled (older versions left items in it after disassembly).
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class MachineInventoryDropGameTests {
    /** One per slot. None of them is part of any machine, so whatever is found came from an inventory. */
    private static final Item[] CONTENTS = {Items.DIAMOND, Items.EMERALD, Items.APPLE, Items.BONE, Items.STRING, Items.PAPER};
    private static final int COUNT = 37;

    private MachineInventoryDropGameTests() {}

    // ---- Bucket Excavator ----

    @GameTest(template = "empty")
    public static void bucketExcavatorDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 8);
        helper.setBlock(pos, ModBlocks.BUCKET_EXCAVATOR.get().defaultBlockState().setValue(BucketExcavatorBlock.FACING, Direction.NORTH));
        BucketExcavatorBlockEntity excavator = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, excavator.outputInv);
        helper.succeed();
    }

    // ---- Drill Pylon ----

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BlockPos head = new BlockPos(8, 2, 8);
        breakAndCheck(helper, head.offset(1, DrillPylonHeadBlockEntity.BODY_TOP_Y, 1), drillPylon(helper, head, true).outputInv);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillPylonDropsItemsWhenHeadBreaks(GameTestHelper helper) {
        BlockPos head = new BlockPos(8, 2, 8);
        breakAndCheck(helper, head, drillPylon(helper, head, true).outputInv);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unassembledDrillPylonHeadDropsItems(GameTestHelper helper) {
        BlockPos head = new BlockPos(8, 2, 8);
        breakAndCheck(helper, head, drillPylon(helper, head, false).outputInv);
        helper.succeed();
    }

    // ---- Cyclotron ----

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 6);
        CyclotronControllerBlockEntity cyclotron = cyclotron(helper, pos, true);
        breakAndCheck(helper, pos.south(2).above(), cyclotron.inputInv, cyclotron.outputInv);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cyclotronDropsItemsWhenControllerBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 6);
        CyclotronControllerBlockEntity cyclotron = cyclotron(helper, pos, true);
        breakAndCheck(helper, pos, cyclotron.inputInv, cyclotron.outputInv);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unassembledCyclotronControllerDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 6);
        CyclotronControllerBlockEntity cyclotron = cyclotron(helper, pos, false);
        breakAndCheck(helper, pos, cyclotron.inputInv, cyclotron.outputInv);
        helper.succeed();
    }

    // ---- Fluid Refinery ----

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenStructureBreaks(GameTestHelper helper) {
        BlockPos port = new BlockPos(8, 2, 6);
        RefineryAccessPortBlockEntity refinery = refinery(helper, port, true);
        breakAndCheck(helper, port.offset(1, 1, 1), refinery.itemInput, refinery.fuelSlot);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refineryDropsItemsWhenBlenderBreaks(GameTestHelper helper) {
        BlockPos port = new BlockPos(8, 2, 6);
        RefineryAccessPortBlockEntity refinery = refinery(helper, port, true);
        breakAndCheck(helper, port.offset(0, 2, 1), refinery.itemInput, refinery.fuelSlot);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void refineryDropsItemsAndFilterWhenAccessPortBreaks(GameTestHelper helper) {
        BlockPos port = new BlockPos(8, 2, 6);
        RefineryAccessPortBlockEntity refinery = refinery(helper, port, true);
        BlockEntityBehaviour.get(refinery, FilteringBehaviour.TYPE).setFilter(new ItemStack(AllItems.FILTER.get()));
        breakAndCheck(helper, port, refinery.itemInput, refinery.fuelSlot);
        require(count(helper, AllItems.FILTER.get()) == 1, "the filter item should drop once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unassembledRefineryAccessPortDropsItems(GameTestHelper helper) {
        BlockPos port = new BlockPos(8, 2, 6);
        RefineryAccessPortBlockEntity refinery = refinery(helper, port, false);
        breakAndCheck(helper, port, refinery.itemInput, refinery.fuelSlot);
        helper.succeed();
    }

    // ---- Distillery ----

    @GameTest(template = "empty")
    public static void distilleryDropsItemsAndFilter(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.DISTILLERY.get());
        DistilleryBlockEntity distillery = helper.getBlockEntity(pos);
        BlockEntityBehaviour.get(distillery, FilteringBehaviour.TYPE).setFilter(new ItemStack(AllItems.FILTER.get()));
        breakAndCheck(helper, pos, distillery.inputInv);
        require(count(helper, AllItems.FILTER.get()) == 1, "the filter item should drop once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stackedDistilleryDropsItemsWhenBottomBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        for (int y = 0; y < 3; y++) helper.setBlock(pos.above(y), ModBlocks.DISTILLERY.get());
        DistilleryBlockEntity distillery = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, distillery.inputInv);
        helper.succeed();
    }

    // ---- Mechanical Sieve ----

    @GameTest(template = "empty")
    public static void sieveDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.MECHANICAL_SIEVE.get());
        MechanicalFluidSieveBlockEntity sieve = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, sieve.outputInv);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stackedSieveDropsItemsWhenBottomBreaks(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        for (int y = 0; y < 3; y++) helper.setBlock(pos.above(y), ModBlocks.MECHANICAL_SIEVE.get());
        MechanicalFluidSieveBlockEntity sieve = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, sieve.outputInv);
        helper.succeed();
    }

    // ---- Mechanical Forge Mould ----

    @GameTest(template = "empty")
    public static void forgeMouldDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 4, 8);
        helper.setBlock(pos, ModBlocks.MECHANICAL_FORGE_MOULD.get());
        MechanicalForgeMouldBlockEntity mould = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, mould.inputInv);
        helper.succeed();
    }

    // ---- Milking Station ----

    @GameTest(template = "empty")
    public static void milkingStationDropsItems(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        helper.setBlock(pos, ModBlocks.MILKING_STATION.get());
        MilkingStationBlockEntity station = helper.getBlockEntity(pos);
        breakAndCheck(helper, pos, station.outputInv);
        helper.succeed();
    }

    // ---- Helpers ----

    /** Fills the inventories, breaks the block, and checks that everything dropped once and lies in the open. */
    private static void breakAndCheck(GameTestHelper helper, BlockPos toBreak, IItemHandlerModifiable... inventories) {
        int filled = 0;
        for (IItemHandlerModifiable inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                inventory.setStackInSlot(slot, new ItemStack(CONTENTS[filled++], COUNT));
            }
        }
        int slots = filled;
        helper.getLevel().destroyBlock(helper.absolutePos(toBreak), false);

        for (IItemHandler inventory : inventories) {
            for (int slot = 0; slot < inventory.getSlots(); slot++) {
                require(inventory.getStackInSlot(slot).isEmpty(), "slot " + slot + " should be empty after the machine broke");
            }
        }
        checkDrops(helper, slots);
        for (ItemEntity item : helper.getEntities(net.minecraft.world.entity.EntityType.ITEM)) {
            BlockPos at = item.blockPosition();
            require(!helper.getLevel().getBlockState(at).isCollisionShapeFullBlock(helper.getLevel(), at),
                    item.getItem() + " dropped inside a solid block");
        }
        // Whatever is left of the machine must not drop anything a second time
        BlockPos.betweenClosedStream(new BlockPos(4, 1, 4), new BlockPos(12, 8, 12)).map(BlockPos::immutable).forEach(pos ->
                helper.getLevel().destroyBlock(helper.absolutePos(pos), false));
        checkDrops(helper, slots);
    }

    private static void checkDrops(GameTestHelper helper, int slots) {
        for (int i = 0; i < slots; i++) {
            int dropped = count(helper, CONTENTS[i]);
            require(dropped == COUNT, "expected " + COUNT + " " + CONTENTS[i] + " to drop, got " + dropped);
        }
    }

    private static int count(GameTestHelper helper, Item item) {
        return helper.getEntities(net.minecraft.world.entity.EntityType.ITEM).stream()
                .filter(entity -> entity.getItem().is(item)).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static DrillPylonHeadBlockEntity drillPylon(GameTestHelper helper, BlockPos head, boolean assemble) {
        helper.setBlock(head.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState());
        ((CrystalFissureBudBlockEntity) helper.getBlockEntity(head.below())).setSourceItem(Items.QUARTZ);
        helper.setBlock(head, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState().setValue(DrillPylonHeadBlock.FACING, Direction.DOWN));
        DrillPylonHeadBlockEntity pylon = helper.getBlockEntity(head);
        if (!assemble) return pylon;

        for (int y = DrillPylonHeadBlockEntity.BODY_BOTTOM_Y; y <= DrillPylonHeadBlockEntity.BODY_TOP_Y; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.setBlock(head.offset(dx, y, dz), dx == 0 && dz == 0
                            ? AllBlocks.GEARBOX.getDefaultState() : AllBlocks.BRASS_CASING.getDefaultState());
                }
            }
        }
        for (int y = DrillPylonHeadBlockEntity.LEG_BOTTOM_Y; y <= DrillPylonHeadBlockEntity.LEG_TOP_Y; y++) {
            for (int dx : new int[]{-2, 2}) {
                for (int dz : new int[]{-2, 2}) helper.setBlock(head.offset(dx, y, dz), AllBlocks.METAL_GIRDER.getDefaultState());
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(Direction.SOUTH.toYRot());
        var result = pylon.tryAssemble(player);
        require(result.success(), "the pylon should assemble: " + result.reason());
        return pylon;
    }

    /** Faces north, so the structure extends to the south: output cap, one coil slice, input cap. */
    private static CyclotronControllerBlockEntity cyclotron(GameTestHelper helper, BlockPos pos, boolean assemble) {
        helper.setBlock(pos, ModBlocks.CYCLOTRON_CONTROLLER.get().defaultBlockState()
                .setValue(CyclotronControllerBlock.FACING, Direction.NORTH));
        CyclotronControllerBlockEntity controller = helper.getBlockEntity(pos);
        if (!assemble) return controller;

        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                boolean centre = x == 0 && y == 0;
                BlockState plating = ModBlocks.DURASTEEL_PLATING.get().defaultBlockState();
                if (!centre) {
                    helper.setBlock(pos.offset(x, y, 0), plating);
                    helper.setBlock(pos.offset(x, y, 1), ModBlocks.HEAVY_PLATE_SHIELDING.get().defaultBlockState());
                }
                helper.setBlock(pos.offset(x, y, 2), x == 0 || y == 0 ? plating
                        : y == 1 ? AllBlocks.ITEM_VAULT.getDefaultState() : AllBlocks.FLUID_TANK.getDefaultState());
            }
        }
        var result = controller.tryAssemble();
        require(result.success(), "the cyclotron should assemble: " + result.reason());
        return controller;
    }

    /** Faces north, so the structure extends to the south. Three layers high. */
    private static RefineryAccessPortBlockEntity refinery(GameTestHelper helper, BlockPos port, boolean assemble) {
        helper.setBlock(port, ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState()
                .setValue(RefineryAccessPortBlock.FACING, Direction.NORTH));
        if (assemble) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = 0; dz <= 2; dz++) {
                    boolean corner = dx != 0 && dz != 1;
                    boolean centre = dx == 0 && dz == 1;
                    if (dx != 0 || dz != 0) {
                        helper.setBlock(port.offset(dx, 0, dz), corner
                                ? AllBlocks.BLAZE_BURNER.getDefaultState() : AllBlocks.COPPER_CASING.getDefaultState());
                    }
                    BlockState middle = centre ? ModBlocks.BLENDER_BLADE.get().defaultBlockState() : Blocks.GLASS.defaultBlockState();
                    helper.setBlock(port.offset(dx, 1, dz), middle);
                    helper.setBlock(port.offset(dx, 2, dz), !corner ? middle
                            : dz == 0 ? AllBlocks.ITEM_VAULT.getDefaultState() : AllBlocks.FLUID_TANK.getDefaultState());
                }
            }
            var result = RefineryStructureHelper.tryAssemble(helper.getLevel(), helper.absolutePos(port), Direction.NORTH);
            require(result.success(), "the refinery should assemble: " + result.reason());
        }
        return helper.getBlockEntity(port);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
