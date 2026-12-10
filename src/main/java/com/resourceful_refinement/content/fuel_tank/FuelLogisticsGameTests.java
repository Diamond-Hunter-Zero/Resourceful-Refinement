package com.resourceful_refinement.content.fuel_tank;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlock;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementTransporterBlockEntity;
import com.resourceful_refinement.content.plunger.PlungerFluidInteractions;
import com.resourceful_refinement.content.pug.LaunchpadControllerBlock;
import com.resourceful_refinement.content.pug.LaunchpadControllerBlockEntity;
import com.resourceful_refinement.content.pug.LaunchpadStructure;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;

/** Fuel Tank auto-feeding into multiblock fluid ports, and plunger draining through every block of those machines. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class FuelLogisticsGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);

    private FuelLogisticsGameTests() {}

    @GameTest(template = "empty")
    public static void fuelTankFeedsLaunchpadThroughRearProxy(GameTestHelper helper) {
        LaunchpadControllerBlockEntity launchpad = placeLaunchpad(helper);
        // Structure offsets are translation-only, so work them out in test-relative space.
        BlockPos rear = LaunchpadStructure.rearCenter(MACHINE, Direction.NORTH);
        FuelTankBlockEntity feeder = placeFuelTank(helper, rear.south(), ModFluids.CATALYSED_CARBORAX.source.get());
        // A tank beside a non-port proxy must keep its fuel.
        BlockPos sideProxy = LaunchpadStructure.position(MACHINE, Direction.NORTH, 1, 1);
        FuelTankBlockEntity bystander = placeFuelTank(helper, sideProxy.east(), ModFluids.CATALYSED_CARBORAX.source.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(launchpad.getFuelTank().getFluidAmount() == 2_000,
                    "a fuel tank behind the rear-centre proxy should fill the launchpad, but it holds "
                            + launchpad.getFuelTank().getFluidAmount());
            helper.assertTrue(feeder.tank.isEmpty(), "the feeding tank should have emptied into the launchpad");
            helper.assertTrue(bystander.tank.getFluidAmount() == 2_000, "a tank against a non-port proxy must not feed");
        });
    }

    @GameTest(template = "empty")
    public static void fuelTankFeedsTransporterThroughBackFace(GameTestHelper helper) {
        RemoteEntanglementTransporterBlockEntity transporter = placeTransporter(helper);
        FuelTankBlockEntity feeder = placeFuelTank(helper, MACHINE.south(), ModFluids.LIQUID_CHORUS.source.get());
        FuelTankBlockEntity wrongFluid = placeFuelTank(helper, MACHINE.east(), ModFluids.CATALYSED_CARBORAX.source.get());
        helper.succeedWhen(() -> {
            helper.assertTrue(transporter.getTank().getFluidAmount() == RemoteEntanglementTransporterBlockEntity.TANK_CAPACITY,
                    "a Liquid Chorus tank on the back face should fill the transporter, but it holds "
                            + transporter.getTank().getFluidAmount());
            helper.assertTrue(feeder.tank.getFluidAmount() == 2_000 - RemoteEntanglementTransporterBlockEntity.TANK_CAPACITY,
                    "the feeding tank should have given exactly the transporter's capacity");
            helper.assertTrue(wrongFluid.tank.getFluidAmount() == 2_000, "a side tank must not feed the transporter");
        });
    }

    @GameTest(template = "empty")
    public static void plungerDrainsLaunchpadFromEveryBlock(GameTestHelper helper) {
        LaunchpadControllerBlockEntity launchpad = placeLaunchpad(helper);
        List<BlockPos> blocks = new java.util.ArrayList<>(LaunchpadStructure.footprint(launchpad.getBlockPos(), Direction.NORTH));
        blocks.add(launchpad.getBlockPos());
        for (BlockPos pos : blocks) {
            launchpad.getFuelTank().fill(new FluidStack(ModFluids.CATALYSED_CARBORAX.source.get(), 1_000),
                    IFluidHandler.FluidAction.EXECUTE);
            require(PlungerFluidInteractions.hasDrainableFluid(helper.getLevel(), pos, Direction.UP),
                    "plunger should see the launchpad's fuel from " + pos);
            require(PlungerFluidInteractions.tryEmptyBlockTanks(helper.getLevel(), pos, Direction.UP),
                    "plunger should drain the launchpad from " + pos);
            require(launchpad.getFuelTank().isEmpty(), "launchpad tank should be empty after plunging " + pos);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void plungerDrainsTransporterFromEveryBlock(GameTestHelper helper) {
        RemoteEntanglementTransporterBlockEntity transporter = placeTransporter(helper);
        BlockPos controller = transporter.getBlockPos();
        BlockPos chamber = controller.relative(Direction.NORTH);
        for (BlockPos pos : List.of(controller, transporter.tankPos(), chamber, chamber.above())) {
            transporter.getTank().fill(new FluidStack(ModFluids.LIQUID_CHORUS.source.get(), 1_000),
                    IFluidHandler.FluidAction.EXECUTE);
            require(PlungerFluidInteractions.tryEmptyBlockTanks(helper.getLevel(), pos, Direction.UP),
                    "plunger should drain the transporter from " + pos);
            require(transporter.getTank().isEmpty(), "transporter tank should be empty after plunging " + pos);
        }
        helper.succeed();
    }

    private static LaunchpadControllerBlockEntity placeLaunchpad(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.LAUNCHPAD_CONTROLLER.get().defaultBlockState()
                .setValue(LaunchpadControllerBlock.FACING, Direction.NORTH));
        if (!(helper.getBlockEntity(MACHINE) instanceof LaunchpadControllerBlockEntity launchpad)) {
            throw new GameTestAssertException("launchpad controller block entity missing");
        }
        require(launchpad.tryAssemble(), "test launchpad should assemble");
        return launchpad;
    }

    private static RemoteEntanglementTransporterBlockEntity placeTransporter(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER.get().defaultBlockState()
                .setValue(RemoteEntanglementTransporterBlock.FACING, Direction.NORTH));
        if (!(helper.getBlockEntity(MACHINE) instanceof RemoteEntanglementTransporterBlockEntity transporter)) {
            throw new GameTestAssertException("transporter block entity missing");
        }
        require(transporter.tryAssemble(), "test transporter should assemble");
        return transporter;
    }

    private static FuelTankBlockEntity placeFuelTank(GameTestHelper helper, BlockPos pos, Fluid fluid) {
        helper.setBlock(pos, ModBlocks.FUEL_TANK.get().defaultBlockState());
        if (!(helper.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) {
            throw new GameTestAssertException("fuel tank block entity missing");
        }
        tank.tank.fill(new FluidStack(fluid, 2_000), IFluidHandler.FluidAction.EXECUTE);
        return tank;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
