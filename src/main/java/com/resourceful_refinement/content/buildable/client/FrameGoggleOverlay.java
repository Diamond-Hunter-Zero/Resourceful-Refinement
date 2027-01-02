package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.config.CClient;
import net.createmod.catnip.gui.element.BoxElement;
import net.createmod.catnip.gui.element.GuiGameElement;
import net.createmod.catnip.theme.Color;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Shows everything a frame needs as item icons while wearing Engineer's Goggles. Create's own goggle tooltip can only
 * hold text, so this is a separate panel that copies its position, colours and fade.
 */
final class FrameGoggleOverlay {
    private static final int MAX_COLUMNS = 5;
    private static final double FADE_MILLIS = 400;
    private static final int TITLE_HEIGHT = 12, STATUS_Y = 10;
    /** The title and the line below it. */
    private static final int HEADER_HEIGHT = STATUS_Y + TITLE_HEIGHT;
    private static final int STATUS_COLOUR = 0x555555;
    /** Room for the goggles icon, which hangs over the corner of the panel. */
    private static final int TITLE_INDENT = 16;
    private static final int DEPTH = 400;

    private static @Nullable BuildableFrameCoreBlockEntity lastFrame;
    private static long lookedAtSince;

    private FrameGoggleOverlay() {}

    /** The core of the frame under the crosshair, or null. */
    static @Nullable BuildableFrameCoreBlockEntity targetedFrame() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || !(minecraft.hitResult instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BuildableFrameCoreBlockEntity core = BuildableFrameBlock.findCore(minecraft.level, hit.getBlockPos());
        return core == null || core.instance() == null ? null : core;
    }

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        BuildableFrameCoreBlockEntity frame = targetedFrame();
        if (frame == null || minecraft.options.hideGui || minecraft.player.isSpectator() || !GogglesItem.isWearingGoggles(minecraft.player)
                || BuildToolClientHandler.isMenuOpen() || WeldProgressOverlay.isWelding()) {
            lastFrame = null;
            return;
        }
        if (frame != lastFrame) lookedAtSince = Util.getMillis();
        lastFrame = frame;
        drawPanel(graphics, minecraft.font, frame, (float) Mth.clamp((Util.getMillis() - lookedAtSince) / FADE_MILLIS, 0, 1));
    }

    private static void drawPanel(GuiGraphics graphics, Font font, BuildableFrameCoreBlockEntity frame, float fade) {
        BuildableInstance instance = frame.instance();
        BuildableDefinition definition = instance.definition();
        List<SizedIngredient> requirements = instance.requirements(frame.getLevel().getRecipeManager());
        Component title = definition == null ? Component.translatable("gui.resourceful_refinement.frame.unknown") : definition.displayName();
        Component status = Component.translatable("gui.resourceful_refinement.frame.under_construction");
        List<BuildableLedger.Line> lines = requirements == null ? List.of() : instance.ledger().lines(requirements);
        IngredientGrid grid = IngredientGrid.of(graphics, font, lines.stream().map(line -> IngredientGrid.Cell.of(line.requirement(), line.supplied())).toList(), MAX_COLUMNS, true);
        Component lock = definition == null ? null : BuildToolPlacement.lockedReason(Minecraft.getInstance().player, definition).orElse(null);
        Component warning = lock != null ? lock : definition == null || definition.site().isMet(frame.getLevel(), frame.getBlockPos()) ? null : definition.site().requirement();

        int width = Math.max(TITLE_INDENT + Math.max(font.width(title), font.width(status)), warning == null ? 0 : font.width(warning));
        int height = STATUS_Y + 8;
        if (!lines.isEmpty()) {
            width = Math.max(width, grid.width());
            height = HEADER_HEIGHT + grid.height();
        }
        if (warning != null) height += TITLE_HEIGHT;

        CClient config = AllConfigs.client();
        int x = Math.min(graphics.guiWidth() / 2 + config.overlayOffsetX.get(), graphics.guiWidth() - width - 20);
        int y = Math.min(graphics.guiHeight() / 2 + config.overlayOffsetY.get(), graphics.guiHeight() - height - 20);
        graphics.pose().pushPose();
        if (fade < 1) graphics.pose().translate(Math.pow(1 - fade, 3) * Math.signum(config.overlayOffsetX.get() + 0.5f) * 8, 0, 0);
        GuiGameElement.of(AllItems.GOGGLES.asStack()).at(x + 10, y - 16, DEPTH + 50).render(graphics);
        x += 12;
        y = Math.max(4, y - 12);
        drawBackground(graphics, x, y, width, height, config, fade);

        int alpha = (int) (fade * 255);
        graphics.pose().translate(0, 0, DEPTH);
        if (alpha > 12) graphics.drawString(font, title, x + TITLE_INDENT, y, alpha << 24 | 0xFFFFFF, true);
        if (alpha > 12) graphics.drawString(font, status, x, y + STATUS_Y, alpha << 24 | STATUS_COLOUR, true);
        if (!lines.isEmpty()) grid.draw(graphics, font, x, y + HEADER_HEIGHT, alpha, fade > 0.5f);
        if (warning != null && alpha > 12) graphics.drawString(font, warning, x, y + height - 8, alpha << 24 | 0xFF6B57, true);
        graphics.pose().popPose();
    }

    /** The same box as Create's goggle tooltip, in whatever colours the player has chosen for it. */
    private static void drawBackground(GuiGraphics graphics, int x, int y, int width, int height, CClient config, float fade) {
        boolean custom = config.overlayCustomColor.get();
        int fill = (custom ? new Color(config.overlayBackgroundColor.get()) : BoxElement.COLOR_VANILLA_BACKGROUND.scaleAlpha(0.75f)).scaleAlpha(fade).getRGB();
        int top = (custom ? new Color(config.overlayBorderColorTop.get()) : BoxElement.COLOR_VANILLA_BORDER.getFirst().copy()).scaleAlpha(fade).getRGB();
        int bottom = (custom ? new Color(config.overlayBorderColorBot.get()) : BoxElement.COLOR_VANILLA_BORDER.getSecond().copy()).scaleAlpha(fade).getRGB();
        int left = x - 3, right = x + width + 3, up = y - 3, down = y + height + 3;
        graphics.fillGradient(left, up - 1, right, up, DEPTH, fill, fill);
        graphics.fillGradient(left, down, right, down + 1, DEPTH, fill, fill);
        graphics.fillGradient(left - 1, up, right + 1, down, DEPTH, fill, fill);
        graphics.fillGradient(left, up + 1, left + 1, down - 1, DEPTH, top, bottom);
        graphics.fillGradient(right - 1, up + 1, right, down - 1, DEPTH, top, bottom);
        graphics.fillGradient(left, up, right, up + 1, DEPTH, top, top);
        graphics.fillGradient(left, down - 1, right, down, DEPTH, bottom, bottom);
    }
}
