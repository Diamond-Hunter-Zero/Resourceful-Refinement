package com.resourceful_refinement.content.buildable.tool;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildablePlacement.Problem;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Optional;

/**
 * A buildable that is being positioned. It follows the crosshair until it is pinned, and can then be adjusted. Only
 * used on the client, but has no client dependencies so that it can be tested.
 */
public final class BuildPreviewSession {
    /** The selected tool, which decides what clicking and scrolling do. */
    public enum Mode {
        MOVE, ROTATE, RESIZE,
        /** Aims the preview, or picks it up again once it is pinned. */
        POSITION,
        BUILD, CANCEL;

        /** Whether right-clicking uses this tool. The others leave the click to the world. */
        public boolean usesClick() {
            return this == POSITION || this == BUILD || this == CANCEL;
        }
    }

    private final BuildableDefinition definition;
    private BuildableSize size;
    private Mode mode = Mode.POSITION;
    private boolean pinned;
    /** Clockwise turns away from facing the player. */
    private int turns;
    private @Nullable BuildablePlacement placement;
    private Optional<Problem> problem = Optional.empty();

    public BuildPreviewSession(BuildableDefinition definition) {
        this.definition = definition;
        this.size = definition.sizing().min();
    }

    public BuildableDefinition definition() {
        return definition;
    }

    /** Null while the player is aiming at nothing. */
    public @Nullable BuildablePlacement placement() {
        return placement;
    }

    /** Why the preview can't be placed where it is. */
    /** Known even while there is nowhere to place the preview. */
    public BuildableSize size() {
        return size;
    }

    public Optional<Problem> problem() {
        return problem;
    }

    public boolean isPinned() {
        return pinned;
    }

    public Mode mode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    // -------------------------------------------------------------------------
    // Aiming
    // -------------------------------------------------------------------------
    /**
     * Follows the crosshair, or checks the space again if the preview is pinned.
     *
     * @param target the block being aimed at, or null
     * @param facing the horizontal direction the player faces
     */
    public void update(Level level, @Nullable BlockHitResult target, Direction facing) {
        if (!pinned) placement = target == null ? null : aim(level, definition, size, turn(facing.getOpposite(), turns), target.getBlockPos(), target.getDirection());
        problem = placement == null ? Optional.empty() : placement.findProblem(level);
    }

    /**
     * Where a buildable goes when aiming at a block: on top of the block it has to stand on if that is the target, and
     * otherwise just touching the targeted face, with its lowest layer level with the space beside a wall.
     */
    public static BuildablePlacement aim(Level level, BuildableDefinition definition, BuildableSize size, Direction front, BlockPos target, Direction face) {
        BuildablePlacement placement = new BuildablePlacement(definition, size, front, target.above());
        if (definition.site().isRestrictive() && definition.site().isMet(level, target.above())) return placement;

        boolean replaceable = level.getBlockState(target).canBeReplaced();
        if (replaceable) face = Direction.UP;
        placement = placement.movedTo(BlockPos.ZERO);
        int minX = 0, minY = 0, minZ = 0, maxX = 0, maxY = 0, maxZ = 0;
        for (BuildableCell cell : placement.cells()) {
            BlockPos offset = placement.worldPos(cell);
            minX = Math.min(minX, offset.getX());
            minY = Math.min(minY, offset.getY());
            minZ = Math.min(minZ, offset.getZ());
            maxX = Math.max(maxX, offset.getX());
            maxY = Math.max(maxY, offset.getY());
            maxZ = Math.max(maxZ, offset.getZ());
        }
        BlockPos shift = switch (face) {
            case UP -> new BlockPos(0, -minY, 0);
            case DOWN -> new BlockPos(0, -maxY, 0);
            case EAST -> new BlockPos(-minX, -minY, 0);
            case WEST -> new BlockPos(-maxX, -minY, 0);
            case SOUTH -> new BlockPos(0, -minY, -minZ);
            case NORTH -> new BlockPos(0, -minY, -maxZ);
        };
        return placement.movedTo((replaceable ? target : target.relative(face)).offset(shift));
    }

    private static Direction turn(Direction direction, int turns) {
        for (int i = Math.floorMod(turns, 4); i > 0; i--) direction = direction.getClockWise();
        return direction;
    }

    /** Fixes the preview in place, whether or not it fits there, and starts moving it. Does nothing without a target. */
    public boolean pin() {
        if (placement == null) return false;
        pinned = true;
        mode = Mode.MOVE;
        return true;
    }

    public void unpin() {
        pinned = false;
        mode = Mode.POSITION;
    }

