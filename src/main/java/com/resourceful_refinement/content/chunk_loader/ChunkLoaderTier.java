package com.resourceful_refinement.content.chunk_loader;

import com.mojang.serialization.Codec;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;

/** The two chunk loader variants: they share a block entity and model and differ in upkeep, area and texture. */
public enum ChunkLoaderTier implements StringRepresentable {
    /** Burns carborax fuel taken in through its local-top fluid port. */
    BASIC("basic", 1),
    /** Draws Lux from a GLARE network through a Lux Socket on its local-top face. */
    ADVANCED("advanced", 2);

    public static final Codec<ChunkLoaderTier> CODEC = StringRepresentable.fromEnum(ChunkLoaderTier::values);

    private final String name;
    private final int defaultRadius;
    private final ResourceLocation texture;

    ChunkLoaderTier(String name, int defaultRadius) {
        this.name = name;
        this.defaultRadius = defaultRadius;
        this.texture = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID,
                "textures/block/chunk_loader/" + name + "_chunk_loader.png");
    }

    /** Chunk radius this tier keeps loaded around itself: radius r covers a (2r+1)x(2r+1) chunk square. */
    public int radius() {
        if (!ServerConfig.SPEC.isLoaded()) return defaultRadius;
        return (this == BASIC ? ServerConfig.BASIC_CHUNK_LOADER_RADIUS : ServerConfig.ADVANCED_CHUNK_LOADER_RADIUS).get();
    }

    /** Side length, in chunks, of the square this tier loads. */
    public int areaWidth() {
        return radius() * 2 + 1;
    }

    public ResourceLocation texture() {
        return texture;
    }

    public boolean usesFuel() {
        return this == BASIC;
    }

    public boolean usesLux() {
        return this == ADVANCED;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
