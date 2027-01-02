package com.resourceful_refinement.content.buildable.tool;

import com.resourceful_refinement.config.ServerConfig;
import com.resourceful_refinement.content.buildable.BuildableContext;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import net.minecraft.core.BlockPos;
import com.resourceful_refinement.content.buildable.frame.BuildableFrameCoreBlockEntity;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.BuildablePlacement.Problem;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import com.resourceful_refinement.content.buildable.layout.BuildableCell;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.content.research.ResearchRecipeGate;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.Optional;

/** Places frames for players. Everything a client asks for is checked again here. */
public final class BuildToolPlacement {
    private BuildToolPlacement() {}

    public static boolean isHoldingTool(Player player) {
        return player.getMainHandItem().getItem() instanceof BuildToolItem && !player.isSpectator();
    }

    /** Large structures are measured to their nearest point, not to their controller. */
    public static boolean isInReach(Player player, BuildablePlacement placement) {
        double reach = ServerConfig.BUILDABLE_PLACEMENT_REACH.get();
        return placement.bounds().distanceToSqr(player.getEyePosition()) <= reach * reach;
    }

    /** Places an empty frame, or returns the reason it can't be placed. */
    public static Optional<Component> place(ServerPlayer player, BuildablePlacement placement) {
        ServerLevel level = player.serverLevel();
        if (!isHoldingTool(player)) return problem("no_tool");
        if (placement.front().getAxis().isVertical() || !placement.definition().sizing().allows(placement.size())) return problem("size");
        if (!isInReach(player, placement)) return problem("too_far");
        if (BuildableCosts.find(level.getRecipeManager(), placement.definition()).isEmpty()) return problem("unavailable");
        Optional<Component> lock = lockedReason(player, placement.definition());
        if (lock.isPresent()) return lock;
        if (!player.mayBuild()) return problem("protected");
        for (BuildableCell cell : placement.solidCells()) {
            if (!level.mayInteract(player, placement.worldPos(cell))) return problem("protected");
        }
        Optional<Component> problem = BuildableTransitions.placeFrame(new BuildableContext(level, placement), player);
        if (problem.isEmpty()) level.playSound(null, placement.controller(), SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 1, 0.8f);
        return problem;
    }

    /** Changes the size of a frame, or returns the reason it can't be changed. Doesn't need the Build Tool. */
    public static Optional<Component> resize(ServerPlayer player, BlockPos pos, BuildableSize size) {
        ServerLevel level = player.serverLevel();
        BuildableContext context = level.isLoaded(pos) && level.getBlockEntity(pos) instanceof BuildableFrameCoreBlockEntity core ? core.context() : null;
        if (context == null) return problem("no_frame");
        if (player.isSpectator() || !player.mayBuild()) return problem("protected");
        if (!context.definition().sizing().allows(size)) return problem("size");
        BuildablePlacement resized = context.placement().resized(size);
        if (!isInReach(player, context.placement())) return problem("too_far");
        for (BuildablePlacement placement : List.of(context.placement(), resized)) {
            for (BuildableCell cell : placement.solidCells()) {
                if (!level.mayInteract(player, placement.worldPos(cell))) return problem("protected");
            }
        }
        boolean changes = !size.equals(context.size());
        Optional<Component> problem = BuildableTransitions.resizeFrame((BuildableFrameCoreBlockEntity) level.getBlockEntity(pos), size, player);
        if (problem.isEmpty() && changes) level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_PLACE, SoundSource.BLOCKS, 0.7f, 1);
        return problem;
    }

    /** Why a player can't build something yet, if research locks it. Works on both sides. */
    public static Optional<Component> lockedReason(Player player, BuildableDefinition buildable) {
        return BuildableCosts.findLock(player, buildable).map(node -> ResearchRecipeGate.describe(player.level(), node));
    }

    private static Optional<Component> problem(String key) {
        return Optional.of(Problem.message(key));
    }
}
