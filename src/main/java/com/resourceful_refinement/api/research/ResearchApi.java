package com.resourceful_refinement.api.research;

import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.research.ResearchDefinitionManager;
import com.resourceful_refinement.content.research.ResearchSavedData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

/**
 * Server-side access to research nodes, who has unlocked them and which recipes they lock.
 * With global unlocks on, every player shares the same unlocks and progress, but still claims their own rewards.
 */
public final class ResearchApi {
    private ResearchApi() {}

    public static boolean isEnabled() {
        return ServerConfig.getOrDefault(ServerConfig.RESEARCH_ENABLED);
    }

    public static boolean isGlobal() {
        return ServerConfig.getOrDefault(ServerConfig.RESEARCH_GLOBAL_UNLOCKS);
    }

    // --- Definitions ---

    public static Optional<ResearchNodeDefinition> getNode(ResourceLocation node) {
        return Optional.ofNullable(ResearchDefinitionManager.snapshot().nodes().get(node));
    }

    /** Sorted by ID. */
    public static Map<ResourceLocation, ResearchNodeDefinition> getNodes() {
        return ResearchDefinitionManager.snapshot().nodes();
    }

    /** Sorted by ID. */
    public static Map<ResourceLocation, ResearchTreeDefinition> getTrees() {
        return ResearchDefinitionManager.snapshot().trees();
    }

    // --- Unlocking ---

    public static boolean hasUnlocked(ServerPlayer player, ResourceLocation node) {
        return hasUnlocked(player.server, player.getUUID(), node);
    }

    /** Whether the node is unlocked as far as this player is concerned, who doesn't have to be online. */
    public static boolean hasUnlocked(MinecraftServer server, UUID player, ResourceLocation node) {
        if (!isEnabled()) return true;
        ResearchSavedData data = ResearchSavedData.get(server);
        return isGlobal() ? data.isUnlockedByAnyone(node)
                : data.isUnlocked(node, player) || data.isUnlocked(node, ResearchSavedData.EVERYONE);
    }

    /** Whether anyone on the server has the node, which is all that machines need. */
    public static boolean isUnlockedByAnyone(MinecraftServer server, ResourceLocation node) {
        return !isEnabled() || ResearchSavedData.get(server).isUnlockedByAnyone(node);
    }

    /** Whether the player could start on this node: it's still locked, but everything it needs is unlocked. */
    public static boolean canResearch(MinecraftServer server, UUID player, ResourceLocation node) {
        Optional<ResearchNodeDefinition> definition = getNode(node);
        return isEnabled() && definition.isPresent() && !hasUnlocked(server, player, node)
                && definition.get().parents().stream().allMatch(parent -> hasUnlocked(server, player, parent));
    }

    /**
     * Unlocks a node for a player, or for everyone with global unlocks on, whether or not its prerequisites are met.
     *
     * @param cascade also unlock everything the node needs
     */
    public static UnlockResult grant(ServerPlayer player, ResourceLocation node, boolean cascade) {
        return change(player.server, ownerFor(player.getUUID()), node, cascade, true);
    }

    public static UnlockResult grantGlobal(MinecraftServer server, ResourceLocation node, boolean cascade) {
        return change(server, ResearchSavedData.EVERYONE, node, cascade, true);
    }

    /**
     * Locks a node again for a player, or for everyone with global unlocks on, which also resets its claimed rewards.
     *
     * @param cascade also lock everything that needs the node
     */
    public static UnlockResult revoke(ServerPlayer player, ResourceLocation node, boolean cascade) {
        return change(player.server, ownerFor(player.getUUID()), node, cascade, false);
    }

    public static UnlockResult revokeGlobal(MinecraftServer server, ResourceLocation node, boolean cascade) {
        return change(server, ResearchSavedData.EVERYONE, node, cascade, false);
    }

    private static UnlockResult change(MinecraftServer server, UUID owner, ResourceLocation node, boolean cascade, boolean unlock) {
        ResearchDefinitionManager.Snapshot snapshot = ResearchDefinitionManager.snapshot();
        if (!isEnabled()) return new UnlockResult(UnlockResult.Status.DISABLED, node, List.of());
        if (!snapshot.nodes().containsKey(node)) return new UnlockResult(UnlockResult.Status.UNKNOWN_NODE, node, List.of());

        ResearchSavedData data = ResearchSavedData.get(server);
        Collection<ResourceLocation> targets = !cascade ? List.of(node)
                : unlock ? snapshot.withPrerequisites(node) : snapshot.withDependents(node);
        List<ResourceLocation> changed = targets.stream().filter(target -> unlock ? data.unlock(target, owner)
                : isGlobal() ? data.revokeFromAll(target) : data.revoke(target, owner)).toList();
        return new UnlockResult(changed.isEmpty() ? UnlockResult.Status.UNCHANGED : UnlockResult.Status.CHANGED, node, changed);
    }

