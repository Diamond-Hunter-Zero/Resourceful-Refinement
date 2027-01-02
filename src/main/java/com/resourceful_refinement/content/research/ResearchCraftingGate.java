package com.resourceful_refinement.content.research;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.network.ResearchCraftingLockPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerContainerEvent;

import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;

/** Stops players from crafting recipes they haven't researched, and tells their client so it can show why. */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID)
public final class ResearchCraftingGate {
    /** The last lock sent to each player, so that only changes are. */
    private static final Map<ServerPlayer, ResearchCraftingLockPayload> SENT = new WeakHashMap<>();

    private ResearchCraftingGate() {}

    /**
     * Finds the node locking the recipe in a crafting grid.
     *
     * @param byPlayer whether the player would craft it, rather than a Crafter
     */
    public static Optional<ResourceLocation> findLock(ServerPlayer player, CraftingContainer grid, boolean byPlayer) {
        if (!ResearchApi.isEnabled() || grid.isEmpty()) return Optional.empty();
        return player.serverLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, grid.asCraftInput(), player.serverLevel())
                .flatMap(recipe -> byPlayer ? ResearchRecipeGate.findPlayerLock(player, recipe.id())
                        : ResearchApi.getLockingNodes(player.server, recipe.id()).stream()
                                .filter(node -> !ResearchApi.isUnlockedByAnyone(player.server, node)).findFirst());
    }

    /** Shows or hides the lock below the result of a player's crafting grid. */
    public static void show(ServerPlayer player, int containerId, Optional<ResourceLocation> lock) {
        ResearchCraftingLockPayload payload = new ResearchCraftingLockPayload(containerId, lock);
        ResearchCraftingLockPayload before = lock.isPresent() ? SENT.put(player, payload) : SENT.remove(player);
        if (lock.isPresent() ? !payload.equals(before) : before != null) ResearchSync.send(player, payload);
    }

    /** The client hides the lock by itself as its screen closes. */
    @SubscribeEvent
    public static void onClosed(PlayerContainerEvent.Close event) {
        if (event.getEntity() instanceof ServerPlayer player) SENT.remove(player);
    }
}
