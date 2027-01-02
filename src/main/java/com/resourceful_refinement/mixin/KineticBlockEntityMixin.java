package com.resourceful_refinement.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.resourceful_refinement.content.research.ResearchLockIndicator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.List;

/** Adds the research lock to the goggle tooltip of Create's own machines. */
@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticBlockEntityMixin {
    @ModifyReturnValue(method = "addToGoggleTooltip", at = @At("RETURN"))
    private boolean resourceful_refinement$addResearchLock(boolean added, List<Component> tooltip, boolean isPlayerSneaking) {
        return ResearchLockIndicator.addToTooltip((KineticBlockEntity) (Object) this, tooltip) || added;
    }
}
