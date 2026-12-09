package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.hoverpack.HoverpackExhaustFx;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * S2C: entity {@code entityId} just made a successful Hoverpack launch. Sent to the wearer and everyone tracking them;
 * each client plays the boosted thruster exhaust itself.
 */
public record HoverpackLaunchFxPayload(int entityId) implements CustomPacketPayload {

    public static final Type<HoverpackLaunchFxPayload> TYPE = new Type<>(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "hoverpack_launch_fx"));

    public static final StreamCodec<RegistryFriendlyByteBuf, HoverpackLaunchFxPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HoverpackLaunchFxPayload::entityId,
            HoverpackLaunchFxPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handleClient(HoverpackLaunchFxPayload payload) {
        HoverpackExhaustFx.onLaunch(payload.entityId());
    }
}
