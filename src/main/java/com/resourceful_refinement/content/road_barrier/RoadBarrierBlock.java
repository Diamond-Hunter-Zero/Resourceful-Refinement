package com.resourceful_refinement.content.road_barrier;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.common.Tags;

/** A concrete barrier. Axes scrape off its warning stripes, and any dye paints them back on. */
public class RoadBarrierBlock extends Block implements IWrenchable, SimpleWaterloggedBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty STRIPED = BooleanProperty.create("striped");
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape SHAPE_NORTH_SOUTH = shape(false);
    private static final VoxelShape SHAPE_EAST_WEST = shape(true);
    /** These also fill the flat ends, so that fences, walls and bars connect to them. */
    private static final VoxelShape SUPPORT_NORTH_SOUTH = Shapes.or(SHAPE_NORTH_SOUTH, box(0, 0, 0, 1, 16, 16), box(15, 0, 0, 16, 16, 16));
    private static final VoxelShape SUPPORT_EAST_WEST = Shapes.or(SHAPE_EAST_WEST, box(0, 0, 0, 16, 16, 1), box(0, 0, 15, 16, 16, 16));

    public RoadBarrierBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(STRIPED, true).setValue(WATERLOGGED, false));
    }

    /** The base, the wall, and the slopes on both sides. Their steps sit just deep enough in the model to hide the outline. */
    private static VoxelShape shape(boolean turned) {
        VoxelShape shape = Shapes.or(layer(0, 2, 1, turned), layer(2, 16, 6, turned));
        for (int step = 0; step < 3; step++) shape = Shapes.or(shape, layer(2 + step, 3 + step, 3.5 + step, turned));
        return shape;
    }

    /** A box as wide as the block, set back by the same distance at the front and back. */
    private static VoxelShape layer(int bottom, int top, double inset, boolean turned) {
        return turned ? box(inset, bottom, 0, 16 - inset, top, 16) : box(0, bottom, inset, 16, top, 16 - inset);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, STRIPED, WATERLOGGED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).is(Fluids.WATER));
    }

    /** Scraping counts as removing wax, so the axe handles the sound, particles and durability. */
    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
        if (ability == ItemAbilities.AXE_WAX_OFF && state.getValue(STRIPED)) return state.setValue(STRIPED, false);
        return super.getToolModifiedState(state, context, ability, simulate);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (state.getValue(STRIPED) || !stack.is(Tags.Items.DYES)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide) {
            BlockState striped = state.setValue(STRIPED, true);
            level.setBlockAndUpdate(pos, striped);
            level.playSound(null, pos, SoundEvents.DYE_USE, SoundSource.BLOCKS, 1, 1);
            level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, striped));
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** By default, a wrench only turns horizontal blocks when used on their top or bottom. */
    @Override
    public BlockState getRotatedBlockState(BlockState state, Direction targetedFace) {
        return rotate(state, Rotation.CLOCKWISE_90);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return rotate(state, mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SHAPE_NORTH_SOUTH : SHAPE_EAST_WEST;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos pos) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? SUPPORT_NORTH_SOUTH : SUPPORT_EAST_WEST;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        if (state.getValue(WATERLOGGED)) level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        return super.updateShape(state, side, neighbour, level, pos, neighbourPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** Mobs should walk around it, as they do with walls. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