    /** Who a player's unlocks and progress are stored under. */
    private static UUID ownerFor(UUID player) {
        return isGlobal() ? ResearchSavedData.EVERYONE : player;
    }

    // --- Progress ---

    /** How much of an ingredient has been spent on a node, by this player or by everyone with global unlocks on. */
    public static int getProgress(MinecraftServer server, UUID player, ResourceLocation node, ResearchIngredient ingredient) {
        return ResearchSavedData.get(server).getProgress(node, ownerFor(player), ingredient);
    }

    /** How much of an ingredient a node still needs, which is 0 unless the player can research it. */
    public static int getRemaining(MinecraftServer server, UUID player, ResourceLocation node, ResearchIngredient ingredient) {
        if (!canResearch(server, player, node)) return 0;
        return getNode(node).orElseThrow().costs().stream().filter(cost -> cost.ingredient().equals(ingredient))
                .mapToInt(cost -> Math.max(0, cost.amount() - getProgress(server, player, node, ingredient))).sum();
    }

    /** Spends up to this much of an ingredient on a node, unlocking it once it's paid for. Returns how much was used. */
    public static int contribute(MinecraftServer server, UUID player, ResourceLocation node, ResearchIngredient ingredient, int amount) {
        int accepted = Math.min(amount, getRemaining(server, player, node, ingredient));
        if (accepted <= 0) return 0;
        ResearchSavedData.get(server).addProgress(node, ownerFor(player), ingredient, accepted);
        unlockIfPaid(server, player, node);
        return accepted;
    }

    /** Unlocks a node that the player can research and that needs nothing more, such as one without any costs. */
    public static boolean unlockIfPaid(MinecraftServer server, UUID player, ResourceLocation node) {
        return canResearch(server, player, node)
                && getNode(node).orElseThrow().costs().stream().allMatch(cost -> getProgress(server, player, node, cost.ingredient()) >= cost.amount())
                && change(server, ownerFor(player), node, false, true).changed();
    }

    public static boolean clearProgress(MinecraftServer server, UUID player, ResourceLocation node) {
        return ResearchSavedData.get(server).clearProgress(node, ownerFor(player));
    }

    // --- Rewards ---

    public static boolean canClaimRewards(MinecraftServer server, UUID player, ResourceLocation node) {
        return isEnabled() && getNode(node).filter(definition -> !definition.rewards().isEmpty()).isPresent()
                && hasUnlocked(server, player, node) && !ResearchSavedData.get(server).hasClaimed(node, player);
    }

    /** Gives a player the rewards of an unlocked node, once. Whatever doesn't fit in their inventory is dropped. */
    public static boolean claimRewards(ServerPlayer player, ResourceLocation node) {
        if (!canClaimRewards(player.server, player.getUUID(), node)) return false;
        ResearchSavedData.get(player.server).claim(node, player.getUUID());
        getNode(node).orElseThrow().rewards().forEach(reward -> player.getInventory().placeItemBackInInventory(reward.toStack()));
        return true;
    }

    // --- Recipe locks ---

    /** Every node a recipe is locked behind, unlocked or not. A recipe needs all of them. */
    public static Collection<ResourceLocation> getLockingNodes(MinecraftServer server, ResourceLocation recipe) {
        if (!isEnabled()) return List.of();
        ResearchDefinitionManager.Snapshot snapshot = ResearchDefinitionManager.snapshot();
        Set<ResourceLocation> nodes = snapshot.nodesByRecipe().getOrDefault(recipe, Set.of());
        ResourceLocation manual = ResearchSavedData.get(server).getManualRecipeLocks().get(recipe);
        if (manual == null || nodes.contains(manual) || !snapshot.nodes().containsKey(manual)) return nodes;
        return Stream.concat(nodes.stream(), Stream.of(manual)).toList();
    }

    /** Whether machines can use a recipe, which takes an unlock by any player. Cheap enough to check every tick. */
    public static boolean canUseRecipeOnServer(MinecraftServer server, ResourceLocation recipe) {
        return !isEnabled() || !ResearchSavedData.get(server).getLockedRecipes().contains(recipe);
    }

    /** Whether this player can craft or build a recipe themself. */
    public static boolean canPlayerCraft(ServerPlayer player, ResourceLocation recipe) {
        return getLockingNodes(player.server, recipe).stream().allMatch(node -> hasUnlocked(player, node));
    }

    public static void setManualRecipeLock(MinecraftServer server, ResourceLocation recipe, ResourceLocation node) {
        if (isEnabled() && getNode(node).isPresent()) ResearchSavedData.get(server).setManualRecipeLock(recipe, node);
    }

    public static void clearManualRecipeLock(MinecraftServer server, ResourceLocation recipe) {
        if (isEnabled()) ResearchSavedData.get(server).clearManualRecipeLock(recipe);
    }
}
