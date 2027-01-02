package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.block_assembly.recipe.BlockAssemblyRecipe;
import com.resourceful_refinement.content.brewers_tap.recipe.BrewersTapRecipe;
import com.resourceful_refinement.content.bucket_excavator.recipe.ExcavationRecipe;
import com.resourceful_refinement.content.buildable.recipe.BuildableRecipe;
import com.resourceful_refinement.content.cyclotron_forge.recipe.CyclotronForgeRecipe;
import com.resourceful_refinement.content.distillery.recipe.DistilleryRecipe;
import com.resourceful_refinement.content.drill_pylon.recipe.DrillPylonRecipe;
import com.resourceful_refinement.content.forge_mould.recipe.CoatingRecipe;
import com.resourceful_refinement.content.mechanical_stamper.recipe.MechanicalStamperRecipe;
import com.resourceful_refinement.content.milking_station.recipe.MilkingStationRecipe;
import com.resourceful_refinement.content.refinery.recipe.FluidRefineryRecipe;
import com.resourceful_refinement.content.forge_mould.recipe.MechanicalForgeMouldRecipe;
import com.resourceful_refinement.content.fracking_pump.recipe.FrackingPumpRecipe;
import com.resourceful_refinement.content.sieve.recipe.MechanicalSieveRecipe;
import com.resourceful_refinement.content.tesla_coil.recipe.TeslaCoilRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import java.util.function.Supplier;

