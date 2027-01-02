package com.resourceful_refinement.content.glare;

import com.resourceful_refinement.registry.ModDataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

public class GlareNodeBlockItem extends BlockItem {
    public GlareNodeBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return !stack.getOrDefault(ModDataComponents.GLARE_TARGETS.get(), GlareTargetsData.EMPTY).isEmpty()
                || super.isFoil(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        int targets = stack.getOrDefault(ModDataComponents.GLARE_TARGETS.get(), GlareTargetsData.EMPTY).targets().size();
        if (targets > 0) {
            tooltip.add(Component.translatable("tooltip.resourceful_refinement.glare.linking_targets", targets));
        }
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        ItemStack stack = context.getItemInHand();
        if (player != null && player.isShiftKeyDown()) {
            // Crouch-clicking a block places first (e.g. onto an interactable block); placement links the new
            // node to its pre-linked targets. Only if nothing could be placed does the click clear the targets.
            InteractionResult placed = super.useOn(context);
            if (placed.consumesAction()) {
                return placed;
            }
            GlareTargetsData targets = stack.getOrDefault(ModDataComponents.GLARE_TARGETS.get(), GlareTargetsData.EMPTY);
            if (targets.isEmpty()) {
                return placed;
            }
            if (!context.getLevel().isClientSide) {
                GlareService.clearTargets(stack, player);
            }
            return InteractionResult.SUCCESS;
        }
        BlockEntity be = context.getLevel().getBlockEntity(context.getClickedPos());
        if (be instanceof IGlareNode node && node.allowsManualGlareLinks()) {
            if (!context.getLevel().isClientSide && player != null) {
                GlareService.tryAddTarget(stack, context.getLevel(), context.getClickedPos(), player);
            }
            return InteractionResult.SUCCESS;
        }
        return super.useOn(context);
    }

    /** Crouch-using the item at the air clears its pre-linked targets. */
    @Override
    public net.minecraft.world.InteractionResultHolder<ItemStack> use(net.minecraft.world.level.Level level, Player player,
                                                                     net.minecraft.world.InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isShiftKeyDown()
                && !stack.getOrDefault(ModDataComponents.GLARE_TARGETS.get(), GlareTargetsData.EMPTY).isEmpty()) {
            if (!level.isClientSide) {
                GlareService.clearTargets(stack, player);
            }
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        return super.use(level, player, hand);
    }

    @Override
    public InteractionResult place(BlockPlaceContext context) {
        ItemStack stack = context.getItemInHand();
        GlareTargetsData targets = stack.getOrDefault(ModDataComponents.GLARE_TARGETS.get(), GlareTargetsData.EMPTY);
        InteractionResult result = super.place(context);
        if (result.consumesAction() && !context.getLevel().isClientSide && context.getLevel() instanceof ServerLevel server && !targets.isEmpty()) {
            BlockPos placedPos = findPlacedNodePos(context, server);
            if (placedPos != null && GlareService.ensureLiveNodeRegistered(server, placedPos).orElse(null) instanceof IGlareNode node) {
                DimensionalNodePos from = node.getGlareNodePos();
                for (DimensionalNodePos target : targets.targets()) {
                    GlareSavedData.LinkResult linkResult = GlareService.tryLink(server, from, target);
                    if (context.getPlayer() != null && linkResult != GlareSavedData.LinkResult.CREATED && linkResult != GlareSavedData.LinkResult.ALREADY_LINKED) {
                        context.getPlayer().displayClientMessage(Component.translatable("message.resourceful_refinement.glare.link_failed." + linkResult.name().toLowerCase(java.util.Locale.ROOT)), true);
                    }
                }
                stack.remove(ModDataComponents.GLARE_TARGETS.get());
            }
        }
        return result;
    }

    private static BlockPos findPlacedNodePos(BlockPlaceContext context, ServerLevel server) {
        BlockPos clicked = context.getClickedPos();
        if (server.getBlockEntity(clicked) instanceof IGlareNode) {
            return clicked;
        }
        BlockPos adjacent = clicked.relative(context.getClickedFace());
        if (server.getBlockEntity(adjacent) instanceof IGlareNode) {
            return adjacent;
        }
        return null;
    }
}
