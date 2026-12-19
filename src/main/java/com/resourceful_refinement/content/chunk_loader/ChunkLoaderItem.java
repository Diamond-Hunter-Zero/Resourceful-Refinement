package com.resourceful_refinement.content.chunk_loader;

import net.minecraft.ChatFormatting;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

import java.util.List;
import java.util.function.Consumer;

/**
 * Block item for both chunk loader tiers. Its tooltip reads the synced server config, so it reports the server's
 * configured area, or that chunk loading is disabled there.
 */
public class ChunkLoaderItem extends BlockItem {
    private final ChunkLoaderTier tier;

    public ChunkLoaderItem(ChunkLoaderBlock block, Properties properties) {
        super(block, properties);
        this.tier = block.getTier();
    }

    public ChunkLoaderTier getTier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (ChunkLoaderTickets.isKnownDisabled()) {
            tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.disabled")
                    .withStyle(ChatFormatting.RED));
            return;
        }
        int width = tier.areaWidth();
        tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.area", width, width)
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.kinetic",
                ChunkLoaderBlockEntity.getMinRpm()).withStyle(ChatFormatting.DARK_GRAY));
        if (tier.usesFuel()) {
            tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.fuel",
                    ChunkLoaderBlockEntity.FUEL_PER_BURN, ChunkLoaderBlockEntity.BURN_TICKS / 20)
                    .withStyle(ChatFormatting.DARK_GRAY));
        } else {
            tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.lux",
                    ChunkLoaderBlockEntity.REQUIRED_LUX).withStyle(ChatFormatting.DARK_GRAY));
        }
        tooltip.add(Component.translatable("tooltip.resourceful_refinement.chunk_loader.preview")
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return ChunkLoaderItemRenderer.INSTANCE;
            }
        });
    }
}
