package com.resourceful_refinement.content.research;

import com.resourceful_refinement.api.research.ResearchIngredient;
import net.minecraft.Util;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Everything players have unlocked, paid towards and claimed, stored with the overworld.
 * Unlocks and progress belong to a player's UUID, or to {@link #EVERYONE}. Claimed rewards always belong to a player.
 */
public final class ResearchSavedData extends SavedData {
    /** Owns unlocks and progress shared by the whole server. */
    public static final UUID EVERYONE = Util.NIL_UUID;

    private static final String NAME = "resourceful_refinement_research";
    /** Version 1 handed rewards to a player as they unlocked a node, so it had no claims. */
    private static final int VERSION = 2;
    private static final Factory<ResearchSavedData> FACTORY = new Factory<>(ResearchSavedData::new, ResearchSavedData::load);

    private final Map<ResourceLocation, Set<UUID>> unlocks = new TreeMap<>();
    private final Map<ResourceLocation, Set<UUID>> claims = new TreeMap<>();
    private final Map<ResourceLocation, Map<UUID, Map<ResearchIngredient, Integer>>> progress = new TreeMap<>();
    private final Map<ResourceLocation, ResourceLocation> manualLocks = new TreeMap<>();

    private int revision;
    /** Whose view of which nodes has changed since {@link #drainChanges}. */
    private final Map<ResourceLocation, Set<UUID>> changes = new LinkedHashMap<>();
    private boolean locksChanged;
    private @Nullable Set<ResourceLocation> lockedRecipes;
    private @Nullable ResearchDefinitionManager.Snapshot lockedRecipesSource;

    public static ResearchSavedData get(ServerLevel level) {
        return get(level.getServer());
    }

    public static ResearchSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public static ResearchSavedData loadForTests(CompoundTag tag, HolderLookup.Provider registries) {
        return load(tag, registries);
    }

    // --- Unlocks ---

    /** Whether the owner itself has this node. A player's view also depends on the server's unlock mode. */
    public boolean isUnlocked(ResourceLocation node, UUID owner) {
        return unlocks.getOrDefault(node, Set.of()).contains(owner);
    }

    public boolean isUnlockedByAnyone(ResourceLocation node) {
        return unlocks.containsKey(node);
    }

    public boolean unlock(ResourceLocation node, UUID owner) {
        if (!unlocks.computeIfAbsent(node, key -> new HashSet<>()).add(owner)) return false;
        clearProgress(node, owner);
        lockedRecipes = null;
        changed(node, EVERYONE);
        return true;
    }

    /** Also forgets the claims of everyone who loses the node, so that unlocking it again offers its rewards again. */
    public boolean revoke(ResourceLocation node, UUID owner) {
        clearProgress(node, owner);
        if (!remove(unlocks, node, owner::equals)) return false;
        if (!isUnlocked(node, EVERYONE)) remove(claims, node, player -> !isUnlocked(node, player));
        lockedRecipes = null;
        changed(node, EVERYONE);
        return true;
    }

    /** Revokes a node from every player, as well as from the server. */
    public boolean revokeFromAll(ResourceLocation node) {
        progress.remove(node);
        claims.remove(node);
        lockedRecipes = null;
        changed(node, EVERYONE);
        return unlocks.remove(node) != null;
    }

    // --- Rewards ---

    public boolean hasClaimed(ResourceLocation node, UUID player) {
        return claims.getOrDefault(node, Set.of()).contains(player);
    }

    public boolean claim(ResourceLocation node, UUID player) {
        if (!claims.computeIfAbsent(node, key -> new HashSet<>()).add(player)) return false;
        changed(node, player);
        return true;
    }

    // --- Progress ---

    public int getProgress(ResourceLocation node, UUID owner, ResearchIngredient ingredient) {
        return progress.getOrDefault(node, Map.of()).getOrDefault(owner, Map.of()).getOrDefault(ingredient, 0);
    }

    public void addProgress(ResourceLocation node, UUID owner, ResearchIngredient ingredient, int amount) {
        progress.computeIfAbsent(node, key -> new HashMap<>()).computeIfAbsent(owner, key -> new LinkedHashMap<>())
                .merge(ingredient, amount, Integer::sum);
        changed(node, owner);
    }

