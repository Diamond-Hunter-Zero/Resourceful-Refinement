package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchCost;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.api.research.ResearchTreeDefinition;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.network.ResearchCraftingLockPayload;
import com.resourceful_refinement.network.ResearchDefinitionsPayload;
import com.resourceful_refinement.network.ResearchMachineLockPayload;
import com.resourceful_refinement.network.ResearchStatePayload;
import com.resourceful_refinement.network.ResearchStatePayload.NodeState;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/** The client's copy of research: what the server has defined, and where this player stands with it. */
public final class ClientResearchData {
    private static final SortedMap<ResourceLocation, ResearchTreeDefinition> TREES = new TreeMap<>();
    private static final SortedMap<ResourceLocation, ResearchNodeDefinition> NODES = new TreeMap<>();
    private static final Map<ResourceLocation, SortedMap<ResourceLocation, ResearchNodeDefinition>> NODES_BY_TREE = new HashMap<>();
    private static final Map<ResourceLocation, NodeState> STATES = new HashMap<>();
    private static Map<ResourceLocation, Set<ResourceLocation>> nodesByRecipe = Map.of();
    private static @Nullable ResearchCraftingLockPayload craftingLock;
    private static final Map<BlockPos, MachineLock> MACHINE_LOCKS = new HashMap<>();
    private static @Nullable ResourceKey<Level> machineLocksDimension;
    private static int version;

    private record MachineLock(ResourceLocation recipe, long expiresAt) {}

    private ClientResearchData() {}

    public static void applyDefinitions(ResearchDefinitionsPayload payload) {
        TREES.clear();
        NODES.clear();
        NODES_BY_TREE.clear();
        TREES.putAll(payload.trees());
        NODES.putAll(payload.nodes());
        NODES.forEach((id, node) -> {
            ResourceLocation tree = ResearchTreeDefinition.treeOf(id, payload.trees().keySet());
            TREES.computeIfAbsent(tree, ResearchTreeDefinition::unnamed);
            NODES_BY_TREE.computeIfAbsent(tree, key -> new TreeMap<>()).put(id, node);
        });
        nodesByRecipe = payload.nodesByRecipe();
        version++;
    }

    public static void applyState(ResearchStatePayload payload) {
        if (payload.reset()) STATES.clear();
        payload.nodes().forEach((id, state) -> {
            NodeState before = STATES.put(id, state);
            if (!payload.reset() && state.unlocked() && (before == null || !before.unlocked()) && NODES.containsKey(id)) {
                ResearchUnlockToast.show(NODES.get(id));
            }
        });
    }

    public static void applyCraftingLock(ResearchCraftingLockPayload payload) {
        craftingLock = payload;
    }

    public static void applyMachineLock(ResearchMachineLockPayload payload, Level level) {
        if (!level.dimension().equals(machineLocksDimension)) MACHINE_LOCKS.clear();
        machineLocksDimension = level.dimension();
        MACHINE_LOCKS.put(payload.pos(), new MachineLock(payload.recipe(), level.getGameTime() + payload.duration()));
    }

    /** Forgets everything on leaving a server. */
    public static void clear() {
        applyDefinitions(new ResearchDefinitionsPayload(Map.of(), Map.of(), Map.of()));
        STATES.clear();
        MACHINE_LOCKS.clear();
        craftingLock = null;
    }

    public static boolean isEnabled() {
        return ServerConfig.getOrDefault(ServerConfig.RESEARCH_ENABLED);
    }

    public static boolean isGlobal() {
        return ServerConfig.getOrDefault(ServerConfig.RESEARCH_GLOBAL_UNLOCKS);
    }

    /** Goes up whenever the trees or nodes change. */
    public static int version() {
        return version;
    }

    public static SortedMap<ResourceLocation, ResearchTreeDefinition> trees() {
        return Collections.unmodifiableSortedMap(TREES);
    }

    public static SortedMap<ResourceLocation, ResearchNodeDefinition> nodesIn(@Nullable ResourceLocation tree) {
        return Collections.unmodifiableSortedMap(NODES_BY_TREE.getOrDefault(tree, Collections.emptySortedMap()));
    }

    public static Optional<ResearchNodeDefinition> node(@Nullable ResourceLocation id) {
        return id == null ? Optional.empty() : Optional.ofNullable(NODES.get(id));
    }

    public static NodeState state(ResourceLocation node) {
        return STATES.getOrDefault(node, NodeState.LOCKED);
    }

    /** Whether everything a node needs is unlocked. */
    public static boolean isAvailable(ResearchNodeDefinition node) {
        return node.parents().stream().allMatch(parent -> state(parent).unlocked());
    }

    /** How much of one of a node's costs has been spent. */
    public static int progress(ResourceLocation node, int cost) {
        List<ResearchCost> costs = NODES.get(node).costs();
        NodeState state = state(node);
        return state.unlocked() ? costs.get(cost).amount() : cost < state.progress().size() ? Math.min(state.progress().get(cost), costs.get(cost).amount()) : 0;
    }

    /** How many nodes have rewards waiting for this player. */
    public static int claimableCount() {
        return (int) STATES.values().stream().filter(NodeState::claimable).count();
    }

    /**
     * A node that still locks a recipe, if there is one.
     *
     * @param byPlayer whether this player would make the recipe, rather than a machine
     */
    public static Optional<ResourceLocation> findLock(ResourceLocation recipe, boolean byPlayer) {
        Set<ResourceLocation> nodes = nodesByRecipe.get(recipe);
        if (nodes == null || !isEnabled()) return Optional.empty();
        return nodes.stream().filter(node -> !(byPlayer ? state(node).unlocked() : state(node).unlockedByAnyone())).findFirst();
    }

    /** The node that stops a machine from using its current recipe. */
    public static Optional<ResourceLocation> machineLock(Level level, BlockPos pos) {
        MachineLock lock = level.dimension().equals(machineLocksDimension) ? MACHINE_LOCKS.get(pos) : null;
        return lock == null || level.getGameTime() > lock.expiresAt ? Optional.empty() : findLock(lock.recipe, false);
    }

    /** Every machine that's currently stopped by research. */
    public static List<BlockPos> lockedMachines(Level level) {
        if (MACHINE_LOCKS.isEmpty()) return List.of();
        MACHINE_LOCKS.values().removeIf(lock -> level.getGameTime() > lock.expiresAt);
        return MACHINE_LOCKS.keySet().stream().filter(pos -> machineLock(level, pos).isPresent()).toList();
    }

    /** The node that locks what's laid out in an open crafting grid. */
    public static Optional<ResourceLocation> craftingLock(int containerId) {
        return craftingLock == null || craftingLock.containerId() != containerId ? Optional.empty() : craftingLock.node();
    }

    public static void clearCraftingLock(int containerId) {
        if (craftingLock != null && craftingLock.containerId() == containerId) craftingLock = null;
    }
}
