package com.resourceful_refinement.content.drill_pylon;

import com.resourceful_refinement.ResourcefulRefinementMain;
import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.gametest.GameTestHolder;

@GameTestHolder(ResourcefulRefinementMain.MOD_ID)
public final class DrillPylonShapeGameTests {
    private DrillPylonShapeGameTests() {}

    /// Spot checks against literal entries of the hitbox editor export, independent of the rotation code
    @GameTest(template = "empty")
    public static void shapeTableMatchesExport(GameTestHelper helper) {
        requireSame(DrillPylonShapes.get(Direction.NORTH, new Vec3i(-2, -1, -2)), Block.box(6, 0, 6, 13, 16, 13), "NORTH leg");
        requireSame(DrillPylonShapes.get(Direction.EAST, new Vec3i(0, 1, 1)),
                Shapes.or(Block.box(0, 4, 0, 16, 16, 15), Block.box(0, 0, 0, 16, 4, 2)), "EAST (0, 1, 1)");
        requireSame(DrillPylonShapes.get(Direction.NORTH, new Vec3i(0, 0, 0)), Shapes.block(), "cells outside the table");
        // The top diagonal cells must not carry a pillar on their outer corner (a stray box in the original export)
        for (Direction front : Direction.Plane.HORIZONTAL) {
            for (int sx : new int[]{-1, 1}) {
                for (int sz : new int[]{-1, 1}) {
                    double x = sx < 0 ? 0.5 : 15.5, z = sz < 0 ? 0.5 : 15.5;
                    VoxelShape corner = Block.box(x - 0.25, 0, z - 0.25, x + 0.25, 16, z + 0.25);
                    require(!Shapes.joinIsNotEmpty(DrillPylonShapes.get(front, new Vec3i(sx, 3, sz)), corner, BooleanOp.AND),
                            front + ": top diagonal (" + sx + ", 3, " + sz + ") has a pillar on its outer corner");
                }
            }
        }
        helper.succeed();
    }

    /// Assembles a pylon for each front and checks every proxy reports its table shape, for both outline and collision
    @GameTest(template = "empty")
    public static void assembledProxiesUseTableShapes(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Direction front = Direction.NORTH;
        for (int i = 0; i < 4; i++, front = front.getClockWise()) {
            BlockPos head = new BlockPos(8, 2 + i * 8, 8);
            DrillPylonHeadBlockEntity pylon = buildAndAssemble(helper, head, front);
            require(pylon.getFront() == front, "expected front " + front + " but got " + pylon.getFront());

            int proxies = 0;
            for (BlockPos rel : BlockPos.betweenClosed(head.offset(-2, -1, -2), head.offset(2, 3, 2))) {
                BlockPos pos = helper.absolutePos(rel);
                BlockState state = level.getBlockState(pos);
                if (!state.is(ModBlocks.DRILL_PYLON_PROXY.get()) && !state.is(ModBlocks.DRILL_PYLON_KINETIC_PROXY.get())) continue;
                proxies++;
                Vec3i offset = rel.subtract(head);
                VoxelShape expected = DrillPylonShapes.get(front, offset);
                String where = front + " " + offset;
                require(!expected.isEmpty(), "table shape is empty at " + where);
                requireSame(state.getShape(level, pos), expected, "outline at " + where);
                requireSame(state.getCollisionShape(level, pos, CollisionContext.empty()), expected, "collision at " + where);
            }
            require(proxies == 47, front + ": expected 47 proxies but found " + proxies);

            // Real collision query: the outer corner of a leg cell is open, its girder core is solid
            BlockPos leg = helper.absolutePos(head.offset(-2, 0, -2));
            require(level.noCollision(new AABB(leg).deflate(0.45).move(-0.4, 0, -0.4)), front + ": leg corner should be open");
            require(!level.noCollision(new AABB(leg).deflate(0.45)), front + ": leg core should be solid");
        }
        helper.succeed();
    }

    private static DrillPylonHeadBlockEntity buildAndAssemble(GameTestHelper helper, BlockPos head, Direction front) {
        helper.setBlock(head.below(), ModBlocks.CRYSTAL_FISSURE_BUD.get().defaultBlockState());
        ((CrystalFissureBudBlockEntity) helper.getBlockEntity(head.below())).setSourceItem(Items.QUARTZ);
        helper.setBlock(head, ModBlocks.DRILL_PYLON_HEAD.get().defaultBlockState().setValue(DrillPylonHeadBlock.FACING, Direction.DOWN));
        for (int y = DrillPylonHeadBlockEntity.BODY_BOTTOM_Y; y <= DrillPylonHeadBlockEntity.BODY_TOP_Y; y++) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    helper.setBlock(head.offset(dx, y, dz), dx == 0 && dz == 0
                            ? AllBlocks.GEARBOX.getDefaultState() : AllBlocks.BRASS_CASING.getDefaultState());
                }
            }
        }
        for (int y = DrillPylonHeadBlockEntity.LEG_BOTTOM_Y; y <= DrillPylonHeadBlockEntity.LEG_TOP_Y; y++) {
            for (int dx : new int[]{-2, 2}) {
                for (int dz : new int[]{-2, 2}) helper.setBlock(head.offset(dx, y, dz), AllBlocks.METAL_GIRDER.getDefaultState());
            }
        }
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setYRot(front.getOpposite().toYRot());
        DrillPylonHeadBlockEntity pylon = helper.getBlockEntity(head);
        var result = pylon.tryAssemble(player);
        require(result.success(), "the pylon should assemble facing " + front + ": " + result.reason());
        return pylon;
    }

    private static void requireSame(VoxelShape actual, VoxelShape expected, String what) {
        require(!Shapes.joinIsNotEmpty(actual, expected, BooleanOp.NOT_SAME), what + ": expected " + expected.toAabbs() + " but got " + actual.toAabbs());
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new GameTestAssertException(message);
    }
}
