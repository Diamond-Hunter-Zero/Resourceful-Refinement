package com.resourceful_refinement.content.buildable.assembly;

import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableInstance;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.frame.BuildableFramePartBlockEntity;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.registry.ModAttachments;
import com.resourceful_refinement.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The only code that swaps blocks between nothing, frame and assembled machine. Every swap first writes all its blocks
 * with neighbour updates suppressed, then announces them, so nothing outside ever sees a half-built structure.
 *
 * <p>Items are conserved by every method here: whatever leaves a ledger goes to a player or into the world.
 */
public final class BuildableTransitions {
    /** Change blocks for clients, but update neither neighbours nor their shapes. */
    private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    private static final Runnable NOTHING = () -> {};

    /** True on the server thread while a swap writes its blocks, so that their removal isn't mistaken for damage. */
    private static boolean writing;

    private BuildableTransitions() {}

    public static boolean isWriting() {
        return writing;
    }

    // -------------------------------------------------------------------------
    // Nothing -> frame
    // -------------------------------------------------------------------------
    /** Places an empty frame, or returns the reason it can't be placed. */
    public static Optional<Component> placeFrame(BuildableContext context) {
        return placeFrame(context, null);
    }

    /** @param player asked about to mods that protect land, if there is one */
    public static Optional<Component> placeFrame(BuildableContext context, @Nullable Player player) {
        Optional<Component> problem = context.placement().findProblem(context.level()).map(BuildablePlacement.Problem::reason);
        if (problem.isPresent()) return problem;
        ServerLevel level = context.level();
        List<BlockSnapshot> replaced = context.solidCells().stream()
                .map(cell -> BlockSnapshot.create(level.dimension(), level, context.worldPos(cell))).toList();
        writeFrame(context, BuildableInstance.create(context.definition(), context.size(), context.front()), new CompoundTag());
        // As with any block a player places, this event fires once the blocks exist but before neighbours hear about them
        if (player != null && EventHooks.onMultiBlockPlace(player, replaced, Direction.UP)) {
            write(() -> replaced.forEach(snapshot -> snapshot.restore(SILENT)));
            return Optional.of(BuildablePlacement.Problem.message("protected"));
        }
        announce(context);
        pushEntitiesOut(context);
        return Optional.empty();
    }

