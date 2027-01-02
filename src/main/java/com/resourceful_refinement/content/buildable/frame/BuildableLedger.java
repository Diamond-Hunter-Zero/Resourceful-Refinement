package com.resourceful_refinement.content.buildable.frame;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

import java.util.ArrayList;
import java.util.List;

/**
 * The exact items contributed to a buildable. Stacks are matched to requirements when asked, not when added, so a
 * resized frame or a changed recipe never loses items.
 */
public final class BuildableLedger {
    /** How much of one requirement has been met. {@code supplied} can exceed the requirement after a frame shrinks. */
    public record Line(SizedIngredient requirement, int supplied) {
        public int required() {
            return requirement.count();
        }

        public int satisfied() {
            return Math.min(supplied, required());
        }

        public boolean isComplete() {
            return supplied >= required();
        }
    }

    /** Never contains empty stacks or stacks above their maximum size. */
    private final List<ItemStack> stacks = new ArrayList<>();

    /** Adds a copy of the stack. */
    public void add(ItemStack added) {
        ItemStack remaining = added.copy();
        for (ItemStack stack : stacks) {
            if (remaining.isEmpty()) return;
            if (!ItemStack.isSameItemSameComponents(stack, remaining)) continue;
            int moved = Math.min(remaining.getCount(), stack.getMaxStackSize() - stack.getCount());
            stack.grow(moved);
            remaining.shrink(moved);
        }
        while (!remaining.isEmpty()) stacks.add(remaining.split(remaining.getMaxStackSize()));
    }

    /** Copies of every contributed stack. */
    public List<ItemStack> contents() {
        return stacks.stream().map(ItemStack::copy).toList();
    }

    public boolean isEmpty() {
        return stacks.isEmpty();
    }

    /** Empties the ledger and returns everything that was in it. */
    public List<ItemStack> removeAll() {
        List<ItemStack> removed = List.copyOf(stacks);
        stacks.clear();
        return removed;
    }

    /** Removes and returns everything the requirements don't call for. */
    public List<ItemStack> removeSurplus(List<SizedIngredient> requirements) {
        int[] missing = requirements.stream().mapToInt(SizedIngredient::count).toArray();
        List<ItemStack> kept = new ArrayList<>();
        List<ItemStack> surplus = new ArrayList<>();
        for (ItemStack stack : stacks) {
            int index = indexOf(requirements, stack);
            int used = index < 0 ? 0 : Math.min(missing[index], stack.getCount());
            if (used > 0) {
                missing[index] -= used;
                kept.add(stack.split(used));
            }
            if (!stack.isEmpty()) surplus.add(stack);
        }
        stacks.clear();
        stacks.addAll(kept);
        return surplus;
    }

    /** One line per requirement, in the same order. */
    public List<Line> lines(List<SizedIngredient> requirements) {
        int[] supplied = new int[requirements.size()];
        for (ItemStack stack : stacks) {
            int index = indexOf(requirements, stack);
            if (index >= 0) supplied[index] += stack.getCount();
        }
        List<Line> lines = new ArrayList<>();
        for (int i = 0; i < supplied.length; i++) lines.add(new Line(requirements.get(i), supplied[i]));
        return lines;
    }

    /** The share of required items supplied, from 0 to 1. Surplus never counts. */
    public float progress(List<SizedIngredient> requirements) {
        int required = 0, satisfied = 0;
        for (Line line : lines(requirements)) {
            required += line.required();
            satisfied += line.satisfied();
        }
        return required == 0 ? 1 : (float) satisfied / required;
    }

    public boolean isComplete(List<SizedIngredient> requirements) {
        return lines(requirements).stream().allMatch(Line::isComplete);
    }

    /**
     * Moves one item from the player into the ledger: the first item in slot order (hotbar, main inventory, off hand)
     * that is still needed. Armour is never taken.
     *
     * @return whether an item was moved
     */
    public boolean takeOneFrom(Inventory inventory, List<SizedIngredient> requirements) {
        ItemStack stack = findUsable(inventory, requirements);
        if (stack.isEmpty()) return false;
        add(stack.split(1));
        inventory.setChanged();
        return true;
    }

    /** Whether {@link #takeOneFrom} would find anything. */
    public boolean canTakeFrom(Inventory inventory, List<SizedIngredient> requirements) {
        return !findUsable(inventory, requirements).isEmpty();
    }

    private ItemStack findUsable(Inventory inventory, List<SizedIngredient> requirements) {
        List<Line> lines = lines(requirements);
        for (List<ItemStack> slots : List.of(inventory.items, inventory.offhand)) {
            for (ItemStack stack : slots) {
                if (stack.isEmpty()) continue;
                int index = indexOf(requirements, stack);
                if (index >= 0 && !lines.get(index).isComplete()) return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    /** Adds one of the first requirement that isn't met yet, without taking it from anywhere. */
    public void addNextMissing(List<SizedIngredient> requirements) {
        lines(requirements).stream().filter(line -> !line.isComplete()).findFirst().ifPresent(line -> add(sample(line.requirement(), 1)));
    }

    /** Adds everything the requirements still call for, without taking it from anywhere. */
    public void fillMissing(List<SizedIngredient> requirements) {
        for (Line line : lines(requirements)) {
            if (!line.isComplete()) add(sample(line.requirement(), line.required() - line.supplied()));
        }
    }

    private static ItemStack sample(SizedIngredient requirement, int count) {
        ItemStack[] items = requirement.ingredient().getItems();
        return items.length == 0 ? ItemStack.EMPTY : items[0].copyWithCount(count);
    }

    /** Recipes may not have two ingredients that accept the same item, so the first match is the only match. */
    private static int indexOf(List<SizedIngredient> requirements, ItemStack stack) {
        for (int i = 0; i < requirements.size(); i++) {
            if (requirements.get(i).ingredient().test(stack)) return i;
        }
        return -1;
    }

    public ListTag save(HolderLookup.Provider registries) {
        ListTag tag = new ListTag();
        for (ItemStack stack : stacks) tag.add(stack.save(registries));
        return tag;
    }

    public static BuildableLedger load(ListTag tag, HolderLookup.Provider registries) {
        BuildableLedger ledger = new BuildableLedger();
        for (Tag entry : tag) {
            ItemStack.parse(registries, entry).ifPresentOrElse(ledger::add,
                    () -> ResourcefulRefinementMain.LOGGER.warn("[Buildables] Dropped an unreadable item from a frame: {}", entry));
        }
        return ledger;
    }
}
