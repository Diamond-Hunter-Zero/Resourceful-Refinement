package com.resourceful_refinement.client.gui.radial;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * A titled panel beside the menu, for information about the highlighted entry that is too big for the hub. The theme
 * decides how it looks.
 *
 * @param title in the coloured band across the top
 */
public record RadialSidePanel(Component title, Layout layout) {
    /** Called every frame, so contents can change size. */
    @FunctionalInterface
    public interface Layout {
        Contents arrange(GuiGraphics graphics, Font font, RadialInk ink);
    }

    /** @param drawing its origin is at the top centre of the contents */
    public record Contents(int width, int height, RadialDetail drawing) {}

    /** The band is part of the artwork, up to and including the line below it. */
    private static final int BAND = 14, TITLE_Y = 4;
    private static final int MARGIN = 8, ABOVE = 6, BELOW = 5;

    /** The origin is on the left edge, half way down. */
    void draw(GuiGraphics graphics, Font font, RadialTheme theme) {
        RadialInk ink = theme.ink();
        Contents contents = layout.arrange(graphics, font, ink);
        // Even, so that the middle is on a whole texel and the pattern meets the edges neatly
        int half = (Math.max(font.width(title), contents.width()) + 1) / 2 + MARGIN;
        int height = (BAND + ABOVE + contents.height() + BELOW + 1) / 2 * 2;
        graphics.pose().pushPose();
        graphics.pose().translate(half, -height / 2f, 0);
        graphics.blitSprite(theme.panel(), -half, 0, 2 * half, height);
        ink.drawCentred(graphics, font, title, TITLE_Y, ink.label());
        graphics.pose().translate(0, BAND + ABOVE, 0);
        contents.drawing().draw(graphics, font, ink);
        graphics.pose().popPose();
    }
}
