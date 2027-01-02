package com.resourceful_refinement.content.buildable;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.content.buildable.frame.BuildableLedger;
import com.resourceful_refinement.content.buildable.recipe.BuildableCosts;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.attachment.IAttachmentHolder;
import net.neoforged.neoforge.attachment.IAttachmentSerializer;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * One placed buildable. A frame's core holds this directly. While assembled, it is attached to the machine's controller.
 *
 * @param id kept as an ID so that a frame outlives its definition, for example when an addon is removed
 */
public record BuildableInstance(ResourceLocation id, BuildableSize size, Direction front, BuildableLedger ledger) {
    public static BuildableInstance create(BuildableDefinition definition, BuildableSize size, Direction front) {
        return new BuildableInstance(ModBuildables.REGISTRY.getKey(definition), size, front, new BuildableLedger());
    }

    /** Shares this instance's ledger. */
    public BuildableInstance resized(BuildableSize size) {
        return new BuildableInstance(id, size, front, ledger);
    }

    /** Shares this instance's ledger. */
    public BuildableInstance facing(Direction front) {
        return new BuildableInstance(id, size, front, ledger);
    }

    public @Nullable BuildableDefinition definition() {
        return ModBuildables.REGISTRY.get(id);
    }

    /** What this buildable needs in total, or null if its definition or cost recipe is missing. */
    public @Nullable List<SizedIngredient> requirements(RecipeManager recipes) {
        BuildableDefinition definition = definition();
        if (definition == null) return null;
        return BuildableCosts.find(recipes, definition).map(recipe -> recipe.requirements(size)).orElse(null);
    }

    public CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.putString("Id", id.toString());
        tag.put("Size", BuildableSize.CODEC.encodeStart(NbtOps.INSTANCE, size).getOrThrow());
        tag.putString("Front", front.getSerializedName());
        tag.put("Ledger", ledger.save(registries));
        return tag;
    }

    /** Returns null if the tag doesn't describe a buildable. */
    public static @Nullable BuildableInstance load(CompoundTag tag, HolderLookup.Provider registries) {
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("Id"));
        Direction front = Direction.byName(tag.getString("Front"));
        if (id == null || tag.getString("Id").isEmpty() || front == null || front.getAxis().isVertical()) return null;
        BuildableSize size = BuildableSize.CODEC.parse(NbtOps.INSTANCE, tag.get("Size") == null ? new CompoundTag() : tag.get("Size"))
                .resultOrPartial(error -> ResourcefulRefinementMain.LOGGER.warn("[Buildables] Unreadable size: {}", error))
                .orElse(BuildableSize.ONE);
        BuildableDefinition definition = ModBuildables.REGISTRY.get(id);
        if (definition != null) size = definition.sizing().clamp(size);
        return new BuildableInstance(id, size, front, BuildableLedger.load(tag.getList("Ledger", Tag.TAG_COMPOUND), registries));
    }

    public static final class AttachmentSerializer implements IAttachmentSerializer<CompoundTag, BuildableInstance> {
        @Override
        public BuildableInstance read(IAttachmentHolder holder, CompoundTag tag, HolderLookup.Provider registries) {
            return load(tag, registries);
        }

        @Override
        public CompoundTag write(BuildableInstance instance, HolderLookup.Provider registries) {
            return instance.save(registries);
        }
    }
}
