package com.resourceful_refinement.content.glare;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshot;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshotProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

/** SmartBlockEntity counterpart to {@link GlareNodeBlockEntity}, for GLARE nodes that use Create behaviours. */
public abstract class GlareSmartNodeBlockEntity extends SmartBlockEntity implements IGlareNode, IHaveGoggleInformation, GlareNetworkSnapshotProvider {
    protected final int maxLinks;
    protected UUID networkId;
    protected int syncedLinkCount;
    protected int syncedLuxCapacity;
    protected int syncedLuxAllocated;
    protected boolean syncedOverloaded;
    protected int totalLuxAllocation;
    protected int totalLuxCapacity;
    protected GlareOperationStatus syncedOperationStatus = GlareOperationStatus.ONLINE;
    protected final int[] syncedColourCharges = new int[DyeColor.values().length];
    protected int[] syncedLuxHistory = new int[0];

    protected GlareSmartNodeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, int maxLinks) {
        super(type, pos, state);
        this.maxLinks = maxLinks;
    }

    @Override public int getMaxGlareLinks() { return maxLinks; }
    @Override public DimensionalNodePos getGlareNodePos() { return DimensionalNodePos.of(level, worldPosition); }
    public UUID getNetworkId() { return networkId; }

    @Override public void onLoad() {
        super.onLoad();
        if (level instanceof ServerLevel server) {
            GlareService.onNodeLoaded(server, this);
            refreshGlareSummary(server);
        }
    }

    @Override public void onGlareNetworkChanged(ServerLevel level, UUID networkId) {
        this.networkId = networkId;
        refreshGlareSummary(level);
        sendData();
    }

    @Override public void onGlareLinksChanged(ServerLevel level) {
        refreshGlareSummary(level);
        sendData();
    }

    protected void pushGlareState() {
        if (level instanceof ServerLevel server) GlareService.updateNodeState(server, this);
    }

    private void refreshGlareSummary(ServerLevel server) {
        syncedLinkCount = GlareService.getLinks(server, DimensionalNodePos.of(server, worldPosition)).size();
        syncedLuxCapacity = 0;
        syncedLuxAllocated = 0;
        syncedOverloaded = false;
        totalLuxAllocation = 0;
        totalLuxCapacity = 0;
        syncedOperationStatus = this instanceof IGlareReceiver receiver ? receiver.getGlareOperationStatus() : GlareOperationStatus.ONLINE;
        Arrays.fill(syncedColourCharges, 0);
        syncedLuxHistory = new int[0];
        if (networkId != null) GlareService.getNetwork(server, networkId).ifPresent(network -> {
            syncedLuxCapacity = network.luxCapacity;
            syncedLuxAllocated = network.luxAllocated;
            syncedOverloaded = network.overloaded;
            totalLuxAllocation = network.luxAllocated;
            totalLuxCapacity = network.luxCapacity;
            syncedLuxHistory = network.luxHistory.stream().mapToInt(Integer::intValue).toArray();
            network.colourCharges.forEach((colour, count) -> syncedColourCharges[colour.ordinal()] = count);
        });
    }

    @Override protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        if (networkId != null) tag.putUUID("GlareNetwork", networkId);
        tag.putInt("GlareLinkCount", syncedLinkCount);
        tag.putInt("GlareLuxCapacity", syncedLuxCapacity);
        tag.putInt("GlareLuxAllocated", syncedLuxAllocated);
        tag.putBoolean("GlareOverloaded", syncedOverloaded);
        tag.putString("GlareOperationStatus", syncedOperationStatus.name());
        tag.putInt("GlareTotalLuxCapacity", totalLuxCapacity);
        tag.putInt("GlareTotalLuxAllocated", totalLuxAllocation);
        tag.putIntArray("GlareColourCharges", syncedColourCharges);
        tag.putIntArray("GlareLuxHistory", syncedLuxHistory);
    }

    @Override protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        networkId = tag.hasUUID("GlareNetwork") ? tag.getUUID("GlareNetwork") : null;
        syncedLinkCount = tag.getInt("GlareLinkCount");
        syncedLuxCapacity = tag.getInt("GlareLuxCapacity");
        syncedLuxAllocated = tag.getInt("GlareLuxAllocated");
        syncedOverloaded = tag.getBoolean("GlareOverloaded");
        totalLuxCapacity = tag.getInt("GlareTotalLuxCapacity");
        totalLuxAllocation = tag.getInt("GlareTotalLuxAllocated");
        try { syncedOperationStatus = GlareOperationStatus.valueOf(tag.getString("GlareOperationStatus")); }
        catch (IllegalArgumentException ignored) { syncedOperationStatus = GlareOperationStatus.ONLINE; }
        Arrays.fill(syncedColourCharges, 0);
        int[] charges = tag.getIntArray("GlareColourCharges");
        System.arraycopy(charges, 0, syncedColourCharges, 0, Math.min(charges.length, syncedColourCharges.length));
        syncedLuxHistory = tag.getIntArray("GlareLuxHistory");
    }

    @Override
    public GlareNetworkSnapshot getSyncedGlareNetworkSnapshot() {
        return GlareNetworkSnapshot.of(networkId != null, syncedLuxAllocated, syncedLuxCapacity, syncedLuxHistory,
                syncedOverloaded ? GlareOperationStatus.OVERLOADED : syncedOperationStatus, syncedOverloaded);
    }

}
