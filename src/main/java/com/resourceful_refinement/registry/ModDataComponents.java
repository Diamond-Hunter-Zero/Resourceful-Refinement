package com.resourceful_refinement.registry;

import com.mojang.serialization.Codec;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.brewers_tap.FlavourType;
import com.resourceful_refinement.content.coating.CoatingData;
import net.minecraft.core.BlockPos;
import com.resourceful_refinement.content.glare.GlareTargetsData;
import com.resourceful_refinement.content.glare.DimensionalNodePos;
import com.resourceful_refinement.content.prism_cell.PrismCellBatteryComponent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModDataComponents {
    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, ResourcefulRefinementMain.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CoatingData>> COATING_DATA = DATA_COMPONENTS.register("coating_data",
            () -> DataComponentType.<CoatingData>builder().persistent(CoatingData.CODEC).networkSynchronized(CoatingData.STREAM_CODEC).build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.neoforged.neoforge.fluids.SimpleFluidContent>> HOSEGUN_FLUID = DATA_COMPONENTS.register("hosegun_fluid",
            () -> DataComponentType.<net.neoforged.neoforge.fluids.SimpleFluidContent>builder().persistent(net.neoforged.neoforge.fluids.SimpleFluidContent.CODEC).networkSynchronized(net.neoforged.neoforge.fluids.SimpleFluidContent.STREAM_CODEC).build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<net.neoforged.neoforge.fluids.SimpleFluidContent>> FUEL_TANK_FLUID = DATA_COMPONENTS.register("fuel_tank_fluid",
            () -> DataComponentType.<net.neoforged.neoforge.fluids.SimpleFluidContent>builder().persistent(net.neoforged.neoforge.fluids.SimpleFluidContent.CODEC).networkSynchronized(net.neoforged.neoforge.fluids.SimpleFluidContent.STREAM_CODEC).build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> HOSEGUN_TRACKING_ID = DATA_COMPONENTS.register("hosegun_tracking_id",
            () -> DataComponentType.<String>builder()
                    .persistent(Codec.STRING)
                    .networkSynchronized(ByteBufCodecs.STRING_UTF8)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> HOSEGUN_GLOOPY = DATA_COMPONENTS.register("hosegun_gloopy",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> PLUNGER_CHARGING = DATA_COMPONENTS.register("plunger_charging",
            () -> DataComponentType.<Boolean>builder()
                    .persistent(Codec.BOOL)
                    .networkSynchronized(ByteBufCodecs.BOOL)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<BlockPos>> CONVEYOR_FIRST_SHAFT = DATA_COMPONENTS.register("conveyor_first_shaft",
            () -> DataComponentType.<BlockPos>builder()
                    .persistent(BlockPos.CODEC)
                    .networkSynchronized(BlockPos.STREAM_CODEC)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<GlareTargetsData>> GLARE_TARGETS = DATA_COMPONENTS.register("glare_targets",
            () -> DataComponentType.<GlareTargetsData>builder()
                    .persistent(GlareTargetsData.CODEC)
                    .networkSynchronized(GlareTargetsData.STREAM_CODEC)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DimensionalNodePos>> RELAY_WRENCH_TARGET = DATA_COMPONENTS.register(
            "relay_wrench_target", () -> DataComponentType.<DimensionalNodePos>builder()
                    .persistent(DimensionalNodePos.CODEC)
                    .networkSynchronized(DimensionalNodePos.STREAM_CODEC)
                    .build());

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<FlavourType>> FLAVOUR = DATA_COMPONENTS.register("flavour",
            () -> DataComponentType.<FlavourType>builder()
                    .persistent(FlavourType.CODEC)
                    .networkSynchronized(FlavourType.STREAM_CODEC)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> BALL_TYPE = DATA_COMPONENTS.register("ball_type",
            () -> DataComponentType.<Integer>builder()
                    .persistent(Codec.INT)
                    .networkSynchronized(ByteBufCodecs.INT)
                    .build()
    );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PrismCellBatteryComponent>> PRISM_CELL_BATTERY = DATA_COMPONENTS.register("prism_cell_battery",
            () -> DataComponentType.<PrismCellBatteryComponent>builder()
                    .persistent(PrismCellBatteryComponent.CODEC)
                    .networkSynchronized(PrismCellBatteryComponent.STREAM_CODEC)
                    .build()
    );
}
