package com.resourceful_refinement.client.research;

import com.resourceful_refinement.client.gui.widget.VerticalScrollBar;
import com.resourceful_refinement.content.gui.ScaledGuiCanvas;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/** A part of {@link ResearchTreeScreen} with a fixed frame around an area that scrolls once its content no longer fits. */
abstract class ResearchPanel {
    private static final int SCROLL_STEP = 18;
    private static final int SCROLL_BAR_WIDTH = 4;
    /** Stands in for the mouse while it's outside of the scrolling area. */
    private static final int NOWHERE = -10000;

    protected final ResearchTreeScreen screen;
    protected final Font font;
    protected final int x, y, width, height;
    private final int contentX, contentY, contentBottom;
    private final VerticalScrollBar scrollBar;

    /** The scrolling area reaches from contentX and contentY to just inside the panel's other corner. */
    protected ResearchPanel(ResearchTreeScreen screen, int x, int y, int width, int height, int contentX, int contentY) {
        this.screen = screen;
        this.font = screen.font();
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.contentX = contentX;
        this.contentY = contentY;
        this.contentBottom = y + height - 6;
        int visible = Math.max(1, contentBottom - contentY);
        scrollBar = new VerticalScrollBar(x + width - SCROLL_BAR_WIDTH - 2, contentY, SCROLL_BAR_WIDTH, visible, 0, visible, 0, offset -> {})
                .withStyle(false, ResearchGui.BORDER, ResearchGui.MUTED, 0);
    }

    protected boolean isVisible() {
        return true;
    }

    protected abstract int contentHeight();

    protected abstract void drawFrame(GuiGraphics graphics, int mouseX, int mouseY);

    /** Draws as if nothing was scrolled, with the mouse moved to match. */
    protected abstract void drawContent(GuiGraphics graphics, int mouseX, int mouseY);

    protected void clickFrame(int mouseX, int mouseY) {}

    protected void clickContent(int mouseX, int mouseY) {}

    final void render(GuiGraphics graphics, ScaledGuiCanvas canvas, int mouseX, int mouseY) {
        if (!isVisible()) return;
        scrollBar.setTotalItems(contentHeight());
        drawFrame(graphics, mouseX, mouseY);
        boolean over = isOverContent(mouseX, mouseY);
        canvas.enableScissor(graphics, contentX, contentY, x + width, contentBottom);
        graphics.pose().pushPose();
        graphics.pose().translate(0, -scrollBar.getOffset(), 0);
        drawContent(graphics, over ? mouseX : NOWHERE, over ? mouseY + scrollBar.getOffset() : NOWHERE);
        graphics.pose().popPose();
        graphics.disableScissor();
        scrollBar.render(graphics, mouseX, mouseY, 0);
    }

    final boolean mouseClicked(int mouseX, int mouseY) {
        if (!contains(mouseX, mouseY)) return false;
        if (scrollBar.mouseClicked(mouseX, mouseY, 0)) return true;
        if (isOverContent(mouseX, mouseY)) clickContent(mouseX, mouseY + scrollBar.getOffset());
        else clickFrame(mouseX, mouseY);
        return true;
    }

    final void mouseDragged(int mouseX, int mouseY) {
        scrollBar.mouseDragged(mouseX, mouseY, 0, 0, 0);
    }

    final void mouseReleased(int mouseX, int mouseY) {
        scrollBar.mouseReleased(mouseX, mouseY, 0);
    }

    final boolean mouseScrolled(int mouseX, int mouseY, double amount) {
        if (!contains(mouseX, mouseY)) return false;
        scrollBar.scrollBy((int) Math.round(-amount * SCROLL_STEP));
        return true;
    }

    final void scrollToTop() {
        scrollBar.setOffset(0);
    }

    final boolean contains(int mouseX, int mouseY) {
        return isVisible() && ResearchGui.isInside(mouseX, mouseY, x, y, width, height);
    }

    private boolean isOverContent(int mouseX, int mouseY) {
        return ResearchGui.isInside(mouseX, mouseY, contentX, contentY, x + width - contentX, contentBottom - contentY);
    }
}
