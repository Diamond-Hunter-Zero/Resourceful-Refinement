package com.resourceful_refinement.api.research;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Items a player can claim from a Research Terminal once a node is unlocked. */
public record ResearchReward(Item item, int count) {
    public static final int MAX_COUNT = 64;

    public static final Codec<ResearchReward> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(ResearchReward::item),
            Codec.intRange(1, MAX_COUNT).optionalFieldOf("count", 1).forGetter(ResearchReward::count)
    ).apply(instance, ResearchReward::new));

    public ItemStack toStack() {
        return new ItemStack(item, count);
    }
}
