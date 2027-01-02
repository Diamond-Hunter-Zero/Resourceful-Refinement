package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.network.ResearchStatePayload.NodeState;
import com.resourceful_refinement.network.ResearchTerminalActionPayload.Action;
import com.resourceful_refinement.content.buildable.recipe.BuildableRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

import org.apache.commons.lang3.text.WordUtils;

import java.util.ArrayList;
import java.util.List;

/** Describes the selected node along with its rewards and what it unlocks, or the tree if there isn't one. */
final class ResearchDetailsPanel extends ResearchPanel {
    private static final int REWARDS_FROM_RIGHT = 330;
    private static final int UNLOCKS_FROM_RIGHT = 180;
    private static final int SLOT = 20;
    private static final int CLAIM_WIDTH = 60;
    private static final int CLAIM_HEIGHT = 15;

    private final int rewardsX, unlocksX, contentTop;

    /** What {@link #rewards}, {@link #unlocks} and {@link #otherUnlocks} were worked out for. */
    private ResearchNodeDefinition shown;
    private List<ItemStack> rewards = List.of();
    private List<ItemStack> unlocks = List.of();
    /** Names for recipes that don't make an item. */
    private List<String> otherUnlocks = List.of();

    ResearchDetailsPanel(ResearchTreeScreen screen, int x, int y, int width, int height) {
        super(screen, x, y, width, height, x + width - REWARDS_FROM_RIGHT, y + 28);
        rewardsX = x + width - REWARDS_FROM_RIGHT;
        unlocksX = x + width - UNLOCKS_FROM_RIGHT;
        contentTop = y + 28;
    }

    @Override
    protected int contentHeight() {
        ResearchNodeDefinition node = screen.selectedDefinition();
        if (node != shown) show(node);
        return Math.max(rows(rewards, rewardColumns()) * SLOT, rows(unlocks, unlockColumns()) * SLOT + otherUnlocks.size() * 10);
    }

    private void show(ResearchNodeDefinition node) {
        shown = node;
        List<ItemStack> results = new ArrayList<>();
        List<String> others = new ArrayList<>();
        if (node != null) {
            node.items().forEach(item -> results.add(item.getDefaultInstance()));
            RegistryAccess registries = Minecraft.getInstance().level.registryAccess();
            for (ResourceLocation id : node.recipes()) {
                ItemStack result = Minecraft.getInstance().level.getRecipeManager().byKey(id).map(RecipeHolder::value)
                        .map(recipe -> recipe.getResultItem(registries)).orElse(ItemStack.EMPTY);
                if (result.isEmpty()) others.add(nameWithoutItem(id));
                else if (results.stream().noneMatch(other -> ItemStack.isSameItemSameComponents(other, result))) results.add(result.copyWithCount(1));
            }
        }
        rewards = node == null ? List.of() : node.rewards().stream().map(reward -> reward.toStack()).toList();
        unlocks = results;
        otherUnlocks = others;
    }

    /** Buildables have a name of their own. For anything else, such as a fluid, the file name has to do. */
    private static String nameWithoutItem(ResourceLocation recipe) {
        return Minecraft.getInstance().level.getRecipeManager().byKey(recipe).map(RecipeHolder::value)
                .map(value -> value instanceof BuildableRecipe buildable ? buildable.buildable().displayName().getString() : null)
                .orElseGet(() -> WordUtils.capitalize(recipe.getPath().substring(recipe.getPath().lastIndexOf('/') + 1).replace('_', ' ')));
    }

