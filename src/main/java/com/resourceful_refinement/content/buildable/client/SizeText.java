package com.resourceful_refinement.content.buildable.client;

import org.jetbrains.annotations.Nullable;
import java.util.stream.IntStream;
import java.util.List;
import com.resourceful_refinement.content.buildable.ResizeFunctionality;
import com.resourceful_refinement.content.buildable.BuildableSize;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.client.gui.toolbar.ToolbarReadout;
import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildablePlacement;
import com.resourceful_refinement.registry.ModBuildables;
import net.minecraft.Util;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;

import java.util.Locale;

/**
 * The size of a buildable in words. By default that is its length in blocks, such as "Height" and "5 blocks". The language
 * file can override both for one buildable, such as "Coils" and "4".
 */
public final class SizeText {
    private SizeText() {}

    public static Component name(BuildablePlacement placement, BuildAxis axis) {
        return text(placement, axis, "name");
    }

    public static Component value(BuildablePlacement placement, BuildAxis axis) {
        return text(placement, axis, "value");
    }

    /** What a size does for the machine, or null if its definition doesn't say. */
    static @Nullable ToolbarReadout readout(BuildableDefinition definition, BuildableSize size) {
        ResizeFunctionality functionality = definition.resizeFunctionality();
        if (functionality == null) return null;
        int largest = ResizeFunctionality.steps(definition.sizing(), definition.sizing().max());
        List<Component> values = IntStream.rangeClosed(0, largest)
                .mapToObj(step -> functionality.format(functionality.base() + step * functionality.increase())).toList();
        return new ToolbarReadout(functionality.name(), values, ResizeFunctionality.steps(definition.sizing(), size));
    }

    private static Component text(BuildablePlacement placement, BuildAxis axis, String part) {
        String suffix = ".size." + axis.name().toLowerCase(Locale.ROOT) + "." + part;
        String own = Util.makeDescriptionId("buildable", ModBuildables.REGISTRY.getKey(placement.definition())) + suffix;
        return Component.translatable(Language.getInstance().has(own) ? own : "gui.resourceful_refinement.build_tool" + suffix,
                placement.size().get(axis), placement.blocksAlong(axis));
    }
}
