package com.resourceful_refinement.api.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.Collection;
import java.util.Comparator;

/** How a folder of research nodes is presented, as written in its {@code _tree.json}. */
public record ResearchTreeDefinition(Component name, Component description, Item icon) {
    public static final Codec<ResearchTreeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("name").forGetter(ResearchTreeDefinition::name),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(ResearchTreeDefinition::description),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("icon").forGetter(ResearchTreeDefinition::icon)
    ).apply(instance, ResearchTreeDefinition::new));

    /** Used for a folder without a {@code _tree.json}. */
    public static ResearchTreeDefinition unnamed(ResourceLocation id) {
        return new ResearchTreeDefinition(Component.literal(id.toString()), Component.empty(), Items.BOOK);
    }

    /** The deepest named folder holding a node, or its top folder if none of them are named. */
    public static ResourceLocation treeOf(ResourceLocation node, Collection<ResourceLocation> trees) {
        String path = node.getPath();
        return trees.stream()
                .filter(tree -> tree.getNamespace().equals(node.getNamespace()) && path.startsWith(tree.getPath() + "/"))
                .max(Comparator.comparingInt(tree -> tree.getPath().length()))
                .orElseGet(() -> node.withPath(path.split("/", 2)[0]));
    }
}
