package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.research_terminal.ResearchTerminalBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.codec.NeoForgeStreamCodecs;

import java.util.Optional;

/** Something a player did in a Research Terminal's screen. The result reaches them through the block entity and {@link ResearchStatePayload}. */
public record ResearchTerminalActionPayload(BlockPos pos, Action action, Optional<ResourceLocation> node) implements CustomPacketPayload {
    public static final Type<ResearchTerminalActionPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "research_terminal_action"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ResearchTerminalActionPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ResearchTerminalActionPayload::pos,
            NeoForgeStreamCodecs.enumCodec(Action.class), ResearchTerminalActionPayload::action,
            ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), ResearchTerminalActionPayload::node,
            ResearchTerminalActionPayload::new);

    public enum Action {
        /** Become the owner of a terminal without one. */
        TAKE_OWNERSHIP,
        /** Research a node, or none to stop. */
        SET_TARGET,
        /** Take the rewards of a node, or of every node that has some waiting. */
        CLAIM_REWARDS
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResearchTerminalActionPayload payload, ServerPlayer player) {
        ResearchTerminalBlockEntity terminal = ServerPayloadGuard.loadedNearbyBlockEntity(player, payload.pos, ResearchTerminalBlockEntity.class);
        if (terminal == null) return;
        switch (payload.action) {
            case TAKE_OWNERSHIP -> terminal.takeOwnership(player);
            case SET_TARGET -> terminal.chooseTarget(player, payload.node.orElse(null));
            case CLAIM_REWARDS -> terminal.claimRewards(player, payload.node.orElse(null));
        }
    }
}
