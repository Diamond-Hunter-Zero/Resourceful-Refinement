package com.resourceful_refinement.content.hessian_sack;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Lays small copies of the sack's items in its opening. The sack itself is a normal block model. */
public class HessianSackRenderer implements BlockEntityRenderer<HessianSackBlockEntity> {
    /** The bottom of the opening in the block model, in pixels. The rim is at 16, so the whole pile has to fit in 1 pixel. */
    private static final float FLOOR = 15;
    private static final float ITEM_SCALE = 0.33f;
    /** How thick a lying item is, in pixels. Blocks show this much, and the rest of them is hidden in the sack. */
    private static final float THICKNESS = ITEM_SCALE;
    /** The size of a full block in pixels. Blocks are half size in the FIXED context. */
    private static final float BLOCK_SIZE = 16 * ITEM_SCALE * 0.5f;
    /** Raises each item a hair above the previous one, so that overlapping items don't flicker. */
    private static final float OVERLAP_STEP = 0.02f;
    /** Small enough to keep the items recognisable. */
    private static final float MAX_YAW = 35;
    private static final int VIEW_DISTANCE = 32;

    /** Where one item of the pile lies, in pixels from the middle of the sack, and how it is turned. */
    private record Spot(float x, float z, int layer, float yaw) {}

    /**
     * A grid covering the floor of the opening, then a row along the middle that lies on it. They are listed in the
     * order they are filled: from near the middle, and keeping copies of the same item apart as the stacks take turns.
     */
    private static final List<Spot> SPOTS = new ArrayList<>();
    static {
        RandomSource random = RandomSource.create(4);
        int[][] base = {{1, 0}, {2, 1}, {0, 1}, {3, 0}, {3, 1}, {0, 0}, {2, 0}, {1, 1}};
        for (int[] cell : base) addSpot(random, (cell[0] - 1.5f) * 2.8f, (cell[1] - 0.5f) * 3.8f, 0);
        for (int column : new int[]{0, 3, 1, 2}) addSpot(random, (column - 1.5f) * 2.8f, 0, 1);
    }

    private final ItemRenderer itemRenderer;

    public HessianSackRenderer(BlockEntityRendererProvider.Context context) {
        itemRenderer = context.getItemRenderer();
    }

    private static void addSpot(RandomSource random, float x, float z, int layer) {
        SPOTS.add(new Spot(x, z, layer, (random.nextFloat() * 2 - 1) * MAX_YAW));
    }

    @Override
    public void render(HessianSackBlockEntity sack, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> pile = HessianSackPile.of(sack);
        if (pile.isEmpty()) return;
        pose.pushPose();
        pose.translate(0.5, 0, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(180 - sack.getBlockState().getValue(HessianSackBlock.FACING).toYRot()));
        for (int i = 0; i < Math.min(pile.size(), SPOTS.size()); i++) {
            ItemStack stack = pile.get(i);
            Spot spot = SPOTS.get(i);
            BakedModel model = itemRenderer.getModel(stack, sack.getLevel(), null, i);
            float top = FLOOR + (spot.layer + 1) * THICKNESS + (i + 1) * OVERLAP_STEP;
            float centre = top - (model.isGui3d() ? (blockHeight(stack) - 0.5f) * BLOCK_SIZE : THICKNESS / 2);

            pose.pushPose();
            pose.translate(spot.x / 16, centre / 16, spot.z / 16);
            pose.mulPose(Axis.YP.rotationDegrees(spot.yaw));
            if (!model.isGui3d()) pose.mulPose(Axis.XP.rotationDegrees(90)); // lie down
            pose.scale(ITEM_SCALE, ITEM_SCALE, ITEM_SCALE);
            itemRenderer.render(stack, ItemDisplayContext.FIXED, false, pose, buffers, light, overlay, model);
            pose.popPose();
        }
        pose.popPose();
    }

    /** How high the block reaches, from 0 to 1, so that low ones like slabs and carpets don't sink out of sight. */
    private static float blockHeight(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return 1;
        VoxelShape shape = item.getBlock().defaultBlockState().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
        return shape.isEmpty() ? 1 : (float) Math.min(1, shape.max(Direction.Axis.Y));
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
