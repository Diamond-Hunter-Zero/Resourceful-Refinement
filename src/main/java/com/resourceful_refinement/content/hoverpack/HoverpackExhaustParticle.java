package com.resourceful_refinement.content.hoverpack;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * A short-lived, full-bright soul-fire flame that shrinks and fades out. Spawned by {@link HoverpackExhaustFx} along
 * each thruster's path, so the flames left in the world read as a short trail behind the wearer.
 */
@OnlyIn(Dist.CLIENT)
public class HoverpackExhaustParticle extends TextureSheetParticle {

    protected HoverpackExhaustParticle(ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed, SpriteSet sprites) {
        // The 4-arg super leaves the velocity alone (the 7-arg one randomises it heavily).
        super(level, x, y, z);
        this.xd = xSpeed;
        this.yd = ySpeed;
        this.zd = zSpeed;
        this.friction = 0.85F;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.lifetime = 5 + this.random.nextInt(4);
        this.quadSize = 0.11F * (0.8F + this.random.nextFloat() * 0.4F);
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        float progress = (float) this.age / this.lifetime;
        this.alpha = 1.0F - progress * progress;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    @Override
    public float getQuadSize(float partialTicks) {
        float progress = (this.age + partialTicks) / this.lifetime;
        return this.quadSize * (1.0F - progress * 0.7F);
    }

    @Override
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @OnlyIn(Dist.CLIENT)
    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double xSpeed, double ySpeed, double zSpeed) {
            return new HoverpackExhaustParticle(level, x, y, z, xSpeed, ySpeed, zSpeed, sprites);
        }
    }
}
