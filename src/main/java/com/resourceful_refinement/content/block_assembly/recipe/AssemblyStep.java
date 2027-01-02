package com.resourceful_refinement.content.block_assembly.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.resourceful_refinement.content.tesla_coil.recipe.TeslaCoilRecipe;
import com.resourceful_refinement.registry.ModBlocks;
import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import com.simibubi.create.AllBlocks;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * One step of a {@link BlockAssemblyRecipe}. A block waits at the right machine if it is empty, or is short of what the step
 * needs. It passes one that holds something else, as that may be for another step.
 */
public sealed interface AssemblyStep {
    Codec<AssemblyStep> CODEC = Machine.CODEC.dispatch("machine", AssemblyStep::machine, machine -> machine.codec);

    Machine machine();

    AssemblyResponse test(AssemblyOperation operation);

    /** What to do, for tooltips. */
    Component describe();

    /** The kinds of step there are, as named in recipes. */
    enum Machine implements StringRepresentable {
        PRESS("press", Press.CODEC, AllBlocks.MECHANICAL_PRESS::get),
        SAW("saw", Saw.CODEC, AllBlocks.MECHANICAL_SAW::get),
        SPOUT("spout", Spout.CODEC, AllBlocks.SPOUT::get),
        DEPLOYER("deployer", Deployer.CODEC, AllBlocks.DEPLOYER::get),
        STAMPER("stamper", Stamper.CODEC, () -> ModBlocks.MECHANICAL_STAMPER.get()),
        RADIATOR("radiator", Radiator.CODEC, () -> ModBlocks.RADIATOR_PIPE.get()),
        TESLA_COIL("tesla_coil", TeslaCoil.CODEC, () -> ModBlocks.TESLA_COIL.get());

        public static final Codec<Machine> CODEC = StringRepresentable.fromEnum(Machine::values);

        private final String name;
        private final MapCodec<? extends AssemblyStep> codec;
        private final Supplier<? extends ItemLike> item;

        Machine(String name, MapCodec<? extends AssemblyStep> codec, Supplier<? extends ItemLike> item) {
            this.name = name;
            this.codec = codec;
            this.item = item;
        }

        public ItemStack icon() {
            return new ItemStack(item.get());
        }

        private Component describe(Object... args) {
            return Component.translatable("block_assembly.resourceful_refinement.step." + name, args);
        }

        @Override
        public String getSerializedName() {
            return name;
        }
    }

    record Press() implements AssemblyStep {
        static final MapCodec<Press> CODEC = MapCodec.unit(new Press());

        @Override
        public Machine machine() {
            return Machine.PRESS;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            return operation instanceof AssemblyOperation.Press ? AssemblyResponse.ACCEPT : AssemblyResponse.PASS;
        }

        @Override
        public Component describe() {
            return machine().describe();
        }
    }

    record Saw() implements AssemblyStep {
        static final MapCodec<Saw> CODEC = MapCodec.unit(new Saw());

        @Override
        public Machine machine() {
            return Machine.SAW;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            return operation instanceof AssemblyOperation.Saw ? AssemblyResponse.ACCEPT : AssemblyResponse.PASS;
        }

        @Override
        public Component describe() {
            return machine().describe();
        }
    }

    record Spout(SizedFluidIngredient fluid) implements AssemblyStep {
        static final MapCodec<Spout> CODEC = SizedFluidIngredient.FLAT_CODEC.fieldOf("fluid").xmap(Spout::new, Spout::fluid);

        @Override
        public Machine machine() {
            return Machine.SPOUT;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            return operation instanceof AssemblyOperation.Fill fill ? testFluid(fluid, fill.fluid()) : AssemblyResponse.PASS;
        }

        @Override
        public Component describe() {
            return machine().describe(fluid.amount(), fluidName(fluid));
        }
    }

