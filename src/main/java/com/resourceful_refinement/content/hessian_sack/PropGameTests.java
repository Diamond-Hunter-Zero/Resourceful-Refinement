package com.resourceful_refinement.content.hessian_sack;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.forge_mould.recipe.MechanicalForgeMouldRecipeInput;
import com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipeInput;
import com.resourceful_refinement.content.road_barrier.RoadBarrierBlock;
import com.resourceful_refinement.content.traffic_cone.TrafficConeEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModEntities;
import com.resourceful_refinement.registry.ModFluids;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.registry.ModRecipeTypes;
import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import com.simibubi.create.AllItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.List;

/** The Hessian Sack keeping its items, the Traffic Cone being knocked about, and the Road Barrier's stripes. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class PropGameTests {
    private static final BlockPos POS = new BlockPos(7, 4, 7);

    private PropGameTests() {}

    @GameTest(template = "empty")
    public static void sackKeepsItsItemsWhenBrokenAndPlaced(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        helper.setBlock(POS, ModBlocks.HESSIAN_SACK.get());
        HessianSackBlockEntity sack = helper.getBlockEntity(POS);
        sack.setItem(0, new ItemStack(Items.APPLE, 5));
        sack.setItem(3, new ItemStack(Items.IRON_PICKAXE));
        helper.getLevel().destroyBlock(helper.absolutePos(POS), true);
        List<ItemEntity> drops = helper.getEntities(EntityType.ITEM, POS, 2);
        require(drops.size() == 1, "the sack should be the only drop, but there were " + drops.size());
        ItemStack dropped = drops.getFirst().getItem().copy();
        drops.getFirst().discard();
        require(dropped.is(ModItems.HESSIAN_SACK_ITEM.get()), "the drop should be a sack");

        Player player = player(helper, dropped);
        dropped.useOn(clickTopOf(helper, player, POS.below()));
        sack = helper.getBlockEntity(POS);
        require(sack.getItem(0).is(Items.APPLE) && sack.getItem(0).getCount() == 5, "the apples should be back in slot 0");
        require(sack.getItem(3).is(Items.IRON_PICKAXE), "the pickaxe should be back in slot 3");
        helper.assertBlockProperty(POS, HessianSackBlock.FACING, player.getDirection().getOpposite());
        require(ModBlocks.HESSIAN_SACK.get().defaultBlockState().is(BlockTags.MINEABLE_WITH_AXE), "axes should mine sacks");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sackSurvivesAnExplosionWithItsItems(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.HESSIAN_SACK.get());
        HessianSackBlockEntity sack = helper.getBlockEntity(POS);
        sack.setItem(0, new ItemStack(Items.DIAMOND, 7));
        Vec3 centre = Vec3.atCenterOf(helper.absolutePos(POS.above(2)));
        helper.getLevel().explode(null, centre.x, centre.y, centre.z, 3, Level.ExplosionInteraction.TNT);
        helper.assertBlockPresent(Blocks.AIR, POS);
        var drops = helper.getEntities(EntityType.ITEM, POS, 6);
        require(drops.size() == 1 && drops.getFirst().getItem().getOrDefault(DataComponents.CONTAINER,
                ItemContainerContents.EMPTY).copyOne().getCount() == 7, "the filled sack should drop");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void sackTakesItemsFromPipesButNotOtherSacks(GameTestHelper helper) {
        helper.setBlock(POS, ModBlocks.HESSIAN_SACK.get());
        var handler = helper.getLevel().getCapability(Capabilities.ItemHandler.BLOCK, helper.absolutePos(POS), Direction.UP);
        require(handler != null && handler.getSlots() == 4, "the sack should expose 4 slots");
        for (Item item : List.of(ModItems.HESSIAN_SACK_ITEM.get(), Items.SHULKER_BOX)) {
            require(!ItemHandlerHelper.insertItem(handler, new ItemStack(item), false).isEmpty(), item + " should be refused");
        }
        require(ItemHandlerHelper.insertItem(handler, new ItemStack(Items.COBBLESTONE, 64), false).isEmpty(), "cobblestone should fit");

        HessianSackBlockEntity sack = helper.getBlockEntity(POS);
        Player player = player(helper, new ItemStack(ModItems.HESSIAN_SACK_ITEM.get()));
        HessianSackMenu menu = new HessianSackMenu(1, player.getInventory(), sack);
        int held = HessianSackBlockEntity.SIZE + 27;
        require(menu.quickMoveStack(player, held).isEmpty(), "shift-clicking a sack into a sack should do nothing");
        player.getInventory().setItem(0, new ItemStack(Items.DIRT, 10));
        menu.quickMoveStack(player, held);
        require(sack.getItem(1).is(Items.DIRT) && player.getInventory().getItem(0).isEmpty(), "dirt should move to slot 1");
        menu.quickMoveStack(player, 0);
        require(sack.getItem(0).isEmpty(), "cobblestone should move to the player");

        require(HessianSackPile.copies(new ItemStack(Items.DIRT)) == 1, "one item shows once");
        require(HessianSackPile.copies(new ItemStack(Items.DIRT, 64)) == HessianSackPile.MAX_PER_STACK, "a full stack shows the most");
        require(HessianSackPile.copies(new ItemStack(Items.IRON_PICKAXE)) == 1, "a tool shows once");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void coneIsPlacedKnockedBackAndPickedUp(GameTestHelper helper) {
        for (int x = 3; x < 12; x++) for (int z = 3; z < 12; z++) helper.setBlock(new BlockPos(x, 3, z), Blocks.STONE);
        ItemStack stack = new ItemStack(ModItems.TRAFFIC_CONE.get(), 8);
        Player player = player(helper, stack);
        require(stack.getMaxStackSize() == 64, "cones should stack");
        stack.useOn(clickTopOf(helper, player, POS.below()));
        stack.useOn(clickTopOf(helper, player, POS.below()));
        TrafficConeEntity cone = onlyCone(helper);
        require(stack.getCount() == 7, "a second cone shouldn't fit in the same place");

        Vec3 start = cone.position();
        cone.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
        cone.hurt(helper.getLevel().damageSources().fall(), 100);
        cone.knockback(0.4, -1, 0);
        helper.runAfterDelay(15, () -> {
            require(cone.isAlive() && cone.getX() > start.x + 0.05, "a weak hit should move the cone, not break it");
            require(cone.getX() < start.x + 1.5, "it should resist some knockback");
            cone.interact(player, InteractionHand.MAIN_HAND);
            require(cone.isRemoved() && player.getMainHandItem().getCount() == 8, "it should return to the stack");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void coneDropsItselfWhenBrokenAndStacks(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.STONE);
        TrafficConeEntity bottom = helper.spawn(ModEntities.TRAFFIC_CONE.get(), Vec3.atBottomCenterOf(POS));
        TrafficConeEntity top = helper.spawn(ModEntities.TRAFFIC_CONE.get(), Vec3.atBottomCenterOf(POS).add(0, 1.2, 0));
        helper.runAfterDelay(20, () -> {
            require(Math.abs(top.getY() - bottom.getY() - bottom.getBbHeight()) < 0.01, "one cone should rest on the other");
            top.discard();
            bottom.hurt(helper.getLevel().damageSources().playerAttack(player(helper, ItemStack.EMPTY)), 20);
            require(bottom.isRemoved(), "a strong hit should break the cone");
            helper.assertItemEntityCountIs(ModItems.TRAFFIC_CONE.get(), POS, 2, 1);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void barrierIsCastScrapedPaintedAndTurned(GameTestHelper helper) {
        Level level = helper.getLevel();
        FluidStack concrete = new FluidStack(ModFluids.LIQUID_CONCRETE.source.get(), 500);
        for (boolean depot : new boolean[]{true, false}) {
            var input = new MechanicalForgeMouldRecipeInput(ItemStack.EMPTY, concrete, depot, ItemStack.EMPTY);
            boolean casts = level.getRecipeManager().getRecipeFor(ModRecipeTypes.MECHANICAL_FORGE_MOULD_TYPE.get(), input, level)
                    .filter(recipe -> recipe.value().getResultItem(level.registryAccess()).is(ModItems.ROAD_BARRIER_ITEM.get())).isPresent();
            require(casts == depot, "a barrier should only be cast on a Casting Depot");
        }

        helper.setBlock(POS.below(), Blocks.STONE);
        ItemStack barrier = new ItemStack(ModItems.ROAD_BARRIER_ITEM.get());
        Player player = player(helper, barrier);
        barrier.useOn(clickTopOf(helper, player, POS.below()));
        Direction facing = player.getDirection().getOpposite();
        helper.assertBlockProperty(POS, RoadBarrierBlock.FACING, facing);
        helper.assertBlockProperty(POS, RoadBarrierBlock.STRIPED, true);

        ItemStack dye = new ItemStack(Items.LIME_DYE, 2), axe = new ItemStack(Items.IRON_AXE);
        useOnBarrier(helper, player, dye);
        require(dye.getCount() == 2, "dye shouldn't be used up while the stripes are there");
        useOnBarrier(helper, player, axe);
        helper.assertBlockProperty(POS, RoadBarrierBlock.STRIPED, false);
        require(axe.getDamageValue() == 1, "scraping should wear the axe");
        useOnBarrier(helper, player, dye);
        helper.assertBlockProperty(POS, RoadBarrierBlock.STRIPED, true);
        require(dye.getCount() == 1, "painting should use one dye");

        useOnBarrier(helper, player, AllItems.WRENCH.asStack());
        helper.assertBlockProperty(POS, RoadBarrierBlock.FACING, facing.getClockWise());
        BlockState state = helper.getBlockState(POS);
        require(state.is(BlockTags.MINEABLE_WITH_PICKAXE) && state.requiresCorrectToolForDrops(), "it should need a pickaxe");
        level.destroyBlock(helper.absolutePos(POS), true);
        helper.assertItemEntityCountIs(ModItems.ROAD_BARRIER_ITEM.get(), POS, 2, 1);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void concreteIsRefined(GameTestHelper helper) {
        for (Item sand : List.of(Items.SAND, Items.RED_SAND)) {
            requireRefines(helper, 500, List.of(new ItemStack(sand, 2), new ItemStack(Items.GRAVEL, 2)), 500, 80);
            requireRefines(helper, 750, List.of(new ItemStack(sand, 2), new ItemStack(ModItems.SILICA.get())), 1000, 120);
        }
        for (String id : List.of("mechanical_forge_mould/soul_sand_casting", "tesla_coil/sand_to_glass_tesla")) {
            var recipe = helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, id));
            require(recipe.isPresent() && recipe.get().value().getIngredients().getFirst().test(new ItemStack(Items.RED_SAND)), id + " should take red sand");
        }
        helper.succeed();
    }

    private static void requireRefines(GameTestHelper helper, int water, List<ItemStack> items, int concrete, int ticks) {
        Level level = helper.getLevel();
        var type = ModRecipeTypes.FLUID_REFINERY_TYPE.get();
        var recipe = level.getRecipeManager().getRecipeFor(type, new FluidRefineryRecipeInput(items, List.of(new FluidStack(Fluids.WATER, water))), level)
                .orElseThrow(() -> new GameTestAssertException("no recipe for " + items)).value();
        FluidStack result = recipe.getFluidResults().getFirst();
        require(result.is(ModFluids.LIQUID_CONCRETE.source.get()) && result.getAmount() == concrete, "wrong result: " + result);
        require(recipe.getProcessingDuration() == ticks && recipe.getRequiredHeatCondition() == ExtendedHeatCondition.NONE, "wrong time or heat");
        List<ItemStack> tooFew = List.of(new ItemStack(Items.SAND), items.get(1));
        require(!recipe.matches(new FluidRefineryRecipeInput(tooFew, List.of(new FluidStack(Fluids.WATER, water))), level), "it should need 2 sand");
        require(!recipe.matches(new FluidRefineryRecipeInput(items, List.of(new FluidStack(Fluids.WATER, water - 1))), level), "it should need all the water");
    }

    @GameTest(template = "empty")
    public static void fencesWallsAndBarsJoinTheEndsOfABarrier(GameTestHelper helper) {
        for (Block block : List.of(Blocks.OAK_FENCE, Blocks.COBBLESTONE_WALL, Blocks.IRON_BARS)) {
            helper.setBlock(POS, Blocks.AIR);
            for (Direction side : Direction.Plane.HORIZONTAL) helper.setBlock(POS.relative(side), block);
            helper.setBlock(POS, ModBlocks.ROAD_BARRIER.get().defaultBlockState().setValue(RoadBarrierBlock.FACING, Direction.NORTH));
            requireJoined(helper, Direction.Axis.X);
            useOnBarrier(helper, player(helper, ItemStack.EMPTY), AllItems.WRENCH.asStack());
            requireJoined(helper, Direction.Axis.Z);
        }
        helper.succeed();
    }

    private static void requireJoined(GameTestHelper helper, Direction.Axis axis) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState state = helper.getBlockState(POS.relative(side));
            Direction inward = side.getOpposite();
            boolean joined = state.getBlock() instanceof WallBlock
                    ? state.getValue(List.of(WallBlock.SOUTH_WALL, WallBlock.WEST_WALL, WallBlock.NORTH_WALL, WallBlock.EAST_WALL).get(inward.get2DDataValue())) != WallSide.NONE
                    : state.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(inward));
            require(joined == (side.getAxis() == axis), state + " on the " + side + " side should only join a flat end");
        }
    }

    /** Clicks its side in the same order as the game: the block gets the item first, then the item is used on the block. */
    private static void useOnBarrier(GameTestHelper helper, Player player, ItemStack stack) {
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        BlockPos pos = helper.absolutePos(POS);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
        if (!helper.getBlockState(POS).useItemOn(stack, helper.getLevel(), player, InteractionHand.MAIN_HAND, hit).consumesAction()) {
            stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        }
    }

    @GameTest(template = "empty")
    public static void propsAreCraftable(GameTestHelper helper) {
        ItemStack sheet = new ItemStack(ModItems.HESSIAN_SHEET.get()), glue = new ItemStack(ModItems.GLUE_POT.get());
        ItemStack string = new ItemStack(Items.STRING), none = ItemStack.EMPTY;
        ItemStack residue = new ItemStack(ModItems.POLYMER_RESIDUE.get()), dye = new ItemStack(Items.ORANGE_DYE);
        requireCrafts(helper, ModItems.HESSIAN_SACK_ITEM.get(), List.of(string, none, string, sheet, glue, sheet, sheet, sheet, sheet));
        requireCrafts(helper, ModItems.TRAFFIC_CONE.get(), List.of(none, residue, none, residue, dye, residue, residue, none, residue));
        helper.succeed();
    }

    private static void requireCrafts(GameTestHelper helper, Item result, List<ItemStack> grid) {
        Level level = helper.getLevel();
        CraftingInput input = CraftingInput.of(3, 3, grid);
        require(level.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .filter(recipe -> recipe.value().assemble(input, level.registryAccess()).is(result)).isPresent(), result + " should be craftable");
    }

    private static TrafficConeEntity onlyCone(GameTestHelper helper) {
        List<TrafficConeEntity> cones = helper.getEntities(ModEntities.TRAFFIC_CONE.get(), POS, 3);
        require(cones.size() == 1, "expected 1 cone, not " + cones.size());
        return cones.getFirst();
    }

    private static Player player(GameTestHelper helper, ItemStack held) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(Vec3.atBottomCenterOf(helper.absolutePos(POS.west(3))));
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return player;
    }

    private static UseOnContext clickTopOf(GameTestHelper helper, Player player, BlockPos pos) {
        BlockPos absolute = helper.absolutePos(pos);
        return new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atBottomCenterOf(absolute.above()), Direction.UP, absolute, false));
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
