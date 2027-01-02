package com.resourceful_refinement.content.conveyor;

import com.resourceful_refinement.registry.ModBlocks;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.IControlContraption;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

public class ConveyorRotatorBlockEntity extends KineticBlockEntity implements IControlContraption {
    private static final float DEGREES_PER_TICK_PER_RPM = 1.0f / 8.0f;

    private final ConveyorSpot spot = new ConveyorSpot();
    private ConveyorRotatorRotationSession rotationSession;
    private ControlledContraptionEntity movedContraption;
    private float contraptionAngle;

    public ConveyorRotatorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();

        if (level == null) {
            return;
        }

        if (level.isClientSide) {
            tickClientContraption();
            return;
        }

        if (rotationSession != null) {
            tickRotationSession(getSpeed());
            return;
        }

        if (getSpeed() == 0) {
            return;
        }

        tickRotatorWork(getSpeed());
    }

    @Override
    public void remove() {
        if (level != null && !level.isClientSide) {
            disassembleRotatingContraption(false);
        }
        super.remove();
    }

    /** Turns the block above to face the output direction, then passes it on. A redstone signal stops it from taking on more. */
    void tickRotatorWork(float speed) {
        if (level == null || level.isClientSide || speed == 0) return;
        if (rotationSession != null) {
            tickRotationSession(speed);
            return;
        }

        BlockPos sourcePos = worldPosition.above();
        if (!level.isLoaded(sourcePos) || !spot.isReady(level, sourcePos) || level.hasNeighborSignal(worldPosition)) return;
        Direction output = getOutputDirection();
        if (ConveyorBlockMover.getSourceMovementFailure(level, sourcePos, output) != ConveyorMovementResult.FailureReason.NONE) return;

        // A block that has just arrived is put down before it is turned
        BlockState sourceState = level.getBlockState(sourcePos);
        if (level.getBlockEntity(sourcePos) instanceof ConveyorTransitBlockEntity transit) {
            if (!ConveyorRotatorTarget.forState(transit.keptState(), output, speed).requiresRotation()) spot.moveOn(level, sourcePos, output, speed);
            return;
        }
        ConveyorRotatorTarget target = ConveyorRotatorTarget.forState(sourceState, output, speed);
        if (!target.requiresRotation()) {
            spot.moveOn(level, sourcePos, output, speed);
            return;
        }

        if (target.fullSpin()) level.setBlock(sourcePos, target.targetState(), Block.UPDATE_ALL);
        rotationSession = new ConveyorRotatorRotationSession(sourceState, target.targetState(), target.requiredDegrees());
        if (!assembleRotatingContraption()) {
            rotationSession = null;
            if (target.fullSpin() && level.getBlockState(sourcePos).is(target.targetState().getBlock())) {
                level.setBlock(sourcePos, sourceState, Block.UPDATE_ALL);
            }
            return;
        }
        sendData();
        tickRotationSession(speed);
    }

    @Override
    public AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(1);
    }

    @Override
    public void write(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        if (rotationSession != null) {
            compound.put("RotationSession", rotationSession.write());
        }
        compound.putFloat("ContraptionAngle", contraptionAngle);
        super.write(compound, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag compound, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(compound, registries, clientPacket);
        rotationSession = compound.contains("RotationSession")
                ? ConveyorRotatorRotationSession.read(compound.getCompound("RotationSession"), registries)
                : null;
        contraptionAngle = compound.getFloat("ContraptionAngle");
    }

    public Direction getOutputDirection() {
        return getBlockState().getValue(ConveyorRotatorBlock.HORIZONTAL_FACING);
    }

    public boolean hasRotationSession() {
        return rotationSession != null;
    }

    public boolean finishRotationByPlayer() {
        if (level == null || level.isClientSide || rotationSession == null) {
            return false;
        }
        finishRotationSession();
        return true;
    }

    private void tickRotationSession(float speed) {
        if (rotationSession == null) {
            return;
        }

        BlockPos sourcePos = worldPosition.above();
        if (!level.isLoaded(sourcePos)) {
            clearRotationSession();
            return;
        }

        BlockState currentState = level.getBlockState(sourcePos);
        if (!isSessionBlock(currentState)) {
            disassembleRotatingContraption(false);
            clearRotationSession();
            return;
        }

        // After a reload, the turning block may take a while to come back. Finishing without it would leave two blocks
        if (movedContraption == null) return;

        if (speed == 0) {
            if (rotationSession.setPaused(true)) {
                sendData();
            }
            return;
        }

        boolean wasPaused = rotationSession.setPaused(false);
        rotationSession.advance(rotationDegreesThisTick(speed));
        contraptionAngle = rotationSession.visualDegrees();
        applyContraptionRotation();
        if (rotationSession.isComplete()) {
            finishRotationSession();
            return;
        }

        setChanged();
        if (wasPaused) {
            sendData();
        }
    }

    private void finishRotationSession() {
        ConveyorRotatorRotationSession session = rotationSession;
        if (session == null) {
            return;
        }

        BlockPos sourcePos = worldPosition.above();
        if (!level.isLoaded(sourcePos)) {
            clearRotationSession();
            return;
        }

        disassembleRotatingContraption(true);
        level.setBlock(sourcePos, session.targetState(), Block.UPDATE_ALL);

        clearRotationSession();
    }

    private boolean isSessionBlock(BlockState state) {
        if (rotationSession == null) {
            return false;
        }
        if (state.isAir()) {
            return movedContraption != null;
        }
        return state.is(ModBlocks.CONVEYOR_ROTATOR_PROXY.get())
                || state.is(rotationSession.originalState().getBlock())
                || state.is(rotationSession.targetState().getBlock());
    }

    private float rotationDegreesThisTick(float speed) {
        return Math.max(1.0f, Math.abs(speed) * DEGREES_PER_TICK_PER_RPM);
    }

    private void clearRotationSession() {
        rotationSession = null;
        contraptionAngle = 0;
        setChanged();
        sendData();
    }

    private boolean assembleRotatingContraption() {
        if (level == null || level.isClientSide || rotationSession == null) {
            return false;
        }

        ConveyorRotatorContraption contraption = new ConveyorRotatorContraption(Direction.UP);
        try {
            if (!contraption.assemble(level, worldPosition)) {
                return false;
            }
        } catch (AssemblyException ignored) {
            return false;
        }

        BlockPos sourcePos = worldPosition.above();
        contraption.removeBlocksFromWorld(level, BlockPos.ZERO);
        movedContraption = ControlledContraptionEntity.create(level, this, contraption);
        movedContraption.setPos(sourcePos.getX(), sourcePos.getY(), sourcePos.getZ());
        movedContraption.setRotationAxis(Direction.Axis.Y);
        level.addFreshEntity(movedContraption);
        level.setBlock(sourcePos, ModBlocks.CONVEYOR_ROTATOR_PROXY.get().defaultBlockState(), Block.UPDATE_ALL);
        contraptionAngle = 0;
        applyContraptionRotation();
        AllSoundEvents.CONTRAPTION_ASSEMBLE.playOnServer(level, worldPosition);
        return true;
    }

    private void disassembleRotatingContraption(boolean playSound) {
        if (level == null || level.isClientSide) {
            return;
        }

        BlockPos sourcePos = worldPosition.above();
        if (level.isLoaded(sourcePos) && level.getBlockState(sourcePos).is(ModBlocks.CONVEYOR_ROTATOR_PROXY.get())) {
            level.setBlock(sourcePos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
        }

        if (movedContraption != null) {
            movedContraption.disassemble();
            movedContraption = null;
            if (playSound) {
                AllSoundEvents.CONTRAPTION_DISASSEMBLE.playOnServer(level, worldPosition);
            }
        }
    }

    private void applyContraptionRotation() {
        if (movedContraption != null) {
            movedContraption.setAngle(contraptionAngle);
            movedContraption.setRotationAxis(Direction.Axis.Y);
        }
    }

    private void tickClientContraption() {
        if (rotationSession == null || movedContraption == null) {
            return;
        }
        if (!rotationSession.paused() && getSpeed() != 0) {
            float predictedStep = rotationDegreesThisTick(getSpeed()) * ServerSpeedProvider.get();
            float currentProgress = Math.abs(contraptionAngle);
            float nextProgress = Math.min(Math.abs(rotationSession.requiredDegrees()), currentProgress + predictedStep);
            contraptionAngle = Math.signum(rotationSession.requiredDegrees()) * nextProgress;
        }
        applyContraptionRotation();
    }

    @Override
    public boolean isAttachedTo(AbstractContraptionEntity contraption) {
        return movedContraption == contraption;
    }

    @Override
    public void attach(ControlledContraptionEntity contraption) {
        movedContraption = contraption;
        movedContraption.setPos(worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ());
        movedContraption.setRotationAxis(Direction.Axis.Y);
        applyContraptionRotation();
        setChanged();
        if (!level.isClientSide) {
            sendData();
        }
    }

    @Override
    public void onStall() {
        if (!level.isClientSide) {
            sendData();
        }
    }

    @Override
    public boolean isValid() {
        return !isRemoved();
    }

    @Override
    public BlockPos getBlockPosition() {
        return worldPosition;
    }
}