    // -------------------------------------------------------------------------
    // Adjusting
    // -------------------------------------------------------------------------
    /** Turns the preview clockwise. Returns the reason if there is no room to. */
    public Optional<Problem> rotate(Level level, int steps) {
        if (!pinned) {
            turns += steps;
            return Optional.empty();
        }
        Optional<Problem> refusal = adjust(level, placement.facing(turn(placement.front(), steps)));
        if (refusal.isEmpty()) turns += steps;
        return refusal;
    }

    /** Moves the pinned preview by one block. Returns the reason if there is no room to. */
    public Optional<Problem> move(Level level, Direction direction) {
        return adjust(level, placement.movedTo(placement.controller().relative(direction)));
    }

    /** The axis that pulling a side would resize along, or empty if the buildable has only one size that way. */
    public Optional<BuildAxis> resizableAxis(@Nullable Direction face) {
        if (placement == null || face == null) return Optional.empty();
        BuildAxis axis = face.getAxis().isVertical() ? BuildAxis.HEIGHT : face.getAxis() == placement.front().getAxis() ? BuildAxis.DEPTH : BuildAxis.WIDTH;
        return definition.sizing().resizableAxes().contains(axis) ? Optional.of(axis) : Optional.empty();
    }

    /**
     * Pulls one side of the pinned preview outwards, or pushes it in if {@code steps} is negative. The opposite side stays
     * where it is, which can mean moving the controller. Returns the reason if there is no room to, or if the preview is
     * already as large or small as it can be. Sides that can't be resized ignore this.
     */
    public Optional<Problem> resize(Level level, Direction face, int steps) {
        BuildAxis axis = resizableAxis(face).orElse(null);
        if (axis == null) return Optional.empty();
        BuildableSize resized = size.with(axis, size.get(axis) + steps);
        if (!definition.sizing().allows(resized)) return Optional.of(new Problem(Problem.message(steps > 0 ? "largest" : "smallest"), List.of()));
        BuildablePlacement adjusted = placement.resized(resized);
        Direction anchor = face.getOpposite();
        int drift = (int) Math.round(edge(adjusted.bounds(), anchor) - edge(placement.bounds(), anchor));
        Optional<Problem> refusal = adjust(level, adjusted.movedTo(adjusted.controller().relative(anchor, -drift)));
        if (refusal.isEmpty()) size = resized;
        return refusal;
    }

    /** How far a side of the box is in the direction it faces. */
    private static double edge(AABB box, Direction side) {
        Direction.Axis axis = side.getAxis();
        return side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? box.max(axis) : -box.min(axis);
    }

    /** A preview that fits can't be adjusted to where it doesn't. One that doesn't fit can go anywhere, so it can be freed. */
    private Optional<Problem> adjust(Level level, BuildablePlacement adjusted) {
        Optional<Problem> result = adjusted.findProblem(level);
        if (problem.isEmpty() && result.isPresent()) return result;
        placement = adjusted;
        problem = result;
        return Optional.empty();
    }

    /** The side of the preview that a player is looking at, or null if they are looking past it. */
    public @Nullable Direction faceLookedAt(Vec3 eye, Vec3 look, double distance) {
        if (placement == null) return null;
        AABB bounds = placement.bounds();
        if (bounds.contains(eye)) return Direction.getNearest(look.x, look.y, look.z).getOpposite();
        BlockHitResult hit = AABB.clip(List.of(bounds), eye, eye.add(look.scale(distance)), BlockPos.ZERO);
        return hit == null ? null : hit.getDirection();
    }

    /**
     * The side that resizing would pull. Usually the one being looked at, but the top can also be picked from below,
     * through the sides of the preview, so that players don't have to climb above it.
     */
    public @Nullable Direction resizedFaceLookedAt(Vec3 eye, Vec3 look, double distance) {
        Direction face = faceLookedAt(eye, look, distance);
        boolean nearSideResizes = resizableAxis(face).isPresent() && !placement.bounds().contains(eye);
        return !nearSideResizes && resizableAxis(Direction.UP).isPresent() && looksUpThroughTop(eye, look, distance) ? Direction.UP : face;
    }

    private boolean looksUpThroughTop(Vec3 eye, Vec3 look, double distance) {
        AABB bounds = placement.bounds();
        double toTop = (bounds.maxY - eye.y) / look.y;
        if (look.y <= 0 || toTop < 0 || toTop > distance) return false;
        Vec3 hit = eye.add(look.scale(toTop));
        return hit.x >= bounds.minX && hit.x <= bounds.maxX && hit.z >= bounds.minZ && hit.z <= bounds.maxZ;
    }

    /** Steps that push a side away from the player, whichever side of it they are on. */
    public static int stepsAway(Direction face, Vec3 look, int steps) {
        return look.dot(Vec3.atLowerCornerOf(face.getNormal())) > 0 ? steps : -steps;
    }
}
