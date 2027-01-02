package com.resourceful_refinement.content.cyclotron_forge;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.assembly.BuildableAssembler;
import com.resourceful_refinement.content.buildable.assembly.MachineRemains;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class CyclotronAssembler implements BuildableAssembler {
    @Override
    public BlockState controllerState(BuildableContext context) {
        return ModBlocks.CYCLOTRON_CONTROLLER.get().defaultBlockState()
                .setValue(CyclotronControllerBlock.FACING, context.front())
                .setValue(CyclotronControllerBlock.ASSEMBLED, true);
    }

    @Override
    public BlockState proxyState(BuildableContext context, BuildableCell cell) {
        if (cell.kind() != CellKind.KINETIC) return ModBlocks.CYCLOTRON_PROXY.get().defaultBlockState();
        return ModBlocks.CYCLOTRON_KINETIC_PROXY.get().defaultBlockState().setValue(RotatedPillarKineticBlock.AXIS, context.front().getAxis());
    }

    @Override
    public void bindProxy(BuildableContext context, BuildableCell cell, BlockEntity blockEntity) {
        BlockPos offset = blockEntity.getBlockPos().subtract(context.controller());
        if (blockEntity instanceof CyclotronProxyBlockEntity proxy) {
            proxy.setControllerData(context.controller(), offset.getX(), offset.getY(), offset.getZ(),
                    CyclotronControllerBlockEntity.roleFor(cell.offset(), coils(context)));
        } else if (blockEntity instanceof CyclotronKineticProxyBlockEntity proxy) {
            proxy.setControllerData(context.controller(), offset.getX(), offset.getY(), offset.getZ());
        }
    }

    @Override
    public void onAssembled(BuildableContext context, BlockEntity controller, CompoundTag remains) {
        CyclotronControllerBlockEntity cyclotron = (CyclotronControllerBlockEntity) controller;
        cyclotron.restoreRemains(remains);
        cyclotron.activate(context.front(), coils(context));
    }

    @Override
    public MachineRemains dismantle(BuildableContext context, BlockEntity controller) {
        return ((CyclotronControllerBlockEntity) controller).shutDown();
    }

    private static int coils(BuildableContext context) {
        return context.size().get(BuildAxis.DEPTH);
    }
}
