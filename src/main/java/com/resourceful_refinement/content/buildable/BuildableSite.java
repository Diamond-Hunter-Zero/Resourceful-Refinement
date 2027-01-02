package com.resourceful_refinement.content.buildable;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Predicate;

/** Where a buildable may stand. Checked when a frame is placed and again when it is completed. */
public interface BuildableSite {
    BuildableSite ANYWHERE = new BuildableSite() {
        @Override
        public boolean isMet(LevelReader level, BlockPos controller) {
            return true;
        }

        @Override
        public Component requirement() {
            return Component.empty();
        }
    };

    boolean isMet(LevelReader level, BlockPos controller);

    /** False if any position will do. */
    default boolean isRestrictive() {
        return this != ANYWHERE;
    }

    /** Shown to the player when the rule isn't met. */
    Component requirement();

    /** The block directly below the controller must match. */
    static BuildableSite above(Predicate<BlockState> block, String requirementKey) {
        return new BuildableSite() {
            @Override
            public boolean isMet(LevelReader level, BlockPos controller) {
                return block.test(level.getBlockState(controller.below()));
            }

            @Override
            public Component requirement() {
                return Component.translatable(requirementKey);
            }
        };
    }
}
