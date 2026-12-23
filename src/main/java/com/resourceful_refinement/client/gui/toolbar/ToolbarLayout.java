package com.resourceful_refinement.client.gui.toolbar;

/**
 * Where the parts of a toolbar go, in GUI pixels, with the proportions of Create's schematic toolbar. Touches no client
 * classes, so that it can be tested.
 *
 * @param columnsLeft       where the first tool's column starts
 * @param descriptionHeight height of the box that opens below while focused
 * @param lift              how far everything moves up while focused, to make room for the box
 */
public record ToolbarLayout(int left, int top, int width, int columnsLeft, int columnWidth, int descriptionHeight, int lift) {
    public static final int HEIGHT = 30;
    public static final int DESCRIPTION_GAP = 3;
    public static final int TEXT_MARGIN = 5;
    public static final int LINE_HEIGHT = 11;

    private static final int MIN_WIDTH = 220;
    private static final int MIN_COLUMN = 50;
    private static final int SCREEN_MARGIN = 8;
    /** Leaves room for the hotbar, health and the held item's name. */
    private static final int ABOVE_BOTTOM = 75;
    private static final int MIN_LIFT = 10;
    /** While focused, the box may cover the player's health but not the hotbar. */
    private static final int FOCUSED_ABOVE_BOTTOM = 30;

    /** Wide enough for every tool and the longest line of any description, if the screen is. */
    public static int width(int screenWidth, int tools, int widestLabel, int widestLine) {
        int wanted = Math.max(MIN_WIDTH, Math.max(tools * column(widestLabel) + MIN_COLUMN / 2, widestLine + 2 * TEXT_MARGIN));
        return Math.min(wanted, screenWidth - 2 * SCREEN_MARGIN);
    }

    /** @param lines how many lines the longest description takes up at this width */
    public static ToolbarLayout of(int screenWidth, int screenHeight, int width, int tools, int widestLabel, int lines) {
        int column = Math.min(column(widestLabel), width / tools);
        int left = (screenWidth - width) / 2;
        int top = screenHeight - ABOVE_BOTTOM - HEIGHT;
        int descriptionHeight = lines * LINE_HEIGHT + 2 * TEXT_MARGIN - 2;
        int bottom = top + HEIGHT + DESCRIPTION_GAP + descriptionHeight;
        int lift = Math.max(MIN_LIFT, bottom - (screenHeight - FOCUSED_ABOVE_BOTTOM));
        return new ToolbarLayout(left, top, width, left + (width - tools * column) / 2, column, descriptionHeight, lift);
    }

    private static int column(int widestLabel) {
        return Math.max(MIN_COLUMN, widestLabel + 8);
    }

    public int columnCentre(int tool) {
        return columnsLeft + tool * columnWidth + columnWidth / 2;
    }

    public int descriptionTop() {
        return top + HEIGHT + DESCRIPTION_GAP;
    }

    /** The tool selected after scrolling. Scrolling up goes left, and both ends wrap round. */
    public static int cycle(int selected, int tools, int scroll) {
        return Math.floorMod(selected - scroll, tools);
    }
}
