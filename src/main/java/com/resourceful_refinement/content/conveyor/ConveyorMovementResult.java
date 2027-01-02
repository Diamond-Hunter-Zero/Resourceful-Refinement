package com.resourceful_refinement.content.conveyor;

public record ConveyorMovementResult(boolean moved, FailureReason failureReason) {
    public static final ConveyorMovementResult MOVED = new ConveyorMovementResult(true, FailureReason.NONE);

    public static ConveyorMovementResult blocked(FailureReason failureReason) {
        return new ConveyorMovementResult(false, failureReason);
    }

    public enum FailureReason {
        NONE,
        CLIENT_LEVEL,
        UNLOADED_POSITION,
        NO_SOURCE_BLOCK,
        DESTINATION_BLOCKED,
        PUSH_REACTION_BLOCK,
        PUSH_REACTION_DESTROY,
        /** Its block entity doesn't support being moved. */
        BLOCK_ENTITY,
        /** It is still sliding, or a machine is working on it. */
        BUSY,
        PISTON_RULE
    }
}
