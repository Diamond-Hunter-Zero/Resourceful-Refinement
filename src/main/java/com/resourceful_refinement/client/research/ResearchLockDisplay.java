package com.resourceful_refinement.client.research;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.resourceful_refinement.content.gui.CommonSqrButtonTextures;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

import java.util.List;

/** Everywhere that a lock is drawn because of research: in crafting grids, in JEI, in menus and floating above machines. */
public final class ResearchLockDisplay {
    private static final int ICON_COLOUR = 0xFFFF8B38;
    private static final int TEXT_COLOUR = 0xFFE8D8B8;
    private static final int LABEL_HEIGHT = 18;
    private static final double WORLD_RANGE = 32;

    private ResearchLockDisplay() {}

    public static void drawIcon(GuiGraphics graphics, int x, int y, int size) {
        drawIcon(graphics, x, y, size, ICON_COLOUR);
    }

    public static void drawIcon(GuiGraphics graphics, int x, int y, int size, int colour) {
        graphics.setColor((colour >> 16 & 255) / 255F, (colour >> 8 & 255) / 255F, (colour & 255) / 255F, 1);
        CommonSqrButtonTextures.LOCK_ICON.renderStretched(graphics, x, y, size, size);
        graphics.setColor(1, 1, 1, 1);
    }

    /** "Recipe Locked" and which research it needs, for a tooltip. */
    public static List<Component> describe(ResourceLocation node) {
        return List.of(ResearchRecipeGate.RECIPE_LOCKED.copy().withStyle(ChatFormatting.RED),
                ResearchRecipeGate.describe(Minecraft.getInstance().level, node).copy().withStyle(ChatFormatting.GRAY));
    }

    /** Labels the result slot of a crafting grid, with the rest on a tooltip. */
    public static void drawBelowSlot(GuiGraphics graphics, int slotX, int slotY, int mouseX, int mouseY, ResourceLocation node) {
        Font font = Minecraft.getInstance().font;
        int width = font.width(ResearchRecipeGate.RECIPE_LOCKED) + 28;
        int x = Mth.clamp(slotX + 8 - width / 2, 2, Math.max(2, graphics.guiWidth() - width - 2)), y = slotY + 20;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        graphics.fill(x, y, x + width, y + LABEL_HEIGHT, 0xFF1A1A1A);
        graphics.renderOutline(x, y, width, LABEL_HEIGHT, 0xFF8E5A5A);
        drawIcon(graphics, x + 3, y + 1, 16);
        graphics.drawString(font, ResearchRecipeGate.RECIPE_LOCKED, x + 22, y + 5, TEXT_COLOUR, false);
        graphics.pose().popPose();
        if (ResearchGui.isInside(mouseX, mouseY, x, y, width, LABEL_HEIGHT)) graphics.renderComponentTooltip(font, describe(node), mouseX, mouseY);
    }

    /** Floats a lock above every machine that research has stopped. Drawn last, as Create's moving parts would otherwise cover it. */
    public static void render(RenderLevelStageEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || minecraft.level == null || minecraft.options.hideGui) return;
        List<BlockPos> machines = ClientResearchData.lockedMachines(minecraft.level);
        if (machines.isEmpty()) return;

        Vec3 camera = event.getCamera().getPosition();
        float time = minecraft.level.getGameTime() % 24000 + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        RenderType type = RenderType.textSeeThrough(CommonSqrButtonTextures.LOCK_ICON.location);
        VertexConsumer buffer = buffers.getBuffer(type);
        for (BlockPos machine : machines) {
            Vec3 centre = machine.getCenter().add(0, 1 + Mth.sin(time / 10) * 0.05, 0);
            if (centre.distanceToSqr(camera) > WORLD_RANGE * WORLD_RANGE) continue;
            pose.pushPose();
            pose.translate(centre.x - camera.x, centre.y - camera.y, centre.z - camera.z);
            pose.mulPose(event.getCamera().rotation());
            Matrix4f matrix = pose.last().pose();
            vertex(buffer, matrix, -0.25F, 0.25F, 0, 0);
            vertex(buffer, matrix, -0.25F, -0.25F, 0, 1);
            vertex(buffer, matrix, 0.25F, -0.25F, 1, 1);
            vertex(buffer, matrix, 0.25F, 0.25F, 1, 0);
            pose.popPose();
        }
        buffers.endBatch(type);
    }

    private static void vertex(VertexConsumer buffer, Matrix4f matrix, float x, float y, float u, float v) {
        buffer.addVertex(matrix, x, y, 0).setColor(ICON_COLOUR).setUv(u, v).setLight(LightTexture.FULL_BRIGHT);
    }
}
