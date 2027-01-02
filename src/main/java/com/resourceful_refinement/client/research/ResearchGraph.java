package com.resourceful_refinement.client.research;

import com.resourceful_refinement.content.gui.ScaledGuiCanvas;
import com.resourceful_refinement.network.ResearchStatePayload.NodeState;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static com.resourceful_refinement.client.research.ResearchTreeLayout.NODE_SIZE;

/** The nodes of the selected tree and the links between them, which can be dragged and zoomed. */
final class ResearchGraph {
    private static final double MIN_ZOOM = 0.25;
    private static final double MAX_ZOOM = 2;
    /** How far past the outermost nodes the view can go. */
    private static final int PADDING = 140;
    private static final int GRID = 24;

    private final ResearchTreeScreen screen;
    private int x, width, height;
    private double cameraX, cameraY, zoom = 1;

    private @Nullable ResourceLocation tree;
    private int version;
    private ResearchTreeLayout layout = new ResearchTreeLayout(List.of(), List.of(), 0, 0);

    ResearchGraph(ResearchTreeScreen screen) {
        this.screen = screen;
    }

    void place(int x, int width, int height) {
        this.x = x;
        this.width = width;
        this.height = height;
    }

    private void update() {
        boolean treeChanged = screen.selectedTree() != null && !screen.selectedTree().equals(tree);
        if (treeChanged || version != ClientResearchData.version()) {
            tree = screen.selectedTree();
            version = ClientResearchData.version();
            layout = ResearchTreeLayout.of(ClientResearchData.nodesIn(tree));
        }
        if (treeChanged) {
            zoom = 1;
            cameraX = 80;
            cameraY = 40;
        }
    }

    /** Moves a node of the selected tree to the middle. */
    void centreOn(ResourceLocation node) {
        update();
        layout.nodes().stream().filter(other -> other.id().equals(node)).findFirst().ifPresent(found -> {
            cameraX = width / 2.0 - found.centreX() * zoom;
            cameraY = height / 2.0 - found.centreY() * zoom;
        });
    }

    void render(GuiGraphics graphics, ScaledGuiCanvas canvas, int mouseX, int mouseY, boolean hoverable) {
        update();
        cameraX = clamp(cameraX, width, layout.width() * zoom);
        cameraY = clamp(cameraY, height, layout.height() * zoom);
        ResearchTreeLayout.Node hovered = hoverable ? nodeAt(mouseX, mouseY) : null;

        graphics.fill(x, 0, x + width, height, ResearchGui.BACKGROUND);
        canvas.enableScissor(graphics, x, 0, x + width, height);
        for (int lineX = x + Mth.floor(cameraX % GRID); lineX < x + width; lineX += GRID) graphics.fill(lineX, 0, lineX + 1, height, 0x221B2B40);
        for (int lineY = Mth.floor(cameraY % GRID); lineY < height; lineY += GRID) graphics.fill(x, lineY, x + width, lineY + 1, 0x221B2B40);

        graphics.pose().pushPose();
        graphics.pose().translate(x + cameraX, cameraY, 0);
        graphics.pose().scale((float) zoom, (float) zoom, 1);
        layout.links().forEach(link -> drawLink(graphics, link, hovered));
        layout.nodes().forEach(node -> drawNode(graphics, node, node == hovered));
        graphics.pose().popPose();
        graphics.disableScissor();
        if (hovered != null) screen.setTooltipForNextRenderPass(describe(hovered));
    }

    private static double clamp(double camera, double view, double content) {
        double min = view - PADDING - content;
        return min > PADDING ? (view - content) / 2 : Mth.clamp(camera, min, PADDING);
    }

    private void drawLink(GuiGraphics graphics, ResearchTreeLayout.Link link, @Nullable ResearchTreeLayout.Node hovered) {
        ResourceLocation parent = link.parent().id(), child = link.child().id();
        boolean highlighted = hovered == link.parent() || hovered == link.child() || parent.equals(screen.selectedNode()) || child.equals(screen.selectedNode());
        boolean unlocked = ClientResearchData.state(child).unlocked();
        int colour = highlighted ? 0xDDC6D6EA : unlocked ? 0xAA8DBB9A : 0x88717E8F;
        int fromX = link.parent().centreX(), fromY = link.parent().centreY(), toX = link.child().centreX(), toY = link.child().centreY();
        int bendX = (fromX + toX) / 2;
        drawHorizontal(graphics, fromX, bendX, fromY, colour, !unlocked);
        drawVertical(graphics, bendX, Math.min(fromY, toY), Math.max(fromY, toY), colour, !unlocked);
        drawHorizontal(graphics, bendX, toX, toY, colour, !unlocked);
    }

