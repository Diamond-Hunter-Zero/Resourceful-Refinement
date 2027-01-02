package com.resourceful_refinement.content.buildable.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.tool.BuildToolItem;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import net.minecraft.Util;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** A progress bar with a wrench beside it, below the crosshair while welding. It flashes red when a weld can't add anything. */
final class WeldProgressOverlay {
    private static final int WIDTH = 62, HEIGHT = 7;
    private static final int BELOW_CROSSHAIR = 14;
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/weld_wrench.png");
    static final int ICON_SIZE = 11, ICON_GAP = 3;
    private static final double FADE_MILLIS = 200;
    private static final double FLASH_MILLIS = 500;
    /** How quickly the bar catches up with the real progress. */
    private static final double FILL_MILLIS = 70;

    private static final int OUTLINE = 0x0C0C0E, BORDER = 0x5E3201, EMPTY = 0x1F2025, FILL = 0xBF9A44, SHINE = 0xF2C16D, REFUSED = 0xE0503C;

    private static @Nullable BlockPos frame;
    private static double progress;
    private static double shownProgress;
    private static double alpha;
    private static boolean refused;
    private static double refusedAt = -FLASH_MILLIS;
    private static double lastDraw;

    private WeldProgressOverlay() {}

    static boolean isWelding() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && player.isUsingItem() && player.getUseItem().getItem() instanceof BuildToolItem;
    }

    static void draw(GuiGraphics graphics, DeltaTracker delta) {
        Minecraft minecraft = Minecraft.getInstance();
        double now = Util.getNanos() / 1e6;
        double elapsed = now - lastDraw;
        lastDraw = now;

        BuildableFrameCoreBlockEntity core = isWelding() ? FrameGoggleOverlay.targetedFrame() : null;
        if (core != null) follow(core, minecraft.player, now);
        else if (frame != null && minecraft.level != null && minecraft.level.isLoaded(frame)
                && !(minecraft.level.getBlockState(frame).getBlock() instanceof BuildableFrameBlock) && isWelding()) progress = 1; // Just completed
        if (core == null) refused = false;

        alpha = Mth.clamp(alpha + (core != null ? elapsed : -elapsed) / FADE_MILLIS, 0, 1);
        if (alpha == 0) frame = null;
        if (alpha < 0.05 || minecraft.options.hideGui) return;
        shownProgress = Mth.lerp(1 - Math.exp(-elapsed / FILL_MILLIS), shownProgress, progress);
        drawBar(graphics, graphics.guiWidth() / 2 - WIDTH / 2, graphics.guiHeight() / 2 + BELOW_CROSSHAIR, (float) Math.max(0, 1 - (now - refusedAt) / FLASH_MILLIS));
    }

    private static void follow(BuildableFrameCoreBlockEntity core, LocalPlayer player, double now) {
        BuildableInstance instance = core.instance();
        List<SizedIngredient> requirements = instance.requirements(player.level().getRecipeManager());
        progress = requirements == null ? 0 : instance.ledger().progress(requirements);
        if (!core.getBlockPos().equals(frame)) {
            frame = core.getBlockPos();
            shownProgress = progress;
            refused = false;
        }
        // The server refuses at the end of the first weld interval, with a sound. Flash at the same moment.
        if (player.getTicksUsingItem() < ServerConfig.BUILDABLE_WELD_INTERVAL.get()) return;
        boolean nowRefused = requirements == null || !canWeld(core, player, requirements);
        if (nowRefused && !refused) refusedAt = now;
        refused = nowRefused;
    }

    private static boolean canWeld(BuildableFrameCoreBlockEntity core, LocalPlayer player, List<SizedIngredient> requirements) {
        BuildableInstance instance = core.instance();
        if (instance.definition() != null && BuildableCosts.findLock(player, instance.definition()).isPresent()) return false;
        if (!instance.ledger().isComplete(requirements)) return player.isCreative() || instance.ledger().canTakeFrom(player.getInventory(), requirements);
        BuildableDefinition definition = instance.definition();
        return definition != null && definition.site().isMet(player.level(), core.getBlockPos());
    }

    private static void drawBar(GuiGraphics graphics, int x, int y, float flash) {
        drawIcon(graphics, x, y, flash, alpha);
        drawBar(graphics, x, y, WIDTH, shownProgress, flash, alpha);
    }

    /** The bar by itself, for other panels. */
    static void drawBar(GuiGraphics graphics, int x, int y, int width, double progress, float flash, double alpha) {
        rectangle(graphics, x, y, width, HEIGHT, OUTLINE, 0, alpha);
        rectangle(graphics, x + 1, y + 1, width - 2, HEIGHT - 2, BORDER, flash, alpha);
        rectangle(graphics, x + 2, y + 2, width - 4, HEIGHT - 4, EMPTY, flash * 0.6f, alpha);
        int filled = (int) Math.round((width - 4) * progress);
        rectangle(graphics, x + 2, y + 2, filled, HEIGHT - 4, FILL, flash, alpha);
        rectangle(graphics, x + 2, y + 2, filled, 1, SHINE, flash, alpha);
    }

    /** The wrench to the left of a bar at this position. Fades and flashes with it. */
    static void drawIcon(GuiGraphics graphics, int barX, int barY, float flash, double alpha) {
        RenderSystem.enableBlend();
        graphics.setColor(1, Mth.lerp(flash, 1, 0.4f), Mth.lerp(flash, 1, 0.35f), (float) alpha);
        graphics.blit(ICON, barX - ICON_GAP - ICON_SIZE, barY + (HEIGHT - ICON_SIZE) / 2, 0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
    }

    private static void rectangle(GuiGraphics graphics, int x, int y, int width, int height, int colour, float flash, double alpha) {
        graphics.fill(x, y, x + width, y + height, (int) (alpha * 255) << 24 | FastColor.ARGB32.lerp(flash, 0xFF000000 | colour, 0xFF000000 | REFUSED) & 0xFFFFFF);
    }
}
