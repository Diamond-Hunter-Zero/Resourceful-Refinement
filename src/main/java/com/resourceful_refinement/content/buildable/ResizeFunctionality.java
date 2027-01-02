package com.resourceful_refinement.content.buildable;

import net.minecraft.network.chat.Component;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Describes a property of a machine that grows with its size, so that players can see what a larger one gives them.
 * It is only a description: the machine still works the property out by itself.
 *
 * @param nameKey   lang key of the property, such as "Efficiency"
 * @param formatKey lang key that turns the value into text, such as "%s%%". Its only argument is the value
 * @param base      the value at the smallest size
 * @param increase  added for every step up in size, on any axis
 */
public record ResizeFunctionality(String nameKey, String formatKey, double base, double increase) {
    public double valueAt(BuildableSizing sizing, BuildableSize size) {
        return base + increase * steps(sizing, size);
    }

    /** How many steps a size is above the smallest. */
    public static int steps(BuildableSizing sizing, BuildableSize size) {
        int steps = 0;
        for (BuildAxis axis : sizing.resizableAxes()) steps += size.get(axis) - sizing.range(axis).min();
        return steps;
    }

    public Component name() {
        return Component.translatable(nameKey);
    }

    /** Shows up to two decimals, and none for a whole number. */
    public Component format(double value) {
        return Component.translatable(formatKey, new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.ROOT)).format(value));
    }
}
