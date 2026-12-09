package com.resourceful_refinement.content.chunk_loader;

import com.resourceful_refinement.content.glare.DimensionalNodePos;
import com.resourceful_refinement.content.glare.GlareOperationStatus;
import com.resourceful_refinement.content.glare.GlareService;
import com.resourceful_refinement.content.glare.IGlareNode;
import com.resourceful_refinement.content.glare.IGlareReceiver;
import com.resourceful_refinement.content.glare.lux.LuxSocket;
import com.resourceful_refinement.content.glare.lux.LuxTransceiverBlockEntity;
import com.resourceful_refinement.content.glare.remote.RemoteEntanglementUtil;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshot;
import com.resourceful_refinement.content.gui.GlareNetworkSnapshotProvider;
import com.resourceful_refinement.content.pug.PugTags;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Shared logic for both chunk loader tiers. While operational the loader holds ticking tickets on every chunk within
 * its tier's configured radius; the moment it stops being operational the tickets are released.
 * <p>
 * Operational means: chunk loaders are enabled in the server config, the bottom shaft turns at {@link #MIN_RPM} or
 * faster without overstressing, and the tier's upkeep is met. The Basic tier burns {@link #FUEL_PER_BURN} mB of
 * carborax fuel per {@link #BURN_TICKS} ticks from its tank; the Advanced tier allocates {@link #REQUIRED_LUX} Lux and
 * needs its GLARE network online and not overloaded. Only the Advanced tier ever registers as a GLARE node.
 */
public class ChunkLoaderBlockEntity extends KineticBlockEntity
        implements IGlareNode, IGlareReceiver, LuxSocket, GlareNetworkSnapshotProvider {
    public static final int MIN_RPM = 64;
    public static final int TANK_CAPACITY = 1000;
    public static final int FUEL_PER_BURN = 1;
    public static final int BURN_TICKS = 40;
    public static final int REQUIRED_LUX = 1;

    public enum Status {
        OPERATIONAL(ChatFormatting.GREEN),
        DISABLED(ChatFormatting.RED),
        NEEDS_SPEED(ChatFormatting.RED),
        OVERSTRESSED(ChatFormatting.RED),
        NO_FUEL(ChatFormatting.GOLD),
        NO_LUX(ChatFormatting.GOLD);

        private final ChatFormatting colour;

        Status(ChatFormatting colour) {
            this.colour = colour;
        }

        public Component describe() {
            Component text = this == NEEDS_SPEED
                    ? Component.translatable(translationKey(), MIN_RPM)
                    : Component.translatable(translationKey());
            return text.copy().withStyle(colour);
        }

        private String translationKey() {
            return "goggles.resourceful_refinement.chunk_loader.status." + name().toLowerCase(Locale.ROOT);
        }
    }

    public final FluidTank tank = new FluidTank(TANK_CAPACITY) {
        @Override
        public boolean isFluidValid(FluidStack stack) {
            return !stack.isEmpty() && stack.is(PugTags.CARBORAX_FUEL);
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
            sendData();
        }
    };

    private Status status = Status.NEEDS_SPEED;
    /** Ticks of operation left from the last fuel unit burned (Basic tier). */
    private int burnTicks;
    /** Radius of the chunk square this loader currently holds tickets for; -1 for none. Server only, persisted. */
    private int ticketRadius = -1;
    /** Re-asserts the ticket square once after loading, in case tickets were dropped while the world was down. */
    private boolean ticketsNeedRefresh = true;
    private int lastPushedLux = -1;

    private UUID networkId;
    private GlareOperationStatus operationStatus = GlareOperationStatus.ONLINE;
    private int syncedLuxCapacity;
    private int syncedLuxAllocated;
    private boolean syncedOverloaded;
    private int[] syncedLuxHistory = new int[0];

    /** Client-only animation clock, advanced while operational and held while stopped. */
    private int animationTicks;

    public ChunkLoaderBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public ChunkLoaderTier getTier() {
        return getBlockState().getBlock() instanceof ChunkLoaderBlock block ? block.getTier() : ChunkLoaderTier.BASIC;
    }

    public Direction getFacing() {
        return getBlockState().getValue(ChunkLoaderBlock.FACING);
    }

    public Status getStatus() {
        return status;
    }

    public boolean isOperational() {
        return status == Status.OPERATIONAL;
    }

    public int getAnimationTicks() {
        return animationTicks;
    }

    /** Radius of the chunk square currently held, or -1 when the loader holds no tickets (server side). */
    int getTicketRadius() {
        return ticketRadius;
    }

    @Override
    public void tick() {
        super.tick();
        if (level == null) return;
        if (level.isClientSide) {
            if (isOperational()) animationTicks++;
            return;
        }
        if (!(level instanceof ServerLevel server)) return;

        pushLuxAllocationIfChanged(server);
        Status next = evaluateStatus(server);
        setStatus(next);
        syncTickets(server, next == Status.OPERATIONAL ? getTier().radius() : -1);
    }

    private Status evaluateStatus(ServerLevel server) {
        if (!ChunkLoaderTickets.isEnabled()) return Status.DISABLED;
        if (Math.abs(getSpeed()) < MIN_RPM) return Status.NEEDS_SPEED;
        if (isOverStressed()) return Status.OVERSTRESSED;
        if (getTier().usesLux()) {
            return RemoteEntanglementUtil.isOperational(server, getGlareNodePos()) ? Status.OPERATIONAL : Status.NO_LUX;
        }
        return burnFuel() ? Status.OPERATIONAL : Status.NO_FUEL;
    }

    /** Spends one tick of burn time, burning a fresh fuel unit when the last one runs out. */
    private boolean burnFuel() {
        if (burnTicks <= 0) {
            FluidStack drained = tank.drain(FUEL_PER_BURN, IFluidHandler.FluidAction.SIMULATE);
            if (drained.getAmount() < FUEL_PER_BURN) return false;
            tank.drain(FUEL_PER_BURN, IFluidHandler.FluidAction.EXECUTE);
            burnTicks = BURN_TICKS;
        }
        burnTicks--;
        return true;
    }

    private void setStatus(Status next) {
        if (status == next) return;
        status = next;
        setChanged();
        sendData();
    }

    private void syncTickets(ServerLevel server, int radius) {
        if (radius == ticketRadius && !ticketsNeedRefresh) return;
        ChunkLoaderTickets.moveArea(server, worldPosition, ticketRadius, radius);
        if (ticketsNeedRefresh && radius >= 0) ChunkLoaderTickets.forceArea(server, worldPosition, radius);
        ticketRadius = radius;
        ticketsNeedRefresh = false;
        setChanged();
    }

    /** Block removal (not chunk unload): give every ticket back. */
    @Override
    public void remove() {
        if (level instanceof ServerLevel server && ticketRadius >= 0) {
            ChunkLoaderTickets.moveArea(server, worldPosition, ticketRadius, -1);
            ticketRadius = -1;
        }
        super.remove();
    }

    // --- Fluid port (Basic tier, local-top face) ---

    @Nullable
    public IFluidHandler getFluidHandler(@Nullable Direction side) {
        if (!getTier().usesFuel()) return null;
        return side == null || side == getFacing() ? tank : null;
    }

    // --- GLARE / Lux Socket (Advanced tier, local-top face) ---

    @Override
    public void onLoad() {
        super.onLoad();
        if (getTier().usesLux() && level instanceof ServerLevel server) {
            GlareService.onNodeLoaded(server, this);
            lastPushedLux = getAllocatedLux();
            refreshSyncedGlareSummary(server);
            refreshAdjacentLuxTransceiver(server);
        }
    }

    private void pushLuxAllocationIfChanged(ServerLevel server) {
        if (!getTier().usesLux()) return;
        int lux = getAllocatedLux();
        if (lux == lastPushedLux) return;
        lastPushedLux = lux;
        GlareService.updateNodeState(server, this);
        refreshSyncedGlareSummary(server);
        sendData();
    }

    private void refreshAdjacentLuxTransceiver(ServerLevel server) {
        BlockPos transceiverPos = worldPosition.relative(getFacing());
        if (!server.isLoaded(transceiverPos)) return;
        if (server.getBlockEntity(transceiverPos) instanceof LuxTransceiverBlockEntity transceiver) {
            transceiver.refreshSocketLink();
        }
    }

    @Override
    @Nullable
    public IGlareNode getLuxSocketNode(Direction side) {
        return getTier().usesLux() && side == getFacing() ? this : null;
    }

    @Override
    public int getMaxGlareLinks() {
        return 1;
    }

    @Override
    public boolean allowsManualGlareLinks() {
        return false;
    }

    @Override
    public DimensionalNodePos getGlareNodePos() {
        return DimensionalNodePos.of(level, worldPosition);
    }

    @Override
    public Vec3 getGlareLinkEndpoint() {
        return Vec3.atCenterOf(worldPosition).add(Vec3.atLowerCornerOf(getFacing().getNormal()).scale(0.5D));
    }

    @Override
    public void onGlareNetworkChanged(ServerLevel level, UUID networkId) {
        this.networkId = networkId;
        refreshSyncedGlareSummary(level);
        sendData();
    }

    @Override
    public void onGlareLinksChanged(ServerLevel level) {
        refreshSyncedGlareSummary(level);
        sendData();
    }

    /** The Advanced tier reserves its Lux whenever chunk loaders are enabled, running or not. */
    @Override
    public int getAllocatedLux() {
        return getTier().usesLux() && ChunkLoaderTickets.isEnabled() ? REQUIRED_LUX : 0;
    }

    @Override
    public GlareOperationStatus getGlareOperationStatus() {
        return operationStatus;
    }

    @Override
    public void setGlareOperationStatus(GlareOperationStatus status) {
        operationStatus = status;
        if (level instanceof ServerLevel server) {
            GlareService.updateNodeState(server, this);
            refreshSyncedGlareSummary(server);
        }
        sendData();
    }

    @Override
    public void applyGlareOperationStatusFromNetwork(GlareOperationStatus status) {
        operationStatus = status;
        if (level instanceof ServerLevel server) refreshSyncedGlareSummary(server);
        sendData();
    }

    private void refreshSyncedGlareSummary(ServerLevel server) {
        syncedLuxCapacity = 0;
        syncedLuxAllocated = 0;
        syncedOverloaded = false;
        syncedLuxHistory = new int[0];
        if (networkId == null) return;
        GlareService.getNetwork(server, networkId).ifPresent(network -> {
            syncedLuxCapacity = network.luxCapacity;
            syncedLuxAllocated = network.luxAllocated;
            syncedOverloaded = network.overloaded;
            syncedLuxHistory = network.luxHistory.stream().mapToInt(Integer::intValue).toArray();
        });
    }

    @Override
    public GlareNetworkSnapshot getSyncedGlareNetworkSnapshot() {
        return GlareNetworkSnapshot.of(networkId != null, syncedLuxAllocated, syncedLuxCapacity, syncedLuxHistory,
                syncedOverloaded ? GlareOperationStatus.OVERLOADED : operationStatus, syncedOverloaded);
    }

    // --- Persistence & goggles ---

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
        tag.putString("Status", status.name());
        tag.putInt("BurnTicks", burnTicks);
        tag.putString("OperationStatus", operationStatus.name());
        if (networkId != null) tag.putUUID("GlareNetwork", networkId);
        tag.putInt("GlareLuxCapacity", syncedLuxCapacity);
        tag.putInt("GlareLuxAllocated", syncedLuxAllocated);
        tag.putBoolean("GlareOverloaded", syncedOverloaded);
        tag.putIntArray("GlareLuxHistory", syncedLuxHistory);
        if (!clientPacket) tag.putInt("TicketRadius", ticketRadius);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
        try {
            status = Status.valueOf(tag.getString("Status"));
        } catch (IllegalArgumentException ignored) {
            status = Status.DISABLED;
        }
        burnTicks = Math.max(0, tag.getInt("BurnTicks"));
        try {
            operationStatus = GlareOperationStatus.valueOf(tag.getString("OperationStatus"));
        } catch (IllegalArgumentException ignored) {
            operationStatus = GlareOperationStatus.ONLINE;
        }
        networkId = tag.hasUUID("GlareNetwork") ? tag.getUUID("GlareNetwork") : null;
        syncedLuxCapacity = tag.getInt("GlareLuxCapacity");
        syncedLuxAllocated = tag.getInt("GlareLuxAllocated");
        syncedOverloaded = tag.getBoolean("GlareOverloaded");
        syncedLuxHistory = tag.getIntArray("GlareLuxHistory");
        if (!clientPacket) ticketRadius = tag.contains("TicketRadius") ? tag.getInt("TicketRadius") : -1;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        ChunkLoaderTier tier = getTier();
        tooltip.add(Component.literal("    ").append(Component.translatable(
                "block.resourceful_refinement." + tier.getSerializedName() + "_chunk_loader")));
        tooltip.add(Component.literal("    ").append(status.describe()));
        if (status != Status.DISABLED) {
            int width = tier.areaWidth();
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "goggles.resourceful_refinement.chunk_loader.area", width, width).withStyle(ChatFormatting.GRAY)));
        }
        if (tier.usesFuel()) {
            FluidStack fluid = tank.getFluid();
            Component fluidName = fluid.isEmpty()
                    ? Component.translatable("goggles.resourceful_refinement.chunk_loader.fuel_empty")
                    : fluid.getHoverName();
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "goggles.resourceful_refinement.chunk_loader.fuel", fluidName, tank.getFluidAmount(),
                    TANK_CAPACITY).withStyle(ChatFormatting.GRAY)));
        } else {
            tooltip.add(Component.literal("    ").append(Component.translatable(
                    "goggles.resourceful_refinement.chunk_loader.lux", getAllocatedLux(),
                    operationStatus.name().toLowerCase(Locale.ROOT)).withStyle(ChatFormatting.GRAY)));
        }
        return true;
    }
}
