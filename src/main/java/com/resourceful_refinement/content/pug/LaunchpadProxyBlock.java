package com.resourceful_refinement.content.pug;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import com.simibubi.create.AllItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class LaunchpadProxyBlock extends BaseEntityBlock {
    public static final MapCodec<LaunchpadProxyBlock> CODEC = simpleCodec(LaunchpadProxyBlock::new);

    public LaunchpadProxyBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new LaunchpadProxyBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof LaunchpadProxyBlockEntity proxy)) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;
        LaunchpadControllerBlockEntity controller = proxy.getController(level);
        if (controller == null || !controller.isAssembled()) return InteractionResult.PASS;
        // Same menu the controller opens; its extra data is the controller's position, not this proxy's
        player.openMenu(controller, controller.getBlockPos());
        return InteractionResult.CONSUME;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(AllItems.WRENCH.get())) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchpadProxyBlockEntity proxy) {
            LaunchpadControllerBlockEntity controller = proxy.getController(level);
            if (controller != null) {
                LaunchpadMode mode = controller.toggleMode();
                player.displayClientMessage(Component.translatable(
                        "message.resourceful_refinement.launchpad.mode", mode.name().toLowerCase()), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighborBlock,
            BlockPos neighborPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, neighborBlock, neighborPos, movedByPiston);
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof LaunchpadProxyBlockEntity proxy) {
            LaunchpadControllerBlockEntity controller = proxy.getController(level);
            if (controller != null) controller.refreshRedstoneState();
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof LaunchpadProxyBlockEntity proxy) {
            LaunchpadControllerBlockEntity controller = proxy.getController(level);
            if (controller != null && !controller.isDisassembling()) {
                level.destroyBlock(controller.getBlockPos(), true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
