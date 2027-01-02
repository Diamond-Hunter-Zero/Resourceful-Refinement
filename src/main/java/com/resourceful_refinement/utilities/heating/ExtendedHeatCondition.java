package com.resourceful_refinement.utilities.heating;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.createmod.catnip.codecs.stream.CatnipStreamCodecBuilders;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import org.jetbrains.annotations.NotNull;


public enum ExtendedHeatCondition implements StringRepresentable {

    CHILLED("chilled", 0xa9e8f5, -500, -750, -3),
    COOLED("cooled", 0x2758c9, -50, -350, -2),
    NONE("none", 16777215, 50, 0, -1),
    PASSIVE("passive", 0x86C43B, 333, 250, 0),
    HEATED("heated", 0xE88000, 666, 500, 1),
    SUPERHEATED("superheated", 0x5C93E8, 1000, 750, 2);

    private final String name;
    private int color;
    private int maxHeatEnergy;
    private int targetHeatEnergy;
    private int blazeHeatLevel;
    public static final Codec<ExtendedHeatCondition> CODEC = StringRepresentable.fromEnum(ExtendedHeatCondition::values);
    public static final StreamCodec<ByteBuf, ExtendedHeatCondition> STREAM_CODEC = CatnipStreamCodecBuilders.ofEnum(ExtendedHeatCondition.class);

    private ExtendedHeatCondition(String name, int color, int maxHeatEnergy, int targetHeatEnergy, int blaseHeatLevel) {
        this.name = name;
        this.color = color;
        this.maxHeatEnergy = maxHeatEnergy;
        this.targetHeatEnergy = targetHeatEnergy;
        this.blazeHeatLevel = blaseHeatLevel;
    }

    @Override
    public @NotNull String getSerializedName() {
        return this.name;
    }

    public String getTranslationKey() {
        return "heat_condition.resourceful_refinement." + this.getSerializedName();
    }

    public int getColor() {
        return this.color;
    }

    public int getMaxHeatEnergy() { return this.maxHeatEnergy; }
    public int getTargetHeatEnergy() { return this.targetHeatEnergy; }
    public int getBlazeHeatLevel() { return this.blazeHeatLevel; }
}
