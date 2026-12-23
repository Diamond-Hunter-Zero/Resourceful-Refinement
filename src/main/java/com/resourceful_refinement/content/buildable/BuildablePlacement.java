package com.resourceful_refinement.content.buildable;

import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** A buildable at a position. Doesn't say which level, so clients can use it for previews and send it to the server. */
public record BuildablePlacement(BuildableDefinition definition, BuildableSize size, Direction front, BlockPos controller) {
    public static final StreamCodec<RegistryFriendlyByteBuf, BuildablePlacement> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.registry(ModBuildables.REGISTRY_KEY), BuildablePlacement::definition,
            BuildableSize.STREAM_CODEC, BuildablePlacement::size,
            Direction.STREAM_CODEC, BuildablePlacement::front,
            BlockPos.STREAM_CODEC, BuildablePlacement::controller,
            BuildablePlacement::new);

    /** @param blocked the cells that are in the way, if any */
    public record Problem(Component reason, List<BlockPos> blocked) {
        private static Problem of(String key) {
            return new Problem(message(key), List.of());
        }

        public static Component message(String key) {
            return Component.translatable("buildable.resourceful_refinement.problem." + key);
        }
    }

    public List<BuildableCell> cells() {
        return definition.cells(size);
    }

    /** The cells that hold a block. */
    public List<BuildableCell> solidCells() {
        return cells().stream().filter(cell -> cell.kind().isSolid()).toList();
    }

    public BlockPos worldPos(BuildableCell cell) {
        return cell.toWorld(controller, front);
    }

    /** Contains every solid cell. */
    public AABB bounds() {
        AABB bounds = new AABB(controller);
        for (BuildableCell cell : solidCells()) bounds = bounds.minmax(new AABB(worldPos(cell)));
        return bounds;
    }

    public BuildablePlacement movedTo(BlockPos controller) {
        return new BuildablePlacement(definition, size, front, controller);
    }

    public BuildablePlacement facing(Direction front) {
        return new BuildablePlacement(definition, size, front, controller);
    }

    public BuildablePlacement resized(BuildableSize size) {
        return new BuildablePlacement(definition, size, front, controller);
    }

    /** How many blocks long the structure is along one of its axes. */
    public int blocksAlong(BuildAxis axis) {
        AABB bounds = bounds();
        if (axis == BuildAxis.HEIGHT) return (int) bounds.getYsize();
        return (int) ((axis == BuildAxis.DEPTH) == (front.getAxis() == Direction.Axis.X) ? bounds.getXsize() : bounds.getZsize());
    }

    /** The reason a frame can't be placed here, or empty if it can. Works on both sides. */
    public Optional<Problem> findProblem(Level level) {
        if (definition.assembler() == null) return Optional.of(Problem.of("unavailable"));
        if (!definition.sizing().allows(size)) return Optional.of(Problem.of("size"));
        List<BlockPos> blocked = new ArrayList<>();
        if (!findBlocked(level, Set.of(), blocked)) return Optional.of(Problem.of("out_of_bounds"));
        // Standing in the wrong place matters more than what is in the way there
        if (!definition.site().isMet(level, controller)) return Optional.of(new Problem(definition.site().requirement(), blocked));
        return blocked.isEmpty() ? Optional.empty() : Optional.of(new Problem(Problem.message("no_room"), blocked));
    }

    /** The reason the frame standing here can't change to another size, or empty if it can. Works on both sides. */
    public Optional<Problem> findResizeProblem(Level level, BuildableSize newSize) {
        if (!definition.sizing().allows(newSize)) return Optional.of(Problem.of("size"));
        List<BlockPos> blocked = new ArrayList<>();
        Set<BlockPos> own = solidCells().stream().map(this::worldPos).collect(Collectors.toSet());
        if (!resized(newSize).findBlocked(level, own, blocked)) return Optional.of(Problem.of("out_of_bounds"));
        return blocked.isEmpty() ? Optional.empty() : Optional.of(new Problem(Problem.message("no_room"), blocked));
    }

    /**
     * Collects the cells that something is in the way of.
     *
     * @param own positions that may be occupied
     * @return false if part of the structure would be outside the world
     */
    private boolean findBlocked(Level level, Set<BlockPos> own, List<BlockPos> blocked) {
        for (BuildableCell cell : cells()) {
            BlockPos pos = worldPos(cell);
            if (!level.isLoaded(pos) || level.isOutsideBuildHeight(pos) || !level.getWorldBorder().isWithinBounds(pos)) return false;
            if (!own.contains(pos) && !level.getBlockState(pos).canBeReplaced()) blocked.add(pos);
        }
        return true;
    }
}
