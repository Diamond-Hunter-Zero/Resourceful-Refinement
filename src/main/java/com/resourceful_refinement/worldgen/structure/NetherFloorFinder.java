package com.resourceful_refinement.worldgen.structure;

import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;

import java.util.OptionalInt;

/**
 * Finds a Nether cave floor to anchor a structure on, without generating chunks. In the Nether the
 * {@code WORLD_SURFACE_WG} heightmap resolves to the column ceiling, so structures that must sit on the
 * walkable floor scan the generation noise column instead.
 *
 * <p>The chosen floor is the one with the <em>most open air above it</em> (the floor of the column's largest
 * cavern), not simply the highest one: the Nether's ceiling band (~Y 85–110) is riddled with sealed pockets
 * and thin shelves, so "highest air-over-solid" almost always picked a spot inside or on top of the ceiling
 * where no player would ever see it. Floors with less than {@link #MIN_HEADROOM} blocks of air are rejected.</p>
 *
 * <p>Used by the configurable crystal-node structure and mirrored by the Resource Resonator scan, so both
 * agree on whether — and at what Y — a site generates.</p>
 */
public final class NetherFloorFinder {
    public static final int SCAN_TOP = 115;
    public static final int SCAN_BOTTOM = 32;
    /** Minimum clear air above a floor for it to count as an open cavern rather than a crevice/pocket. */
    public static final int MIN_HEADROOM = 6;
    /** Headroom is measured up to here (the Nether's noise top), even though floors above SCAN_TOP are ignored. */
    private static final int HEADROOM_TOP = 127;

    private NetherFloorFinder() {
    }

    public static OptionalInt findFloorY(Structure.GenerationContext context, int x, int z) {
        return findFloorY(context.chunkGenerator(), context.heightAccessor(), context.randomState(), x, z);
    }

    /**
     * The Y of the air block directly above the solid, non-fluid floor in {@code (x, z)}'s noise column (between
     * {@link #SCAN_BOTTOM} and {@link #SCAN_TOP}) that has the most consecutive air above it, or empty if no floor
     * has at least {@link #MIN_HEADROOM} blocks of headroom (e.g. a column that is open down to the lava sea, or
     * solid apart from small pockets).
     */
    public static OptionalInt findFloorY(ChunkGenerator generator, LevelHeightAccessor heightAccessor,
                                         RandomState randomState, int x, int z) {
        NoiseColumn column = generator.getBaseColumn(x, z, heightAccessor, randomState);
        int bestY = Integer.MIN_VALUE;
        int bestHeadroom = MIN_HEADROOM - 1;
        int airRun = 0; // consecutive air blocks from y upwards
        for (int y = HEADROOM_TOP; y > SCAN_BOTTOM; y--) {
            BlockState current = column.getBlock(y);
            airRun = current.isAir() ? airRun + 1 : 0;
            if (airRun == 0 || y > SCAN_TOP) {
                continue;
            }
            BlockState below = column.getBlock(y - 1);
            if (!below.isAir() && below.getFluidState().isEmpty() && airRun > bestHeadroom) {
                bestHeadroom = airRun;
                bestY = y;
            }
        }
        return bestY == Integer.MIN_VALUE ? OptionalInt.empty() : OptionalInt.of(bestY);
    }
}
