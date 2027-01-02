package com.resourceful_refinement.content.conveyor;

import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** The block entity of a {@link StandInBlock}. */
public interface StandInBlockEntity {
    BlockState keptState();

    /** A copy of the kept block's entity, if it has one. */
    @Nullable
    default BlockEntity keptBlockEntity() {
        return null;
    }

    /** The state that players should see. Kept blocks can be stand-ins too. */
    default BlockState visibleState() {
        return keptBlockEntity() instanceof StandInBlockEntity kept ? kept.visibleState() : keptState();
    }
}
