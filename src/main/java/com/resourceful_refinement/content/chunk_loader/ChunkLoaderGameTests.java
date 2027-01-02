package com.resourceful_refinement.content.chunk_loader;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.fuel_tank.FuelTankBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModFluids;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class ChunkLoaderGameTests {
    private static final BlockPos MOTOR = new BlockPos(1, 1, 1);
    private static final BlockPos LOADER = MOTOR.above();

    private ChunkLoaderGameTests() {}

    @GameTest(template = "empty")
    public static void basicLoaderExposesFuelPortOnlyOnTop(GameTestHelper helper) {
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.BASIC_CHUNK_LOADER.get().defaultBlockState());
        BlockPos pos = helper.absolutePos(LOADER);
        IFluidHandler top = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.UP);
        require(top != null, "the basic loader should expose its tank on its local-top face");
        require(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.NORTH) == null,
                "the basic loader must not expose its tank on a side face");
        require(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, pos, Direction.DOWN) == null,
                "the bottom face is the kinetic input, not a fluid port");
        require(top.fill(new FluidStack(Fluids.WATER, 100), IFluidHandler.FluidAction.EXECUTE) == 0,
                "non-fuel fluids must be rejected");
        require(top.fill(new FluidStack(ModFluids.CATALYSED_CARBORAX.source.get(), 2_000),
                IFluidHandler.FluidAction.EXECUTE) == ChunkLoaderBlockEntity.TANK_CAPACITY,
                "carborax fuel should fill the 1000 mB tank");
        require(loader.getLuxSocketNode(Direction.UP) == null, "the basic loader has no Lux Socket");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void advancedLoaderExposesLuxSocketOnlyOnTop(GameTestHelper helper) {
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.ADVANCED_CHUNK_LOADER.get().defaultBlockState());
        require(loader.getLuxSocketNode(Direction.UP) == loader, "the advanced loader's Lux Socket is its top face");
        require(loader.getLuxSocketNode(Direction.EAST) == null, "no Lux Socket on side faces");
        require(helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(LOADER),
                Direction.UP) == null, "the advanced loader has no fluid port");
        require(loader.getAllocatedLux() == ChunkLoaderBlockEntity.REQUIRED_LUX, "the advanced loader reserves 1 Lux");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void fuelledBasicLoaderRunsAndHoldsTickets(GameTestHelper helper) {
        placeMotor(helper, 64);
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.BASIC_CHUNK_LOADER.get().defaultBlockState());
        loader.tank.fill(new FluidStack(ModFluids.CATALYSED_CARBORAX.source.get(), 10), IFluidHandler.FluidAction.EXECUTE);
        helper.succeedWhen(() -> {
            helper.assertTrue(loader.getStatus() == ChunkLoaderBlockEntity.Status.OPERATIONAL,
                    "a fuelled loader at 64 RPM should run, but was " + loader.getStatus());
            helper.assertTrue(loader.getTicketRadius() == ChunkLoaderTier.BASIC.radius(),
                    "a running basic loader should hold its configured chunk square");
            helper.assertTrue(loader.tank.getFluidAmount() < 10, "a running loader should burn fuel");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void unfuelledBasicLoaderHoldsNoTickets(GameTestHelper helper) {
        placeMotor(helper, 64);
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.BASIC_CHUNK_LOADER.get().defaultBlockState());
        helper.succeedWhen(() -> {
            helper.assertTrue(loader.getStatus() == ChunkLoaderBlockEntity.Status.NO_FUEL,
                    "an empty loader at speed should report no fuel, but was " + loader.getStatus());
            helper.assertTrue(loader.getTicketRadius() == -1, "a stopped loader must hold no tickets");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void slowLoaderDoesNotBurnFuel(GameTestHelper helper) {
        placeMotor(helper, 32);
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.BASIC_CHUNK_LOADER.get().defaultBlockState());
        loader.tank.fill(new FluidStack(ModFluids.CATALYSED_CARBORAX.source.get(), 10), IFluidHandler.FluidAction.EXECUTE);
        helper.runAfterDelay(60, () -> {
            helper.assertTrue(loader.getStatus() == ChunkLoaderBlockEntity.Status.NEEDS_SPEED,
                    "a loader below 64 RPM should not run, but was " + loader.getStatus());
            helper.assertTrue(loader.tank.getFluidAmount() == 10, "a stopped loader must not burn fuel");
            helper.assertTrue(loader.getTicketRadius() == -1, "a stopped loader must hold no tickets");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void unlinkedAdvancedLoaderReportsNoLux(GameTestHelper helper) {
        placeMotor(helper, 64);
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.ADVANCED_CHUNK_LOADER.get().defaultBlockState());
        helper.succeedWhen(() -> {
            helper.assertTrue(loader.getStatus() == ChunkLoaderBlockEntity.Status.NO_LUX,
                    "an unlinked advanced loader should report no Lux, but was " + loader.getStatus());
            helper.assertTrue(loader.getTicketRadius() == -1, "a stopped loader must hold no tickets");
        });
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void fuelTankFeedsBasicLoaderThroughTopFace(GameTestHelper helper) {
        ChunkLoaderBlockEntity loader = placeLoader(helper, ModBlocks.BASIC_CHUNK_LOADER.get().defaultBlockState());
        FuelTankBlockEntity above = placeFuelTank(helper, LOADER.above());
        FuelTankBlockEntity beside = placeFuelTank(helper, LOADER.east());
        helper.succeedWhen(() -> {
            helper.assertTrue(loader.tank.getFluidAmount() == ChunkLoaderBlockEntity.TANK_CAPACITY,
                    "a fuel tank on the loader's top face should fill it, but it holds " + loader.tank.getFluidAmount());
            helper.assertTrue(beside.tank.getFluidAmount() == 2_000,
                    "a fuel tank against a side face must not feed the loader");
            helper.assertTrue(above.tank.getFluidAmount() == 1_000, "the top tank should have given exactly 1000 mB");
        });
    }

    private static FuelTankBlockEntity placeFuelTank(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, ModBlocks.FUEL_TANK.get().defaultBlockState());
        if (!(helper.getBlockEntity(pos) instanceof FuelTankBlockEntity tank)) {
            throw new IllegalStateException("fuel tank block entity missing");
        }
        tank.tank.fill(new FluidStack(ModFluids.CATALYSED_CARBORAX.source.get(), 2_000), IFluidHandler.FluidAction.EXECUTE);
        return tank;
    }

    private static ChunkLoaderBlockEntity placeLoader(GameTestHelper helper, BlockState state) {
        helper.setBlock(LOADER, state.setValue(ChunkLoaderBlock.FACING, Direction.UP));
        if (!(helper.getBlockEntity(LOADER) instanceof ChunkLoaderBlockEntity loader)) {
            throw new IllegalStateException("chunk loader block entity missing");
        }
        return loader;
    }

    private static void placeMotor(GameTestHelper helper, int rpm) {
        helper.setBlock(MOTOR, AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.UP));
        ScrollValueBehaviour speed = BlockEntityBehaviour.get(helper.getLevel(), helper.absolutePos(MOTOR),
                ScrollValueBehaviour.TYPE);
        if (speed == null) throw new IllegalStateException("creative motor speed behaviour missing");
        speed.setValue(rpm);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
    }
}
