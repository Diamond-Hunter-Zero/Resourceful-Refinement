package com.resourceful_refinement.client.gui.radial;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Deque;

/** Shows a menu in the middle of the window. Open it through {@link RadialMenus}. */
public class RadialMenuScreen extends Screen {
    private final @Nullable Screen parent;
    /** The menu being shown, on top of the ones it was opened from. */
    private final Deque<RadialMenuView<?>> views = new ArrayDeque<>();
    private final long openedAt = Util.getMillis();
    /** The key that opened the menu, or null for a fixed menu. */
    private final @Nullable KeyMapping key;
    /** Whether the key hasn't been let go of yet. Once it has, a menu that is still open is a fixed menu. */
    private boolean held;
    private boolean windowWasActive;

    RadialMenuScreen(RadialMenuDefinition<?> menu, @Nullable KeyMapping key, @Nullable Screen parent) {
        super(menu.title());
        this.parent = parent;
        this.key = key;
        this.held = key != null;
        show(menu);
    }

    private void show(RadialMenuDefinition<?> menu) {
        RadialMenuView<?> view = new RadialMenuView<>(menu, Double.POSITIVE_INFINITY);
        views.push(view);
        view.playOpened();
    }

    private RadialMenuView<?> view() {
        return views.peek();
    }

    // -------------------------------------------------------------------------
    // Outcomes
    // -------------------------------------------------------------------------
    private void apply(RadialMenuModel.Outcome outcome) {
        switch (outcome) {
            case CHOOSE -> choose(view());
            case CANCEL -> goBack();
            case REFUSE -> {
                view().refuse();
                if (held) goBack();
            }
            case STAY_OPEN -> {}
        }
    }

    private void choose(RadialMenuView<?> view) {
        if (view.turnPage()) return;
        RadialEntry<?> entry = view.chosen();
        if (entry.submenu() != null) {
            show(entry.submenu().get());
            return;
        }
        boolean closing = held || !view.definition().stayOpen();
        view.confirm(closing);
        if (closing) leave(view);
        // Last, because it may open another screen
        view.select();
    }

    /** Returns to the menu this one was opened from, or closes if there is none. */
    private void goBack() {
        if (views.size() > 1) {
            views.pop();
            view().playOpened();
            return;
        }
        view().cancel();
        leave(view());
    }

    private void leave(RadialMenuView<?> view) {
        minecraft.setScreen(parent);
        if (parent == null) RadialMenuOverlay.playClosing(view);
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    /** Opening a screen makes Minecraft forget every held key, so the release has to be caught here. */
    private boolean released() {
        RadialMenuModel.Outcome outcome = view().release(Util.getMillis() - openedAt);
        if (!view().hasTurnedByResting()) apply(outcome);
        held = false;
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!held || !key.matchesMouse(button)) return super.mouseReleased(mouseX, mouseY, button);
        view().moveCursorInWindow(mouseX, mouseY);
        return released();
    }

    @Override
    public boolean keyReleased(int keyCode, int scanCode, int modifiers) {
        if (!held || !key.matches(keyCode, scanCode)) return super.keyReleased(keyCode, scanCode, modifiers);
        return released();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != InputConstants.MOUSE_BUTTON_LEFT && button != InputConstants.MOUSE_BUTTON_RIGHT) return false;
        view().moveCursorInWindow(mouseX, mouseY);
        apply(view().click());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0) view().scroll(scrollY);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (key != null && key.matches(keyCode, scanCode)) {
            // While it is held, the keyboard keeps repeating the press
            if (!held) goBack();
            return true;
        }
        if (view().pressNumber(keyCode)) {
            apply(view().click());
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Called when Escape is pressed. */
    @Override
    public void onClose() {
        goBack();
    }

    @Override
    public void tick() {
        // The release will go to another program, so it would never arrive here
        boolean active = minecraft.isWindowActive();
        if (held && windowWasActive && !active) {
            view().cancel();
            leave(view());
        }
        windowWasActive = active;
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------
    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // The coordinates passed in are rounded to GUI units, which is too coarse at large GUI scales
        view().moveCursorInWindow(minecraft.mouseHandler.xpos() * width / minecraft.getWindow().getScreenWidth(),
                minecraft.mouseHandler.ypos() * height / minecraft.getWindow().getScreenHeight());
        if (held) view().turnPageByResting();
        view().drawInWindow(graphics);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
