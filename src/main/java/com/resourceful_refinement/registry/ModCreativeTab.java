package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class ModCreativeTab {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ResourcefulRefinementMain.MOD_ID);

    /**
     * The order of the main tab: by category, then by the version that added the item, then by logical group.
     * Add every new item here. Any that are missing go at the end of the tab, and fail CreativeTabGameTests.
     */
    public static final List<DeferredItem<?>> MAIN_TAB_ORDER = List.of(
            // ---- Tools ----
            // v0.2
            ModItems.HOSEGUN, ModItems.PLUNGER,
            // v0.4
            ModItems.RELAY_WRENCH, ModItems.HOVERPACK, ModItems.RAILGUN,
            // v0.5
            ModItems.BUILD_TOOL,
            // Resource Resonator
            ModItems.RESOURCE_RESONATOR_ITEM,

            // ---- Functional Blocks ----
            // v0.1
            ModItems.MECHANICAL_SIEVE_ITEM, ModItems.MECHANICAL_FORGE_MOULD_ITEM, ModItems.CASTING_DEPOT_ITEM, ModItems.BLENDER_BLADE,
            ModItems.REFINERY_ACCESS_PORT, ModItems.FRACKING_PUMP_OUTLET_ITEM,
            // v0.2
            ModItems.PAINT_NOZZLE_ITEM, ModItems.FLUID_REFILL_STATION_ITEM,
            // v0.3
            ModItems.FUEL_TANK_ITEM,  ModItems.MILKING_STATION_ITEM, ModItems.BREWERS_TAP_ITEM, ModItems.DISTILLERY_ITEM,
            ModItems.RADIATOR_PIPE_ITEM, ModItems.COMBUSTION_CHAMBER_ITEM, ModItems.ADVANCED_PUMP_ITEM,

            // v0.4
            ModItems.TESLA_COIL, ModItems.BASIC_CHUNK_LOADER, ModItems.ADVANCED_CHUNK_LOADER,
            ModItems.BUCKET_EXCAVATOR_ITEM, ModItems.DRILL_PYLON_HEAD_ITEM,
            // v0.4: GLARE
            ModItems.GLARE_EMITTER_DISH, ModItems.GLARE_RELAY, ModItems.GLARE_KINETIC_RECEIVER,
            ModItems.LUX_TRANSCEIVER, ModItems.GLARE_CHROMATIC_TRANSCEIVER, ModItems.GLARE_TELEMETRY_TERMINAL,
            ModItems.REMOTE_ENTANGLER_DEPOT, ModItems.REMOTE_ENTANGLEMENT_TRANSPORTER,
            ModItems.ARTIFICIAL_RESONANCE_CRYSTAL,
            // v0.4: endgame
            ModItems.CYCLOTRON_CONTROLLER_ITEM, ModItems.LAUNCHPAD_CONTROLLER,
            // v0.5
            ModItems.EXPLOSIVE_LURE_ITEM, ModItems.SIGNAL_LURE_ITEM,
            // v0.6
            ModItems.CONVEYOR_BELT_ITEM, ModItems.CONVEYOR_ROTATOR_ITEM, ModItems.MECHANICAL_STAMPER_ITEM,
            ModItems.MANIFOLD_ITEM, ModItems.RESEARCH_TERMINAL_ITEM,

            // ---- Decorative Blocks ----
            // v0.2
            ModItems.GEL_SPLATTER_ITEM, ModItems.GEL_SPLATTER_SLIPPERY_ITEM, ModItems.GEL_SPLATTER_STICKY_ITEM,
            ModItems.GEL_SPLATTER_BOUNCY_ITEM, ModItems.GEL_SPLATTER_MOLTEN_ITEM,
            // v0.4
            ModItems.DURASTEEL_PLATING_ITEM, ModItems.HEAVY_PLATE_SHIELDING_ITEM,
            // v0.5
            ModItems.PLUSHIE_ITEM, ModItems.SPORTS_BALL,
            ModItems.PLUSHIE_SKIN_ITEM, ModItems.SPORTS_BALL_SKIN_ITEM,
            ModItems.WADDING_BLOCK_ITEM, ModItems.DAMP_WADDING_BLOCK_ITEM, ModItems.HESSIAN_SACK_ITEM,
            ModItems.EMBOSSED_METAL_BLOCK_ITEM,
            ModItems.LABORATORY_TILES_ITEM, ModItems.METAL_LABORATORY_TILES_ITEM, ModItems.TRAFFIC_CONE,
            ModItems.ROAD_BARRIER_ITEM,

            // ---- Natural Blocks ----
            // v0.1
            ModItems.GEYSER_ITEM,
            // v0.4
            ModItems.MINERAL_DEPOSIT_ITEM, ModItems.CRYSTAL_FISSURE_BUD_ITEM, ModItems.RESONANCE_CRYSTAL,
            ModItems.TERRAN_CRYSTAL_ITEM, ModItems.TERRAN_CRYSTAL_GROWTH_ITEM, ModItems.CHORUS_CRYSTAL_ITEM,
            ModItems.CHORUS_CRYSTAL_GROWTH_ITEM, ModItems.CHORAL_END_STONE_ITEM, ModItems.CHORAL_SPROUTS_ITEM,

            // ---- Items ----
            // v0.1
            ModItems.FERROUS_CRYSTAL, ModItems.FLUX_DUST, ModItems.DURASTEEL_INGOT, ModItems.DURASTEEL_SHEET,
            ModItems.INGOT_MOULD, ModItems.SHAFT_MOULD,
            // v0.3
            ModItems.COMPACTED_BIOMATTER, ModItems.POLYMER_RESIDUE, ModItems.GRAPHITE, ModItems.GRAPHENE_MESH,
            ModItems.DRINKS_GLASS,
            // v0.4: excavated materials
            ModItems.CRUSHED_ANDESITE, ModItems.CRUSHED_DIORITE, ModItems.CRUSHED_GRANITE, ModItems.REGOLITH,
            ModItems.SILICA, ModItems.CARBON_DUST,
            // v0.4: crystal materials
            ModItems.TERRAN_CRYSTAL_SHARD, ModItems.CHORUS_CRYSTAL_SHARD, ModItems.CHORUS_SLATE, ModItems.LENS,
            // v0.4: components
            ModItems.ARITHMETIC_DEVICE, ModItems.DISPLAY_SCREEN, ModItems.CIRCUIT_BOARD, ModItems.ANTENNA_MODULE,
            ModItems.MAGNETIC_PAD, ModItems.INERT_INDUCTOR, ModItems.STASIS_CHAMBER, ModItems.MATRIX_CHASSIS,
            ModItems.QUANTUM_MATRIX,
            // v0.4: Prism Cells
            ModItems.LOW_GRADE_PRISM_CELL, ModItems.MID_GRADE_PRISM_CELL, ModItems.HIGH_GRADE_PRISM_CELL,
            ModItems.CREATIVE_PRISM_CELL,
            // v0.5: components
            ModItems.CERAMIC_TILE, ModItems.PLASTIC_SHEET, ModItems.MECHANICAL_COMPONENTS,
            ModItems.PLUMBING_COMPONENTS, ModItems.ELECTRICAL_COMPONENTS,
            // v0.5: Jute, in processing order
            ModItems.JUTE_SEEDS, ModItems.JUTE_STALKS, ModItems.JUTE_FIBRE, ModItems.HESSIAN_SHEET,
            ModItems.BUNDLED_TEXTILES, ModItems.LURE_BLADDER,

            // ---- Consumable Items ----
            // v0.2
            ModItems.GLUE_POT,
            // v0.3
            ModItems.MILKSHAKE_DRINK, ModItems.HOT_CHOCOLATE_DRINK, ModItems.ENERGY_DRINK, ModItems.MEAD_DRINK,
            ModItems.SPIRITS_DRINK
    );

    /** Everything shown in the main tab, in order. */
    public static Set<Item> mainTabItems() {
        Set<Item> items = new LinkedHashSet<>();
        for (DeferredItem<?> item : MAIN_TAB_ORDER) items.add(item.get());
        for (DeferredHolder<Item, ? extends Item> item : ModItems.ITEMS.getEntries()) {
            if (!isFluidBucketItem(item.get()) && !isHiddenCreativeItem(item.get())) items.add(item.get());
        }
        return items;
    }

    public static boolean isFluidBucketItem(Item item) {
        for (FluidEntry entry : ModFluids.ENTRIES) {
            if (entry.bucket.get() == item) {
                return true;
            }
        }
        return false;
    }

    /** Internal items, such as projectiles — not shown in creative tabs. */
    public static boolean isHiddenCreativeItem(Item item) {
        return item == ModItems.PAINT_BLOB.get()
                // Sequenced assembly intermediates (incomplete_*) are recipe-only
                || item instanceof com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.resourceful_refinement.main"))
            .icon(() -> new ItemStack(ModItems.MECHANICAL_SIEVE_ITEM.get()))
            .displayItems((parameters, output) -> mainTabItems().forEach(output::accept)).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> FLUIDS_TAB = CREATIVE_MODE_TABS.register("fluids", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.resourceful_refinement.fluids"))
            .icon(() -> new ItemStack(ModFluids.RED_PAINT.bucket.get()))
            .displayItems((parameters, output) -> {
                for (FluidEntry entry : ModFluids.ENTRIES) {
                    output.accept(entry.bucket.get());
                }
            }).build());
}