    public boolean clearProgress(ResourceLocation node, UUID owner) {
        Map<UUID, ?> owners = progress.get(node);
        if (owners == null || owners.remove(owner) == null) return false;
        if (owners.isEmpty()) progress.remove(node);
        changed(node, owner);
        return true;
    }

    // --- Recipe locks ---

    /** Locks a recipe behind a node, on top of any locks from datapacks. */
    public void setManualRecipeLock(ResourceLocation recipe, ResourceLocation node) {
        if (!node.equals(manualLocks.put(recipe, node))) manualLocksChanged();
    }

    public void clearManualRecipeLock(ResourceLocation recipe) {
        if (manualLocks.remove(recipe) != null) manualLocksChanged();
    }

    /** Recipe to node. */
    public Map<ResourceLocation, ResourceLocation> getManualRecipeLocks() {
        return Collections.unmodifiableMap(manualLocks);
    }

    /** Recipes with a node that nobody has unlocked. Kept until an unlock, a lock or the datapacks change, as machines ask every tick. */
    public Set<ResourceLocation> getLockedRecipes() {
        ResearchDefinitionManager.Snapshot snapshot = ResearchDefinitionManager.snapshot();
        if (lockedRecipes == null || lockedRecipesSource != snapshot) {
            lockedRecipesSource = snapshot;
            lockedRecipes = snapshot.withManualLocks(manualLocks).entrySet().stream()
                    .filter(lock -> !unlocks.keySet().containsAll(lock.getValue()))
                    .map(Map.Entry::getKey).collect(Collectors.toSet());
        }
        return lockedRecipes;
    }

    // --- Changes ---

    /** Goes up with every change, so that a terminal can tell when to look for work again. */
    public int revision() {
        return revision;
    }

    /** Passes on each node whose state changed along with the players concerned, then starts afresh. */
    void drainChanges(BiConsumer<ResourceLocation, Set<UUID>> action) {
        changes.forEach(action);
        changes.clear();
    }

    boolean hasChanges() {
        return !changes.isEmpty();
    }

    boolean drainLocksChanged() {
        boolean result = locksChanged;
        locksChanged = false;
        return result;
    }

    /** For changes outside of this class that can affect what a terminal works on. */
    void wakeTerminals() {
        revision++;
    }

    private void changed(ResourceLocation node, UUID owner) {
        changes.computeIfAbsent(node, key -> new HashSet<>()).add(owner);
        revision++;
        setDirty();
    }

    private void manualLocksChanged() {
        lockedRecipes = null;
        locksChanged = true;
        revision++;
        setDirty();
    }

    private static boolean remove(Map<ResourceLocation, Set<UUID>> map, ResourceLocation node, Predicate<UUID> which) {
        Set<UUID> owners = map.get(node);
        if (owners == null || !owners.removeIf(which)) return false;
        if (owners.isEmpty()) map.remove(node);
        return true;
    }

    // --- Saving ---

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("Version", VERSION);
        tag.put("PlayerUnlocks", writeOwners(unlocks));
        tag.put("GlobalUnlocks", strings(unlocks.keySet().stream().filter(node -> isUnlocked(node, EVERYONE)).map(ResourceLocation::toString).toList()));
        tag.put("Claims", writeOwners(claims));

        ListTag locks = new ListTag();
        manualLocks.forEach((recipe, node) -> {
            CompoundTag lock = new CompoundTag();
            lock.putString("Recipe", recipe.toString());
            lock.putString("Node", node.toString());
            locks.add(lock);
        });
        tag.put("ManualRecipeLocks", locks);

