package com.resourceful_refinement.content.buildable.assembly;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Connects a machine to the buildable system. {@link BuildableTransitions} places the blocks and calls these in order. */
public interface BuildableAssembler {
    BlockState controllerState(BuildableContext context);

    BlockState proxyState(BuildableContext context, BuildableCell cell);

    /** Points a newly placed proxy at its controller. */
    void bindProxy(BuildableContext context, BuildableCell cell, BlockEntity proxy);

    /**
     * Starts the machine. Every block exists and every proxy is bound, but neighbours haven't been told yet.
     *
     * @param remains the state {@link #dismantle} saved if this machine is being rebuilt, otherwise empty
     */
    void onAssembled(BuildableContext context, BlockEntity controller, CompoundTag remains);

    /**
     * Shuts the machine down because it is about to become a frame. All blocks still exist except the one that broke.
     * The controller's own block entity is about to be discarded, so there is no need to reset it.
     */
    MachineRemains dismantle(BuildableContext context, BlockEntity controller);

    default BlockState stateFor(BuildableContext context, BuildableCell cell) {
        return switch (cell.kind()) {
            case CONTROLLER -> controllerState(context);
            case PROXY, KINETIC -> proxyState(context, cell);
            case CLEARANCE -> throw new IllegalArgumentException("Clearance cells hold no block");
        };
    }
}
