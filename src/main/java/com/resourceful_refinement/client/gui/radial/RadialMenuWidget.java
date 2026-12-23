package com.resourceful_refinement.client.gui.radial;

import com.resourceful_refinement.client.gui.PanelText;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;

/** A menu that is part of another screen and always open. One texel is one unit of the screen it is in. */
public class RadialMenuWidget extends AbstractWidget {
    /** How far outside the artwork still counts as the menu. */
    private static final int MARGIN = 4;

    private final RadialMenuView<?> view;
    private final int reach;

    public RadialMenuWidget(RadialMenuDefinition<?> menu, int centreX, int centreY) {
        super(centreX - menu.size().canvas() / 2, centreY - menu.size().canvas() / 2, menu.size().canvas(), menu.size().canvas(), menu.title());
        this.reach = menu.size().outerRadius() + MARGIN;
        this.view = new RadialMenuView<>(menu, reach);
    }

    private double fromCentreX(double mouseX) {
        return mouseX - getX() - width / 2.0;
    }

    private double fromCentreY(double mouseY) {
        return mouseY - getY() - height / 2.0;
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return active && visible && Math.hypot(fromCentreX(mouseX), fromCentreY(mouseY)) <= reach;
    }

    @Override
    protected boolean clicked(double mouseX, double mouseY) {
        return isMouseOver(mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!isValidClickButton(button) || !clicked(mouseX, mouseY)) return false;
        view.moveCursor(fromCentreX(mouseX), fromCentreY(mouseY));
        choose();
        return true;
    }

    private void choose() {
        switch (view.click()) {
            case CHOOSE -> {
                if (view.turnPage()) return;
                RadialEntry<?> entry = view.chosen();
                view.confirm(false);
                if (entry.submenu() != null) RadialMenus.openFixed(entry.submenu().get());
                else view.select();
            }
            case REFUSE -> view.refuse();
            case CANCEL, STAY_OPEN -> {}
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY == 0 || !isMouseOver(mouseX, mouseY)) return false;
        view.scroll(scrollY);
        return true;
    }

    /** Number keys work once the menu has been clicked or tabbed to. */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!view.pressNumber(keyCode)) return false;
        choose();
        return true;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        view.moveCursor(fromCentreX(mouseX), fromCentreY(mouseY));
        graphics.pose().pushPose();
        graphics.pose().translate(getX() + width / 2f, getY() + height / 2f, 0);
        view.draw(graphics, PanelText.pixelsPerUnit(graphics));
        graphics.pose().popPose();
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
