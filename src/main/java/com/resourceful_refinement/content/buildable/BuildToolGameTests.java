package com.resourceful_refinement.content.buildable;

import com.mojang.authlib.GameProfile;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.assembly.BuildableWelding;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameBlock;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession;
import com.resourceful_refinement.content.buildable.tool.BuildPreviewSession.Mode;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.resourceful_refinement.content.drill_pylon.DrillPylonHeadBlockEntity;
import com.resourceful_refinement.network.PlaceBuildableFramePayload;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.registry.ModBuildables;
import com.resourceful_refinement.registry.ModItems;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** Aiming, adjusting and placing with the Build Tool. */
@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class BuildToolGameTests {
    private static final BlockPos CONTROLLER = new BlockPos(8, 10, 8);

    private BuildToolGameTests() {}

    // -------------------------------------------------------------------------
    // Setup
    // -------------------------------------------------------------------------
    /** A Drill Pylon standing on a fissure bud. */
    private static BuildablePlacement pylon(GameTestHelper helper) {
        BlockPos controller = helper.absolutePos(CONTROLLER);
        set(helper, controller.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get());
        return new BuildablePlacement(ModBuildables.DRILL_PYLON.get(), BuildableSize.ONE, Direction.EAST, controller);
    }

    private static void set(GameTestHelper helper, BlockPos pos, Block block) {
        helper.getLevel().setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    private static ServerPlayer builder(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "builder"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        Vec3 at = Vec3.atBottomCenterOf(helper.absolutePos(CONTROLLER.offset(4, 0, 0)));
        player.moveTo(at.x, at.y, at.z);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BUILD_TOOL.get()));
        return player;
    }

    private static Map<BlockPos, BlockState> blocksAround(GameTestHelper helper, BlockPos centre) {
        Map<BlockPos, BlockState> blocks = new LinkedHashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(centre.offset(-5, -3, -5), centre.offset(5, 6, 5))) blocks.put(pos.immutable(), helper.getLevel().getBlockState(pos));
        return blocks;
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }

    private static void requireSame(Object expected, Object actual, String what) {
        require(expected.equals(actual), what + ": expected " + expected + ", got " + actual);
    }

    // -------------------------------------------------------------------------
    // Placing
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void survivalPlayersBuildAPylonFromStartToFinish(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        ServerPlayer player = builder(helper);
        BlockPos bud = pylon(helper).controller().below();
        BuildPreviewSession session = new BuildPreviewSession(ModBuildables.DRILL_PYLON.get());
        session.update(level, new BlockHitResult(Vec3.atCenterOf(bud), Direction.UP, bud, false), Direction.WEST);
        require(session.problem().isEmpty() && session.pin(), "the preview should fit");

        // Through the packet's own encoding, as from a real client
        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), level.registryAccess());
        PlaceBuildableFramePayload.STREAM_CODEC.encode(buffer, new PlaceBuildableFramePayload(session.placement()));
        PlaceBuildableFramePayload.handle(PlaceBuildableFramePayload.STREAM_CODEC.decode(buffer), player);
        require(level.getBlockEntity(bud.above()) instanceof BuildableFrameCoreBlockEntity, "no frame was placed");
        BuildableFrameCoreBlockEntity core = (BuildableFrameCoreBlockEntity) level.getBlockEntity(bud.above());
        requireSame(Direction.EAST, core.instance().front(), "front, which should face the player");
        require(core.instance().ledger().isEmpty(), "a new frame should be empty");

        List<SizedIngredient> requirements = core.instance().requirements(level.getRecipeManager());
        int cost = requirements.stream().mapToInt(SizedIngredient::count).sum();
        for (SizedIngredient requirement : requirements) player.getInventory().add(requirement.getItems()[0].copy());
        for (int i = 1; i < cost; i++) requireSame(BuildableWelding.Result.ADDED, BuildableWelding.weld(core, player), "weld " + i);
        requireSame(BuildableWelding.Result.COMPLETED, BuildableWelding.weld(core, player), "last weld");
        require(level.getBlockEntity(bud.above()) instanceof DrillPylonHeadBlockEntity head && head.isAssembled(), "the pylon isn't running");
        requireSame(1, player.getInventory().items.stream().mapToInt(ItemStack::getCount).sum(), "items left, which should only be the tool");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void invalidPlacementRequestsChangeNothing(GameTestHelper helper) {
        BuildablePlacement valid = pylon(helper);
        BlockPos controller = valid.controller();
        double reach = ServerConfig.BUILDABLE_PLACEMENT_REACH.get();
        ItemStack tool = new ItemStack(ModItems.BUILD_TOOL.get());

        Map<String, Consumer<ServerPlayer>> players = new LinkedHashMap<>();
        players.put("without the tool", player -> player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
        players.put("with the tool in the off hand", player -> {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Blocks.STONE));
            player.setItemInHand(InteractionHand.OFF_HAND, tool);
        });
        players.put("as a spectator", player -> player.gameMode.changeGameModeForPlayer(GameType.SPECTATOR));
        players.put("in adventure mode", player -> player.gameMode.changeGameModeForPlayer(GameType.ADVENTURE));
        players.put("from too far away", player -> player.moveTo(controller.getX() + 3 + reach + 0.5, controller.getY(), controller.getZ()));
        players.forEach((what, change) -> requireRefused(helper, valid, change, what));

        Map<String, UnaryOperator<BuildablePlacement>> requests = new LinkedHashMap<>();
        requests.put("facing up", placement -> placement.facing(Direction.UP));
        requests.put("at a size that isn't allowed", placement -> new BuildablePlacement(placement.definition(), new BuildableSize(1, 2, 1), placement.front(), controller));
        requests.put("at size zero", placement -> new BuildablePlacement(placement.definition(), new BuildableSize(0, 0, 0), placement.front(), controller));
        requests.put("off its fissure bud", placement -> placement.movedTo(controller.east()));
        requests.put("outside the world", placement -> placement.movedTo(controller.atY(helper.getLevel().getMaxBuildHeight() + 1)));
        requests.forEach((what, change) -> requireRefused(helper, change.apply(valid), player -> {}, what));

        BlockPos corner = valid.worldPos(valid.solidCells().get(0));
        set(helper, corner, Blocks.STONE);
        requireRefused(helper, valid, player -> {}, "over a block");
        set(helper, corner, Blocks.AIR);

        ServerPlayer player = builder(helper);
        player.moveTo(controller.getX() + 3 + reach - 0.5, controller.getY(), controller.getZ() + 0.5);
        require(BuildToolPlacement.place(player, valid).isEmpty(), "a valid request at the edge of reach should work");
        helper.succeed();
    }

    private static void requireRefused(GameTestHelper helper, BuildablePlacement placement, Consumer<ServerPlayer> change, String what) {
        ServerPlayer player = builder(helper);
        change.accept(player);
        Map<BlockPos, BlockState> before = blocksAround(helper, helper.absolutePos(CONTROLLER));
        require(BuildToolPlacement.place(player, placement).isPresent(), "placed a frame " + what);
        requireSame(before, blocksAround(helper, helper.absolutePos(CONTROLLER)), "blocks after placing " + what);
    }

    /** Claim mods protect land by cancelling the event every block placement fires. */
    @GameTest(template = "empty")
    public static void protectedLandIsLeftAsItWas(GameTestHelper helper) {
        BuildablePlacement placement = pylon(helper);
        List<BuildableCell> cells = placement.solidCells();
        for (int i = 0; i < cells.size(); i++) {
            if (i % 3 != 2) set(helper, placement.worldPos(cells.get(i)), i % 3 == 0 ? Blocks.WATER : Blocks.SHORT_GRASS);
        }
        Map<BlockPos, BlockState> before = blocksAround(helper, placement.controller());
        ServerPlayer player = builder(helper);
        List<BlockEvent.EntityMultiPlaceEvent> events = new ArrayList<>();
        Consumer<BlockEvent.EntityMultiPlaceEvent> protection = event -> {
            if (event.getEntity() != player) return;
            events.add(event);
            require(event.getPlacedBlock().getBlock() instanceof BuildableFrameBlock, "the event should describe a frame, not " + event.getPlacedBlock());
            event.setCanceled(true);
        };
        NeoForge.EVENT_BUS.addListener(BlockEvent.EntityMultiPlaceEvent.class, protection);
        try {
            require(BuildToolPlacement.place(player, placement).isPresent(), "placed a frame on protected land");
        } finally {
            NeoForge.EVENT_BUS.unregister(protection);
        }
        requireSame(1, events.size(), "events");
        requireSame(cells.size(), events.get(0).getReplacedBlockSnapshots().size(), "blocks in the event");
        requireSame(before, blocksAround(helper, placement.controller()), "blocks afterwards");
        for (BuildableCell cell : cells) require(helper.getLevel().getBlockEntity(placement.worldPos(cell)) == null, "a block entity was left behind at " + cell);
        require(BuildToolPlacement.place(player, placement).isEmpty(), "should work without the protection");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Aiming
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void previewsTouchTheTargetedFace(GameTestHelper helper) {
        BlockPos target = helper.absolutePos(CONTROLLER);
        for (Block block : List.of(Blocks.STONE, Blocks.SHORT_GRASS)) {
            set(helper, target, block);
            for (BuildableDefinition definition : ModBuildables.REGISTRY) {
                for (BuildableSize size : definition.sizing().allSizes()) {
                    for (Direction front : Direction.Plane.HORIZONTAL) {
                        for (Direction face : Direction.values()) checkAim(helper, definition, size, front, target, face, block == Blocks.SHORT_GRASS);
                    }
                }
            }
        }
        helper.succeed();
    }

    private static void checkAim(GameTestHelper helper, BuildableDefinition definition, BuildableSize size, Direction front, BlockPos target, Direction face, boolean replaceable) {
        String what = ModBuildables.REGISTRY.getKey(definition) + " " + size + " facing " + front + ", aimed at the " + face + " side";
        BuildablePlacement placement = BuildPreviewSession.aim(helper.getLevel(), definition, size, front, target, face);
        requireSame(front, placement.front(), what);
        // Grass is built over, as if aiming at the ground under it
        Direction side = replaceable ? Direction.UP : face;
        BlockPos start = replaceable ? target : target.relative(face);
        int nearest = Integer.MAX_VALUE, lowest = Integer.MAX_VALUE;
        for (BuildableCell cell : placement.cells()) {
            BlockPos offset = placement.worldPos(cell).subtract(start);
            nearest = Math.min(nearest, side.getStepX() * offset.getX() + side.getStepY() * offset.getY() + side.getStepZ() * offset.getZ());
            lowest = Math.min(lowest, offset.getY());
        }
        requireSame(0, nearest, what + ", distance from the face");
        if (side != Direction.DOWN) requireSame(0, lowest, what + ", height of the lowest layer");
    }

    @GameTest(template = "empty")
    public static void pylonPreviewsSnapOntoFissureBuds(GameTestHelper helper) {
        BuildablePlacement expected = pylon(helper);
        BlockPos bud = expected.controller().below();
        for (Direction face : Direction.values()) {
            requireSame(expected, BuildPreviewSession.aim(helper.getLevel(), expected.definition(), expected.size(), expected.front(), bud, face), "aimed at the " + face + " side");
        }
        // Buildables that can stand anywhere don't treat the block as special
        BuildablePlacement refinery = BuildPreviewSession.aim(helper.getLevel(), ModBuildables.FLUID_REFINERY.get(), BuildableSize.ONE, Direction.EAST, bud, Direction.EAST);
        require(!refinery.controller().equals(bud.above()), "a refinery snapped onto a fissure bud");
        helper.succeed();
    }

    // -------------------------------------------------------------------------
    // Preview
    // -------------------------------------------------------------------------
    @GameTest(template = "empty")
    public static void previewsReportEverythingInTheWay(GameTestHelper helper) {
        BuildablePlacement placement = pylon(helper);
        require(placement.findProblem(helper.getLevel()).isEmpty(), "should fit");
        List<BlockPos> blocked = placement.cells().stream().map(placement::worldPos).filter(pos -> (pos.getX() + pos.getZ()) % 2 == 0).toList();
        blocked.forEach(pos -> set(helper, pos, Blocks.STONE));
        requireSame(blocked, placement.findProblem(helper.getLevel()).orElseThrow().blocked(), "blocked cells");
        requireSame(BuildablePlacement.Problem.message("no_room"), placement.findProblem(helper.getLevel()).orElseThrow().reason(), "reason");
        set(helper, placement.controller().below(), Blocks.AIR);
        requireSame(placement.definition().site().requirement(), placement.findProblem(helper.getLevel()).orElseThrow().reason(), "reason without a fissure bud");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void adjustmentsNeverBreakAFit(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        BuildablePlacement fit = pylon(helper);
        BlockPos bud = fit.controller().below(), beside = bud.offset(3, 0, 0);
        set(helper, beside, Blocks.STONE);
        BuildPreviewSession session = new BuildPreviewSession(fit.definition());
        require(!session.pin(), "pinned without a target");

        session.update(level, new BlockHitResult(Vec3.atCenterOf(bud), Direction.UP, bud, false), Direction.WEST);
        require(session.pin(), "couldn't pin");
        requireSame(fit, session.placement(), "aimed placement");
        for (Direction direction : Direction.values()) {
            require(session.move(level, direction).isPresent(), "moved " + direction + ", off the fissure bud");
            requireSame(fit, session.placement(), "after a refused move " + direction);
        }
        require(session.rotate(level, 1).isEmpty(), "should have room to turn");
        requireSame(fit.facing(Direction.SOUTH), session.placement(), "after turning clockwise");

        // Looking elsewhere doesn't move a pinned preview, but does check it again
        BlockHitResult elsewhere = new BlockHitResult(Vec3.atCenterOf(beside), Direction.UP, beside, false);
        session.update(level, elsewhere, Direction.NORTH);
        requireSame(fit.facing(Direction.SOUTH), session.placement(), "while pinned");
        set(helper, bud, Blocks.AIR);
        session.update(level, elsewhere, Direction.NORTH);
        require(session.problem().isPresent(), "didn't notice the fissure bud going");
        set(helper, bud, ModBlocks.CRYSTAL_FISSURE_BUD.get());

        // A preview that doesn't fit can be moved until it does
        session.unpin();
        session.update(level, elsewhere, Direction.WEST);
        requireSame(Direction.SOUTH, session.placement().front(), "turned front after aiming again");
        require(session.problem().isPresent() && session.pin(), "should be pinned somewhere it doesn't fit");
        int moves = 0;
        while (session.problem().isPresent() && moves++ < 20) {
            BlockPos way = fit.controller().subtract(session.placement().controller());
            Direction direction = way.getX() != 0 ? (way.getX() < 0 ? Direction.WEST : Direction.EAST) : way.getY() < 0 ? Direction.DOWN : Direction.UP;
            require(session.move(level, direction).isEmpty(), "a preview that doesn't fit should move freely");
        }
        requireSame(fit.controller(), session.placement().controller(), "where it fits");
        helper.succeed();
    }

    /** A preview has to be positioned first, and only some tools take the right-click away from the world. */
    @GameTest(template = "empty")
    public static void previewsStartWithTheRightTool(GameTestHelper helper) {
        BlockPos bud = pylon(helper).controller().below();
        BuildPreviewSession session = new BuildPreviewSession(ModBuildables.DRILL_PYLON.get());
        requireSame(Mode.POSITION, session.mode(), "first tool");
        require(!session.pin(), "pinned without a target");
        requireSame(Mode.POSITION, session.mode(), "tool after failing to pin");
        session.update(helper.getLevel(), new BlockHitResult(Vec3.atCenterOf(bud), Direction.UP, bud, false), Direction.WEST);
        require(session.pin(), "couldn't pin");
        requireSame(Mode.MOVE, session.mode(), "tool once pinned");
        session.setMode(Mode.BUILD);
        session.unpin();
        requireSame(Mode.POSITION, session.mode(), "tool after picking the preview up");
        requireSame(List.of(Mode.POSITION, Mode.BUILD, Mode.CANCEL), Arrays.stream(Mode.values()).filter(Mode::usesClick).toList(), "tools that use the click");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void previewsKnowWhichSideIsLookedAt(GameTestHelper helper) {
        BuildablePlacement placement = pylon(helper);
        BlockPos bud = placement.controller().below();
        BuildPreviewSession session = new BuildPreviewSession(placement.definition());
        require(session.faceLookedAt(Vec3.ZERO, new Vec3(1, 0, 0), 32) == null, "found a side before aiming");
        session.update(helper.getLevel(), new BlockHitResult(Vec3.atCenterOf(bud), Direction.UP, bud, false), Direction.WEST);
        Vec3 centre = placement.bounds().getCenter();
        for (Direction side : Direction.values()) {
            Vec3 out = Vec3.atLowerCornerOf(side.getNormal());
            require(session.faceLookedAt(centre.add(out.scale(10)), out.scale(-1), 32) == side, "from outside, " + side);
            require(session.faceLookedAt(centre.add(out.scale(10)), out, 32) == null, "looking away from " + side);
            require(session.faceLookedAt(centre.add(out.scale(40)), out.scale(-1), 32) == null, "too far from " + side);
            // From inside, scrolling up still pushes the preview the way the player is looking
            require(session.faceLookedAt(centre, out.scale(-1), 32) == side, "from inside, " + side);
        }
        helper.succeed();
    }

    /** The weld bar uses this to know when the server will refuse. */
    @GameTest(template = "empty")
    public static void clientsPredictWhenNothingCanBeAdded(GameTestHelper helper) {
        ServerPlayer player = builder(helper);
        List<SizedIngredient> requirements = BuildableCosts.find(helper.getLevel().getRecipeManager(), ModBuildables.DRILL_PYLON.get()).orElseThrow().requirements(BuildableSize.ONE);
        BuildableLedger ledger = new BuildableLedger();
        require(!ledger.canTakeFrom(player.getInventory(), requirements), "the tool isn't an ingredient");
        ItemStack last = requirements.get(1).getItems()[0].copyWithCount(requirements.get(1).count() + 2);
        player.setItemInHand(InteractionHand.OFF_HAND, last);
        int taken = 0;
        while (ledger.canTakeFrom(player.getInventory(), requirements)) {
            requireSame(requirements.get(1).count() + 2 - taken, player.getOffhandItem().getCount(), "asking shouldn't take anything");
            require(ledger.takeOneFrom(player.getInventory(), requirements), "nothing was taken after all");
            taken++;
        }
        requireSame(requirements.get(1).count(), taken, "items taken");
        require(!ledger.takeOneFrom(player.getInventory(), requirements), "took more than predicted");
        helper.succeed();
    }
}
