package com.evandev.redomesticate.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Camera;
import net.minecraft.util.RandomSource;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.*;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.function.Consumer;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;

public class ParticlePsychicWall extends SimpleAnimatedParticle {
    private final Direction direction;

    ParticlePsychicWall(ClientLevel lvl, double x, double y, double z, Direction direction, SpriteSet set) {
        super(lvl, x, y, z, set, 0F);
        this.setSize(1, 1);
        this.gravity = 0.0F;
        this.direction = direction;
        this.lifetime = 5 + this.random.nextInt(7);
        this.quadSize = 0.15F + this.random.nextFloat() * 0.35F;
        this.setFadeColor(0xFFFFFF);
        this.setSpriteFromAge(set);
    }

    @Override
    public void extract(QuadParticleRenderState state, Camera camera, float partialTick) {
        Quaternionf front = new Quaternionf().mul(direction.getRotation()).mul(Axis.XP.rotation((float) Math.PI * 0.5F));
        this.extractRotatedQuad(state, camera, front, partialTick);
        this.extractRotatedQuad(state, camera, new Quaternionf(front).mul(Axis.YP.rotation(-(float) Math.PI)), partialTick);
    }

    public int getLightCoords(float partialTicks) {
        return 240;
    }

    public @NotNull SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    public static class Factory implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet spriteSet;

        public Factory(SpriteSet spriteSet) {
            this.spriteSet = spriteSet;
        }

        public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed, RandomSource random) {
            Direction from = Direction.from3DDataValue((int) xSpeed);
            return new ParticlePsychicWall(worldIn, x, y, z, from, spriteSet);
        }
    }
}
