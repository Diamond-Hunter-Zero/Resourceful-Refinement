package com.resourceful_refinement.data;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.function.Supplier;

/**
 * v0.4 release pass: every breakable v0.4 block is pickaxe-mineable and drops correctly, and the natural
 * world features (Resonance Crystal, Crystal Fissure Bud, Mineral Deposit) take ~30s to break with any tool
 * and drop nothing.
 */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class BlockHarvestGameTests {
    private static final BlockPos POS = new BlockPos(1, 2, 1);

    /** Blocks that should drop themselves when mined with a pickaxe. */
    private static final List<Supplier<? extends Block>> DROPS_SELF = List.of(
            ModBlocks.BUCKET_EXCAVATOR, ModBlocks.DRILL_PYLON_HEAD, ModBlocks.HEAVY_PLATE_SHIELDING,
            ModBlocks.EMBOSSED_METAL_BLOCK, ModBlocks.LABORATORY_TILES, ModBlocks.METAL_LABORATORY_TILES,
            ModBlocks.DURASTEEL_PLATING, ModBlocks.CYCLOTRON_CONTROLLER, ModBlocks.GLARE_RELAY,
            ModBlocks.GLARE_EMITTER_DISH, ModBlocks.GLARE_KINETIC_RECEIVER, ModBlocks.TESLA_COIL,
            ModBlocks.BASIC_CHUNK_LOADER, ModBlocks.ADVANCED_CHUNK_LOADER, ModBlocks.RESOURCE_RESONATOR,
            ModBlocks.GLARE_CHROMATIC_TRANSCEIVER, ModBlocks.GLARE_TELEMETRY_TERMINAL, ModBlocks.LUX_TRANSCEIVER,
            ModBlocks.REMOTE_ENTANGLER_DEPOT, ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER, ModBlocks.LAUNCHPAD_CONTROLLER,
            ModBlocks.ARTIFICIAL_RESONANCE_CRYSTAL, ModBlocks.CHORUS_CRYSTAL, ModBlocks.TERRAN_CRYSTAL,
            ModBlocks.CHORAL_END_STONE, ModBlocks.CHORUS_CRYSTAL_GROWTH, ModBlocks.TERRAN_CRYSTAL_GROWTH);

    /** Multiblock parts registered with .noLootTable(): pickaxe-mineable, no loot table. */
    private static final List<Supplier<? extends Block>> PROXIES = List.of(
            ModBlocks.BUILDABLE_FRAME_CORE, ModBlocks.BUILDABLE_FRAME_PART,
            ModBlocks.DRILL_PYLON_PROXY, ModBlocks.DRILL_PYLON_KINETIC_PROXY, ModBlocks.CYCLOTRON_PROXY,
            ModBlocks.CYCLOTRON_KINETIC_PROXY, ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER_TANK,
            ModBlocks.REMOTE_ENTANGLEMENT_TRANSPORTER_CASING, ModBlocks.LAUNCHPAD_PROXY);

    /** Natural world features: ~30s with any tool, drop nothing. */
    private static final List<DeferredBlock<?>> NATURAL_FEATURES = List.of(
            ModBlocks.RESONANCE_CRYSTAL, ModBlocks.CRYSTAL_FISSURE_BUD, ModBlocks.MINERAL_DEPOSIT);

    private BlockHarvestGameTests() {}

    @GameTest(template = "empty")
    public static void v04BlocksArePickaxeMineableAndDropThemselves(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ItemStack pickaxe = new ItemStack(Items.NETHERITE_PICKAXE);
        for (Supplier<? extends Block> entry : DROPS_SELF) {
            Block block = entry.get();
            BlockState state = block.defaultBlockState();
            require(state.is(BlockTags.MINEABLE_WITH_PICKAXE), name(block) + " is not on the pickaxe tag");
            require(hasLootTable(helper, block), name(block) + " has no loot table");
            List<ItemStack> drops = Block.getDrops(state, level, helper.absolutePos(POS), null, null, pickaxe);
            require(drops.size() == 1 && drops.get(0).is(block.asItem()) && drops.get(0).getCount() == 1,
                    name(block) + " should drop exactly itself with a pickaxe, got " + drops);
        }
        for (Supplier<? extends Block> entry : PROXIES) {
            Block block = entry.get();
            require(block.defaultBlockState().is(BlockTags.MINEABLE_WITH_PICKAXE), name(block) + " is not on the pickaxe tag");
            require(block.getLootTable() == BuiltInLootTables.EMPTY, name(block) + " proxy should have no loot table");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void choralSproutsNeedShears(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        BlockState sprouts = ModBlocks.CHORAL_SPROUTS.get().defaultBlockState();
        require(Block.getDrops(sprouts, level, pos, null, null, ItemStack.EMPTY).isEmpty(), "choral sprouts should drop nothing by hand");
        List<ItemStack> sheared = Block.getDrops(sprouts, level, pos, null, null, new ItemStack(Items.SHEARS));
        require(sheared.size() == 1 && sheared.get(0).is(sprouts.getBlock().asItem()), "choral sprouts should drop themselves with shears");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void naturalFeaturesTakeThirtySecondsAndDropNothing(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setOnGround(true); // vanilla applies a 5x penalty when airborne
        ItemStack[] tools = {ItemStack.EMPTY, new ItemStack(Items.WOODEN_PICKAXE), new ItemStack(Items.NETHERITE_PICKAXE)};
        for (DeferredBlock<?> entry : NATURAL_FEATURES) {
            Block block = entry.get();
            BlockState state = block.defaultBlockState();
            require(!state.is(BlockTags.MINEABLE_WITH_PICKAXE), name(block) + " must not be tool-tagged (tools would shorten the 30s)");
            require(hasLootTable(helper, block), name(block) + " should have an (empty) loot table");
            require(state.is(com.resourceful_refinement.content.bucket_excavator.BucketExcavatorBlockEntity.EXCAVATOR_INDESTRUCTIBLE),
                    name(block) + " should be on excavator_indestructible");

            level.setBlockAndUpdate(pos, state);
            for (ItemStack tool : tools) {
                player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, tool.copy());
                float progress = level.getBlockState(pos).getDestroyProgress(player, level, pos);
                int ticks = (int) Math.ceil(1.0f / progress);
                require(ticks >= 580 && ticks <= 620,
                        name(block) + " with " + tool + " breaks in " + ticks + " ticks, expected ~600 (30s)");
                List<ItemStack> drops = Block.getDrops(state, level, pos, level.getBlockEntity(pos), player, tool);
                require(drops.isEmpty(), name(block) + " should drop nothing, got " + drops + " with " + tool);
            }
            level.removeBlock(pos, false);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void drillPylonContraptionSkipsNaturalFeatures(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(POS);
        var drill = new com.resourceful_refinement.content.drill_pylon.DrillPylonHeadMovementBehaviour();
        for (DeferredBlock<?> entry : NATURAL_FEATURES) {
            level.setBlockAndUpdate(pos, entry.get().defaultBlockState());
            require(!drill.canBreak(level, pos, level.getBlockState(pos)), name(entry.get()) + " should be drill-proof");
            level.removeBlock(pos, false);
        }
        level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
        require(drill.canBreak(level, pos, level.getBlockState(pos)), "the drill pylon should still break stone");
        helper.succeed();
    }

    private static boolean hasLootTable(GameTestHelper helper, Block block) {
        return block.getLootTable() != BuiltInLootTables.EMPTY
                && helper.getLevel().getServer().reloadableRegistries().getLootTable(block.getLootTable()) != LootTable.EMPTY;
    }

    private static String name(Block block) {
        return block.builtInRegistryHolder().key().location().toString();
    }

    @GameTest(template = "empty")
    public static void bonemealSpreadsChoralEndStone(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BlockPos centre = new BlockPos(7, 2, 7);
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                helper.setBlock(centre.offset(x, 0, z), net.minecraft.world.level.block.Blocks.END_STONE);
            }
        }
        helper.setBlock(centre, ModBlocks.CHORAL_END_STONE.get());
        BlockPos centreAbs = helper.absolutePos(centre);

        // Through the real bone meal path once (checks isValidBonemealTarget), then a seeded batch.
        require(net.minecraft.world.item.BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), level, centreAbs),
                "bone meal should apply to uncovered choral end stone");
        var random = net.minecraft.util.RandomSource.create(42L);
        for (int use = 0; use < 30; use++) {
            ModBlocks.CHORAL_END_STONE.get().performBonemeal(level, random, centreAbs, level.getBlockState(centreAbs));
        }

        int converted = 0, sprouts = 0, growths = 0;
        for (int x = -5; x <= 5; x++) {
            for (int z = -5; z <= 5; z++) {
                BlockPos ground = centreAbs.offset(x, 0, z);
                BlockState floor = level.getBlockState(ground);
                BlockState above = level.getBlockState(ground.above());
                require(floor.is(ModBlocks.CHORAL_END_STONE.get()) || floor.is(net.minecraft.world.level.block.Blocks.END_STONE),
                        "floor should only hold (choral) end stone, got " + floor);
                if (floor.is(ModBlocks.CHORAL_END_STONE.get()) && (x != 0 || z != 0)) converted++;
                if (above.is(ModBlocks.CHORAL_SPROUTS.get())) {
                    sprouts++;
                } else if (above.is(ModBlocks.CHORUS_CRYSTAL_GROWTH.get()) || above.is(ModBlocks.TERRAN_CRYSTAL_GROWTH.get())) {
                    growths++;
                } else {
                    require(above.isAir(), "only sprouts or crystal growths should appear, got " + above);
                }
                if (!above.isAir()) {
                    require(floor.is(ModBlocks.CHORAL_END_STONE.get()), "decorations should only grow on choral end stone");
                }
            }
        }
        require(converted > 0, "bone meal should spread choral end stone onto nearby end stone");
        require(sprouts > growths, "sprouts (" + sprouts + ") should outnumber crystal growths (" + growths + ")");
        require(growths > 0, "30 bone meal uses should produce at least one crystal growth");
        helper.succeed();
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new net.minecraft.gametest.framework.GameTestAssertException(message);
    }
}
