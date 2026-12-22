package com.resourceful_refinement.content.glare.chromatic_transceiver;

import com.resourceful_refinement.content.glare.GlareComparison;
import com.resourceful_refinement.content.glare.GlareLogicMode;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public class GlareChromaticTransceiverMenu extends AbstractContainerMenu implements com.resourceful_refinement.content.gui.PowerTerminalViewer {
    private static final int COLOUR_COUNT = 16;
    /** Live data slots: 16 network colour charges, then the SEND-mode redstone input. */
    private static final int INPUT_POWER_SLOT = COLOUR_COUNT;
    private static final int DATA_SLOTS = COLOUR_COUNT + 1;

    private final BlockPos blockPos;
    private final ContainerLevelAccess access;
    private final ChromaticTransceiverMode initialTransceiverMode;
    private final List<ColourChargeFilter> initialReceiveFilters;
    private final GlareLogicMode initialMode;
    private final List<RedstoneThresholdFilter> initialSendFilters;
    private final ContainerData liveData;
    private BlockPos blockPosFromNetwork;

    public GlareChromaticTransceiverMenu(int id, Inventory inventory, GlareChromaticTransceiverBlockEntity blockEntity) {
        this(id, inventory, blockEntity, blockEntity.getMode(), blockEntity.getLogicMode(), blockEntity.getReceiveFilters(),
                blockEntity.getSendFilters(), liveData(blockEntity));
    }

    private GlareChromaticTransceiverMenu(int id, Inventory inventory, @Nullable GlareChromaticTransceiverBlockEntity blockEntity,
            ChromaticTransceiverMode transceiverMode, GlareLogicMode mode, List<ColourChargeFilter> receiveFilters,
            List<RedstoneThresholdFilter> sendFilters, ContainerData liveData) {
        super(ModMenus.GLARE_CHROMATIC_TRANSCEIVER.get(), id);
        this.blockPos = blockEntity != null ? blockEntity.getBlockPos() : BlockPos.ZERO;
        this.access = blockEntity != null ? ContainerLevelAccess.create(blockEntity.getLevel(), blockPos) : ContainerLevelAccess.NULL;
        this.initialTransceiverMode = transceiverMode;
        this.initialMode = mode;
        this.initialReceiveFilters = List.copyOf(receiveFilters);
        this.initialSendFilters = List.copyOf(sendFilters);
        this.liveData = liveData;
        addDataSlots(liveData);
    }

    public static GlareChromaticTransceiverMenu fromNetwork(int id, Inventory inventory, RegistryFriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        ChromaticTransceiverMode transceiverMode = buf.readEnum(ChromaticTransceiverMode.class);
        GlareLogicMode mode = buf.readEnum(GlareLogicMode.class);
        int receiveCount = Math.min(buf.readVarInt(), ColourChargeFilter.MAX_FILTERS);
        List<ColourChargeFilter> receiveFilters = new ArrayList<>(receiveCount);
        for (int i = 0; i < receiveCount; i++) receiveFilters.add(ColourChargeFilter.read(buf));
        int filterCount = Math.min(buf.readVarInt(), RedstoneThresholdFilter.MAX_FILTERS);
        List<RedstoneThresholdFilter> filters = new ArrayList<>(filterCount);
        for (int i = 0; i < filterCount; i++) filters.add(RedstoneThresholdFilter.read(buf));
        BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
        GlareChromaticTransceiverBlockEntity transceiver = blockEntity instanceof GlareChromaticTransceiverBlockEntity value ? value : null;
        GlareChromaticTransceiverMenu menu = new GlareChromaticTransceiverMenu(id, inventory, transceiver, transceiverMode, mode,
                receiveFilters, filters, new SimpleContainerData(DATA_SLOTS));
        menu.blockPosFromNetwork = pos;
        return menu;
    }

    public static void writeClientSideData(RegistryFriendlyByteBuf buf, GlareChromaticTransceiverBlockEntity blockEntity) {
        buf.writeBlockPos(blockEntity.getBlockPos());
        buf.writeEnum(blockEntity.getMode());
        buf.writeEnum(blockEntity.getLogicMode());
        List<ColourChargeFilter> receiveFilters = blockEntity.getReceiveFilters();
        buf.writeVarInt(receiveFilters.size());
        for (ColourChargeFilter filter : receiveFilters) filter.write(buf);
        List<RedstoneThresholdFilter> filters = blockEntity.getSendFilters();
        buf.writeVarInt(filters.size());
        for (RedstoneThresholdFilter filter : filters) filter.write(buf);
    }

    private static ContainerData liveData(GlareChromaticTransceiverBlockEntity blockEntity) {
        return new ContainerData() {
            @Override public int get(int index) {
                return index == INPUT_POWER_SLOT ? blockEntity.getInputPower()
                        : blockEntity.getNetworkColourCharge(DyeColor.values()[index]);
            }
            @Override public void set(int index, int value) {}
            @Override public int getCount() { return DATA_SLOTS; }
        };
    }

    @Override public BlockPos getPowerTerminalPos() { return getBlockPos(); }
    public BlockPos getBlockPos() { return blockPosFromNetwork != null ? blockPosFromNetwork : blockPos; }
    public ChromaticTransceiverMode getInitialTransceiverMode() { return initialTransceiverMode; }
    public GlareLogicMode getInitialMode() { return initialMode; }
    public List<ColourChargeFilter> getInitialReceiveFilters() { return initialReceiveFilters; }
    public List<RedstoneThresholdFilter> getInitialSendFilters() { return initialSendFilters; }
    public int getColourCharge(DyeColor colour) { return liveData.get(colour.ordinal()); }
    /** Live redstone input on the non-lid faces (only tracked in SEND mode). */
    public int getInputPower() { return liveData.get(INPUT_POWER_SLOT); }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.GLARE_CHROMATIC_TRANSCEIVER.get());
    }

    @Override
    public net.minecraft.world.item.ItemStack quickMoveStack(Player player, int index) {
        return net.minecraft.world.item.ItemStack.EMPTY;
    }
}
