package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.client.conveyor.ConveyorTransitRenderer;
import com.resourceful_refinement.client.research.ClientResearchData;
import com.resourceful_refinement.client.research.ResearchKeyMappings;
import com.resourceful_refinement.client.research.ResearchLockDisplay;
import com.resourceful_refinement.client.fx.lightning.ClientLightning;
import com.resourceful_refinement.client.fx.lightning.LightningTestCommand;
import com.resourceful_refinement.client.gui.radial.demo.RadialDemoCommand;
import com.resourceful_refinement.content.brewers_tap.FlavourType;
import com.resourceful_refinement.content.coating.CoatingData;
import com.resourceful_refinement.content.conveyor.ConveyorBeltConnectorHandler;
import com.resourceful_refinement.content.glare.rendering.GlareClientLinks;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT)
public class ModClientGameEvents {

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (stack.has(ModDataComponents.COATING_DATA.get())) {
            CoatingData data = stack.get(ModDataComponents.COATING_DATA.get());
            if (data != null) {
                String name = data.type().getSerializedName();
                name = name.substring(0, 1).toUpperCase() + name.substring(1);
                event.getToolTip().add(Component.literal("Coating: " + name + " (" + data.integrity() + "/" + data.type().getMaxDurability() + ")").withColor(data.type().getColor()));
            }
        }

        FlavourType flavour = stack.get(ModDataComponents.FLAVOUR.get());
        if (flavour != null) {
            event.getToolTip().add(Component.literal(flavour.getDisplayName() + " flavour").withColor(flavour.getColor()));
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        ConveyorBeltConnectorHandler.tick();
        ResearchKeyMappings.tick(event);
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientResearchData.clear();
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        ConveyorTransitRenderer.render(event);
        GlareClientLinks.render(event);
        com.resourceful_refinement.content.resonator.ping.PingBeaconRenderer.render(event);
        ClientLightning.render(event);
        ResearchLockDisplay.render(event);
    }

    @SubscribeEvent
    public static void onRegisterClientCommands(RegisterClientCommandsEvent event) {
        LightningTestCommand.register(event.getDispatcher());
        if (!FMLEnvironment.production) RadialDemoCommand.register(event.getDispatcher());
    }
}
