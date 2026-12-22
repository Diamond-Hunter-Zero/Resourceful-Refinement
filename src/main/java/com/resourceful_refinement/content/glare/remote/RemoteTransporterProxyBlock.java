package com.resourceful_refinement.content.glare.remote;

import com.mojang.serialization.MapCodec;
import com.resourceful_refinement.content.glare.terminal.TelemetryAddressBehaviour;
import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class RemoteTransporterProxyBlock extends BaseEntityBlock {
    public static final MapCodec<RemoteTransporterProxyBlock> CODEC = simpleCodec(RemoteTransporterProxyBlock::new);
    private final boolean solid;

    public RemoteTransporterProxyBlock(Properties properties) {
        this(properties, true);
    }

    public RemoteTransporterProxyBlock(Properties properties, boolean solid) {
        super(properties);
        this.solid = solid;
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return solid ? Shapes.block() : Shapes.empty();
    }
    @Override public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return solid ? Shapes.block() : Shapes.empty();
    }
    @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return solid ? Shapes.block() : Shapes.empty();
    }
    @Override public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new RemoteTransporterProxyBlockEntity(pos, state);
    }

    /**
     * The controller's address slots poke up past its own top edge onto the tank proxy's front face. Clicks that land
     * there reach this block, not the controller, so route them to whichever controller slot the hit falls on.
     * Create's slot hit test is world-space and uses the controller's own position and facing, so it is exact here.
     */
    private static boolean forwardAddressSlotClick(RemoteEntanglementTransporterBlockEntity controller, ItemStack stack,
            Player player, InteractionHand hand, BlockHitResult hit) {
        if (player.isShiftKeyDown() || player.isSpectator()) return false;
        for (BlockEntityBehaviour behaviour : controller.getAllBehaviours()) {
            if (behaviour instanceof TelemetryAddressBehaviour slot && slot.isActive() && !slot.bypassesInput(stack)
                    && slot.testHit(hit.getLocation())) {
                if (!player.level().isClientSide) slot.onShortInteract(player, hand, hit.getDirection(), hit);
                return true;
            }
        }
        return false;
    }

    private static @Nullable RemoteEntanglementTransporterBlockEntity controllerOf(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof RemoteTransporterProxyBlockEntity proxy ? proxy.getController(level) : null;
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
            BlockHitResult hit) {
        RemoteEntanglementTransporterBlockEntity controller = controllerOf(level, pos);
        if (controller != null && forwardAddressSlotClick(controller, ItemStack.EMPTY, player, InteractionHand.MAIN_HAND, hit)) {
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return super.useWithoutItem(state, level, pos, player, hit);
    }

    /** A Create wrench on any proxy cycles the owning controller's mode, exactly as on the controller itself. */
    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
            Player player, InteractionHand hand, BlockHitResult hit) {
        RemoteEntanglementTransporterBlockEntity controller = controllerOf(level, pos);
        if (controller == null) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (forwardAddressSlotClick(controller, stack, player, hand, hit)) {
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        if (!stack.is(AllItems.WRENCH.get())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.isClientSide) {
            RemoteEntanglementTransporterBlock.cycleMode(level, controller.getBlockPos(), controller.getBlockState(), player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!level.isClientSide && !state.is(newState.getBlock())
                && level.getBlockEntity(pos) instanceof RemoteTransporterProxyBlockEntity proxy) {
            RemoteEntanglementTransporterBlockEntity controller = proxy.getController(level);
            if (controller != null && !controller.isDisassembling()) {
                level.destroyBlock(controller.getBlockPos(), true);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
