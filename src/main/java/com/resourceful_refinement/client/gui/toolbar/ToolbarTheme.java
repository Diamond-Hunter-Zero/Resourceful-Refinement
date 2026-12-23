package com.resourceful_refinement.client.gui.toolbar;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.resources.ResourceLocation;

/**
 * How a toolbar looks. Colours are RGB and multiply the artwork, so the backdrop and icons should be drawn in greys.
 *
 * @param backdrop a 16x16 texture that repeats across the bar and the description box
 */
public record ToolbarTheme(ResourceLocation backdrop, int barColour, int descriptionColour, int iconColour, int labelColour, int titleColour,
                           int textColour, int statusColour) {
    /** The colours of Create's schematic toolbar. */
    public static final ToolbarTheme BLUEPRINT = new ToolbarTheme(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/toolbar/backdrop.png"),
            0x5674B5, 0x3C5191, 0xFFFFFF, 0xCCDDFF, 0xEEEEEE, 0xCCDDFF, 0xFF6B57);
    /** For when whatever the toolbar controls is in a state that can't be used. */
    public static final ToolbarTheme REFUSED = BLUEPRINT.withColours(0xB5564A, 0x823A36, 0xFFDDD6);

    /** The same artwork with another colour scheme. */
    public ToolbarTheme withColours(int bar, int description, int text) {
        return new ToolbarTheme(backdrop, bar, description, iconColour, text, titleColour, text, statusColour);
    }
}
