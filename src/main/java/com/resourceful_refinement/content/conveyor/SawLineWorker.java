package com.resourceful_refinement.content.conveyor;

import com.resourceful_refinement.api.assembly.Assembly;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A Mechanical Saw's part in an assembly line. It saws the block in front of it, and if it points up in line with a conveyor, it then moves it on. */
public final class SawLineWorker {
    /** As for sawing items, which slow saws get through at 1 per tick, and fast ones at more. */
    private static final float DURATION = 50;
    private static final int SOUND_INTERVAL = 5;

    private final ConveyorSpot spot = new ConveyorSpot();
    private float progress;

    public void tick(SawBlockEntity saw) {
        Level level = saw.getLevel();
        if (level == null || level.isClientSide || saw.getSpeed() == 0) return;
        Direction facing = saw.getBlockState().getValue(SawBlock.FACING);
        BlockPos pos = saw.getBlockPos().relative(facing);
        AssemblyOperation operation = new AssemblyOperation.Saw(facing.getOpposite());

        if (Assembly.claim(level, pos, saw.getBlockPos(), operation) != null) {
            progress += Mth.clamp(Math.abs(saw.getSpeed()) / 24, 1, 128);
            if (level.getGameTime() % SOUND_INTERVAL == 0) AllSoundEvents.SAW_ACTIVATE_WOOD.playOnServer(level, saw.getBlockPos(), 0.25F, 1);
            if (progress < DURATION) return;
            Assembly.complete(level, pos, saw.getBlockPos(), operation);
        }
        progress = 0;
        if (facing == Direction.UP) moveOn(saw, level, pos);
    }

    private void moveOn(SawBlockEntity saw, Level level, BlockPos pos) {
        if (!spot.isReady(level, pos)) return;
        Vec3 movement = saw.getItemMovementVec();
        Direction direction = Direction.getNearest(movement.x, movement.y, movement.z);
        BlockPos sawPos = saw.getBlockPos();
        if (isConveyor(level, sawPos.relative(direction)) || isConveyor(level, sawPos.relative(direction.getOpposite()))) {
            spot.moveOn(level, pos, direction, saw.getSpeed());
        }
    }

    private static boolean isConveyor(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof ConveyorBeltBlock || state.getBlock() instanceof ConveyorRotatorBlock;
    }
}
