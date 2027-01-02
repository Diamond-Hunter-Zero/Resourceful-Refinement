package com.resourceful_refinement.content.manifold;

import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.resourceful_refinement.api.assembly.AssemblyStop;
import com.resourceful_refinement.api.assembly.AssemblyTarget;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.resourceful_refinement.utilities.heating.ExtendedHeatCondition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Any machine can change a Manifold at any time, as long as that makes a difference. It never waits for one that is short of supplies. */
public class ManifoldBlockEntity extends BlockEntity implements AssemblyTarget {
    /** What filling or stamping uses, in mB. */
    public static final int FLUID_AMOUNT = 1000;
    private static final String NBT_ASSEMBLY_RECORD = "AssemblyRecord";

    private ManifoldAssemblyRecord assemblyRecord = ManifoldAssemblyRecord.EMPTY;
    private final AssemblyStop assemblyStop = new AssemblyStop();

    public ManifoldBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.MANIFOLD_BE.get(), pos, state);
    }

    public ManifoldAssemblyRecord assemblyRecord() {
        return assemblyRecord;
    }

    @Override
    public AssemblyStop assemblyStop() {
        return assemblyStop;
    }

    @Override
    public AssemblyResponse test(AssemblyOperation operation) {
        ManifoldAssemblyAction action = actionFor(operation);
        if (action == null || action.apply(assemblyRecord) == assemblyRecord) return AssemblyResponse.PASS;
        return switch (operation) {
            case AssemblyOperation.Fill ignored -> AssemblyResponse.useFluid(FLUID_AMOUNT);
            case AssemblyOperation.Deploy ignored -> AssemblyResponse.useItems(1);
            case AssemblyOperation.Stamp stamp when hasEnough(stamp.fluid()) -> AssemblyResponse.useFluid(FLUID_AMOUNT);
            case AssemblyOperation.Stamp ignored -> AssemblyResponse.useItems(1);
            case AssemblyOperation.Charge ignored -> AssemblyResponse.charge(1);
            default -> AssemblyResponse.ACCEPT;
        };
    }

    @Override
    public void apply(AssemblyOperation operation) {
        ManifoldAssemblyAction action = actionFor(operation);
        if (action != null) applyAssemblyAction(action);
    }

    /** What an operation does to this Manifold, or null if the machine doesn't have what it needs. */
    @Nullable
    private ManifoldAssemblyAction actionFor(AssemblyOperation operation) {
        Direction face = ManifoldBlock.localFace(getBlockState(), operation.side());
        return switch (operation) {
            case AssemblyOperation.Press ignored -> new ManifoldAssemblyAction.Indent(face);
            case AssemblyOperation.Saw ignored -> new ManifoldAssemblyAction.Etching();
            case AssemblyOperation.Fill fill -> hasEnough(fill.fluid()) ? new ManifoldAssemblyAction.Fill(idOf(fill.fluid())) : null;
            case AssemblyOperation.Deploy deploy -> deploy.item().isEmpty() ? null : new ManifoldAssemblyAction.Embedding(face, idOf(deploy.item()));
            case AssemblyOperation.Stamp stamp -> {
                boolean usesFluid = hasEnough(stamp.fluid());
                if (stamp.stamp().isEmpty() || !usesFluid && stamp.medium().isEmpty()) yield null;
                yield new ManifoldAssemblyAction.Stamp(face, idOf(stamp.stamp()), usesFluid ? idOf(stamp.fluid()) : idOf(stamp.medium()));
            }
            case AssemblyOperation.Heat heat -> heat.heat() == ExtendedHeatCondition.NONE ? null : new ManifoldAssemblyAction.Temperature(heat.heat());
            case AssemblyOperation.Charge ignored -> new ManifoldAssemblyAction.Charge();
        };
    }

    private static boolean hasEnough(FluidStack fluid) {
        return fluid.getAmount() >= FLUID_AMOUNT;
    }

    private static ResourceLocation idOf(FluidStack fluid) {
        return BuiltInRegistries.FLUID.getKey(fluid.getFluid());
    }

    private static ResourceLocation idOf(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem());
    }

    /** Applies an action once and synchronizes the changed record to nearby clients. */
    public boolean applyAssemblyAction(ManifoldAssemblyAction action) {
        ManifoldAssemblyRecord next = action.apply(assemblyRecord);
        if (next == assemblyRecord) {
            return false;
        }
        assemblyRecord = next;
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put(NBT_ASSEMBLY_RECORD, assemblyRecord.save());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        assemblyRecord = tag.contains(NBT_ASSEMBLY_RECORD)
                ? ManifoldAssemblyRecord.load(tag.getCompound(NBT_ASSEMBLY_RECORD))
                : ManifoldAssemblyRecord.EMPTY;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
