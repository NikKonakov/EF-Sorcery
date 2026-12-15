package com.example.efsorcery.vfx.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;

/** Cursed-energy ember: bright red, cools to black, shrinks, fades. */
public class EmberParticle extends TextureSheetParticle {
    private final float startSize;

    protected EmberParticle(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz);
        this.xd = dx;
        this.yd = dy;
        this.zd = dz;
        this.friction = 0.86F;
        this.gravity = -0.02F; // drifts up slowly, like heat
        this.hasPhysics = false;
        this.lifetime = 12 + this.random.nextInt(10);
        this.startSize = 0.08F + this.random.nextFloat() * 0.06F;
        this.quadSize = this.startSize;
        this.pickSprite(sprites);
        this.setColor(1.0F, 0.15F, 0.12F);
    }

    @Override
    public void tick() {
        super.tick();
        float t = (float) this.age / this.lifetime;
        // Red -> deep crimson -> black.
        this.rCol = Mth.lerp(t, 1.0F, 0.08F);
        this.gCol = Mth.lerp(t, 0.15F, 0.0F);
        this.bCol = Mth.lerp(t, 0.12F, 0.02F);
        this.alpha = 1.0F - t * t;
        this.quadSize = this.startSize * (1.0F - t * 0.6F);
    }

    @Override
    public int getLightColor(float partialTick) {
        return 0xF000F0; // full bright, it glows
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }

    public static class Provider implements ParticleProvider<SimpleParticleType> {
        private final SpriteSet sprites;

        public Provider(SpriteSet sprites) {
            this.sprites = sprites;
        }

        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            return new EmberParticle(level, x, y, z, dx, dy, dz, this.sprites);
        }
    }
}
