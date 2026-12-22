package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.mojang.blaze3d.systems.RenderSystem;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.PanelText;
import com.resourceful_refinement.client.gui.ScaledContainerScreen;
import com.resourceful_refinement.client.gui.widget.HoverTintButton;
import com.resourceful_refinement.client.gui.widget.ThreeStateButton;
import com.resourceful_refinement.client.gui.widget.VerticalScrollBar;
import com.resourceful_refinement.content.glare.GlareComparison;
import com.resourceful_refinement.content.glare.GlareLogicMode;
import com.resourceful_refinement.content.gui.CommonSqrButtonTextures;
import com.resourceful_refinement.content.gui.CommonSqrButtonTextures.ButtonStyle;
import com.resourceful_refinement.content.gui.GlareNetworkGuiData;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshot;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshotProvider;
import com.resourceful_refinement.content.gui.PowerTerminal;
import com.resourceful_refinement.network.ConfigureGlareTransceiverPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Chromatic Transceiver configuration, with the shared power terminal on the left.
 * <p>
 * Both tabs share the list area, and both build their entries on request with a + row:
 * <ul>
 *     <li>RECEIVE rows: colour slot + name, comparison, a magnitude / comparison toggle, then either a number field
 *     (magnitude: "White &ge; 5") or a second colour slot (comparison: "Blue &gt; Red"). Combined by the logic gate.</li>
 *     <li>SEND rows: power slider, comparison, colour; the live redstone input replaces the logic gate.</li>
 * </ul>
 * Laid out in texels of {@code chromatic_transceiver_gui.png} and scaled to the window by
 * {@link ScaledContainerScreen}. Like Create's screens, changes are kept locally and sent to the server once, when
 * the screen closes (close button, Escape, or any other way the screen is removed).
 */
