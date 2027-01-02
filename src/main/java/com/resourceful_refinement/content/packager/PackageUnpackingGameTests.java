package com.resourceful_refinement.content.packager;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronControllerBlock;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronProxyBlockEntity;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronProxyRole;
import com.resourceful_refinement.content.distillery.DistilleryBlock;
import com.resourceful_refinement.content.forge_mould.MechanicalForgeMouldBlock;
import com.resourceful_refinement.content.pug.LaunchpadControllerBlock;
import com.resourceful_refinement.content.pug.LaunchpadControllerBlockEntity;
import com.resourceful_refinement.content.pug.LaunchpadStructure;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;

/**
 * Packagers check that a package fits, then insert it and discard whatever is left over. So for every item input in
 * the mod, a package that passes the check must go in completely. Refinery inputs are covered by RefineryFuelGameTests.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class PackageUnpackingGameTests {
    private static final BlockPos MACHINE = new BlockPos(6, 1, 6);

    private PackageUnpackingGameTests() {}

    /** Places a fresh, empty machine and returns the (test-relative) block that takes its items. */
    private interface Placer { BlockPos place(GameTestHelper helper); }

    @GameTest(template = "empty")
    public static void distilleryUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.NORTH, h -> {
            h.setBlock(MACHINE, ModBlocks.DISTILLERY.get().defaultBlockState().setValue(DistilleryBlock.FACING, Direction.NORTH));
            return MACHINE;
        });
    }

    @GameTest(template = "empty")
    public static void cyclotronUnpacksWithoutLoss(GameTestHelper helper) {
        for (CyclotronProxyRole role : List.of(CyclotronProxyRole.ITEM_INPUT_0, CyclotronProxyRole.ITEM_INPUT_1)) {
            check(helper, Direction.SOUTH, h -> {
                h.setBlock(MACHINE, ModBlocks.CYCLOTRON_CONTROLLER.get().defaultBlockState()
                        .setValue(CyclotronControllerBlock.FACING, Direction.NORTH));
                // Mark it assembled directly; only its input slots matter here.
                BlockEntity controller = h.getBlockEntity(MACHINE);
                CompoundTag tag = controller.saveWithoutMetadata(h.getLevel().registryAccess());
                tag.putBoolean("Assembled", true);
                tag.putString("Facing", "north");
                controller.loadWithComponents(tag, h.getLevel().registryAccess());
                BlockPos input = MACHINE.south();
                h.setBlock(input, ModBlocks.CYCLOTRON_PROXY.get().defaultBlockState());
                ((CyclotronProxyBlockEntity) h.getBlockEntity(input)).setControllerData(h.absolutePos(MACHINE), 0, 0, 1, role);
                return input;
            });
        }
    }

    @GameTest(template = "empty")
    public static void forgeMouldUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.NORTH, h -> {
            h.setBlock(MACHINE, ModBlocks.MECHANICAL_FORGE_MOULD.get().defaultBlockState()
                    .setValue(MechanicalForgeMouldBlock.FACING, Direction.NORTH));
            return MACHINE;
        });
    }

    @GameTest(template = "empty")
    public static void brewersTapUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.NORTH, h -> {
            h.setBlock(MACHINE, ModBlocks.BREWERS_TAP.get().defaultBlockState());
            return MACHINE;
        });
    }

    @GameTest(template = "empty")
    public static void castingDepotUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.NORTH, h -> {
            h.setBlock(MACHINE, ModBlocks.CASTING_DEPOT.get().defaultBlockState());
            return MACHINE;
        });
    }

    @GameTest(template = "empty")
    public static void remoteEntanglerDepotUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.NORTH, h -> {
            h.setBlock(MACHINE, ModBlocks.REMOTE_ENTANGLER_DEPOT.get().defaultBlockState());
            return MACHINE;
        });
    }

    @GameTest(template = "empty")
    public static void launchpadUnpacksWithoutLoss(GameTestHelper helper) {
        check(helper, Direction.EAST, h -> {
            h.setBlock(MACHINE, ModBlocks.LAUNCHPAD_CONTROLLER.get().defaultBlockState()
                    .setValue(LaunchpadControllerBlock.FACING, Direction.NORTH));
            require(((LaunchpadControllerBlockEntity) h.getBlockEntity(MACHINE)).tryAssemble(), "launchpad should assemble");
            return LaunchpadStructure.position(MACHINE, Direction.NORTH, 1, 1);
        });
    }

    private static void check(GameTestHelper helper, Direction side, Placer placer) {
        ItemStack iron = new ItemStack(Items.IRON_INGOT);
        ItemStack gold = new ItemStack(Items.GOLD_INGOT);
        ItemStack pearl = new ItemStack(Items.ENDER_PEARL);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        List<List<ItemStack>> packages = List.of(
                List.of(iron.copyWithCount(64)),
                List.of(iron.copyWithCount(64), iron.copyWithCount(64)),
                List.of(iron.copyWithCount(40), iron.copyWithCount(40)),
                List.of(iron.copyWithCount(20), iron.copyWithCount(20)),
                List.of(iron, iron, iron),
                List.of(iron.copyWithCount(64), gold.copyWithCount(64)),
                List.of(iron.copyWithCount(10), gold.copyWithCount(10), iron.copyWithCount(10)),
                List.of(pearl.copyWithCount(16), pearl.copyWithCount(16)),
                List.of(sword, sword));
        List<String> lost = new ArrayList<>();
        boolean acceptedAny = false;
        for (int alreadyInside : new int[]{0, 32}) {
            for (List<ItemStack> contents : packages) {
                helper.setBlock(MACHINE, Blocks.AIR);
                BlockPos pos = helper.absolutePos(placer.place(helper));
                IItemHandler input = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
                require(input != null, "the machine should expose an item input");
                if (alreadyInside > 0) input.insertItem(0, iron.copyWithCount(alreadyInside), false);

                int before = count(input);
                if (!unpack(helper, pos, side, contents, true)) {
                    require(count(input) == before, "checking a package must not insert anything");
                    continue;
                }
                acceptedAny = true;
                unpack(helper, pos, side, contents, false);
                int expected = before + contents.stream().mapToInt(ItemStack::getCount).sum();
                if (count(input) != expected) {
                    lost.add(contents + " into " + alreadyInside + " iron: " + count(input) + " of " + expected);
                }
            }
        }
        require(acceptedAny, "the machine should accept at least one package");
        require(lost.isEmpty(), "accepted packages lost items: " + lost);
        helper.succeed();
    }

    /** As PackagerBlockEntity#unwrapBox does it. */
    private static boolean unpack(GameTestHelper helper, BlockPos pos, Direction side, List<ItemStack> contents, boolean simulate) {
        List<ItemStack> items = new ArrayList<>();
        contents.forEach(stack -> items.add(stack.copy()));
        BlockState state = helper.getLevel().getBlockState(pos);
        UnpackingHandler handler = UnpackingHandler.REGISTRY.get(state);
        return (handler != null ? handler : UnpackingHandler.DEFAULT)
                .unpack(helper.getLevel(), pos, state, side, items, null, simulate);
    }

    private static int count(IItemHandler inventory) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSlots(); slot++) count += inventory.getStackInSlot(slot).getCount();
        return count;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
