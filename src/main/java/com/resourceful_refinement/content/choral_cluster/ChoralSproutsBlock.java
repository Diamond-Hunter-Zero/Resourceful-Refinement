package com.resourceful_refinement.content.choral_cluster;

import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public class ChoralSproutsBlock extends GrassBlock {
    private static final VoxelShape SHAPE = Block.box(2.0D, 0.0D, 2.0D, 14.0D, 7.0D, 14.0D);

    /** Number of random-walk placement attempts per bone meal use (vanilla grass uses 128). */
    private static final int BONEMEAL_ATTEMPTS = 64;

    public ChoralSproutsBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Ground that Choral Sprouts can spread onto: End Stone, Choral End Stone, and grass/dirt blocks. */
    public static boolean isValidGround(BlockState ground) {
        return ground.is(Blocks.END_STONE)
                || ground.is(ModBlocks.CHORAL_END_STONE.get())
                || ground.is(BlockTags.DIRT);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /**
     * Scatters new sprouts around this one, using the same random walk as bone-mealing a grass block:
     * later attempts wander further out, and a walk is abandoned once it leaves valid ground.
     */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        attempts:
        for (int i = 0; i < BONEMEAL_ATTEMPTS; i++) {
            BlockPos target = pos;
            for (int step = 0; step < i / 16 + 1; step++) {
                target = target.offset(
                        random.nextInt(3) - 1,
                        (random.nextInt(3) - 1) * random.nextInt(3) / 2,
                        random.nextInt(3) - 1);
                BlockState below = level.getBlockState(target.below());
                if (!isValidGround(below) || level.getBlockState(target).isCollisionShapeFullBlock(level, target)) {
                    continue attempts;
                }
            }

            if (level.getBlockState(target).isAir()) {
                level.setBlock(target, defaultBlockState(), Block.UPDATE_ALL);
            }
        }
    }
}
