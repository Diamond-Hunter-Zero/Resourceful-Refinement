package com.resourceful_refinement.client.gui.radial;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The colours a theme writes in, which have to suit what is behind the text. All are RGB.
 *
 * @param label    names of entries that can be chosen
 * @param disabled names of entries that can't, and numbers
 * @param detail   extra information
 * @param done     information about something that is complete
 * @param line     lines around the label
 * @param plate    background for text that needs one
 * @param shadow   whether text has a shadow, which only suits light text
 */
public record RadialInk(int label, int title, int disabled, int detail, int done, int line, int plate, boolean shadow) {
    /** Light text for dark backgrounds. */
    public static final RadialInk BRASS = new RadialInk(0xFFFFFF, 0xF2C16D, 0x8B8B8B, 0xA0A0A0, 0x7FD46A, 0xBF9A44, 0x141414, true);
    /** Dark blue text for pale paper. */
    public static final RadialInk BLUEPRINT = new RadialInk(0x2C3951, 0x4A68A8, 0x62739A, 0x566788, 0x2E7D32, 0x97B4E9, 0xD4DDEC, false);
    /** Goes with {@link #BLUEPRINT}, for text that isn't on the paper. */
    public static final RadialInk BLUEPRINT_DARK = new RadialInk(0xFFFFFF, 0xCCDDFF, 0x9FB0D0, 0xCCDDFF, 0x7FD46A, 0x97B4E9, 0x2C3951, true);

    /** Draws a line of text with its middle at the origin. */
    public void drawCentred(GuiGraphics graphics, Font font, Component text, int y, int colour) {
        graphics.drawString(font, text, -font.width(text) / 2, y, 0xFF000000 | colour, shadow);
    }
}
