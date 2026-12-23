package com.resourceful_refinement.client.gui.radial;

import com.mojang.blaze3d.platform.Window;
import com.resourceful_refinement.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** An open menu: its definition, what is highlighted, and where its animation is. Hosts feed it input and draw it. */
final class RadialMenuView<T> {
    private final RadialMenuDefinition<T> definition;
    private final RadialMenuModel model;
    private final RadialAnimator animator;
    private int lastHighlighted = RadialMenuModel.NONE;

    RadialMenuView(RadialMenuDefinition<T> definition, double outerLimit) {
        this.definition = definition;
        this.model = new RadialMenuModel(definition.layout(), definition::slot, definition.size().deadZone(), outerLimit);
        this.animator = new RadialAnimator(definition.layout(), definition.theme().timings(), ClientConfig.REDUCED_MOTION.get(), now());
    }

    static double now() {
        return Util.getNanos() / 1e6;
    }

    RadialMenuDefinition<T> definition() {
        return definition;
    }

    RadialAnimator animator() {
        return animator;
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    /** Moves the cursor to a position relative to the centre, in texels. */
    void moveCursor(double x, double y) {
        model.moveCursor(x, y);
        highlightChanged();
    }

    void scroll(double amount) {
        // Scrolling down goes clockwise, like moving to the next hotbar slot
        model.scroll((int) -Math.signum(amount));
        highlightChanged();
    }

    /** Highlights the entry for a number key, if the key is one. */
    boolean pressNumber(int keyCode) {
        boolean found = model.highlight(keyCode - com.mojang.blaze3d.platform.InputConstants.KEY_1);
        highlightChanged();
        return found;
    }

    RadialMenuModel.Outcome click() {
        return model.click();
    }

    RadialMenuModel.Outcome release(long millisHeld) {
        return model.release(millisHeld);
    }

    RadialEntry<T> chosen() {
        return definition.entries().get(model.highlighted());
    }

    private void highlightChanged() {
        int highlighted = model.highlighted();
        if (highlighted == lastHighlighted) return;
        lastHighlighted = highlighted;
        animator.highlight(highlighted, now());
        if (highlighted == RadialMenuModel.NONE) return;
        int count = definition.layout().count();
        definition.theme().sounds().highlight().play(0.9f + 0.2f * highlighted / (count - 1));
        RadialEntry<T> entry = definition.entries().get(highlighted);
        Minecraft.getInstance().getNarrator().sayNow(entry.enabled().getAsBoolean() ? entry.label()
                : Component.translatable("gui.resourceful_refinement.radial.unavailable", entry.label()));
    }

    // -------------------------------------------------------------------------
    // Results
    // -------------------------------------------------------------------------
    void playOpened() {
        definition.theme().sounds().open().play(1);
    }

    void refuse() {
        definition.theme().sounds().refuse().play(1);
    }

    /** Starts the closing animation. */
    void cancel() {
        definition.theme().sounds().cancel().play(1);
        animator.highlight(RadialMenuModel.NONE, now());
        animator.closeCancelled(now());
    }

    /** Plays the animation for the highlighted entry being chosen. */
    void confirm(boolean closing) {
        definition.theme().sounds().confirm().play(1);
        if (closing) animator.closeConfirmed(model.highlighted(), now());
        else animator.flash(model.highlighted(), now());
    }

    void select() {
        definition.onSelect().accept(chosen().value());
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------
    /** Draws the menu around the origin. One unit must be one texel. */
    void draw(GuiGraphics graphics, float pixelsPerTexel) {
        RadialMenuRenderer.draw(graphics, definition, model, animator, now(), pixelsPerTexel);
    }

    /** Draws the menu in the middle of the window, over a darkened background. */
    void drawInWindow(GuiGraphics graphics) {
        Window window = Minecraft.getInstance().getWindow();
        double alpha = animator.hubAlpha(now());
        int scrim = definition.theme().scrim();
        graphics.fill(0, 0, graphics.guiWidth(), graphics.guiHeight(), (int) ((scrim >>> 24) * alpha) << 24 | scrim & 0xFFFFFF);

        int scale = RadialGeometry.pixelsPerTexel(window.getWidth(), window.getHeight());
        float guiScale = (float) window.getGuiScale();
        graphics.pose().pushPose();
        graphics.pose().translate(window.getWidth() / 2 / guiScale, window.getHeight() / 2 / guiScale, 0);
        graphics.pose().scale(scale / guiScale, scale / guiScale, 1);
        draw(graphics, scale);
        graphics.pose().popPose();
    }

    /** Moves the cursor to a position in GUI units, for a menu in the middle of the window. */
    void moveCursorInWindow(double guiX, double guiY) {
        Window window = Minecraft.getInstance().getWindow();
        double scale = RadialGeometry.pixelsPerTexel(window.getWidth(), window.getHeight());
        moveCursor((guiX * window.getGuiScale() - window.getWidth() / 2) / scale, (guiY * window.getGuiScale() - window.getHeight() / 2) / scale);
    }
}
