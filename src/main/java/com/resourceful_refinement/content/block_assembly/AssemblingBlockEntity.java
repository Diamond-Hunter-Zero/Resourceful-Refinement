package com.resourceful_refinement.content.block_assembly;

import com.resourceful_refinement.api.assembly.AssemblyOperation;
import com.resourceful_refinement.api.assembly.AssemblyResponse;
import com.resourceful_refinement.api.assembly.AssemblyStop;
import com.resourceful_refinement.api.assembly.AssemblyTarget;
import com.resourceful_refinement.content.block_assembly.recipe.BlockAssemblyRecipe;
import com.resourceful_refinement.content.conveyor.StandInBlockEntity;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A block partway through a {@link BlockAssemblyRecipe}. Its progress is saved, and moves along with it. It turns back into the
 * original block if no machine finishes the first step, or the recipe is removed.
 */
public class AssemblingBlockEntity extends BlockEntity implements AssemblyTarget, StandInBlockEntity, IHaveGoggleInformation {
    private final AssemblyStop stop = new AssemblyStop();
    private BlockState original = Blocks.AIR.defaultBlockState();
    @Nullable
    private ResourceLocation recipeId;
    /** Steps done, counting every loop. */
    private int progress;

    public AssemblingBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ASSEMBLING_BLOCK_BE.get(), pos, state);
    }

    void begin(BlockState original, ResourceLocation recipeId) {
        this.original = original;
        this.recipeId = recipeId;
        setChanged();
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, AssemblingBlockEntity assembling) {
        boolean abandoned = assembling.progress == 0 && !assembling.stop.isHeld(level.getGameTime());
        if (abandoned || assembling.recipe() == null) level.setBlock(pos, assembling.original, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Nullable
    private BlockAssemblyRecipe recipe() {
        if (level == null || recipeId == null) return null;
        return level.getRecipeManager().byKey(recipeId)
                .map(holder -> holder.value() instanceof BlockAssemblyRecipe recipe && progress < recipe.totalSteps() ? recipe : null).orElse(null);
    }

    @Override
    public AssemblyResponse test(AssemblyOperation operation) {
        BlockAssemblyRecipe recipe = recipe();
        return recipe == null ? AssemblyResponse.PASS : recipe.step(progress).test(operation);
    }

    @Override
    public void apply(AssemblyOperation operation) {
        BlockAssemblyRecipe recipe = recipe();
        if (recipe == null) return;
        progress++;
        if (progress >= recipe.totalSteps()) {
            level.setBlockAndUpdate(worldPosition, Block.updateFromNeighbourShapes(recipe.result().withPropertiesOf(original), level, worldPosition));
            return;
        }
        setChanged();
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
    }

    public int progress() {
        return progress;
    }

    @Override
    public AssemblyStop assemblyStop() {
        return stop;
    }

    @Override
    public BlockState keptState() {
        return original;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        BlockAssemblyRecipe recipe = recipe();
        if (recipe == null) return false;
        tooltip.add(line("title", recipe.result().getName()));
        tooltip.add(line("progress", progress, recipe.totalSteps()).withStyle(ChatFormatting.GRAY));
        tooltip.add(line("next", recipe.step(progress).describe()).withStyle(ChatFormatting.GOLD));
        return true;
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.literal("     ").append(Component.translatable("goggles.resourceful_refinement.block_assembly." + key, args));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Original", NbtUtils.writeBlockState(original));
        if (recipeId != null) tag.putString("Recipe", recipeId.toString());
        tag.putInt("Progress", progress);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        original = NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), tag.getCompound("Original"));
        recipeId = ResourceLocation.tryParse(tag.getString("Recipe"));
        progress = tag.getInt("Progress");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
