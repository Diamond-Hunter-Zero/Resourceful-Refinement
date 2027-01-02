package com.resourceful_refinement.network;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.tool.BuildToolPlacement;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

/** Asks the server to change a placed frame to the size chosen in the resize panel. */
public record ResizeBuildableFramePayload(BlockPos core, BuildableSize size) implements CustomPacketPayload {
    public static final Type<ResizeBuildableFramePayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(
            ResourcefulRefinementMain.MOD_ID, "resize_buildable_frame"));
    public static final StreamCodec<ByteBuf, ResizeBuildableFramePayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, ResizeBuildableFramePayload::core,
            BuildableSize.STREAM_CODEC, ResizeBuildableFramePayload::size,
            ResizeBuildableFramePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ResizeBuildableFramePayload payload, ServerPlayer player) {
        BuildToolPlacement.resize(player, payload.core, payload.size).ifPresent(reason -> PlaceBuildableFramePayload.refuse(player, reason));
    }
}
