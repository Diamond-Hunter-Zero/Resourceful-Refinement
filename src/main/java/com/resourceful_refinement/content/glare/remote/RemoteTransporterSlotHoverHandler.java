package com.resourceful_refinement.content.glare.remote;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * The transporter's address slots sit partly above the controller, on the tank proxy's front face. Create's
 * {@link FilteringRenderer#tick()} only draws the white slot outline for behaviours on the block entity under the
 * crosshair, which there is the behaviour-less proxy. When aiming at a proxy, re-run Create's own outline pass with
 * the hit retargeted to the controller block (same hit location and face), so the slot boxes and hover tip appear
 * exactly as they do when aiming at the controller directly.
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
public final class RemoteTransporterSlotHoverHandler {
    private RemoteTransporterSlotHoverHandler() {}

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        HitResult original = mc.hitResult;
        if (!(original instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        if (!(mc.level.getBlockEntity(hit.getBlockPos()) instanceof RemoteTransporterProxyBlockEntity proxy)) return;
        RemoteEntanglementTransporterBlockEntity controller = proxy.getController(mc.level);
        if (controller == null) return;

        mc.hitResult = new BlockHitResult(hit.getLocation(), hit.getDirection(), controller.getBlockPos(), hit.isInside());
        try {
            FilteringRenderer.tick();
        } finally {
            mc.hitResult = original;
        }
    }
}
