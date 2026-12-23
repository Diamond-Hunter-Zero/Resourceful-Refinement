package com.resourceful_refinement.content.buildable;

import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.AABB;

import java.util.List;

/** A buildable in the world, whether planned, framed or assembled. */
public record BuildableContext(ServerLevel level, BuildablePlacement placement) {
    public BuildableContext(ServerLevel level, BuildableDefinition definition, BuildableSize size, Direction front, BlockPos controller) {
        this(level, new BuildablePlacement(definition, size, front, controller));
    }

    public BuildableDefinition definition() {
        return placement.definition();
    }

    public BuildableSize size() {
        return placement.size();
    }

    public Direction front() {
        return placement.front();
    }

    public BlockPos controller() {
        return placement.controller();
    }

    public List<BuildableCell> cells() {
        return placement.cells();
    }

    public List<BuildableCell> solidCells() {
        return placement.solidCells();
    }

    public BlockPos worldPos(BuildableCell cell) {
        return placement.worldPos(cell);
    }

    public AABB bounds() {
        return placement.bounds();
    }
}
