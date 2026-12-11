package com.evandev.redomesticate.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.NoRenderParticle;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/*
 * The intimidation ghost. Particles can no longer draw entity models, so this only tracks the effect and the pet
 * overlay layer draws the ghost on the scaring pet.
 */
public class ParticleIntimidation extends NoRenderParticle {
    private static final List<ParticleIntimidation> ACTIVE = new ArrayList<>();

    private final int entityId;
    private final float yRot;

    ParticleIntimidation(ClientLevel lvl, double x, double y, double z, int entityId, float yRot) {
        super(lvl, x, y, z);
        this.gravity = 0.0F;
        this.lifetime = 22 + this.random.nextInt(7);
        this.entityId = entityId;
        this.yRot = yRot;
        ACTIVE.add(this);
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.isAlive()) {
            ACTIVE.remove(this);
        }
    }

    public static List<ParticleIntimidation> getFor(int entityId) {
        ACTIVE.removeIf(particle -> !particle.isAlive());
        List<ParticleIntimidation> list = new ArrayList<>();
        for (ParticleIntimidation particle : ACTIVE) {
            if (particle.entityId == entityId) {
                list.add(particle);
            }
        }
        return list;
    }

    public float getYRot() {
        return this.yRot;
    }

    /*
     * @return {height offset, scale} for the ghost at the given time
     */
    public float[] getGhostTransform(float entityHeight, float partialTick) {
        float lerpAge = this.age + partialTick;
        float ageProgress = lerpAge / (float) this.lifetime;
        float fadeTime = 0.15F;
        float fadeIn = Math.min(ageProgress, fadeTime) / fadeTime;
        float fadeOut = Mth.clamp(ageProgress - (1F - fadeTime), 0F, fadeTime) / fadeTime;
        float up = 0.2F + (2F + entityHeight) * fadeIn + (float) Math.sin(lerpAge * 0.3F) * 0.03F;
        float down = -3 * fadeOut;
        return new float[]{up + down, (fadeIn - fadeOut) * 1.5F};
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            return new ParticleIntimidation(worldIn, x, y, z, (int) xSpeed, (float) zSpeed);
        }
    }
}
