package com.resourceful_refinement.content.refinery;

import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.util.List;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.serialization.MapCodec;
import org.jetbrains.annotations.Nullable;

public class RefineryAccessPortBlock extends BaseEntityBlock {

    public static final MapCodec<RefineryAccessPortBlock> CODEC = simpleCodec(RefineryAccessPortBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final net.minecraft.world.level.block.state.properties.BooleanProperty ASSEMBLED = net.minecraft.world.level.block.state.properties.BooleanProperty.create("assembled");

    public RefineryAccessPortBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ASSEMBLED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        // Face the player when placed
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RefineryAccessPortBlockEntity(ModBlockEntities.REFINERY_ACCESS_PORT.get(), pos, state);
    }

    @Override
    public @Nullable <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) return null;
        return createTickerHelper(type, ModBlockEntities.REFINERY_ACCESS_PORT.get(),
                RefineryAccessPortBlockEntity::serverTick);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof RefineryAccessPortBlockEntity controller) || !controller.isAssembled()) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (level.isClientSide()) return ItemInteractionResult.SUCCESS;

        if (controller.coolDown(stack, player, hand)) {
            return ItemInteractionResult.SUCCESS;
        }
        int burnTime = stack.getBurnTime(RecipeType.SMELTING);
        if (burnTime > 0) {
            if (controller.addFuel(stack, player, hand)) {
                return ItemInteractionResult.SUCCESS;
            }
        }

        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        BlockEntity be = level.getBlockEntity(pos);
        if (!(be instanceof RefineryAccessPortBlockEntity controller)) return InteractionResult.PASS;
        if (!controller.isAssembled()) return BuildToolItem.suggest(level, player, ModBuildables.FLUID_REFINERY.get());
        if (level.isClientSide()) return InteractionResult.SUCCESS;

        if (player.getItemInHand(InteractionHand.MAIN_HAND).isEmpty()) {
            // Empty hand: try to clear inventory
            controller.tryClearInventory(player);
        }

        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        Runnable replaceWithFrame = !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof RefineryAccessPortBlockEntity controller
                ? controller.prepareBreak(pos.immutable(), newState) : () -> {};
        // Also destroys the block entity, which drops whatever dismantling the machine hasn't already taken
        IBE.onRemove(state, level, pos, newState);
        replaceWithFrame.run();
    }

    /// An assembled port goes back into its frame, so it must not also drop. Explosions and block breakers work out
    /// drops before the block is removed.
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof RefineryAccessPortBlockEntity controller && controller.isAssembled()) return List.of();
        return super.getDrops(state, params);
    }
}
