package com.resourceful_refinement.content.stuffing;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.registry.ModBlockEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * An empty skin that hangs off a pipe opening and is filled with Stuffing. Its back face (opposite {@link #FACING})
 * is the only pipe interface. Once full, {@link StuffingSkinBlockEntity} swaps it for its {@link StuffingSkinType}'s item.
 */
public class StuffingSkinBlock extends DirectionalBlock implements EntityBlock {

    public static final MapCodec<StuffingSkinBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            StuffingSkinType.CODEC.fieldOf("skin").forGetter(StuffingSkinBlock::getSkinType),
            propertiesCodec()
    ).apply(instance, StuffingSkinBlock::new));

    /** The model's boxes, facing north. */
    private static final double[][] BOXES = {
            {3, 3, 14, 13, 13, 16},
            {4, 1, 12, 12, 11, 14},
            {5, 0, 11, 11, 8, 12},
            {5, 0, 12, 11, 1, 15}
    };

    private static final Map<Direction, VoxelShape> SHAPES = Util.make(new EnumMap<>(Direction.class), shapes -> {
        for (Direction facing : Direction.values()) {
            VoxelShape shape = Shapes.empty();
            for (double[] box : BOXES) {
                shape = Shapes.or(shape, rotatedBox(facing, box));
            }
            shapes.put(facing, shape);
        }
    });

    private final StuffingSkinType skinType;

    public StuffingSkinBlock(StuffingSkinType skinType, Properties properties) {
        super(properties);
        this.skinType = skinType;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    /** Turns a north-facing box the same way the blockstate file turns the model. */
    private static VoxelShape rotatedBox(Direction facing, double[] b) {
        return switch (facing) {
            case NORTH -> Block.box(b[0], b[1], b[2], b[3], b[4], b[5]);
            case SOUTH -> Block.box(16 - b[3], b[1], 16 - b[5], 16 - b[0], b[4], 16 - b[2]);
            case EAST -> Block.box(16 - b[5], b[1], b[0], 16 - b[2], b[4], b[3]);
            case WEST -> Block.box(b[2], b[1], 16 - b[3], b[5], b[4], 16 - b[0]);
            case UP -> Block.box(b[0], 16 - b[5], b[1], b[3], 16 - b[2], b[4]);
            case DOWN -> Block.box(b[0], b[2], 16 - b[4], b[3], b[5], 16 - b[1]);
        };
    }

    public StuffingSkinType getSkinType() {
        return skinType;
    }

    /** The only face that connects to pipes: the back of the skin. */
    public static Direction getPipeFace(BlockState state) {
        return state.getValue(FACING).getOpposite();
    }

    @Override
    protected MapCodec<? extends DirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    /** The back goes against whatever was clicked, so clicking a pipe's open end attaches the skin to it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getClickedFace());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    /** {@link StuffingSkinRenderer} draws the model, so that it can swell. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StuffingSkinBlockEntity(ModBlockEntities.STUFFING_SKIN_BE.get(), pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return (lvl, pos, st, be) -> {
            if (be instanceof StuffingSkinBlockEntity skin) {
                if (lvl.isClientSide) {
                    skin.clientTick();
                } else {
                    skin.serverTick();
                }
            }
        };
    }
}
