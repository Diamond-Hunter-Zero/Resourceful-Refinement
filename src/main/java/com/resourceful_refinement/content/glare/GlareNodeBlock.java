package com.resourceful_refinement.content.glare;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.content.glare.emitter.GlareEmitterDishBlockEntity;
import com.resourceful_refinement.content.gui.GlarePowerTerminalOpener;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.function.BiFunction;

public class GlareNodeBlock extends HorizontalDirectionalBlock implements EntityBlock {
    public static final MapCodec<GlareNodeBlock> CODEC = simpleCodec(properties -> new GlareNodeBlock(properties, null));
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;

    private final BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory;
    @Nullable
    private final VoxelShape shape;

    public GlareNodeBlock(Properties properties, @Nullable BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory) {
        this(properties, blockEntityFactory, null);
    }

    /** @param shape outline and collision shape for every state; null keeps the full cube. */
    public GlareNodeBlock(Properties properties, @Nullable BiFunction<BlockPos, BlockState, BlockEntity> blockEntityFactory,
            @Nullable VoxelShape shape) {
        super(properties);
        this.blockEntityFactory = blockEntityFactory;
        this.shape = shape;
        registerDefaultState(defaultBlockState().setValue(getFacingProperty(), net.minecraft.core.Direction.NORTH));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape != null ? shape : super.getShape(state, level, pos, context);
    }

    /**
     * The facing property this node uses. Defaults to the 4-way horizontal facing;
     * subclasses may override to a fully-directional (6-way) property for pillar-style placement.
     */
    protected DirectionProperty getFacingProperty() {
        return FACING;
    }

    /** The direction the block faces when placed. Defaults to facing the player horizontally. */
    protected net.minecraft.core.Direction getPlacementFacing(BlockPlaceContext context) {
        return context.getHorizontalDirection().getOpposite();
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(getFacingProperty());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(getFacingProperty(), getPlacementFacing(context));
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(getFacingProperty(), rotation.rotate(state.getValue(getFacingProperty())));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(getFacingProperty())));
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return blockEntityFactory == null ? null : blockEntityFactory.apply(pos, state);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        if (stack.getItem() instanceof RelayWrenchItem wrench) {
            wrench.interactWithNode(stack, level, pos, player);
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (stack.getItem() instanceof GlareNodeBlockItem) {
            if (level.isClientSide) {
                return ItemInteractionResult.SUCCESS;
            }
            return GlareService.tryAddTarget(stack, level, pos, player) ? ItemInteractionResult.SUCCESS : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hitResult);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        return level.getBlockEntity(pos) instanceof IGlareNode
                ? GlarePowerTerminalOpener.open(level, pos, player)
                : InteractionResult.PASS;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof GlareEmitterDishBlockEntity emitter) {
            emitter.refreshEmitterState();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level instanceof ServerLevel server) {
            GlareService.onNodeRemoved(server, DimensionalNodePos.of(server, pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
