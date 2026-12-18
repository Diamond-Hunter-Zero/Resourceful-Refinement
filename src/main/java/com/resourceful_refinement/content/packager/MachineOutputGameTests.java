package com.resourceful_refinement.content.packager;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlock;
import com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity;
import com.resourceful_refinement.content.drill_pylon.CrystalFissureBudBlockEntity;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlock;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlock;
import com.resourceful_refinement.content.sieve.MechanicalFluidSieveBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.logistics.funnel.FunnelBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.List;

/**
 * Runs each powered machine while a hopper tries to push junk into its output: the junk must stay out, the machine
 * must still fill its output, and a funnel must still be able to empty it.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class MachineOutputGameTests {
    private static final Item JUNK = Items.DIRT;

    private MachineOutputGameTests() {}

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void sieveOutputIsExtractOnly(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 2, 8);
        placeMotor(helper, pos.below(), Direction.UP);
        helper.setBlock(pos, ModBlocks.MECHANICAL_SIEVE.get().defaultBlockState()
                .setValue(MechanicalFluidSieveBlock.FACING, Direction.NORTH));
        MechanicalFluidSieveBlockEntity sieve = helper.getBlockEntity(pos);
        helper.onEachTick(() -> {
            sieve.inputTank.fill(new FluidStack(ModFluids.PURIFIED_DURASTEEL.source.get(), 1_000), IFluidHandler.FluidAction.EXECUTE);
            sieve.outputTank.drain(1_000, IFluidHandler.FluidAction.EXECUTE);
        });

        Item zinc = AllItems.ZINC_NUGGET.get();
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        checkOutput(helper, pos, Direction.NORTH, List.of(zinc))
                // Emptying it by hand still works too
                .thenExecute(() -> helper.setBlock(pos.north(), Blocks.AIR))
                .thenWaitUntil(() -> require(sieve.outputInv.getStackInSlot(0).is(zinc), "the sieve should keep producing"))
                .thenExecute(() -> {
                    BlockPos absolute = helper.absolutePos(pos);
                    helper.getLevel().getBlockState(absolute).useItemOn(ItemStack.EMPTY, helper.getLevel(), player,
                            InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.NORTH, absolute, false));
                    require(player.getInventory().countItem(zinc) > 0, "an empty hand should take the sieve's output");
                    require(sieve.outputInv.getStackInSlot(0).isEmpty(), "the sieve's output should be empty once taken");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void bucketExcavatorOutputIsExtractOnly(GameTestHelper helper) {
        BlockPos pos = new BlockPos(8, 3, 8);
        helper.setBlock(pos, ModBlocks.BUCKET_EXCAVATOR.get().defaultBlockState()
                .setValue(BucketExcavatorBlock.FACING, Direction.NORTH));
        placeMotor(helper, pos.east(), Direction.WEST);
        for (int distance = 1; distance <= 3; distance++) helper.setBlock(pos.north(distance), Blocks.STONE);
        require(helper.getBlockEntity(pos) instanceof BucketExcavatorBlockEntity, "excavator block entity missing");

        checkOutput(helper, pos, Direction.SOUTH, List.of(Items.COBBLESTONE, Items.FLINT)).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void drillPylonOutputIsExtractOnly(GameTestHelper helper) {
        BlockPos head = new BlockPos(8, 2, 8);
        helper.setBlock(head.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState());
        ((CrystalFissureBudBlockEntity) helper.getBlockEntity(head.below())).setSourceItem(Items.QUARTZ);
        helper.setBlock(head, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState()
                .setValue(DrillPylonHeadBlock.FACING, Direction.DOWN));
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
        DrillPylonHeadBlockEntity pylon = helper.getBlockEntity(head);
        var result = pylon.tryAssemble(player);
        require(result.success(), "the pylon should assemble: " + result.reason());
        placeMotor(helper, head.above(DrillPylonHeadBlockEntity.KINETIC_Y).east(2), Direction.WEST);

        BlockPos output = head.above(DrillPylonHeadBlockEntity.OUTPUT_Y).relative(pylon.getFront());
        checkOutput(helper, output, pylon.getFront(), List.of(Items.QUARTZ)).thenSucceed();
    }

    private static GameTestSequence checkOutput(GameTestHelper helper, BlockPos pos, Direction side, List<Item> products) {
        BlockPos beside = pos.relative(side);
        helper.setBlock(beside, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, side.getOpposite()));
        HopperBlockEntity hopper = helper.getBlockEntity(beside);
        hopper.setItem(0, new ItemStack(JUNK, 5));

        return helper.startSequence()
                .thenExecuteAfter(20, () -> {
                    IItemHandler output = output(helper, pos, side);
                    require(hopper.getItem(0).getCount() == 5, "a hopper should not push items into the output");
                    BlockPos absolute = helper.absolutePos(pos);
                    BlockState state = helper.getLevel().getBlockState(absolute);
                    require(UnpackingHandler.REGISTRY.get(state) == null && !UnpackingHandler.DEFAULT.unpack(helper.getLevel(),
                            absolute, state, side, new java.util.ArrayList<>(List.of(new ItemStack(JUNK, 5))), null, true),
                            "a packager should not unpack into the output");
                    require(output.getSlots() > 0, "the output should still have slots");
                })
                .thenWaitUntil(() -> require(find(output(helper, pos, side), products) >= 0, "the machine should fill its output"))
                .thenExecute(() -> {
                    IItemHandler output = output(helper, pos, side);
                    require(hopper.getItem(0).getCount() == 5, "the hopper should still hold all its items");
                    // Not even more of what is already there
                    ItemStack more = output.getStackInSlot(find(output, products)).copyWithCount(1);
                    for (int slot = 0; slot < output.getSlots(); slot++) {
                        require(!output.getStackInSlot(slot).is(JUNK), "no junk should be in the output");
                        require(output.insertItem(slot, more.copy(), false).getCount() == 1, "the output should refuse matching items");
                    }
                    hopper.clearContent();
                    helper.setBlock(beside, AllBlocks.ANDESITE_FUNNEL.getDefaultState()
                            .setValue(FunnelBlock.FACING, side).setValue(FunnelBlock.EXTRACTING, true));
                })
                .thenWaitUntil(() -> helper.assertItemEntityPresent(products.get(0), beside, 3));
    }

    private static IItemHandler output(GameTestHelper helper, BlockPos pos, Direction side) {
        IItemHandler output = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(pos), side);
        require(output != null, "the machine should expose its output");
        return output;
    }

    private static int find(IItemHandler inventory, List<Item> items) {
        for (int slot = 0; slot < inventory.getSlots(); slot++) {
            if (items.contains(inventory.getStackInSlot(slot).getItem())) return slot;
        }
        return -1;
    }

    private static void placeMotor(GameTestHelper helper, BlockPos pos, Direction facing) {
        helper.setBlock(pos, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, facing));
        ScrollValueBehaviour speed = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(pos), ScrollValueBehaviour.TYPE);
        require(speed != null, "creative motor speed behaviour missing");
        speed.setValue(256);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
