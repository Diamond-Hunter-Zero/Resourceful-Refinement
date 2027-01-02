package com.resourceful_refinement.content.buildable.client;

import net.minecraft.network.chat.CommonComponents;
import java.util.Comparator;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.radial.RadialDetail;
import com.resourceful_refinement.client.gui.radial.RadialEntry;
import com.resourceful_refinement.client.gui.radial.RadialIcon;
import com.resourceful_refinement.client.gui.radial.RadialInk;
import com.resourceful_refinement.client.gui.radial.RadialMenuDefinition;
import com.resourceful_refinement.client.gui.radial.RadialSidePanel;
import com.resourceful_refinement.client.gui.radial.RadialSize;
import com.resourceful_refinement.client.gui.radial.RadialTheme;
import com.resourceful_refinement.client.research.ResearchLockDisplay;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

/** The Build Tool's radial menu for choosing what to build. */
final class BuildMenus {
    private BuildMenus() {}

    private static Component text(String key, Object... args) {
        return Component.translatable("gui.resourceful_refinement.build_tool." + key, args);
    }

    // -------------------------------------------------------------------------
    // Choosing a buildable
    // -------------------------------------------------------------------------
    /**
     * Lists every registered buildable that has a cost, including ones added by other mods, or empty if there are none.
     * The menu picks a layout to suit how many there are, and splits them into pages if one wheel isn't enough.
     */
    static Optional<RadialMenuDefinition<BuildableDefinition>> choose(Consumer<BuildableDefinition> onSelect) {
        List<RadialEntry<BuildableDefinition>> entries = new ArrayList<>();
        ModBuildables.REGISTRY.stream().sorted(Comparator.comparing(BuildMenus::isFromAddon)).forEach(definition ->
                BuildableCosts.find(Minecraft.getInstance().level.getRecipeManager(), definition)
                        .ifPresent(recipe -> entries.add(entry(definition, recipe.requirements(definition.sizing().min())))));
        return entries.isEmpty() ? Optional.empty() : Optional.of(menu(entries, onSelect));
    }

    static RadialMenuDefinition<BuildableDefinition> menu(List<RadialEntry<BuildableDefinition>> entries, Consumer<BuildableDefinition> onSelect) {
        RadialMenuDefinition.Builder<BuildableDefinition> menu = RadialMenuDefinition.builder(onSelect).title(text("menu")).centreLabel(CommonComponents.GUI_CANCEL)
                .size(RadialSize.LARGE).theme(RadialTheme.MINIMAL_SCHEMATIC);
        entries.forEach(menu::entry);
        return menu.build();
    }

    /** Addons come last, so that this mod's buildables keep their places whatever else is installed. */
    private static boolean isFromAddon(BuildableDefinition definition) {
        return !ModBuildables.REGISTRY.getKey(definition).getNamespace().equals(ResourcefulRefinementMain.MOD_ID);
    }

    private static RadialEntry<BuildableDefinition> entry(BuildableDefinition definition, List<SizedIngredient> cost) {
        // Menus are made as they open, and close before research could change
        Optional<ResourceLocation> lock = BuildableCosts.findLock(Minecraft.getInstance().player, definition);
        RadialIcon icon = icon(definition, cost);
        return RadialEntry.of(definition, definition.displayName(), lock.isPresent() ? locked(icon) : icon)
                // Frames can be filled bit by bit, so not being able to afford one doesn't matter
                .enabledWhen(() -> definition.assembler() != null && lock.isEmpty())
                .withDetail(lock.map(BuildMenus::lockDetail).orElseGet(() -> summary(definition, cost)))
                .withSidePanel(new RadialSidePanel(text("min_materials"), (graphics, font, ink) -> arrangeCost(graphics, font, ink, cost)));
    }

