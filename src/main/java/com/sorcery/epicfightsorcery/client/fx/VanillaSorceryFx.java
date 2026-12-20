package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.fx.FocusFxPayload;
import com.sorcery.epicfightsorcery.fx.FocusFxPhase;
import com.sorcery.epicfightsorcery.fx.FocusFxState;
import com.sorcery.epicfightsorcery.fx.FocusFxTracker;
import com.sorcery.epicfightsorcery.fx.HitFxOutcome;
import com.sorcery.epicfightsorcery.fx.HitFxPayload;
import java.util.Random;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.Entity;

/**
 * TEMPORARY stand-in effects for cursed energy, made of vanilla particles. The author does not
 * like this look (2026-12-20) and the presentation side replaces it with effects modelled on
 * the anime: it writes its own {@link SorceryFxHandler} and sets it with
 * {@link SorceryFxClient#setHandler}. This class then stays only as the fallback.
 * <p>
 * What it shows:
 * <ul>
 *   <li>while a Sorcerer charges the Focus, and while the stance winds up: a purple aura around
 *       the body, with particles pulled toward the fists;</li>
 *   <li>the moment the Focus becomes full: a burst of sparks at the fists, then small blue
 *       flames for as long as the key is held;</li>
 *   <li>the moment the stance is complete: one strong pull of particles to the fists;</li>
 *   <li>a charged hit that lands: a burst where it touched the target, bigger for a fuller Focus.</li>
 * </ul>
 * It is the same look the server used to send as particle packets; now the client makes it
 * from the two effect packets.
 */
public final class VanillaSorceryFx implements SorceryFxHandler {

    /** Tunes how often the aura is drawn while charging: every this many ticks. */
    private static final int AURA_INTERVAL_TICKS = 2;
    /** Tunes how often the flames of a full, held Focus are drawn. */
    private static final int FULL_INTERVAL_TICKS = 4;
    /** Tunes how far in front of the body the fists are taken to be, in blocks. */
    private static final double FIST_FORWARD = 0.4;
    /** Tunes the height of the fists above the feet, in blocks. */
    private static final double FIST_HEIGHT = 1.0;

    /** For the effects around a player, where it does not matter that clients differ. */
    private final Random random = new Random();

    @Override
    public void focusPhase(ClientLevel level, Entity entity, FocusFxPayload event, FocusFxState state) {
        if (event.phase() == FocusFxPhase.CHARGE_FULL) {
            // One clear moment: sparks fly out of the fists.
            burst(level, random, ParticleTypes.ELECTRIC_SPARK, fistX(entity), fistY(entity), fistZ(entity), 24, 0.2, 0.2, 0.2, 0.4);
        } else if (event.phase() == FocusFxPhase.STANCE_DONE) {
            burst(level, random, ParticleTypes.PORTAL, fistX(entity), fistY(entity), fistZ(entity), 20, 0.1, 0.1, 0.1, 1.0);
            burst(level, random, ParticleTypes.WITCH, fistX(entity), fistY(entity), fistZ(entity), 6, 0.2, 0.15, 0.2, 0.0);
        }
    }

    @Override
    public void focusTick(ClientLevel level, Entity entity, FocusFxState state, long gameTime) {
        boolean gathering = state.charge() == FocusFxTracker.Charge.CHARGING || state.stanceActive();
        if (gathering && gameTime % AURA_INTERVAL_TICKS == 0) {
            // Purple sparkles that rise around the whole body: the aura.
            burst(level, random, ParticleTypes.WITCH, entity.getX(), entity.getY() + 0.9, entity.getZ(), 2, 0.3, 0.5, 0.3, 0.0);
            // Portal particles start away from their point and fly into it: energy gathering in the fists.
            burst(level, random, ParticleTypes.PORTAL, fistX(entity), fistY(entity), fistZ(entity), 5, 0.1, 0.1, 0.1, 0.8);
        }
        if (state.charge() == FocusFxTracker.Charge.FULL && gameTime % FULL_INTERVAL_TICKS == 0) {
            // Blue, like the Focus bar: the charge is held and ready.
            burst(level, random, ParticleTypes.SOUL_FIRE_FLAME, fistX(entity), fistY(entity), fistZ(entity), 2, 0.15, 0.1, 0.15, 0.01);
        }
    }

    @Override
    public void hit(ClientLevel level, HitFxPayload event) {
        if (event.outcome() != HitFxOutcome.CHARGED_HIT) {
            // An ordinary hit has no stand-in effect.
            return;
        }
        float share = Math.max(0.0F, Math.min(1.0F, event.focusSpent()));
        // The packet's seed, so that every client draws the same burst.
        Random seeded = new Random(event.seed());
        burst(level, seeded, ParticleTypes.ENCHANTED_HIT, event.x(), event.y(), event.z(), 8 + Math.round(24 * share), 0.3, 0.3, 0.3, 0.6);
        burst(level, seeded, ParticleTypes.WITCH, event.x(), event.y(), event.z(), 2 + Math.round(6 * share), 0.3, 0.3, 0.3, 0.0);
    }

    // The packets do not say where the arms of an animation are, so "the fists" are a point a
    // little in front of the chest, in the direction the player faces.

    private static double fistX(Entity entity) {
        // Minecraft's yaw 0 looks toward positive Z, and positive yaw turns toward negative X.
        return entity.getX() - Math.sin(Math.toRadians(entity.getYRot())) * FIST_FORWARD;
    }

    private static double fistY(Entity entity) {
        return entity.getY() + FIST_HEIGHT;
    }

    private static double fistZ(Entity entity) {
        return entity.getZ() + Math.cos(Math.toRadians(entity.getYRot())) * FIST_FORWARD;
    }

    /**
     * Spawns {@code count} particles. Each one starts at the point plus a random offset of
     * about the given spread, and gets a random push of about the given speed. This is what
     * the game itself does with a particle packet from the server.
     */
    private static void burst(ClientLevel level, Random random, ParticleOptions particle, double x, double y, double z,
                              int count, double spreadX, double spreadY, double spreadZ, double speed) {
        for (int i = 0; i < count; i++) {
            level.addParticle(particle,
                x + random.nextGaussian() * spreadX, y + random.nextGaussian() * spreadY, z + random.nextGaussian() * spreadZ,
                random.nextGaussian() * speed, random.nextGaussian() * speed, random.nextGaussian() * speed);
        }
    }
}
