package com.exemplo.meumod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * Custom translucent glowing sprite particle for the Infinity Stones & Snap Ash.
 */
public class InfinityGlowParticle extends TextureSheetParticle {

    private final float spinSpeed;
    private final float baseQuadSize;
    private final boolean fullBright;
    private final float floatUpAccel;

    protected InfinityGlowParticle(
            ClientLevel level,
            double x, double y, double z,
            double vx, double vy, double vz,
            SpriteSet sprites,
            int lifetimeTicks,
            float size,
            float spinSpeed,
            float floatUpAccel,
            boolean fullBright
    ) {
        super(level, x, y, z, vx, vy, vz);
        this.xd = vx;
        this.yd = vy;
        this.zd = vz;
        this.lifetime = lifetimeTicks;
        this.baseQuadSize = size;
        this.quadSize = size;
        this.spinSpeed = spinSpeed;
        this.floatUpAccel = floatUpAccel;
        this.fullBright = fullBright;
        this.friction = 0.92f;
        this.hasPhysics = false;
        this.roll = level.random.nextFloat() * 6.28318f;
        this.oRoll = this.roll;
        this.pickSprite(sprites);
    }

    @Override
    public void tick() {
        this.oRoll = this.roll;
        this.roll += this.spinSpeed;
        this.yd += this.floatUpAccel;
        super.tick();
        float lifeRatio = 1.0f - ((float) this.age / Math.max(1, this.lifetime));
        this.alpha = Math.max(0.0f, Math.min(1.0f, lifeRatio * 1.15f));
        this.quadSize = this.baseQuadSize * (0.55f + 0.45f * lifeRatio);
    }

    @Override
    public int getLightColor(float partialTick) {
        return fullBright ? LightTexture.FULL_BRIGHT : super.getLightColor(partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static ParticleEngine.SpriteParticleRegistration<SimpleParticleType> glowingProvider(
            int lifetimeTicks, float size, float spinSpeed, float floatUpAccel, boolean fullBright
    ) {
        return sprites -> (type, level, x, y, z, vx, vy, vz) ->
                new InfinityGlowParticle(
                        level, x, y, z, vx, vy, vz,
                        sprites, lifetimeTicks, size, spinSpeed, floatUpAccel, fullBright
                );
    }
}
