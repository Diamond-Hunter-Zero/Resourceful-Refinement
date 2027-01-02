package com.resourceful_refinement.client.research;

import com.resourceful_refinement.content.gui.GuiTextUtilities;
import net.minecraft.client.gui.GuiGraphics;

/** Every research tree, to choose which one to look at. */
final class ResearchTreeList extends ResearchPanel {
    private static final int ROW_HEIGHT = 36;
    private static final int TOP = 32;

    ResearchTreeList(ResearchTreeScreen screen, int width, int height) {
        super(screen, 0, 0, width, height, 0, TOP);
    }

    @Override
    protected int contentHeight() {
        return ClientResearchData.trees().size() * ROW_HEIGHT;
    }

    @Override
    protected void drawFrame(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(0, 0, width, height, ResearchGui.PANEL);
        graphics.fill(width - 1, 0, width, height, ResearchGui.BORDER);
        graphics.drawString(font, ResearchGui.text("trees"), 12, 14, ResearchGui.TEXT, false);
    }

    @Override
    protected void drawContent(GuiGraphics graphics, int mouseX, int mouseY) {
        int[] top = {TOP};
        ClientResearchData.trees().forEach((id, tree) -> {
            int y = top[0];
            top[0] += ROW_HEIGHT;
            boolean selected = id.equals(screen.selectedTree());
            boolean hovered = mouseY >= y && mouseY < y + ROW_HEIGHT;
            graphics.fill(8, y, width - 8, y + 32, selected ? 0xFF15233C : hovered ? 0xFF10192B : 0xC0090E18);
            if (selected) graphics.fill(8, y, 11, y + 32, ResearchGui.ACCENT);
            graphics.renderItem(tree.icon().getDefaultInstance(), 16, y + 8);
            GuiTextUtilities.drawFittedString(graphics, font, tree.name(), 38, y + 6, width - 52, ResearchGui.TEXT, false);
            int unlocked = (int) ClientResearchData.nodesIn(id).keySet().stream().filter(node -> ClientResearchData.state(node).unlocked()).count();
            graphics.drawString(font, ResearchGui.text("tree_progress", unlocked, ClientResearchData.nodesIn(id).size()), 38, y + 18, ResearchGui.MUTED, false);
        });
    }

    @Override
    protected void clickContent(int mouseX, int mouseY) {
        ClientResearchData.trees().keySet().stream().skip((mouseY - TOP) / ROW_HEIGHT).findFirst().ifPresent(screen::selectTree);
    }
}
