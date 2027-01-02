package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchCost;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalBlockEntity;
import com.resourceful_refinement.network.ResearchTerminalActionPayload.Action;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.UUID;

/**
 * Floats over the graph: progress on the selected node and, at a terminal, who owns it, what it's researching and any rewards waiting.
 * With global unlocks on, the owner isn't shown and anyone can use the terminal.
 */
final class ResearchTerminalControls {
    private static final int TAB_WIDTH = 208;
    private static final int TAB_HEIGHT = 30;
    private static final int BUTTON_WIDTH = 130;
    private static final int BUTTON_HEIGHT = 20;
    private static final int MARGIN = 12;

    private final ResearchTreeScreen screen;
    private final Font font;
    private final int x, width, bottom;

    /** The area is free of other panels from x to x + width, and ends at the bottom. */
    ResearchTerminalControls(ResearchTreeScreen screen, int x, int width, int bottom) {
        this.screen = screen;
        this.font = screen.font();
        this.x = x;
        this.width = width;
        this.bottom = bottom;
    }

    void render(GuiGraphics graphics, int mouseX, int mouseY) {
        ResearchTerminalBlockEntity terminal = screen.terminal();
        if (terminal != null && !ClientResearchData.isGlobal()) drawOwner(graphics, terminal.getOwner(), terminal.getOwnerName(), isOverOwner(mouseX, mouseY));
        if (canClaimAll()) {
            ResearchGui.drawButton(graphics, font, ResearchGui.text("claim_all", ClientResearchData.claimableCount()), claimX(), claimY(), BUTTON_WIDTH, BUTTON_HEIGHT, true, isOverClaimAll(mouseX, mouseY));
        }

        ResearchNodeDefinition node = screen.selectedDefinition();
        if (node == null || ClientResearchData.state(screen.selectedNode()).unlocked()) return;
        boolean researching = isResearchingSelected();
        float progress = progress(node);
        if (researching || progress > 0) {
            int barWidth = width - MARGIN * 2 - (screen.canUseTerminal() ? BUTTON_WIDTH + MARGIN : 0);
            Component label = ResearchGui.text(researching ? "researching" : "progress", Math.round(progress * 100));
            graphics.drawCenteredString(font, label, x + MARGIN + barWidth / 2, buttonY() - 4, ResearchGui.PROGRESS);
            ResearchGui.drawBar(graphics, x + MARGIN, buttonY() + 8, barWidth, 8, progress, ResearchGui.PROGRESS);
            if (researching) ResearchGui.drawBar(graphics, x + MARGIN, buttonY() + 15, barWidth, 6, terminal.getCycleProgress(), ResearchGui.ACCENT);
        }
        if (screen.canUseTerminal()) {
            boolean enabled = researching || ClientResearchData.isAvailable(node);
            ResearchGui.drawButton(graphics, font, ResearchGui.text(researching ? "stop" : enabled ? "start" : "unavailable"), buttonX(), buttonY(), BUTTON_WIDTH, BUTTON_HEIGHT, enabled, isOverButton(mouseX, mouseY));
        }
    }

    private void drawOwner(GuiGraphics graphics, UUID owner, String name, boolean hovered) {
        int left = ownerX();
        graphics.fill(left, 8, left + TAB_WIDTH, 8 + TAB_HEIGHT, hovered && owner == null ? 0xFF182838 : ResearchGui.PANEL);
        graphics.renderOutline(left, 8, TAB_WIDTH, TAB_HEIGHT, owner == null ? ResearchGui.ACCENT : ResearchGui.BORDER);
        if (owner == null) {
            graphics.renderOutline(left + 7, 15, 16, 16, ResearchGui.ACCENT);
            graphics.drawCenteredString(font, "+", left + 15, 19, ResearchGui.ACCENT);
        } else {
            PlayerFaceRenderer.draw(graphics, skin(owner), left + 7, 15, 16);
        }
        boolean own = Minecraft.getInstance().player.getUUID().equals(owner);
        graphics.drawString(font, owner == null ? ResearchGui.text("unowned") : ResearchGui.text("owner", name), left + 30, 13, owner == null ? ResearchGui.ACCENT : ResearchGui.TEXT, false);
        graphics.drawString(font, ResearchGui.text(owner == null ? "unowned.hint" : own ? "owner.you" : "owner.other"), left + 30, 25, ResearchGui.MUTED, false);
    }

    private static PlayerSkin skin(UUID player) {
        PlayerInfo info = Minecraft.getInstance().getConnection().getPlayerInfo(player);
        return info == null ? DefaultPlayerSkin.get(player) : info.getSkin();
    }

    /** From 0 to 1, counting a bucket of fluid the same as an item. */
    private float progress(ResearchNodeDefinition node) {
        List<ResearchCost> costs = node.costs();
        int spent = 0, total = 0;
        for (int i = 0; i < costs.size(); i++) {
            spent += ClientResearchData.progress(screen.selectedNode(), i) / costs.get(i).ingredient().unit();
            total += costs.get(i).units();
        }
        return total == 0 ? 0 : spent / (float) total;
    }

    boolean mouseClicked(int mouseX, int mouseY) {
        ResearchTerminalBlockEntity terminal = screen.terminal();
        if (terminal == null) return false;
        if (!ClientResearchData.isGlobal() && isOverOwner(mouseX, mouseY)) {
            if (terminal.getOwner() == null) screen.sendAction(Action.TAKE_OWNERSHIP, null);
            return true;
        }
        if (canClaimAll() && isOverClaimAll(mouseX, mouseY)) {
            screen.sendAction(Action.CLAIM_REWARDS, null);
            return true;
        }
        ResearchNodeDefinition node = screen.selectedDefinition();
        if (!screen.canUseTerminal() || node == null || !isOverButton(mouseX, mouseY) || ClientResearchData.state(screen.selectedNode()).unlocked()) return false;
        if (isResearchingSelected()) screen.sendAction(Action.SET_TARGET, null);
        else if (ClientResearchData.isAvailable(node)) screen.sendAction(Action.SET_TARGET, screen.selectedNode());
        return true;
    }

    private boolean isResearchingSelected() {
        return screen.terminal() != null && screen.selectedNode() != null && screen.selectedNode().equals(screen.terminal().getTarget());
    }

    private boolean canClaimAll() {
        return screen.canUseTerminal() && ClientResearchData.claimableCount() > 0;
    }

    private int ownerX() {
        return x + (width - TAB_WIDTH) / 2;
    }

    private boolean isOverOwner(int mouseX, int mouseY) {
        return ResearchGui.isInside(mouseX, mouseY, ownerX(), 8, TAB_WIDTH, TAB_HEIGHT);
    }

    private int claimX() {
        return x + (width - BUTTON_WIDTH) / 2;
    }

    private int claimY() {
        return ClientResearchData.isGlobal() ? 8 : 8 + TAB_HEIGHT + 6;
    }

    private boolean isOverClaimAll(int mouseX, int mouseY) {
        return ResearchGui.isInside(mouseX, mouseY, claimX(), claimY(), BUTTON_WIDTH, BUTTON_HEIGHT);
    }

    private int buttonX() {
        return x + width - MARGIN - BUTTON_WIDTH;
    }

    private int buttonY() {
        return bottom - MARGIN - BUTTON_HEIGHT;
    }

    private boolean isOverButton(int mouseX, int mouseY) {
        return ResearchGui.isInside(mouseX, mouseY, buttonX(), buttonY(), BUTTON_WIDTH, BUTTON_HEIGHT);
    }
}