public class GlareChromaticTransceiverScreen extends ScaledContainerScreen<GlareChromaticTransceiverMenu> {
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "textures/gui/chromatic_transceiver_gui.png");
    private static final ResourceLocation REDSTONE = ResourceLocation.withDefaultNamespace("textures/block/redstone_block.png");
    private static final int TEXTURE_SIZE = 256;
    private static final int CONFIG_WIDTH = 256;
    private static final int CONFIG_HEIGHT = 236;
    private static final int POWER_TERMINAL_WIDTH = PowerTerminal.WIDTH;
    /** Power terminal art is shorter than the transceiver panel; centre it vertically. */
    private static final int POWER_TERMINAL_Y = (CONFIG_HEIGHT - PowerTerminal.HEIGHT) / 2;
    private static final int PANEL_GAP = 8;
    /** Left edge of the transceiver panel; every config coordinate below is relative to it. */
    private static final int CX = POWER_TERMINAL_WIDTH + PANEL_GAP;

    // Baked boxes on the panel art, {x, y, width, height} relative to CX
    private static final int[] TITLE_BOX = {6, 18, 178, 13};
    private static final int[] FILTERS_LABEL_BOX = {12, 36, 63, 9};
    private static final int[] PAGE_LABEL_BOX = {123, 36, 47, 9};
    private static final int[] LOGIC_LABEL_BOX = {191, 35, 53, 13};
    private static final int[] LOGIC_BUTTON = {191, 51, 53, 17};
    private static final int[] LIST = {13, 53, 155, 121};
    private static final int[] SCROLL = {174, 51, 5, 125};
    private static final int[] CLOSE = {232, 4, 18, 18};
    // Placeholder tab positions on the header bar, until the background gains room for them.
    private static final int[] RECEIVE_TAB = {4, 2, 62, 11};
    private static final int[] SEND_TAB = {68, 2, 62, 11};
    private static final int CHARGES_LABEL_X = 8, CHARGES_LABEL_Y = 188;
    private static final int CHARGE_BOX_Y0 = 200, CHARGE_BOX_ROW_STEP = 17, CHARGE_BOX_W = 12, CHARGE_BOX_H = 8;
    private static final int[] CHARGE_BOX_X = {21, 51, 81, 111, 142, 172, 202, 232};

    // List rows (both modes)
    private static final int VISIBLE_ROWS = 7;
    private static final int ROW_HEIGHT = 17;
    private static final int ROW_TOP = LIST[1] + 1;
    private static final int BUTTON_SIZE = 15;
    private static final int DELETE_X = 152, DELETE_SIZE = 11;
    private static final int ADD_X = 16, ADD_W = 147;

    // RECEIVE row columns (x, width), relative to CX
    private static final int R_COLOUR_X = 16;
    private static final int R_NAME_X = 34, R_NAME_W = 44;
    private static final int R_COMPARISON_X = 80, R_COMPARISON_W = 16;
    // Value (number field or second colour slot) sits before the mode toggle, using the room up to the delete button.
    private static final int R_VALUE_X = 98, R_VALUE_W = 35;
    private static final int R_KIND_X = 135;

    // SEND row columns (x, width), relative to CX
    private static final int POWER_LABEL_X = 16, POWER_LABEL_W = 10;
    private static final int SLIDER_X = 28, SLIDER_W = 74, SLIDER_H = 9;
    private static final int SEND_COMPARISON_X = 105, SEND_COMPARISON_W = 16;
    private static final int COLOUR_SLOT_X = 124;

    // Colour picker popup
    private static final int PICKER_COLUMNS = 4, PICKER_SWATCH = 11, PICKER_GAP = 2, PICKER_PAD = 3;
    private static final int PICKER_SIZE = PICKER_PAD * 2 + PICKER_COLUMNS * PICKER_SWATCH + (PICKER_COLUMNS - 1) * PICKER_GAP;

    private static final int TEXT = 0xFFE6E6E6;
    private static final int TEXT_LABEL = 0xFFBDBDBD;
    private static final int TEXT_DIM = 0xFF7A7A7A;
    private static final int ROW_HOVER = 0xFF262626;

    /** Which colour a picker edits. */
    private enum PickerTarget { SEND_COLOUR, RECEIVE_COLOUR, RECEIVE_OTHER }

    // RECEIVE draft
    private final List<ColourChargeFilter> receiveFilters;
    private final EditBox[] valueFields = new EditBox[VISIBLE_ROWS];
    private final int[] valueFieldEntry = new int[VISIBLE_ROWS];
    private boolean bindingFields;
    private GlareLogicMode mode;
    private ThreeStateButton modeButton;

    // SEND draft
    private final List<RedstoneThresholdFilter> sendFilters;
    private int draggingFilter = -1;

    // Colour picker
    private int pickerFilter = -1;
    private PickerTarget pickerTarget = PickerTarget.SEND_COLOUR;
    private int pickerX, pickerY;

    private ChromaticTransceiverMode transceiverMode;
    private ThreeStateButton receiveTab;
    private ThreeStateButton sendTab;
    private VerticalScrollBar scrollBar;
    private PowerTerminal powerTerminal;
    private int receiveOffset;
    private int sendOffset;
    private boolean sent;

    public GlareChromaticTransceiverScreen(GlareChromaticTransceiverMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, CX + CONFIG_WIDTH, CONFIG_HEIGHT);
        inventoryLabelY = 1000;
        titleLabelY = 1000;
        transceiverMode = menu.getInitialTransceiverMode();
        mode = menu.getInitialMode();
        receiveFilters = new ArrayList<>(menu.getInitialReceiveFilters());
        sendFilters = new ArrayList<>(menu.getInitialSendFilters());
    }

    private boolean sending() {
        return transceiverMode == ChromaticTransceiverMode.SEND;
    }

    @Override
    protected void init() {
        super.init();
        powerTerminal = new PowerTerminal(0, POWER_TERMINAL_Y, menu.getBlockPos(), this::networkSnapshot);

        receiveTab = addRenderableWidget(new ThreeStateButton(CX + RECEIVE_TAB[0], RECEIVE_TAB[1], RECEIVE_TAB[2], RECEIVE_TAB[3],
                Component.translatable("gui.resourceful_refinement.glare_transceiver.tab.receive"), ButtonStyle.DURASTEEL,
                () -> setTransceiverMode(ChromaticTransceiverMode.RECEIVE)).label(0.75f, true).snapLabelDown());
        sendTab = addRenderableWidget(new ThreeStateButton(CX + SEND_TAB[0], SEND_TAB[1], SEND_TAB[2], SEND_TAB[3],
                Component.translatable("gui.resourceful_refinement.glare_transceiver.tab.send"), ButtonStyle.DURASTEEL,
                () -> setTransceiverMode(ChromaticTransceiverMode.SEND)).label(0.75f, true).snapLabelDown());

        // One number field per visible RECEIVE row, rebound to whichever entry that row shows.
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int slot = row;
            EditBox field = new EditBox(font, CX + R_VALUE_X, ROW_TOP + row * ROW_HEIGHT + 1, R_VALUE_W, BUTTON_SIZE,
                    Component.translatable("gui.resourceful_refinement.glare_transceiver.threshold"));
            field.setMaxLength(7);
            field.setFilter(value -> value.isEmpty() || value.chars().allMatch(Character::isDigit));
            field.setResponder(value -> valueEdited(slot, value));
            valueFields[row] = addRenderableWidget(field);
        }
        modeButton = addRenderableWidget(new ThreeStateButton(CX + LOGIC_BUTTON[0], LOGIC_BUTTON[1], LOGIC_BUTTON[2], LOGIC_BUTTON[3],
                modeLabel(), ButtonStyle.GREY_SLATE, this::cycleMode));
        addRenderableWidget(new HoverTintButton(CX + CLOSE[0], CLOSE[1], CLOSE[2], CLOSE[3],
                Component.translatable("gui.resourceful_refinement.telemetry_terminal.close"), 0x40FFFFFF, this::onClose));
        scrollBar = addRenderableWidget(new VerticalScrollBar(CX + SCROLL[0], SCROLL[1], SCROLL[2], SCROLL[3],
                listRowCount(), VISIBLE_ROWS, currentOffset(), this::setScrollOffset)
                .withStyle(false, 0xFF8E8E8E, 0xFFC4C4C4, 1));
        updateRows();
    }

    private GlareNetworkGuiData networkSnapshot() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return GlareNetworkSnapshot.EMPTY;
        BlockEntity blockEntity = minecraft.level.getBlockEntity(menu.getBlockPos());
        return blockEntity instanceof GlareNetworkSnapshotProvider provider
                ? provider.getSyncedGlareNetworkSnapshot() : GlareNetworkSnapshot.EMPTY;
    }

    // --- Mode / list state ------------------------------------------------------------------------------------

    private void setTransceiverMode(ChromaticTransceiverMode next) {
        if (transceiverMode == next) return;
        transceiverMode = next;
        pickerFilter = -1;
        draggingFilter = -1;
        refreshScrollBar();
        updateRows();
    }

    private int entryCount() {
        return sending() ? sendFilters.size() : receiveFilters.size();
    }

    private int maxEntries() {
        return sending() ? RedstoneThresholdFilter.MAX_FILTERS : ColourChargeFilter.MAX_FILTERS;
    }

    /** Rows in the list for the current mode: its entries plus the + row while there is room. */
    private int listRowCount() {
        return entryCount() + (entryCount() < maxEntries() ? 1 : 0);
    }

    private int currentOffset() {
        return sending() ? sendOffset : receiveOffset;
    }

    private void refreshScrollBar() {
        if (scrollBar == null) return;
        int offset = currentOffset();
        scrollBar.setTotalItems(listRowCount());
        scrollBar.setOffset(offset);
        if (sending()) sendOffset = scrollBar.getOffset(); else receiveOffset = scrollBar.getOffset();
        updateRows();
    }

    private void setScrollOffset(int offset) {
        if (sending()) sendOffset = offset; else receiveOffset = offset;
        updateRows();
    }

    private void updateRows() {
        boolean receiving = !sending();
        receiveTab.setToggled(receiving);
        sendTab.setToggled(!receiving);
        modeButton.visible = receiving;
        bindingFields = true;
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = receiveOffset + row;
            boolean show = receiving && index < receiveFilters.size()
                    && receiveFilters.get(index).kind() == ColourChargeFilter.Kind.MAGNITUDE;
            EditBox field = valueFields[row];
            field.visible = show;
            if (!show && field.isFocused()) field.setFocused(false);
            if (show && valueFieldEntry[row] != index) field.setValue(Integer.toString(receiveFilters.get(index).threshold()));
            if (show && !field.isFocused()) field.setValue(Integer.toString(receiveFilters.get(index).threshold()));
            valueFieldEntry[row] = show ? index : -1;
        }
        bindingFields = false;
    }

    private void valueEdited(int slot, String value) {
        int index = valueFieldEntry[slot];
        if (bindingFields || index < 0 || index >= receiveFilters.size()) return;
        int threshold;
        try {
            threshold = value.isEmpty() ? 0 : Math.min(Integer.parseInt(value), ColourChargeFilter.MAX_THRESHOLD);
        } catch (NumberFormatException ignored) {
            threshold = ColourChargeFilter.MAX_THRESHOLD;
        }
        receiveFilters.set(index, receiveFilters.get(index).withThreshold(threshold));
    }

    // --- Edits ------------------------------------------------------------------------------------------------

    private void cycleMode() {
        GlareLogicMode[] values = GlareLogicMode.values();
        mode = values[(mode.ordinal() + 1) % values.length];
        modeButton.setMessage(modeLabel());
    }

    private Component modeLabel() {
        return Component.translatable("gui.resourceful_refinement.glare_transceiver.mode", mode.name());
    }

    private void addEntry() {
        if (entryCount() >= maxEntries()) return;
        if (sending()) sendFilters.add(RedstoneThresholdFilter.DEFAULT);
        else receiveFilters.add(ColourChargeFilter.DEFAULT);
        refreshScrollBar();
        // Keep the new row (and the + row under it) in view.
        scrollBar.setOffset(listRowCount() - VISIBLE_ROWS);
        click();
    }

    private void removeEntry(int index) {
        if (sending()) sendFilters.remove(index); else receiveFilters.remove(index);
        pickerFilter = -1;
        for (EditBox field : valueFields) field.setFocused(false);
        refreshScrollBar();
        click();
    }

    private void setFilterPowerFromMouse(int index, double mouseX) {
        float t = (float) ((mouseX - (CX + SLIDER_X + 1)) / (SLIDER_W - 2));
        int power = Mth.clamp(Math.round(t * RedstoneThresholdFilter.MAX_POWER), 0, RedstoneThresholdFilter.MAX_POWER);
        sendFilters.set(index, sendFilters.get(index).withPower(power));
    }

    private static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    // --- Saving -----------------------------------------------------------------------------------------------

    /** Sends the edited configuration. Called once when the screen goes away, however it was closed. */
    private void sendConfiguration() {
        if (sent) return;
        sent = true;
        PacketDistributor.sendToServer(new ConfigureGlareTransceiverPayload(menu.getBlockPos(), transceiverMode, mode,
                List.copyOf(receiveFilters), List.copyOf(sendFilters)));
    }

    @Override
    public void removed() {
        sendConfiguration();
        super.removed();
    }

    // --- Input ------------------------------------------------------------------------------------------------

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE && pickerFilter >= 0) {
            pickerFilter = -1;
            return true;
        }
        // Keep typing in a number field from triggering the inventory key and closing the screen.
        if (keyCode != GLFW.GLFW_KEY_ESCAPE && getFocused() instanceof EditBox box && box.isFocused()) {
            return box.keyPressed(keyCode, scanCode, modifiers) || box.canConsumeInput();
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    protected boolean panelMouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (pickerFilter >= 0) return true;
        boolean overList = mouseX >= CX + LIST[0] && mouseX < CX + SCROLL[0] + SCROLL[2]
                && mouseY >= LIST[1] && mouseY < LIST[1] + LIST[3];
        if (overList && scrollBar != null && scrollBar.scrollBy(-(int) Math.signum(scrollY))) return true;
        return super.panelMouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    protected boolean panelMouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingFilter >= 0 && draggingFilter < sendFilters.size()) {
            setFilterPowerFromMouse(draggingFilter, mouseX);
            return true;
        }
        if (scrollBar != null && scrollBar.isDraggingThumb() && scrollBar.mouseDragged(mouseX, mouseY, button, dragX, dragY)) return true;
        return super.panelMouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    protected boolean panelMouseReleased(double mouseX, double mouseY, int button) {
        if (draggingFilter >= 0) {
            draggingFilter = -1;
            return true;
        }
        if (scrollBar != null && scrollBar.isDraggingThumb() && scrollBar.mouseReleased(mouseX, mouseY, button)) return true;
        return super.panelMouseReleased(mouseX, mouseY, button);
    }

    @Override
    protected boolean panelMouseClicked(double mouseX, double mouseY, int button) {
        // The colour picker is modal: a click either picks a swatch or dismisses it.
        if (pickerFilter >= 0) {
            DyeColor picked = pickerSwatchAt(mouseX, mouseY);
            if (picked != null) {
                applyPickedColour(picked);
                click();
            }
            pickerFilter = -1;
            return true;
        }
        if (powerTerminal != null && powerTerminal.mouseClicked(mouseX, mouseY, button)) return true;
        if (button == 0 && rowClicked(mouseX, mouseY)) return true;
        return super.panelMouseClicked(mouseX, mouseY, button);
    }

    private boolean rowClicked(double mouseX, double mouseY) {
        if (mouseX < CX + LIST[0] || mouseX >= CX + LIST[0] + LIST[2] || mouseY < ROW_TOP || mouseY >= ROW_TOP + VISIBLE_ROWS * ROW_HEIGHT) {
            return false;
        }
        int row = (int) ((mouseY - ROW_TOP) / ROW_HEIGHT);
        int index = currentOffset() + row;
        int rowY = ROW_TOP + row * ROW_HEIGHT;
        if (index < entryCount()) {
            if (inside(mouseX, mouseY, CX + DELETE_X, rowY + (ROW_HEIGHT - DELETE_SIZE) / 2, DELETE_SIZE, DELETE_SIZE)) {
                removeEntry(index);
                return true;
            }
            return sending() ? sendRowClicked(index, rowY, mouseX, mouseY) : receiveRowClicked(index, rowY, mouseX, mouseY);
        }
        if (index == entryCount() && entryCount() < maxEntries()
                && inside(mouseX, mouseY, CX + ADD_X, rowY + 2, ADD_W, ROW_HEIGHT - 4)) {
            addEntry();
            return true;
        }
        return false;
    }

    private boolean receiveRowClicked(int index, int rowY, double mouseX, double mouseY) {
        ColourChargeFilter filter = receiveFilters.get(index);
        int y = rowY + 1;
        if (inside(mouseX, mouseY, CX + R_COLOUR_X, y, BUTTON_SIZE, BUTTON_SIZE)) {
            openPicker(index, PickerTarget.RECEIVE_COLOUR, R_COLOUR_X, rowY);
            click();
            return true;
        }
        if (inside(mouseX, mouseY, CX + R_COMPARISON_X, y, R_COMPARISON_W, BUTTON_SIZE)) {
            receiveFilters.set(index, filter.withComparison(RedstoneThresholdFilter.nextComparison(filter.comparison(), hasShiftDown())));
            click();
            return true;
        }
        if (inside(mouseX, mouseY, CX + R_KIND_X, y, BUTTON_SIZE, BUTTON_SIZE)) {
            receiveFilters.set(index, filter.withKind(filter.kind() == ColourChargeFilter.Kind.MAGNITUDE
                    ? ColourChargeFilter.Kind.COMPARISON : ColourChargeFilter.Kind.MAGNITUDE));
            updateRows();
            click();
            return true;
        }
        if (filter.kind() == ColourChargeFilter.Kind.COMPARISON && inside(mouseX, mouseY, CX + R_VALUE_X, y, BUTTON_SIZE, BUTTON_SIZE)) {
            openPicker(index, PickerTarget.RECEIVE_OTHER, R_VALUE_X, rowY);
            click();
            return true;
        }
        // Let the number field (a real widget) take clicks on itself.
        return !inside(mouseX, mouseY, CX + R_VALUE_X, y, R_VALUE_W, BUTTON_SIZE);
    }

    private boolean sendRowClicked(int index, int rowY, double mouseX, double mouseY) {
        RedstoneThresholdFilter filter = sendFilters.get(index);
        if (inside(mouseX, mouseY, CX + SLIDER_X, rowY + (ROW_HEIGHT - SLIDER_H) / 2 - 2, SLIDER_W, SLIDER_H + 4)) {
            draggingFilter = index;
            setFilterPowerFromMouse(index, mouseX);
            return true;
        }
        if (inside(mouseX, mouseY, CX + SEND_COMPARISON_X, rowY + 1, SEND_COMPARISON_W, BUTTON_SIZE)) {
            sendFilters.set(index, filter.withComparison(RedstoneThresholdFilter.nextComparison(filter.comparison(), hasShiftDown())));
            click();
            return true;
        }
        if (inside(mouseX, mouseY, CX + COLOUR_SLOT_X, rowY + 1, BUTTON_SIZE, BUTTON_SIZE)) {
            openPicker(index, PickerTarget.SEND_COLOUR, COLOUR_SLOT_X, rowY);
            click();
            return true;
        }
        return true;
    }

    private void openPicker(int index, PickerTarget target, int slotX, int rowY) {
        pickerFilter = index;
        pickerTarget = target;
        // Pop out beside the slot (left if there's room, else right), kept inside the transceiver panel.
        int left = CX + slotX - PICKER_SIZE - 2;
        int x = left >= CX + 4 ? left : CX + slotX + BUTTON_SIZE + 2;
        pickerX = Mth.clamp(x, CX + 4, CX + CONFIG_WIDTH - PICKER_SIZE - 4);
        pickerY = Mth.clamp(rowY + 1, 4, CONFIG_HEIGHT - PICKER_SIZE - 4);
    }

    private DyeColor pickerCurrent() {
        return switch (pickerTarget) {
            case SEND_COLOUR -> pickerFilter < sendFilters.size() ? sendFilters.get(pickerFilter).colour() : null;
            case RECEIVE_COLOUR -> pickerFilter < receiveFilters.size() ? receiveFilters.get(pickerFilter).colour() : null;
            case RECEIVE_OTHER -> pickerFilter < receiveFilters.size() ? receiveFilters.get(pickerFilter).otherColour() : null;
        };
    }

    private void applyPickedColour(DyeColor picked) {
        switch (pickerTarget) {
            case SEND_COLOUR -> { if (pickerFilter < sendFilters.size()) sendFilters.set(pickerFilter, sendFilters.get(pickerFilter).withColour(picked)); }
            case RECEIVE_COLOUR -> { if (pickerFilter < receiveFilters.size()) receiveFilters.set(pickerFilter, receiveFilters.get(pickerFilter).withColour(picked)); }
            case RECEIVE_OTHER -> { if (pickerFilter < receiveFilters.size()) receiveFilters.set(pickerFilter, receiveFilters.get(pickerFilter).withOtherColour(picked)); }
        }
    }

    private DyeColor pickerSwatchAt(double mouseX, double mouseY) {
        DyeColor[] colours = DyeColor.values();
        for (int i = 0; i < colours.length; i++) {
            int sx = pickerX + PICKER_PAD + (i % PICKER_COLUMNS) * (PICKER_SWATCH + PICKER_GAP);
            int sy = pickerY + PICKER_PAD + (i / PICKER_COLUMNS) * (PICKER_SWATCH + PICKER_GAP);
            if (inside(mouseX, mouseY, sx, sy, PICKER_SWATCH, PICKER_SWATCH)) return colours[i];
        }
        return null;
    }

    private static boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }

    // --- Rendering --------------------------------------------------------------------------------------------

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        if (powerTerminal != null) powerTerminal.render(graphics, font, mouseX, mouseY);
        RenderSystem.enableBlend();
        graphics.blit(BACKGROUND, CX, 0, 0, 0, CONFIG_WIDTH, CONFIG_HEIGHT, TEXTURE_SIZE, TEXTURE_SIZE);
        RenderSystem.disableBlend();

        // Row hover backing, beneath the row widgets
        int rows = Math.min(VISIBLE_ROWS, listRowCount() - currentOffset());
        for (int row = 0; row < rows; row++) {
            int y = ROW_TOP + row * ROW_HEIGHT;
            if (pickerFilter < 0 && mouseX >= CX + LIST[0] && mouseX < CX + LIST[0] + LIST[2] && mouseY >= y && mouseY < y + ROW_HEIGHT) {
                graphics.fill(CX + LIST[0], y, CX + LIST[0] + LIST[2], y + ROW_HEIGHT, ROW_HOVER);
            }
        }
    }

    @Override
    protected void renderPanelForeground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        float body = PanelText.snap(graphics, 1f);
        float small = PanelText.snap(graphics, 0.75f);
        int hoverX = pickerFilter >= 0 ? Integer.MIN_VALUE : mouseX;

        PanelText.draw(graphics, font, title, CX + TITLE_BOX[0] + 4, centredY(TITLE_BOX, body), TEXT, false, body);
        if (sending()) renderSendPanel(graphics, hoverX, mouseY, body, small);
        else renderReceivePanel(graphics, hoverX, mouseY, small);
        renderAddRow(graphics, hoverX, mouseY);
        renderLiveCharges(graphics, small);
        if (pickerFilter >= 0) renderPicker(graphics, mouseX, mouseY);
    }

    private void renderReceivePanel(GuiGraphics graphics, int mouseX, int mouseY, float small) {
        drawCentredInBox(graphics, Component.translatable("gui.resourceful_refinement.glare_transceiver.filters"), FILTERS_LABEL_BOX, small);
        drawCentredInBox(graphics, Component.literal(receiveFilters.size() + "/" + ColourChargeFilter.MAX_FILTERS), PAGE_LABEL_BOX, small);
        drawCentredInBox(graphics, Component.translatable("gui.resourceful_refinement.glare_transceiver.logic"), LOGIC_LABEL_BOX, small);

        int[] charges = new int[DyeColor.values().length];
        for (DyeColor colour : DyeColor.values()) charges[colour.ordinal()] = menu.getColourCharge(colour);
        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = receiveOffset + row;
            if (index >= receiveFilters.size()) break;
            renderReceiveRow(graphics, receiveFilters.get(index), ROW_TOP + row * ROW_HEIGHT, charges, mouseX, mouseY, small);
        }
    }

    private void renderReceiveRow(GuiGraphics graphics, ColourChargeFilter filter, int rowY, int[] charges,
                                  int mouseX, int mouseY, float small) {
        int y = rowY + 1;
        int dye = 0xFF000000 | filter.colour().getTextureDiffuseColor();
        boolean matching = filter.matches(charges);
        if (matching) graphics.fill(CX + LIST[0], rowY + 2, CX + LIST[0] + 2, rowY + ROW_HEIGHT - 2, dye);

        drawColourSlot(graphics, CX + R_COLOUR_X, y, filter.colour(), inside(mouseX, mouseY, CX + R_COLOUR_X, y, BUTTON_SIZE, BUTTON_SIZE));

        // Colour name, smaller than before and shrunk further if it still wouldn't fit.
        Component name = Component.translatable("color.minecraft." + filter.colour().getName());
        float nameScale = font.width(name) * small > R_NAME_W
                ? PanelText.snapDown(graphics, R_NAME_W / (float) font.width(name)) : small;
        PanelText.draw(graphics, font, name, CX + R_NAME_X, Math.round(rowY + ROW_HEIGHT / 2f - 7 * nameScale / 2f),
                matching ? TEXT : TEXT_LABEL, false, nameScale);

        drawSymbolButton(graphics, CX + R_COMPARISON_X, y, R_COMPARISON_W, filter.comparison().symbol(),
                inside(mouseX, mouseY, CX + R_COMPARISON_X, y, R_COMPARISON_W, BUTTON_SIZE));

        // Magnitude / comparison toggle: "#" for a number, or a pair of swatches for colour-vs-colour.
        boolean kindHot = inside(mouseX, mouseY, CX + R_KIND_X, y, BUTTON_SIZE, BUTTON_SIZE);
        boolean magnitude = filter.kind() == ColourChargeFilter.Kind.MAGNITUDE;
        drawSymbolButton(graphics, CX + R_KIND_X, y, BUTTON_SIZE, magnitude ? "#" : "", kindHot);
        if (!magnitude) {
            int kx = CX + R_KIND_X + 3, ky = y + 4;
            graphics.fill(kx - 1, ky - 1, kx + 10, ky + 8, 0xFF0B0B0B);
            graphics.fill(kx, ky, kx + 4, ky + 7, dye);
            graphics.fill(kx + 5, ky, kx + 9, ky + 7, 0xFF000000 | filter.otherColour().getTextureDiffuseColor());
        }
        if (kindHot) {
            setTooltipForNextRenderPass(Component.translatable(magnitude
                    ? "gui.resourceful_refinement.glare_transceiver.kind.magnitude"
                    : "gui.resourceful_refinement.glare_transceiver.kind.comparison"));
        }

        if (!magnitude) {
            drawColourSlot(graphics, CX + R_VALUE_X, y, filter.otherColour(), inside(mouseX, mouseY, CX + R_VALUE_X, y, BUTTON_SIZE, BUTTON_SIZE));
        }
        drawDelete(graphics, rowY, mouseX, mouseY);
    }

    private void renderSendPanel(GuiGraphics graphics, int mouseX, int mouseY, float body, float small) {
        int input = menu.getInputPower();
        drawCentredInBox(graphics, Component.translatable("gui.resourceful_refinement.glare_transceiver.redstone_filters"), FILTERS_LABEL_BOX, small);
        drawCentredInBox(graphics, Component.literal(sendFilters.size() + "/" + RedstoneThresholdFilter.MAX_FILTERS), PAGE_LABEL_BOX, small);
        drawCentredInBox(graphics, Component.translatable("gui.resourceful_refinement.glare_transceiver.input_power"), LOGIC_LABEL_BOX, small);

        // Live redstone input, as a sunk redstone meter in place of the logic-gate button.
        int bx = CX + LOGIC_BUTTON[0], by = LOGIC_BUTTON[1];
        RenderSystem.enableBlend();
        CommonSqrButtonTextures.GREY_SLATE_BUTTON_TOGGLED.renderNineSlice(graphics, bx, by, LOGIC_BUTTON[2], LOGIC_BUTTON[3]);
        RenderSystem.disableBlend();
        drawRedstoneFill(graphics, bx + 2, by + 2, Math.round((LOGIC_BUTTON[2] - 4) * input / 15f), LOGIC_BUTTON[3] - 4);
        PanelText.drawCentered(graphics, font, Component.literal(Integer.toString(input)), bx + LOGIC_BUTTON[2] / 2f,
                Math.round(by + LOGIC_BUTTON[3] / 2f - 7 * body / 2f), 0xFFFFFFFF, true, body);

        for (int row = 0; row < VISIBLE_ROWS; row++) {
            int index = sendOffset + row;
            if (index >= sendFilters.size()) break;
            renderSendRow(graphics, sendFilters.get(index), index, ROW_TOP + row * ROW_HEIGHT, input, mouseX, mouseY, small);
        }
    }

    private void renderSendRow(GuiGraphics graphics, RedstoneThresholdFilter filter, int index, int rowY, int input,
                               int mouseX, int mouseY, float small) {
        boolean matching = filter.matches(input);
        int dye = 0xFF000000 | filter.colour().getTextureDiffuseColor();
        // Lit marker: this row is currently contributing charge.
        if (matching) graphics.fill(CX + LIST[0], rowY + 2, CX + LIST[0] + 2, rowY + ROW_HEIGHT - 2, dye);

        PanelText.drawCentered(graphics, font, Component.literal(Integer.toString(filter.power())), CX + POWER_LABEL_X + POWER_LABEL_W / 2f,
                Math.round(rowY + ROW_HEIGHT / 2f - 7 * small / 2f), matching ? TEXT : TEXT_LABEL, false, small);

        // Redstone slider: dark well, redstone fill from the left, bright handle at the fill edge.
        int sx = CX + SLIDER_X, sy = rowY + (ROW_HEIGHT - SLIDER_H) / 2;
        graphics.fill(sx, sy, sx + SLIDER_W, sy + SLIDER_H, 0xFF0B0B0B);
        graphics.fill(sx + 1, sy + 1, sx + SLIDER_W - 1, sy + SLIDER_H - 1, 0xFF2A1212);
        int fillW = Math.round((SLIDER_W - 2) * filter.power() / (float) RedstoneThresholdFilter.MAX_POWER);
        drawRedstoneFill(graphics, sx + 1, sy + 1, fillW, SLIDER_H - 2);
        boolean sliderHot = draggingFilter == index || inside(mouseX, mouseY, sx, sy - 2, SLIDER_W, SLIDER_H + 4);
        int handleX = Mth.clamp(sx + 1 + fillW - 1, sx + 1, sx + SLIDER_W - 2);
        graphics.fill(handleX, sy, handleX + 1, sy + SLIDER_H, sliderHot ? 0xFFFFFFFF : 0xFFFFB0A0);

        int cy = rowY + 1;
        drawSymbolButton(graphics, CX + SEND_COMPARISON_X, cy, SEND_COMPARISON_W, filter.comparison().symbol(),
                inside(mouseX, mouseY, CX + SEND_COMPARISON_X, cy, SEND_COMPARISON_W, BUTTON_SIZE));
        drawColourSlot(graphics, CX + COLOUR_SLOT_X, cy, filter.colour(), inside(mouseX, mouseY, CX + COLOUR_SLOT_X, cy, BUTTON_SIZE, BUTTON_SIZE));
        drawDelete(graphics, rowY, mouseX, mouseY);
    }

    private void renderAddRow(GuiGraphics graphics, int mouseX, int mouseY) {
        int row = entryCount() - currentOffset();
        if (entryCount() >= maxEntries() || row < 0 || row >= VISIBLE_ROWS) return;
        int rowY = ROW_TOP + row * ROW_HEIGHT;
        boolean hovered = inside(mouseX, mouseY, CX + ADD_X, rowY + 2, ADD_W, ROW_HEIGHT - 4);
        RenderSystem.enableBlend();
        (hovered ? CommonSqrButtonTextures.GREY_SLATE_BUTTON_HIGHLIGHTED : CommonSqrButtonTextures.GREY_SLATE_BUTTON)
                .renderNineSlice(graphics, CX + ADD_X, rowY + 2, ADD_W, ROW_HEIGHT - 4);
        RenderSystem.disableBlend();
        PanelText.drawCentered(graphics, font, Component.literal("+"), CX + ADD_X + ADD_W / 2f,
                Math.round(rowY + ROW_HEIGHT / 2f - 7 / 2f), 0xFFFFFFFF, true, 1f);
    }

    private void drawSymbolButton(GuiGraphics graphics, int x, int y, int width, String symbol, boolean hot) {
        RenderSystem.enableBlend();
        (hot ? CommonSqrButtonTextures.GREY_BORDERLESS_BUTTON_HIGHLIGHTED : CommonSqrButtonTextures.GREY_BORDERLESS_BUTTON)
                .renderNineSlice(graphics, x, y, width, BUTTON_SIZE);
        RenderSystem.disableBlend();
        if (!symbol.isEmpty()) {
            PanelText.drawCentered(graphics, font, Component.literal(symbol), x + width / 2f,
                    Math.round(y + BUTTON_SIZE / 2f - 3.5f), 0xFFFFFFFF, true, 1f);
        }
    }

    private void drawColourSlot(GuiGraphics graphics, int x, int y, DyeColor colour, boolean hot) {
        RenderSystem.enableBlend();
        (hot ? CommonSqrButtonTextures.GREY_SLATE_BUTTON_HIGHLIGHTED : CommonSqrButtonTextures.GREY_SLATE_BUTTON_TOGGLED)
                .renderNineSlice(graphics, x, y, BUTTON_SIZE, BUTTON_SIZE);
        RenderSystem.disableBlend();
        graphics.fill(x + 3, y + 3, x + BUTTON_SIZE - 3, y + BUTTON_SIZE - 3, 0xFF000000 | colour.getTextureDiffuseColor());
    }

    /** Small dark-grey delete button at the right of a row. */
    private void drawDelete(GuiGraphics graphics, int rowY, int mouseX, int mouseY) {
        int dy = rowY + (ROW_HEIGHT - DELETE_SIZE) / 2;
        boolean hot = inside(mouseX, mouseY, CX + DELETE_X, dy, DELETE_SIZE, DELETE_SIZE);
        RenderSystem.enableBlend();
        (hot ? CommonSqrButtonTextures.GREY_SLATE_BUTTON_HIGHLIGHTED : CommonSqrButtonTextures.GREY_SLATE_BUTTON)
                .renderNineSlice(graphics, CX + DELETE_X, dy, DELETE_SIZE, DELETE_SIZE);
        RenderSystem.disableBlend();
        PanelText.drawCentered(graphics, font, Component.literal("x"), CX + DELETE_X + DELETE_SIZE / 2f, dy + 1, 0xFFFFFFFF, false, 1f);
    }

    /** Fills a strip with the redstone block texture, tiled in 16px pieces (no UV wrapping needed). */
    private static void drawRedstoneFill(GuiGraphics graphics, int x, int y, int width, int height) {
        if (width <= 0 || height <= 0) return;
        for (int offset = 0; offset < width; offset += 16) {
            int w = Math.min(16, width - offset);
            graphics.blit(REDSTONE, x + offset, y, 0, 0, w, Math.min(16, height), 16, 16);
        }
    }

    private void renderPicker(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 300);
        RenderSystem.enableBlend();
        CommonSqrButtonTextures.GREY_SLATE_BUTTON.renderNineSlice(graphics, pickerX, pickerY, PICKER_SIZE, PICKER_SIZE);
        RenderSystem.disableBlend();
        DyeColor current = pickerCurrent();
        DyeColor hovered = pickerSwatchAt(mouseX, mouseY);
        DyeColor[] colours = DyeColor.values();
        for (int i = 0; i < colours.length; i++) {
            int sx = pickerX + PICKER_PAD + (i % PICKER_COLUMNS) * (PICKER_SWATCH + PICKER_GAP);
            int sy = pickerY + PICKER_PAD + (i / PICKER_COLUMNS) * (PICKER_SWATCH + PICKER_GAP);
            boolean ring = colours[i] == current || colours[i] == hovered;
            graphics.fill(sx - 1, sy - 1, sx + PICKER_SWATCH + 1, sy + PICKER_SWATCH + 1, ring ? 0xFFFFFFFF : 0xFF0B0B0B);
            graphics.fill(sx, sy, sx + PICKER_SWATCH, sy + PICKER_SWATCH, 0xFF000000 | colours[i].getTextureDiffuseColor());
        }
        graphics.pose().popPose();
        if (hovered != null) {
            setTooltipForNextRenderPass(Component.translatable("color.minecraft." + hovered.getName()));
        }
    }

    private void renderLiveCharges(GuiGraphics graphics, float small) {
        PanelText.draw(graphics, font, Component.translatable("gui.resourceful_refinement.glare_transceiver.live_charges"),
                CX + CHARGES_LABEL_X, CHARGES_LABEL_Y, TEXT_LABEL, false, small);
        DyeColor[] colours = DyeColor.values();
        for (int i = 0; i < colours.length; i++) {
            int x = CX + CHARGE_BOX_X[i % 8];
            int y = CHARGE_BOX_Y0 + (i / 8) * CHARGE_BOX_ROW_STEP;
            int charge = menu.getColourCharge(colours[i]);
            Component text = Component.literal(Integer.toString(charge));
            float scale = Math.min(small, PanelText.snapDown(graphics, (CHARGE_BOX_W - 1f) / Math.max(1, font.width(text))));
            PanelText.drawCentered(graphics, font, text, x + CHARGE_BOX_W / 2f,
                    Math.round(y + CHARGE_BOX_H / 2f - 7 * scale / 2f), charge > 0 ? chargeColour(colours[i]) : TEXT_DIM, false, scale);
        }
    }

    private void drawCentredInBox(GuiGraphics graphics, Component text, int[] box, float maxScale) {
        // Shrink labels that would overrun their box (with a 2px margin each side).
        float scale = font.width(text) * maxScale > box[2] - 4
                ? PanelText.snapDown(graphics, (box[2] - 4f) / font.width(text)) : maxScale;
        PanelText.drawCentered(graphics, font, text, CX + box[0] + box[2] / 2f, centredY(box, scale), TEXT_LABEL, false, scale);
    }

    /** The dye's text colour, lifted for very dark dyes (e.g. black) so it stays readable on the dark boxes. */
    private static int chargeColour(DyeColor colour) {
        int rgb = colour.getTextColor();
        int brightest = Math.max((rgb >> 16) & 0xFF, Math.max((rgb >> 8) & 0xFF, rgb & 0xFF));
        return brightest < 0x50 ? 0xFF5E5E66 : 0xFF000000 | rgb;
    }

    private static float centredY(int[] box, float scale) {
        return Math.round(box[1] + box[3] / 2f - 7 * scale / 2f);
    }
}
