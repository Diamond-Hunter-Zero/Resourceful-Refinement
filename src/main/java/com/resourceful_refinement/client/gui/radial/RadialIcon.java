package com.resourceful_refinement.client.gui.radial;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Drawn centred on the origin, in texels. */
@FunctionalInterface
public interface RadialIcon {
    /** @param size the side of the square the icon should fill, see {@link RadialSize#iconSize()} */
    void draw(GuiGraphics graphics, int size);

    /**
     * A square texture, enlarged by the largest whole number that fits.
     *
     * @param texture     full path, such as {@code textures/gui/radial/icon.png}
     * @param textureSize side of the texture in texels. Use an even number, so that its middle isn't inside a texel
     */
    static RadialIcon sprite(ResourceLocation texture, int textureSize) {
        return (graphics, size) -> {
            int side = textureSize * Math.max(1, size / textureSize);
            graphics.blit(texture, -side / 2, -side / 2, side, side, 0, 0, textureSize, textureSize, textureSize, textureSize);
        };
    }

    /** An arrowhead pointing left or right. */
    static RadialIcon arrow(boolean right, int colour) {
        return (graphics, size) -> {
            int half = size / 4, thickness = Math.max(2, size / 6);
            for (int row = -half; row < half; row++) {
                // Rows mirror about the middle, so that the point is two texels tall
                int fromPoint = row < 0 ? -row - 1 : row;
                int tip = (half + thickness) / 2 - fromPoint;
                int left = right ? tip - thickness : -tip;
                graphics.fill(left + 1, row + 1, left + thickness + 1, row + 2, 0xFF141414);
                graphics.fill(left, row, left + thickness, row + 1, 0xFF000000 | colour);
            }
        };
    }

    static RadialIcon item(ItemStack stack) {
        return (graphics, size) -> {
            float scale = size / 16f;
            graphics.pose().pushPose();
            graphics.pose().scale(scale, scale, scale);
            graphics.renderItem(stack, -8, -8);
            graphics.pose().popPose();
        };
    }
}
