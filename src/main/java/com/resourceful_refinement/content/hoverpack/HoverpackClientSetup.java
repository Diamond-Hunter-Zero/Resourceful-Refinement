package com.resourceful_refinement.content.hoverpack;

import com.mojang.blaze3d.platform.InputConstants;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModItems;
import com.resourceful_refinement.registry.ModParticles;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/**
 * Mod-bus client setup for the Hoverpack: registers the Launch keybinding, the wings model layer, the worn wings render
 * layer on the player renderers, the 3D item renderer, the exhaust particle and the charge HUD. Runtime input handling lives in {@link HoverpackClientEvents}.
 */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class HoverpackClientSetup {

    public static final String KEY_CATEGORY = "key.categories.resourceful_refinement";

    /** The "Launch" key — triggers a Hoverpack launch while worn. Default: R. */
    public static final KeyMapping LAUNCH_KEY = new KeyMapping(
            "key.resourceful_refinement.launch",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_R,
            KEY_CATEGORY);

    private HoverpackClientSetup() {}

    @SubscribeEvent
    public static void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(LAUNCH_KEY);
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HoverpackWingsModel.LAYER_LOCATION, HoverpackWingsModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void addPlayerLayers(EntityRenderersEvent.AddLayers event) {
        HoverpackWingsLayer.register(event);
    }

    @SubscribeEvent
    public static void registerParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticles.HOVERPACK_EXHAUST.get(), HoverpackExhaustParticle.Provider::new);
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.HOTBAR, HoverpackChargeHud.LAYER_ID, HoverpackChargeHud::render);
    }

    @SubscribeEvent
    public static void registerClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                return HoverpackItemRenderer.INSTANCE;
            }
        }, ModItems.HOVERPACK.get());
    }
}
