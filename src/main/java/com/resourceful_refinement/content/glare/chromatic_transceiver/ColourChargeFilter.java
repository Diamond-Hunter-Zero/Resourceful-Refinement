package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.resourceful_refinement.content.glare.GlareComparison;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;

/**
 * A RECEIVE-mode filter entry. Compares the network charge of {@code colour} using {@code comparison} against either
 * a fixed number ({@link Kind#MAGNITUDE}, e.g. "White &gt; 5") or the charge of another colour
 * ({@link Kind#COMPARISON}, e.g. "Blue &gt; Red"). Entries are combined by the transceiver's logic gate.
 */
public record ColourChargeFilter(DyeColor colour, GlareComparison comparison, Kind kind, int threshold, DyeColor otherColour) {
    public enum Kind { MAGNITUDE, COMPARISON }

    public static final int MAX_FILTERS = 16;
    public static final int MAX_THRESHOLD = 1_000_000;

    /** New entries: White &ge; 1. */
    public static final ColourChargeFilter DEFAULT =
            new ColourChargeFilter(DyeColor.WHITE, GlareComparison.GREATER_THAN_OR_EQUAL, Kind.MAGNITUDE, 1, DyeColor.WHITE);

    public ColourChargeFilter {
        colour = colour == null ? DyeColor.WHITE : colour;
        comparison = comparison == null ? GlareComparison.GREATER_THAN_OR_EQUAL : comparison;
        kind = kind == null ? Kind.MAGNITUDE : kind;
        threshold = Mth.clamp(threshold, 0, MAX_THRESHOLD);
        otherColour = otherColour == null ? DyeColor.WHITE : otherColour;
    }

    /** @param charges network colour charges, indexed by dye ordinal */
    public boolean matches(int[] charges) {
        int actual = charge(charges, colour);
        int target = kind == Kind.MAGNITUDE ? threshold : charge(charges, otherColour);
        return comparison.test(actual, target);
    }

    private static int charge(int[] charges, DyeColor colour) {
        return colour.ordinal() < charges.length ? charges[colour.ordinal()] : 0;
    }

    public ColourChargeFilter withColour(DyeColor value) { return new ColourChargeFilter(value, comparison, kind, threshold, otherColour); }
    public ColourChargeFilter withComparison(GlareComparison value) { return new ColourChargeFilter(colour, value, kind, threshold, otherColour); }
    public ColourChargeFilter withKind(Kind value) { return new ColourChargeFilter(colour, comparison, value, threshold, otherColour); }
    public ColourChargeFilter withThreshold(int value) { return new ColourChargeFilter(colour, comparison, kind, value, otherColour); }
    public ColourChargeFilter withOtherColour(DyeColor value) { return new ColourChargeFilter(colour, comparison, kind, threshold, value); }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Colour", colour.getName());
        tag.putInt("Comparison", comparison.ordinal());
        tag.putString("Kind", kind.name());
        tag.putInt("Threshold", threshold);
        tag.putString("OtherColour", otherColour.getName());
        return tag;
    }

    public static ColourChargeFilter load(CompoundTag tag) {
        Kind kind;
        try { kind = Kind.valueOf(tag.getString("Kind")); } catch (IllegalArgumentException ignored) { kind = Kind.MAGNITUDE; }
        return new ColourChargeFilter(DyeColor.byName(tag.getString("Colour"), DyeColor.WHITE),
                GlareComparison.byOrdinal(tag.getInt("Comparison")), kind, tag.getInt("Threshold"),
                DyeColor.byName(tag.getString("OtherColour"), DyeColor.WHITE));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeByte(colour.ordinal());
        buf.writeByte(comparison.ordinal());
        buf.writeByte(kind.ordinal());
        buf.writeVarInt(threshold);
        buf.writeByte(otherColour.ordinal());
    }

    public static ColourChargeFilter read(FriendlyByteBuf buf) {
        DyeColor colour = DyeColor.byId(buf.readByte());
        GlareComparison comparison = GlareComparison.byOrdinal(buf.readByte());
        int kindOrdinal = buf.readByte();
        Kind kind = kindOrdinal == 1 ? Kind.COMPARISON : Kind.MAGNITUDE;
        int threshold = buf.readVarInt();
        DyeColor other = DyeColor.byId(buf.readByte());
        return new ColourChargeFilter(colour, comparison, kind, threshold, other);
    }
}
