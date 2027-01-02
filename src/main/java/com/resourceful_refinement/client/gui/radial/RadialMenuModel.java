package com.resourceful_refinement.client.gui.radial;

import java.util.function.IntFunction;

/** Works out which segment is highlighted and what releasing or clicking does. Knows nothing about drawing. */
public final class RadialMenuModel {
    public static final int NONE = -1;
    /** A held menu released sooner than this, without the cursor leaving the centre, stays open. */
    public static final long TAP_MILLIS = 200;
    /** How far past a boundary the cursor must go before the highlight moves, so it doesn't flicker along the edge. */
    static final double HYSTERESIS_DEGREES = 4;
    /** How far the cursor must move to take the highlight back after scrolling. */
    static final double RECLAIM_DISTANCE = 3;

    public enum Slot { EMPTY, DISABLED, ENABLED }

    public enum Outcome {
        CHOOSE,
        CANCEL,
        /** The highlighted entry is disabled. */
        REFUSE,
        /** The button was only tapped. The menu stays open and is clicked instead. */
        STAY_OPEN
    }

    private final RadialLayout layout;
    private final IntFunction<Slot> slots;
    private final double deadZone;
    private final double outerLimit;

    private double cursorX, cursorY;
    private int segment = NONE;
    private int highlighted = NONE;
    private boolean leftCentre;
    /** Where the cursor was when the highlight was last moved by scrolling. */
    private double scrolledAtX, scrolledAtY;
    private boolean scrolled;

    /** @param outerLimit nothing is highlighted beyond this. Use infinity if the menu has the screen to itself */
    public RadialMenuModel(RadialLayout layout, IntFunction<Slot> slots, double deadZone, double outerLimit) {
        this.layout = layout;
        this.slots = slots;
        this.deadZone = deadZone;
        this.outerLimit = outerLimit;
    }

    public int highlighted() {
        return highlighted;
    }

    /** The direction to point the hub in. Only meaningful while something is highlighted. */
    public double pointerAngle() {
        return scrolled ? layout.centreAngle(highlighted) : RadialGeometry.angleOf(cursorX, cursorY);
    }

    /** Moves the cursor to a position relative to the menu's centre, in texels. */
    public void moveCursor(double x, double y) {
        cursorX = x;
        cursorY = y;
        if (scrolled && Math.hypot(x - scrolledAtX, y - scrolledAtY) <= RECLAIM_DISTANCE) return;
        scrolled = false;

        double distance = Math.hypot(x, y);
        if (distance > deadZone) leftCentre = true;
        if (distance <= deadZone || distance > outerLimit) {
            segment = NONE;
        } else {
            double angle = RadialGeometry.angleOf(x, y);
            boolean stay = segment != NONE
                    && RadialGeometry.angleBetween(angle, layout.centreAngle(segment)) <= layout.step() / 2 + HYSTERESIS_DEGREES;
            if (!stay) segment = layout.segmentAt(angle);
        }
        highlighted = segment == NONE || slots.apply(segment) == Slot.EMPTY ? NONE : segment;
    }

    /** Moves the highlight clockwise, or anticlockwise if negative, skipping empty segments. */
    public void scroll(int steps) {
        int direction = Integer.signum(steps);
        for (int i = 0; i < Math.abs(steps); i++) {
            int next = highlighted == NONE ? (direction > 0 ? -1 : 0) : highlighted;
            for (int tries = 0; tries < layout.count(); tries++) {
                next = Math.floorMod(next + direction, layout.count());
                if (slots.apply(next) != Slot.EMPTY) {
                    highlight(next);
                    break;
                }
            }
        }
    }

    /** Highlights a segment directly, such as from a number key. Returns whether there is anything there. */
    public boolean highlight(int target) {
        if (target < 0 || target >= layout.count() || slots.apply(target) == Slot.EMPTY) return false;
        highlighted = segment = target;
        scrolled = true;
        scrolledAtX = cursorX;
        scrolledAtY = cursorY;
        return true;
    }

    /** What letting go of the button that opened the menu does. */
    public Outcome release(long millisHeld) {
        if (highlighted == NONE && !leftCentre && millisHeld < TAP_MILLIS) return Outcome.STAY_OPEN;
        return click();
    }

    /** What clicking, or pressing a highlighted entry's number key, does. */
    public Outcome click() {
        if (highlighted == NONE) return Outcome.CANCEL;
        return slots.apply(highlighted) == Slot.ENABLED ? Outcome.CHOOSE : Outcome.REFUSE;
    }
}
