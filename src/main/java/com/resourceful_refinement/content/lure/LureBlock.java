package com.resourceful_refinement.content.lure;

import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A base carrying an inflated bladder which hostile mobs attack. The bladder is a {@link LureEntity}, kept in place by
 * {@link LureBlockEntity}; everything worth saving is in the block state, except how often it has been hit.
 */
public abstract class LureBlock extends Block implements EntityBlock, SimpleWaterloggedBlock {
    /** Whether the bladder is present. Without it the block is an inert base. */
    public static final BooleanProperty INFLATED = BooleanProperty.create("inflated");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    /** Only the base. The bladder's space belongs to the entity: a shape there would block mobs' line of sight to it. */
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 3, 12);

    protected LureBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(INFLATED, true).setValue(WATERLOGGED, false));
    }

    /** Called on the server for each hit that counts, while the bladder is inflated. */
    protected abstract void onBladderHit(ServerLevel level, BlockPos pos, BlockState state, LureEntity lure, DamageSource source);

    /** Whether this item is a lure which was picked up after its bladder popped. */
    public static boolean isPopped(ItemStack stack) {
        return Boolean.FALSE.equals(stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(INFLATED));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(INFLATED, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    /** Mobs should walk around a bladder rather than get stuck on it. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return !state.getValue(INFLATED) && super.isPathfindable(state, type);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LureBlockEntity(ModBlockEntities.LURE_BE.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide || !state.getValue(INFLATED)) return null;
        return (lvl, pos, st, be) -> {
            if (be instanceof LureBlockEntity lure) lure.serverTick();
        };
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String line = isPopped(stack) ? "popped" : BuiltInRegistries.BLOCK.getKey(this).getPath();
        tooltip.add(Component.translatable("tooltip.resourceful_refinement.lure." + line).withStyle(ChatFormatting.GRAY));
    }
}
