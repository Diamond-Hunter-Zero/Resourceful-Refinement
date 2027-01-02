package com.resourceful_refinement.client.gui.toolbar;

import net.minecraft.client.gui.GuiGraphics;

/** Draws a 16x16 icon. The toolbar tints it through the shader colour. Create's fit as {@code AllIcons.I_TOOL_ROTATE::render}. */
@FunctionalInterface
public interface ToolbarIcon {
    void draw(GuiGraphics graphics, int x, int y);
}
