package com.resourceful_refinement.content.glare.chromatic_transceiver;

import net.minecraft.util.StringRepresentable;

/**
 * RECEIVE reads the network's colour charges and emits redstone through its filters; SEND reads redstone and
 * contributes colour charge to the network through its redstone threshold filters.
 */
public enum ChromaticTransceiverMode implements StringRepresentable {
    RECEIVE("receive"),
    SEND("send");

    private final String name;

    ChromaticTransceiverMode(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    public static ChromaticTransceiverMode byOrdinal(int ordinal) {
        ChromaticTransceiverMode[] values = values();
        return ordinal >= 0 && ordinal < values.length ? values[ordinal] : RECEIVE;
    }
}