public class ModRecipeTypes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ResourcefulRefinementMain.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, ResourcefulRefinementMain.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<BlockAssemblyRecipe>> BLOCK_ASSEMBLY_TYPE =
            RECIPE_TYPES.register("block_assembly", RecipeType::simple);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BlockAssemblyRecipe>> BLOCK_ASSEMBLY_SERIALIZER =
            RECIPE_SERIALIZERS.register("block_assembly", BlockAssemblyRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<FluidRefineryRecipe>> FLUID_REFINERY_TYPE =
            RECIPE_TYPES.register("fluid_refinery", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "fluid_refinery"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FluidRefineryRecipe>> FLUID_REFINERY_SERIALIZER =
            RECIPE_SERIALIZERS.register("fluid_refinery", FluidRefineryRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MechanicalSieveRecipe>> MECHANICAL_SIEVE_TYPE =
            RECIPE_TYPES.register("mechanical_fluid_sieve", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_fluid_sieve"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MechanicalSieveRecipe>> MECHANICAL_SIEVE_SERIALIZER =
            RECIPE_SERIALIZERS.register("mechanical_fluid_sieve", () -> {
                return new StandardProcessingRecipe.Serializer<>(MechanicalSieveRecipe::new);
            });

    public static final DeferredHolder<RecipeType<?>, RecipeType<MechanicalForgeMouldRecipe>> MECHANICAL_FORGE_MOULD_TYPE =
            RECIPE_TYPES.register("mechanical_forge_mould", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_forge_mould"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MechanicalForgeMouldRecipe>> MECHANICAL_FORGE_MOULD_SERIALIZER =
            RECIPE_SERIALIZERS.register("mechanical_forge_mould", MechanicalForgeMouldRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MechanicalStamperRecipe>> MECHANICAL_STAMPING_TYPE =
            RECIPE_TYPES.register("mechanical_stamping", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_stamping"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MechanicalStamperRecipe>> MECHANICAL_STAMPING_SERIALIZER =
            RECIPE_SERIALIZERS.register("mechanical_stamping", MechanicalStamperRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<com.resourceful_refinement.content.forge_mould.recipe.CoatingRecipe>> COATING_TYPE =
            RECIPE_TYPES.register("coating", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "coating"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<com.resourceful_refinement.content.forge_mould.recipe.CoatingRecipe>> COATING_SERIALIZER =
            RECIPE_SERIALIZERS.register("coating", CoatingRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<FrackingPumpRecipe>> FRACKING_PUMP_TYPE =
            RECIPE_TYPES.register("fracking_pump", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "fracking_pump"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<FrackingPumpRecipe>> FRACKING_PUMP_SERIALIZER =
            RECIPE_SERIALIZERS.register("fracking_pump", FrackingPumpRecipe.Serializer::new);


    public static final DeferredHolder<RecipeType<?>, RecipeType<DistilleryRecipe>> DISTILLERY_TYPE =
            RECIPE_TYPES.register("distillery", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "distillery"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DistilleryRecipe>> DISTILLERY_SERIALIZER =
            RECIPE_SERIALIZERS.register("distillery", DistilleryRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MilkingStationRecipe>> MILKING_STATION_TYPE =
            RECIPE_TYPES.register("milking_station", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "milking_station"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MilkingStationRecipe>> MILKING_STATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("milking_station", MilkingStationRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<BrewersTapRecipe>> BREWERS_TAP_TYPE =
            RECIPE_TYPES.register("brewers_tap", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "brewers_tap"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BrewersTapRecipe>> BREWERS_TAP_SERIALIZER =
            RECIPE_SERIALIZERS.register("brewers_tap", BrewersTapRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<ExcavationRecipe>> EXCAVATION_TYPE =
            RECIPE_TYPES.register("excavation", () -> {
                return RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "excavation"));
            });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ExcavationRecipe>> EXCAVATION_SERIALIZER =
            RECIPE_SERIALIZERS.register("excavation", ExcavationRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<DrillPylonRecipe>> DRILL_PYLON_TYPE =
            RECIPE_TYPES.register("drill_pylon", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "drill_pylon")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<DrillPylonRecipe>> DRILL_PYLON_SERIALIZER =
            RECIPE_SERIALIZERS.register("drill_pylon", DrillPylonRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CyclotronForgeRecipe>> CYCLOTRON_FORGE_TYPE =
            RECIPE_TYPES.register("cyclotron_forge", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "cyclotron_forge")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CyclotronForgeRecipe>> CYCLOTRON_FORGE_SERIALIZER =
            RECIPE_SERIALIZERS.register("cyclotron_forge", CyclotronForgeRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<TeslaCoilRecipe>> TESLA_COIL_TYPE =
            RECIPE_TYPES.register("tesla_coil", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "tesla_coil")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<TeslaCoilRecipe>> TESLA_COIL_SERIALIZER =
            RECIPE_SERIALIZERS.register("tesla_coil", TeslaCoilRecipe.Serializer::new);

    public static final DeferredHolder<RecipeType<?>, RecipeType<BuildableRecipe>> BUILDABLE_TYPE =
            RECIPE_TYPES.register("buildable", () -> RecipeType.simple(ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "buildable")));

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BuildableRecipe>> BUILDABLE_SERIALIZER =
            RECIPE_SERIALIZERS.register("buildable", BuildableRecipe.Serializer::new);

    public record RefinementRecipeTypeInfo(ResourceLocation id,
                                         Supplier<RecipeSerializer<?>> serializer,
                                         Supplier<RecipeType<?>> type) implements IRecipeTypeInfo {
        @Override
        public ResourceLocation getId() { return id; }
        @Override
        public <T extends RecipeSerializer<?>> T getSerializer() { return (T) serializer.get(); }

        @Override
        public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
            return (RecipeType<R>) type.get();
        }
    }

    public static final IRecipeTypeInfo FLUID_REFINERY_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "fluid_refinery"),
            FLUID_REFINERY_SERIALIZER::get,
            FLUID_REFINERY_TYPE::get
    );

    public static final IRecipeTypeInfo MECHANICAL_SIEVE_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_fluid_sieve"),
            MECHANICAL_SIEVE_SERIALIZER::get,
            MECHANICAL_SIEVE_TYPE::get
    );

    public static final IRecipeTypeInfo MECHANICAL_FORGE_MOULD_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_forge_mould"),
            MECHANICAL_FORGE_MOULD_SERIALIZER::get,
            MECHANICAL_FORGE_MOULD_TYPE::get
    );

    public static final IRecipeTypeInfo MECHANICAL_STAMPING_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mechanical_stamping"),
            MECHANICAL_STAMPING_SERIALIZER::get,
            MECHANICAL_STAMPING_TYPE::get
    );

    public static final IRecipeTypeInfo COATING_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "coating"),
            COATING_SERIALIZER::get,
            COATING_TYPE::get
    );

    public static final IRecipeTypeInfo FRACKING_PUMP_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "fracking_pump"),
            FRACKING_PUMP_SERIALIZER::get,
            FRACKING_PUMP_TYPE::get
    );

    public static final IRecipeTypeInfo DISTILLERY_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "distillery"),
            DISTILLERY_SERIALIZER::get,
            DISTILLERY_TYPE::get
    );

    public static final IRecipeTypeInfo MILKING_STATION_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "milking_station"),
            MILKING_STATION_SERIALIZER::get,
            MILKING_STATION_TYPE::get
    );

    public static final IRecipeTypeInfo BREWERS_TAP_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "brewers_tap"),
            BREWERS_TAP_SERIALIZER::get,
            BREWERS_TAP_TYPE::get
    );

    public static final IRecipeTypeInfo EXCAVATION_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "excavation"),
            EXCAVATION_SERIALIZER::get,
            EXCAVATION_TYPE::get
    );

    public static final IRecipeTypeInfo DRILL_PYLON_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "drill_pylon"),
            DRILL_PYLON_SERIALIZER::get,
            DRILL_PYLON_TYPE::get
    );

    public static final IRecipeTypeInfo TESLA_COIL_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "tesla_coil"),
            TESLA_COIL_SERIALIZER::get,
            TESLA_COIL_TYPE::get
    );

    public static final IRecipeTypeInfo CYCLOTRON_FORGE_TYPE_INFO = new RefinementRecipeTypeInfo(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "cyclotron_forge"),
            CYCLOTRON_FORGE_SERIALIZER::get,
            CYCLOTRON_FORGE_TYPE::get
    );
}
