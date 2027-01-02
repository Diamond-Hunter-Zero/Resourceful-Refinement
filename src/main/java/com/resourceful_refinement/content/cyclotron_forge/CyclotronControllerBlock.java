package com.resourceful_refinement.content.cyclotron_forge;

import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import com.resourceful_refinement.content.gui.GlarePowerTerminalOpener;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class CyclotronControllerBlock extends HorizontalDirectionalBlock implements IBE<CyclotronControllerBlockEntity> {
    public static final MapCodec<CyclotronControllerBlock> CODEC = simpleCodec(CyclotronControllerBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty ASSEMBLED = BooleanProperty.create("assembled");

    public CyclotronControllerBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(ASSEMBLED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ASSEMBLED);
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(ASSEMBLED, false);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CyclotronControllerBlockEntity(pos, state);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        // Unassembled: plain baked block model. Assembled: drawn by CyclotronForgeRenderer.
        return state.getValue(ASSEMBLED) ? RenderShape.INVISIBLE : RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hitResult) {
        if (!(level.getBlockEntity(pos) instanceof CyclotronControllerBlockEntity controller)) {
            return InteractionResult.PASS;
        }
        if (player.isShiftKeyDown()) return tryEmptyInputItems(level, controller, player);
        if (controller.isAssembled()) return GlarePowerTerminalOpener.open(level, pos, player);
        return BuildToolItem.suggest(level, player, ModBuildables.CYCLOTRON_FORGE.get());
    }

    /**
     * Shift + empty hand on the controller or any proxy: hand the input items back to the player.
     * Returns PASS when it does not apply (not assembled, hand not empty, or no input items).
     */
    public static InteractionResult tryEmptyInputItems(Level level, @Nullable CyclotronControllerBlockEntity controller,
            Player player) {
        if (controller == null || !controller.isAssembled() || !player.isShiftKeyDown()
                || !player.getMainHandItem().isEmpty() || !controller.hasInputItems()) {
            return InteractionResult.PASS;
        }
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (controller.giveInputItemsTo(player)) {
            level.playSound(null, player.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.2F,
                    1.0F + level.random.nextFloat() * 0.4F);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        Runnable replaceWithFrame = !state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof CyclotronControllerBlockEntity controller
                ? controller.prepareBreak(pos.immutable(), newState) : () -> {};
        // Also destroys the block entity, which drops whatever dismantling the machine hasn't already taken
        IBE.onRemove(state, level, pos, newState);
        replaceWithFrame.run();
    }

    /// An assembled controller goes back into its frame, so it must not also drop. Explosions and block breakers work out
    /// drops before the block is removed.
    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof CyclotronControllerBlockEntity controller && controller.isAssembled()) return List.of();
        return super.getDrops(state, params);
    }

    @Override
    public Class<CyclotronControllerBlockEntity> getBlockEntityClass() {
        return CyclotronControllerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CyclotronControllerBlockEntity> getBlockEntityType() {
        return ModBlockEntities.CYCLOTRON_CONTROLLER_BE.get();
    }
}
