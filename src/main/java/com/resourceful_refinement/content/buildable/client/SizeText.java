package com.resourceful_refinement.content.buildable.client;

import net.minecraft.core.Direction;
import net.minecraft.core.BlockPos;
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

    /** The smallest and largest size in one direction, such as "Height 3-8". */
    public static Component range(BuildableDefinition definition, BuildAxis axis) {
        BuildablePlacement smallest = new BuildablePlacement(definition, definition.sizing().min(), Direction.NORTH, BlockPos.ZERO), largest = smallest.resized(definition.sizing().max());
        boolean named = Language.getInstance().has(ownKey(smallest, axis, "value"));
        return Component.translatable("gui.resourceful_refinement.build_tool.size.range", name(smallest, axis),
                named ? value(smallest, axis) : smallest.blocksAlong(axis), named ? value(largest, axis) : largest.blocksAlong(axis));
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
        String own = ownKey(placement, axis, part);
        return Component.translatable(Language.getInstance().has(own) ? own : "gui.resourceful_refinement.build_tool" + suffix(axis, part),
                placement.size().get(axis), placement.blocksAlong(axis));
    }

    /** What a buildable can define to describe its size in its own words. */
    private static String ownKey(BuildablePlacement placement, BuildAxis axis, String part) {
        return Util.makeDescriptionId("buildable", ModBuildables.REGISTRY.getKey(placement.definition())) + suffix(axis, part);
    }

    private static String suffix(BuildAxis axis, String part) {
        return ".size." + axis.name().toLowerCase(Locale.ROOT) + "." + part;
    }
}
