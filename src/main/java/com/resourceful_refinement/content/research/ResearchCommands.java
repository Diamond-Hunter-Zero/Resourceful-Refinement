package com.resourceful_refinement.content.research;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.api.research.ResearchApi;
import com.resourceful_refinement.api.research.UnlockResult;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/** {@code /researchSystem}, for checking and changing research as an operator. */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID)
public final class ResearchCommands {
    private ResearchCommands() {}

    @FunctionalInterface
    private interface PlayerChange {
        UnlockResult apply(ServerPlayer player, ResourceLocation node, boolean cascade);
    }

    @FunctionalInterface
    private interface GlobalChange {
        UnlockResult apply(MinecraftServer server, ResourceLocation node, boolean cascade);
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(literal("researchSystem")
                .requires(source -> source.hasPermission(2))
                .then(change("grant", "Granted", ResearchApi::grant))
                .then(change("revoke", "Revoked", ResearchApi::revoke))
                .then(changeGlobal("grantGlobal", "Granted globally", ResearchApi::grantGlobal))
                .then(changeGlobal("revokeGlobal", "Revoked globally", ResearchApi::revokeGlobal))
                .then(literal("status").then(argument("target", EntityArgument.player())
                        .executes(ResearchCommands::listUnlocked)
                        .then(node().executes(ResearchCommands::status))))
                .then(literal("list").executes(ResearchCommands::list))
                .then(literal("locks").then(argument("recipe", ResourceLocationArgument.id())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(lockedRecipes(context.getSource().getServer()), builder))
                        .executes(ResearchCommands::locks)))
                .then(literal("requirements")
                        .then(literal("clear").then(targets().then(node().executes(ResearchCommands::clearProgress))))
                        .then(literal("fulfill").then(targets().then(node()
                                .executes(context -> changeTargets(context, "Fulfilled", ResearchApi::grant, false)))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> change(String name, String verb, PlayerChange change) {
        return literal(name).then(targets().then(node()
                .executes(context -> changeTargets(context, verb, change, false))
                .then(argument("cascade", BoolArgumentType.bool())
                        .executes(context -> changeTargets(context, verb, change, BoolArgumentType.getBool(context, "cascade"))))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> changeGlobal(String name, String verb, GlobalChange change) {
        return literal(name).then(node()
                .executes(context -> report(context, verb, List.of(change.apply(context.getSource().getServer(), getNode(context), false))))
                .then(argument("cascade", BoolArgumentType.bool())
                        .executes(context -> report(context, verb, List.of(change.apply(context.getSource().getServer(), getNode(context),
                                BoolArgumentType.getBool(context, "cascade")))))));
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ?> targets() {
        return argument("targets", EntityArgument.players());
    }

    private static RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> node() {
        return argument("node", ResourceLocationArgument.id())
                .suggests((context, builder) -> SharedSuggestionProvider.suggestResource(ResearchApi.getNodes().keySet(), builder));
    }

    private static ResourceLocation getNode(CommandContext<CommandSourceStack> context) {
        return ResourceLocationArgument.getId(context, "node");
    }

    private static int changeTargets(CommandContext<CommandSourceStack> context, String verb, PlayerChange change, boolean cascade) throws CommandSyntaxException {
        List<UnlockResult> results = new ArrayList<>();
        for (ServerPlayer player : EntityArgument.getPlayers(context, "targets")) results.add(change.apply(player, getNode(context), cascade));
        return report(context, verb, results);
    }

    private static int report(CommandContext<CommandSourceStack> context, String verb, List<UnlockResult> results) {
        switch (results.getFirst().status()) {
            case DISABLED -> {
                return fail(context, "Research System is disabled");
            }
            case UNKNOWN_NODE -> {
                return failUnknown(context);
            }
            default -> {}
        }
        int changed = results.stream().mapToInt(result -> result.changedNodes().size()).sum();
        return succeed(context, true, changed, verb + " " + getNode(context) + "; changed " + changed + " node unlock(s)");
    }

    private static int status(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        if (!ResearchApi.isEnabled()) return fail(context, "Research System is disabled");
        if (ResearchApi.getNode(getNode(context)).isEmpty()) return failUnknown(context);
        boolean unlocked = ResearchApi.hasUnlocked(target, getNode(context));
        return succeed(context, false, unlocked ? 1 : 0, "Research node " + getNode(context) + " is " + (unlocked ? "unlocked" : "locked") + " for " + target.getGameProfile().getName());
    }

    private static int listUnlocked(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer target = EntityArgument.getPlayer(context, "target");
        if (!ResearchApi.isEnabled()) return fail(context, "Research System is disabled");
        List<ResourceLocation> unlocked = ResearchApi.getNodes().keySet().stream().filter(node -> ResearchApi.hasUnlocked(target, node)).toList();
        return succeed(context, false, unlocked.size(), target.getGameProfile().getName() + " has unlocked " + unlocked.size() + "/" + ResearchApi.getNodes().size() + " research nodes" + join(unlocked));
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        Collection<ResourceLocation> nodes = ResearchApi.getNodes().keySet();
        return succeed(context, false, nodes.size(), "Research nodes: " + nodes.size() + join(nodes));
    }

    private static int locks(CommandContext<CommandSourceStack> context) {
        ResourceLocation recipe = ResourceLocationArgument.getId(context, "recipe");
        Collection<ResourceLocation> nodes = ResearchApi.getLockingNodes(context.getSource().getServer(), recipe);
        if (nodes.isEmpty()) return succeed(context, false, 0, "Recipe " + recipe + " is not locked by research");
        boolean usable = ResearchApi.canUseRecipeOnServer(context.getSource().getServer(), recipe);
        return succeed(context, false, usable ? 1 : 0, "Machines " + (usable ? "can" : "can't") + " use recipe " + recipe + ", which needs" + join(nodes));
    }

    private static int clearProgress(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        if (ResearchApi.getNode(getNode(context)).isEmpty()) return failUnknown(context);
        Collection<ServerPlayer> targets = EntityArgument.getPlayers(context, "targets");
        int changed = (int) targets.stream().filter(player -> ResearchApi.clearProgress(player.server, player.getUUID(), getNode(context))).count();
        return succeed(context, true, changed, "Cleared progress on " + getNode(context) + " for " + changed + "/" + targets.size() + " player(s)");
    }

    private static Collection<ResourceLocation> lockedRecipes(MinecraftServer server) {
        return ResearchDefinitionManager.snapshot().withManualLocks(ResearchSavedData.get(server).getManualRecipeLocks()).keySet();
    }

    private static int succeed(CommandContext<CommandSourceStack> context, boolean tellOperators, int result, String message) {
        context.getSource().sendSuccess(() -> Component.literal(message), tellOperators);
        return result;
    }

    private static int fail(CommandContext<CommandSourceStack> context, String message) {
        context.getSource().sendFailure(Component.literal(message));
        return 0;
    }

    private static int failUnknown(CommandContext<CommandSourceStack> context) {
        return fail(context, "Unknown research node: " + getNode(context));
    }

    private static String join(Collection<ResourceLocation> ids) {
        return ids.isEmpty() ? "" : ": " + ids.stream().map(ResourceLocation::toString).collect(Collectors.joining(", "));
    }
}
