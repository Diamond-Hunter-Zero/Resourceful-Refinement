package com.resourceful_refinement.client.gui.radial;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Draws a menu around the origin, where one unit is one texel. Artwork is only ever moved by whole screen pixels and
 * turned by quarter turns, so it never blurs.
 */
final class RadialMenuRenderer {
    private static final int NORMAL = 0, HIGHLIGHTED = 1, DISABLED = 2, EMPTY = 3;
    private static final int LINE_HEIGHT = 10;

    private RadialMenuRenderer() {}

    static void draw(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, RadialMenuModel model, RadialAnimator animator, double now, float pixelsPerTexel) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        for (int segment = 0; segment < menu.layout().count(); segment++) {
            drawSegment(graphics, menu, page, segment, animator.pose(segment, now), pixelsPerTexel);
        }
        drawHub(graphics, menu, page, model, (float) animator.hubAlpha(now));
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    // -------------------------------------------------------------------------
    // Segments
    // -------------------------------------------------------------------------
    private static void drawSegment(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, int segment, RadialAnimator.Pose pose, float pixelsPerTexel) {
        RadialSize size = menu.size();
        RadialMenuModel.Slot slot = menu.slot(page, segment);
        double angle = menu.layout().centreAngle(segment);
        float alpha = (float) pose.alpha();
        float brightness = 1 + 0.6f * (float) pose.flash();

        graphics.pose().pushPose();
        graphics.pose().translate(RadialGeometry.snap(RadialGeometry.xAt(angle, pose.push()), pixelsPerTexel),
                RadialGeometry.snap(RadialGeometry.yAt(angle, pose.push()), pixelsPerTexel), 0);

        int count = menu.layout().count();
        ResourceLocation wedges = menu.theme().texture(size, String.valueOf(count));
        int rows = count == 8 ? 2 : 1;
        int row = angle % 90 == 0 ? 0 : 1;
        int turns = (int) (angle / 90);
        int state = switch (slot) {
            case ENABLED -> NORMAL;
            case DISABLED -> DISABLED;
            case EMPTY -> EMPTY;
        };
        graphics.setColor(brightness, brightness, brightness, alpha);
        drawCell(graphics, wedges, size, state, row, 4, rows, turns);
        if (slot != RadialMenuModel.Slot.EMPTY) {
            float highlight = (float) pose.highlight() * (slot == RadialMenuModel.Slot.ENABLED ? 1 : 0.25f);
            if (highlight > 0) {
                graphics.setColor(brightness, brightness, brightness, alpha * highlight);
                drawCell(graphics, wedges, size, HIGHLIGHTED, row, 4, rows, turns);
            }
            graphics.setColor(1, 1, 1, alpha);
            drawCell(graphics, menu.theme().texture(size, count + "_shading"), size, segment % 4, segment / 4, Math.min(count, 4), rows, 0);
            drawEntry(graphics, menu, menu.entry(page, segment), segment, pose, angle, pixelsPerTexel);
        }
        graphics.pose().popPose();
    }

    private static void drawEntry(GuiGraphics graphics, RadialMenuDefinition<?> menu, RadialEntry<?> entry, int segment, RadialAnimator.Pose pose, double angle, float pixelsPerTexel) {
        RadialSize size = menu.size();
        boolean enabled = entry.enabled().getAsBoolean();
        float alpha = (float) pose.iconAlpha();

        if (entry.submenu() != null) {
            graphics.setColor(1, 1, 1, alpha);
            drawCell(graphics, menu.theme().texture(size, "submenu"), size, angle % 90 == 0 ? 0 : 1, 0, 2, 1, (int) (angle / 90));
        }
        if (size.numberRadius() > 0) {
            Font font = Minecraft.getInstance().font;
            String number = String.valueOf(segment + 1);
            int x = (int) Math.round(RadialGeometry.xAt(angle, size.numberRadius())) - font.width(number) / 2;
            int y = (int) Math.round(RadialGeometry.yAt(angle, size.numberRadius())) - 3;
            graphics.setColor(1, 1, 1, 1);
            int colour = pose.highlight() > 0.5 && enabled ? menu.theme().labelColour() : menu.theme().disabledColour();
            drawText(graphics, font, Component.literal(number).getVisualOrderText(), x, y, colour, alpha);
        }

        // Items can't be drawn see-through, so they appear part-way through the fade instead
        if (alpha < 0.4f) return;
        graphics.pose().pushPose();
        graphics.pose().translate(Math.round(RadialGeometry.xAt(angle, size.iconRadius())),
                Math.round(RadialGeometry.yAt(angle, size.iconRadius())) - RadialGeometry.snap(pose.iconLift(), pixelsPerTexel), 0);
        float shade = enabled ? 1 : 0.35f;
        graphics.setColor(shade, shade, shade, alpha);
        entry.icon().draw(graphics, size.iconSize());
        graphics.flush();
        graphics.pose().popPose();
        RenderSystem.enableBlend();
    }

    // -------------------------------------------------------------------------
    // Hub
    // -------------------------------------------------------------------------
    private static void drawHub(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, RadialMenuModel model, float alpha) {
        RadialSize size = menu.size();
        RadialTheme theme = menu.theme();
        boolean highlighted = model.highlighted() != RadialMenuModel.NONE;
        ResourceLocation hub = theme.texture(size, "hub");
        ResourceLocation pointer = theme.texture(size, "pointer");
        graphics.setColor(1, 1, 1, alpha);
        drawCell(graphics, hub, size, 0, 0, 2, 1, 0);

        if (size == RadialSize.SMALL) {
            int step = highlighted ? (int) Math.round(model.pointerAngle() / 11.25) : 0;
            drawCell(graphics, pointer, size, step % 4, 0, 4, 1, 0);
        } else if (highlighted) {
            int step = (int) Math.round(model.pointerAngle() / 22.5) % 16;
            drawCell(graphics, pointer, size, step % 4, 0, 4, 1, step / 4);
        }
        if (!highlighted) drawCell(graphics, hub, size, 1, 0, 2, 1, 0);
        graphics.setColor(1, 1, 1, 1);
        drawText(graphics, menu, page, highlighted ? menu.entry(page, model.highlighted()) : null, alpha);
    }

