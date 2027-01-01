package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.client.gui.toolbar.ToolbarReadoutRenderer;
import com.resourceful_refinement.client.gui.toolbar.ToolbarReadout;
import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.client.gui.widget.ValueBoardSlider;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildablePlacement.Problem;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.BuildableSizing;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.resourceful_refinement.network.ResizeBuildableFramePayload;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.AllSpecialTextures;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import net.createmod.catnip.gui.UIRenderHelper;
import net.createmod.catnip.outliner.Outliner;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;

/**
 * Resizes a placed frame, with a slider for each direction it can be resized in. It sits low on the screen, because the
 * outline in the world shows the new size.
 */
final class FrameResizeScreen extends Screen {
    private static final int TRACK_WIDTH = 170, TRACK_MARGIN = 28;
    private static final int ROW_HEIGHT = 11;
    private static final int PADDING = 9, SECTION_GAP = 9, READOUT_GAP = 4;
    /** Clear of the hotbar and everything above it. */
    private static final int ABOVE_BOTTOM = 52;
    private static final int MAX_COLUMNS = 8;
    private static final int TEXT = 0xDDDDDD, PLATE_TEXT = 0x442000, REFUSED = 0xFF6B57;
    private static final int OUTLINE = 0x6FB7F0, BLOCKED_OUTLINE = 0xE0503C;
    /** If the server hasn't changed the frame by then, it isn't going to. */
    private static final long REPLY_MILLIS = 1500;

    /** With the tag from Create's value settings, which is easier to read than the usual one. */
    private static final class SizeSlider extends ValueBoardSlider {
        private SizeSlider(int x, int y, int steps, int value, IntFunction<Component> formatter, IntConsumer onChanged) {
            super(x, y, TRACK_WIDTH, ROW_HEIGHT - 1, List.of(new Row(y + 5, 1, 0, steps)), stepX(x, 0, steps), stepX(x, steps, steps), steps, value, formatter, onChanged);
        }

        private static int stepX(int trackLeft, int step, int steps) {
            return trackLeft + TRACK_MARGIN + Math.round((TRACK_WIDTH - 2 * TRACK_MARGIN) * step / (float) steps);
        }

        @Override
        protected void drawTag(GuiGraphics graphics, Font font, Component text, int tagX, int centreY, int tagWidth, float scale, boolean ghost) {
            int width = font.width(text) + 3, x = tagX + (tagWidth - width) / 2, y = centreY - 7;
            AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(graphics, x - 3, y);
            UIRenderHelper.drawCropped(graphics, x, y, width, 14, 0, AllGuiTextures.VALUE_SETTINGS_CURSOR);
            AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(graphics, x + width, y);
            graphics.drawString(font, text, x + 2, y + 3, PLATE_TEXT, false);
        }
    }

    /** A slider and what is wrong with each of its steps, or null for those that fit. */
    private record AxisSlider(BuildAxis axis, int min, ValueBoardSlider slider, Problem[] problems, int y) {}

    private final BlockPos frame;
    private final List<AxisSlider> axes = new ArrayList<>();
    /** The size being shown, which the frame changes to on release. */
    private BuildableSize size;
    private @Nullable BuildableSize requested;
    private long requestedAt;
    private int left, top, panelWidth, panelHeight, plateWidth;

    private FrameResizeScreen(BuildableFrameCoreBlockEntity core) {
        super(Component.translatable("gui.resourceful_refinement.build_tool.resize.title", core.instance().definition().displayName()));
        frame = core.getBlockPos();
        size = core.instance().size();
    }

    /** Does nothing and returns false if there is no frame or it has only one size. */
    static boolean open(@Nullable BuildableFrameCoreBlockEntity core) {
        BuildableDefinition definition = core == null ? null : core.instance().definition();
        if (definition == null || definition.sizing().resizableAxes().isEmpty()) return false;
        Minecraft.getInstance().setScreen(new FrameResizeScreen(core));
        return true;
    }

