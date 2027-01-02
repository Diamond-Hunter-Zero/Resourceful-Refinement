package com.resourceful_refinement.worldgen.placement;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.WorldgenConfig;
import com.resourceful_refinement.content.resonator.scan.GeyserVariants;
import com.resourceful_refinement.content.resonator.scan.ResonatorTarget;
import net.minecraft.core.Registry;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Regression guard for {@code configurable_spread}: with the default config, every structure set must place exactly
 * where its original {@code minecraft:random_spread} JSON did, and config values must actually drive placement.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class WorldgenPlacementGameTests {

    /**
     * Each structure set's expected default placement, written as the equivalent vanilla {@code random_spread}
     * (salts and spread types as shipped before {@code configurable_spread}, commit 30c893f; spacing/separation as
     * the current defaults), keyed by config key. The Nether ocean geyser's out-of-range salt is kept verbatim: it
     * proves the corrected salt (1937375441) is the value Minecraft always resolved it to. Changing a default in
     * {@link WorldgenConfig} is a deliberate generation change and must be mirrored here.
     */
    private static final Map<String, String> SHIPPED_PLACEMENTS = Map.ofEntries(
            Map.entry("andesite_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 19, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 34524444, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 3 } }"),
            Map.entry("carbonox_geyser", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 24, \"separation\": 7, \"spread_type\": \"linear\", \"salt\": 461729234 }"),
            Map.entry("cave_ore_geyser", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 18, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 918273645 }"),
            Map.entry("coal_ore_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 19, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 62120983, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 3 } }"),
            Map.entry("crystal_fissure_end", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 10, \"separation\": 5, \"spread_type\": \"linear\", \"salt\": 73410014 }"),
            Map.entry("crystal_fissure_nether", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 13, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 73410015 }"),
            Map.entry("crystal_fissure_overworld", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 36, \"separation\": 16, \"spread_type\": \"linear\", \"salt\": 73410016, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 6 } }"),
            Map.entry("deepslate_coal_ore_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 21, \"separation\": 8, \"spread_type\": \"linear\", \"salt\": 62652334 }"),
            Map.entry("deepslate_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 21, \"separation\": 8, \"spread_type\": \"linear\", \"salt\": 23416643 }"),
            Map.entry("diorite_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 21, \"separation\": 8, \"spread_type\": \"linear\", \"salt\": 1244522233, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 3 } }"),
            Map.entry("end_stone_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 7, \"separation\": 2, \"spread_type\": \"linear\", \"salt\": 53426006 }"),
            Map.entry("granite_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 21, \"separation\": 8, \"spread_type\": \"linear\", \"salt\": 73420004, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 3 } }"),
            Map.entry("nether_scorchia_basalt_geyser", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 8, \"separation\": 1, \"salt\": 923842167 }"),
            Map.entry("nether_scorchia_geyser", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 12, \"separation\": 3, \"salt\": 735643653 }"),
            Map.entry("nether_scorchia_ocean", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 8, \"separation\": 2, \"salt\": 6232342737 }"),
            Map.entry("ore_geyser", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 16, \"separation\": 5, \"spread_type\": \"linear\", \"salt\": 482019472 }"),
            Map.entry("red_sand_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 18, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 7235134 }"),
            Map.entry("resonance_crystal_end", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 12, \"separation\": 4, \"spread_type\": \"linear\", \"salt\": 73410011 }"),
            Map.entry("resonance_crystal_overworld", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 26, \"separation\": 13, \"spread_type\": \"linear\", \"salt\": 73410013, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 6 } }"),
            Map.entry("sand_deposit_beach", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 40, \"separation\": 10, \"spread_type\": \"linear\", \"salt\": 43273623 }"),
            Map.entry("sand_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 18, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 23472363 }"),
            Map.entry("stone_deposit", "{ \"type\": \"minecraft:random_spread\", \"spacing\": 21, \"separation\": 6, \"spread_type\": \"linear\", \"salt\": 23472382, \"exclusion_zone\": { \"other_set\": \"minecraft:villages\", \"chunk_count\": 3 } }")
    );

    private static final long[] SEEDS = {0L, 1L, -1L, 8_675_309L, 2_147_483_648L, -6_214_982_337_112_455_801L};

    private WorldgenPlacementGameTests() {}

    @GameTest(template = "empty")
    public static void defaultConfigMatchesShippedPlacements(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        RegistryOps<JsonElement> ops = RegistryOps.create(JsonOps.INSTANCE, level.registryAccess());
        Registry<StructureSet> sets = level.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        ChunkGeneratorStructureState state = level.getChunkSource().getGeneratorState();

        helper.assertTrue(SHIPPED_PLACEMENTS.keySet().equals(WorldgenConfig.entries().keySet()),
                "config keys " + WorldgenConfig.entries().keySet() + " should match the expected structure sets "
                        + SHIPPED_PLACEMENTS.keySet());

        for (Map.Entry<String, String> shipped : SHIPPED_PLACEMENTS.entrySet()) {
            String key = shipped.getKey();
            RandomSpreadStructurePlacement legacy = (RandomSpreadStructurePlacement) StructurePlacement.CODEC
                    .parse(ops, JsonParser.parseString(shipped.getValue()))
                    .getOrThrow(error -> new AssertionError(key + ": expected placement does not parse: " + error));
            ConfigurableSpreadStructurePlacement current = placement(helper, sets, key);

            helper.assertTrue(WorldgenPlacementSettings.get(key).equals(WorldgenPlacementSettings.defaults(key)),
                    key + ": the test world should use default config values, but uses " + WorldgenPlacementSettings.get(key));
            helper.assertTrue(current.spacing() == legacy.spacing() && current.separation() == legacy.separation()
                            && current.spreadType() == legacy.spreadType(),
                    key + ": default spacing/separation/spread_type should be " + legacy.spacing() + "/"
                            + legacy.separation() + "/" + legacy.spreadType() + " but are " + current.spacing() + "/"
                            + current.separation() + "/" + current.spreadType());

            for (long seed : seedsWith(state.getLevelSeed())) {
                for (int x = -320; x <= 320; x += 9) {
                    for (int z = -320; z <= 320; z += 9) {
                        ChunkPos expected = legacy.getPotentialStructureChunk(seed, x, z);
                        ChunkPos actual = current.getPotentialStructureChunk(seed, x, z);
                        if (!expected.equals(actual)) {
                            helper.fail(key + ": seed " + seed + " chunk " + x + "," + z + " places at " + actual
                                    + " but expected placement puts it at " + expected);
                        }
                        if (legacy.applyAdditionalChunkRestrictions(x, z, seed)
                                != current.applyAdditionalChunkRestrictions(x, z, seed)) {
                            helper.fail(key + ": frequency gate differs at seed " + seed + " chunk " + x + "," + z);
                        }
                    }
                }
            }

            // The full placement decision in this world, including exclusion zones (e.g. avoiding villages).
            for (int x = -96; x <= 96; x++) {
                for (int z = -96; z <= 96; z++) {
                    if (legacy.isStructureChunk(state, x, z) != current.isStructureChunk(state, x, z)) {
                        helper.fail(key + ": isStructureChunk differs at chunk " + x + "," + z);
                    }
                }
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void resonatorScansEveryConfigurableSet(GameTestHelper helper) {
        Registry<StructureSet> sets = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        Set<String> scannedKeys = new HashSet<>();
        for (ResonatorTarget target : ResonatorTarget.values()) {
            for (ResourceLocation id : target.structureSets()) {
                StructureSet set = sets.get(id);
                helper.assertTrue(set != null, target + " lists missing structure set " + id);
                helper.assertTrue(set.placement() instanceof ConfigurableSpreadStructurePlacement,
                        id + " should use configurable_spread");
                scannedKeys.add(((ConfigurableSpreadStructurePlacement) set.placement()).configKey());
            }
        }
        helper.assertTrue(scannedKeys.equals(WorldgenConfig.entries().keySet()),
                "the Resonator should scan every configurable set; it misses "
                        + WorldgenConfig.entries().keySet().stream().filter(k -> !scannedKeys.contains(k)).toList());
        helper.assertTrue(ResonatorTarget.CAVE_GEYSER.structureSets().contains(rr("nether_scorchia_ocean_set")),
                "Nether lava-ocean geysers should be scanned as cave geysers");

        // Ocean geyser pins get a labelled variant (one of its two start-pool templates).
        ServerLevel nether = helper.getLevel().getServer().getLevel(Level.NETHER);
        helper.assertTrue(nether != null, "the test server should have a Nether");
        Structure ocean = nether.registryAccess().registryOrThrow(Registries.STRUCTURE).get(rr("nether_scorchia_ocean"));
        helper.assertTrue(ocean != null, "nether_scorchia_ocean structure should exist");
        WorldGenerationContext context = new WorldGenerationContext(nether.getChunkSource().getGenerator(), nether);
        Set<String> variants = new HashSet<>();
        for (int i = 0; i < 64; i++) {
            variants.add(GeyserVariants.predict(ocean, rr("nether_scorchia_ocean"), nether.getSeed(), i * 6, -i * 6, context));
        }
        helper.assertTrue(variants.equals(Set.of("scorchia_geyser_ocean_1", "scorchia_geyser_ocean_2")),
                "ocean geyser variants should be predicted as its two templates, got " + variants);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void configValuesDrivePlacement(GameTestHelper helper) {
        Registry<StructureSet> sets = helper.getLevel().registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        ConfigurableSpreadStructurePlacement current = placement(helper, sets, "ore_geyser");
        WorldgenConfig.Entry entry = WorldgenConfig.entry("ore_geyser");
        int spacing = entry.spacing().get();
        int separation = entry.separation().get();
        double frequency = entry.frequency().get();
        try {
            entry.spacing().set(40);
            entry.separation().set(12);
            entry.frequency().set(0.5);
            WorldgenPlacementSettings.capture();
            RandomSpreadStructurePlacement expected = new RandomSpreadStructurePlacement(Vec3i.ZERO,
                    StructurePlacement.FrequencyReductionMethod.DEFAULT, 0.5F, 482019472, Optional.empty(),
                    40, 12, RandomSpreadType.LINEAR);
            helper.assertTrue(current.spacing() == 40 && current.separation() == 12,
                    "configured spacing/separation should apply, got " + current.spacing() + "/" + current.separation());
            int rejected = 0;
            for (long seed : SEEDS) {
                for (int x = -400; x <= 400; x += 13) {
                    for (int z = -400; z <= 400; z += 13) {
                        if (!expected.getPotentialStructureChunk(seed, x, z).equals(current.getPotentialStructureChunk(seed, x, z))) {
                            helper.fail("configured grid differs from vanilla random_spread 40/12 at " + x + "," + z);
                        }
                        boolean gate = current.applyAdditionalChunkRestrictions(x, z, seed);
                        if (gate != expected.applyAdditionalChunkRestrictions(x, z, seed)) {
                            helper.fail("configured frequency gate differs from vanilla at " + x + "," + z);
                        }
                        if (!gate) {
                            rejected++;
                        }
                    }
                }
            }
            helper.assertTrue(rejected > 0, "a frequency of 0.5 should reject some grid cells");

            entry.separation().set(40);
            WorldgenPlacementSettings.capture();
            helper.assertTrue(current.separation() == 39,
                    "separation >= spacing should clamp to spacing - 1, got " + current.separation());
        } finally {
            entry.spacing().set(spacing);
            entry.separation().set(separation);
            entry.frequency().set(frequency);
            WorldgenPlacementSettings.capture();
        }
        helper.succeed();
    }

    private static ConfigurableSpreadStructurePlacement placement(GameTestHelper helper, Registry<StructureSet> sets, String key) {
        StructureSet set = sets.get(rr(key + "_set"));
        helper.assertTrue(set != null, "missing structure set " + key + "_set");
        helper.assertTrue(set.placement() instanceof ConfigurableSpreadStructurePlacement,
                key + "_set should use configurable_spread");
        ConfigurableSpreadStructurePlacement placement = (ConfigurableSpreadStructurePlacement) set.placement();
        helper.assertTrue(placement.configKey().equals(key), key + "_set should read config key " + key
                + " but reads " + placement.configKey());
        return placement;
    }

    private static List<Long> seedsWith(long levelSeed) {
        List<Long> seeds = new java.util.ArrayList<>();
        for (long seed : SEEDS) {
            seeds.add(seed);
        }
        seeds.add(levelSeed);
        return seeds;
    }

    private static ResourceLocation rr(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, path);
    }
}
