package com.resourceful_refinement.content.conveyor;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.level.block.state.BlockState;

public class ConveyorRotatorRotationSession {
    private final BlockState originalState;
    private final BlockState targetState;
    private final float requiredDegrees;
    private float progressDegrees;
    private boolean paused;

    public ConveyorRotatorRotationSession(BlockState originalState, BlockState targetState, float requiredDegrees) {
        this.originalState = originalState;
        this.targetState = targetState;
        this.requiredDegrees = requiredDegrees;
    }

    public static ConveyorRotatorRotationSession read(CompoundTag tag, HolderLookup.Provider registries) {
        HolderLookup.RegistryLookup<net.minecraft.world.level.block.Block> blockLookup = registries.lookupOrThrow(Registries.BLOCK);
        BlockState originalState = NbtUtils.readBlockState(blockLookup, tag.getCompound("OriginalState"));
        BlockState targetState = NbtUtils.readBlockState(blockLookup, tag.getCompound("TargetState"));
        ConveyorRotatorRotationSession session = new ConveyorRotatorRotationSession(originalState, targetState, tag.getFloat("RequiredDegrees"));
        session.progressDegrees = tag.getFloat("ProgressDegrees");
        session.paused = tag.getBoolean("Paused");
        return session;
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.put("OriginalState", NbtUtils.writeBlockState(originalState));
        tag.put("TargetState", NbtUtils.writeBlockState(targetState));
        tag.putFloat("RequiredDegrees", requiredDegrees);
        tag.putFloat("ProgressDegrees", progressDegrees);
        tag.putBoolean("Paused", paused);
        return tag;
    }

    public void advance(float degrees) {
        progressDegrees = Math.min(Math.abs(requiredDegrees), progressDegrees + Math.max(0, degrees));
    }

    public boolean isComplete() {
        return progressDegrees >= Math.abs(requiredDegrees);
    }

    public BlockState originalState() {
        return originalState;
    }

    public BlockState targetState() {
        return targetState;
    }

    public float requiredDegrees() {
        return requiredDegrees;
    }

    public float visualDegrees() {
        return Math.signum(requiredDegrees) * progressDegrees;
    }

    public boolean paused() {
        return paused;
    }

    public boolean setPaused(boolean paused) {
        boolean changed = this.paused != paused;
        this.paused = paused;
        return changed;
    }
}
