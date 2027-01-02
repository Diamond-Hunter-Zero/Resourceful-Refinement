package com.resourceful_refinement.client;

import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.ponder.api.level.PonderLevel;
import net.minecraft.world.level.Level;

/**
 * Animation clock for renderers that must also animate inside Ponder.
 *
 * <p>A Ponder level shares the client level's {@code LevelData}, and the Ponder screen pauses a
 * singleplayer game, so {@code level.getGameTime()} stands still while a scene plays. Inside a
 * Ponder level these methods return Ponder's own tick counter instead; everywhere else they return
 * game time unchanged, so comparisons against server-set game-time stamps keep working.</p>
 */
public final class RenderClock {

    private RenderClock() {}

    /** Game time in ticks, or Ponder's tick counter inside a Ponder level. */
    public static long ticks(Level level) {
        if (level instanceof PonderLevel)
            return AnimationTickHolder.getTicks(level);
        return level.getGameTime();
    }

    /** {@link #ticks} plus the partial tick, for smooth animation. */
    public static float time(Level level, float partialTicks) {
        if (level instanceof PonderLevel)
            return AnimationTickHolder.getRenderTime(level);
        return level.getGameTime() + partialTicks;
    }
}
