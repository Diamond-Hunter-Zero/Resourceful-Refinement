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
    // Where the slots are on the GUI texture
    private static final int SACK_X = 57;
    private static final int SACK_Y = 38;
    private static final int INVENTORY_X = 12;
    private static final int INVENTORY_Y = 90;
    private static final int HOTBAR_Y = 148;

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

        for (int i = 0; i < HessianSackBlockEntity.SIZE; i++) addSlot(new ShulkerBoxSlot(sack, i, SACK_X + i * 18, SACK_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, INVENTORY_X + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, INVENTORY_X + column * 18, HOTBAR_Y));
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