    @Override
    protected void drawFrame(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.fill(x, y, x + width, y + height, ResearchGui.PANEL_ALT);
        graphics.fill(x, y, x + width, y + 1, ResearchGui.BORDER);
        if (shown == null) {
            var tree = ClientResearchData.trees().get(screen.selectedTree());
            if (tree == null) return;
            drawHeading(graphics, tree.icon().getDefaultInstance(), tree.name(), ResearchGui.text("choose_node"), ResearchGui.FADED);
            drawDescription(graphics, tree.description(), width - 36);
            return;
        }

        NodeState state = ClientResearchData.state(screen.selectedNode());
        if (state.unlocked()) drawHeading(graphics, shown.icon(), shown.title(), ResearchGui.text("unlocked"), ResearchGui.UNLOCKED);
        else if (state.unlockedByAnyone()) drawHeading(graphics, shown.icon(), shown.title(), ResearchGui.text("locked_for_you"), ResearchGui.LOCKED_FOR_PLAYER);
        else drawHeading(graphics, shown.icon(), shown.title(), ResearchGui.text("locked"), ResearchGui.LOCKED);
        drawDescription(graphics, shown.description(), width - REWARDS_FROM_RIGHT - 36);

        if (!rewards.isEmpty()) {
            graphics.drawString(font, ResearchGui.text("rewards"), rewardsX, y + 13, ResearchGui.TEXT, false);
            if (state.claimable()) {
                boolean canClaim = screen.canUseTerminal();
                boolean hovered = isOverClaim(mouseX, mouseY);
                ResearchGui.drawButton(graphics, font, ResearchGui.text("claim"), claimX(), y + 9, CLAIM_WIDTH, CLAIM_HEIGHT, canClaim, hovered);
                if (hovered && !canClaim) screen.setTooltipForNextRenderPass(ResearchGui.text("claim_at_terminal"));
            } else if (state.unlocked()) {
                graphics.drawString(font, ResearchGui.text("claimed"), claimX(), y + 13, ResearchGui.FADED, false);
            }
        }
        if (!unlocks.isEmpty() || !otherUnlocks.isEmpty()) graphics.drawString(font, ResearchGui.text("unlocks"), unlocksX, y + 13, ResearchGui.TEXT, false);
    }

    private void drawHeading(GuiGraphics graphics, ItemStack icon, Component title, Component subtitle, int colour) {
        graphics.renderItem(icon, x + 18, y + 16);
        graphics.drawString(font, title, x + 44, y + 13, ResearchGui.TEXT, false);
        graphics.drawString(font, subtitle, x + 44, y + 27, colour, false);
    }

    private void drawDescription(GuiGraphics graphics, Component description, int width) {
        List<FormattedCharSequence> lines = font.split(description, width);
        for (int i = 0; i < Math.min(5, lines.size()); i++) graphics.drawString(font, lines.get(i), x + 18, y + 46 + i * 10, ResearchGui.MUTED, false);
    }

    @Override
    protected void drawContent(GuiGraphics graphics, int mouseX, int mouseY) {
        drawStacks(graphics, rewards, rewardsX, rewardColumns(), mouseX, mouseY);
        drawStacks(graphics, unlocks, unlocksX, unlockColumns(), mouseX, mouseY);
        int top = contentTop + rows(unlocks, unlockColumns()) * SLOT;
        for (int i = 0; i < otherUnlocks.size(); i++) {
            graphics.drawString(font, font.plainSubstrByWidth(otherUnlocks.get(i), UNLOCKS_FROM_RIGHT - 12), unlocksX, top + i * 10, ResearchGui.MUTED, false);
        }
    }

    private void drawStacks(GuiGraphics graphics, List<ItemStack> stacks, int left, int columns, int mouseX, int mouseY) {
        for (int i = 0; i < stacks.size(); i++) {
            int slotX = left + i % columns * SLOT, slotY = contentTop + i / columns * SLOT;
            graphics.renderItem(stacks.get(i), slotX, slotY);
            graphics.renderItemDecorations(font, stacks.get(i), slotX, slotY);
            if (ResearchGui.isInside(mouseX, mouseY, slotX, slotY, 16, 16)) screen.showItemTooltip(stacks.get(i));
        }
    }

    @Override
    protected void clickFrame(int mouseX, int mouseY) {
        if (isOverClaim(mouseX, mouseY) && screen.canUseTerminal() && ClientResearchData.state(screen.selectedNode()).claimable()) {
            screen.sendAction(Action.CLAIM_REWARDS, screen.selectedNode());
        }
    }

    private boolean isOverClaim(int mouseX, int mouseY) {
        return shown != null && ResearchGui.isInside(mouseX, mouseY, claimX(), y + 9, CLAIM_WIDTH, CLAIM_HEIGHT);
    }

    private int claimX() {
        return rewardsX + 58;
    }

    private static int rewardColumns() {
        return (REWARDS_FROM_RIGHT - UNLOCKS_FROM_RIGHT - 18) / SLOT;
    }

    private static int unlockColumns() {
        return (UNLOCKS_FROM_RIGHT - 14) / SLOT;
    }

    private static int rows(List<?> stacks, int columns) {
        return (stacks.size() + columns - 1) / columns;
    }
}
