package com.resourceful_refinement.client.gui.radial;

/** How many segments a menu has and where they sit. Angles are in degrees, clockwise from straight up. */
public enum RadialLayout {
    /** Left, then right. */
    TWO(2, 270),
    /** Up, right, down, left. */
    FOUR(4, 0),
    /** Every 45 degrees, starting at up. */
    EIGHT(8, 0);

    private final int count;
    private final double firstAngle;

    RadialLayout(int count, double firstAngle) {
        this.count = count;
        this.firstAngle = firstAngle;
    }

    /** The smallest layout with room for this many entries. */
    public static RadialLayout fitting(int entries) {
        for (RadialLayout layout : values()) {
            if (entries <= layout.count) return layout;
        }
        throw new IllegalArgumentException("A radial menu can't hold " + entries + " entries");
    }

    public int count() {
        return count;
    }

    /** The angle covered by one segment. */
    public double step() {
        return 360.0 / count;
    }

    /** The angle at the middle of a segment, from 0 up to but not including 360. */
    public double centreAngle(int segment) {
        return (firstAngle + segment * step()) % 360;
    }

    public int segmentAt(double angle) {
        return Math.floorMod(Math.round((angle - firstAngle) / step()), count);
    }
}
