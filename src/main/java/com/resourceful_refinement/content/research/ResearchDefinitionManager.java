package com.resourceful_refinement.content.research;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import com.resourceful_refinement.api.research.ResearchTreeDefinition;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/** Loads research nodes and trees from {@code data/<namespace>/research_nodes/<tree>/}, leaving out any that are broken. */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID)
public final class ResearchDefinitionManager {
    private static final FileToIdConverter FILES = FileToIdConverter.json("research_nodes");
    private static final String TREE_FILE = "/_tree";

    private static volatile Snapshot snapshot = new Snapshot(new TreeMap<>(), new TreeMap<>(), Map.of());

    private ResearchDefinitionManager() {}

    public static Snapshot snapshot() {
        return snapshot;
    }

    @SubscribeEvent
    public static void addReloadListener(AddReloadListenerEvent event) {
        event.addListener(new Listener(event.getServerResources()));
    }

    /** @param nodesByRecipe every node locking a recipe, whether by recipe or by item */
    public record Snapshot(SortedMap<ResourceLocation, ResearchNodeDefinition> nodes,
                           SortedMap<ResourceLocation, ResearchTreeDefinition> trees,
                           Map<ResourceLocation, Set<ResourceLocation>> nodesByRecipe) {
        /** The node itself and everything it needs, with the needed ones first. */
        public Collection<ResourceLocation> withPrerequisites(ResourceLocation node) {
            Set<ResourceLocation> result = new LinkedHashSet<>();
            addPrerequisites(node, result);
            return result;
        }

        private void addPrerequisites(ResourceLocation node, Set<ResourceLocation> result) {
            if (result.contains(node)) return;
            nodes.get(node).parents().forEach(parent -> addPrerequisites(parent, result));
            result.add(node);
        }

        /** The node itself and everything that needs it. */
        public Collection<ResourceLocation> withDependents(ResourceLocation node) {
            return nodes.keySet().stream().filter(other -> withPrerequisites(other).contains(node)).toList();
        }

        /** {@link #nodesByRecipe} along with locks set while playing, ignoring those for nodes that no longer exist. */
        public Map<ResourceLocation, Set<ResourceLocation>> withManualLocks(Map<ResourceLocation, ResourceLocation> manualLocks) {
            if (manualLocks.isEmpty()) return nodesByRecipe;
            Map<ResourceLocation, Set<ResourceLocation>> result = new HashMap<>(nodesByRecipe);
            manualLocks.forEach((recipe, node) -> {
                if (!nodes.containsKey(node)) return;
                Set<ResourceLocation> locks = new LinkedHashSet<>(result.getOrDefault(recipe, Set.of()));
                locks.add(node);
                result.put(recipe, locks);
            });
            return result;
        }
    }

    private record Loaded(SortedMap<ResourceLocation, ResearchNodeDefinition> nodes, SortedMap<ResourceLocation, ResearchTreeDefinition> trees) {}

    private static final class Listener extends SimplePreparableReloadListener<Loaded> {
        private final ReloadableServerResources server;
        private final List<String> problems = new ArrayList<>();

        private Listener(ReloadableServerResources server) {
            this.server = server;
        }

        @Override
        protected Loaded prepare(ResourceManager resources, ProfilerFiller profiler) {
            Loaded loaded = new Loaded(new TreeMap<>(), new TreeMap<>());
            DynamicOps<JsonElement> ops = server.getRegistryLookup().createSerializationContext(JsonOps.INSTANCE);
            FILES.listMatchingResources(resources).forEach((file, resource) -> {
                ResourceLocation id = FILES.fileToId(file);
                try (Reader reader = resource.openAsReader()) {
                    JsonElement json = JsonParser.parseReader(reader);
                    if (id.getPath().endsWith(TREE_FILE)) {
                        loaded.trees.put(id.withPath(path -> path.substring(0, path.length() - TREE_FILE.length())), parse(ResearchTreeDefinition.CODEC, ops, json));
                    } else {
                        loaded.nodes.put(id, parse(ResearchNodeDefinition.CODEC, ops, json));
                    }
                } catch (Exception exception) {
                    ResourcefulRefinementMain.LOGGER.error("[Research] Couldn't load {}", file, exception);
                }
            });
            return loaded;
        }

        private static <T> T parse(Codec<T> codec, DynamicOps<JsonElement> ops, JsonElement json) {
            return codec.parse(ops, json).getOrThrow(IllegalArgumentException::new);
        }

        /** Runs after the recipes have loaded, as vanilla's listeners come first. */
        @Override
        protected void apply(Loaded loaded, ResourceManager resources, ProfilerFiller profiler) {
            dropBrokenNodes(loaded.nodes);
            snapshot = new Snapshot(Collections.unmodifiableSortedMap(loaded.nodes), Collections.unmodifiableSortedMap(loaded.trees), findLocks(loaded.nodes));
            ResourcefulRefinementMain.LOGGER.info("[Research] Loaded {} research nodes and {} research trees", loaded.nodes.size(), loaded.trees.size());
            problems.forEach(problem -> ResourcefulRefinementMain.LOGGER.warn("[Research] {}", problem));
        }

        /** A node stays only once all of its parents do, which also rules out loops. */
        private void dropBrokenNodes(SortedMap<ResourceLocation, ResearchNodeDefinition> nodes) {
            Set<ResourceLocation> valid = new LinkedHashSet<>();
            boolean found;
            do {
                found = false;
                for (Map.Entry<ResourceLocation, ResearchNodeDefinition> node : nodes.entrySet()) {
                    if (valid.containsAll(node.getValue().parents())) found |= valid.add(node.getKey());
                }
            } while (found);
            nodes.forEach((id, node) -> {
                if (valid.contains(id)) return;
                List<ResourceLocation> missing = node.parents().stream().filter(parent -> !nodes.containsKey(parent)).toList();
                problems.add("Ignoring node " + id + (missing.isEmpty() ? ": its parents form a loop or are broken themselves" : ": missing parents " + missing));
            });
            nodes.keySet().retainAll(valid);
        }

        private Map<ResourceLocation, Set<ResourceLocation>> findLocks(SortedMap<ResourceLocation, ResearchNodeDefinition> nodes) {
            Map<ResourceLocation, Set<ResourceLocation>> nodesByRecipe = new HashMap<>();
            Map<Item, Set<ResourceLocation>> nodesByItem = new HashMap<>();
            nodes.forEach((id, node) -> {
                node.items().forEach(item -> nodesByItem.computeIfAbsent(item, key -> new LinkedHashSet<>()).add(id));
                for (ResourceLocation recipe : node.recipes()) {
                    nodesByRecipe.computeIfAbsent(recipe, key -> new LinkedHashSet<>()).add(id);
                    if (server.getRecipeManager().byKey(recipe).isEmpty()) problems.add("Node " + id + " locks unknown recipe " + recipe);
                }
            });
            if (nodesByItem.isEmpty()) return nodesByRecipe;

            Set<Item> unused = new LinkedHashSet<>(nodesByItem.keySet());
            for (RecipeHolder<?> recipe : server.getRecipeManager().getRecipes()) {
                Item result = recipe.value().getResultItem(server.getRegistryLookup()).getItem();
                if (!nodesByItem.containsKey(result)) continue;
                nodesByRecipe.computeIfAbsent(recipe.id(), key -> new LinkedHashSet<>()).addAll(nodesByItem.get(result));
                unused.remove(result);
            }
            unused.forEach(item -> problems.add("No recipe makes " + BuiltInRegistries.ITEM.getKey(item) + ", locked by " + nodesByItem.get(item)));
            return nodesByRecipe;
        }
    }
}