    private static RadialDetail lockDetail(ResourceLocation node) {
        Component reason = ResearchRecipeGate.describe(Minecraft.getInstance().level, node);
        return (graphics, font, ink) -> {
            List<FormattedCharSequence> lines = font.split(reason, LOCK_DETAIL_WIDTH);
            for (int i = 0; i < lines.size(); i++) graphics.drawString(font, lines.get(i), -font.width(lines.get(i)) / 2, i * 11, 0xFF000000 | ink.label(), ink.shadow());
        };
    }

    private static RadialDetail summary(BuildableDefinition definition, List<SizedIngredient> cost) {
        AABB min = bounds(definition, definition.sizing().min()), max = bounds(definition, definition.sizing().max());
        Component size = text("size", range(min.getXsize(), max.getXsize()), range(min.getYsize(), max.getYsize()), range(min.getZsize(), max.getZsize()));
        int total = cost.stream().mapToInt(SizedIngredient::count).sum();
        return (graphics, font, ink) -> {
            ink.drawCentred(graphics, font, size, 0, ink.detail());
            int have = cost.stream().mapToInt(ingredient -> Math.min(ingredient.count(), countHeld(ingredient))).sum();
            ink.drawCentred(graphics, font, text("items", have, total), 11, have < total ? ink.label() : ink.done());
        };
    }

    /** Facing north, so that x is width and z is depth. */
    private static AABB bounds(BuildableDefinition definition, BuildableSize size) {
        return new BuildablePlacement(definition, size, Direction.NORTH, BlockPos.ZERO).bounds();
    }

    private static String range(double min, double max) {
        return min == max ? String.valueOf((int) min) : (int) min + "-" + (int) max;
    }

    /** Fits in the middle of the menu. */
    private static final int LOCK_DETAIL_WIDTH = 80;

    /** Fits two columns under the panel's title. */
    private static final int COST_CELL_WIDTH = 36;

    private static RadialSidePanel.Contents arrangeCost(GuiGraphics graphics, Font font, RadialInk ink, List<SizedIngredient> cost) {
        List<IngredientGrid.Cell> cells = cost.stream().map(ingredient -> {
            int have = countHeld(ingredient);
            return new IngredientGrid.Cell(ingredient, have + "/" + ingredient.count(), have < ingredient.count() ? ink.label() : ink.done());
        }).toList();
        IngredientGrid grid = IngredientGrid.of(graphics, font, cells, 2, false).withMinCellWidth(COST_CELL_WIDTH)
                .withSlots(ink.shadow() ? IngredientGrid.Slots.ON_DARK : IngredientGrid.Slots.ON_PAPER);
        return new RadialSidePanel.Contents(grid.width(), grid.height(), (g, f, unused) -> grid.draw(g, f, -grid.width() / 2, 0, 0xFF, true));
    }

    /** Creative players never run out. */
    private static int countHeld(SizedIngredient ingredient) {
        Player player = Minecraft.getInstance().player;
        if (player.isCreative()) return ingredient.count();
        return player.getInventory().items.stream().filter(ingredient.ingredient()::test).mapToInt(ItemStack::getCount).sum()
                + player.getInventory().offhand.stream().filter(ingredient.ingredient()::test).mapToInt(ItemStack::getCount).sum();
    }

    // -------------------------------------------------------------------------
    // Icons
    // -------------------------------------------------------------------------
    /** Puts a lock over the corner of an icon. */
    private static RadialIcon locked(RadialIcon icon) {
        return (graphics, size, modelSize) -> {
            icon.draw(graphics, size, modelSize);
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(0, 0, 300);
            ResearchLockDisplay.drawIcon(graphics, 0, 0, 16);
            graphics.pose().popPose();
        };
    }

    /** The finished machine in miniature, or its first ingredient if there is no model for it. */
    private static RadialIcon icon(BuildableDefinition definition, List<SizedIngredient> cost) {
        if (BuildableVisuals.get(definition) == null) return RadialIcon.item(cost.get(0).getItems().length == 0 ? ItemStack.EMPTY : cost.get(0).getItems()[0]);
        return (graphics, size, modelSize) -> MachineMiniature.draw(graphics, definition, definition.sizing().min(), modelSize);
    }
}
