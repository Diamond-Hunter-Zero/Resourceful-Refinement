package com.resourceful_refinement.content.hessian_sack;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class HessianSackScreen extends AbstractContainerScreen<HessianSackMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/hessian_sack_gui.png");
    private static final int LABEL_COLOR = 0xF7EDC9;

    public HessianSackScreen(HessianSackMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 184;
        imageHeight = 174;
        titleLabelX = 10;
        titleLabelY = 7;
        inventoryLabelX = 12;
        inventoryLabelY = 74;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
    }

    /** Cream with a shadow, as the labels sit on dyed cloth rather than the usual light grey. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        // A sack can be renamed on an anvil, so its name may not fit
        FormattedText fittedTitle = font.ellipsize(title, imageWidth - 2 * titleLabelX);
        graphics.drawString(font, Language.getInstance().getVisualOrder(fittedTitle), titleLabelX, titleLabelY, LABEL_COLOR);
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, LABEL_COLOR);
    }
}
