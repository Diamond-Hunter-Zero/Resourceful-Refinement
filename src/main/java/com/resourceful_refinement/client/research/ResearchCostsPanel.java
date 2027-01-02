package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchCost;
import com.resourceful_refinement.api.research.ResearchIngredient;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import net.minecraft.client.gui.GuiGraphics;

import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

/** What the selected node needs and how much of it has been spent, with whatever is paid for last. */
final class ResearchCostsPanel extends ResearchPanel {
    private static final int ROW_HEIGHT = 28;

    private final int top;

    ResearchCostsPanel(ResearchTreeScreen screen, int x, int y, int width, int height) {
        super(screen, x, y, width, height, x + 1, y + 30);
        top = y + 30;
    }

    private List<ResearchCost> costs() {
        ResearchNodeDefinition node = screen.selectedDefinition();
        return node == null ? List.of() : node.costs();
    }

    @Override
    protected boolean isVisible() {
        return height > ROW_HEIGHT * 2 && !costs().isEmpty();
    }

    @Override
    protected int contentHeight() {
        return costs().size() * ROW_HEIGHT;
    }

    @Override
    protected void drawFrame(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(x, y, x + width, y + height, ResearchGui.PANEL);
        graphics.renderOutline(x, y, width, height, ResearchGui.BORDER);
        graphics.drawCenteredString(font, ResearchGui.text("requirements"), x + width / 2, y + 12, ResearchGui.TEXT);
    }

    @Override
    protected void drawContent(GuiGraphics graphics, int mouseX, int mouseY) {
        List<ResearchCost> costs = costs();
        int[] order = IntStream.range(0, costs.size()).boxed().sorted(Comparator.comparing(this::isPaid)).mapToInt(Integer::intValue).toArray();
        for (int row = 0; row < order.length; row++) {
            ResearchIngredient ingredient = costs.get(order[row]).ingredient();
            int rowY = top + row * ROW_HEIGHT;
            boolean paid = isPaid(order[row]);
            graphics.fill(x + 8, rowY, x + width - 8, rowY + ROW_HEIGHT - 2, paid ? 0x80000000 : 0xFF000000);
            ResearchGui.drawIngredient(graphics, ingredient, x + 14, rowY + 5);
            if (paid) graphics.drawString(font, "✔", x + 34, rowY + 9, ResearchGui.UNLOCKED, false);
            String amount = ClientResearchData.progress(screen.selectedNode(), order[row]) / ingredient.unit() + " / " + costs.get(order[row]).units() + (ingredient.isFluid() ? " B" : "");
            graphics.drawString(font, amount, x + width - 14 - font.width(amount), rowY + 9, paid ? ResearchGui.FADED : ResearchGui.TEXT, false);
            if (ResearchGui.isInside(mouseX, mouseY, x + 8, rowY, width - 16, ROW_HEIGHT - 2)) {
                if (ingredient.isFluid()) screen.setTooltipForNextRenderPass(ingredient.name());
                else screen.showItemTooltip(ingredient.item().getDefaultInstance());
            }
        }
    }

    private boolean isPaid(int cost) {
        return ClientResearchData.progress(screen.selectedNode(), cost) >= costs().get(cost).amount();
    }
}
