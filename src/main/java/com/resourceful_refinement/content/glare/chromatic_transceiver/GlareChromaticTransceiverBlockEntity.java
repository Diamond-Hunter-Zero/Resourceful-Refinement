package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.resourceful_refinement.content.glare.*;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * GLARE Chromatic Transceiver.
 * <ul>
 *     <li><b>RECEIVE</b>: tests the network's colour charges against a list of {@link ColourChargeFilter}s (each a
 *     fixed number or another colour's charge), combines them with the logic gate, and emits a full redstone signal
 *     while that passes.</li>
 *     <li><b>SEND</b>: reads the strongest redstone input on its non-lid faces and, for every
 *     {@link RedstoneThresholdFilter} that input satisfies, contributes one unit of that filter's colour charge to the
 *     network (a Lux-free {@link IGlareColourSource}). Re-evaluated whenever the input changes, the filters are set,
 *     or the transceiver loads.</li>
 * </ul>
 */
public class GlareChromaticTransceiverBlockEntity extends GlareNodeBlockEntity
        implements IGlareReceiver, IGlareColourSource, MenuProvider {
    public static final int MAX_LINK_COUNT = 1;
    public static final int DISABLED_FILTER = -1;
    public static final int MAX_THRESHOLD = 1_000_000;
    private static final int COLOURS = DyeColor.values().length;

    // RECEIVE
    private final List<ColourChargeFilter> receiveFilters = new ArrayList<>();
    private GlareLogicMode logicMode = GlareLogicMode.AND;
    private boolean outputPowered;

    // SEND
    private final List<RedstoneThresholdFilter> sendFilters = new ArrayList<>();
    private final int[] sendCharges = new int[COLOURS];
    private int inputPower;

    private ChromaticTransceiverMode mode = ChromaticTransceiverMode.RECEIVE;
    private GlareOperationStatus status = GlareOperationStatus.ONLINE;

    public GlareChromaticTransceiverBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.GLARE_CHROMATIC_TRANSCEIVER_BE.get(), pos, state, MAX_LINK_COUNT);
    }

    @Override
    public void onLoad() {
        super.onLoad();
        // Saved charges were already published to the network on load; re-read the live input in case it changed.
        if (level != null && !level.isClientSide && getBlockState().getBlock() instanceof GlareChromaticTransceiverBlock block) {
            block.scheduleInputCheck(level, worldPosition, getBlockState());
        }
    }

    // --- IGlareReceiver / IGlareColourSource ------------------------------------------------------------------

    @Override
    public int getAllocatedLux() {
        return 0;
    }

    @Override
    public GlareOperationStatus getGlareOperationStatus() {
        return status;
    }

    @Override
    public void setGlareOperationStatus(GlareOperationStatus status) {
        this.status = status;
        pushGlareState();
        syncToClient();
    }

    @Override
    public void applyGlareOperationStatusFromNetwork(GlareOperationStatus status) {
        this.status = status;
        updateOutput();
    }

    @Override
    public int[] getColourChargeOutput() {
        return mode == ChromaticTransceiverMode.SEND ? sendCharges.clone() : new int[COLOURS];
    }

    // --- Accessors --------------------------------------------------------------------------------------------

    public ChromaticTransceiverMode getMode() { return mode; }
    public List<ColourChargeFilter> getReceiveFilters() { return List.copyOf(receiveFilters); }
    public GlareLogicMode getLogicMode() { return logicMode; }
    public boolean isOutputPowered() { return mode == ChromaticTransceiverMode.RECEIVE && outputPowered; }
    public int getNetworkColourCharge(DyeColor colour) { return getSyncedColourCharge(colour); }
    public List<RedstoneThresholdFilter> getSendFilters() { return List.copyOf(sendFilters); }
    public int getInputPower() { return inputPower; }
    /** Charge this transceiver is currently adding to the network, per colour (SEND mode). */
    public int getSendCharge(DyeColor colour) { return mode == ChromaticTransceiverMode.SEND ? sendCharges[colour.ordinal()] : 0; }

    // --- Configuration ----------------------------------------------------------------------------------------

    public void applyConfiguration(ChromaticTransceiverMode requestedMode, GlareLogicMode logic,
                                   List<ColourChargeFilter> requestedReceiveFilters, List<RedstoneThresholdFilter> requestedFilters) {
        logicMode = logic;
        receiveFilters.clear();
        for (int i = 0; i < Math.min(requestedReceiveFilters.size(), ColourChargeFilter.MAX_FILTERS); i++) {
            receiveFilters.add(requestedReceiveFilters.get(i));
        }
        sendFilters.clear();
        for (int i = 0; i < Math.min(requestedFilters.size(), RedstoneThresholdFilter.MAX_FILTERS); i++) {
            sendFilters.add(requestedFilters.get(i));
        }
        setMode(requestedMode);
        if (mode == ChromaticTransceiverMode.SEND) evaluateRedstoneInput();
        else updateOutput();
        setChanged();
        syncToClient();
    }

    private void setMode(ChromaticTransceiverMode requested) {
        if (requested == mode) return;
        mode = requested;
        // Leaving RECEIVE drops any redstone output; leaving SEND withdraws this transceiver's charge.
        outputPowered = false;
        Arrays.fill(sendCharges, 0);
        inputPower = 0;
        updateBlockState();
        notifyRedstoneNeighbours();
        pushGlareState();
    }

    // --- SEND -------------------------------------------------------------------------------------------------

    /** Re-reads the redstone input and republishes this transceiver's colour charge if the matching set changed. */
    public void evaluateRedstoneInput() {
        if (level == null || level.isClientSide || mode != ChromaticTransceiverMode.SEND) return;
        int power = GlareChromaticTransceiverBlock.readInputPower(level, worldPosition, getBlockState());
        int[] charges = new int[COLOURS];
        for (RedstoneThresholdFilter filter : sendFilters) {
            if (filter.matches(power)) charges[filter.colour().ordinal()]++;
        }
        boolean powerChanged = power != inputPower;
        boolean chargesChanged = !Arrays.equals(charges, sendCharges);
        inputPower = power;
        if (chargesChanged) {
            System.arraycopy(charges, 0, sendCharges, 0, COLOURS);
            pushGlareState();
        }
        if (powerChanged || chargesChanged) {
            updateBlockState();
            setChanged();
            syncToClient();
        }
    }

    // --- RECEIVE ----------------------------------------------------------------------------------------------

    @Override
    public void onGlareNetworkChanged(ServerLevel level, java.util.UUID networkId) {
        super.onGlareNetworkChanged(level, networkId);
        updateOutput();
    }

    @Override
    public void onGlareLinksChanged(ServerLevel level) {
        super.onGlareLinksChanged(level);
        updateOutput();
    }

    private void updateOutput() {
        if (mode != ChromaticTransceiverMode.RECEIVE) return;
        int[] charges = new int[COLOURS];
        for (DyeColor colour : DyeColor.values()) charges[colour.ordinal()] = getNetworkColourCharge(colour);
        boolean powered = matchesFilters(logicMode, receiveFilters, charges);
        if (powered == outputPowered) {
            return;
        }
        outputPowered = powered;
        setChanged();
        if (level != null && !level.isClientSide) {
            updateBlockState();
            notifyRedstoneNeighbours();
            syncToClient();
        }
    }

    // --- Shared -----------------------------------------------------------------------------------------------

    /** Keeps the MODE / POWERED block state (models and textures) in step with this block entity. */
    private void updateBlockState() {
        if (level == null || level.isClientSide) return;
        BlockState state = getBlockState();
        if (!state.hasProperty(GlareChromaticTransceiverBlock.MODE)) return;
        boolean powered = mode == ChromaticTransceiverMode.RECEIVE ? outputPowered : inputPower > 0;
        BlockState next = state.setValue(GlareChromaticTransceiverBlock.MODE, mode).setValue(GlareChromaticTransceiverBlock.POWERED, powered);
        if (next != state) level.setBlock(worldPosition, next, Block.UPDATE_CLIENTS);
    }

    private void notifyRedstoneNeighbours() {
        if (level == null || level.isClientSide) return;
        Block block = getBlockState().getBlock();
        level.updateNeighborsAt(worldPosition, block);
    }

    /** RECEIVE output: combines every entry's result with the logic gate. No entries means no output. */
    public static boolean matchesFilters(GlareLogicMode mode, List<ColourChargeFilter> filters, int[] charges) {
        int matches = 0;
        for (ColourChargeFilter filter : filters) if (filter.matches(charges)) matches++;
        return combine(mode, filters.size(), matches);
    }

    private static boolean combine(GlareLogicMode mode, int enabled, int matches) {
        return enabled > 0 && switch (mode) {
            case AND -> matches == enabled;
            case OR -> matches > 0;
            case XOR -> matches == 1;
        };
    }

    /** Legacy per-colour form (one magnitude threshold per colour, {@link #DISABLED_FILTER} = off). */
    public static boolean matchesFilters(GlareLogicMode mode, int[] thresholds, int[] charges) {
        GlareComparison[] defaultComparisons = new GlareComparison[COLOURS];
        Arrays.fill(defaultComparisons, GlareComparison.GREATER_THAN_OR_EQUAL);
        return matchesFilters(mode, thresholds, defaultComparisons, charges);
    }

    public static boolean matchesFilters(GlareLogicMode mode, int[] thresholds, GlareComparison[] comparisons, int[] charges) {
        int enabled = 0;
        int matches = 0;
        for (int i = 0; i < COLOURS; i++) {
            int threshold = i < thresholds.length ? thresholds[i] : DISABLED_FILTER;
            if (threshold < 0) continue;
            enabled++;
            GlareComparison comparison = i < comparisons.length ? comparisons[i] : GlareComparison.GREATER_THAN_OR_EQUAL;
            if (i < charges.length && comparison.test(charges[i], threshold)) matches++;
        }
        return combine(mode, enabled, matches);
    }

    // --- Menu -------------------------------------------------------------------------------------------------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.resourceful_refinement.glare_chromatic_transceiver");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new GlareChromaticTransceiverMenu(id, inventory, this);
    }

    @Override
    public void writeClientSideData(AbstractContainerMenu menu, RegistryFriendlyByteBuf buf) {
        GlareChromaticTransceiverMenu.writeClientSideData(buf, this);
    }

    public boolean isWithinUsableDistance(Player player) {
        return player.distanceToSqr(worldPosition.getCenter()) <= 64.0;
    }

    // --- Persistence ------------------------------------------------------------------------------------------

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Mode", mode.name());
        ListTag receive = new ListTag();
        for (ColourChargeFilter filter : receiveFilters) receive.add(filter.save());
        tag.put("ReceiveFilters", receive);
        tag.putString("LogicMode", logicMode.name());
        tag.putString("Status", status.name());
        tag.putBoolean("OutputPowered", outputPowered);
        ListTag filters = new ListTag();
        for (RedstoneThresholdFilter filter : sendFilters) filters.add(filter.save());
        tag.put("SendFilters", filters);
        tag.putIntArray("SendCharges", sendCharges);
        tag.putInt("InputPower", inputPower);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        try { mode = ChromaticTransceiverMode.valueOf(tag.getString("Mode")); } catch (IllegalArgumentException ignored) { mode = ChromaticTransceiverMode.RECEIVE; }
        receiveFilters.clear();
        if (tag.contains("ReceiveFilters", Tag.TAG_LIST)) {
            ListTag receive = tag.getList("ReceiveFilters", Tag.TAG_COMPOUND);
            for (int i = 0; i < Math.min(receive.size(), ColourChargeFilter.MAX_FILTERS); i++) {
                receiveFilters.add(ColourChargeFilter.load(receive.getCompound(i)));
            }
        } else {
            // Older saves: one optional magnitude threshold per colour.
            int[] saved = tag.getIntArray("ColourThresholds");
            int[] savedComparisons = tag.getIntArray("ColourComparisons");
            DyeColor[] colours = DyeColor.values();
            for (int i = 0; i < Math.min(saved.length, COLOURS); i++) {
                if (saved[i] < 0) continue;
                GlareComparison comparison = GlareComparison.byOrdinal(i < savedComparisons.length ? savedComparisons[i] : 0);
                receiveFilters.add(new ColourChargeFilter(colours[i], comparison, ColourChargeFilter.Kind.MAGNITUDE, saved[i], colours[i]));
            }
        }
        try { logicMode = GlareLogicMode.valueOf(tag.getString("LogicMode")); } catch (IllegalArgumentException ignored) {}
        try { status = GlareOperationStatus.valueOf(tag.getString("Status")); } catch (IllegalArgumentException ignored) {}
        outputPowered = tag.getBoolean("OutputPowered");
        sendFilters.clear();
        ListTag filters = tag.getList("SendFilters", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(filters.size(), RedstoneThresholdFilter.MAX_FILTERS); i++) {
            sendFilters.add(RedstoneThresholdFilter.load(filters.getCompound(i)));
        }
        Arrays.fill(sendCharges, 0);
        int[] charges = tag.getIntArray("SendCharges");
        System.arraycopy(charges, 0, sendCharges, 0, Math.min(charges.length, COLOURS));
        inputPower = tag.getInt("InputPower");
    }


    // --- Tooltips ------------------------------------------------------------------------------------------
    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {

        addGlareNodeTooltipBase(tooltip, "Chromatic Transceiver");
        tooltip.addAll(colourChargeLines());
        return true;
    }

    private static final int CHARGES_PER_LINE = 8;

    /**
     * Network colour charges as space-separated "X█" entries: X (the count) in §7 grey, █ in the charge's colour.
     * Colours with no charge are skipped; at most {@link #CHARGES_PER_LINE} entries per line.
     */
    private List<Component> colourChargeLines() {
        List<Component> lines = new ArrayList<>();
        net.minecraft.network.chat.MutableComponent line = null;
        int onLine = 0;
        for (DyeColor colour : DyeColor.values()) {
            int charge = getNetworkColourCharge(colour);
            if (charge <= 0) continue;
            if (line == null || onLine == CHARGES_PER_LINE) {
                line = Component.literal(" ");
                lines.add(line);
                onLine = 0;
            }
            if (onLine > 0) line.append(" ");
            line.append(Component.literal(Integer.toString(charge)).withStyle(net.minecraft.ChatFormatting.GRAY));
            line.append(Component.literal("█").withColor(colour.getTextColor()));
            onLine++;
        }
        return lines;
    }
}
