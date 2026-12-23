package com.resourceful_refinement.content.buildable.layout;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableSize;
import net.minecraft.core.Vec3i;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A box that can be resized along every axis. Each axis has one start block, a repeated middle and one end block, so a
 * size of 1 is three blocks across. The controller is the start corner: bottom, front, and lowest X.
 */
public final class VolumeLayout implements BuildableLayout {
    /** Where a cell sits on the box. */
    public enum Region {
        INTERIOR('i'), FACE('f'), EDGE('e'), CORNER('c');

        private final char symbol;

        Region(char symbol) {
            this.symbol = symbol;
        }
    }

    private static final char CONTROLLER_SYMBOL = 'A';

    private final Map<Region, CellKind> kinds;

    public VolumeLayout(CellKind corner, CellKind edge, CellKind face, CellKind interior) {
        kinds = new EnumMap<>(Map.of(Region.CORNER, corner, Region.EDGE, edge, Region.FACE, face, Region.INTERIOR, interior));
        if (kinds.containsValue(CellKind.CONTROLLER)) throw new IllegalArgumentException("The controller is always the start corner");
    }

    @Override
    public Set<BuildAxis> resizableAxes() {
        return EnumSet.allOf(BuildAxis.class);
    }

    @Override
    public List<BuildableCell> cells(BuildableSize size) {
        List<BuildableCell> cells = new ArrayList<>();
        int endX = size.width() + 1, endY = size.height() + 1, endZ = size.depth() + 1;
        for (int y = 0; y <= endY; y++) {
            for (int z = 0; z <= endZ; z++) {
                for (int x = 0; x <= endX; x++) {
                    int boundaries = (x == 0 || x == endX ? 1 : 0) + (y == 0 || y == endY ? 1 : 0) + (z == 0 || z == endZ ? 1 : 0);
                    Region region = Region.values()[boundaries];
                    boolean controller = x == 0 && y == 0 && z == 0;
                    cells.add(new BuildableCell(new Vec3i(x, y, z),
                            controller ? CellKind.CONTROLLER : kinds.get(region),
                            controller ? CONTROLLER_SYMBOL : region.symbol,
                            region.name().toLowerCase(java.util.Locale.ROOT)));
                }
            }
        }
        return List.copyOf(cells);
    }
}
