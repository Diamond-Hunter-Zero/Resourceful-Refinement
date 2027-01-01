package com.resourceful_refinement.client.ct;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * Covers a connected surface in a mix of small, medium and large (2x2 block) tiles, like the dark metal panels in
 * Portal. Smooth 3D noise picks the sizes, so they gather into horizontal bands that carry on around corners.
 *
 * <p>The result depends only on position and neighbours. Large tiles sit on a fixed grid of even coordinates, which
 * keeps each one inside a single chunk section: any edit that changes a tile also rebuilds all of it.
 *
 * <p>Sheets are built by tools/generate_mixed_tile_texture.py.
 */
public class MixedTileCTBehaviour extends ConnectedTextureBehaviour.Base {

    private static final int SMALL = 2;
    private static final int MEDIUM = 5;

    /** Noise cell size in blocks. The short vertical period is what makes the bands. */
    private static final float HORIZONTAL_PERIOD = 8;
    private static final float VERTICAL_PERIOD = 3;
    private static final float JITTER = 0.6f;

    /** The neighbours that complete a large tile, indexed by (right half ? 1 : 0) + (top half ? 2 : 0). */
    private static final ContextRequirement[] REST_OF_LARGE_TILE = {
            ContextRequirement.builder().up().right().topRight().build(),
            ContextRequirement.builder().up().left().topLeft().build(),
            ContextRequirement.builder().down().right().bottomRight().build(),
            ContextRequirement.builder().down().left().bottomLeft().build()
    };

    public static final CTType TYPE = new CTType() {
        private final ResourceLocation id =
                ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "mixed_tile");

        @Override
        public ResourceLocation getId() {
            return id;
        }

        @Override
        public int getSheetSize() {
            return 3;
        }

        /** Unused: {@link #buildContext} picks its own neighbours for each block. */
        @Override
        public ContextRequirement getContextRequirement() {
            return REST_OF_LARGE_TILE[0];
        }

        @Override
        public int getTextureIndex(CTContext context) {
            return ((TileContext) context).index;
        }
    };

    private static final class TileContext extends CTContext {
        private final int index;

        private TileContext(int index) {
            this.index = index;
        }
    }

    private final CTSpriteShiftEntry shift;
    private final float largeThreshold;
    private final float mediumThreshold;

    /** Sizes run from small at noise 0 to large at noise 1; lower thresholds give more of that size. */
    public MixedTileCTBehaviour(CTSpriteShiftEntry shift, float largeThreshold, float mediumThreshold) {
        this.shift = shift;
        this.largeThreshold = largeThreshold;
        this.mediumThreshold = mediumThreshold;
    }

    @Override
    public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
        return shift;
    }

    @Override
    public CTContext buildContext(BlockAndTintGetter reader, BlockPos pos, BlockState state, Direction face,
                                  ContextRequirement requirement) {
        int cellX = pos.getX() & ~1;
        int cellY = pos.getY() & ~1;
        int cellZ = pos.getZ() & ~1;
        float size = noise(cellX / HORIZONTAL_PERIOD, cellY / VERTICAL_PERIOD, cellZ / HORIZONTAL_PERIOD);

        if (size + jitter(cellX, cellY, cellZ, 1) > largeThreshold) {
            // The same texture axes as super.buildContext
            Direction right = getRightDirection(reader, pos, state, face);
            Direction up = getUpDirection(reader, pos, state, face);
            if (face.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
                right = right.getOpposite();
            }
            if (face == Direction.DOWN) {
                right = right.getOpposite();
                up = up.getOpposite();
            }
            int column = isFarHalf(pos, right) ? 1 : 0;
            int row = isFarHalf(pos, up) ? 0 : 1;
            CTContext context = super.buildContext(reader, pos, state, face, REST_OF_LARGE_TILE[column + 2 * (1 - row)]);
            // A corner is only set when both of its sides connect too
            if (context.topLeft || context.topRight || context.bottomLeft || context.bottomRight) {
                return new TileContext(column + 3 * row);
            }
        }
        return new TileContext(size + jitter(pos.getX(), pos.getY(), pos.getZ(), 2) > mediumThreshold ? MEDIUM : SMALL);
    }

    /** Whether the block is in the half of its 2x2 cell that lies towards the given direction. */
    private static boolean isFarHalf(BlockPos pos, Direction direction) {
        boolean odd = (pos.get(direction.getAxis()) & 1) == 1;
        return odd == (direction.getAxisDirection() == Direction.AxisDirection.POSITIVE);
    }

    private static float jitter(int x, int y, int z, int salt) {
        return (hash(x, y, z, salt) - 0.5f) * JITTER;
    }

    /** Trilinear value noise in [0, 1). */
    private static float noise(float x, float y, float z) {
        int x0 = Mth.floor(x);
        int y0 = Mth.floor(y);
        int z0 = Mth.floor(z);
        return (float) Mth.lerp3(smooth(x - x0), smooth(y - y0), smooth(z - z0),
                hash(x0, y0, z0, 0), hash(x0 + 1, y0, z0, 0), hash(x0, y0 + 1, z0, 0), hash(x0 + 1, y0 + 1, z0, 0),
                hash(x0, y0, z0 + 1, 0), hash(x0 + 1, y0, z0 + 1, 0), hash(x0, y0 + 1, z0 + 1, 0), hash(x0 + 1, y0 + 1, z0 + 1, 0));
    }

    private static float smooth(float t) {
        return t * t * (3 - 2 * t);
    }

    /** Uniform value in [0, 1) for a position. */
    private static float hash(int x, int y, int z, int salt) {
        long h = x * 0x9E3779B97F4A7C15L + y * 0xC2B2AE3D27D4EB4FL + z * 0x165667B19E3779F9L + salt * 0x27D4EB2F165667C5L;
        h = (h ^ h >>> 33) * 0xFF51AFD7ED558CCDL;
        h = (h ^ h >>> 33) * 0xC4CEB9FE1A85EC53L;
        return ((h ^ h >>> 33) >>> 40) * 0x1p-24f;
    }
}
