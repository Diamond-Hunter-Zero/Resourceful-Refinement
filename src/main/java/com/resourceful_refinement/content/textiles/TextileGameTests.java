package com.resourceful_refinement.content.textiles;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.paint_nozzle.PaintNozzleBlock;
import com.resourceful_refinement.content.paint_nozzle.PaintNozzleBlockEntity;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModItems;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ComposterBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Jute growing, dropping and generating, and Wadding Blocks behaving like wool that soaks up water once. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class TextileGameTests {
    private static final BlockPos POS = new BlockPos(7, 4, 7);

    private TextileGameTests() {}

    @GameTest(template = "empty")
    public static void juteIsPlantedOnFarmlandAndGrowsThreeTall(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.GRASS_BLOCK);
        plantSeeds(helper);
        helper.assertBlockPresent(Blocks.AIR, POS);
        helper.setBlock(POS.below(), Blocks.FARMLAND);
        plantSeeds(helper);
        assertPlant(helper, JutePart.SINGLE);
        grow(helper, POS);
        assertPlant(helper, JutePart.BOTTOM, JutePart.TOP);
        grow(helper, POS.above());
        assertPlant(helper, JutePart.BOTTOM, JutePart.MIDDLE, JutePart.TOP);
        grow(helper, POS.above(2));
        assertPlant(helper, JutePart.BOTTOM, JutePart.MIDDLE, JutePart.TOP);

        helper.setBlock(POS.above(2), Blocks.AIR);
        assertPlant(helper, JutePart.BOTTOM, JutePart.TOP);
        helper.setBlock(POS, Blocks.AIR);
        helper.assertBlockProperty(POS.above(), JuteBlock.PART, JutePart.TOP); // still not a base, so no guaranteed seed
        helper.runAfterDelay(3, () -> {
            helper.assertBlockPresent(Blocks.AIR, POS.above());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void juteIsTaggedAsACrop(GameTestHelper helper) {
        ItemStack seeds = new ItemStack(ModItems.JUTE_SEEDS.get());
        for (var tag : List.of(Tags.Items.SEEDS, ItemTags.PARROT_FOOD, ItemTags.CHICKEN_FOOD)) require(seeds.is(tag), "jute seeds should be in " + tag);
        require(ComposterBlock.getValue(seeds) == 0.3f, "jute seeds should have a 30% composting chance");
        require(new ItemStack(ModItems.JUTE_FIBRE.get()).is(Tags.Items.STRINGS), "jute fibre should count as string");
        require(new ItemStack(ModItems.JUTE_STALKS.get()).is(AllTags.AllItemTags.PULPIFIABLE.tag), "jute stalks should be pulpifiable");
        for (var tag : List.of(BlockTags.BEE_GROWABLES, BlockTags.MAINTAINS_FARMLAND, BlockTags.MINEABLE_WITH_AXE, BlockTags.CROPS)) {
            require(ModBlocks.JUTE.get().defaultBlockState().is(tag), "jute should be in " + tag);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void boneMealGrowsJuteOneSectionAtATime(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.FARMLAND);
        helper.setBlock(POS, ModBlocks.JUTE.get());
        ItemStack boneMeal = new ItemStack(Items.BONE_MEAL, 3);
        BlockPos base = helper.absolutePos(POS);
        helper.setBlock(POS.above(), Blocks.STONE);
        require(!BoneMealItem.applyBonemeal(boneMeal, helper.getLevel(), base, null), "a blocked plant should not use bone meal");
        helper.setBlock(POS.above(), Blocks.AIR);
        require(BoneMealItem.applyBonemeal(boneMeal, helper.getLevel(), base, null), "a young plant should accept bone meal");
        assertPlant(helper, JutePart.BOTTOM, JutePart.TOP);
        require(BoneMealItem.applyBonemeal(boneMeal, helper.getLevel(), base, null), "the base should accept bone meal");
        assertPlant(helper, JutePart.BOTTOM, JutePart.MIDDLE, JutePart.TOP);
        for (int i = 0; i < 3; i++) {
            require(!BoneMealItem.applyBonemeal(boneMeal, helper.getLevel(), base.above(i), null), "a full plant should not use bone meal");
        }
        require(boneMeal.getCount() == 1, "only successful uses should cost bone meal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void beesGrowJute(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.FARMLAND);
        helper.setBlock(POS, ModBlocks.JUTE.get());
        Bee bee = helper.spawn(EntityType.BEE, POS.above(2));
        Goal growCrops = bee.getGoalSelector().getAvailableGoals().stream().map(WrappedGoal::getGoal)
                .filter(goal -> goal.getClass().getSimpleName().equals("BeeGrowCropGoal")).findFirst().orElseThrow();
        for (int i = 0; i < 1000; i++) growCrops.tick(); // about 65 visits, all in one tick so the bee can't fly off
        assertPlant(helper, JutePart.BOTTOM, JutePart.MIDDLE, JutePart.TOP);
        CompoundTag data = bee.saveWithoutId(new CompoundTag());
        require(data.getInt("CropsGrownSincePollination") == 8, "two sections should take 8 visits, took " + data.getInt("CropsGrownSincePollination"));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void juteDropsDependOnItsPart(GameTestHelper helper) {
        for (JutePart part : JutePart.values()) {
            boolean base = part == JutePart.SINGLE || part == JutePart.BOTTOM;
            assertDropRate(helper, part, ModItems.JUTE_STALKS.get(), part == JutePart.SINGLE ? 0 : 0.4);
            assertDropRate(helper, part, ModItems.JUTE_SEEDS.get(), base ? 1 : 0.07);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mechanicalSawCutsJuteAboveTheBase(GameTestHelper helper) {
        helper.setBlock(POS.below(), Blocks.FARMLAND);
        for (int i = 0; i < 3; i++) helper.setBlock(POS.above(i), ModBlocks.JUTE.get());
        BlockPos saw = POS.above().west();
        helper.setBlock(saw, AllBlocks.MECHANICAL_SAW.getDefaultState().setValue(SawBlock.FACING, Direction.EAST));
        helper.setBlock(saw.west(), AllBlocks.CREATIVE_MOTOR.getDefaultState().setValue(CreativeMotorBlock.FACING, Direction.EAST));
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.AIR, POS.above());
            helper.assertBlockPresent(Blocks.AIR, POS.above(2));
            assertPlant(helper, JutePart.SINGLE);
        });
    }

    @GameTest(template = "empty")
    public static void juteGeneratesInItsBiomes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Map.of("jungle", "patch_jute", "bamboo_jungle", "patch_jute", "swamp", "patch_jute", "mangrove_swamp", "patch_jute",
                "river", "patch_jute_river", "lush_caves", "patch_jute_lush_caves").forEach((biome, feature) -> {
            ResourceKey<PlacedFeature> key = ResourceKey.create(Registries.PLACED_FEATURE, id(feature));
            boolean present = level.registryAccess().registryOrThrow(Registries.BIOME).get(ResourceLocation.withDefaultNamespace(biome))
                    .getGenerationSettings().features().stream().anyMatch(step -> step.stream().anyMatch(placed -> placed.is(key)));
            require(present, biome + " should generate " + feature);
        });

        for (BlockPos pos : BlockPos.betweenClosed(POS.offset(-5, -1, -5), POS.offset(5, -1, 5))) helper.setBlock(pos, Blocks.GRASS_BLOCK);
        var patch = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(id("patch_jute"));
        for (int seed = 0; seed < 5; seed++) { // overlapping patches shouldn't stack plants on top of each other
            patch.place(level, level.getChunkSource().getGenerator(), RandomSource.create(seed), helper.absolutePos(POS));
        }
        int plants = 0;
        for (BlockPos pos : BlockPos.betweenClosed(POS.offset(-5, 0, -5), POS.offset(5, 0, 5))) {
            if (!helper.getBlockState(pos).is(ModBlocks.JUTE.get())) continue;
            plants++;
            helper.assertBlockProperty(pos, JuteBlock.PART, JutePart.BOTTOM);
            boolean tall = helper.getBlockState(pos.above(2)).is(ModBlocks.JUTE.get());
            helper.assertBlockProperty(pos.above(), JuteBlock.PART, tall ? JutePart.MIDDLE : JutePart.TOP);
            if (tall) helper.assertBlockProperty(pos.above(2), JuteBlock.PART, JutePart.TOP);
            helper.assertBlockNotPresent(ModBlocks.JUTE.get(), pos.above(3));
        }
        require(plants > 1, "a patch should hold several plants");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void waddingAbsorbsConnectedSourcesInItsCubeOnce(GameTestHelper helper) {
        // Everything happens in one tick, so none of this water has time to flow.
        List<BlockPos> connected = Stream.of(new BlockPos(0, 0, 1), new BlockPos(0, 0, 2), new BlockPos(0, 1, 2), new BlockPos(0, 2, 2),
                new BlockPos(1, 2, 2), new BlockPos(2, 2, 2)).map(POS::offset).toList();
        BlockPos outside = POS.offset(0, 0, 3), separate = POS.offset(0, 2, 0), waterlogged = POS.below();
        connected.forEach(pos -> helper.setBlock(pos, Blocks.WATER));
        helper.setBlock(outside, Blocks.WATER);
        helper.setBlock(separate, Blocks.WATER);
        helper.setBlock(POS.above(), Blocks.STONE);
        helper.setBlock(waterlogged, Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
        helper.setBlock(POS, ModBlocks.WADDING_BLOCK.get());
        helper.assertBlockPresent(ModBlocks.DAMP_WADDING_BLOCK.get(), POS);
        connected.forEach(pos -> helper.assertBlockPresent(Blocks.AIR, pos));
        require(helper.getBlockState(waterlogged).getFluidState().isEmpty(), "waterlogged blocks should be drained");
        helper.assertBlockPresent(Blocks.WATER, outside);
        helper.assertBlockPresent(Blocks.WATER, separate);
        helper.setBlock(connected.get(0), Blocks.WATER);
        helper.assertBlockPresent(Blocks.WATER, connected.get(0));

        helper.setBlock(POS, ModBlocks.WADDING_BLOCK.get()); // replaced by a dry block, it absorbs again
        helper.assertBlockPresent(ModBlocks.DAMP_WADDING_BLOCK.get(), POS);
        helper.setBlock(POS, Blocks.AIR);
        helper.setBlock(POS, ModBlocks.WADDING_BLOCK.get()); // only the separate source is left in range
        helper.assertBlockPresent(ModBlocks.WADDING_BLOCK.get(), POS);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void onlyDryWaddingBurns(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(POS);
        BlockState dry = ModBlocks.WADDING_BLOCK.get().defaultBlockState(), damp = ModBlocks.DAMP_WADDING_BLOCK.get().defaultBlockState();
        BlockState wool = Blocks.WHITE_WOOL.defaultBlockState();
        require(dry.getFlammability(helper.getLevel(), pos, Direction.UP) == wool.getFlammability(helper.getLevel(), pos, Direction.UP)
                && dry.isFlammable(helper.getLevel(), pos, Direction.UP) && dry.ignitedByLava(), "wadding should burn like wool");
        require(!damp.isFlammable(helper.getLevel(), pos, Direction.UP) && !damp.ignitedByLava(), "damp wadding should not burn");
        require(burnTime(dry) == burnTime(wool) && burnTime(damp) == 0, "only dry wadding should be fuel");
        for (BlockState state : new BlockState[]{dry, damp}) {
            require(state.is(BlockTags.OCCLUDES_VIBRATION_SIGNALS) && state.is(BlockTags.DAMPENS_VIBRATIONS), "both should muffle vibrations");
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            state.getBlock().fallOn(helper.getLevel(), state, pos, player, 13); // 10 damage on a normal block
            require(player.getHealth() == player.getMaxHealth() - 5, "wadding should halve fall damage, left " + player.getHealth());
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void sprayedWaterSoaksSpongesAndWadding(GameTestHelper helper) {
        spray(helper, POS, Blocks.SPONGE);
        spray(helper, POS.south(4), ModBlocks.WADDING_BLOCK.get());
        helper.succeedWhen(() -> {
            helper.assertBlockPresent(Blocks.WET_SPONGE, POS);
            helper.assertBlockPresent(ModBlocks.DAMP_WADDING_BLOCK.get(), POS.south(4));
        });
    }

    private static void spray(GameTestHelper helper, BlockPos target, Block block) {
        helper.setBlock(target, block);
        BlockPos nozzle = target.west(3);
        helper.setBlock(nozzle, ModBlocks.PAINT_NOZZLE.get().defaultBlockState()
                .setValue(PaintNozzleBlock.FACING, Direction.EAST).setValue(PaintNozzleBlock.VALVE_OPEN, true));
        ((PaintNozzleBlockEntity) helper.getBlockEntity(nozzle)).tank.fill(new FluidStack(Fluids.WATER, 500), FluidAction.EXECUTE);
    }

    private static void plantSeeds(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack seeds = new ItemStack(ModItems.JUTE_SEEDS.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, seeds);
        BlockPos ground = helper.absolutePos(POS.below());
        seeds.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false)));
    }

    /** Enough random ticks for one more section to grow. */
    private static void grow(GameTestHelper helper, BlockPos pos) {
        for (int i = 0; i < 16; i++) helper.randomTick(pos);
    }

    private static void assertPlant(GameTestHelper helper, JutePart... parts) {
        for (int i = 0; i < parts.length; i++) {
            helper.assertBlockPresent(ModBlocks.JUTE.get(), POS.above(i));
            helper.assertBlockProperty(POS.above(i), JuteBlock.PART, parts[i]);
        }
        helper.assertBlockNotPresent(ModBlocks.JUTE.get(), POS.above(parts.length));
    }

    private static void assertDropRate(GameTestHelper helper, JutePart part, Item item, double expected) {
        int rolls = 4000, dropped = 0;
        BlockState state = ModBlocks.JUTE.get().defaultBlockState().setValue(JuteBlock.PART, part);
        for (int i = 0; i < rolls; i++) {
            for (ItemStack stack : Block.getDrops(state, helper.getLevel(), helper.absolutePos(POS), null)) {
                if (stack.is(item)) dropped += stack.getCount();
            }
        }
        double rate = (double) dropped / rolls;
        boolean certain = expected == 0 || expected == 1;
        require(Math.abs(rate - expected) <= (certain ? 0 : expected / 4), part + " dropped " + item + " at a rate of " + rate + ", expected " + expected);
    }

    private static int burnTime(BlockState state) {
        return new ItemStack(state.getBlock()).getBurnTime(null);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, path);
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
