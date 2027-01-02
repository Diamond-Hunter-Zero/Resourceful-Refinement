package com.resourceful_refinement.content.conveyor;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.List;

/** @param fullSpin the block starts upright, so it is laid down first and then spun once for show */
record ConveyorRotatorTarget(BlockState targetState, float requiredDegrees, boolean fullSpin) {
    private static final ConveyorRotatorTarget NO_ROTATION = new ConveyorRotatorTarget(null, 0, false);
    private static final List<EnumProperty<Direction.Axis>> AXIS_PROPERTIES =
            List.of(BlockStateProperties.AXIS, BlockStateProperties.HORIZONTAL_AXIS);

    public static ConveyorRotatorTarget forState(BlockState state, Direction outputDirection, float speed) {
        DirectionProperty facing = findDirectionProperty(state, outputDirection);
        if (facing != null) {
            Direction current = state.getValue(facing);
            return turn(state.setValue(facing, outputDirection), current.getAxis(), quarterTurns(current, outputDirection, speed), speed);
        }
        // Pillars look the same from both ends, so they never need more than a quarter turn
        for (EnumProperty<Direction.Axis> property : AXIS_PROPERTIES) {
            if (!state.hasProperty(property)) continue;
            Direction.Axis current = state.getValue(property);
            return turn(state.setValue(property, outputDirection.getAxis()), current, current == outputDirection.getAxis() ? 0 : 1, speed);
        }
        return NO_ROTATION;
    }

    public boolean requiresRotation() {
        return requiredDegrees != 0;
    }

    private static ConveyorRotatorTarget turn(BlockState targetState, Direction.Axis current, int quarterTurns, float speed) {
        boolean fullSpin = current.isVertical();
        int degrees = fullSpin ? 360 : quarterTurns * 90;
        return degrees == 0 ? NO_ROTATION : new ConveyorRotatorTarget(targetState, speed < 0 ? -degrees : degrees, fullSpin);
    }

    /** Positive speeds turn blocks counter-clockwise, as seen from above. */
    private static int quarterTurns(Direction current, Direction output, float speed) {
        int clockwise = output.get2DDataValue() - current.get2DDataValue();
        return Math.floorMod(speed < 0 ? clockwise : -clockwise, 4);
    }

    private static DirectionProperty findDirectionProperty(BlockState state, Direction outputDirection) {
        DirectionProperty fallback = null;
        for (Property<?> property : state.getProperties()) {
            if (!(property instanceof DirectionProperty direction) || !direction.getPossibleValues().contains(outputDirection)) continue;
            if ("facing".equals(direction.getName())) return direction;
            if (fallback == null) fallback = direction;
        }
        return fallback;
    }
}
