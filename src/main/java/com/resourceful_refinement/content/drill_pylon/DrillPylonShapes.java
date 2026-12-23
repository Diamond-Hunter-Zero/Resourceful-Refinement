package com.resourceful_refinement.content.drill_pylon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/// Per-proxy hitboxes for the assembled Drill Pylon, keyed by offset from the head block.
/// The table is the NORTH-front export from the Blockbench hitbox editor (drill_pylon_hitbox_shapes.java), limited to
/// solid cells and without the export's stray 1x1 pillars on the outer corners of the top diagonal cells; the other fronts are derived by rotating it clockwise about the head's vertical axis.
public final class DrillPylonShapes {
    private static final Map<Vec3i, List<double[]>> NORTH_BOXES = new HashMap<>();
    private static final Map<Direction, Map<Vec3i, VoxelShape>> SHAPES = new EnumMap<>(Direction.class);

    static {
        // The drill bit. It is wider than its block, which works for collision and for aiming at its middle
        cell(0, 0, 0, box(1, 10, 1, 15, 16, 15), box(-5, 4, -1, 21, 10, 17), box(-1, 4, -5, 17, 10, 21), box(-1, -1, 2, 17, 4, 14), box(2, -1, -1, 14, 4, 17), box(3, -6, 3, 13, -1, 13));
        cell(-2, -1, -2, box(6, 0, 6, 13, 16, 13));
        cell(-2, -1, 2, box(6, 0, 3, 13, 16, 10));
        cell(2, -1, -2, box(3, 0, 6, 10, 16, 13));
        cell(2, -1, 2, box(3, 0, 3, 10, 16, 10));
        cell(-2, 0, -2, box(6, 0, 6, 13, 16, 13));
        cell(-2, 0, 2, box(6, 0, 3, 13, 16, 10));
        cell(2, 0, -2, box(3, 0, 6, 10, 16, 13));
        cell(2, 0, 2, box(3, 0, 3, 10, 16, 10));
        cell(-2, 1, -2, box(6, 0, 6, 16, 16, 16));
        cell(-2, 1, 2, box(6, 0, 0, 16, 16, 10));
        cell(-1, 1, -1, box(1, 4, 12, 16, 16, 16), box(3, 4, 10, 10, 16, 12), box(5, 4, 8, 10, 16, 10), box(6, 4, 7, 7, 16, 8), box(7, 4, 6, 8, 16, 8), box(8, 4, 5, 10, 16, 8), box(10, 4, 3, 12, 16, 10), box(10, 4, 10, 12, 16, 12), box(12, 4, 1, 16, 16, 12), box(14, 0, 14, 16, 4, 16));
        cell(-1, 1, 0, box(1, 4, 0, 16, 16, 16), box(14, 0, 0, 16, 4, 16));
        cell(-1, 1, 1, box(1, 4, 0, 16, 16, 4), box(3, 4, 4, 10, 16, 6), box(5, 4, 6, 10, 16, 8), box(6, 4, 8, 7, 16, 9), box(7, 4, 8, 8, 16, 10), box(8, 4, 8, 10, 16, 11), box(10, 4, 4, 12, 16, 6), box(10, 4, 6, 12, 16, 13), box(12, 4, 4, 16, 16, 15), box(14, 0, 0, 16, 4, 2));
        cell(0, 1, -1, box(0, 0, 14, 16, 4, 16), box(0, 4, 1, 16, 16, 12), box(0, 4, 12, 16, 16, 16), box(2, 0, 0, 14, 15, 4), box(2, 0, 4, 14, 4, 14));
        cell(0, 1, 0, box(0, 0, 0, 16, 4, 16), box(0, 4, 0, 16, 16, 16));
        cell(0, 1, 1, box(0, 0, 0, 16, 4, 2), box(0, 4, 0, 16, 16, 4), box(0, 4, 4, 16, 16, 15));
        cell(1, 1, -1, box(0, 0, 14, 2, 4, 16), box(0, 4, 1, 4, 16, 12), box(0, 4, 12, 15, 16, 16), box(4, 4, 3, 6, 16, 10), box(4, 4, 10, 6, 16, 12), box(6, 4, 5, 8, 16, 8), box(6, 4, 8, 11, 16, 10), box(6, 4, 10, 13, 16, 12), box(8, 4, 6, 9, 16, 8), box(9, 4, 7, 10, 16, 8));
        cell(1, 1, 0, box(0, 0, 0, 2, 4, 16), box(0, 4, 0, 15, 16, 16));
        cell(1, 1, 1, box(0, 0, 0, 2, 4, 2), box(0, 4, 0, 15, 16, 4), box(0, 4, 4, 4, 16, 15), box(4, 4, 4, 6, 16, 6), box(4, 4, 6, 6, 16, 13), box(6, 4, 4, 13, 16, 6), box(6, 4, 6, 11, 16, 8), box(6, 4, 8, 8, 16, 11), box(8, 4, 8, 9, 16, 10), box(9, 4, 8, 10, 16, 9));
        cell(2, 1, -2, box(0, 0, 6, 10, 16, 16));
        cell(2, 1, 2, box(0, 0, 0, 10, 16, 10));
        cell(-2, 2, -2, box(6, 0, 6, 16, 16, 16));
        cell(-2, 2, 2, box(6, 0, 0, 16, 16, 10));
        cell(-1, 2, -1, box(1, 0, 12, 16, 16, 16), box(3, 0, 10, 10, 16, 12), box(5, 0, 8, 10, 16, 10), box(6, 0, 7, 7, 16, 8), box(7, 0, 6, 8, 16, 8), box(8, 0, 5, 10, 16, 8), box(10, 0, 3, 12, 16, 10), box(10, 0, 10, 12, 16, 12), box(12, 0, 1, 16, 16, 12));
        cell(-1, 2, 0, box(1, 0, 0, 16, 16, 16));
        cell(-1, 2, 1, box(1, 0, 0, 16, 16, 4), box(3, 0, 4, 10, 16, 6), box(5, 0, 6, 10, 16, 8), box(6, 0, 8, 7, 16, 9), box(7, 0, 8, 8, 16, 10), box(8, 0, 8, 10, 16, 11), box(10, 0, 4, 12, 16, 6), box(10, 0, 6, 12, 16, 13), box(12, 0, 4, 16, 16, 15));
        cell(0, 2, -1, box(0, 0, 1, 16, 16, 12), box(0, 0, 12, 16, 16, 16));
        cell(0, 2, 0, box(0, 0, 0, 16, 16, 16));
        cell(0, 2, 1, box(0, 0, 0, 16, 16, 4), box(0, 0, 4, 16, 16, 15), box(1, 1, 15, 15, 15, 16));
        cell(1, 2, -1, box(0, 0, 1, 4, 16, 12), box(0, 0, 12, 15, 16, 16), box(4, 0, 3, 6, 16, 10), box(4, 0, 10, 6, 16, 12), box(6, 0, 5, 8, 16, 8), box(6, 0, 8, 11, 16, 10), box(6, 0, 10, 13, 16, 12), box(8, 0, 6, 9, 16, 8), box(9, 0, 7, 10, 16, 8));
        cell(1, 2, 0, box(0, 0, 0, 15, 16, 16));
        cell(1, 2, 1, box(0, 0, 0, 15, 16, 4), box(0, 0, 4, 4, 16, 15), box(4, 0, 4, 6, 16, 6), box(4, 0, 6, 6, 16, 13), box(6, 0, 4, 13, 16, 6), box(6, 0, 6, 11, 16, 8), box(6, 0, 8, 8, 16, 11), box(8, 0, 8, 9, 16, 10), box(9, 0, 8, 10, 16, 9));
        cell(2, 2, -2, box(0, 0, 6, 10, 16, 16));
        cell(2, 2, 2, box(0, 0, 0, 10, 16, 10));
        cell(-2, 3, -2, box(7, 0, 7, 16, 16, 16));
        cell(-2, 3, 2, box(7, 0, 0, 16, 16, 9));
        cell(-1, 3, -1, box(1, 0, 12, 16, 11, 16), box(3, 0, 10, 10, 11, 12), box(5, 0, 8, 10, 11, 10), box(5, 11, 12, 16, 15, 16), box(6, 0, 7, 7, 11, 8), box(7, 0, 6, 8, 11, 8), box(8, 0, 5, 10, 11, 8), box(10, 0, 3, 12, 11, 10), box(10, 0, 10, 12, 15, 12), box(12, 0, 1, 16, 11, 12), box(12, 11, 5, 16, 15, 12));
        cell(-1, 3, 0, box(1, 0, 0, 16, 11, 16), box(5, 11, 0, 16, 15, 16));
        cell(-1, 3, 1, box(1, 0, 0, 16, 11, 4), box(3, 0, 4, 10, 11, 6), box(5, 0, 6, 10, 11, 8), box(5, 11, 0, 16, 15, 4), box(6, 0, 8, 7, 11, 9), box(7, 0, 8, 8, 11, 10), box(8, 0, 8, 10, 11, 11), box(10, 0, 4, 12, 15, 6), box(10, 0, 6, 12, 11, 13), box(12, 0, 4, 16, 11, 15), box(12, 11, 4, 16, 15, 11));
        cell(0, 3, -1, box(0, 0, 1, 16, 11, 12), box(0, 0, 12, 16, 11, 16), box(0, 11, 5, 16, 15, 12), box(0, 11, 12, 16, 15, 16));
        cell(0, 3, 0, box(0, 0, 0, 16, 11, 16), box(0, 11, 0, 16, 15, 16), box(0, 15, 0, 16, 16, 16));
        cell(0, 3, 1, box(0, 0, 0, 16, 11, 4), box(0, 0, 4, 16, 11, 15), box(0, 11, 0, 16, 15, 4), box(0, 11, 4, 16, 15, 11));
        cell(1, 3, -1, box(0, 0, 1, 4, 11, 12), box(0, 0, 12, 15, 11, 16), box(0, 11, 5, 4, 15, 12), box(0, 11, 12, 11, 15, 16), box(4, 0, 3, 6, 11, 10), box(4, 0, 10, 6, 15, 12), box(6, 0, 5, 8, 11, 8), box(6, 0, 8, 11, 11, 10), box(6, 0, 10, 13, 11, 12), box(8, 0, 6, 9, 11, 8), box(9, 0, 7, 10, 11, 8));
        cell(1, 3, 0, box(0, 0, 0, 15, 11, 16), box(0, 11, 0, 11, 15, 16));
        cell(1, 3, 1, box(0, 0, 0, 15, 11, 4), box(0, 0, 4, 4, 11, 15), box(0, 11, 0, 11, 15, 4), box(0, 11, 4, 4, 15, 11), box(4, 0, 4, 6, 15, 6), box(4, 0, 6, 6, 11, 13), box(6, 0, 4, 13, 11, 6), box(6, 0, 6, 11, 11, 8), box(6, 0, 8, 8, 11, 11), box(8, 0, 8, 9, 11, 10), box(9, 0, 8, 10, 11, 9));
        cell(2, 3, -2, box(0, 0, 7, 9, 16, 16));
        cell(2, 3, 2, box(0, 0, 0, 9, 16, 9));

        Map<Vec3i, List<double[]>> boxes = NORTH_BOXES;
        for (Direction front = Direction.NORTH; !SHAPES.containsKey(front); front = front.getClockWise()) {
            Map<Vec3i, VoxelShape> shapes = new HashMap<>();
            boxes.forEach((offset, list) -> shapes.put(offset, list.stream()
                    .map(b -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]))
                    .reduce(Shapes.empty(), Shapes::or)
                    .optimize()));
            SHAPES.put(front, Map.copyOf(shapes));
            boxes = rotateClockwise(boxes);
        }
    }

    private DrillPylonShapes() {}

    /// The hitbox of the proxy at `offset` from the head of a pylon assembled with the given front, or a full block for
    /// cells outside the table.
    public static VoxelShape get(Direction front, Vec3i offset) {
        Map<Vec3i, VoxelShape> shapes = SHAPES.get(front);
        return shapes == null ? Shapes.block() : shapes.getOrDefault(offset, Shapes.block());
    }

    /// The hitbox for a Drill Pylon proxy block at `pos`, falling back to a full block until its controller data is known.
    public static VoxelShape forProxy(BlockGetter level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        if (be instanceof DrillPylonProxyBlockEntity proxy && proxy.getFront() != null) {
            return get(proxy.getFront(), new Vec3i(proxy.getDx(), proxy.getDy(), proxy.getDz()));
        }
        if (be instanceof DrillPylonKineticProxyBlockEntity proxy && proxy.getFront() != null) {
            return get(proxy.getFront(), new Vec3i(proxy.getDx(), proxy.getDy(), proxy.getDz()));
        }
        return Shapes.block();
    }

    private static void cell(int dx, int dy, int dz, double[]... boxes) {
        NORTH_BOXES.put(new Vec3i(dx, dy, dz), List.of(boxes));
    }

    private static double[] box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new double[]{x1, y1, z1, x2, y2, z2};
    }

    /// Quarter turn clockwise seen from above: offset (x, z) -> (-z, x), and in-block pixels x' = 16 - z, z' = x.
    private static Map<Vec3i, List<double[]>> rotateClockwise(Map<Vec3i, List<double[]>> boxes) {
        Map<Vec3i, List<double[]>> rotated = new HashMap<>();
        boxes.forEach((o, list) -> {
            List<double[]> out = new ArrayList<>(list.size());
            for (double[] b : list) out.add(box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]));
            rotated.put(new Vec3i(-o.getZ(), o.getY(), o.getX()), out);
        });
        return rotated;
    }
}