    private static void drawHorizontal(GuiGraphics graphics, int from, int to, int y, int colour, boolean dashed) {
        for (int start = from; start < to; start += dashed ? 12 : to - from) graphics.fill(start, y - 2, dashed ? Math.min(start + 7, to) : to, y + 2, colour);
    }

    private static void drawVertical(GuiGraphics graphics, int x, int from, int to, int colour, boolean dashed) {
        for (int start = from; start < to; start += dashed ? 12 : to - from) graphics.fill(x - 2, start, x + 2, dashed ? Math.min(start + 7, to) : to, colour);
    }

    private void drawNode(GuiGraphics graphics, ResearchTreeLayout.Node node, boolean hovered) {
        NodeState state = ClientResearchData.state(node.id());
        boolean researching = screen.terminal() != null && node.id().equals(screen.terminal().getTarget());
        int left = node.x(), top = node.y(), right = left + NODE_SIZE, bottom = top + NODE_SIZE;
        int border = node.id().equals(screen.selectedNode()) ? ResearchGui.ACCENT : hovered ? 0xFFD6E4F7 : researching ? ResearchGui.PROGRESS : ResearchGui.BORDER;
        graphics.fill(left - 3, top - 3, right + 3, bottom + 3, border);
        graphics.fill(left, top, right, bottom, state.unlocked() ? 0xFF10253A : 0xFF11131B);
        graphics.fill(left + 5, top + 5, right - 5, bottom - 5, state.unlocked() ? 0xFF173D5B : 0xFF1E2430);

        float scale = hovered ? 2 : 1.5F;
        graphics.pose().pushPose();
        graphics.pose().translate(node.centreX(), node.centreY(), 0);
        graphics.pose().scale(scale, scale, 1);
        graphics.renderItem(node.definition().icon(), -8, -8);
        graphics.pose().popPose();

        // Above the icon, which has some depth
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 200);
        if (!state.unlocked()) ResearchLockDisplay.drawIcon(graphics, right - 15, bottom - 15, 16, state.unlockedByAnyone() ? ResearchGui.LOCKED_FOR_PLAYER : ResearchGui.LOCKED);
        if (state.claimable()) {
            graphics.fill(right - 9, top - 5, right + 5, top + 9, 0xFF11131B);
            graphics.fill(right - 8, top - 4, right + 4, top + 8, ResearchGui.ACCENT);
            graphics.drawString(screen.font(), "!", right - 3, top - 2, 0xFF11131B, false);
        }
        graphics.pose().popPose();
    }

    private static List<FormattedCharSequence> describe(ResearchTreeLayout.Node node) {
        List<Component> lines = new ArrayList<>(List.of(node.definition().title()));
        if (ClientResearchData.state(node.id()).claimable()) lines.add(ResearchGui.text("rewards_waiting").copy().withStyle(ChatFormatting.GOLD));
        node.definition().parents().stream().filter(parent -> !ClientResearchData.state(parent).unlocked()).flatMap(parent -> ClientResearchData.node(parent).stream())
                .forEach(parent -> lines.add(ResearchGui.text("needs", parent.title()).copy().withStyle(ChatFormatting.GRAY)));
        return lines.stream().map(Component::getVisualOrderText).toList();
    }

    private @Nullable ResearchTreeLayout.Node nodeAt(int mouseX, int mouseY) {
        if (!isOver(mouseX, mouseY)) return null;
        double nodeX = (mouseX - x - cameraX) / zoom, nodeY = (mouseY - cameraY) / zoom;
        return layout.nodes().stream().filter(node -> ResearchGui.isInside(nodeX, nodeY, node.x() - 4, node.y() - 4, NODE_SIZE + 8, NODE_SIZE + 8)).findFirst().orElse(null);
    }

    private boolean isOver(int mouseX, int mouseY) {
        return ResearchGui.isInside(mouseX, mouseY, x, 0, width, height);
    }

    /** Selects the node there. Returns whether a drag can start instead. */
    boolean mouseClicked(int mouseX, int mouseY) {
        ResearchTreeLayout.Node node = nodeAt(mouseX, mouseY);
        if (node != null) screen.selectNode(node.id());
        return node == null && isOver(mouseX, mouseY);
    }

    void drag(double deltaX, double deltaY) {
        cameraX += deltaX;
        cameraY += deltaY;
    }

    /** Keeps whatever is under the mouse in place. */
    boolean mouseScrolled(int mouseX, int mouseY, double amount) {
        if (!isOver(mouseX, mouseY)) return false;
        double before = zoom;
        zoom = Mth.clamp(zoom * (amount > 0 ? 1.12 : 1 / 1.12), MIN_ZOOM, MAX_ZOOM);
        cameraX = mouseX - x - (mouseX - x - cameraX) * zoom / before;
        cameraY = mouseY - (mouseY - cameraY) * zoom / before;
        return true;
    }

    double zoom() {
        return zoom;
    }
}
