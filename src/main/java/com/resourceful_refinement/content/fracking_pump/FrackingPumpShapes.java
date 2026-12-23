package com.resourceful_refinement.content.fracking_pump;

import com.resourceful_refinement.content.buildable.BuildAxis;
import com.resourceful_refinement.content.buildable.BuildableDefinition;
import com.resourceful_refinement.content.buildable.BuildableSize;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * The shape of an assembled Fracking Pylon and its frame, by offset from the outlet. Only the central column is solid.
 * The counterweight can be aimed at but not touched, and the legs are only for show, as they reach past the pylon's blocks.
 */
public final class FrackingPumpShapes implements BuildableDefinition.FrameShape {
    public static final FrackingPumpShapes INSTANCE = new FrackingPumpShapes();
    private static final int BASE_HEIGHT = 3, POLE_PER_RING = 2;

    private static final VoxelShape POLE = Block.box(1, 0, 1, 15, 16, 15);
    private static final VoxelShape CAP = Block.box(0, 0, 0, 16, 8, 16);
    private static final VoxelShape CAP_ALONG_X = Shapes.or(CAP, Block.box(0, 8, 4, 16, 11, 12));
    private static final VoxelShape CAP_ALONG_Z = Shapes.or(CAP, Block.box(4, 8, 0, 12, 11, 16));
    /**
     * The counterweight is an octagon with a radius of 21 pixels. Its corners are approximated by a few boxes, each given
     * as half its width in x and z. More would fit better, but clutter the outline.
     */
    private static final double[][] COUNTERWEIGHT_BOXES = {{21, 10}, {18, 14}, {14, 18}, {10, 21}};
    private static final Map<Vec3i, VoxelShape> COUNTERWEIGHT = new HashMap<>();

    static {
        VoxelShape whole = Shapes.empty();
        for (double[] box : COUNTERWEIGHT_BOXES) {
            whole = Shapes.or(whole, Shapes.box((8 - box[0]) / 16, 0, (8 - box[1]) / 16, (8 + box[0]) / 16, 1, (8 + box[1]) / 16));
        }
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x == 0 && z == 0) continue;
                COUNTERWEIGHT.put(new Vec3i(x, 0, z), Shapes.join(whole.move(-x, 0, -z), Shapes.block(), BooleanOp.AND).optimize());
            }
        }
    }

    private FrackingPumpShapes() {}

    @Override
    public VoxelShape outline(Direction front, Vec3i offset, BuildableSize size) {
        return outline(front, offset, size.get(BuildAxis.HEIGHT) * POLE_PER_RING);
    }

    @Override
    public VoxelShape collision(Direction front, Vec3i offset, BuildableSize size) {
        return isColumn(offset) ? outline(front, offset, size) : Shapes.empty();
    }

    private static boolean isColumn(Vec3i offset) {
        return offset.getX() == 0 && offset.getZ() == 0;
    }

    private static VoxelShape outline(Direction front, Vec3i offset, int poleHeight) {
        if (!isColumn(offset)) return COUNTERWEIGHT.getOrDefault(new Vec3i(offset.getX(), 0, offset.getZ()), Shapes.block());
        if (offset.getY() < BASE_HEIGHT) return Shapes.block();
        if (offset.getY() < BASE_HEIGHT + poleHeight) return POLE;
        return front.getAxis() == Direction.Axis.Z ? CAP_ALONG_X : CAP_ALONG_Z;
    }

    /** The shape of a proxy block, which is a full block until its controller is known. */
    static VoxelShape forProxy(BlockGetter level, BlockPos pos, boolean collision) {
        if (!(level.getBlockEntity(pos) instanceof FrackingPumpProxyBlockEntity proxy)
                || !(level.getBlockEntity(proxy.getControllerPos()) instanceof FrackingPumpOutletBlockEntity outlet)) return Shapes.block();
        Vec3i offset = new Vec3i(proxy.getDx(), proxy.getDy(), proxy.getDz());
        if (collision && !isColumn(offset)) return Shapes.empty();
        return outline(outlet.getBlockState().getValue(FrackingPumpOutletBlock.FACING), offset, outlet.getPoleHeight());
    }
}