    private static void writeFrame(BuildableContext context, BuildableInstance instance, CompoundTag remains) {
        ServerLevel level = context.level();
        write(() -> {
            for (BuildableCell cell : context.solidCells()) {
                BlockPos pos = context.worldPos(cell);
                boolean core = cell.kind() == CellKind.CONTROLLER;
                level.setBlock(pos, (core ? ModBlocks.BUILDABLE_FRAME_CORE : ModBlocks.BUILDABLE_FRAME_PART).get().defaultBlockState(), SILENT);
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity instanceof BuildableFrameCoreBlockEntity frame) frame.initialise(instance, remains);
                if (blockEntity instanceof BuildableFramePartBlockEntity part) part.setOffset(pos.subtract(context.controller()));
            }
        });
    }

    // -------------------------------------------------------------------------
    // Frame -> frame of another size
    // -------------------------------------------------------------------------
    /**
     * Grows or shrinks a frame around its core, or returns the reason it can't. The frame keeps all of its items, even
     * those a smaller size no longer needs, until it is completed or destroyed.
     *
     * @param player asked about to mods that protect land, if there is one
     */
    public static Optional<Component> resizeFrame(BuildableFrameCoreBlockEntity core, BuildableSize size, @Nullable Player player) {
        BuildableContext before = core.context();
        if (before == null) return Optional.of(BuildablePlacement.Problem.message("unknown"));
        ServerLevel level = before.level();
        Optional<Component> problem = before.placement().findResizeProblem(level, size).map(BuildablePlacement.Problem::reason);
        if (problem.isPresent() || size.equals(before.size())) return problem;

        BuildableContext after = new BuildableContext(level, before.placement().resized(size));
        Set<BlockPos> kept = after.solidCells().stream().map(after::worldPos).collect(Collectors.toSet());
        List<BlockPos> removed = before.solidCells().stream().map(before::worldPos).filter(pos -> !kept.contains(pos)).toList();
        before.solidCells().stream().map(before::worldPos).forEach(kept::remove);
        List<BlockPos> added = List.copyOf(kept);
        List<BlockSnapshot> covered = added.stream().map(pos -> BlockSnapshot.create(level.dimension(), level, pos)).toList();

        write(() -> added.forEach(pos -> {
            level.setBlock(pos, ModBlocks.BUILDABLE_FRAME_PART.get().defaultBlockState(), SILENT);
            if (level.getBlockEntity(pos) instanceof BuildableFramePartBlockEntity part) part.setOffset(pos.subtract(core.getBlockPos()));
        }));
        if (player != null && !covered.isEmpty() && EventHooks.onMultiBlockPlace(player, covered, Direction.UP)) {
            write(() -> covered.forEach(snapshot -> snapshot.restore(SILENT)));
            return Optional.of(BuildablePlacement.Problem.message("protected"));
        }
        write(() -> removed.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT)));
        core.initialise(core.instance().resized(size), core.remains());
        announce(level, Stream.concat(added.stream(), removed.stream()).toList());
        pushEntitiesOut(after);
        return Optional.empty();
    }

    // -------------------------------------------------------------------------
    // Frame -> machine
    // -------------------------------------------------------------------------
    /**
     * Turns a fully supplied frame into its machine and hands any surplus to the player. The caller must have checked
     * that nothing is missing and that the site rule is met.
     */
    public static void assemble(BuildableFrameCoreBlockEntity core, List<SizedIngredient> requirements, @Nullable Player player) {
        BuildableContext context = core.context();
        BuildableInstance instance = core.instance();
        BuildableAssembler assembler = context.definition().assembler();
        ServerLevel level = context.level();
        List<ItemStack> surplus = instance.ledger().removeSurplus(requirements);

        write(() -> {
            for (BuildableCell cell : context.solidCells()) level.setBlock(context.worldPos(cell), assembler.stateFor(context, cell), SILENT);
            for (BuildableCell cell : context.solidCells()) {
                if (cell.kind() != CellKind.CONTROLLER) assembler.bindProxy(context, cell, level.getBlockEntity(context.worldPos(cell)));
            }
        });
        BlockEntity controller = level.getBlockEntity(context.controller());
        controller.setData(ModAttachments.BUILDABLE, instance);
        assembler.onAssembled(context, controller, core.remains());
        announce(context);
        pushEntitiesOut(context);
        give(level, surplus, player, Vec3.atCenterOf(context.controller()));
    }

    // -------------------------------------------------------------------------
    // Machine -> frame
    // -------------------------------------------------------------------------
    /**
     * Call at the start of {@code onRemove} for any block of an assembled machine, then run the result after
     * {@code super.onRemove}. It can't happen in one step: the machine has to shut down while its controller exists, but
     * the frame can only be placed once the broken block's own block entity is gone.
     *
     * @param newState the block that has replaced the broken one
     */
    public static Runnable prepareBreak(ServerLevel level, BlockEntity controller, BuildableInstance instance, BlockPos broken, BlockState newState) {
        BuildableDefinition definition = instance.definition();
        if (writing || definition == null || definition.assembler() == null) return NOTHING;
        BuildableContext context = new BuildableContext(level, definition, instance.size(), instance.front(), controller.getBlockPos());
        MachineRemains remains = definition.assembler().dismantle(context, controller);
        return () -> replaceWithFrame(context, instance, remains, broken, newState);
    }

    private static void replaceWithFrame(BuildableContext context, BuildableInstance instance, MachineRemains remains, BlockPos broken, BlockState newState) {
        ServerLevel level = context.level();
        List<BlockPos> machineBlocks = new ArrayList<>();
        boolean free = newState.isAir() || newState.getBlock() instanceof LiquidBlock;
        for (BuildableCell cell : context.solidCells()) {
            BlockPos pos = context.worldPos(cell);
            if (pos.equals(broken)) continue;
            if (level.getBlockState(pos).is(context.definition().assembler().stateFor(context, cell).getBlock())) machineBlocks.add(pos);
            else free = false;
        }

        if (free) {
            writeFrame(context, instance, remains.state());
            if (level.getBlockEntity(context.controller()) instanceof BuildableFrameCoreBlockEntity core) core.markConverted();
            // A client that predicted this break discards the new block's data, so send it again once that has settled
            level.scheduleTick(broken, level.getBlockState(broken).getBlock(), 2);
        } else {
            write(() -> machineBlocks.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT)));
            give(level, instance.ledger().removeAll(), null, Vec3.atCenterOf(broken));
        }
        give(level, remains.items(), null, Vec3.atCenterOf(broken));
        announce(context);
        // Everything dropped where the machine's blocks were, which the frame or a replacement block may have filled again
        pushOut(context, ItemEntity.class);
    }

    // -------------------------------------------------------------------------
    // Frame -> nothing
    // -------------------------------------------------------------------------
    /**
     * Removes a whole frame and returns its items to the player, or drops them if there is none. As with any block a
     * creative player breaks, they get nothing back.
     */
    public static void destroyFrame(ServerLevel level, BuildableFrameCoreBlockEntity core, BlockPos broken, @Nullable Player player) {
        BuildableContext context = core.context();
        BlockPos corePos = core.getBlockPos();
        List<BlockPos> frameBlocks = new ArrayList<>();
        // With the definition gone we no longer know where the other parts are. They remove themselves when disturbed.
        Stream<BlockPos> positions = context == null ? Stream.of(corePos, broken) : context.solidCells().stream().map(context::worldPos);
        positions.distinct().forEach(pos -> {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity == core || blockEntity instanceof BuildableFramePartBlockEntity part && corePos.equals(part.corePos())) frameBlocks.add(pos);
        });

        write(() -> frameBlocks.forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), SILENT)));
        if (core.instance() != null) {
            List<ItemStack> items = core.instance().ledger().removeAll();
            if (player == null || !player.isCreative()) give(level, items, player, Vec3.atCenterOf(broken));
        }
        frameBlocks.add(broken);
        announce(level, frameBlocks);
    }

    // -------------------------------------------------------------------------
    // Shared steps
    // -------------------------------------------------------------------------
    private static void write(Runnable changes) {
        writing = true;
        try {
            changes.run();
        } finally {
            writing = false;
        }
    }

    private static void announce(BuildableContext context) {
        announce(context.level(), context.solidCells().stream().map(context::worldPos).toList());
    }

    private static void announce(ServerLevel level, List<BlockPos> positions) {
        positions.forEach(level::invalidateCapabilities);
        for (BlockPos pos : positions) {
            BlockState state = level.getBlockState(pos);
            level.updateNeighborsAt(pos, state.getBlock());
            state.updateNeighbourShapes(level, pos, Block.UPDATE_ALL);
        }
    }

    private static void give(ServerLevel level, List<ItemStack> stacks, @Nullable Player player, Vec3 at) {
        for (ItemStack stack : stacks) {
            if (stack.isEmpty()) continue;
            if (player != null) player.getInventory().placeItemBackInInventory(stack);
            else Block.popResource(level, BlockPos.containing(at), stack);
        }
    }

    /** Moves anything caught inside newly solid blocks to the nearest free spot beside or on top of the structure. */
    public static void pushEntitiesOut(BuildableContext context) {
        pushOut(context, LivingEntity.class);
    }

    private static void pushOut(BuildableContext context, Class<? extends Entity> type) {
        AABB bounds = context.bounds();
        for (Entity entity : context.level().getEntitiesOfClass(type, bounds, entity -> !entity.isSpectator() && !entity.noPhysics)) {
            if (context.level().noCollision(entity, entity.getBoundingBox())) continue;
            double margin = entity.getBbWidth() / 2 + 0.05;
            Vec3 at = entity.position();
            Stream.of(new Vec3(bounds.minX - margin, at.y, at.z), new Vec3(bounds.maxX + margin, at.y, at.z),
                            new Vec3(at.x, at.y, bounds.minZ - margin), new Vec3(at.x, at.y, bounds.maxZ + margin),
                            new Vec3(at.x, bounds.maxY, at.z))
                    .filter(spot -> context.level().noCollision(entity, entity.getBoundingBox().move(spot.subtract(at))))
                    .min(Comparator.comparingDouble(at::distanceToSqr))
                    .ifPresent(spot -> entity.teleportTo(spot.x, spot.y, spot.z));
        }
    }
}
