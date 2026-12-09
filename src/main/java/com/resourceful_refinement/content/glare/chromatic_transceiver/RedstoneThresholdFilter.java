package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.resourceful_refinement.content.glare.GlareComparison;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * A SEND-mode filter: while the transceiver's redstone input satisfies {@code input <comparison> power}, the
 * transceiver contributes one unit of {@code colour} charge to its GLARE network.
 */
public record RedstoneThresholdFilter(int power, GlareComparison comparison, DyeColor colour) {
    public static final int MAX_POWER = 15;
    /** Upper bound on filters per transceiver (also the network payload limit). */
    public static final int MAX_FILTERS = 16;

    /** New rows default to "full power" in white, matching only a full-strength signal. */
    public static final RedstoneThresholdFilter DEFAULT =
            new RedstoneThresholdFilter(MAX_POWER, GlareComparison.GREATER_THAN_OR_EQUAL, DyeColor.WHITE);

    /** Order the GUI's comparison button cycles through. */
    public static final GlareComparison[] COMPARISON_ORDER = {
            GlareComparison.GREATER_THAN, GlareComparison.GREATER_THAN_OR_EQUAL, GlareComparison.EQUAL,
            GlareComparison.NOT_EQUAL, GlareComparison.LESS_THAN, GlareComparison.LESS_THAN_OR_EQUAL};

    public RedstoneThresholdFilter {
        power = Mth.clamp(power, 0, MAX_POWER);
        comparison = comparison == null ? GlareComparison.GREATER_THAN_OR_EQUAL : comparison;
        colour = colour == null ? DyeColor.WHITE : colour;
    }

    public boolean matches(int inputPower) {
        return comparison.test(inputPower, power);
    }

    public RedstoneThresholdFilter withPower(int power) { return new RedstoneThresholdFilter(power, comparison, colour); }
    public RedstoneThresholdFilter withComparison(GlareComparison comparison) { return new RedstoneThresholdFilter(power, comparison, colour); }
    public RedstoneThresholdFilter withColour(DyeColor colour) { return new RedstoneThresholdFilter(power, comparison, colour); }

    public static GlareComparison nextComparison(GlareComparison current, boolean backwards) {
        int index = 0;
        for (int i = 0; i < COMPARISON_ORDER.length; i++) if (COMPARISON_ORDER[i] == current) index = i;
        int step = backwards ? COMPARISON_ORDER.length - 1 : 1;
        return COMPARISON_ORDER[(index + step) % COMPARISON_ORDER.length];
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Power", power);
        tag.putInt("Comparison", comparison.ordinal());
        tag.putString("Colour", colour.getName());
        return tag;
    }

    public static RedstoneThresholdFilter load(CompoundTag tag) {
        return new RedstoneThresholdFilter(tag.getInt("Power"), GlareComparison.byOrdinal(tag.getInt("Comparison")),
                DyeColor.byName(tag.getString("Colour"), DyeColor.WHITE));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(power);
        buf.writeByte(comparison.ordinal());
        buf.writeByte(colour.ordinal());
    }

    public static RedstoneThresholdFilter read(FriendlyByteBuf buf) {
        int power = buf.readByte();
        GlareComparison comparison = GlareComparison.byOrdinal(buf.readByte());
        DyeColor colour = DyeColor.byId(buf.readByte());
        return new RedstoneThresholdFilter(power, comparison, colour);
    }
}
