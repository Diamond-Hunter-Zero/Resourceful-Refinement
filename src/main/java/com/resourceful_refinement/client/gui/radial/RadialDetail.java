package com.resourceful_refinement.client.gui.radial;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** Draws extra information about the highlighted entry, below its label. */
@FunctionalInterface
public interface RadialDetail {
    /**
     * The origin is at the top centre of the free space, in texels. Large menus draw this in the hub, others underneath
     * the menu.
     */
    void draw(GuiGraphics graphics, Font font);
}
