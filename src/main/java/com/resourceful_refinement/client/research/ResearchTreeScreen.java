package com.resourceful_refinement.client.research;

import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.api.research.ResearchTreeDefinition;
import com.resourceful_refinement.content.gui.CommonSqrButtonTextures;
import com.resourceful_refinement.content.gui.ScaledGuiCanvas;
import com.resourceful_refinement.content.gui.SqrHoverButton;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalBlockEntity;
import com.resourceful_refinement.network.ResearchTerminalActionPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.opengl.GL11;

import java.util.List;
import java.util.Optional;

/**
 * Shows the research trees. It can be opened anywhere with a key, or from a Research Terminal to also choose what that researches
 * and collect rewards. Everything shown comes from {@link ClientResearchData} and the terminal's block entity, which stay up to date by themselves.
 */
public class ResearchTreeScreen extends Screen {
    private static final int CANVAS_WIDTH = 1080;
    private static final int TREES_WIDTH = 192;
    private static final int DETAILS_HEIGHT = 102;
    private static final int COSTS_WIDTH = 144;
    private static final int COSTS_TOP = 76;
    /** How far a player can be from the terminal, as for any other block's screen. */
    private static final double MAX_DISTANCE = 8;

    private final @Nullable BlockPos terminalPos;
    private final ResearchGraph graph = new ResearchGraph(this);
    private ScaledGuiCanvas canvas;
    private ResearchTreeList trees;
    private ResearchDetailsPanel details;
    private ResearchCostsPanel costs;
    private ResearchTerminalControls controls;
    private List<ResearchPanel> panels = List.of();

    private @Nullable ResourceLocation selectedTree;
    private @Nullable ResourceLocation selectedNode;
    private boolean dragging;
    private boolean opened;

    /** @param terminalPos the terminal it was opened from, if any */
    public ResearchTreeScreen(@Nullable BlockPos terminalPos) {
        super(Component.translatable("gui.resourceful_refinement.research_tree"));
        this.terminalPos = terminalPos;
    }

    /** Called from the terminal's block, which a dedicated server also loads, so that must not use this class as a {@link Screen}. */
    public static void open(BlockPos terminalPos) {
        Minecraft.getInstance().setScreen(new ResearchTreeScreen(terminalPos));
    }

    @Override
    protected void init() {
        canvas = ScaledGuiCanvas.referenceWidth(width, height, CANVAS_WIDTH);
        int graphWidth = CANVAS_WIDTH - TREES_WIDTH, graphHeight = canvas.height() - DETAILS_HEIGHT;
        graph.place(TREES_WIDTH, graphWidth, graphHeight);
        trees = new ResearchTreeList(this, TREES_WIDTH, canvas.height());
        details = new ResearchDetailsPanel(this, TREES_WIDTH, graphHeight, graphWidth, DETAILS_HEIGHT);
        costs = new ResearchCostsPanel(this, CANVAS_WIDTH - COSTS_WIDTH, COSTS_TOP, COSTS_WIDTH, graphHeight - COSTS_TOP - 8);
        controls = new ResearchTerminalControls(this, TREES_WIDTH, graphWidth - COSTS_WIDTH, graphHeight);
        panels = List.of(trees, details, costs);
        addRenderableWidget(new SqrHoverButton(width - 24, 6, CommonSqrButtonTextures.HOVER_CLOSE, this::onClose));

        if (opened) return;
        opened = true;
        ResearchTerminalBlockEntity terminal = terminal();
        ResourceLocation target = terminal == null ? null : terminal.getTarget();
        if (ClientResearchData.node(target).isEmpty()) return;
        selectedTree = ResearchTreeDefinition.treeOf(target, ClientResearchData.trees().keySet());
        selectedNode = target;
        graph.centreOn(target);
    }

    @Override
    public void tick() {
        ResearchTerminalBlockEntity terminal = terminal();
        boolean lostTerminal = terminalPos != null && (terminal == null || minecraft.player.distanceToSqr(terminalPos.getCenter()) > MAX_DISTANCE * MAX_DISTANCE);
        if (lostTerminal || !ClientResearchData.isEnabled()) onClose();
    }

    // --- Shared with the panels ---

    Font font() {
        return font;
    }

    /** The terminal this was opened from, if it's still there. */
    @Nullable
    ResearchTerminalBlockEntity terminal() {
        return terminalPos != null && minecraft.level.getBlockEntity(terminalPos) instanceof ResearchTerminalBlockEntity terminal ? terminal : null;
    }

    boolean canUseTerminal() {
        ResearchTerminalBlockEntity terminal = terminal();
        return terminal != null && terminal.canUse(minecraft.player);
    }

