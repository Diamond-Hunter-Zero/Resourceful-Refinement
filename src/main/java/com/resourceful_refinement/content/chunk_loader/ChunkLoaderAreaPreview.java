package com.resourceful_refinement.content.chunk_loader;

import net.createmod.catnip.outliner.Outliner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Client-only: outlines a chunk loader's area with Create's outliner. One box spans the full build height of the
 * loaded chunk square; a second, differently coloured "loader-aligned" box covers the same columns but only from 8
 * blocks below to 8 blocks above the loader, which reads more clearly up close.
 */
public final class ChunkLoaderAreaPreview {
    public static final int DURATION_TICKS = 10 * 20;
    public static final int VERTICAL_REACH = 8;
    private static final int FULL_HEIGHT_COLOUR = 0x6FB7F0;
    private static final int LOADER_ALIGNED_COLOUR = 0xF0C45A;
    private static final int CUE_PARTICLES = 10;

    private ChunkLoaderAreaPreview() {}

    public static void show(Level level, BlockPos loaderPos, int radius) {
        ChunkPos centre = new ChunkPos(loaderPos);
        double minX = (centre.x - radius) << 4;
        double minZ = (centre.z - radius) << 4;
        double maxX = (centre.x + radius + 1) << 4;
        double maxZ = (centre.z + radius + 1) << 4;

        AABB fullHeight = new AABB(minX, level.getMinBuildHeight(), minZ, maxX, level.getMaxBuildHeight(), maxZ);
        AABB loaderAligned = new AABB(minX, loaderPos.getY() - VERTICAL_REACH, minZ,
                maxX, loaderPos.getY() + VERTICAL_REACH + 1, maxZ);

        Outliner.getInstance().showAABB(new PreviewKey(loaderPos.immutable(), false), fullHeight, DURATION_TICKS)
                .lineWidth(1.0F / 16.0F)
                .disableLineNormals()
                .colored(FULL_HEIGHT_COLOUR);
        Outliner.getInstance().showAABB(new PreviewKey(loaderPos.immutable(), true), loaderAligned.inflate(-1.0D / 64.0D),
                        DURATION_TICKS)
                .lineWidth(1.0F / 16.0F)
                .disableLineNormals()
                .colored(LOADER_ALIGNED_COLOUR);

        playCue(level, loaderPos);
    }

    /** Local-only feedback that the preview was shown: a soft chime and a small burst of sparks around the loader. */
    private static void playCue(Level level, BlockPos loaderPos) {
        level.playLocalSound(loaderPos.getX() + 0.5D, loaderPos.getY() + 0.5D, loaderPos.getZ() + 0.5D,
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1.0F, 1.4F, false);
        for (int i = 0; i < CUE_PARTICLES; i++) {
            double x = loaderPos.getX() + 0.5D + (level.random.nextDouble() - 0.5D) * 1.2D;
            double y = loaderPos.getY() + 0.2D + level.random.nextDouble() * 0.8D;
            double z = loaderPos.getZ() + 0.5D + (level.random.nextDouble() - 0.5D) * 1.2D;
            level.addParticle(ParticleTypes.END_ROD, x, y, z, 0.0D, 0.03D + level.random.nextDouble() * 0.04D, 0.0D);
        }
    }

    private record PreviewKey(BlockPos loader, boolean loaderAligned) {}
}
