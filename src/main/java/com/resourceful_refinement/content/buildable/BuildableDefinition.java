package com.resourceful_refinement.content.buildable;

import com.resourceful_refinement.content.buildable.assembly.BuildableAssembler;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.BuildableLayout;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

/**
 * The structure and behaviour of a buildable. Registered in {@link ModBuildables}. What it costs is data, see
 * {@link com.resourceful_refinement.content.buildable.recipe.BuildableRecipe}.
 */
public final class BuildableDefinition {
    /** The shape of the frame block at a world-space offset from the controller. Should match what the frame looks like. */
    @FunctionalInterface
    public interface FrameShape {
        FrameShape FULL_BLOCKS = (front, offset, size) -> Shapes.block();

        /** What can be aimed at. Never empty, or the block couldn't be welded or broken. */
        VoxelShape outline(Direction front, Vec3i offset, BuildableSize size);

        /** What blocks movement. */
        default VoxelShape collision(Direction front, Vec3i offset, BuildableSize size) {
            return outline(front, offset, size);
        }
    }

    private final BuildableSizing sizing;
    private final BuildableLayout layout;
    private final BuildableSite site;
    private final FrameShape frameShape;
    private final UnaryOperator<Direction> modelFront;
    private final @Nullable ResizeFunctionality resizeFunctionality;
    private final @Nullable BuildableAssembler assembler;
    private final Map<BuildableSize, List<BuildableCell>> cellCache = new ConcurrentHashMap<>();

    private BuildableDefinition(Builder builder) {
        this.sizing = builder.sizing;
        this.layout = builder.layout;
        this.site = builder.site;
        this.frameShape = builder.frameShape;
        this.modelFront = builder.modelFront;
        this.resizeFunctionality = builder.resizeFunctionality;
        this.assembler = builder.assembler;
        if (!sizing.resizableAxes().equals(layout.resizableAxes())) {
            throw new IllegalArgumentException("Sizing allows resizing " + sizing.resizableAxes() + " but the layout repeats along " + layout.resizableAxes());
        }
        if (resizeFunctionality != null && sizing.resizableAxes().isEmpty()) {
            throw new IllegalArgumentException("Resizing can't change anything about a buildable with only one size");
        }
    }

    public static Builder builder(BuildableSizing sizing, BuildableLayout layout) {
        return new Builder(sizing, layout);
    }

    public BuildableSizing sizing() {
        return sizing;
    }

    public BuildableSite site() {
        return site;
    }

    public FrameShape frameShape() {
        return frameShape;
    }

    /** Which way the finished machine's model points, for a machine with the given front. The frame's model follows it. */
    public Direction modelFront(Direction front) {
        return modelFront.apply(front);
    }

    /** What a larger size improves, shown while placing one. Null if there is nothing to say. */
    public @Nullable ResizeFunctionality resizeFunctionality() {
        return resizeFunctionality;
    }

    /** Null until the machine has been moved to the buildable system. Its frames can't be placed until then. */
    public @Nullable BuildableAssembler assembler() {
        return assembler;
    }

    /** Every cell at the given size, including {@code CLEARANCE} cells that hold no block. */
    public List<BuildableCell> cells(BuildableSize size) {
        if (!sizing.allows(size)) throw new IllegalArgumentException("Size " + size + " is not allowed");
        return cellCache.computeIfAbsent(size, layout::cells);
    }

    public Component displayName() {
        return Component.translatable(Util.makeDescriptionId("buildable", ModBuildables.REGISTRY.getKey(this)));
    }

    public static final class Builder {
        private final BuildableSizing sizing;
        private final BuildableLayout layout;
        private BuildableSite site = BuildableSite.ANYWHERE;
        private FrameShape frameShape = FrameShape.FULL_BLOCKS;
        private UnaryOperator<Direction> modelFront = UnaryOperator.identity();
        private @Nullable ResizeFunctionality resizeFunctionality;
        private @Nullable BuildableAssembler assembler;

        private Builder(BuildableSizing sizing, BuildableLayout layout) {
            this.sizing = sizing;
            this.layout = layout;
        }

        public Builder site(BuildableSite site) {
            this.site = site;
            return this;
        }

        public Builder frameShape(FrameShape frameShape) {
            this.frameShape = frameShape;
            return this;
        }

        /** Only for machines whose model doesn't point the same way as their front. */
        public Builder modelFront(UnaryOperator<Direction> modelFront) {
            this.modelFront = modelFront;
            return this;
        }

        /** Optional. Describes a property that grows with size. */
        public Builder resizeFunctionality(ResizeFunctionality resizeFunctionality) {
            this.resizeFunctionality = resizeFunctionality;
            return this;
        }

        public Builder assembler(BuildableAssembler assembler) {
            this.assembler = assembler;
            return this;
        }

        public BuildableDefinition build() {
            return new BuildableDefinition(this);
        }
    }
}