    // -------------------------------------------------------------------------
    // Frame
    // -------------------------------------------------------------------------
    private @Nullable BuildableInstance instance() {
        return minecraft.level != null && minecraft.level.getBlockEntity(frame) instanceof BuildableFrameCoreBlockEntity core ? core.instance() : null;
    }

    private BuildablePlacement placement(BuildableInstance instance) {
        return new BuildablePlacement(instance.definition(), instance.size(), instance.front(), frame);
    }

    // -------------------------------------------------------------------------
    // Layout
    // -------------------------------------------------------------------------
    @Override
    protected void init() {
        axes.clear();
        BuildableInstance instance = instance();
        if (instance == null || instance.definition() == null) return;
        BuildableSizing sizing = instance.definition().sizing();
        List<BuildAxis> resizable = List.of(BuildAxis.values()).stream().filter(sizing.resizableAxes()::contains).toList();
        plateWidth = resizable.stream().mapToInt(axis -> font.width(SizeText.name(placement(instance), axis))).max().orElse(0) + 14;
        panelWidth = Math.max(plateWidth + 4 + TRACK_WIDTH, font.width(title)) + 2 * PADDING;
        layOut(instance, resizable.size());

        for (int i = 0; i < resizable.size(); i++) {
            BuildAxis axis = resizable.get(i);
            BuildableSizing.Range range = sizing.range(axis);
            int steps = range.max() - range.min(), y = rowsTop() + i * ROW_HEIGHT;
            Problem[] problems = new Problem[steps + 1];
            ValueBoardSlider slider = new SizeSlider(trackLeft(), y, steps, size.get(axis) - range.min(),
                    step -> SizeText.value(placement(instance).resized(size.with(axis, range.min() + step)), axis),
                    step -> choose(size.with(axis, range.min() + step)));
            slider.allowing(step -> problems[step] == null).onReleased(step -> request());
            axes.add(new AxisSlider(axis, range.min(), addRenderableWidget(slider), problems, y));
        }
        findProblems(instance);
    }

    private void layOut(BuildableInstance instance, int rows) {
        List<SizedIngredient> requirements = instance.requirements(minecraft.level.getRecipeManager());
        int ingredients = requirements == null ? 0 : requirements.size();
        int gridRows = (ingredients + MAX_COLUMNS - 1) / MAX_COLUMNS;
        // Labels under the items are only full size at the smallest GUI scale
        int rowHeight = (minecraft.getWindow().getGuiScale() > 1 ? 25 : 28) + IngredientGrid.SLOT_EXTRA;
        panelHeight = PADDING + font.lineHeight + SECTION_GAP + rows * ROW_HEIGHT + SECTION_GAP + 7 + SECTION_GAP + gridRows * rowHeight - 3 + PADDING;
        // In the middle, unless the readout beside it wouldn't fit on the screen
        ToolbarReadout readout = SizeText.readout(instance.definition(), size);
        int beside = readout == null ? 0 : READOUT_GAP + ToolbarReadoutRenderer.width(font, readout);
        left = Math.max(4, Math.min((width - panelWidth) / 2, width - 4 - beside - panelWidth));
        top = Math.max(4, height - ABOVE_BOTTOM - panelHeight);
    }

    private int rowsTop() {
        return top + PADDING + font.lineHeight + SECTION_GAP;
    }

    private int trackLeft() {
        return left + panelWidth - PADDING - TRACK_WIDTH;
    }

