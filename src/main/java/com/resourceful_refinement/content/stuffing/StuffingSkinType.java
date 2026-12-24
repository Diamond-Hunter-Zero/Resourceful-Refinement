package com.resourceful_refinement.content.stuffing;

import com.mojang.serialization.Codec;
import com.resourceful_refinement.registry.ModDataComponents;
import com.resourceful_refinement.registry.ModItems;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import java.util.function.Supplier;

/** What a {@link StuffingSkinBlock} turns into once it is full. */
public enum StuffingSkinType implements StringRepresentable {
    PLUSHIE("plushie", () -> ModItems.PLUSHIE_ITEM.toStack()),
    SPORTS_BALL("sports_ball", () -> {
        ItemStack ball = ModItems.SPORTS_BALL.toStack();
        // The skin is textured as a football, so it must not fall back to the item's default (a basketball).
        ball.set(ModDataComponents.BALL_TYPE.get(), StuffingSkinType.FOOTBALL_BALL_TYPE);
        return ball;
    });

    /** {@code ball_type} that the sports ball renderers draw with the football texture. */
    public static final int FOOTBALL_BALL_TYPE = 1;

    public static final Codec<StuffingSkinType> CODEC = StringRepresentable.fromEnum(StuffingSkinType::values);

    private final String name;
    private final Supplier<ItemStack> result;

    StuffingSkinType(String name, Supplier<ItemStack> result) {
        this.name = name;
        this.result = result;
    }

    public ItemStack createResult() {
        return result.get();
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
