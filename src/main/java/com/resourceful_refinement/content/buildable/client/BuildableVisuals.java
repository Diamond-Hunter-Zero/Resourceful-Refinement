package com.resourceful_refinement.content.buildable.client;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronVisual;
import com.resourceful_refinement.content.drill_pylon.DrillPylonVisual;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpVisual;
import com.resourceful_refinement.content.refinery.rendering.RefineryVisual;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.client.model.geom.EntityModelSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

/** The {@link BuildableVisual} of each buildable. Kept apart from the definitions so that servers never load client classes. */
@EventBusSubscriber(modid = ResourcefulRefinementMain.MOD_ID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public final class BuildableVisuals {
    private static final Map<Supplier<BuildableDefinition>, Function<EntityModelSet, BuildableVisual>> FACTORIES = new HashMap<>();
    private static Map<BuildableDefinition, BuildableVisual> visuals = Map.of();

    static {
        register(ModBuildables.FLUID_REFINERY, RefineryVisual::new);
        register(ModBuildables.FRACKING_PUMP, FrackingPumpVisual::new);
        register(ModBuildables.CYCLOTRON_FORGE, CyclotronVisual::new);
        register(ModBuildables.DRILL_PYLON, DrillPylonVisual::new);
    }

    private BuildableVisuals() {}

    /** Call during mod construction. The factory runs every time resources load. */
    public static synchronized void register(Supplier<BuildableDefinition> definition, Function<EntityModelSet, BuildableVisual> factory) {
        FACTORIES.put(definition, factory);
    }

    /** Null if none was registered. The preview then only shows an outline. */
    public static @Nullable BuildableVisual get(BuildableDefinition definition) {
        return visuals.get(definition);
    }

    @SubscribeEvent
    static void onModelsLoaded(EntityRenderersEvent.AddLayers event) {
        Map<BuildableDefinition, BuildableVisual> created = new HashMap<>();
        FACTORIES.forEach((definition, factory) -> created.put(definition.get(), factory.apply(event.getEntityModels())));
        visuals = created;
    }
}
