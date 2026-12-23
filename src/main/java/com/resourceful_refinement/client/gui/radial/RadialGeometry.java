package com.resourceful_refinement.client.gui.radial;

/**
 * The arithmetic that keeps menus crisp. A <em>texel</em> is one pixel of the artwork, and always covers a whole number
 * of screen pixels.
 */
public final class RadialGeometry {
    /** Usual share of the window's shorter side taken up by a large menu. */
    private static final double WINDOW_SHARE = 0.75;

    private RadialGeometry() {}

    /**
     * Screen pixels per texel, for menus of every size, so that a small menu looks smaller than a large one. In small
     * windows a large menu may take up more than its usual share, since text is hard to read at 1 pixel per texel.
     */
    public static int pixelsPerTexel(int windowWidth, int windowHeight) {
        double fit = Math.min(windowWidth, windowHeight) / (double) RadialSize.LARGE.canvas();
        return (int) Math.max(1, Math.max(Math.floor(fit * WINDOW_SHARE), Math.min(2, Math.floor(fit))));
    }

    /** Rounds a distance in texels so that it is a whole number of screen pixels. */
    public static float snap(double texels, float pixelsPerTexel) {
        return Math.round(texels * pixelsPerTexel) / pixelsPerTexel;
    }

    /** Clockwise from straight up, from 0 up to but not including 360. Screen Y runs downwards. */
    public static double angleOf(double x, double y) {
        double angle = Math.toDegrees(Math.atan2(x, -y));
        return angle < 0 ? angle + 360 : angle;
    }

    /** The smallest turn between two angles, from 0 to 180. */
    public static double angleBetween(double a, double b) {
        double difference = Math.abs(a - b) % 360;
        return Math.min(difference, 360 - difference);
    }

    public static double xAt(double angle, double radius) {
        return Math.sin(Math.toRadians(angle)) * radius;
    }

    public static double yAt(double angle, double radius) {
        return -Math.cos(Math.toRadians(angle)) * radius;
    }
}
