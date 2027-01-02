package com.resourceful_refinement.content.choral_cluster;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Choral End Stone spreads like a grass block when bone-mealed: a random walk from the bone-mealed block
 * turns nearby End Stone into Choral End Stone, and occasionally decorates the ground it reaches with
 * Choral Sprouts or, rarely, a crystal growth.
 */
public class ChoralEndStoneBlock extends Block implements BonemealableBlock {
    public static final MapCodec<ChoralEndStoneBlock> CODEC = simpleCodec(ChoralEndStoneBlock::new);

    /** Random-walk attempts per bone meal use (vanilla grass uses 128). */
    private static final int BONEMEAL_ATTEMPTS = 64;
    /** Chance per walk end that Choral Sprouts grow on top. */
    public static final float SPROUT_CHANCE = 0.13f;
    /** Chance per walk end that a chorus or terran crystal growth forms on top. */
    public static final float CRYSTAL_GROWTH_CHANCE = 0.06f;

    public ChoralEndStoneBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        BlockState blockAbove = level.getBlockState(pos.above());
        return blockAbove.isAir() || blockAbove == ModBlocks.CHORAL_SPROUTS.get().defaultBlockState() || blockAbove == ModBlocks.CHORUS_CRYSTAL_GROWTH.get().defaultBlockState();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /**
     * Same walk as bone-mealing grass: later attempts wander further, and a walk is abandoned when it reaches
     * a block that is not (Choral) End Stone or is covered.
     */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        attempts:
        for (int i = 0; i < BONEMEAL_ATTEMPTS; i++) {
            BlockPos ground = pos;
            for (int step = 0; step < i / 20 + 1; step++) {
                ground = ground.offset(
                        random.nextInt(5) - 2,
                        (random.nextInt(5) - 2) * random.nextInt(3) / 2,
                        random.nextInt(5) - 2);
                if (!isSpreadableGround(level.getBlockState(ground)) || !level.getBlockState(ground.above()).isAir()) {
                    continue attempts;
                }
            }

            if (level.getBlockState(ground).is(Blocks.END_STONE)) {
                level.setBlock(ground, defaultBlockState(), Block.UPDATE_ALL);
            }
            decorate(level, random, ground.above());
        }
    }

    private static boolean isSpreadableGround(BlockState state) {
        return state.is(Blocks.END_STONE) || state.is(ModBlocks.CHORAL_END_STONE.get());
    }

    private static void decorate(ServerLevel level, RandomSource random, BlockPos above) {
        float roll = random.nextFloat();
        BlockState decoration;
        if (roll < CRYSTAL_GROWTH_CHANCE) {
            decoration = ModBlocks.CHORUS_CRYSTAL_GROWTH.get().defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP);
        } else if (roll < CRYSTAL_GROWTH_CHANCE + SPROUT_CHANCE) {
            decoration = ModBlocks.CHORAL_SPROUTS.get().defaultBlockState();
        } else {
            return;
        }
        if (decoration.canSurvive(level, above)) {
            level.setBlock(above, decoration, Block.UPDATE_ALL);
        }
    }
}
