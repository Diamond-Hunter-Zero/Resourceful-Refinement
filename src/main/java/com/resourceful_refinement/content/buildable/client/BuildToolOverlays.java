package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.gui.toolbar.HudToolbars;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
final class BuildToolOverlays {
    private BuildToolOverlays() {}

    @SubscribeEvent
    static void register(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CROSSHAIR, id("weld_progress"), WeldProgressOverlay::draw);
        event.registerAbove(VanillaGuiLayers.HOTBAR, id("frame_goggles"), FrameGoggleOverlay::draw);
        HudToolbars.register(BuildToolClientHandler::activeToolbar);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, path);
    }
}
