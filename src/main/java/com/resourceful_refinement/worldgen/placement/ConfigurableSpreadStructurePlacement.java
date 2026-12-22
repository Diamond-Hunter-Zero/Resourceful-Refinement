package com.resourceful_refinement.worldgen.placement;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.config.WorldgenConfig;
import com.resourceful_refinement.registry.ModStructurePlacementTypes;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/**
 * {@code resourceful_refinement:configurable_spread}: a {@code minecraft:random_spread} placement whose spacing,
 * separation and frequency come from {@link WorldgenConfig} (via {@link WorldgenPlacementSettings}) instead of the
 * structure-set JSON. Salt, spread type, locate offset, frequency reduction method and exclusion zone stay in JSON.
 *
 * <p>It subclasses {@link RandomSpreadStructurePlacement} on purpose: vanilla {@code /locate} and the Resource
 * Resonator both special-case {@code instanceof RandomSpreadStructurePlacement}, and both read the grid through
 * {@link #spacing()} and {@link #getPotentialStructureChunk}, which this class overrides. The maths is vanilla's,
 * so with the default values every structure lands exactly where the old {@code random_spread} sets put it.</p>
 *
 * <pre>{@code
 * "placement": {
 *   "type": "resourceful_refinement:configurable_spread",
 *   "config_key": "ore_geyser",
 *   "spread_type": "linear",
 *   "salt": 482019472
 * }
 * }</pre>
 */
public final class ConfigurableSpreadStructurePlacement extends RandomSpreadStructurePlacement {

    private static final Codec<String> CONFIG_KEY_CODEC = Codec.STRING.validate(key -> WorldgenConfig.entry(key) != null
            ? DataResult.success(key)
            : DataResult.error(() -> "Unknown worldgen placement config_key '" + key + "'; expected one of "
                    + WorldgenConfig.entries().keySet()));

    public static final MapCodec<ConfigurableSpreadStructurePlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Vec3i.offsetCodec(16).optionalFieldOf("locate_offset", Vec3i.ZERO)
                    .forGetter(ConfigurableSpreadStructurePlacement::locateOffset),
            StructurePlacement.FrequencyReductionMethod.CODEC
                    .optionalFieldOf("frequency_reduction_method", StructurePlacement.FrequencyReductionMethod.DEFAULT)
                    .forGetter(ConfigurableSpreadStructurePlacement::frequencyReductionMethod),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(ConfigurableSpreadStructurePlacement::salt),
            StructurePlacement.ExclusionZone.CODEC.optionalFieldOf("exclusion_zone")
                    .forGetter(ConfigurableSpreadStructurePlacement::exclusionZone),
            RandomSpreadType.CODEC.optionalFieldOf("spread_type", RandomSpreadType.LINEAR)
                    .forGetter(RandomSpreadStructurePlacement::spreadType),
            CONFIG_KEY_CODEC.fieldOf("config_key").forGetter(ConfigurableSpreadStructurePlacement::configKey)
    ).apply(instance, ConfigurableSpreadStructurePlacement::new));

    private final String configKey;

    public ConfigurableSpreadStructurePlacement(Vec3i locateOffset, FrequencyReductionMethod frequencyReductionMethod,
                                                int salt, Optional<ExclusionZone> exclusionZone,
                                                RandomSpreadType spreadType, String configKey) {
        // The superclass's own spacing/separation/frequency fields are never read (every reader is overridden
        // below); they are seeded with the defaults so the object is valid on its own.
        super(locateOffset, frequencyReductionMethod, 1.0F, salt, exclusionZone,
                WorldgenPlacementSettings.defaults(configKey).spacing(),
                WorldgenPlacementSettings.defaults(configKey).separation(),
                spreadType);
        this.configKey = configKey;
    }

    /** The {@link WorldgenConfig} entry this placement reads. */
    public String configKey() {
        return configKey;
    }

    private WorldgenPlacementSettings.Values values() {
        return WorldgenPlacementSettings.get(configKey);
    }

    @Override
    public int spacing() {
        return values().spacing();
    }

    @Override
    public int separation() {
        return values().separation();
    }

    @Override
    protected float frequency() {
        return values().frequency();
    }

    /** Vanilla's {@link RandomSpreadStructurePlacement#getPotentialStructureChunk}, reading the configured grid. */
    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int regionX, int regionZ) {
        WorldgenPlacementSettings.Values values = values();
        int spacing = values.spacing();
        int cellX = Math.floorDiv(regionX, spacing);
        int cellZ = Math.floorDiv(regionZ, spacing);
        WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0L));
        random.setLargeFeatureWithSalt(seed, cellX, cellZ, salt());
        int range = spacing - values.separation();
        int offsetX = spreadType().evaluate(random, range);
        int offsetZ = spreadType().evaluate(random, range);
        return new ChunkPos(cellX * spacing + offsetX, cellZ * spacing + offsetZ);
    }

    /** Vanilla's frequency gate, reading the configured frequency (1.0 skips it, exactly as vanilla does). */
    @Override
    public boolean applyAdditionalChunkRestrictions(int regionX, int regionZ, long levelSeed) {
        float frequency = values().frequency();
        return !(frequency < 1.0F)
                || frequencyReductionMethod().shouldGenerate(levelSeed, salt(), regionX, regionZ, frequency);
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModStructurePlacementTypes.CONFIGURABLE_SPREAD.get();
    }
}
