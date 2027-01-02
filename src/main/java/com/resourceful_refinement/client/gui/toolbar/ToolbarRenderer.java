package com.resourceful_refinement.client.gui.toolbar;

import org.jetbrains.annotations.Nullable;
import com.mojang.blaze3d.systems.RenderSystem;
import com.simibubi.create.AllKeys;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.List;

final class ToolbarRenderer {
    private static final int TILE = 16;
    private static final int SELECTED_RISE = 10;
    private static final int STATUS_LINE = 11;
    /** Minecraft draws text that is almost invisible as fully solid. */
    private static final int MIN_TEXT_ALPHA = 12;

    private ToolbarRenderer() {}

    /**
     * @param opacity how far the description has faded in
     * @param motion  how far the toolbar has moved up
     */
    static void draw(GuiGraphics graphics, Font font, HudToolbar<?> toolbar, boolean focused, float opacity, float motion) {
        List<? extends HudToolbar.Tool<?>> tools = toolbar.tools();
        ToolbarTheme theme = toolbar.theme();
        // Measured over every tool, so that nothing changes size when changing tool
        int widestLabel = tools.stream().mapToInt(tool -> font.width(tool.label())).max().orElse(0);
        int widestLine = tools.stream().flatMap(tool -> tool.description().stream()).mapToInt(font::width).max().orElse(0);
        int width = ToolbarLayout.width(graphics.guiWidth(), tools.size(), widestLabel, widestLine);
        int lines = tools.stream().mapToInt(tool -> wrap(font, tool, width).size()).max().orElse(0);
        ToolbarLayout layout = ToolbarLayout.of(graphics.guiWidth(), graphics.guiHeight(), width, tools.size(), widestLabel, lines);

        graphics.pose().pushPose();
        float scale = (float) Minecraft.getInstance().getWindow().getGuiScale();
        graphics.pose().translate(0, -Math.round(motion * layout.lift() * scale) / scale, 0);
        RenderSystem.enableBlend();
        drawBackdrop(graphics, theme, theme.barColour(), Mth.lerp(opacity, 0.5f, 0.875f), layout.left(), layout.top(), width, ToolbarLayout.HEIGHT);
        if (lines > 0) drawDescription(graphics, font, theme, layout, tools.get(toolbar.selected()), opacity);
        drawHeader(graphics, font, theme, layout, tools.size(), focused, toolbar.status());
        for (int i = 0; i < tools.size(); i++) drawTool(graphics, font, theme, layout, tools.get(i), i, i == toolbar.selected(), opacity);
        graphics.setColor(1, 1, 1, 1);
        ToolbarReadout readout = toolbar.readout();
        if (readout != null) ToolbarReadoutRenderer.draw(graphics, font, layout, readout);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }

    private static List<FormattedCharSequence> wrap(Font font, HudToolbar.Tool<?> tool, int width) {
        return tool.description().stream().flatMap(line -> font.split(line, width - 2 * ToolbarLayout.TEXT_MARGIN).stream()).toList();
    }

    private static void drawDescription(GuiGraphics graphics, Font font, ToolbarTheme theme, ToolbarLayout layout, HudToolbar.Tool<?> tool, float opacity) {
        int alpha = (int) (opacity * 255);
        if (alpha <= MIN_TEXT_ALPHA) return;
        drawBackdrop(graphics, theme, theme.descriptionColour(), opacity, layout.left(), layout.descriptionTop(), layout.width(), layout.descriptionHeight());
        int titleLines = tool.description().isEmpty() ? 0 : font.split(tool.description().get(0), layout.width() - 2 * ToolbarLayout.TEXT_MARGIN).size();
        int y = layout.descriptionTop() + ToolbarLayout.TEXT_MARGIN;
        List<FormattedCharSequence> lines = wrap(font, tool, layout.width());
        for (int i = 0; i < lines.size(); i++, y += ToolbarLayout.LINE_HEIGHT) {
            graphics.drawString(font, lines.get(i), layout.left() + ToolbarLayout.TEXT_MARGIN, y, alpha << 24 | (i < titleLines ? theme.titleColour() : theme.textColour()), false);
        }
    }

    /** What the keys do, in Create's own wording, which is already translated. A status goes on a line of its own above it. */
    private static void drawHeader(GuiGraphics graphics, Font font, ToolbarTheme theme, ToolbarLayout layout, int tools, boolean focused, @Nullable Component status) {
        int x = graphics.guiWidth() / 2, y = layout.top() - 10;
        Component hint = !focused ? CreateLang.translateDirect("gui.toolmenu.focusKey", AllKeys.TOOL_MENU.getBoundKey())
                : tools > 1 ? CreateLang.translateDirect("gui.toolmenu.cycle") : null;
        if (status == null) {
            if (hint != null) graphics.drawCenteredString(font, hint, x, y, 0xFF000000 | theme.labelColour());
            return;
        }
        if (hint != null) {
            // One screen pixel less to each texel, so that the smaller text stays crisp. Below a GUI scale of 3 that would be tiny
            float pixels = (float) Minecraft.getInstance().getWindow().getGuiScale(), scale = pixels < 3 ? 1 : (pixels - 1) / pixels;
            graphics.pose().pushPose();
            graphics.pose().translate(Math.round((x - font.width(hint) * scale / 2) * pixels) / pixels, Math.round((y + 8 * (1 - scale)) * pixels) / pixels, 0);
            graphics.pose().scale(scale, scale, 1);
            graphics.drawString(font, hint, 0, 0, 0xFF000000 | theme.labelColour());
            graphics.pose().popPose();
            y -= STATUS_LINE;
        }
        graphics.drawCenteredString(font, status, x, y, 0xFF000000 | theme.statusColour());
    }

    private static void drawTool(GuiGraphics graphics, Font font, ToolbarTheme theme, ToolbarLayout layout, HudToolbar.Tool<?> tool, int index, boolean selected, float opacity) {
        int centre = layout.columnCentre(index), y = layout.top() + 11 - (selected ? SELECTED_RISE : 0);
        float alpha = selected ? 1 : Mth.lerp(opacity, 0.2f, 1);
        if (selected) graphics.drawCenteredString(font, tool.label(), centre, layout.top() + 28 - SELECTED_RISE, 0xFF000000 | theme.labelColour());
        RenderSystem.enableBlend();
        graphics.setColor(0, 0, 0, alpha);
        tool.icon().draw(graphics, centre - 8, y + 1);
        setColour(graphics, theme.iconColour(), alpha);
        tool.icon().draw(graphics, centre - 8, y);
        graphics.setColor(1, 1, 1, 1);
    }

    private static void drawBackdrop(GuiGraphics graphics, ToolbarTheme theme, int colour, float alpha, int x, int y, int width, int height) {
        RenderSystem.enableBlend();
        setColour(graphics, colour, alpha);
        graphics.blit(theme.backdrop(), x, y, 0, 0, width, height, TILE, TILE);
        graphics.setColor(1, 1, 1, 1);
    }

    private static void setColour(GuiGraphics graphics, int colour, float alpha) {
        graphics.setColor((colour >> 16 & 0xFF) / 255f, (colour >> 8 & 0xFF) / 255f, (colour & 0xFF) / 255f, alpha);
    }
}
