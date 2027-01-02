package com.resourceful_refinement.client.gui.toolbar;

import net.minecraft.network.chat.Component;

import java.util.List;

/**
 * A small gauge beside a toolbar: a property, its value, and how far along its range that is.
 *
 * @param values every value the gauge can show, lowest first, so that it never changes width
 */
public record ToolbarReadout(Component title, List<Component> values, int current) {
    public ToolbarReadout {
        values = List.copyOf(values);
        if (current < 0 || current >= values.size()) throw new IllegalArgumentException("There is no value " + current + " of " + values.size());
    }

    Component value() {
        return values.get(current);
    }
}
