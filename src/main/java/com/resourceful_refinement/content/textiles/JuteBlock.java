package com.resourceful_refinement.content.textiles;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.SugarCaneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;

/**
 * A plant that grows up to three blocks tall, at the same speed as sugar cane. It extends {@link SugarCaneBlock}
 * because that is how Create's Mechanical Saw and Harvester recognise plants they can cut.
 */
public class JuteBlock extends SugarCaneBlock implements BonemealableBlock {
    public static final MapCodec<SugarCaneBlock> CODEC = simpleCodec(JuteBlock::new);
    public static final EnumProperty<JutePart> PART = EnumProperty.create("part", JutePart.class);
    public static final int MAX_HEIGHT = 3;
    private static final int MAX_AGE = 15;
    /** A bee's visit is worth an eighth of the plant's full growth, the same share it gives to wheat. */
    private static final int BEE_GROWTH = 4;

    /** Ground that Jute stays alive on. Seeds can only be planted on farmland, but wild Jute grows on open ground. */
    public static final TagKey<Block> GROWS_ON = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(ResourcefulRefinementMain.MOD_ID, "jute_grows_on"));

    public JuteBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(PART, JutePart.SINGLE));
    }

    @Override
    public MapCodec<SugarCaneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(PART);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState ground = context.getLevel().getBlockState(context.getClickedPos().below());
        return ground.getBlock() instanceof FarmBlock ? withPart(defaultBlockState(), context.getLevel(), context.getClickedPos()) : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        if (below.is(this)) return true;
        TriState soilDecision = below.canSustainPlant(level, pos.below(), Direction.UP, state);
        return soilDecision.isDefault() ? below.is(GROWS_ON) : soilDecision.isTrue();
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!hasRoomToGrow(level, pos) || !CommonHooks.canCropGrow(level, pos, state, true)) return;
        if (advanceGrowth(level, pos, state, 1)) {
            CommonHooks.fireCropGrowPost(level, pos.above(), level.getBlockState(pos.above()));
        }
    }

    /** Called for each section a pollinating bee passes over. Only the top one can grow. */
    public boolean growFromBee(ServerLevel level, BlockPos pos, BlockState state) {
        if (!hasRoomToGrow(level, pos)) return false;
        advanceGrowth(level, pos, state, BEE_GROWTH);
        return true;
    }

    /** Ages the top of a plant. Returns true if that grew a new section. */
    private boolean advanceGrowth(ServerLevel level, BlockPos top, BlockState state, int amount) {
        int age = state.getValue(AGE) + amount;
        if (age <= MAX_AGE) {
            level.setBlock(top, state.setValue(AGE, age), UPDATE_INVISIBLE);
            return false;
        }
        growSection(level, top);
        return true;
    }

    /** Whether the section at the top of a plant can grow another one above it. */
    private boolean hasRoomToGrow(LevelReader level, BlockPos top) {
        return level.isEmptyBlock(top.above()) && !level.getBlockState(top.below(MAX_HEIGHT - 1)).is(this);
    }

    private void growSection(ServerLevel level, BlockPos top) {
        level.setBlock(top, level.getBlockState(top).setValue(AGE, 0), UPDATE_INVISIBLE);
        level.setBlockAndUpdate(top.above(), withPart(defaultBlockState(), level, top.above()));
    }

    private BlockPos findTop(LevelReader level, BlockPos pos) {
        while (level.getBlockState(pos.above()).is(this)) pos = pos.above();
        return pos;
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state) {
        return hasRoomToGrow(level, findTop(level, pos));
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    /** Grows the plant by one section, whichever section was fertilised. */
    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        growSection(level, findTop(level, pos));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        BlockState updated = super.updateShape(state, direction, neighborState, level, pos, neighborPos);
        // A section that has lost its support is about to break. It keeps its part, so it doesn't drop seeds as if it were a base.
        return canSurvive(updated, level, pos) ? withPart(updated, level, pos) : updated;
    }

    private BlockState withPart(BlockState state, LevelReader level, BlockPos pos) {
        return state.setValue(PART, JutePart.of(level.getBlockState(pos.below()).is(this), level.getBlockState(pos.above()).is(this)));
    }
}
