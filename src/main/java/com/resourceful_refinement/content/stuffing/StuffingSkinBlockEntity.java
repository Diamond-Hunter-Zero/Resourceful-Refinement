package com.resourceful_refinement.content.stuffing;

import com.resourceful_refinement.registry.ModFluids;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;

/** Collects Stuffing for a {@link StuffingSkinBlock} and replaces the block with its finished item once full. */
public class StuffingSkinBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    public static final int CAPACITY = 1000;

    /** Accepts Stuffing only, and never gives it back. */
    public final FluidTank tank = new FluidTank(CAPACITY, stack -> stack.getFluid().isSame(ModFluids.STUFFING.source.get())) {
        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.EMPTY;
        }

        @Override
        protected void onContentsChanged() {
            setChanged();
            if (level != null) {
                level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    };

    /** Client-side fill level (0 to 1) that eases towards the tank's; negative until the first tick. */
    private float renderedFill = -1.0F;
    private float previousRenderedFill = -1.0F;

    public StuffingSkinBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** Finishing waits for the tick, so the block is never removed while a pipe network is still filling it. */
    void serverTick() {
        if (tank.getFluidAmount() < CAPACITY || !(getBlockState().getBlock() instanceof StuffingSkinBlock skin)) {
            return;
        }

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, worldPosition, Block.getId(getBlockState()));
        level.removeBlock(worldPosition, false);

        ItemEntity item = new ItemEntity(level, worldPosition.getX() + 0.5D, worldPosition.getY() + 0.375D,
                worldPosition.getZ() + 0.5D, skin.getSkinType().createResult(), 0.0D, 0.0D, 0.0D);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }

    void clientTick() {
        float fill = getFill();
        previousRenderedFill = renderedFill < 0 ? fill : renderedFill;
        renderedFill = Mth.lerp(0.25F, previousRenderedFill, fill);
    }

    /** How full the skin should look, from 0 to 1. */
    public float getRenderedFill(float partialTick) {
        return renderedFill < 0 ? getFill() : Mth.lerp(partialTick, previousRenderedFill, renderedFill);
    }

    private float getFill() {
        return (float) tank.getFluidAmount() / CAPACITY;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Tank", tank.writeToNBT(registries, new CompoundTag()));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tank.readFromNBT(registries, tag.getCompound("Tank"));
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("    ").append(getBlockState().getBlock().getName()));
        tooltip.add(Component.literal("    ").append(Component.translatable(
                "goggles.resourceful_refinement.stuffing_skin.progress", tank.getFluidAmount(), CAPACITY)
                .withStyle(ChatFormatting.GRAY)));
        return true;
    }
}
