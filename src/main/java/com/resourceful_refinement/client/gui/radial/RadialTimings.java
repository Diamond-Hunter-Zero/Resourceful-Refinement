package com.resourceful_refinement.client.gui.radial;

/** Animation lengths in milliseconds. */
public record RadialTimings(double open, double icon, double hover, double confirm, double cancel) {
    public static final RadialTimings DEFAULT = new RadialTimings(180, 80, 90, 140, 100);
}
