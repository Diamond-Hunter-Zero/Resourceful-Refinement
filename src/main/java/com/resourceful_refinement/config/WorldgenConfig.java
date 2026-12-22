package com.resourceful_refinement.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * World-generation placement config ({@code resourceful_refinement-worldgen.toml}), separate from {@link ServerConfig}.
 *
 * <p>Each entry drives one {@code resourceful_refinement:configurable_spread} structure set, keyed by the set's
 * {@code config_key}. The defaults below are the shipped placement values, guarded by {@code WorldgenPlacementGameTests}.</p>
 *
 * <p>This is a SERVER config, so NeoForge keeps a copy per world ({@code saves/<world>/serverconfig/}) and seeds new
 * worlds from {@code defaultconfigs/}. Values are read once when the server starts (see
 * {@link com.resourceful_refinement.worldgen.placement.WorldgenPlacementSettings}); edits made while a world is
 * running take effect the next time it is loaded.</p>
 */
public final class WorldgenConfig {
    public static final String FILE_NAME = "resourceful_refinement-worldgen.toml";

    public static final ModConfigSpec SPEC;

    private static final Map<String, Entry> ENTRIES = new LinkedHashMap<>();

    /** One structure set's configurable placement values, with the defaults it shipped with. */
    public record Entry(String key, ModConfigSpec.IntValue spacing, ModConfigSpec.IntValue separation,
                        ModConfigSpec.DoubleValue frequency, int defaultSpacing, int defaultSeparation) {}

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.comment(
                "Resourceful Refinement world-generation placement.",
                "",
                "Each entry controls one terrain feature's placement grid:",
                "  spacing    - size, in chunks, of the grid cell that holds at most one of the feature (lower = denser)",
                "  separation - minimum gap, in chunks, between two of the feature; must be lower than spacing",
                "  frequency  - chance (0.0-1.0) that each grid cell actually places the feature (1.0 = always)",
                "",
                "The Resource Resonator predicts feature locations from these same values.",
                "",
                "WARNING - change these BEFORE generating a world. Edits only affect chunks that have not been",
                "generated yet: features already in the world stay where they are, but the Resource Resonator will",
                "predict using the new values, so it can show pins where nothing generated and miss features in",
                "explored areas. Features on the edge of explored terrain may also generate cut off.",
                "Changes are read when the world loads, not while it is running.")
                .push("placement");

        builder.push("geysers");
        define(builder, "ore_geyser", "Surface ore geysers", 16, 5);
        define(builder, "carbonox_geyser", "Surface Carbonox geysers", 24, 7);
        builder.pop();

        builder.push("cave_geysers");
        define(builder, "cave_ore_geyser", "Underground ore geysers", 18, 6);
        builder.pop();

        builder.push("nether_geysers");
        define(builder, "nether_scorchia_geyser", "Nether Scorchia geysers", 12, 3);
        define(builder, "nether_scorchia_basalt_geyser", "Nether basalt Scorchia geysers", 8, 1);
        define(builder, "nether_scorchia_ocean", "Nether lava-ocean Scorchia geysers", 8, 2);
        builder.pop();

        builder.push("mineral_deposits");
        define(builder, "stone_deposit", "Stone deposits", 21, 6);
        define(builder, "coal_ore_deposit", "Coal ore deposits", 19, 6);
        define(builder, "andesite_deposit", "Andesite deposits", 19, 6);
        define(builder, "granite_deposit", "Granite deposits", 21, 8);
        define(builder, "diorite_deposit", "Diorite deposits", 21, 8);
        define(builder, "deepslate_deposit", "Deepslate deposits", 21, 8);
        define(builder, "deepslate_coal_ore_deposit", "Deepslate coal ore deposits", 21, 8);
        define(builder, "sand_deposit", "Sand deposits", 18, 6);
        define(builder, "red_sand_deposit", "Red sand deposits", 18, 6);
        define(builder, "sand_deposit_beach", "Beach sand deposits", 40, 10);
        define(builder, "end_stone_deposit", "End stone deposits", 7, 2);
        builder.pop();

        builder.push("resonance_crystals");
        define(builder, "resonance_crystal_overworld", "Overworld Resonance Crystals", 26, 13);
        define(builder, "resonance_crystal_end", "End Resonance Crystals", 12, 4);
        builder.pop();

        builder.push("crystal_fissures");
        define(builder, "crystal_fissure_overworld", "Overworld Crystal Fissures (one Crystal Fissure Bud each)", 36, 16);
        define(builder, "crystal_fissure_nether", "Nether Crystal Fissures (one Crystal Fissure Bud each)", 13, 6);
        define(builder, "crystal_fissure_end", "End Crystal Fissures (one Crystal Fissure Bud each)", 10, 5);
        builder.pop();

        builder.pop();
        SPEC = builder.build();
    }

    private WorldgenConfig() {}

    private static void define(ModConfigSpec.Builder builder, String key, String description,
                               int defaultSpacing, int defaultSeparation) {
        builder.comment(description + " (default spacing " + defaultSpacing + ", separation " + defaultSeparation + ")")
                .push(key);
        ModConfigSpec.IntValue spacing = builder
                .comment("Grid cell size in chunks (Value between 1 and 4096)")
                .defineInRange("spacing", defaultSpacing, 1, 4096);
        ModConfigSpec.IntValue separation = builder
                .comment("Minimum gap in chunks; must be lower than spacing (Value between 0 and 4095)")
                .defineInRange("separation", defaultSeparation, 0, 4095);
        ModConfigSpec.DoubleValue frequency = builder
                .comment("Chance each grid cell places the feature (Value between 0.0 and 1.0)")
                .defineInRange("frequency", 1.0, 0.0, 1.0);
        builder.pop();
        ENTRIES.put(key, new Entry(key, spacing, separation, frequency, defaultSpacing, defaultSeparation));
    }

    /** The entry for a structure set's {@code config_key}, or {@code null} if no such key is defined. */
    public static Entry entry(String key) {
        return ENTRIES.get(key);
    }

    /** All entries, in config-file order. */
    public static Map<String, Entry> entries() {
        return Collections.unmodifiableMap(ENTRIES);
    }
}
