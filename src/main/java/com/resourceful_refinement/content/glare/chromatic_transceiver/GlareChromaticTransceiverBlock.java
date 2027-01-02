package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.content.glare.GlareNodeBlock;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.Map;

/**
 * GLARE Chromatic Transceiver. Its local top is its FACING side (the lid); redstone connects to, is read from and is
 * emitted through every other face. {@link #MODE} selects RECEIVE / SEND, and {@link #POWERED} is true while the
 * transceiver is emitting (RECEIVE) or receiving (SEND) redstone, which drives its powered texture.
 */
public class GlareChromaticTransceiverBlock extends GlareNodeBlock implements com.simibubi.create.content.equipment.wrench.IWrenchable {
    public static final MapCodec<GlareChromaticTransceiverBlock> CODEC = simpleCodec(GlareChromaticTransceiverBlock::new);
    public static final EnumProperty<ChromaticTransceiverMode> MODE = EnumProperty.create("mode", ChromaticTransceiverMode.class);
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

    private static final Map<Direction, VoxelShape> SHAPES = Util.make(new EnumMap<>(Direction.class), map -> {
        map.put(Direction.SOUTH, Shapes.or(
                Block.box(0, 0, 0, 16, 16, 4),
                Block.box(1, 1, 4, 15, 15, 15)));
        map.put(Direction.WEST, Shapes.or(
                Block.box(12, 0, 0, 16, 16, 16),
                Block.box(1, 1, 1, 12, 15, 15)));
        map.put(Direction.NORTH, Shapes.or(
                Block.box(0, 0, 12, 16, 16, 16),
                Block.box(1, 1, 1, 15, 15, 12)));
        map.put(Direction.EAST, Shapes.or(
                Block.box(0, 0, 0, 4, 16, 16),
                Block.box(4, 1, 1, 15, 15, 15)));
        map.put(Direction.DOWN, Shapes.or(
                Block.box(0, 12, 0, 16, 16, 16),
                Block.box(1, 1, 1, 15, 12, 15)));
        map.put(Direction.UP, Shapes.or(
                Block.box(0, 0, 0, 16, 4, 16),
                Block.box(1, 4, 1, 15, 15, 15)));
    });

    public GlareChromaticTransceiverBlock(Properties properties) {
        super(properties, GlareChromaticTransceiverBlockEntity::new);
        registerDefaultState(defaultBlockState().setValue(MODE, ChromaticTransceiverMode.RECEIVE).setValue(POWERED, false));
    }

    @Override
    protected MapCodec<? extends GlareNodeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(MODE, POWERED);
    }

    // Fully directional (pillar) placement across all six faces, matching the Kinetic Receiver:
    // FACING points toward the player, so the front faces the player.
    @Override
    protected DirectionProperty getFacingProperty() {
        return BlockStateProperties.FACING;
    }

    @Override
    protected Direction getPlacementFacing(BlockPlaceContext context) {
        return context.getNearestLookingDirection().getOpposite();
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(BlockStateProperties.FACING));
    }

    /** The lid. Redstone never connects through it. */
    public static Direction localTop(BlockState state) {
        return state.getValue(BlockStateProperties.FACING);
    }

    @Override
    protected net.minecraft.world.ItemInteractionResult useItemOn(net.minecraft.world.item.ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, net.minecraft.world.InteractionHand hand, BlockHitResult hit) {
        // Let Create's wrench rotate the block (WrenchItem#useOn) instead of falling through to the GUI.
        if (stack.is(com.simibubi.create.AllItems.WRENCH.get())) {
            return net.minecraft.world.ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof GlareChromaticTransceiverBlockEntity transceiver) {
            if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
                serverPlayer.openMenu(transceiver, pos);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    // --- Redstone ---------------------------------------------------------------------------------------------

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    /** {@code direction} points from the querying neighbour toward this block, so our face is its opposite. */
    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        if (direction.getOpposite() == localTop(state)) return 0;
        return level.getBlockEntity(pos) instanceof GlareChromaticTransceiverBlockEntity transceiver && transceiver.isOutputPowered() ? 15 : 0;
    }

    /** {@code direction} is the dust's approach direction (toward this block); refuse dust on the lid side. */
    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        return direction == null || direction.getOpposite() != localTop(state);
    }

    /** Strongest redstone signal arriving on any face other than the lid. */
    public static int readInputPower(Level level, BlockPos pos, BlockState state) {
        Direction top = localTop(state);
        int power = 0;
        for (Direction side : Direction.values()) {
            if (side == top) continue;
            power = Math.max(power, level.getSignal(pos.relative(side), side));
            if (power >= 15) break;
        }
        return power;
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock, BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        scheduleInputCheck(level, pos, state);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (!oldState.is(this)) {
            scheduleInputCheck(level, pos, state);
        } else if (oldState.getValue(BlockStateProperties.FACING) != state.getValue(BlockStateProperties.FACING)) {
            // Rotated (e.g. by a wrench): the lid moved, so the faces that read and emit redstone changed.
            // Re-read SEND inputs, and let neighbours (dust, lamps) re-query our RECEIVE output on the new faces.
            scheduleInputCheck(level, pos, state);
            if (!level.isClientSide) {
                level.updateNeighborsAt(pos, this);
                // Dust connections depend on the lid side too.
                state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
            }
        }
    }

    /**
     * SEND-mode inputs are evaluated on the next tick rather than inside the neighbour update, so a SEND transceiver
     * wired to a RECEIVE transceiver on the same network can't recurse within one tick; at worst it oscillates like
     * a redstone clock.
     */
    public void scheduleInputCheck(Level level, BlockPos pos, BlockState state) {
        if (!level.isClientSide && state.getValue(MODE) == ChromaticTransceiverMode.SEND && !level.getBlockTicks().hasScheduledTick(pos, this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof GlareChromaticTransceiverBlockEntity transceiver) {
            transceiver.evaluateRedstoneInput();
        }
    }
}
