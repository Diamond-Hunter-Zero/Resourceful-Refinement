package com.resourceful_refinement.registry;

import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletBlockEntity;
import com.resourceful_refinement.content.refinery.RefineryAccessPortBlockEntity;
import com.resourceful_refinement.content.buildable.ResizeFunctionality;
import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableSite;
import com.resourceful_refinement.content.buildable.BuildableSizing;
import com.resourceful_refinement.content.buildable.layout.BuildableLayout;
import com.resourceful_refinement.content.buildable.layout.CellKind;
import com.resourceful_refinement.content.cyclotron_forge.CyclotronAssembler;
import com.resourceful_refinement.content.drill_pylon.DrillPylonAssembler;
import com.resourceful_refinement.content.drill_pylon.DrillPylonShapes;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpAssembler;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpOutletBlock;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpShapes;
import com.resourceful_refinement.content.fracking_pump.FrackingPumpSite;
import com.resourceful_refinement.content.refinery.RefineryAssembler;
import net.minecraft.core.Direction;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.resourceful_refinement.content.buildable.layout.SectionedLayout.slice;

/** The buildable registry and the mod's own buildables. Each layout matches what the machine's controller assembles from. */
public class ModBuildables {
    public static final ResourceKey<Registry<BuildableDefinition>> REGISTRY_KEY = ResourceKey.createRegistryKey(
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "buildable"));
    public static final DeferredRegister<BuildableDefinition> BUILDABLES = DeferredRegister.create(REGISTRY_KEY, ResourcefulRefinementMain.MOD_ID);
    public static final Registry<BuildableDefinition> REGISTRY = BUILDABLES.makeRegistry(builder -> builder.sync(true));

    /** Size is the number of glass middle layers. */
    public static final DeferredHolder<BuildableDefinition, BuildableDefinition> FLUID_REFINERY = BUILDABLES.register("fluid_refinery",
            () -> BuildableDefinition.builder(BuildableSizing.vertical(1, 6), BuildableLayout.along(BuildAxis.HEIGHT)
                    .fixed("base", slice("BAB", "CKC", "BCB"))
                    .repeated("middle", slice("GGG", "GMG", "GGG"))
                    .fixed("top", slice("VGV", "GMG", "TGT"))
                    .key('A', CellKind.CONTROLLER)
                    .key('B', CellKind.PROXY)   // Blaze burner
                    .key('C', CellKind.PROXY)   // Copper casing
                    .key('K', CellKind.KINETIC) // Copper casing on the shaft column
                    .key('G', CellKind.PROXY)   // Glass
                    .key('M', CellKind.KINETIC) // Blender blade
                    .key('V', CellKind.PROXY)   // Item vault
                    .key('T', CellKind.PROXY)   // Fluid tank
                    .build())
                    .resizeFunctionality(new ResizeFunctionality("buildable.resourceful_refinement.property.efficiency", "buildable.resourceful_refinement.property.percent", RefineryAccessPortBlockEntity.BASE_EFFICIENCY, RefineryAccessPortBlockEntity.EFFICIENCY_PER_LAYER))
                    .assembler(new RefineryAssembler())
                    .build());

    /** Size is the number of counterweight ring layers. The pole is always twice as tall as the ring. */
    public static final DeferredHolder<BuildableDefinition, BuildableDefinition> FRACKING_PUMP = BUILDABLES.register("fracking_pump",
            () -> BuildableDefinition.builder(BuildableSizing.vertical(1, 4), BuildableLayout.along(BuildAxis.HEIGHT)
                    .fixed("base", slice("   ", " A ", "   "), slice("   ", " C ", "   "), slice("   ", " C ", "   "))
                    .repeated("pole", slice("   ", " P ", "   "))
                    .repeated("ring", slice("III", "IPI", "III"))
                    .fixed("cap", slice("   ", " N ", "   "))
                    .key('A', CellKind.CONTROLLER)
                    .key('C', CellKind.PROXY) // Brass casing
                    .key('P', CellKind.PROXY) // Metal girder
                    .key('I', CellKind.PROXY) // Industrial iron block
                    .key('N', CellKind.PROXY) // Andesite alloy block
                    .build())
                    .site(new FrackingPumpSite())
                    .frameShape(FrackingPumpShapes.INSTANCE)
                    .modelFront(front -> FrackingPumpOutletBlock.modelLocalToWorld(Direction.SOUTH, front)) // Reversed when facing east or west
                    .resizeFunctionality(new ResizeFunctionality("buildable.resourceful_refinement.property.efficiency", "buildable.resourceful_refinement.property.percent", FrackingPumpOutletBlockEntity.BASE_EFFICIENCY, FrackingPumpOutletBlockEntity.EFFICIENCY_PER_RING))
                    .assembler(new FrackingPumpAssembler())
                    .build());

    /** The lowest layer is level with the Crystal Fissure Bud, which sits directly below the controller. */
    public static final DeferredHolder<BuildableDefinition, BuildableDefinition> DRILL_PYLON = BUILDABLES.register("drill_pylon",
            () -> BuildableDefinition.builder(BuildableSizing.fixed(), BuildableLayout.along(BuildAxis.HEIGHT)
                    .fixed("pylon",
                            slice("L   L", "     ", "     ", "     ", "L   L"),
                            slice("L   L", " ... ", " .A. ", " ... ", "L   L"),
                            slice("L   L", " CCC ", " CGC ", " CCC ", "L   L"),
                            slice("L   L", " CCC ", " KXK ", " CCC ", "L   L"),
                            slice("L   L", " CCC ", " CGC ", " CCC ", "L   L"))
                    .key('A', CellKind.CONTROLLER)
                    .key('L', CellKind.PROXY)     // Metal girder
                    .key('C', CellKind.PROXY)     // Brass casing
                    .key('K', CellKind.KINETIC)   // Brass casing with a shaft input
                    .key('G', CellKind.PROXY)     // Gearbox
                    .key('X', CellKind.KINETIC)   // Gearbox joining the shaft inputs
                    .key('.', CellKind.CLEARANCE) // Room for the drill bit
                    .build())
                    .site(BuildableSite.above(state -> state.is(ModBlocks.CRYSTAL_FISSURE_BUD.get()), "buildable.resourceful_refinement.site.crystal_fissure_bud"))
                    .frameShape((front, offset, size) -> DrillPylonShapes.get(front, offset))
                    .assembler(new DrillPylonAssembler())
                    .build());

    /** Size is the number of coils. */
    public static final DeferredHolder<BuildableDefinition, BuildableDefinition> CYCLOTRON_FORGE = BUILDABLES.register("cyclotron_forge",
            () -> BuildableDefinition.builder(BuildableSizing.horizontal(1, 14), BuildableLayout.along(BuildAxis.DEPTH)
                    .fixed("output_cap", slice("PPP", "PAP", "PPP"))
                    .repeated("coil", slice("SSS", "S.S", "SSS"))
                    .fixed("input_cap", slice("VPV", "PKP", "TPT"))
                    .key('A', CellKind.CONTROLLER)
                    .key('P', CellKind.PROXY)     // Durasteel plating
                    .key('K', CellKind.KINETIC)   // Durasteel plating with a shaft input
                    .key('S', CellKind.PROXY)     // Heavy plate shielding
                    .key('V', CellKind.PROXY)     // Item vault
                    .key('T', CellKind.PROXY)     // Fluid tank
                    .key('.', CellKind.CLEARANCE) // Coil bore
                    .build())
                    .resizeFunctionality(new ResizeFunctionality("buildable.resourceful_refinement.property.coil_length", "buildable.resourceful_refinement.property.number", 1, 1))
                    .assembler(new CyclotronAssembler())
                    .build());
}