    // -------------------------------------------------------------------------
    // Resizing
    // -------------------------------------------------------------------------
    private void choose(BuildableSize chosen) {
        size = chosen;
        float pitch = axes.stream().map(AxisSlider::slider).filter(ValueBoardSlider::isDragging).findFirst().map(slider -> 1.15f + 0.02f * slider.getValue()).orElse(1.15f);
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(AllSoundEvents.SCROLL_VALUE.getMainEvent(), pitch, 0.25f));
    }

    private void request() {
        BuildableInstance instance = instance();
        if (instance == null || requested == null && size.equals(instance.size())) return;
        requested = size;
        requestedAt = Util.getMillis();
        PacketDistributor.sendToServer(new ResizeBuildableFramePayload(frame, size));
    }

    private void findProblems(BuildableInstance instance) {
        BuildablePlacement placement = placement(instance);
        for (AxisSlider axis : axes) {
            for (int step = 0; step < axis.problems.length; step++) {
                axis.problems[step] = placement.findResizeProblem(minecraft.level, size.with(axis.axis, axis.min + step)).orElse(null);
            }
        }
    }

    @Override
    public void tick() {
        BuildableInstance instance = instance();
        if (instance == null || instance.definition() == null || axes.isEmpty() || !BuildToolPlacement.isInReach(minecraft.player, placement(instance))) {
            onClose();
            return;
        }
        if (requested != null && (requested.equals(instance.size()) || Util.getMillis() - requestedAt > REPLY_MILLIS)) requested = null;
        if (requested == null && axes.stream().noneMatch(axis -> axis.slider.isDragging())) {
            size = instance.size();
            axes.forEach(axis -> axis.slider.setValue(size.get(axis.axis) - axis.min));
        }
        findProblems(instance);

        Outliner.getInstance().chaseAABB("resourceful_refinement:frame_resize", placement(instance).resized(size).bounds())
                .colored(OUTLINE).lineWidth(1 / 12f).disableLineNormals();
        Problem problem = problemUnderCursor();
        if (problem != null && !problem.blocked().isEmpty()) {
            Outliner.getInstance().showCluster("resourceful_refinement:frame_resize_blocked", problem.blocked())
                    .colored(BLOCKED_OUTLINE).lineWidth(1 / 16f).withFaceTexture(AllSpecialTextures.THIN_CHECKERED).disableLineNormals();
        }
    }

    /** Why the step that the player is pointing at can't be chosen. */
    private @Nullable Problem problemUnderCursor() {
        double scale = minecraft.getWindow().getGuiScale();
        double mouseX = minecraft.mouseHandler.xpos() / scale, mouseY = minecraft.mouseHandler.ypos() / scale;
        for (AxisSlider axis : axes) {
            if (axis.slider.isDragging() || axis.slider.isMouseOver(mouseX, mouseY)) return axis.problems[axis.slider.valueAt(mouseX, mouseY)];
        }
        return null;
    }

    // -------------------------------------------------------------------------
    // Drawing
    // -------------------------------------------------------------------------
    /** The world stays clear, to show the outline. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        RenderSystem.enableBlend();
        graphics.blitSprite(ToolbarReadoutRenderer.PLATE, left, top, panelWidth, panelHeight);
        Problem problem = problemUnderCursor();
        Component heading = problem == null ? title : problem.reason();
        graphics.drawString(font, heading, left + (panelWidth - font.width(heading)) / 2, top + PADDING - 1, problem == null ? ToolbarReadoutRenderer.TITLE : REFUSED, true);
        graphics.fill(left + PADDING, top + PADDING + 9, left + panelWidth - PADDING, top + PADDING + 10, 0xFF000000 | ToolbarReadoutRenderer.LINE);
        if (axes.isEmpty()) return;

        BuildableInstance instance = instance();
        ToolbarReadout readout = instance == null || instance.definition() == null ? null : SizeText.readout(instance.definition(), size);
        if (readout != null) ToolbarReadoutRenderer.draw(graphics, font, readout, left + panelWidth + READOUT_GAP, top);

        int rows = axes.size() * ROW_HEIGHT;
        drawBrassFrame(graphics, left + PADDING, rowsTop() - 3, plateWidth, rows + 5);
        drawBrassFrame(graphics, trackLeft(), rowsTop() - 3, TRACK_WIDTH, rows + 5);
        UIRenderHelper.drawStretched(graphics, trackLeft() + 3, rowsTop(), TRACK_WIDTH - 6, rows - 1, 0, AllGuiTextures.VALUE_SETTINGS_BAR_BG);
        for (AxisSlider axis : axes) drawTrack(graphics, axis);
        drawCost(graphics, rowsTop() + rows + SECTION_GAP);
    }

    private void drawTrack(GuiGraphics graphics, AxisSlider axis) {
        UIRenderHelper.drawCropped(graphics, left + PADDING + 3, axis.y, plateWidth - 6, ROW_HEIGHT - 1, 0, AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
        BuildableInstance instance = instance();
        if (instance != null) graphics.drawString(font, SizeText.name(placement(instance), axis.axis), left + PADDING + 7, axis.y + 1, PLATE_TEXT, false);

        UIRenderHelper.drawCropped(graphics, trackLeft() + 4, axis.y + 1, TRACK_WIDTH - 8, 8, 0, AllGuiTextures.VALUE_SETTINGS_BAR);
        int steps = axis.problems.length - 1;
        for (int step = 0; step <= steps; step++) {
            float shade = axis.problems[step] == null ? 1 : 0.4f;
            RenderSystem.setShaderColor(shade, shade, shade, 1);
            AllGuiTextures.VALUE_SETTINGS_MILESTONE.render(graphics, SizeSlider.stepX(trackLeft(), step, steps) - 3, axis.y + 1);
        }
        RenderSystem.setShaderColor(1, 1, 1, 1);
    }

    /** What the frame would need at the size being shown, and how much of that it already has. */
    private void drawCost(GuiGraphics graphics, int y) {
        BuildableInstance instance = instance();
        List<SizedIngredient> requirements = instance == null ? null : instance.resized(size).requirements(minecraft.level.getRecipeManager());
        if (requirements == null) return;
        float progress = instance.ledger().progress(requirements);
        Component label = progressText(progress);
        graphics.drawString(font, label, left + panelWidth - PADDING - font.width(label), y, TEXT, false);
        // Always leaves room for the longest label, so that the bar's length doesn't change
        int barLeft = left + PADDING + WeldProgressOverlay.ICON_SIZE + WeldProgressOverlay.ICON_GAP;
        int barWidth = left + panelWidth - PADDING - font.width(progressText(1)) - 6 - barLeft;
        if (barWidth > 20) {
            WeldProgressOverlay.drawIcon(graphics, barLeft, y, 0, 1);
            WeldProgressOverlay.drawBar(graphics, barLeft, y, barWidth, progress, 0, 1);
        }

        List<IngredientGrid.Cell> cells = instance.ledger().lines(requirements).stream().map(line -> IngredientGrid.Cell.of(line.requirement(), line.supplied())).toList();
        IngredientGrid grid = IngredientGrid.of(graphics, font, cells, MAX_COLUMNS, true).withSlots(IngredientGrid.Slots.ON_DARK);
        grid.draw(graphics, font, left + (panelWidth - grid.width()) / 2, y + 7 + SECTION_GAP, 0xFF, true);
    }

    private static Component progressText(float progress) {
        return Component.translatable("gui.resourceful_refinement.build_tool.resize.progress", (int) (progress * 100));
    }

    /** Create's value settings frame. */
    private static void drawBrassFrame(GuiGraphics graphics, int x, int y, int width, int height) {
        AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
        AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + width - 4, y);
        AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + height - 4);
        AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + width - 4, y + height - 4);
        UIRenderHelper.drawStretched(graphics, x, y + 4, 3, height - 8, 0, AllGuiTextures.BRASS_FRAME_LEFT);
        UIRenderHelper.drawStretched(graphics, x + width - 3, y + 4, 3, height - 8, 0, AllGuiTextures.BRASS_FRAME_RIGHT);
        UIRenderHelper.drawCropped(graphics, x + 4, y, width - 8, 3, 0, AllGuiTextures.BRASS_FRAME_TOP);
        UIRenderHelper.drawCropped(graphics, x + 4, y + height - 3, width - 8, 3, 0, AllGuiTextures.BRASS_FRAME_BOTTOM);
    }

    // -------------------------------------------------------------------------
    // Input
    // -------------------------------------------------------------------------
    /** The cursor is often no longer over the slider by then. */
    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        setDragging(false);
        for (AxisSlider axis : axes) {
            if (axis.slider.mouseReleased(mouseX, mouseY, button)) return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (super.keyPressed(keyCode, scanCode, modifiers)) return true;
        if (!minecraft.options.keyInventory.matches(keyCode, scanCode)) return false;
        onClose();
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
