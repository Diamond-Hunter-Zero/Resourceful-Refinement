package com.resourceful_refinement.content.textiles;

import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BucketPickup;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.FluidState;

import java.util.ArrayList;
import java.util.List;

/**
 * Wool-like padding that softens falls. While dry it burns like wool, and soaks up connected water sources once,
 * turning into the damp variant for good.
 */
public class WaddingBlock extends Block {
    /** Connected water sources are absorbed from the 5x5x5 cube centred on the block. */
    public static final int ABSORB_RADIUS = 2;
    private static final int ABSORB_VOLUME = 5 * 5 * 5;
    public static final float FALL_DAMAGE_MULTIPLIER = 0.5f;

    private final boolean damp;

    public WaddingBlock(boolean damp, Properties properties) {
        super(properties);
        this.damp = damp;
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        if (!oldState.is(this)) absorbWater(level, pos);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        absorbWater(level, pos);
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
    }

    private void absorbWater(Level level, BlockPos pos) {
        if (damp) return;
        List<BlockPos> sources = findConnectedSources(level, pos);
        if (sources.isEmpty()) return;

        // Removing water updates this block, so it has to be damp by then or it would start absorbing again.
        level.setBlockAndUpdate(pos, ModBlocks.DAMP_WADDING_BLOCK.get().defaultBlockState());
        sources.forEach(source -> removeSource(level, source));
        level.playSound(null, pos, SoundEvents.SPONGE_ABSORB, SoundSource.BLOCKS, 1.0f, 1.0f);
    }

    /** Follows water outwards from the block, like a sponge does, without leaving the absorption cube. */
    private static List<BlockPos> findConnectedSources(Level level, BlockPos origin) {
        BoundingBox cube = new BoundingBox(origin).inflatedBy(ABSORB_RADIUS);
        List<BlockPos> sources = new ArrayList<>();
        BlockPos.breadthFirstTraversal(origin, ABSORB_VOLUME, ABSORB_VOLUME, (pos, queue) -> {
            for (Direction direction : Direction.values()) queue.accept(pos.relative(direction));
        }, pos -> {
            if (pos.equals(origin)) return true;
            FluidState fluid = level.getFluidState(pos);
            if (!cube.isInside(pos) || !fluid.is(FluidTags.WATER)) return false;
            BlockState state = level.getBlockState(pos);
            if (fluid.isSource() && (state.getBlock() instanceof BucketPickup || isWaterPlant(state))) sources.add(pos.immutable());
            return true;
        });
        return sources;
    }

    /** Takes the water out of a source block, the same way a sponge does. */
    private static void removeSource(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.getBlock() instanceof BucketPickup pickup) {
            pickup.pickupBlock(null, level, pos, state);
        } else if (isWaterPlant(state)) {
            dropResources(state, level, pos);
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }

    private static boolean isWaterPlant(BlockState state) {
        return state.is(Blocks.KELP) || state.is(Blocks.KELP_PLANT) || state.is(Blocks.SEAGRASS) || state.is(Blocks.TALL_SEAGRASS);
    }

    @Override
    public void fallOn(Level level, BlockState state, BlockPos pos, Entity entity, float fallDistance) {
        entity.causeFallDamage(fallDistance, FALL_DAMAGE_MULTIPLIER, level.damageSources().fall());
    }

    @Override
    public int getFlammability(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return damp ? 0 : Blocks.WHITE_WOOL.defaultBlockState().getFlammability(level, pos, direction);
    }

    @Override
    public int getFireSpreadSpeed(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        return damp ? 0 : Blocks.WHITE_WOOL.defaultBlockState().getFireSpreadSpeed(level, pos, direction);
    }
}
