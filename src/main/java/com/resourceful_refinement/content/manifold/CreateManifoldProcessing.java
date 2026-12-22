package com.resourceful_refinement.content.manifold;

import com.resourceful_refinement.content.conveyor.ConveyorBlockMover;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

public final class CreateManifoldProcessing {
    public static final int SPOUT_FILL_AMOUNT = 1000;

    private CreateManifoldProcessing() {
    }

    public static boolean isManifold(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof ManifoldBlockEntity;
    }

    public static boolean canEtch(Level level, BlockPos pos) {
        return ManifoldAssemblySession.canApply(level, pos, new ManifoldAssemblyAction.Etching());
    }

    public static boolean etchAndMove(Level level, BlockPos pos, Direction movementDirection) {
        if (!ManifoldAssemblySession.apply(level, pos, new ManifoldAssemblyAction.Etching())) {
            return false;
        }
        ConveyorBlockMover.tryMoveBlock(level, pos, movementDirection);
        return true;
    }

    public static boolean canIndentUpFace(Level level, BlockPos pos) {
        ManifoldAssemblyAction.Indent action = new ManifoldAssemblyAction.Indent(localFace(level, pos, Direction.UP));
        return ManifoldAssemblySession.canApply(level, pos, action);
    }

    public static boolean indentUpFace(Level level, BlockPos pos) {
        ManifoldAssemblyAction.Indent action = new ManifoldAssemblyAction.Indent(localFace(level, pos, Direction.UP));
        return ManifoldAssemblySession.apply(level, pos, action);
    }

    public static boolean canFill(Level level, BlockPos pos, FluidStack fluid) {
        if (fluid.isEmpty() || fluid.getAmount() < SPOUT_FILL_AMOUNT) {
            return false;
        }
        return ManifoldAssemblySession.canApply(level, pos, new ManifoldAssemblyAction.Fill(fluidId(fluid)));
    }

    public static boolean fill(Level level, BlockPos pos, FluidStack fluid) {
        if (!canFill(level, pos, fluid)) {
            return false;
        }
        return ManifoldAssemblySession.apply(level, pos, new ManifoldAssemblyAction.Fill(fluidId(fluid)));
    }

    public static boolean canEmbed(Level level, BlockPos pos, Direction deployerFacing, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ManifoldAssemblyAction.Embedding action = new ManifoldAssemblyAction.Embedding(
                localFace(level, pos, deployerFacing.getOpposite()), itemId(stack));
        return ManifoldAssemblySession.canApply(level, pos, action);
    }

    public static boolean embed(Level level, BlockPos pos, Direction deployerFacing, ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        ManifoldAssemblyAction.Embedding action = new ManifoldAssemblyAction.Embedding(
                localFace(level, pos, deployerFacing.getOpposite()), itemId(stack));
        return ManifoldAssemblySession.apply(level, pos, action);
    }

    public static void hold(Level level, BlockPos pos) {
        ManifoldAssemblySession.holdTarget(level, pos);
    }

    public static boolean isManifoldState(BlockState state) {
        return state.is(ModBlocks.MANIFOLD.get());
    }

    public static BlockPos spoutTarget(BlockPos spoutPos) {
        return spoutPos.below(2);
    }

    public static BlockPos deployerTarget(BlockPos deployerPos, Direction facing) {
        return deployerPos.relative(facing, 2);
    }

    public static FluidStack drainFillAmount(IFluidHandler handler) {
        return handler.drain(SPOUT_FILL_AMOUNT, IFluidHandler.FluidAction.EXECUTE);
    }

    private static Direction localFace(Level level, BlockPos pos, Direction worldFace) {
        BlockState state = level.getBlockState(pos);
        return ManifoldAssemblySession.worldFaceToLocalFace(state, worldFace);
    }

    private static ResourceLocation fluidId(FluidStack fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid.getFluid());
    }

    private static ResourceLocation itemId(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }
}