        ListTag playerProgress = new ListTag();
        ListTag globalProgress = new ListTag();
        progress.forEach((node, owners) -> owners.forEach((owner, amounts) -> {
            CompoundTag entry = new CompoundTag();
            entry.putString("Node", node.toString());
            entry.put("Items", writeAmounts(amounts, false));
            entry.put("Fluids", writeAmounts(amounts, true));
            if (!owner.equals(EVERYONE)) entry.putString("Player", owner.toString());
            (owner.equals(EVERYONE) ? globalProgress : playerProgress).add(entry);
        }));
        tag.put("PlayerProgress", playerProgress);
        tag.put("GlobalProgress", globalProgress);
        return tag;
    }

    private static ResearchSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ResearchSavedData data = new ResearchSavedData();
        readOwners(tag, "PlayerUnlocks", data.unlocks);
        // Players already hold the rewards for anything they unlocked in version 1
        readOwners(tag, tag.getInt("Version") < 2 ? "PlayerUnlocks" : "Claims", data.claims);
        for (Tag node : tag.getList("GlobalUnlocks", Tag.TAG_STRING)) {
            readId(node.getAsString(), id -> data.unlocks.computeIfAbsent(id, key -> new HashSet<>()).add(EVERYONE));
        }
        forEach(tag, "ManualRecipeLocks", lock -> readId(lock.getString("Recipe"),
                recipe -> readId(lock.getString("Node"), node -> data.manualLocks.put(recipe, node))));
        forEach(tag, "PlayerProgress", entry -> readUuid(entry.getString("Player"), player -> data.readProgress(entry, player)));
        forEach(tag, "GlobalProgress", entry -> data.readProgress(entry, EVERYONE));
        return data;
    }

    private void readProgress(CompoundTag entry, UUID owner) {
        Map<ResearchIngredient, Integer> amounts = new LinkedHashMap<>();
        forEach(entry, "Items", item -> readAmount(item, "Item", false, amounts));
        forEach(entry, "Fluids", fluid -> readAmount(fluid, "Fluid", true, amounts));
        if (!amounts.isEmpty()) {
            readId(entry.getString("Node"), node -> progress.computeIfAbsent(node, key -> new HashMap<>()).put(owner, amounts));
        }
    }

    private static ListTag writeAmounts(Map<ResearchIngredient, Integer> amounts, boolean fluids) {
        ListTag list = new ListTag();
        amounts.forEach((ingredient, amount) -> {
            if (ingredient.isFluid() != fluids) return;
            CompoundTag entry = new CompoundTag();
            entry.putString(fluids ? "Fluid" : "Item", ingredient.id().toString());
            entry.putInt("Amount", amount);
            list.add(entry);
        });
        return list;
    }

    private static void readAmount(CompoundTag entry, String key, boolean fluid, Map<ResearchIngredient, Integer> amounts) {
        int amount = entry.getInt("Amount");
        if (amount > 0) readId(entry.getString(key), id -> amounts.put(new ResearchIngredient(fluid, id), amount));
    }

    /** Leaves out {@link #EVERYONE}, which version 1 already stored on its own. */
    private static ListTag writeOwners(Map<ResourceLocation, Set<UUID>> map) {
        ListTag list = new ListTag();
        map.forEach((node, owners) -> {
            List<String> players = owners.stream().filter(owner -> !owner.equals(EVERYONE)).map(UUID::toString).sorted().toList();
            if (players.isEmpty()) return;
            CompoundTag entry = new CompoundTag();
            entry.putString("Node", node.toString());
            entry.put("Players", strings(players));
            list.add(entry);
        });
        return list;
    }

    private static void readOwners(CompoundTag tag, String key, Map<ResourceLocation, Set<UUID>> map) {
        forEach(tag, key, entry -> readId(entry.getString("Node"), node -> {
            for (Tag player : entry.getList("Players", Tag.TAG_STRING)) {
                readUuid(player.getAsString(), uuid -> map.computeIfAbsent(node, ignored -> new HashSet<>()).add(uuid));
            }
        }));
    }

    private static ListTag strings(List<String> values) {
        ListTag list = new ListTag();
        values.forEach(value -> list.add(StringTag.valueOf(value)));
        return list;
    }

    private static void forEach(CompoundTag tag, String key, Consumer<CompoundTag> action) {
        for (Tag entry : tag.getList(key, Tag.TAG_COMPOUND)) action.accept((CompoundTag) entry);
    }

    private static void readId(String value, Consumer<ResourceLocation> action) {
        ResourceLocation id = value.isEmpty() ? null : ResourceLocation.tryParse(value);
        if (id != null) action.accept(id);
    }

    private static void readUuid(String value, Consumer<UUID> action) {
        try {
            action.accept(UUID.fromString(value));
        } catch (IllegalArgumentException ignored) {
            // A damaged entry only loses itself
        }
    }
}
