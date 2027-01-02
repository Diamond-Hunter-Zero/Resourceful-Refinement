package com.resourceful_refinement.content.buildable.frame;

import com.resourceful_refinement.content.buildable.BuildableInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

/**
 * Works out how much cladding a frame shows and how hot it is. Only the client uses this, and nothing in it is saved.
 *
 * <p>Every section of the frame gains its first layer of cladding in turn, then every section gains its second. The
 * steps are spread evenly over the weld, so the last one always appears before the frame is complete.
 */
public final class FrameDisplay {
    /** How many layers of cladding there are over the bare skeleton. */
    public static final int LAYERS = 2;
    /** How long new cladding takes to cool, in ticks. */
    private static final float COOLING = 30;
    /** The skeleton being welded only warms up, so that it doesn't outshine new cladding. */
    private static final float WARMTH = 0.4f;
    private static final float COLD = Float.NEGATIVE_INFINITY;

    private @Nullable BuildableInstance shown;
    private int sections = -1;
    private int steps;
    private float progress;
    private float[] cladAt = {};
    private float weldedAt = COLD;

    /** How many steps of cladding are visible at the given progress. */
    public static int steps(float progress, int sections) {
        int all = LAYERS * sections;
        // The small extra keeps an exact boundary from being lost to rounding
        return Mth.clamp((int) (progress * (all + 1) + 1e-4f), 0, all);
    }

    /** Call every frame before reading anything else. Cheap unless the instance has been replaced since. */
    public void update(BuildableInstance instance, int sections, RecipeManager recipes, float time) {
        if (instance == shown && sections == this.sections) return;
        List<SizedIngredient> requirements = instance.requirements(recipes);
        float progress = requirements == null ? 0 : instance.ledger().progress(requirements);
        int steps = steps(progress, sections);

        // A frame that has just come into view or changed size has nothing freshly welded
        boolean welded = shown != null && sections == this.sections && progress > this.progress;
        if (sections != this.sections) {
            cladAt = new float[LAYERS * sections];
            Arrays.fill(cladAt, COLD);
            weldedAt = COLD;
        }
        if (welded) {
            weldedAt = time;
            for (int step = this.steps; step < steps; step++) cladAt[step] = time;
        }
        this.shown = instance;
        this.sections = sections;
        this.progress = progress;
        this.steps = steps;
    }

    /** @param layer counted from 0 */
    public boolean isClad(int section, int layer) {
        return layer * sections + section < steps;
    }

    /** From 1 for cladding that has just appeared to 0 once it has cooled. */
    public float claddingHeat(int section, int layer, float time) {
        return heat(cladAt[layer * sections + section], time);
    }

    /** The heat of the skeleton. Only the section that gains cladding next is ever warm. */
    public float skeletonHeat(int section, float time) {
        return steps < cladAt.length && steps % sections == section ? WARMTH * heat(weldedAt, time) : 0;
    }

    private static float heat(float since, float time) {
        return Mth.clamp(1 - (time - since) / COOLING, 0, 1);
    }
}
