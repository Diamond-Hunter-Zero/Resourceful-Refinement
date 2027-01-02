package com.resourceful_refinement.content.research;

import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.client.research.ClientResearchData;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/** Checks whether research lets a machine or player use a recipe, and explains it if not. */
public final class ResearchRecipeGate {
    public static final Component RECIPE_LOCKED = Component.translatable("research.resourceful_refinement.recipe_locked");

    private ResearchRecipeGate() {}

    /**
     * Whether machines can use a recipe. Always true on the client, and for an unknown recipe.
     * Machines should use {@link ResearchLockIndicator#allows}, which also shows the player what's wrong.
     */
    public static boolean canUseServerRecipe(@Nullable Level level, @Nullable ResourceLocation recipe) {
        return recipe == null || level == null || level.getServer() == null || ResearchApi.canUseRecipeOnServer(level.getServer(), recipe);
    }

    public static boolean canUseServerRecipe(@Nullable Level level, RecipeHolder<?> recipe) {
        return canUseServerRecipe(level, recipe.id());
    }

    /** A node that stops this player from making a recipe themself, if there is one. Works on both sides. */
    public static Optional<ResourceLocation> findPlayerLock(Player player, ResourceLocation recipe) {
        if (player instanceof ServerPlayer server) {
            return ResearchApi.getLockingNodes(server.server, recipe).stream().filter(node -> !ResearchApi.hasUnlocked(server, node)).findFirst();
        }
        return player.level().isClientSide ? ClientResearchData.findLock(recipe, true) : Optional.empty();
    }

    /** "Requires research: Example". */
    public static Component describe(Level level, ResourceLocation node) {
        Optional<ResearchNodeDefinition> definition = level.isClientSide ? ClientResearchData.node(node) : ResearchApi.getNode(node);
        return Component.translatable("research.resourceful_refinement.requires",
                definition.map(ResearchNodeDefinition::title).orElseGet(() -> Component.literal(node.toString())));
    }
}
