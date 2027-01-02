package com.resourceful_refinement.api.assembly;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.block_assembly.BlockAssembly;
import com.resourceful_refinement.content.conveyor.ConveyorTransitBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * How machines work on blocks, such as a Manifold or a block with a sequenced recipe, usually on a conveyor.
 * <p>
 * Each tick, a machine calls {@link #claim} with what it could do to the block in front of it. Once that returns a response it
 * starts working, and keeps calling it so that the block stays put. It calls {@link #complete} when its work takes effect, and
 * uses up what the response says. If either returns null, there is nothing to do, or no longer.
 */
public final class Assembly {
    /** Blocks that make up an assembly line when something stands on them. */
    public static final TagKey<Block> LINES = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "assembly_lines"));

    private Assembly() {}

    /** Starts or continues work on a block. A block on its way here will stop on arrival if it wants the operation. */
    @Nullable
    public static AssemblyResponse claim(Level level, BlockPos pos, BlockPos machine, AssemblyOperation operation) {
        if (level.isClientSide || !level.isLoaded(pos)) return null;
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity instanceof ConveyorTransitBlockEntity transit) {
            transit.stopFor(machine, operation);
            return null;
        }

        long now = level.getGameTime();
        AssemblyTarget target = blockEntity instanceof AssemblyTarget existing ? existing : BlockAssembly.begin(level, pos, machine, operation);
        if (target == null || !target.assemblyStop().isFreeFor(machine, now)) return null;

        AssemblyResponse response = target.test(operation);
        switch (response.type()) {
            case ACCEPT -> target.assemblyStop().hold(machine, now);
            case WAIT -> target.assemblyStop().hold(null, now);
            case PASS -> {}
        }
        return response.type() == AssemblyResponse.Type.ACCEPT ? response : null;
    }

    /** Carries out the operation, if this machine still holds the block and the block still wants it. */
    @Nullable
    public static AssemblyResponse complete(Level level, BlockPos pos, BlockPos machine, AssemblyOperation operation) {
        if (level.isClientSide || !(level.getBlockEntity(pos) instanceof AssemblyTarget target)) return null;
        long now = level.getGameTime();
        if (!target.assemblyStop().isHeldBy(machine, now)) return null;
        AssemblyResponse response = target.test(operation);
        if (response.type() != AssemblyResponse.Type.ACCEPT) return null;
        target.assemblyStop().finish(now, isOnLine(level, pos));
        target.apply(operation);
        return response;
    }

    /** Whether only {@link Assembly} should work on what is here, rather than what a machine does to any other block. */
    public static boolean isReserved(Level level, BlockPos pos) {
        BlockEntity blockEntity = level.getBlockEntity(pos);
        return blockEntity instanceof AssemblyTarget || blockEntity instanceof ConveyorTransitBlockEntity;
    }

    public static boolean isOnLine(Level level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(LINES);
    }
}
