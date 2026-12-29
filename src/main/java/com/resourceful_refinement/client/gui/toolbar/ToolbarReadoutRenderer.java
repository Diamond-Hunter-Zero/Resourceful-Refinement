package com.resourceful_refinement.client.gui.toolbar;

import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Draws a {@link ToolbarReadout} on a solid plate, so that it stays readable whatever is behind it. */
public final class ToolbarReadoutRenderer {
    /** Stretched to fit without scaling its edges. Panels beside a readout can use it too. */
    public static final ResourceLocation PLATE = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "toolbar/readout");
    private static final int MARGIN = 7, MIN_INNER = 46;
    private static final int TITLE_Y = 5, LINE_Y = 15, VALUE_Y = 18, PIPS_Y = 28, PIP_HEIGHT = 3, MIN_PIP = 2;
    public static final int TITLE = 0xF2C16D, LINE = 0x7A5A24;
    private static final int VALUE = 0xFFFFFF;
    private static final int PIP = 0xBF9A44, PIP_SHINE = 0xF2C16D, PIP_EMPTY = 0x4D5262, PIP_EMPTY_SHADE = 0x121317, FLASH = 0xFFF3D0;
    /** How long a value that has just changed stands out for. */
    private static final double FLASH_MILLIS = 350;

    private static Component lastTitle;
    private static int lastValue;
    private static double changedAt = Double.NEGATIVE_INFINITY;
    private static double lastDraw;

    private ToolbarReadoutRenderer() {}

    static void draw(GuiGraphics graphics, Font font, ToolbarLayout layout, ToolbarReadout readout) {
        int width = width(font, readout);
        draw(graphics, font, readout, layout.readoutLeft(graphics.guiWidth(), width), layout.readoutTop(graphics.guiWidth(), width));
    }

    /** The same for every value the readout can show. Its height is {@link ToolbarLayout#READOUT_HEIGHT}. */
    public static int width(Font font, ToolbarReadout readout) {
        int widestValue = readout.values().stream().mapToInt(font::width).max().orElse(0);
        int inner = Math.max(MIN_INNER, Math.max(font.width(readout.title()), widestValue)), steps = readout.values().size();
        // Widened until every pip is the same size and the row is as long as the line
        if (hasPips(inner, steps)) inner = Mth.positiveCeilDiv(inner + 1, steps) * steps - 1;
        return inner + 2 * MARGIN;
    }

    private static boolean hasPips(int inner, int steps) {
        return steps * (MIN_PIP + 1) <= inner + 1;
    }

    public static void draw(GuiGraphics graphics, Font font, ToolbarReadout readout, int left, int top) {
        double now = Util.getNanos() / 1e6;
        // One that has only just appeared hasn't changed
        if (!readout.title().equals(lastTitle) || now - lastDraw > FLASH_MILLIS) changedAt = Double.NEGATIVE_INFINITY;
        else if (readout.current() != lastValue) changedAt = now;
        lastTitle = readout.title();
        lastValue = readout.current();
        lastDraw = now;
        float flash = (float) Mth.clamp(1 - (now - changedAt) / FLASH_MILLIS, 0, 1);

        int width = width(font, readout), inner = width - 2 * MARGIN, steps = readout.values().size(), pip = (inner + 1) / steps - 1;

        RenderSystem.enableBlend();
        graphics.blitSprite(PLATE, left, top, width, ToolbarLayout.READOUT_HEIGHT);
        drawCentred(graphics, font, readout.title(), left + width / 2, top + TITLE_Y, TITLE);
        graphics.fill(left + MARGIN, top + LINE_Y, left + width - MARGIN, top + LINE_Y + 1, 0xFF000000 | LINE);
        drawCentred(graphics, font, readout.value(), left + width / 2, top + VALUE_Y, FastColor.ARGB32.lerp(flash, 0xFF000000 | VALUE, 0xFF000000 | PIP_SHINE));
        if (hasPips(inner, steps)) {
            int x = left + MARGIN;
            for (int i = 0; i < steps; i++, x += pip + 1) drawPip(graphics, x, top + PIPS_Y, pip, i <= readout.current(), i == readout.current() ? flash : 0);
        } else {
            // Too many steps to tell apart
            int filled = Math.round(inner * (readout.current() + 1f) / steps);
            drawPip(graphics, left + MARGIN, top + PIPS_Y, inner, false, 0);
            drawPip(graphics, left + MARGIN, top + PIPS_Y, filled, true, flash);
        }
    }

    private static void drawCentred(GuiGraphics graphics, Font font, Component text, int x, int y, int colour) {
        graphics.drawString(font, text, x - font.width(text) / 2, y, 0xFF000000 | colour, true);
    }

    /** Filled ones are lit from above, empty ones are sunk into the plate. */
    private static void drawPip(GuiGraphics graphics, int x, int y, int width, boolean filled, float flash) {
        int body = filled ? FastColor.ARGB32.lerp(flash, 0xFF000000 | PIP, 0xFF000000 | FLASH) : 0xFF000000 | PIP_EMPTY;
        int edge = filled ? FastColor.ARGB32.lerp(flash, 0xFF000000 | PIP_SHINE, 0xFF000000 | FLASH) : 0xFF000000 | PIP_EMPTY_SHADE;
        graphics.fill(x, y, x + width, y + PIP_HEIGHT, body);
        graphics.fill(x, y, x + width, y + 1, edge);
    }
}
