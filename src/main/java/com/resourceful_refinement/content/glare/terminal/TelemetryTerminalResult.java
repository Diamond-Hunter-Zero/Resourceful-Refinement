package com.resourceful_refinement.content.glare.terminal;

import org.jetbrains.annotations.Nullable;

/**
 * Outcome of the terminal's last send attempt. Each failure names the specific blocker, so the GUI can tell the
 * player what to fix rather than a generic "incomplete" message. Checked in {@link #ordinal()}-independent order by
 * {@code TelemetryTerminalBlockEntity#send}: network, power, local address, target, message, then delivery.
 */
public enum TelemetryTerminalResult {
    NONE(null),
    MESSAGE_SENT(null),
    ADDRESS_NOT_FOUND("address_not_found"),
    /** Legacy catch-all, kept so older saves still load; new sends report one of the specific failures below. */
    INVALID_CONFIGURATION("incomplete"),
    NO_NETWORK("error.no_network"),
    NO_LUX("error.no_lux"),
    NO_LOCAL_ADDRESS("error.no_local_address"),
    NO_TARGET_ADDRESS("error.no_target_address"),
    EMPTY_MESSAGE("error.empty_message");

    @Nullable private final String errorKey;

    TelemetryTerminalResult(@Nullable String errorKey) {
        this.errorKey = errorKey;
    }

    public boolean isError() {
        return errorKey != null;
    }

    /** Lang key for this failure's message, or null when this result is not a failure. */
    @Nullable
    public String errorTranslationKey() {
        return errorKey == null ? null : "gui.resourceful_refinement.telemetry_terminal." + errorKey;
    }
}
