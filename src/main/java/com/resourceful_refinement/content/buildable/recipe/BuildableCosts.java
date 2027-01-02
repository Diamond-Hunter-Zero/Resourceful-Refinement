package com.resourceful_refinement.content.buildable.recipe;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModRecipeTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Finds and checks {@link BuildableRecipe}s. */
public final class BuildableCosts {
    private BuildableCosts() {}

    /** The cost of a buildable, or empty if no recipe defines one. If several do, the first by ID is used. */
    public static Optional<BuildableRecipe> find(RecipeManager recipes, BuildableDefinition buildable) {
        return findHolder(recipes, buildable).map(RecipeHolder::value);
    }

    /** The research that keeps a player from building something, if any. Works on both sides. */
    public static Optional<ResourceLocation> findLock(Player player, BuildableDefinition buildable) {
        return findHolder(player.level().getRecipeManager(), buildable).flatMap(recipe -> ResearchRecipeGate.findPlayerLock(player, recipe.id()));
    }

    private static Optional<RecipeHolder<BuildableRecipe>> findHolder(RecipeManager recipes, BuildableDefinition buildable) {
        return recipes.getAllRecipesFor(ModRecipeTypes.BUILDABLE_TYPE.get()).stream()
                .filter(holder -> holder.value().buildable() == buildable)
                .min(Comparator.comparing(RecipeHolder::id));
    }

    /** The cost of every registered buildable that has one, including those from other mods. */
    public static List<BuildableRecipe> all(RecipeManager recipes) {
        return ModBuildables.REGISTRY.stream().flatMap(buildable -> find(recipes, buildable).stream()).toList();
    }

    public static void onServerStarted(ServerStartedEvent event) {
        logProblems(event.getServer().getRecipeManager());
    }

    /** Fires with no player after {@code /reload}. */
    public static void onDatapackSync(OnDatapackSyncEvent event) {
        if (event.getPlayer() == null) logProblems(event.getPlayerList().getServer().getRecipeManager());
    }

    private static void logProblems(RecipeManager recipes) {
        for (String problem : findProblems(recipes)) ResourcefulRefinementMain.LOGGER.error("[Buildables] {}", problem);
    }

    /** Checks that can't run while recipes load, because tags aren't bound yet. */
    public static List<String> findProblems(RecipeManager recipes) {
        List<String> problems = new ArrayList<>();
        List<RecipeHolder<BuildableRecipe>> holders = recipes.getAllRecipesFor(ModRecipeTypes.BUILDABLE_TYPE.get());
        for (RecipeHolder<BuildableRecipe> holder : holders) {
            problems.addAll(findProblems(holder.id().toString(), holder.value()));
        }
        ModBuildables.REGISTRY.entrySet().forEach(entry -> {
            long count = holders.stream().filter(holder -> holder.value().buildable() == entry.getValue()).count();
            if (count != 1) problems.add(entry.getKey().location() + " should have exactly one buildable recipe but has " + count);
        });
        return problems;
    }

    public static List<String> findProblems(String id, BuildableRecipe recipe) {
        List<String> problems = new ArrayList<>();
        List<SizedIngredient> entries = recipe.requirements(recipe.buildable().sizing().min());
        for (int i = 0; i < entries.size(); i++) {
            if (entries.get(i).ingredient().hasNoItems()) problems.add(id + ": ingredient " + (i + 1) + " matches no items");
            for (int j = i + 1; j < entries.size(); j++) {
                for (ItemStack stack : entries.get(i).ingredient().getItems()) {
                    if (!entries.get(j).ingredient().test(stack)) continue;
                    problems.add(id + ": " + stack.getItem() + " is accepted by more than one ingredient");
                    break;
                }
            }
        }
        return problems;
    }
}
