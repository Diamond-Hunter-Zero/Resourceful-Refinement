package com.resourceful_refinement.client.gui.radial;

/** Each size has its own artwork. All measurements are in texels. */
public enum RadialSize {
    /** The hub holds a cog instead of text. */
    SMALL("small", 104, 20, 44, 32, 16, 0, 0),
    MEDIUM("medium", 152, 36, 70, 56, 16, 42, 48),
    LARGE("large", 224, 56, 104, 84, 32, 62, 76);

    private final String id;
    private final int canvas;
    private final int innerRadius;
    private final int outerRadius;
    private final int iconRadius;
    private final int iconSize;
    private final int numberRadius;
    private final int hubTextWidth;

    RadialSize(String id, int canvas, int innerRadius, int outerRadius, int iconRadius, int iconSize, int numberRadius, int hubTextWidth) {
        this.id = id;
        this.canvas = canvas;
        this.innerRadius = innerRadius;
        this.outerRadius = outerRadius;
        this.iconRadius = iconRadius;
        this.iconSize = iconSize;
        this.numberRadius = numberRadius;
        this.hubTextWidth = hubTextWidth;
    }

    /** Prefix of this size's texture files. */
    public String id() {
        return id;
    }

    /** Side of the square that every piece of artwork is drawn on, with the menu's centre in the middle. */
    public int canvas() {
        return canvas;
    }

    public int innerRadius() {
        return innerRadius;
    }

    public int outerRadius() {
        return outerRadius;
    }

    public int iconSize() {
        return iconSize;
    }

    /** Distance from the centre to the middle of each icon. */
    public int iconRadius() {
        return iconRadius;
    }

    /** Distance from the centre to the middle of each entry's number, or 0 if there is no room for numbers. */
    public int numberRadius() {
        return numberRadius;
    }

    /** Nothing is highlighted while the cursor is closer to the centre than this. */
    public int deadZone() {
        return innerRadius * 2 / 5;
    }

    /** Widest line of text that fits in the hub, or 0 if the hub has no text. */
    public int hubTextWidth() {
        return hubTextWidth;
    }
}
