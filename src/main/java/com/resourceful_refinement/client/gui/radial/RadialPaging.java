package com.resourceful_refinement.client.gui.radial;

/**
 * Splits a menu with too many entries for one wheel into pages. Each page is an eight-segment wheel that keeps its left
 * and right segments for turning the page. Knows nothing about drawing.
 */
public final class RadialPaging {
    /** What a segment holds when it isn't one of the menu's entries. */
    public static final int EMPTY = -1, PREVIOUS = -2, NEXT = -3;
    /** How long the cursor must rest on a page segment to turn the page while the menu is held, first and then again. */
    public static final long TURN_MILLIS = 400, REPEAT_MILLIS = 900;

    private static final int RIGHT = 2, LEFT = 6;
    /** The other segments, clockwise from the top. */
    private static final int[] ENTRY_SEGMENTS = {0, 1, 3, 4, 5, 7};
    public static final int PER_PAGE = ENTRY_SEGMENTS.length;

    private RadialPaging() {}

    public static int pages(int entries) {
        return entries <= RadialLayout.EIGHT.count() ? 1 : (entries + PER_PAGE - 1) / PER_PAGE;
    }

    /** The index of the entry in a segment, or one of the constants above. */
    public static int contentAt(int entries, int page, int segment) {
        if (pages(entries) == 1) return segment < entries ? segment : EMPTY;
        if (segment == LEFT) return PREVIOUS;
        if (segment == RIGHT) return NEXT;
        for (int i = 0; i < PER_PAGE; i++) {
            int entry = page * PER_PAGE + i;
            if (ENTRY_SEGMENTS[i] == segment) return entry < entries ? entry : EMPTY;
        }
        return EMPTY;
    }

    /** The page reached through {@link #PREVIOUS} or {@link #NEXT}. The last page leads back to the first. */
    public static int turn(int entries, int page, int content) {
        return Math.floorMod(page + (content == NEXT ? 1 : -1), pages(entries));
    }
}
