package com.resourceful_refinement.content.glare.remote;

import net.minecraft.util.StringRepresentable;

public enum TransporterMode implements StringRepresentable {
    AUTO("auto", RemoteEntanglementMode.TRANSPORTER_AUTO, "AUTO"),
    SEND_ONLY("send_only", RemoteEntanglementMode.TRANSPORTER_SEND_ONLY, "SEND"),
    RECEIVE_ONLY("receive_only", RemoteEntanglementMode.TRANSPORTER_RECEIVE_ONLY, "RECEIVE");

    private final String serializedName;
    private final String displayName;
    private final RemoteEntanglementMode remoteMode;

    TransporterMode(String serializedName, RemoteEntanglementMode remoteMode, String displayName) {
        this.serializedName = serializedName;
        this.remoteMode = remoteMode;
        this.displayName = displayName;
    }

    @Override public String getSerializedName() { return serializedName; }
    public RemoteEntanglementMode remoteMode() { return remoteMode; }
    public String getDisplayName() {return displayName; }

    public TransporterMode next() {
        TransporterMode[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
