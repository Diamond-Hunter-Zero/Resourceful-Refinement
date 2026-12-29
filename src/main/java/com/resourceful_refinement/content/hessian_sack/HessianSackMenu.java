package com.resourceful_refinement.content.hessian_sack;

import com.resourceful_refinement.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ShulkerBoxSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class HessianSackMenu extends AbstractContainerMenu {
    private final Container sack;

    /** Client side. The contents arrive through slot syncing. */
    public HessianSackMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(HessianSackBlockEntity.SIZE));
    }

    public HessianSackMenu(int id, Inventory inventory, Container sack) {
        super(ModMenus.HESSIAN_SACK.get(), id);
        checkContainerSize(sack, HessianSackBlockEntity.SIZE);
        this.sack = sack;
        sack.startOpen(inventory.player);

        for (int i = 0; i < HessianSackBlockEntity.SIZE; i++) addSlot(new ShulkerBoxSlot(sack, i, 53 + i * 18, 20));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 51 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 109));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        int size = HessianSackBlockEntity.SIZE;
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return sack.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        sack.stopOpen(player);
    }
}
