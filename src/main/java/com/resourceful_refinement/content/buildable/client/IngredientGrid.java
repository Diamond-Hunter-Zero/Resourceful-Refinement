package com.resourceful_refinement.content.buildable.client;

import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.List;

/**
 * Item icons with a label such as "3/8" beneath each. Columns are as wide as the longest label needs.
 *
 * @param pixels    screen pixels to each unit of the space it is drawn in
 * @param textScale size of the labels, chosen so that each texel still covers whole screen pixels
 */
record IngredientGrid(List<Cell> cells, int columns, int cellWidth, int cellHeight, float pixels, float textScale) {
    static final int DONE = 0x7FD46A;
    static final int MISSING = 0xD8D8D8;
    static final int SURPLUS = 0xF2C16D;

    private static final int ICON = 16;
    private static final int GAP = 4;
    /** Small labels are at most this size, compared with normal text. */
    private static final float SMALL_TEXT = 2 / 3f;
    private static final long CYCLE_MILLIS = 1000;

    record Cell(SizedIngredient ingredient, String label, int colour) {
        /** @param have how many there are of the number required */
        static Cell of(SizedIngredient ingredient, int have) {
            int colour = have < ingredient.count() ? MISSING : have == ingredient.count() ? DONE : SURPLUS;
            return new Cell(ingredient, have + "/" + ingredient.count(), colour);
        }

        /** Ingredients that accept several items show each in turn. */
        private ItemStack icon() {
            ItemStack[] items = ingredient.getItems();
            return items.length == 0 ? ItemStack.EMPTY : items[(int) (Util.getMillis() / CYCLE_MILLIS % items.length)];
        }
    }

    /** Fills one row if everything fits in it, and otherwise makes the rows as even as possible. */
    static IngredientGrid of(GuiGraphics graphics, Font font, List<Cell> cells, int maxColumns, boolean smallLabels) {
        float pixels = (float) Minecraft.getInstance().getWindow().getGuiScale() * graphics.pose().last().pose().m00();
        float textScale = smallLabels ? Math.max(1, (int) (pixels * SMALL_TEXT + 0.01f)) / pixels : 1;
        int widest = Mth.ceil(textScale * cells.stream().mapToInt(cell -> font.width(cell.label()) - 1).max().orElse(0));
        int rows = Math.max(1, (cells.size() + maxColumns - 1) / maxColumns);
        return new IngredientGrid(cells, Math.max(1, (cells.size() + rows - 1) / rows), Math.max(ICON, widest) + GAP, ICON + 1 + Mth.ceil(font.lineHeight * textScale) + GAP / 2, pixels, textScale);
    }

    int width() {
        return columns * cellWidth - GAP;
    }

    int height() {
        return (cells.size() + columns - 1) / columns * cellHeight - GAP / 2 - 1;
    }

    /** @param showIcons items can't be drawn see-through, so leave them out while fading in */
    void draw(GuiGraphics graphics, Font font, int left, int top, int alpha, boolean showIcons) {
        for (int i = 0; i < cells.size(); i++) {
            Cell cell = cells.get(i);
            int centre = left + i % columns * cellWidth + (cellWidth - GAP) / 2;
            int y = top + i / columns * cellHeight;
            if (showIcons) graphics.renderFakeItem(cell.icon(), centre - ICON / 2, y);
            // Minecraft draws text that is almost invisible as fully solid
            if (alpha <= 12) continue;
            graphics.pose().pushPose();
            graphics.pose().translate(Math.round((centre - (font.width(cell.label()) - 1) * textScale / 2) * pixels) / pixels, y + ICON + 1, 0);
            graphics.pose().scale(textScale, textScale, 1);
            graphics.drawString(font, cell.label(), 0, 0, alpha << 24 | cell.colour(), true);
            graphics.pose().popPose();
        }
    }
}
