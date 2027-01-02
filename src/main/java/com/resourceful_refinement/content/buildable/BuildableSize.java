package com.resourceful_refinement.content.buildable;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * How many times a buildable's repeated sections repeat along each axis. This is not a block count.
 * Axes that can't be resized are always 1.
 */
public record BuildableSize(int width, int height, int depth) {
    public static final BuildableSize ONE = new BuildableSize(1, 1, 1);

    public static final Codec<BuildableSize> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.optionalFieldOf("width", 1).forGetter(BuildableSize::width),
            Codec.INT.optionalFieldOf("height", 1).forGetter(BuildableSize::height),
            Codec.INT.optionalFieldOf("depth", 1).forGetter(BuildableSize::depth)
    ).apply(instance, BuildableSize::new));

    public static final StreamCodec<ByteBuf, BuildableSize> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, BuildableSize::width,
            ByteBufCodecs.VAR_INT, BuildableSize::height,
            ByteBufCodecs.VAR_INT, BuildableSize::depth,
            BuildableSize::new);

    public int get(BuildAxis axis) {
        return switch (axis) {
            case WIDTH -> width;
            case HEIGHT -> height;
            case DEPTH -> depth;
        };
    }

    public BuildableSize with(BuildAxis axis, int value) {
        return switch (axis) {
            case WIDTH -> new BuildableSize(value, height, depth);
            case HEIGHT -> new BuildableSize(width, value, depth);
            case DEPTH -> new BuildableSize(width, height, value);
        };
    }
}
