package com.example.efsorcery.vfx.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A jagged lightning bolt drawn as camera-facing quads between points.
 * Shape comes from a seed, so every client draws the same bolt.
 * Spawn two per bolt: a wide red GLOW and a thin black CORE on top.
 */
public class BoltParticle extends Particle {
    private final Vec3 from;
    private final Vec3 to;
    private final long seed;
    private final float width;
    private final boolean core;
    private List<Vec3> points;

    public BoltParticle(ClientLevel level, Vec3 from, Vec3 to, long seed, int lifetime, float width, boolean core) {
        super(level, from.x, from.y, from.z);
        this.from = from;
        this.to = to;
        this.seed = seed;
        this.width = width;
        this.core = core;
        this.lifetime = lifetime;
        this.gravity = 0.0F;
        this.hasPhysics = false;
        this.points = buildPoints(seed);
    }

    /** Midpoint displacement: split every segment and push the midpoint sideways. */
    private List<Vec3> buildPoints(long s) {
        RandomSource random = RandomSource.create(s);
        List<Vec3> pts = new ArrayList<>(List.of(this.from, this.to));
        double offset = this.from.distanceTo(this.to) * 0.25;
        for (int gen = 0; gen < 5; gen++) {
            List<Vec3> next = new ArrayList<>(pts.size() * 2);
            for (int i = 0; i < pts.size() - 1; i++) {
                Vec3 a = pts.get(i);
                Vec3 b = pts.get(i + 1);
                Vec3 mid = a.add(b).scale(0.5).add(
                        (random.nextDouble() - 0.5) * offset,
                        (random.nextDouble() - 0.5) * offset,
                        (random.nextDouble() - 0.5) * offset);
                next.add(a);
                next.add(mid);
            }
            next.add(pts.get(pts.size() - 1));
            pts = next;
            offset *= 0.5;
        }
        return pts;
    }

    @Override
    public void tick() {
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        // Flicker: re-shape every 2 ticks. Seed + age keeps clients in sync.
        if (this.age % 2 == 0) {
            this.points = buildPoints(this.seed + this.age);
        }
    }

    @Override
    public void render(VertexConsumer consumer, Camera camera, float partialTick) {
        Vec3 cam = camera.getPosition();
        float life = (this.age + partialTick) / this.lifetime;
        float fade = 1.0F - life * life;
        // Glow: blood red. Core: near-black, slightly red so it reads as "cursed", not as a hole.
        float r = this.core ? 0.05F : 0.95F;
        float g = this.core ? 0.0F : 0.05F;
        float b = this.core ? 0.02F : 0.10F;
        float a = (this.core ? 0.95F : 0.75F) * fade;

        for (int i = 0; i < this.points.size() - 1; i++) {
            Vec3 p0 = this.points.get(i);
            Vec3 p1 = this.points.get(i + 1);
            Vec3 dir = p1.subtract(p0);
            Vec3 toCam = cam.subtract(p0.add(p1).scale(0.5));
            Vec3 side = dir.cross(toCam);
            if (side.lengthSqr() < 1.0E-8) continue;
            // Taper toward the tip.
            float taper = 1.0F - (float) i / this.points.size() * 0.7F;
            side = side.normalize().scale(this.width * 0.5 * taper);

            vertex(consumer, p0.subtract(side), cam, r, g, b, a);
            vertex(consumer, p0.add(side), cam, r, g, b, a);
            vertex(consumer, p1.add(side), cam, r, g, b, a);
            vertex(consumer, p1.subtract(side), cam, r, g, b, a);
        }
    }

    private static void vertex(VertexConsumer c, Vec3 p, Vec3 cam, float r, float g, float b, float a) {
        c.addVertex((float) (p.x - cam.x), (float) (p.y - cam.y), (float) (p.z - cam.z)).setColor(r, g, b, a);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return this.core ? SorceryRenderTypes.BOLT_CORE : SorceryRenderTypes.BOLT_GLOW;
    }

    @Override
    public AABB getRenderBoundingBox(float partialTicks) {
        // Same trick as Epic Fight's trail particles: never frustum-cull a short-lived bolt.
        return AABB.INFINITE;
    }
}
