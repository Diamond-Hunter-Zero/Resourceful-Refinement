package com.resourceful_refinement.content.refinery;

import net.minecraft.core.Vec3i;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBehaviour;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlock;
import com.simibubi.create.content.logistics.factoryBoard.FactoryPanelBlockEntity;
import com.simibubi.create.content.logistics.packager.PackagerBlock;
import com.simibubi.create.content.logistics.packager.PackagerBlockEntity;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlock;
import com.simibubi.create.content.logistics.packagerLink.PackagerLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;

import java.util.List;
import java.util.UUID;

/**
 * Fluid Refinery fuelling rules: automated inserts through the bottom corners stop at 60s of burn time,
 * right-click fuelling can go past that, fluid fuels are refused, and idle refineries keep their fuel.
 * The controller is marked assembled directly, so these tests check its fuel logic, not the structure.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class RefineryFuelGameTests {
    private static final BlockPos MACHINE = new BlockPos(4, 1, 4);
    private static final int COAL = 1600;
    private static final int COAL_BLOCK = 16000;

    private RefineryFuelGameTests() {}

    @GameTest(template = "empty")
    public static void automatedFuelOnlyBelowThresholdAndKeepsOverflow(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        IItemHandler corner = cornerFuelInput(refinery);

        ItemStack left = corner.insertItem(0, new ItemStack(Items.COAL_BLOCK, 4), false);
        require(left.getCount() == 3, "automation should insert exactly one fuel item, left " + left.getCount());
        require(refinery.getBurnTimeRemaining() == COAL_BLOCK,
                "burn time past the 60s threshold should be kept, got " + refinery.getBurnTimeRemaining());

        ItemStack refused = corner.insertItem(0, new ItemStack(Items.COAL), false);
        require(refused.getCount() == 1, "automation must not insert while 60s or more of fuel remains");
        require(corner.insertItem(0, new ItemStack(Items.COAL), true).getCount() == 1,
                "a simulated insert must agree with the real one");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void automatedFuelRefusesFluidsAndNonFuel(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        IItemHandler corner = cornerFuelInput(refinery);

        require(corner.insertItem(0, new ItemStack(Items.LAVA_BUCKET), false).getCount() == 1,
                "a lava bucket must not be accepted as fuel");
        require(corner.insertItem(0, new ItemStack(Items.IRON_INGOT), false).getCount() == 1,
                "non-fuel must not be accepted");
        require(refinery.getBurnTimeRemaining() == 0, "nothing should have added burn time");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fuelOnlyReachableFromBottomCornerSides(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        for (int[] corner : List.of(new int[]{-1, 0}, new int[]{1, 0}, new int[]{-1, 2}, new int[]{1, 2})) {
            require(refinery.getItemHandlerForProxy(corner[0], 0, corner[1], Direction.EAST) != null,
                    "bottom corner " + corner[0] + "," + corner[1] + " should take fuel from the side");
            require(refinery.getItemHandlerForProxy(corner[0], 0, corner[1], Direction.UP) == null,
                    "bottom corner top face should not take fuel");
        }
        require(refinery.getItemHandlerForProxy(0, 0, 2, Direction.EAST) == null, "back-middle should not take fuel");
        require(helper.getLevel().getCapability(net.neoforged.neoforge.capabilities.Capabilities.ItemHandler.BLOCK,
                        refinery.getBlockPos(), Direction.DOWN) == null,
                "the Access Port's bottom face must not expose an inventory");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void manualFuelBelowThresholdKeepsOverflow(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL, 4));
        while (refinery.addFuel(player.getMainHandItem(), player, InteractionHand.MAIN_HAND)) {}
        require(refinery.getBurnTimeRemaining() == 4 * COAL, "four coal should be accepted by hand");

        // 6400 ticks is below the manual threshold, so a coal block goes in and keeps all of its burn time.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COAL_BLOCK, 2));
        require(refinery.addFuel(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "fuel should be accepted by hand below " + RefineryAccessPortBlockEntity.MANUAL_FUEL_THRESHOLD + " ticks");
        require(refinery.getBurnTimeRemaining() == 4 * COAL + COAL_BLOCK,
                "manual fuelling should keep burn time past the threshold, got " + refinery.getBurnTimeRemaining());

        require(!refinery.addFuel(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "fuel must not be accepted by hand at or above the manual threshold");
        require(player.getMainHandItem().getCount() == 1, "only the accepted coal block should be used");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void automatedBlazeCakeTopUpWaitsForFiveSeconds(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        IItemHandler corner = cornerFuelInput(refinery);
        cornerFuelInput(refinery).insertItem(0, new ItemStack(Items.COAL), false);

        ItemStack cakes = new ItemStack(com.simibubi.create.AllItems.BLAZE_CAKE.get(), 2);
        require(corner.insertItem(0, cakes, false).getCount() == 1,
                "a Blaze Cake should upgrade regular fuel even above the 60s threshold");
        require(refinery.getBurnTimeRemaining() > RefineryAccessPortBlockEntity.AUTOMATED_CAKE_THRESHOLD,
                "the cake should have added burn time");
        require(corner.insertItem(0, cakes.copyWithCount(1), false).getCount() == 1,
                "a second cake must wait until less than 5s of superheated fuel remains");
        require(corner.insertItem(0, new ItemStack(Items.COAL), false).getCount() == 1,
                "regular fuel must not be accepted while superheated");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coolingItemsRemoveAllBurnTime(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SNOWBALL, 4));

        require(!refinery.coolDown(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "cooling an unlit refinery should do nothing");
        require(player.getMainHandItem().getCount() == 4, "cooling an unlit refinery must not use the item");

        cornerFuelInput(refinery).insertItem(0, new ItemStack(Items.COAL_BLOCK), false);
        require(refinery.coolDown(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "a snowball should put the fuel out");
        require(refinery.getBurnTimeRemaining() == 0, "all burn time should be gone, " + refinery.getBurnTimeRemaining() + " left");
        require(refinery.getHeatLevel() == com.resourceful_refinement.utilities.heating.ExtendedHeatCondition.NONE,
                "the refinery should no longer be heated");
        require(player.getMainHandItem().getCount() == 3, "one snowball should be used");

        cornerFuelInput(refinery).insertItem(0, new ItemStack(Items.COAL), false);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.POWDER_SNOW_BUCKET));
        require(refinery.coolDown(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "powder snow should put the fuel out");
        require(player.getMainHandItem().is(Items.BUCKET), "powder snow should leave an empty bucket");

        require(!refinery.coolDown(new ItemStack(Items.IRON_INGOT), player, InteractionHand.MAIN_HAND),
                "items without the cools_refinery tag must not cool the refinery");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void manualFuelRefusesLavaAndKeepsBucket(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.LAVA_BUCKET));

        require(!refinery.addFuel(player.getMainHandItem(), player, InteractionHand.MAIN_HAND),
                "a lava bucket must not be accepted by hand");
        require(player.getMainHandItem().is(Items.LAVA_BUCKET), "the player should keep the lava bucket");
        require(refinery.getBurnTimeRemaining() == 0, "lava should not add burn time");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void idleRefineryKeepsItsFuel(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        cornerFuelInput(refinery).insertItem(0, new ItemStack(Items.COAL), false);
        require(refinery.getBurnTimeRemaining() == COAL, "coal should have been accepted");
        helper.runAfterDelay(40, () -> {
            require(refinery.getBurnTimeRemaining() == COAL,
                    "a refinery with no recipe running should not burn fuel, " + refinery.getBurnTimeRemaining() + " left");
            helper.succeed();
        });
    }

    /** Full loop: low burn time, gauge orders from the network, package is burned, and the gauge can order again. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void gaugeRestocksFuelThroughPackager(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        PackagerBlockEntity packager = placePackagerAt(helper, refinery, 0, Direction.NORTH);
        UUID network = UUID.randomUUID();
        FactoryPanelBehaviour gauge = placeGauge(helper, packager, network, new ItemStack(Items.COAL), 2);

        BlockPos barrel = new BlockPos(11, 1, 11);
        helper.setBlock(barrel, Blocks.BARREL);
        ((BarrelBlockEntity) helper.getBlockEntity(barrel)).setItem(0, new ItemStack(Items.COAL, 64));
        PackagerBlockEntity source = placePackager(helper, barrel.north(), Direction.NORTH);
        helper.setBlock(barrel.north().above(), AllBlocks.STOCK_LINK.getDefaultState()
                .setValue(PackagerLinkBlock.FACE, AttachFace.FLOOR));
        ((PackagerLinkBlockEntity) helper.getBlockEntity(barrel.north().above())).behaviour.freqId = network;

        helper.startSequence()
                .thenWaitUntil(() -> require(!source.heldBox.isEmpty(), "the gauge should order fuel for an unlit refinery"))
                .thenExecute(() -> {
                    require(countIn(source.heldBox) == 2, "the gauge should order its target amount, got " + countIn(source.heldBox));
                    require(gauge.getPromised() == 2, "ordered fuel should be promised");
                    require(packager.unwrapBox(source.heldBox, true), "the refinery should accept the package");
                    require(packager.unwrapBox(source.heldBox, false), "the refinery should unpack the package");
                    require(refinery.getBurnTimeRemaining() == 2 * COAL,
                            "every fuel item in the package should burn, got " + refinery.getBurnTimeRemaining());
                    require(gauge.getPromised() == 0, "delivered fuel should clear the gauge's promise");
                    source.heldBox = ItemStack.EMPTY;
                })
                .thenExecuteAfter(150, () -> {
                    require(source.heldBox.isEmpty(), "a fuelled refinery must not be restocked");
                    refinery.coolDown(new ItemStack(Items.SNOWBALL), helper.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
                })
                .thenWaitUntil(() -> require(!source.heldBox.isEmpty(), "the gauge should order again once fuel runs out"))
                .thenSucceed();
    }

    @GameTest(template = "empty")
    public static void gaugeFuelLevelFollowsTargetAndThreshold(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        PackagerBlockEntity packager = placePackagerAt(helper, refinery, 0, Direction.NORTH);
        ItemStack stick = new ItemStack(Items.STICK);
        int stickTime = stick.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING);
        FactoryPanelBehaviour gauge = placeGauge(helper, packager, UUID.randomUUID(), stick, 64);
        gauge.panelBE().restocker = true; // normally set by the gauge's first lazy tick

        for (int i = 0; i < 3; i++) cornerFuelInput(refinery).insertItem(0, stick, false);
        require(refinery.getBurnTimeRemaining() == 3 * stickTime, "three sticks should have been burned");
        require(gauge.getLevelInStorage() == 3, "below 60s the gauge should see burn time as sticks, got " + gauge.getLevelInStorage());
        require(refinery.getAutomatedFuelStock(stick, 2) >= 2, "burn time covering the target should satisfy the gauge");

        cornerFuelInput(refinery).insertItem(0, new ItemStack(Items.COAL), false);
        require(gauge.getLevelInStorage() >= 64, "at 60s or more the gauge must be satisfied whatever its target");
        require(!packager.unwrapBox(box(new ItemStack(Items.COAL, 4)), true), "packages must wait while 60s or more remains");

        refinery.coolDown(new ItemStack(Items.SNOWBALL), helper.makeMockPlayer(GameType.SURVIVAL), InteractionHand.MAIN_HAND);
        for (ItemStack unusable : List.of(new ItemStack(Items.IRON_INGOT), new ItemStack(Items.LAVA_BUCKET))) {
            require(refinery.getAutomatedFuelStock(unusable, 1) >= 1, "gauges must not order " + unusable + " as fuel");
            require(!packager.unwrapBox(box(unusable), true), unusable + " must not be unpacked as fuel");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void packagerFillsItemInputsWithoutLoss(GameTestHelper helper) {
        RefineryAccessPortBlockEntity refinery = placeRefinery(helper);
        BlockPos corner = BuildableCell.toWorld(refinery.getBlockPos(), Direction.NORTH, new Vec3i(-1, 2, 0));
        BlockPos middle = BuildableCell.toWorld(refinery.getBlockPos(), Direction.NORTH, new Vec3i(0, 2, 0));
        Direction outward = Direction.fromDelta(corner.getX() - middle.getX(), 0, corner.getZ() - middle.getZ());
        PackagerBlockEntity packager = placePackagerAt(helper, refinery, 2, outward);
        FactoryPanelBehaviour gauge = placeGauge(helper, packager, UUID.randomUUID(), new ItemStack(Items.IRON_INGOT), 32);

        ItemStack tooMuch = box(new ItemStack(Items.IRON_INGOT, 64), new ItemStack(Items.IRON_INGOT, 64));
        require(!packager.unwrapBox(tooMuch, true), "a package that doesn't fit must be refused, not partly voided");
        require(packager.unwrapBox(box(new ItemStack(Items.IRON_INGOT, 20), new ItemStack(Items.REDSTONE, 5)), true),
                "a package that fits should be accepted");
        require(packager.unwrapBox(box(new ItemStack(Items.IRON_INGOT, 20), new ItemStack(Items.REDSTONE, 5)), false),
                "a package that fits should be unpacked");
        require(refinery.itemInput.getStackInSlot(0).getCount() == 20 && refinery.itemInput.getStackInSlot(1).getCount() == 5,
                "both items should reach the inputs in full");

        // Let the packager find the inventory and the gauge find the packager.
        helper.succeedWhen(() -> {
            require(gauge.panelBE().restocker, "the gauge should monitor the packager");
            require(gauge.getLevelInStorage() == 20, "the gauge should read the item input, got " + gauge.getLevelInStorage());
            require(!gauge.satisfied, "20 of 32 should count as low stock");
        });
    }

    /** Places the front corner proxy at height {@code dy}, with a packager on its {@code side} face. */
    private static PackagerBlockEntity placePackagerAt(GameTestHelper helper, RefineryAccessPortBlockEntity refinery,
                                                       int dy, Direction side) {
        BlockPos corner = toRelative(helper, BuildableCell.toWorld(refinery.getBlockPos(), Direction.NORTH, new Vec3i(-1, dy, 0)));
        helper.setBlock(corner, ModBlocks.REFINERY_PROXY.get().defaultBlockState());
        ((RefineryProxyBlockEntity) helper.getBlockEntity(corner)).setControllerData(refinery.getBlockPos(), -1, dy, 0);
        return placePackager(helper, corner.relative(side), side);
    }

    private static PackagerBlockEntity placePackager(GameTestHelper helper, BlockPos pos, Direction awayFromTarget) {
        helper.setBlock(pos, AllBlocks.PACKAGER.getDefaultState().setValue(PackagerBlock.FACING, awayFromTarget));
        return (PackagerBlockEntity) helper.getBlockEntity(pos);
    }

    private static FactoryPanelBehaviour placeGauge(GameTestHelper helper, PackagerBlockEntity packager, UUID network,
                                                    ItemStack item, int target) {
        BlockPos pos = toRelative(helper, packager.getBlockPos()).above();
        helper.setBlock(pos, AllBlocks.FACTORY_GAUGE.getDefaultState().setValue(FactoryPanelBlock.FACE, AttachFace.FLOOR));
        FactoryPanelBlockEntity panel = (FactoryPanelBlockEntity) helper.getBlockEntity(pos);
        panel.addPanel(FactoryPanelBlock.PanelSlot.BOTTOM_LEFT, network);
        FactoryPanelBehaviour gauge = panel.panels.get(FactoryPanelBlock.PanelSlot.BOTTOM_LEFT);
        gauge.setFilter(item);
        gauge.count = target;
        gauge.upTo = true;
        gauge.recipeAddress = "refinery";
        return gauge;
    }

    /** {@link GameTestHelper#relativePos} turns positions by 180 degrees in unrotated tests, so convert directly. */
    private static BlockPos toRelative(GameTestHelper helper, BlockPos absolute) {
        return absolute.subtract(helper.absolutePos(BlockPos.ZERO));
    }

    private static ItemStack box(ItemStack... items) {
        ItemStackHandler contents = new ItemStackHandler(9);
        for (int i = 0; i < items.length; i++) contents.setStackInSlot(i, items[i].copy());
        return PackageItem.containing(contents);
    }

    private static int countIn(ItemStack box) {
        ItemStackHandler contents = PackageItem.getContents(box);
        int count = 0;
        for (int i = 0; i < contents.getSlots(); i++) count += contents.getStackInSlot(i).getCount();
        return count;
    }

    private static RefineryAccessPortBlockEntity placeRefinery(GameTestHelper helper) {
        helper.setBlock(MACHINE, ModBlocks.REFINERY_ACCESS_PORT.get().defaultBlockState()
                .setValue(RefineryAccessPortBlock.FACING, Direction.NORTH));
        if (!(helper.getBlockEntity(MACHINE) instanceof RefineryAccessPortBlockEntity refinery)) {
            throw new GameTestAssertException("refinery access port block entity missing");
        }
        refinery.onAssembled(3, List.of());
        return refinery;
    }

    private static IItemHandler cornerFuelInput(RefineryAccessPortBlockEntity refinery) {
        IItemHandler handler = refinery.getItemHandlerForProxy(-1, 0, 0, Direction.WEST);
        require(handler != null, "bottom corner should expose the fuel input");
        return handler;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