    private static void drawText(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, RadialEntry<?> entry, float alpha) {
        if (alpha < 0.05f) return;
        Font font = Minecraft.getInstance().font;
        RadialSize size = menu.size();
        RadialTheme theme = menu.theme();
        boolean large = size == RadialSize.LARGE;
        Component title = menu.title(page);
        if (entry == null) {
            if (!large) return;
            boolean labelled = menu.centreLabel() != null;
            drawTitle(graphics, font, theme, labelled ? menu.centreLabel() : title, -25, alpha);
            // The title would have said this
            if (labelled && menu.pages() > 1) {
                drawCentred(graphics, font, Component.translatable("gui.resourceful_refinement.radial.page", page + 1, menu.pages()).getVisualOrderText(), 18, theme.disabledColour(), alpha);
            }
            return;
        }

        int colour = entry.enabled().getAsBoolean() ? theme.labelColour() : theme.disabledColour();
        boolean detailInHub = large && entry.detail() != null;
        List<FormattedCharSequence> lines = font.split(entry.label(), Math.max(1, size.hubTextWidth()));
        // Only just inside the window when a large menu fills it
        int below = size.outerRadius() + 7;
        if (fitsInHub(font, entry.label(), lines.size(), size)) {
            int height = lines.size() * LINE_HEIGHT - 2;
            int top = detailInHub ? -14 : -height / 2;
            for (int i = 0; i < lines.size(); i++) drawCentred(graphics, font, lines.get(i), top + i * LINE_HEIGHT, colour, alpha);
            if (large) {
                drawTitle(graphics, font, theme, title, top - 16, alpha);
                drawLine(graphics, theme, top - 5, alpha);
                drawLine(graphics, theme, top + height + 3, alpha);
                if (detailInHub) drawDetail(graphics, font, entry.detail(), 0, top + height + 7, alpha);
            }
        } else {
            FormattedCharSequence label = entry.label().getVisualOrderText();
            int half = font.width(label) / 2 + 4;
            graphics.fill(-half, below - 3, half, below + 9, (int) (alpha * 0xC0) << 24 | 0x141414);
            RenderSystem.enableBlend();
            drawCentred(graphics, font, label, below, colour, alpha);
            below += 14;
            if (detailInHub) drawDetail(graphics, font, entry.detail(), 0, -14, alpha);
        }
        if (!detailInHub && entry.detail() != null) drawDetail(graphics, font, entry.detail(), 0, below, alpha);
        if (entry.sidePanel() != null) drawDetail(graphics, font, entry.sidePanel(), size.outerRadius() + 12, 0, alpha);
    }

    /** False if the label needs too many lines, or has a word that would be cut in two. */
    private static boolean fitsInHub(Font font, Component label, int lines, RadialSize size) {
        if (size.hubTextWidth() == 0 || lines > (size == RadialSize.LARGE ? 3 : 2)) return false;
        for (String word : label.getString().split(" ")) {
            if (font.width(FormattedText.of(word, label.getStyle())) > size.hubTextWidth()) return false;
        }
        return true;
    }

    private static void drawTitle(GuiGraphics graphics, Font font, RadialTheme theme, Component title, int y, float alpha) {
        drawCentred(graphics, font, title.getVisualOrderText(), y, theme.titleColour(), alpha);
    }

    private static void drawDetail(GuiGraphics graphics, Font font, RadialDetail detail, int x, int y, float alpha) {
        // Details draw themselves, so they can't fade
        if (alpha < 0.5f) return;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        detail.draw(graphics, font);
        graphics.pose().popPose();
        RenderSystem.enableBlend();
    }

    private static void drawLine(GuiGraphics graphics, RadialTheme theme, int y, float alpha) {
        graphics.fill(-32, y, 32, y + 1, (int) (alpha * 255) << 24 | theme.lineColour());
        RenderSystem.enableBlend();
    }

    private static void drawCentred(GuiGraphics graphics, Font font, FormattedCharSequence text, int y, int colour, float alpha) {
        drawText(graphics, font, text, -font.width(text) / 2, y, colour, alpha);
    }

    private static void drawText(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int colour, float alpha) {
        // Minecraft draws text that is almost invisible as fully solid
        if (alpha < 0.05f) return;
        graphics.drawString(font, text, x, y, (int) (alpha * 255) << 24 | colour, true);
        RenderSystem.enableBlend();
    }

    /** Draws one cell of a sheet, turned clockwise by a number of quarter turns. Every cell is a whole canvas. */
    private static void drawCell(GuiGraphics graphics, ResourceLocation sheet, RadialSize size, int column, int row, int columns, int rows, int turns) {
        int canvas = size.canvas();
        graphics.pose().pushPose();
        if (turns != 0) graphics.pose().mulPose(Axis.ZP.rotationDegrees(90 * turns));
        graphics.blit(sheet, -canvas / 2, -canvas / 2, column * canvas, row * canvas, canvas, canvas, columns * canvas, rows * canvas);
        graphics.pose().popPose();
    }
}
