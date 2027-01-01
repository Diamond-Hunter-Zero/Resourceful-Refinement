package com.resourceful_refinement.client.gui.radial;

import java.util.Map;

/**
 * How a theme's artwork makes up a menu of one size. All measurements are in texels.
 *
 * @param files        prefix of the texture files
 * @param canvas       side of the square that wedges and the hub are drawn on, with the menu's centre in the middle
 * @param iconRadius   distance from the centre to the middle of each icon
 * @param iconSize     side of the square that flat icons fill. Use a multiple of 16, so that their pixels stay even
 * @param modelSize    the same for blocks and other 3D models, which can be any size
 * @param numberRadius distance from the centre to the middle of each entry's number, or 0 if there is no room for numbers
 * @param hubTextWidth widest line of text that fits in the hub, or 0 if the hub has no text
 * @param pointerIsCog whether the pointer is a cog that turns, instead of an arrow
 */
public record RadialArt(String files, int canvas, int innerRadius, int outerRadius, int iconRadius, int iconSize, int modelSize, int numberRadius, int hubTextWidth,
                        Mark cross, Mark pointer, Mark submenu, boolean pointerIsCog) {
    /** Canvas of a large menu in every theme. The scale of all menus is based on it. */
    public static final int LARGE_CANVAS = 224;

    /**
     * Something drawn over the wedges or hub.
     *
     * @param canvas side of the square it is drawn on
     * @param shift  how much further out it goes than where it is on its canvas
     */
    public record Mark(int canvas, int shift) {}

    /** Every size has its own files, drawn at one pixel per texel. */
    public static final Map<RadialSize, RadialArt> DRAWN_PER_SIZE = Map.of(
            RadialSize.SMALL, drawn("small", 104, 20, 44, 32, 16, 16, 0, 0),
            RadialSize.MEDIUM, drawn("medium", 152, 36, 70, 56, 16, 16, 42, 48),
            RadialSize.LARGE, drawn("large", LARGE_CANVAS, 56, 104, 84, 32, 26, 62, 76));

    /** One set of coarse files, drawn for large menus, whose pixels cover fewer texels in smaller menus. */
    public static final Map<RadialSize, RadialArt> SCALED_FROM_LARGE = Map.of(
            RadialSize.SMALL, scaled(2, 1, 40, 16, 16, 0, 0),
            RadialSize.MEDIUM, scaled(3, 1, 63, 16, 16, 47, 58),
            RadialSize.LARGE, scaled(4, 2, 84, 32, 26, 62, 76));

    private static RadialArt drawn(String files, int canvas, int innerRadius, int outerRadius, int iconRadius, int iconSize, int modelSize, int numberRadius, int hubTextWidth) {
        Mark mark = new Mark(canvas, 0);
        return new RadialArt(files, canvas, innerRadius, outerRadius, iconRadius, iconSize, modelSize, numberRadius, hubTextWidth, mark, mark, mark, files.equals("small"));
    }

    /**
     * The cross and pointer are drawn more finely than the wedges, so they have a scale of their own to stay whole.
     *
     * @param scale     texels covered by each pixel of the wedges and hub
     * @param markScale the same for the cross and pointer
     */
    private static RadialArt scaled(int scale, int markScale, int iconRadius, int iconSize, int modelSize, int numberRadius, int hubTextWidth) {
        // In pixels: the wedge canvas is 56, wedges reach from 14 to 26, and the inside of the hub's ring is 12.
        // The pointer's canvas is 112, with its tip at 24. The submenu mark is always drawn at one texel per pixel.
        return new RadialArt("large", 56 * scale, 14 * scale, 26 * scale, iconRadius, iconSize, modelSize, numberRadius, hubTextWidth,
                new Mark(56 * markScale, 0), new Mark(112 * markScale, 12 * scale - 24 * markScale), new Mark(LARGE_CANVAS, 26 * scale - 104), false);
    }

    /** Nothing is highlighted while the cursor is closer to the centre than this. */
    public int deadZone() {
        return innerRadius * 2 / 5;
    }
}
