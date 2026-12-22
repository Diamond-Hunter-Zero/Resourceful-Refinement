package com.resourceful_refinement.content.mineral_deposit;

import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public class MineralDepositBlockEntity extends BlockEntity implements IHaveGoggleInformation {

    private Block associatedBlock = Blocks.STONE;

    public MineralDepositBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Block getAssociatedBlock() {
        return associatedBlock;
    }

    public void setAssociatedBlock(Block newBlock) {
        if (newBlock == null || newBlock == Blocks.AIR || newBlock == ModBlocks.MINERAL_DEPOSIT.get()) return;
        this.associatedBlock = newBlock;
        syncData();
    }

    /** Worldgen-safe setter: no block update (the entity has no level yet during structure placement). */
    public void setAssociatedBlockOnGenerate(Block newBlock) {
        if (newBlock == null || newBlock == Blocks.AIR) return;
        this.associatedBlock = newBlock;
        setChanged();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        tooltip.add(Component.literal("     Mineral Deposit §7(" + associatedBlock.getName().getString() + ")"));
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putString("Block", BuiltInRegistries.BLOCK.getKey(associatedBlock).toString());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Block")) {
            ResourceLocation blockLoc = ResourceLocation.tryParse(tag.getString("Block"));
            if (blockLoc != null) {
                Block block = BuiltInRegistries.BLOCK.get(blockLoc);
                if (block != Blocks.AIR) {
                    associatedBlock = block;
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket getUpdatePacket() {
        return net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncData() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    // -------------------------------------------------------------------------
    // Item form
    // -------------------------------------------------------------------------

    /**
     * A Mineral Deposit item carrying {@code mineral} as block entity data (the same "Block" key this block entity
     * saves), so the item renders as that mineral's deposit and places with it.
     */
    public static net.minecraft.world.item.ItemStack createItem(Block mineral) {
        net.minecraft.world.item.ItemStack stack = new net.minecraft.world.item.ItemStack(ModBlocks.MINERAL_DEPOSIT.get());
        CompoundTag tag = new CompoundTag();
        tag.putString("id", BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(com.resourceful_refinement.registry.ModBlockEntities.MINERAL_DEPOSIT_BE.get()).toString());
        tag.putString("Block", BuiltInRegistries.BLOCK.getKey(mineral).toString());
        stack.set(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        return stack;
    }

    /** The mineral stored on a Mineral Deposit item by {@link #createItem}, or stone (the block entity's default). */
    public static Block getItemMineral(net.minecraft.world.item.ItemStack stack) {
        net.minecraft.world.item.component.CustomData data = stack.get(net.minecraft.core.component.DataComponents.BLOCK_ENTITY_DATA);
        if (data == null) return Blocks.STONE;
        ResourceLocation id = ResourceLocation.tryParse(data.copyTag().getString("Block"));
        Block block = id != null ? BuiltInRegistries.BLOCK.get(id) : Blocks.AIR;
        return block == Blocks.AIR ? Blocks.STONE : block;
    }
}
