package com.resourceful_refinement.content.buildable.layout;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableSize;
import net.minecraft.core.Vec3i;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * A layout made of slices stacked along one axis. Fixed sections appear once and repeated sections appear once per
 * unit of size.
 *
 * <p>Slices are drawn as rows of characters. Columns always run along +X. Rows run:
 * <ul>
 *     <li>front to back for {@link BuildAxis#HEIGHT}, with slices stacked bottom to top</li>
 *     <li>top to bottom for {@link BuildAxis#DEPTH}, with slices stacked front to back</li>
 * </ul>
 * A space is not part of the buildable. Every other character must have a {@link Builder#key key}.
 */
public final class SectionedLayout implements BuildableLayout {
    private static final char VOID = ' ';

    private record Section(String name, boolean repeated, List<String[]> slices) {}

    private final BuildAxis axis;
    private final List<Section> sections;
    private final Map<Character, CellKind> key;
    private final Vec3i origin;

    private SectionedLayout(BuildAxis axis, List<Section> sections, Map<Character, CellKind> key) {
        this.axis = axis;
        this.sections = List.copyOf(sections);
        this.key = Map.copyOf(key);
        this.origin = findController();
    }

    @Override
    public Set<BuildAxis> resizableAxes() {
        return sections.stream().anyMatch(Section::repeated) ? Set.of(axis) : Set.of();
    }

    @Override
    public List<BuildableCell> cells(BuildableSize size) {
        List<BuildableCell> cells = new ArrayList<>();
        int along = 0;
        for (Section section : sections) {
            int repeats = section.repeated() ? size.get(axis) : 1;
            for (int i = 0; i < repeats; i++) {
                for (String[] slice : section.slices()) {
                    for (int row = 0; row < slice.length; row++) {
                        for (int column = 0; column < slice[row].length(); column++) {
                            char symbol = slice[row].charAt(column);
                            if (symbol == VOID) continue;
                            cells.add(new BuildableCell(position(along, row, column).subtract(origin), key.get(symbol), symbol, section.name()));
                        }
                    }
                    along++;
                }
            }
        }
        return List.copyOf(cells);
    }

    private Vec3i position(int along, int row, int column) {
        return axis == BuildAxis.HEIGHT ? new Vec3i(column, along, row) : new Vec3i(column, -row, along);
    }

    /** Validates the slices and returns the controller's position. */
    private Vec3i findController() {
        Vec3i controller = null;
        int along = 0;
        boolean seenRepeated = false;
        for (Section section : sections) {
            seenRepeated |= section.repeated();
            for (String[] slice : section.slices()) {
                for (int row = 0; row < slice.length; row++) {
                    for (int column = 0; column < slice[row].length(); column++) {
                        char symbol = slice[row].charAt(column);
                        if (symbol == VOID) continue;
                        CellKind kind = key.get(symbol);
                        if (kind == null) throw new IllegalArgumentException("Section '" + section.name() + "' uses undefined symbol '" + symbol + "'");
                        if (kind != CellKind.CONTROLLER) continue;
                        if (controller != null) throw new IllegalArgumentException("A layout must have exactly one controller");
                        if (seenRepeated) throw new IllegalArgumentException("The controller must come before every repeated section, or resizing would move it");
                        controller = position(along, row, column);
                    }
                }
                along++;
            }
        }
        if (controller == null) throw new IllegalArgumentException("A layout must have exactly one controller");
        return controller;
    }

    public static final class Builder {
        private final BuildAxis axis;
        private final List<Section> sections = new ArrayList<>();
        private final Map<Character, CellKind> key = new HashMap<>();

        Builder(BuildAxis axis) {
            if (axis == BuildAxis.WIDTH) throw new IllegalArgumentException("Sections can only stack along height or depth");
            this.axis = axis;
        }

        /** Adds a section that appears once. Each slice is one block thick. */
        public Builder fixed(String name, String[]... slices) {
            sections.add(new Section(name, false, List.of(slices)));
            return this;
        }

        /** Adds a section that appears once per unit of size. Each slice is one block thick. */
        public Builder repeated(String name, String[]... slices) {
            sections.add(new Section(name, true, List.of(slices)));
            return this;
        }

        public Builder key(char symbol, CellKind kind) {
            if (symbol == VOID) throw new IllegalArgumentException("A space always means 'not part of the buildable'");
            key.put(symbol, kind);
            return this;
        }

        public SectionedLayout build() {
            int rows = -1, columns = -1;
            for (Section section : sections) {
                for (String[] slice : section.slices()) {
                    if (rows == -1) {
                        rows = slice.length;
                        columns = slice[0].length();
                    }
                    if (slice.length != rows) throw new IllegalArgumentException("Section '" + section.name() + "' has a slice with " + slice.length + " rows, expected " + rows);
                    for (String row : slice) {
                        if (row.length() != columns) throw new IllegalArgumentException("Section '" + section.name() + "' has a row of " + row.length() + " columns, expected " + columns);
                    }
                }
            }
            return new SectionedLayout(axis, sections, key);
        }
    }

    public static String[] slice(String... rows) {
        return rows;
    }
}
