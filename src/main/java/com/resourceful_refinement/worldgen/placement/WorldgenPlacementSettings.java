package com.resourceful_refinement.worldgen.placement;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.WorldgenConfig;
import net.neoforged.fml.event.config.ModConfigEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * The placement values {@link ConfigurableSpreadStructurePlacement} reads during world generation.
 *
 * <p>World generation runs on worker threads and NeoForge hot-reloads config files when they are edited, so the
 * placements never read {@link WorldgenConfig} directly: a mid-session edit would shift the placement grid between
 * one chunk and the next. Instead the values are copied into an immutable snapshot once per server start
 * ({@link #capture()}, after NeoForge has loaded the world's server configs and before any level exists) and dropped
 * when the server stops. Outside a running server the shipped defaults apply.</p>
 */
public final class WorldgenPlacementSettings {

    /** Resolved values for one structure set. */
    public record Values(int spacing, int separation, float frequency) {}

    private static volatile Map<String, Values> active = Map.of();

    private WorldgenPlacementSettings() {}

    /** The values to place {@code key} with: the captured config if a server is running, else the defaults. */
    public static Values get(String key) {
        Values values = active.get(key);
        return values != null ? values : defaults(key);
    }

    /** The shipped (pre-config) values for {@code key}. */
    public static Values defaults(String key) {
        WorldgenConfig.Entry entry = WorldgenConfig.entry(key);
        if (entry == null) {
            throw new IllegalArgumentException("Unknown worldgen placement config key: " + key);
        }
        return new Values(entry.defaultSpacing(), entry.defaultSeparation(), 1.0F);
    }

    /** Snapshots the loaded config. Call once the world's server configs are loaded, before levels are created. */
    public static void capture() {
        if (!WorldgenConfig.SPEC.isLoaded()) {
            ResourcefulRefinementMain.LOGGER.warn("[Worldgen] {} is not loaded; using default placement values",
                    WorldgenConfig.FILE_NAME);
            active = Map.of();
            return;
        }
        Map<String, Values> snapshot = new HashMap<>();
        for (WorldgenConfig.Entry entry : WorldgenConfig.entries().values()) {
            snapshot.put(entry.key(), resolve(entry));
        }
        active = Map.copyOf(snapshot);
    }

    /** Drops the snapshot when the server stops, so the next world captures its own config. */
    public static void clear() {
        active = Map.of();
    }

    /** Logs that a config edit made while a world is running only applies on the next load. */
    public static void onConfigReloading(ModConfigEvent.Reloading event) {
        if (event.getConfig().getSpec() == WorldgenConfig.SPEC) {
            ResourcefulRefinementMain.LOGGER.info("[Worldgen] {} changed; new placement values apply the next time "
                    + "the world is loaded", WorldgenConfig.FILE_NAME);
        }
    }

    private static Values resolve(WorldgenConfig.Entry entry) {
        int spacing = entry.spacing().getAsInt();
        int separation = entry.separation().getAsInt();
        if (separation >= spacing) {
            // random_spread needs spacing > separation; the config can't validate across two values, so clamp here.
            int clamped = spacing - 1;
            ResourcefulRefinementMain.LOGGER.warn("[Worldgen] {}: separation {} must be lower than spacing {}; "
                    + "using separation {}", entry.key(), separation, spacing, clamped);
            separation = clamped;
        }
        float frequency = (float) entry.frequency().getAsDouble();
        if (spacing != entry.defaultSpacing() || separation != entry.defaultSeparation() || frequency != 1.0F) {
            ResourcefulRefinementMain.LOGGER.info("[Worldgen] {}: spacing {}, separation {}, frequency {}",
                    entry.key(), spacing, separation, frequency);
        }
        return new Values(spacing, separation, frequency);
    }
}
