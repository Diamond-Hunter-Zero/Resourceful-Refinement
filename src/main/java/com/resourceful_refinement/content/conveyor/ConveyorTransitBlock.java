package com.resourceful_refinement.content.conveyor;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Takes the place of a block while it slides here from the space next to it. See {@link ConveyorTransitBlockEntity}. */
public class ConveyorTransitBlock extends StandInBlock {
    public static final MapCodec<ConveyorTransitBlock> CODEC = simpleCodec(ConveyorTransitBlock::new);

    public ConveyorTransitBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ConveyorTransitBlockEntity(pos, state);
    }

    @Nullable
    @Override
    @SuppressWarnings("unchecked")
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return type == ModBlockEntities.CONVEYOR_TRANSIT_BE.get()
                ? (BlockEntityTicker<T>) (BlockEntityTicker<ConveyorTransitBlockEntity>) ConveyorTransitBlockEntity::tick : null;
    }
}
