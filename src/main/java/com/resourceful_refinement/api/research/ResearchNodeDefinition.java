package com.resourceful_refinement.api.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * A research node as written in a datapack. Its ID comes from its file path, and what has been unlocked is stored
 * separately in the world save.
 *
 * @param icon    shared, so it must not be changed
 * @param recipes recipes this node locks
 * @param items   items whose recipes this node locks, whatever the recipe type
 * @param costs   what a Research Terminal has to be fed to unlock this node
 */
public record ResearchNodeDefinition(Component title, Component description, ItemStack icon,
                                     List<ResourceLocation> parents, List<ResearchReward> rewards,
                                     List<ResourceLocation> recipes, List<Item> items, List<ResearchCost> costs) {
    public static final Codec<ResearchNodeDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ComponentSerialization.CODEC.fieldOf("title").forGetter(ResearchNodeDefinition::title),
            ComponentSerialization.CODEC.fieldOf("description").forGetter(ResearchNodeDefinition::description),
            ResearchReward.CODEC.xmap(ResearchReward::toStack, stack -> new ResearchReward(stack.getItem(), stack.getCount()))
                    .fieldOf("icon").forGetter(ResearchNodeDefinition::icon),
            ResourceLocation.CODEC.listOf().optionalFieldOf("parents", List.of()).forGetter(ResearchNodeDefinition::parents),
            ResearchReward.CODEC.listOf().optionalFieldOf("rewards", List.of()).forGetter(ResearchNodeDefinition::rewards),
            ResourceLocation.CODEC.listOf().optionalFieldOf("recipes", List.of()).forGetter(ResearchNodeDefinition::recipes),
            BuiltInRegistries.ITEM.byNameCodec().listOf().optionalFieldOf("items", List.of()).forGetter(ResearchNodeDefinition::items),
            ResearchCost.LIST_CODEC.optionalFieldOf("requirements", List.of()).forGetter(ResearchNodeDefinition::costs)
    ).apply(instance, ResearchNodeDefinition::new));

    public ResearchNodeDefinition {
        parents = parents.stream().distinct().toList();
        rewards = List.copyOf(rewards);
        recipes = List.copyOf(recipes);
        items = List.copyOf(items);
        costs = List.copyOf(costs);
    }
}
