package com.resourceful_refinement.content.conveyor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;

/** The space above a conveyor, from which it moves blocks on. */
public final class ConveyorSpot {
    /** Long enough for every machine nearby to notice a block that has been put down. */
    private static final int REST_TICKS = 2;

    private long restingSince = -1;

    /** Whether there is a block here that could be moved on now. */
    public boolean isReady(Level level, BlockPos pos) {
        boolean inTransit = level.getBlockEntity(pos) instanceof ConveyorTransitBlockEntity;
        if (inTransit || level.getBlockState(pos).isAir()) {
            restingSince = -1;
            return inTransit && ((ConveyorTransitBlockEntity) level.getBlockEntity(pos)).canMoveOn();
        }
        if (restingSince < 0) restingSince = level.getGameTime();
        return level.getGameTime() - restingSince >= REST_TICKS;
    }

    /** Moves a block that is ready. Returns whether it could. */
    public boolean moveOn(Level level, BlockPos pos, Direction direction, float speed) {
        if (!ConveyorBlockMover.tryMoveBlock(level, pos, direction, ConveyorBlockMover.ticksPerBlock(speed)).moved()) return false;
        restingSince = -1;
        return true;
    }
}
