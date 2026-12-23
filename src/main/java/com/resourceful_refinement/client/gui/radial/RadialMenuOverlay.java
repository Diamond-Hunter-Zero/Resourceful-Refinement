package com.resourceful_refinement.client.gui.radial;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import org.jetbrains.annotations.Nullable;

/** Plays a menu's closing animation after its screen has gone, so that the player regains control straight away. */
final class RadialMenuOverlay {
    private static @Nullable RadialMenuView<?> closing;

    private RadialMenuOverlay() {}

    static void playClosing(RadialMenuView<?> view) {
        closing = view;
    }

    private static void draw(GuiGraphics graphics, DeltaTracker delta) {
        if (closing == null) return;
        if (closing.animator().isFinished(RadialMenuView.now()) || Minecraft.getInstance().screen instanceof RadialMenuScreen) closing = null;
        else closing.drawInWindow(graphics);
    }

    @EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    static final class Registration {
        @SubscribeEvent
        static void registerLayers(RegisterGuiLayersEvent event) {
            event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "radial_menu_closing"), RadialMenuOverlay::draw);
        }
    }

    @EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
    static final class Events {
        @SubscribeEvent
        static void hideCrosshair(RenderGuiLayerEvent.Pre event) {
            if (event.getName().equals(VanillaGuiLayers.CROSSHAIR) && Minecraft.getInstance().screen instanceof RadialMenuScreen) event.setCanceled(true);
        }
    }
}