    void sendAction(ResearchTerminalActionPayload.Action action, @Nullable ResourceLocation node) {
        PacketDistributor.sendToServer(new ResearchTerminalActionPayload(terminalPos, action, Optional.ofNullable(node)));
    }

    /** Null only if there are no trees. */
    @Nullable
    ResourceLocation selectedTree() {
        var all = ClientResearchData.trees();
        if (selectedTree == null || !all.containsKey(selectedTree)) selectedTree = all.isEmpty() ? null : all.firstKey();
        return selectedTree;
    }

    void selectTree(ResourceLocation tree) {
        if (tree.equals(selectedTree)) return;
        selectedTree = tree;
        selectedNode = null;
    }

    @Nullable
    ResourceLocation selectedNode() {
        return selectedNode;
    }

    @Nullable
    ResearchNodeDefinition selectedDefinition() {
        return ClientResearchData.node(selectedNode).orElse(null);
    }

    void selectNode(ResourceLocation node) {
        if (node.equals(selectedNode)) return;
        selectedNode = node;
        details.scrollToTop();
        costs.scrollToTop();
    }

    void showItemTooltip(ItemStack stack) {
        setTooltipForNextRenderPass(getTooltipFromItem(minecraft, stack).stream().map(Component::getVisualOrderText).toList());
    }

    // --- Drawing ---

    /** Draws everything but the close button, which goes on top. */
    @Override
    public void renderBackground(GuiGraphics graphics, int screenMouseX, int screenMouseY, float partialTick) {
        int mouseX = canvas.toCanvasX(screenMouseX), mouseY = canvas.toCanvasY(screenMouseY);
        canvas.push(graphics);
        graph.render(graphics, canvas, mouseX, mouseY, !dragging && panels.stream().noneMatch(panel -> panel.contains(mouseX, mouseY)));
        finishLayer(graphics);
        if (selectedTree() == null) graphics.drawCenteredString(font, ResearchGui.text("empty"), (TREES_WIDTH + CANVAS_WIDTH) / 2, canvas.height() / 2 - DETAILS_HEIGHT, ResearchGui.MUTED);
        controls.render(graphics, mouseX, mouseY);
        graphics.drawString(font, String.format("x%.2f", graph.zoom()), CANVAS_WIDTH - COSTS_WIDTH, 10, ResearchGui.MUTED, false);
        panels.forEach(panel -> panel.render(graphics, canvas, mouseX, mouseY));
        finishLayer(graphics);
        canvas.pop(graphics);
        graphics.drawCenteredString(font, "✕", width - 15, 11, ResearchGui.MUTED);
    }

    /** Lets whatever is drawn next go in front of items, which have some depth. */
    private static void finishLayer(GuiGraphics graphics) {
        graphics.flush();
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
    }

    // --- Input ---

    @Override
    public boolean mouseClicked(double screenMouseX, double screenMouseY, int button) {
        if (super.mouseClicked(screenMouseX, screenMouseY, button)) return true;
        if (button != 0) return false;
        int mouseX = canvas.toCanvasX(screenMouseX), mouseY = canvas.toCanvasY(screenMouseY);
        if (panels.stream().anyMatch(panel -> panel.mouseClicked(mouseX, mouseY)) || controls.mouseClicked(mouseX, mouseY)) return true;
        dragging = graph.mouseClicked(mouseX, mouseY);
        return true;
    }

    @Override
    public boolean mouseDragged(double screenMouseX, double screenMouseY, int button, double dragX, double dragY) {
        if (button != 0) return super.mouseDragged(screenMouseX, screenMouseY, button, dragX, dragY);
        if (dragging) graph.drag(canvas.toCanvasDelta(dragX), canvas.toCanvasDelta(dragY));
        else panels.forEach(panel -> panel.mouseDragged(canvas.toCanvasX(screenMouseX), canvas.toCanvasY(screenMouseY)));
        return true;
    }

    @Override
    public boolean mouseReleased(double screenMouseX, double screenMouseY, int button) {
        dragging = false;
        panels.forEach(panel -> panel.mouseReleased(canvas.toCanvasX(screenMouseX), canvas.toCanvasY(screenMouseY)));
        return super.mouseReleased(screenMouseX, screenMouseY, button);
    }

    @Override
    public boolean mouseScrolled(double screenMouseX, double screenMouseY, double scrollX, double scrollY) {
        int mouseX = canvas.toCanvasX(screenMouseX), mouseY = canvas.toCanvasY(screenMouseY);
        return panels.stream().anyMatch(panel -> panel.mouseScrolled(mouseX, mouseY, scrollY)) || graph.mouseScrolled(mouseX, mouseY, scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!ResearchKeyMappings.OPEN_RESEARCH_TREE.matches(keyCode, scanCode)) return super.keyPressed(keyCode, scanCode, modifiers);
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
