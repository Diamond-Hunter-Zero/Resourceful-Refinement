package com.resourceful_refinement.content.drill_pylon;

import com.resourceful_refinement.content.glare.IGlareNode;
import com.resourceful_refinement.content.glare.lux.LuxSocket;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.Collection;
import java.util.List;

public class DrillPylonProxyBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, LuxSocket {
    private BlockPos controllerPos = BlockPos.ZERO;
    private int dx;
    private int dy;
    private int dz;
    private @Nullable Direction front;
    private BlockState storedState = Blocks.AIR.defaultBlockState();
    private DrillPylonProxyRole role = DrillPylonProxyRole.STRUCTURE;

    public DrillPylonProxyBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public DrillPylonProxyBlockEntity(BlockPos pos, BlockState state) {
        this(ModBlockEntities.DRILL_PYLON_PROXY_BE.get(), pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
    }

    @Override
    public Collection<BlockEntityBehaviour> getAllBehaviours() {
        if (level == null || !level.isClientSide) {
            return super.getAllBehaviours();
        }
        DrillPylonHeadBlockEntity controller = getController(level);
        return controller != null ? controller.getAllBehaviours() : super.getAllBehaviours();
    }

    public void setControllerData(BlockPos controllerPos, int dx, int dy, int dz, Direction front, DrillPylonProxyRole role) {
        this.controllerPos = controllerPos;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.front = front;
        this.role = role;
        setChanged();
    }

    public BlockPos getControllerPos() {
        return controllerPos;
    }

    public int getDx() {
        return dx;
    }

    public int getDy() {
        return dy;
    }

    public int getDz() {
        return dz;
    }

    /// The front the pylon was assembled with, or null before controller data is set
    public @Nullable Direction getFront() {
        return front;
    }

    public DrillPylonProxyRole getRole() {
        return role;
    }

    public BlockState getStoredState() {
        return storedState;
    }

    public void setStoredState(BlockState storedState) {
        this.storedState = storedState;
        setChanged();
    }

    public @Nullable DrillPylonHeadBlockEntity getController(Level level) {
        if (level == null || controllerPos.equals(BlockPos.ZERO)) return null;
        if (!level.isLoaded(controllerPos)) return null;
        BlockEntity be = level.getBlockEntity(controllerPos);
        return be instanceof DrillPylonHeadBlockEntity controller ? controller : null;
    }

    @Override
    public IGlareNode getLuxSocketNode(Direction side) {
        DrillPylonHeadBlockEntity controller = getController(level);
        return controller != null && role == DrillPylonProxyRole.LUX_SOCKET && controller.isLuxSocketSide(this, side)
                ? controller
                : null;
    }

    @Override
    public boolean isLuxSocketEnabled(Direction side) {
        return getLuxSocketNode(side) != null;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        DrillPylonHeadBlockEntity controller = getController(level);
        return controller != null && controller.addToGoggleTooltip(tooltip, isPlayerSneaking);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.put("ControllerPos", NbtUtils.writeBlockPos(controllerPos));
        tag.putInt("Dx", dx);
        tag.putInt("Dy", dy);
        tag.putInt("Dz", dz);
        if (front != null) tag.putString("Front", front.getSerializedName());
        tag.putString("Role", role.name());
        tag.put("StoredState", NbtUtils.writeBlockState(storedState));
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        controllerPos = NbtUtils.readBlockPos(tag, "ControllerPos").orElse(BlockPos.ZERO);
        dx = tag.getInt("Dx");
        dy = tag.getInt("Dy");
        dz = tag.getInt("Dz");
        front = tag.contains("Front") ? Direction.byName(tag.getString("Front")) : null;
        try {
            role = DrillPylonProxyRole.valueOf(tag.getString("Role"));
        } catch (IllegalArgumentException ignored) {
            role = DrillPylonProxyRole.STRUCTURE;
        }
        if (tag.contains("StoredState")) {
            storedState = NbtUtils.readBlockState(registries.lookupOrThrow(net.minecraft.core.registries.Registries.BLOCK), tag.getCompound("StoredState"));
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        write(tag, registries, true);
        return tag;
    }
}
