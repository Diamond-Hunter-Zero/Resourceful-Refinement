package com.resourceful_refinement.content.chunk_loader;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.resourceful_refinement.content.glare.DimensionalNodePos;
import com.resourceful_refinement.content.glare.GlareService;
import com.resourceful_refinement.registry.ModBlockEntities;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.neoforge.fluids.FluidUtil;

/**
 * Basic and Advanced Chunk Loader: a 6-way kinetic block whose FACING is its local top. Shaft input is taken on the
 * local-bottom face only (never passed through to the top). The local-top face carries the tier's upkeep port: a fluid
 * input for the Basic loader, a Lux Socket for the Advanced one. Everything visible is drawn by
 * {@link ChunkLoaderRenderer}, so the segment shaft can spin while the loader runs.
 */
public class ChunkLoaderBlock extends DirectionalKineticBlock implements IBE<ChunkLoaderBlockEntity> {
    public static final MapCodec<ChunkLoaderBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            ChunkLoaderTier.CODEC.fieldOf("tier").forGetter(ChunkLoaderBlock::getTier),
            propertiesCodec()).apply(instance, ChunkLoaderBlock::new));

    private final ChunkLoaderTier tier;

    public ChunkLoaderBlock(ChunkLoaderTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public ChunkLoaderTier getTier() {
        return tier;
    }

    @Override
    protected MapCodec<? extends DirectionalKineticBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return IBE.super.newBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
        return face == state.getValue(FACING).getOpposite();
    }

    @Override
    public Direction.Axis getRotationAxis(BlockState state) {
        return state.getValue(FACING).getAxis();
    }

    /** Basic tier: buckets and other fluid containers fill (or empty) the fuel tank from any face. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (!tier.usesFuel() || FluidUtil.getFluidHandler(stack).isEmpty()
                || !(level.getBlockEntity(pos) instanceof ChunkLoaderBlockEntity loader)) {
            return super.useItemOn(stack, state, level, pos, player, hand, hit);
        }
        if (FluidUtil.interactWithFluidHandler(player, hand, loader.tank)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    /** Empty-hand use previews the loaded area for a few seconds (client side only). */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        // Vanilla falls back to this for any unhandled held item; only a truly empty hand previews.
        if (!player.getMainHandItem().isEmpty()) return InteractionResult.PASS;
        if (level.isClientSide) {
            if (ChunkLoaderTickets.isKnownDisabled()) {
                player.displayClientMessage(Component.translatable(
                        "message.resourceful_refinement.chunk_loader.disabled"), true);
            } else {
                ChunkLoaderAreaPreview.show(level, pos, tier.radius());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && tier.usesLux() && level instanceof ServerLevel server) {
            GlareService.onNodeRemoved(server, DimensionalNodePos.of(server, pos));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public Class<ChunkLoaderBlockEntity> getBlockEntityClass() {
        return ChunkLoaderBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends ChunkLoaderBlockEntity> getBlockEntityType() {
        return ModBlockEntities.CHUNK_LOADER_BE.get();
    }
}
