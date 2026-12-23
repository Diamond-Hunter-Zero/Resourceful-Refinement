package com.resourceful_refinement.content.drill_pylon;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.assembly.BuildableAssembler;
import com.resourceful_refinement.content.buildable.assembly.MachineRemains;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public class DrillPylonAssembler implements BuildableAssembler {
    @Override
    public BlockState controllerState(BuildableContext context) {
        return ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState().setValue(DrillPylonHeadBlock.FACING, Direction.DOWN);
    }

    @Override
    public BlockState proxyState(BuildableContext context, BuildableCell cell) {
        if (cell.kind() != CellKind.KINETIC) return ModBlocks.DRILL_PYLON_PROXY.get().defaultBlockState();
        return ModBlocks.DRILL_PYLON_KINETIC_PROXY.get().defaultBlockState()
                .setValue(RotatedPillarKineticBlock.AXIS, context.front().getClockWise().getAxis());
    }

    @Override
    public void bindProxy(BuildableContext context, BuildableCell cell, BlockEntity blockEntity) {
        BlockPos head = context.controller();
        BlockPos offset = blockEntity.getBlockPos().subtract(head);
        Direction front = context.front();
        if (blockEntity instanceof DrillPylonProxyBlockEntity proxy) {
            proxy.setControllerData(head, offset.getX(), offset.getY(), offset.getZ(), front, DrillPylonHeadBlockEntity.roleFor(offset, front));
        } else if (blockEntity instanceof DrillPylonKineticProxyBlockEntity proxy) {
            proxy.setControllerData(head, offset.getX(), offset.getY(), offset.getZ(), front);
        }
    }

    @Override
    public void onAssembled(BuildableContext context, BlockEntity controller, CompoundTag remains) {
        ((DrillPylonHeadBlockEntity) controller).activate(context.front());
    }

    @Override
    public MachineRemains dismantle(BuildableContext context, BlockEntity controller) {
        return new MachineRemains(((DrillPylonHeadBlockEntity) controller).shutDown(), new CompoundTag());
    }
}