    /** @param keepHeldItem whether the item is a tool that isn't used up */
    record Deployer(Ingredient item, boolean keepHeldItem) implements AssemblyStep {
        static final MapCodec<Deployer> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("item").forGetter(Deployer::item),
                Codec.BOOL.optionalFieldOf("keep_held_item", false).forGetter(Deployer::keepHeldItem)
        ).apply(instance, Deployer::new));

        @Override
        public Machine machine() {
            return Machine.DEPLOYER;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            if (!(operation instanceof AssemblyOperation.Deploy deploy)) return AssemblyResponse.PASS;
            return testItem(item, keepHeldItem ? 0 : 1, deploy.item());
        }

        @Override
        public Component describe() {
            return machine().describe(itemName(item));
        }
    }

    /** At most one of the medium and the fluid is used. */
    record Stamper(Ingredient stamp, Optional<SizedIngredient> medium, Optional<SizedFluidIngredient> fluid) implements AssemblyStep {
        static final MapCodec<Stamper> CODEC = RecordCodecBuilder.<Stamper>mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("stamp").forGetter(Stamper::stamp),
                SizedIngredient.FLAT_CODEC.optionalFieldOf("medium").forGetter(Stamper::medium),
                SizedFluidIngredient.FLAT_CODEC.optionalFieldOf("fluid").forGetter(Stamper::fluid)
        ).apply(instance, Stamper::new)).validate(step -> step.medium.isPresent() && step.fluid.isPresent()
                ? DataResult.error(() -> "A stamper step can't use both a medium and a fluid")
                : DataResult.success(step));

        @Override
        public Machine machine() {
            return Machine.STAMPER;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            if (!(operation instanceof AssemblyOperation.Stamp offer)) return AssemblyResponse.PASS;
            AssemblyResponse stampResponse = testItem(stamp, 0, offer.stamp());
            if (stampResponse.type() != AssemblyResponse.Type.ACCEPT) return stampResponse;
            if (medium.isPresent()) return testItem(medium.get().ingredient(), medium.get().count(), offer.medium());
            return fluid.map(required -> testFluid(required, offer.fluid())).orElse(AssemblyResponse.ACCEPT);
        }

        @Override
        public Component describe() {
            if (medium.isPresent()) {
                return Component.translatable("block_assembly.resourceful_refinement.step.stamper.medium", itemName(stamp),
                        medium.get().count(), itemName(medium.get().ingredient()));
            }
            return fluid.<Component>map(required -> Component.translatable("block_assembly.resourceful_refinement.step.stamper.fluid",
                    itemName(stamp), required.amount(), fluidName(required))).orElseGet(() -> machine().describe(itemName(stamp)));
        }
    }

    record Radiator(ExtendedHeatCondition heat) implements AssemblyStep {
        static final MapCodec<Radiator> CODEC = ExtendedHeatCondition.CODEC.fieldOf("heat").xmap(Radiator::new, Radiator::heat);

        @Override
        public Machine machine() {
            return Machine.RADIATOR;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            if (!(operation instanceof AssemblyOperation.Heat offer)) return AssemblyResponse.PASS;
            if (offer.heat() == heat) return AssemblyResponse.ACCEPT;
            return offer.heat() == ExtendedHeatCondition.NONE ? AssemblyResponse.WAIT : AssemblyResponse.PASS;
        }

        @Override
        public Component describe() {
            return machine().describe(Component.translatable(heat.getTranslationKey()));
        }
    }

    /** @param charges how many times the coils strike the block */
    record TeslaCoil(int charges) implements AssemblyStep {
        static final MapCodec<TeslaCoil> CODEC = ExtraCodecs.intRange(1, TeslaCoilRecipe.MAX_CHARGES)
                .optionalFieldOf("charges", 1).xmap(TeslaCoil::new, TeslaCoil::charges);

        @Override
        public Machine machine() {
            return Machine.TESLA_COIL;
        }

        @Override
        public AssemblyResponse test(AssemblyOperation operation) {
            return operation instanceof AssemblyOperation.Charge ? AssemblyResponse.charge(charges) : AssemblyResponse.PASS;
        }

        @Override
        public Component describe() {
            return machine().describe(charges);
        }
    }

    private static AssemblyResponse testItem(Ingredient required, int count, ItemStack offered) {
        if (offered.isEmpty()) return AssemblyResponse.WAIT;
        if (!required.test(offered)) return AssemblyResponse.PASS;
        return offered.getCount() < count ? AssemblyResponse.WAIT : AssemblyResponse.useItems(count);
    }

    private static AssemblyResponse testFluid(SizedFluidIngredient required, FluidStack offered) {
        if (offered.isEmpty()) return AssemblyResponse.WAIT;
        if (!required.ingredient().test(offered)) return AssemblyResponse.PASS;
        return offered.getAmount() < required.amount() ? AssemblyResponse.WAIT : AssemblyResponse.useFluid(required.amount());
    }

    private static Component itemName(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        return items.length == 0 ? Component.empty() : items[0].getHoverName();
    }

    private static Component fluidName(SizedFluidIngredient ingredient) {
        FluidStack[] fluids = ingredient.getFluids();
        return fluids.length == 0 ? Component.empty() : fluids[0].getHoverName();
    }
}
