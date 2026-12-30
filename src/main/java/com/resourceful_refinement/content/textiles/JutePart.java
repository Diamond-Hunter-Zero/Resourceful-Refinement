package com.resourceful_refinement.content.textiles;

import net.minecraft.util.StringRepresentable;

import java.util.Locale;

/** Which section of a Jute plant a block is. */
public enum JutePart implements StringRepresentable {
    /** A young plant, one block tall. */
    SINGLE,
    BOTTOM,
    MIDDLE,
    TOP;

    public static JutePart of(boolean juteBelow, boolean juteAbove) {
        if (juteBelow) return juteAbove ? MIDDLE : TOP;
        return juteAbove ? BOTTOM : SINGLE;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
