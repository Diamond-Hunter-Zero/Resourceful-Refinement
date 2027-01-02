package com.resourceful_refinement.registry;

import com.resourceful_refinement.ResourcefulRefinementMain;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModParticles {

    public static final DeferredRegister<ParticleType<?>> PARTICLE_TYPES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ResourcefulRefinementMain.MOD_ID);

    /** Short-lived blue flame left behind by the Hoverpack's thruster exhausts (glide trail and launch boost). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> HOVERPACK_EXHAUST =
            PARTICLE_TYPES.register("hoverpack_exhaust", () -> new SimpleParticleType(false));

    private ModParticles() {}
}
