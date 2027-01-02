package com.resourceful_refinement.content.buildable.client;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.math.Axis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildableSize;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** A finished machine drawn small enough for a menu, seen from a corner. */
public final class MachineMiniature {
    private MachineMiniature() {}

    /** Draws a machine around the origin, as large as fits in a square. Does nothing for a buildable without a {@link BuildableVisual}. */
    public static void draw(GuiGraphics graphics, BuildableDefinition definition, BuildableSize size, float side) {
        BuildableVisual visual = BuildableVisuals.get(definition);
        if (visual == null) return;
        AABB bounds = new BuildablePlacement(definition, size, Direction.NORTH, BlockPos.ZERO).bounds();
        // Seen from a corner, a structure takes up more room than its longest side
        double extent = Math.max(bounds.getYsize() * 1.15, Math.hypot(bounds.getXsize(), bounds.getZsize()));
        float scale = (float) (side / extent);
        graphics.flush();
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 100);
        graphics.pose().scale(scale, -scale, scale);
        graphics.pose().mulPose(Axis.XP.rotationDegrees(25));
        graphics.pose().mulPose(Axis.YP.rotationDegrees(225));
        graphics.pose().translate(-bounds.getCenter().x, -bounds.getCenter().y, -bounds.getCenter().z);
        Lighting.setupFor3DItems();
        visual.draw(graphics.pose(), size, Direction.NORTH, texture -> graphics.bufferSource().getBuffer(RenderType.entityCutout(texture)), LightTexture.FULL_BRIGHT);
        graphics.flush();
        graphics.pose().popPose();
    }
}
