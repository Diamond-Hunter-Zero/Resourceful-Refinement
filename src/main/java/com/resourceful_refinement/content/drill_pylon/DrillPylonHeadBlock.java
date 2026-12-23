package com.resourceful_refinement.content.drill_pylon;

import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.content.gui.GlarePowerTerminalOpener;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class DrillPylonHeadBlock extends KineticBlock implements IBE<DrillPylonHeadBlockEntity> {
    public static final MapCodec<DrillPylonHeadBlock> CODEC = simpleCodec(DrillPylonHeadBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.FACING;

    public DrillPylonHeadBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends KineticBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(FACING);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getNearestLookingDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    /// A lone head fills its block. An assembled pylon's has the shape of the drill bit.
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return level.getBlockEntity(pos) instanceof DrillPylonHeadBlockEntity head && head.isAssembled()
                ? DrillPylonShapes.get(head.getFront(), Vec3i.ZERO) : Shapes.block();
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (player.isShiftKeyDown()) return InteractionResult.PASS;
        if (!(level.getBlockEntity(pos) instanceof DrillPylonHeadBlockEntity head)) return InteractionResult.PASS;
        if (head.isAssembled()) return GlarePowerTerminalOpener.open(level, pos, player);
        return BuildToolItem.suggest(level, player, ModBuildables.DRILL_PYLON.get());
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        Runnable replaceWithFrame = !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof DrillPylonHeadBlockEntity head
                ? head.prepareBreak(pos.immutable(), newState) : () -> {};
        super.onRemove(state, level, pos, newState, isMoving);
        replaceWithFrame.run();
    }

    /// An assembled head goes back into the pylon's frame, so it must not also drop. Explosions and block breakers work out
    /// drops before the block is removed.
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof DrillPylonHeadBlockEntity head && head.isAssembled()) return List.of();
        return super.getDrops(state, params);
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public Class<DrillPylonHeadBlockEntity> getBlockEntityClass() {
        return DrillPylonHeadBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends DrillPylonHeadBlockEntity> getBlockEntityType() {
        return ModBlockEntities.DRILL_PYLON_HEAD_BE.get();
    }
}
