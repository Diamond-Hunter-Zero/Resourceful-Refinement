package com.resourceful_refinement.content.buildable.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.content.buildable.BuildableSize;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Draws a finished machine that doesn't exist in the world, for previews and icons. */
@FunctionalInterface
public interface BuildableVisual {
    /** Gives out somewhere to draw with a texture. Block models use the block atlas. Only the latest one is valid. */
    @FunctionalInterface
    interface Buffers {
        VertexConsumer get(ResourceLocation texture);
    }

    /** The origin is the lower north-west corner of the controller's block, as for a block entity renderer. */
    void draw(PoseStack pose, BuildableSize size, Direction front, Buffers buffers, int light);
}
