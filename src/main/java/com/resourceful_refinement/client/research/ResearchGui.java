package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchIngredient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.InventoryMenu;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.FluidStack;

/** Colours and drawing shared by the parts of {@link ResearchTreeScreen}. */
final class ResearchGui {
    static final int BACKGROUND = 0xFF08101D;
    static final int PANEL = 0xFF060A13;
    static final int PANEL_ALT = 0xFF0B1020;
    static final int BORDER = 0xFF4D5868;
    static final int TEXT = 0xFFE8ECF0;
    static final int MUTED = 0xFF9BA5B1;
    static final int FADED = 0xFF66707C;
    static final int ACCENT = 0xFFFFC857;
    static final int PROGRESS = 0xFF4BE7D5;
    static final int LOCKED = 0xFFFF8B38;
    static final int LOCKED_FOR_PLAYER = 0xFFE5C65F;
    static final int UNLOCKED = 0xFF79D889;

    private ResearchGui() {}

    static Component text(String key, Object... args) {
        return Component.translatable("gui.resourceful_refinement.research." + key, args);
    }

    static boolean isInside(double mouseX, double mouseY, int x, int y, int width, int height) {
        return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
    }

    static void drawButton(GuiGraphics graphics, Font font, Component label, int x, int y, int width, int height, boolean enabled, boolean hovered) {
        graphics.fill(x, y, x + width, y + height, !enabled ? 0xFF141821 : hovered ? 0xFF26374D : 0xFF19283A);
        graphics.renderOutline(x, y, width, height, enabled ? ACCENT : FADED);
        graphics.drawCenteredString(font, label, x + width / 2, y + (height - font.lineHeight) / 2 + 1, enabled ? TEXT : FADED);
    }

    /** @param progress from 0 to 1 */
    static void drawBar(GuiGraphics graphics, int x, int y, int width, int height, float progress, int colour) {
        graphics.fill(x, y, x + width, y + height, 0xFF1B2430);
        graphics.renderOutline(x, y, width, height, BORDER);
        graphics.fill(x + 2, y + 2, x + 2 + (int) ((width - 4) * progress), y + height - 2, colour);
    }

    static void drawIngredient(GuiGraphics graphics, ResearchIngredient ingredient, int x, int y) {
        if (!ingredient.isFluid()) {
            graphics.renderItem(ingredient.item().getDefaultInstance(), x, y);
            return;
        }
        FluidStack fluid = new FluidStack(ingredient.fluid(), ResearchIngredient.BUCKET);
        if (fluid.isEmpty()) return;
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(ingredient.fluid());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(look.getStillTexture(fluid));
        int tint = look.getTintColor(fluid);
        graphics.blit(x, y, 0, 16, 16, sprite, (tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
    }
}
