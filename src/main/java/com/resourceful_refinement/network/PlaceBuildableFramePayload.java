package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import com.simibubi.create.AllSoundEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;

/** Asks the server to place the frame a player has lined up with the Build Tool. */
public record PlaceBuildableFramePayload(BuildablePlacement placement) implements CustomPacketPayload {
    public static final Type<PlaceBuildableFramePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "place_buildable_frame"));
    public static final StreamCodec<RegistryFriendlyByteBuf, PlaceBuildableFramePayload> STREAM_CODEC =
            BuildablePlacement.STREAM_CODEC.map(PlaceBuildableFramePayload::new, PlaceBuildableFramePayload::placement);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(PlaceBuildableFramePayload payload, ServerPlayer player) {
        // The client has already checked what it can, so a refusal here is rare
        BuildToolPlacement.place(player, payload.placement).ifPresent(reason -> refuse(player, reason));
    }

    static void refuse(ServerPlayer player, Component reason) {
        player.displayClientMessage(reason.copy().withStyle(ChatFormatting.RED), true);
        player.playNotifySound(AllSoundEvents.DENY.getMainEvent(), SoundSource.PLAYERS, 0.5f, 1);
    }
}
