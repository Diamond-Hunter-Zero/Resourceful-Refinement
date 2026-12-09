package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.prism_cell.PrismCellBatteryComponent;
import com.resourceful_refinement.content.prism_cell.PrismCellTier;
import com.resourceful_refinement.registry.ModDataComponents;
import com.resourceful_refinement.registry.ModItems;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * Compact HUD shown to the right of the hotbar while a Hoverpack is worn: the installed cell's icon, a charge meter in
 * the cell's grade colour, and an elytra outline that lights up while gliding. The meter blinks when the cell can no
 * longer afford a launch.
 */
@OnlyIn(Dist.CLIENT)
public final class HoverpackChargeHud {

    public static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "hoverpack_charge");

    private static final ResourceLocation METER_FRAME = sprite("meter_frame");
    private static final ResourceLocation ELYTRA_OUTLINE = sprite("elytra_outline");
    private static final ResourceLocation CELL_EMPTY = sprite("cell_empty");

    // Layout, in GUI pixels.
    private static final int CELL_SIZE = 10;
    private static final int GAP = 2;
    private static final int METER_WIDTH = 40;
    private static final int METER_HEIGHT = 6;
    private static final int ELYTRA_SIZE = 9;
    private static final int TOTAL_WIDTH = CELL_SIZE + GAP + METER_WIDTH + GAP + ELYTRA_SIZE;
    /** Gap from the hotbar (or whatever vanilla draws beside it on the right). */
    private static final int MARGIN = 5;

    /** Elytra icon tint: idle / gliding (ARGB). */
    private static final int ELYTRA_IDLE = 0xB0A0A4A8;
    private static final int ELYTRA_GLIDING = 0xFF8EE5FA;
    /** Fraction of the gap to the real charge the meter closes per tick, so drains slide rather than jump. */
    private static final float METER_RESPONSE = 0.35F;

    private static float displayedFill = -1.0F;

    private HoverpackChargeHud() {}

    public static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player == null || minecraft.options.hideGui || minecraft.gameMode == null
                || minecraft.gameMode.getPlayerMode() == GameType.SPECTATOR) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof HoverpackItem)) {
            displayedFill = -1.0F;
            return;
        }
        PrismCellBatteryComponent battery = chest.get(ModDataComponents.PRISM_CELL_BATTERY.get());

        int x = startX(graphics, minecraft, player);
        int centreY = graphics.guiHeight() - 11;

        RenderSystem.enableBlend();
        drawCell(graphics, battery, x, centreY - CELL_SIZE / 2);
        drawMeter(graphics, minecraft, battery, deltaTracker, x + CELL_SIZE + GAP, centreY - METER_HEIGHT / 2);
        drawElytra(graphics, player.isFallFlying(), x + CELL_SIZE + GAP + METER_WIDTH + GAP, centreY - ELYTRA_SIZE / 2);
        RenderSystem.disableBlend();
    }

    /** Left edge of the HUD: clear of the off-hand slot / hotbar attack indicator when vanilla puts them on the right. */
    private static int startX(GuiGraphics graphics, Minecraft minecraft, Player player) {
        int hotbarRight = graphics.guiWidth() / 2 + 91;
        int x;
        if (player.getMainArm() == HumanoidArm.LEFT) {
            x = hotbarRight + 29 + MARGIN - 2; // off-hand slot sits on the right
        } else if (minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
            x = hotbarRight + 6 + 18 + MARGIN - 1; // hotbar attack indicator sits on the right
        } else {
            x = hotbarRight + MARGIN;
        }
        return Math.min(x, graphics.guiWidth() - TOTAL_WIDTH - 2);
    }

    private static void drawCell(GuiGraphics graphics, PrismCellBatteryComponent battery, int x, int y) {
        if (battery == null) {
            graphics.blitSprite(CELL_EMPTY, x, y, CELL_SIZE, CELL_SIZE);
            return;
        }
        float scale = CELL_SIZE / 16.0F;
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.renderItem(cellStack(battery.grade()), 0, 0);
        graphics.pose().popPose();
    }

    private static void drawMeter(GuiGraphics graphics, Minecraft minecraft, PrismCellBatteryComponent battery,
                                  DeltaTracker deltaTracker, int x, int y) {
        graphics.blitSprite(METER_FRAME, x, y, METER_WIDTH, METER_HEIGHT);

        float target = 0.0F;
        if (battery != null) {
            target = battery.isCreative() || battery.maxCharge() <= 0 ? 1.0F
                    : Mth.clamp((float) battery.charge() / battery.maxCharge(), 0.0F, 1.0F);
        }
        if (displayedFill < 0.0F) {
            displayedFill = target;
        } else {
            float step = Math.min(1.0F, deltaTracker.getGameTimeDeltaTicks() * METER_RESPONSE);
            displayedFill += (target - displayedFill) * step;
        }
        if (battery == null) {
            return;
        }

        int innerWidth = METER_WIDTH - 2;
        int fill = Math.round(innerWidth * displayedFill);
        if (fill <= 0 && battery.charge() > 0) {
            fill = 1;
        }
        if (fill <= 0) {
            return;
        }
        int colour = gradeColour(battery.grade());
        boolean cannotLaunch = !battery.isCreative() && battery.charge() < launchCost();
        if (cannotLaunch && minecraft.level != null && (minecraft.level.getGameTime() / 8) % 2 == 0) {
            colour = darken(colour);
        }
        int left = x + 1;
        int top = y + 1;
        int bottom = y + METER_HEIGHT - 1;
        graphics.fill(left, top, left + fill, bottom, colour);
        graphics.fill(left, top, left + fill, top + 1, lighten(colour)); // highlight
    }

    private static void drawElytra(GuiGraphics graphics, boolean gliding, int x, int y) {
        int tint = gliding ? ELYTRA_GLIDING : ELYTRA_IDLE;
        graphics.setColor(((tint >> 16) & 0xFF) / 255.0F, ((tint >> 8) & 0xFF) / 255.0F, (tint & 0xFF) / 255.0F,
                ((tint >>> 24) & 0xFF) / 255.0F);
        graphics.blitSprite(ELYTRA_OUTLINE, x, y, ELYTRA_SIZE, ELYTRA_SIZE);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    private static int launchCost() {
        return ServerConfig.SPEC.isLoaded() ? ServerConfig.HOVERPACK_LAUNCH_CHARGE_COST.get() : 0;
    }

    /** Matches each grade's cell texture. */
    private static int gradeColour(PrismCellTier tier) {
        return switch (tier) {
            case LOW -> 0xFFC11E1E;
            case MID -> 0xFFE69700;
            case HIGH -> 0xFF3F9F03;
            case CREATIVE -> 0xFFA056CF;
        };
    }

    private static ItemStack cellStack(PrismCellTier tier) {
        return switch (tier) {
            case LOW -> CellIcons.LOW;
            case MID -> CellIcons.MID;
            case HIGH -> CellIcons.HIGH;
            case CREATIVE -> CellIcons.CREATIVE;
        };
    }

    private static int lighten(int argb) {
        return scaleRgb(argb, 1.0F, 0.35F);
    }

    private static int darken(int argb) {
        return scaleRgb(argb, 0.45F, 0.0F);
    }

    /** Scales each RGB channel by {@code factor}, then blends {@code towardsWhite} of the way to white. */
    private static int scaleRgb(int argb, float factor, float towardsWhite) {
        int a = argb >>> 24;
        int r = channel((argb >> 16) & 0xFF, factor, towardsWhite);
        int g = channel((argb >> 8) & 0xFF, factor, towardsWhite);
        int b = channel(argb & 0xFF, factor, towardsWhite);
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int channel(int value, float factor, float towardsWhite) {
        float scaled = value * factor;
        return Mth.clamp(Math.round(scaled + (255 - scaled) * towardsWhite), 0, 255);
    }

    private static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "hud/hoverpack/" + name);
    }

    /** Icon stacks, created on first use (after registries are populated). */
    private static final class CellIcons {
        static final ItemStack LOW = new ItemStack(ModItems.LOW_GRADE_PRISM_CELL.get());
        static final ItemStack MID = new ItemStack(ModItems.MID_GRADE_PRISM_CELL.get());
        static final ItemStack HIGH = new ItemStack(ModItems.HIGH_GRADE_PRISM_CELL.get());
        static final ItemStack CREATIVE = new ItemStack(ModItems.CREATIVE_PRISM_CELL.get());
    }
}
