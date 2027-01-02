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
        RadialArt art = menu.art();
        RadialMenuModel.Slot slot = menu.slot(page, segment);
        double angle = menu.layout().centreAngle(segment);
        float alpha = (float) pose.alpha();
        float brightness = 1 + 0.6f * (float) pose.flash();

        graphics.pose().pushPose();
        graphics.pose().translate(RadialGeometry.snap(RadialGeometry.xAt(angle, pose.push()), pixelsPerTexel),
                RadialGeometry.snap(RadialGeometry.yAt(angle, pose.push()), pixelsPerTexel), 0);

        int count = menu.layout().count();
        ResourceLocation wedges = menu.theme().texture(art, String.valueOf(count));
        int rows = count == 8 ? 2 : 1;
        int row = angle % 90 == 0 ? 0 : 1;
        int turns = (int) (angle / 90);
        int state = switch (slot) {
            case ENABLED -> NORMAL;
            case DISABLED -> DISABLED;
            case EMPTY -> EMPTY;
        };
        graphics.setColor(brightness, brightness, brightness, alpha);
        drawCell(graphics, wedges, art.canvas(), state, row, 4, rows, turns);
        if (slot != RadialMenuModel.Slot.EMPTY) {
            float highlight = (float) pose.highlight() * (slot == RadialMenuModel.Slot.ENABLED ? 1 : 0.25f);
            if (highlight > 0) {
                graphics.setColor(brightness, brightness, brightness, alpha * highlight);
                drawCell(graphics, wedges, art.canvas(), HIGHLIGHTED, row, 4, rows, turns);
            }
            // The highlighted segment is flat, so its shading fades out as the highlight fades in
            float shading = slot == RadialMenuModel.Slot.ENABLED ? 1 - highlight : 1;
            if (shading > 0) {
                graphics.setColor(1, 1, 1, alpha * shading);
                drawCell(graphics, menu.theme().texture(art, count + "_shading"), art.canvas(), segment % 4, segment / 4, Math.min(count, 4), rows, 0);
            }
            drawEntry(graphics, menu, menu.entry(page, segment), segment, pose, angle, pixelsPerTexel);
        }
        graphics.pose().popPose();
    }

    private static void drawEntry(GuiGraphics graphics, RadialMenuDefinition<?> menu, RadialEntry<?> entry, int segment, RadialAnimator.Pose pose, double angle, float pixelsPerTexel) {
        RadialArt art = menu.art();
        boolean enabled = entry.enabled().getAsBoolean();
        float alpha = (float) pose.iconAlpha();

        if (entry.submenu() != null) {
            graphics.setColor(1, 1, 1, alpha);
            drawMark(graphics, menu.theme().texture(art, "submenu"), art.submenu(), angle, angle % 90 == 0 ? 0 : 1, 2);
        }
        if (art.numberRadius() > 0) {
            Font font = Minecraft.getInstance().font;
            String number = String.valueOf(segment + 1);
            int x = (int) Math.round(RadialGeometry.xAt(angle, art.numberRadius())) - font.width(number) / 2;
            int y = (int) Math.round(RadialGeometry.yAt(angle, art.numberRadius())) - 3;
            graphics.setColor(1, 1, 1, 1);
            RadialInk ink = enabled ? menu.theme().ink() : menu.theme().outerInk();
            drawText(graphics, font, Component.literal(number).getVisualOrderText(), x, y, pose.highlight() > 0.5 && enabled ? ink.label() : ink.disabled(), ink, alpha);
        }

        // Items can't be drawn see-through, so they appear part-way through the fade instead
        if (alpha < 0.4f) return;
        graphics.pose().pushPose();
        graphics.pose().translate(Math.round(RadialGeometry.xAt(angle, art.iconRadius())),
                Math.round(RadialGeometry.yAt(angle, art.iconRadius())) - RadialGeometry.snap(pose.iconLift(), pixelsPerTexel), 0);
        float shade = enabled ? 1 : 0.35f;
        graphics.setColor(shade, shade, shade, alpha);
        entry.icon().draw(graphics, art.iconSize(), art.modelSize());
        graphics.flush();
        graphics.pose().popPose();
        RenderSystem.enableBlend();
    }

    // -------------------------------------------------------------------------
    // Hub
    // -------------------------------------------------------------------------
    private static void drawHub(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, RadialMenuModel model, float alpha) {
        RadialArt art = menu.art();
        RadialTheme theme = menu.theme();
        boolean highlighted = model.highlighted() != RadialMenuModel.NONE;
        ResourceLocation hub = theme.texture(art, "hub");
        ResourceLocation pointer = theme.texture(art, "pointer");
        graphics.setColor(1, 1, 1, alpha);
        drawCell(graphics, hub, art.canvas(), 0, 0, 2, 1, 0);

        if (art.pointerIsCog()) {
            int step = highlighted ? (int) Math.round(model.pointerAngle() / 11.25) : 0;
            drawCell(graphics, pointer, art.pointer().canvas(), step % 4, 0, 4, 1, 0);
        } else if (highlighted) {
            int step = (int) Math.round(model.pointerAngle() / 22.5) % 16;
            drawMark(graphics, pointer, art.pointer(), step * 22.5, step % 4, 4);
        }
        if (!highlighted) drawCell(graphics, hub, art.cross().canvas(), 1, 0, 2, 1, 0);
        graphics.setColor(1, 1, 1, 1);
        drawText(graphics, menu, page, highlighted ? menu.entry(page, model.highlighted()) : null, alpha);
    }

    private static void drawText(GuiGraphics graphics, RadialMenuDefinition<?> menu, int page, RadialEntry<?> entry, float alpha) {
        if (alpha < 0.05f) return;
        Font font = Minecraft.getInstance().font;
        RadialArt art = menu.art();
        RadialInk ink = menu.theme().ink(), outerInk = menu.theme().outerInk();
        boolean large = menu.size() == RadialSize.LARGE;
        Component title = menu.title(page);
        if (entry == null) {
            if (!large) return;
            boolean labelled = menu.centreLabel() != null;
            drawTitle(graphics, font, ink, labelled ? menu.centreLabel() : title, -25, alpha);
            // The title would have said this
            if (labelled && menu.pages() > 1) {
                drawCentred(graphics, font, Component.translatable("gui.resourceful_refinement.radial.page", page + 1, menu.pages()).getVisualOrderText(), 18, ink.disabled(), ink, alpha);
            }
            return;
        }

        boolean enabled = entry.enabled().getAsBoolean();
        boolean detailInHub = large && entry.detail() != null;
        List<FormattedCharSequence> lines = font.split(entry.label(), Math.max(1, art.hubTextWidth()));
        // Only just inside the window when a large menu fills it
        int below = art.outerRadius() + 7;
        if (fitsInHub(font, entry.label(), lines.size(), large ? 3 : 2, art.hubTextWidth())) {
            int height = lines.size() * LINE_HEIGHT - 2;
            int top = detailInHub ? -14 : -height / 2;
            for (int i = 0; i < lines.size(); i++) drawCentred(graphics, font, lines.get(i), top + i * LINE_HEIGHT, enabled ? ink.label() : ink.disabled(), ink, alpha);
            if (large) {
                drawTitle(graphics, font, ink, title, top - 16, alpha);
                drawLine(graphics, ink, top - 5, alpha);
                drawLine(graphics, ink, top + height + 3, alpha);
                if (detailInHub) drawDetail(graphics, font, entry.detail(), 0, top + height + 7, ink, alpha);
            }
        } else {
            FormattedCharSequence label = entry.label().getVisualOrderText();
            int half = font.width(label) / 2 + 4;
            graphics.fill(-half, below - 3, half, below + 9, (int) (alpha * 0xC0) << 24 | outerInk.plate());
            RenderSystem.enableBlend();
            drawCentred(graphics, font, label, below, enabled ? outerInk.label() : outerInk.disabled(), outerInk, alpha);
            below += 14;
            if (detailInHub) drawDetail(graphics, font, entry.detail(), 0, -14, ink, alpha);
        }
        if (!detailInHub && entry.detail() != null) drawDetail(graphics, font, entry.detail(), 0, below, outerInk, alpha);
        if (entry.sidePanel() != null) {
            drawDetail(graphics, font, (g, f, unused) -> entry.sidePanel().draw(g, f, menu.theme()), art.outerRadius() + 12, 0, ink, alpha);
        }
    }

    /** False if the label needs too many lines, or has a word that would be cut in two. */
    private static boolean fitsInHub(Font font, Component label, int lines, int maxLines, int width) {
        if (width == 0 || lines > maxLines) return false;
        for (String word : label.getString().split(" ")) {
            if (font.width(FormattedText.of(word, label.getStyle())) > width) return false;
        }
        return true;
    }

    private static void drawTitle(GuiGraphics graphics, Font font, RadialInk ink, Component title, int y, float alpha) {
        drawCentred(graphics, font, title.getVisualOrderText(), y, ink.title(), ink, alpha);
    }

    private static void drawDetail(GuiGraphics graphics, Font font, RadialDetail detail, int x, int y, RadialInk ink, float alpha) {
        // Details draw themselves, so they can't fade
        if (alpha < 0.5f) return;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        detail.draw(graphics, font, ink);
        graphics.pose().popPose();
        RenderSystem.enableBlend();
    }

    private static void drawLine(GuiGraphics graphics, RadialInk ink, int y, float alpha) {
        graphics.fill(-32, y, 32, y + 1, (int) (alpha * 255) << 24 | ink.line());
        RenderSystem.enableBlend();
    }

    private static void drawCentred(GuiGraphics graphics, Font font, FormattedCharSequence text, int y, int colour, RadialInk ink, float alpha) {
        drawText(graphics, font, text, -font.width(text) / 2, y, colour, ink, alpha);
    }

    private static void drawText(GuiGraphics graphics, Font font, FormattedCharSequence text, int x, int y, int colour, RadialInk ink, float alpha) {
        // Minecraft draws text that is almost invisible as fully solid
        if (alpha < 0.05f) return;
        graphics.drawString(font, text, x, y, (int) (alpha * 255) << 24 | colour, ink.shadow());
        RenderSystem.enableBlend();
    }

    /** Draws a mark whose sheet has cells for directions up to a quarter turn. Shifted by whole texels, so it stays crisp. */
    private static void drawMark(GuiGraphics graphics, ResourceLocation sheet, RadialArt.Mark mark, double angle, int column, int columns) {
        graphics.pose().pushPose();
        graphics.pose().translate(Math.round(RadialGeometry.xAt(angle, mark.shift())), Math.round(RadialGeometry.yAt(angle, mark.shift())), 0);
        drawCell(graphics, sheet, mark.canvas(), column, 0, columns, 1, (int) (angle / 90));
        graphics.pose().popPose();
    }

    /** Draws one cell of a sheet, stretched over a canvas and turned clockwise by a number of quarter turns. */
    private static void drawCell(GuiGraphics graphics, ResourceLocation sheet, int canvas, int column, int row, int columns, int rows, int turns) {
        graphics.pose().pushPose();
        if (turns != 0) graphics.pose().mulPose(Axis.ZP.rotationDegrees(90 * turns));
        graphics.blit(sheet, -canvas / 2, -canvas / 2, column * canvas, row * canvas, canvas, canvas, columns * canvas, rows * canvas);
        graphics.pose().popPose();
    }
}
