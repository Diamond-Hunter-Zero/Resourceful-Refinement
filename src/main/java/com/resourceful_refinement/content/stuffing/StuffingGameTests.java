package com.resourceful_refinement.content.stuffing;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModDataComponents;
import com.resourceful_refinement.registry.ModFluids;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.util.Arrays;
import java.util.List;

/** Stuffing turning into wool, and Stuffing Skins being filled into their finished items. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class StuffingGameTests {
    private static final BlockPos POS = new BlockPos(5, 2, 5);
    private static final List<StuffingSkinBlock> SKINS = List.of(ModBlocks.PLUSHIE_SKIN.get(), ModBlocks.SPORTS_BALL_SKIN.get());

    private StuffingGameTests() {}

    @GameTest(template = "empty")
    public static void placedStuffingBecomesWool(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos byBlock = helper.absolutePos(POS);
        level.setBlockAndUpdate(byBlock, ModFluids.STUFFING.block.get().defaultBlockState());
        helper.assertBlockPresent(Blocks.WHITE_WOOL, POS);

        BlockPos byCommand = byBlock.above();
        level.getServer().getCommands().performPrefixedCommand(
                level.getServer().createCommandSourceStack().withLevel(level).withSuppressedOutput(),
                "setblock %d %d %d resourceful_refinement:stuffing".formatted(byCommand.getX(), byCommand.getY(), byCommand.getZ()));
        helper.assertBlockPresent(Blocks.WHITE_WOOL, POS.above());

        BucketItem bucket = ModFluids.STUFFING.bucket.get();
        require(bucket.emptyContents(null, level, byBlock.east(), null, new ItemStack(bucket)), "the bucket should empty");
        helper.assertBlockPresent(Blocks.WHITE_WOOL, POS.east());
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skinsConnectToPipesOnlyThroughTheirBack(GameTestHelper helper) {
        for (Direction facing : Direction.values()) {
            helper.setBlock(POS, skin(ModBlocks.PLUSHIE_SKIN.get(), facing));
            for (Direction side : Direction.values()) {
                require((handler(helper, side) != null) == (side == facing.getOpposite()),
                        "a skin facing " + facing + " has the wrong pipe connection on " + side);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skinBackGoesAgainstTheClickedBlock(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (Direction face : Direction.values()) {
            BlockPos clicked = helper.absolutePos(POS);
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(clicked).relative(face, 0.5), face, clicked, false);
            helper.setBlock(POS, Blocks.STONE);
            BlockState placed = ModBlocks.PLUSHIE_SKIN.get().getStateForPlacement(new BlockPlaceContext(
                    new UseOnContext(helper.getLevel(), player, InteractionHand.MAIN_HAND, new ItemStack(ModItems.PLUSHIE_SKIN_ITEM.get()), hit)));
            require(StuffingSkinBlock.getPipeFace(placed) == face.getOpposite(), "clicking " + face + " gave " + placed);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skinsOnlyTakeStuffingAndNeverGiveItBack(GameTestHelper helper) {
        helper.setBlock(POS, skin(ModBlocks.PLUSHIE_SKIN.get(), Direction.UP));
        IFluidHandler tank = handler(helper, Direction.DOWN);
        require(tank.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE) == 0, "a skin should refuse water");
        require(tank.fill(stuffing(999), FluidAction.EXECUTE) == 999, "a skin should accept stuffing");
        require(tank.drain(500, FluidAction.EXECUTE).isEmpty() && tank.drain(stuffing(500), FluidAction.EXECUTE).isEmpty(),
                "stuffing should not drain back out");
        require(tank.fill(stuffing(500), FluidAction.SIMULATE) == 1, "a skin should hold exactly 1000 mB");

        // A partly filled skin keeps its contents across a save, and stays until the last millibucket arrives.
        var registries = helper.getLevel().registryAccess();
        StuffingSkinBlockEntity skin = helper.getBlockEntity(POS);
        StuffingSkinBlockEntity copy = new StuffingSkinBlockEntity(skin.getType(), skin.getBlockPos(), skin.getBlockState());
        copy.loadWithComponents(skin.saveWithoutMetadata(registries), registries);
        require(copy.tank.getFluidAmount() == 999, "saved skins should keep their stuffing");
        helper.runAfterDelay(5, () -> {
            helper.assertBlockPresent(ModBlocks.PLUSHIE_SKIN.get(), POS);
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void fullSkinsDropTheirItem(GameTestHelper helper) {
        for (int i = 0; i < SKINS.size(); i++) {
            BlockPos pos = POS.east(i * 5);
            helper.setBlock(pos, skin(SKINS.get(i), Direction.UP));
            StuffingSkinBlockEntity skin = helper.getBlockEntity(pos);
            skin.tank.fill(stuffing(1000), FluidAction.EXECUTE);
        }
        helper.runAfterDelay(3, () -> {
            ItemStack plushie = onlyItemAt(helper, POS);
            require(plushie.is(ModItems.PLUSHIE_ITEM.get()) && plushie.getCount() == 1, "expected one plushie, got " + plushie);
            ItemStack ball = onlyItemAt(helper, POS.east(5));
            require(ball.is(ModItems.SPORTS_BALL.get()) && ball.getCount() == 1, "expected one ball, got " + ball);
            require(ball.get(ModDataComponents.BALL_TYPE.get()) == 1, "the football skin should make a football");
            helper.assertBlockPresent(Blocks.AIR, POS);
            helper.assertBlockPresent(Blocks.AIR, POS.east(5));
            helper.succeed();
        });
    }

    /** Tank, pump and pipe fill a skin; once it drops, the same open pipe spills wool. */
    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void pipedStuffingFillsSkinThenSpillsWool(GameTestHelper helper) {
        BlockPos tankPos = new BlockPos(2, 2, 5);
        BlockPos pumpPos = tankPos.east();
        BlockPos pipePos = pumpPos.east();
        BlockPos outlet = pipePos.east();
        helper.setBlock(tankPos, AllBlocks.FLUID_TANK.get());
        helper.setBlock(outlet, skin(ModBlocks.PLUSHIE_SKIN.get(), Direction.EAST));
        helper.setBlock(pipePos, AllBlocks.GLASS_FLUID_PIPE.getDefaultState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.X));
        helper.setBlock(pumpPos, AllBlocks.MECHANICAL_PUMP.getDefaultState().setValue(PumpBlock.FACING, Direction.EAST));
        helper.setBlock(pumpPos.above(), AllBlocks.COGWHEEL.getDefaultState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        helper.setBlock(pumpPos.above().west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.EAST));
        helper.runAfterDelay(2, () -> {
            IFluidHandler tank = helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(tankPos), null);
            require(tank != null && tank.fill(stuffing(4000), FluidAction.EXECUTE) == 4000, "the source tank should fill");
        });
        boolean[] dropped = {false};
        helper.onEachTick(() -> {
            if (!dropped[0] && !helper.getBlockState(outlet).is(ModBlocks.PLUSHIE_SKIN.get())) {
                require(onlyItemAt(helper, outlet).is(ModItems.PLUSHIE_ITEM.get()), "the piped skin should drop a plushie");
                dropped[0] = true;
            }
        });
        helper.succeedWhen(() -> {
            helper.assertTrue(dropped[0], "the skin was never filled");
            helper.assertBlockPresent(Blocks.WHITE_WOOL, outlet);
        });
    }

    @GameTest(template = "empty")
    public static void basinMixesStuffing(GameTestHelper helper) {
        helper.setBlock(POS, AllBlocks.BASIN.get());
        BasinBlockEntity basin = helper.getBlockEntity(POS);
        ItemHandlerHelper.insertItem(basin.getInputInventory(), new ItemStack(Items.RED_WOOL), false);
        ItemHandlerHelper.insertItem(basin.getInputInventory(), new ItemStack(Items.STRING), false);
        basin.inputTank.getCapability().fill(new FluidStack(Fluids.WATER, 1000), FluidAction.EXECUTE);

        var recipe = recipes(helper).byKey(id("mixing/stuffing_mixing")).orElseThrow(() -> new GameTestAssertException("no stuffing recipe")).value();
        require(BasinRecipe.match(basin, recipe), "wool, string and water should match the stuffing recipe");
        require(BasinRecipe.apply(basin, recipe), "the stuffing recipe should run");
        FluidStack made = handler(helper, Direction.UP).drain(stuffing(2000), FluidAction.SIMULATE);
        require(made.getAmount() == 250, "expected 250 mB of stuffing, got " + made);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void skinsAreCraftedAndPlushieIsNot(GameTestHelper helper) {
        ItemStack carpet = new ItemStack(Items.ORANGE_CARPET), leather = new ItemStack(Items.LEATHER), none = ItemStack.EMPTY;
        ItemStack plushieSkin = craft(helper, carpet, new ItemStack(Items.COPPER_INGOT), carpet,
                none, AllBlocks.COGWHEEL.asStack(), none, carpet, none, carpet);
        require(plushieSkin.is(ModItems.PLUSHIE_SKIN_ITEM.get()), "expected a plushie skin, got " + plushieSkin);
        ItemStack ballSkin = craft(helper, none, leather, none, leather, new ItemStack(Items.STRING), leather, none, leather, none);
        require(ballSkin.is(ModItems.SPORTS_BALL_SKIN_ITEM.get()), "expected a sports ball skin, got " + ballSkin);
        require(recipes(helper).getRecipes().stream().noneMatch(recipe ->
                        recipe.value().getResultItem(helper.getLevel().registryAccess()).is(ModItems.PLUSHIE_ITEM.get())),
                "plushies should only come from filling a skin");
        for (StuffingSkinBlock skin : SKINS) {
            List<ItemStack> drops = Block.getDrops(skin.defaultBlockState(), helper.getLevel(), helper.absolutePos(POS), null);
            require(drops.size() == 1 && drops.get(0).is(skin.asItem()), "an unfinished skin should drop itself, got " + drops);
        }
        helper.succeed();
    }

    private static ItemStack craft(GameTestHelper helper, ItemStack... grid) {
        CraftingInput input = CraftingInput.of(3, 3, Arrays.asList(grid));
        return recipes(helper).getRecipeFor(RecipeType.CRAFTING, input, helper.getLevel())
                .map(recipe -> recipe.value().assemble(input, helper.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static RecipeManager recipes(GameTestHelper helper) {
        return helper.getLevel().getRecipeManager();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, path);
    }

    private static BlockState skin(StuffingSkinBlock block, Direction facing) {
        return block.defaultBlockState().setValue(StuffingSkinBlock.FACING, facing);
    }

    private static FluidStack stuffing(int amount) {
        return new FluidStack(ModFluids.STUFFING.source.get(), amount);
    }

    private static IFluidHandler handler(GameTestHelper helper, Direction side) {
        return helper.getLevel().getCapability(Capabilities.FluidHandler.BLOCK, helper.absolutePos(POS), side);
    }

    private static ItemStack onlyItemAt(GameTestHelper helper, BlockPos pos) {
        List<ItemEntity> items = helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new net.minecraft.world.phys.AABB(helper.absolutePos(pos)).inflate(1.0));
        require(items.size() == 1, "expected one dropped item at " + pos + ", found " + items);
        return items.get(0).getItem();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
