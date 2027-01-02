package com.resourceful_refinement.api.assembly;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/**
 * Keeps a block where it is while machines work on it, one at a time. A hold runs out unless the machine keeps renewing it,
 * so a machine that is broken or stopped never traps a block.
 */
public final class AssemblyStop {
    /** Long enough for every machine to tick once more, whatever order they tick in. */
    private static final int HOLD_TICKS = 2;

    private final Set<BlockPos> finished = new HashSet<>();
    @Nullable
    private BlockPos machine;
    private long heldUntil;

    public boolean isHeld(long gameTime) {
        return gameTime < heldUntil;
    }

    boolean isFreeFor(BlockPos other, long gameTime) {
        return !finished.contains(other) && (machine == null || machine.equals(other) || !isHeld(gameTime));
    }

    boolean isHeldBy(BlockPos other, long gameTime) {
        return other.equals(machine) && isHeld(gameTime);
    }

    /** @param machine the machine at work, or null if the block is only waiting, which lets any machine take over */
    void hold(@Nullable BlockPos machine, long gameTime) {
        this.machine = machine;
        heldUntil = gameTime + HOLD_TICKS;
    }

    /**
     * Lets go, but leaves time for the next machine to take over.
     *
     * @param remember whether to turn this machine away until the block has moved
     */
    void finish(long gameTime, boolean remember) {
        if (remember && machine != null) finished.add(machine);
        hold(null, gameTime);
    }
}
