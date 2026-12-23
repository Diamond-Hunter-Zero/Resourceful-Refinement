package com.resourceful_refinement.content.buildable;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.assembly.BuildableTransitions;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.Optional;

/**
 * {@code /rrbuildable place <buildable> [size] [controller position]}. Without a position, the controller goes on top of
 * the block being looked at. The front faces the command's user.
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID)
public final class BuildableCommands {
    private BuildableCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("rrbuildable")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("place")
                        .then(Commands.argument("buildable", ResourceLocationArgument.id())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(ModBuildables.REGISTRY.keySet(), builder))
                                .executes(context -> place(context, 1, targetedSpot(context.getSource())))
                                .then(Commands.argument("size", IntegerArgumentType.integer(1))
                                        .executes(context -> place(context, IntegerArgumentType.getInteger(context, "size"), targetedSpot(context.getSource())))
                                        .then(Commands.argument("controller", BlockPosArgument.blockPos())
                                                .executes(context -> place(context, IntegerArgumentType.getInteger(context, "size"),
                                                        BlockPosArgument.getLoadedBlockPos(context, "controller"))))))));
    }

    private static BlockPos targetedSpot(CommandSourceStack source) throws CommandSyntaxException {
        HitResult hit = source.getPlayerOrException().pick(32, 0, false);
        return hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos().above() : null;
    }

    private static int place(CommandContext<CommandSourceStack> command, int amount, BlockPos controller) {
        CommandSourceStack source = command.getSource();
        BuildableDefinition definition = ModBuildables.REGISTRY.get(ResourceLocationArgument.getId(command, "buildable"));
        if (definition == null) {
            source.sendFailure(Component.translatable("buildable.resourceful_refinement.problem.unknown"));
            return 0;
        }
        if (controller == null) {
            source.sendFailure(Component.translatable("buildable.resourceful_refinement.problem.no_target"));
            return 0;
        }
        BuildableSize size = BuildableSize.ONE;
        for (BuildAxis axis : definition.sizing().resizableAxes()) size = size.with(axis, amount);
        Direction front = Direction.fromYRot(source.getRotation().y).getOpposite();

        Optional<Component> problem = BuildableTransitions.placeFrame(new BuildableContext(source.getLevel(), definition, size, front, controller));
        if (problem.isPresent()) {
            source.sendFailure(problem.get());
            return 0;
        }
        source.sendSuccess(() -> Component.translatable("buildable.resourceful_refinement.placed", definition.displayName()), true);
        return 1;
    }
}
