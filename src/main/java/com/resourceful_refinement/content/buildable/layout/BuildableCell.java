package com.resourceful_refinement.content.buildable.layout;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;

/**
 * One block position in a buildable.
 *
 * @param offset  position in local space, relative to the controller: +X right, +Y up, +Z back from the front
 * @param symbol  the character that produced this cell in the layout
 * @param section the name of the layout section this cell belongs to
 */
public record BuildableCell(Vec3i offset, CellKind kind, char symbol, String section) {
    public BlockPos toWorld(BlockPos controller, Direction front) {
        return toWorld(controller, front, offset);
    }

    public static BlockPos toWorld(BlockPos controller, Direction front, Vec3i offset) {
        return controller.relative(front.getClockWise(), offset.getX())
                .above(offset.getY())
                .relative(front.getOpposite(), offset.getZ());
    }
}
