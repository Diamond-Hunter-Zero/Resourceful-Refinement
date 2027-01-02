package com.resourceful_refinement.content.block_assembly;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.content.conveyor.StandInBlock;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Takes the place of a block that is partway through a recipe. See {@link AssemblingBlockEntity}. */
public class AssemblingBlock extends StandInBlock {
    public static final MapCodec<AssemblingBlock> CODEC = simpleCodec(AssemblingBlock::new);

    public AssemblingBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new AssemblingBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return !level.isClientSide && type == ModBlockEntities.ASSEMBLING_BLOCK_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<AssemblingBlockEntity>) AssemblingBlockEntity::serverTick : null;
    }
}
