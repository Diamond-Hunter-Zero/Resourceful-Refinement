package com.resourceful_refinement.client.research;

import com.resourceful_refinement.api.research.ResearchNodeDefinition;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;

/** Places the nodes of a tree in columns, each to the right of everything it needs and level with the middle of its children. */
record ResearchTreeLayout(List<Node> nodes, List<Link> links, int width, int height) {
    static final int NODE_SIZE = 42;
    private static final int COLUMN_SPACING = 132;
    private static final int ROW_SPACING = 82;

    record Node(ResourceLocation id, ResearchNodeDefinition definition, int x, int y) {
        int centreX() {
            return x + NODE_SIZE / 2;
        }

        int centreY() {
            return y + NODE_SIZE / 2;
        }
    }

    record Link(Node parent, Node child) {}

    /** Parents from other trees are left out. The server has already ruled out loops. */
    static ResearchTreeLayout of(SortedMap<ResourceLocation, ResearchNodeDefinition> definitions) {
        Map<ResourceLocation, Integer> columns = new HashMap<>();
        definitions.keySet().forEach(id -> findColumn(id, definitions, columns));

        // A node with several parents sits with the rightmost one
        Map<ResourceLocation, List<ResourceLocation>> children = new HashMap<>();
        List<ResourceLocation> roots = new ArrayList<>();
        definitions.forEach((id, definition) -> definition.parents().stream().filter(definitions::containsKey).max(Comparator.comparing(columns::get))
                .ifPresentOrElse(parent -> children.computeIfAbsent(parent, key -> new ArrayList<>()).add(id), () -> roots.add(id)));
        Map<ResourceLocation, Double> rows = new HashMap<>();
        int nextRow = 0;
        for (ResourceLocation root : roots) nextRow = placeRows(root, children, rows, nextRow);

        Map<ResourceLocation, Node> nodes = new HashMap<>();
        List<Link> links = new ArrayList<>();
        int width = NODE_SIZE, height = NODE_SIZE;
        for (Map.Entry<ResourceLocation, ResearchNodeDefinition> entry : definitions.entrySet()) {
            ResourceLocation id = entry.getKey();
            Node node = new Node(id, entry.getValue(), columns.get(id) * COLUMN_SPACING, (int) Math.round(rows.get(id) * ROW_SPACING));
            nodes.put(id, node);
            width = Math.max(width, node.x + NODE_SIZE);
            height = Math.max(height, node.y + NODE_SIZE);
        }
        definitions.forEach((id, definition) -> definition.parents().stream().filter(nodes::containsKey)
                .forEach(parent -> links.add(new Link(nodes.get(parent), nodes.get(id)))));
        return new ResearchTreeLayout(definitions.keySet().stream().map(nodes::get).toList(), links, width, height);
    }

    private static int findColumn(ResourceLocation id, Map<ResourceLocation, ResearchNodeDefinition> definitions, Map<ResourceLocation, Integer> columns) {
        Integer known = columns.get(id);
        if (known != null) return known;
        int column = definitions.get(id).parents().stream().filter(definitions::containsKey)
                .mapToInt(parent -> findColumn(parent, definitions, columns) + 1).max().orElse(0);
        columns.put(id, column);
        return column;
    }

    /** Gives every leaf below a node its own row, starting from the next free one. Returns the next free row after them. */
    private static int placeRows(ResourceLocation id, Map<ResourceLocation, List<ResourceLocation>> children, Map<ResourceLocation, Double> rows, int nextRow) {
        List<ResourceLocation> below = children.getOrDefault(id, List.of());
        if (below.isEmpty()) {
            rows.put(id, (double) nextRow);
            return nextRow + 1;
        }
        for (ResourceLocation child : below) nextRow = placeRows(child, children, rows, nextRow);
        rows.put(id, (rows.get(below.getFirst()) + rows.get(below.getLast())) / 2);
        return nextRow;
    }
}
