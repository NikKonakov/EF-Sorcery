package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A perfect dodge: where the player stood he stays standing, cast in white plates. The blow parts them; then every plate runs to its
 * own place on his body, and a white line round him shows that they are his again. What comes back to him is his stamina and his dodge.
 * <p>
 * White, because no energy is in it, and in plates, because no other effect has them.
 * <p>
 * Only the client knows how he stood, so it keeps that for whoever begins a dash or a dodge ({@link #remember}). Whether it was a
 * perfect one the server says later, when the blow has gone past.
 */
final class DodgeCast implements DrawnEffect {

    /** How many plates a part has, in the order of {@link BodyShape#PARTS}. */
    private static final int[] PLATES = {5, 4, 3, 2, 2, 2, 2, 3, 3, 3, 3};

    /** Seconds in which the cast stands, in which a plate runs, by which the highest one starts later, and in which it lies on him. */
    private static final double STANDS = 0.10;
    private static final double RUNS = 0.17;
    private static final double HIGHEST_LATER = 0.04;
    private static final double LIES = 0.09;
    /** The line round him begins as the last plates come home. */
    private static final double RIM_BEFORE_THE_END = 0.03;
    private static final double RIM_LASTS = 0.14;
    private static final double RIM = 0.034;

    /** How thick a plate is, in blocks. The gaps between the plates are twice as wide, so that the enemy is seen through them. */
    private static final double THICK = 0.034;
    /** Between the eyes and the enemy, as with the camera straight behind, the cast is thinner and gone sooner. */
    private static final double THIN = 0.6;
    private static final double STANDS_BEFORE_THE_ENEMY = 0.06;
    private static final double IN_THE_WAY = 0.7;
    /** The cast stands so far back from the enemy, or his arm and the plates would lie in each other. */
    private static final double SET_BACK = 0.16;
    /** The height at which a blow goes through it, how much of it that parts, and how far. */
    private static final double BLOW_AT = 1.15;
    private static final double BLOW_PARTS = 0.28;
    private static final double ASIDE = 0.20;
    private static final double ONWARD = 0.16;

    /** So much of a plate looks out of his skin when it has come home. */
    private static final double LOOKS_OUT = 0.02;
    /** In first person his body is where the eyes are: a plate is gone before it fills the view. */
    private static final double TOO_CLOSE = 0.8;
    private static final double AS_TALL_AS_HE = 1.9;

    /** How everybody stood when his last dash or dodge began. Whoever is gone from the world falls out by himself. */
    private static final Map<Entity, BodyShape> STOOD = new WeakHashMap<>();

    private final LivingEntity player;
    private final LivingEntityPatch<?> patch;
    private final BodyShape stood;
    @Nullable private final Entity striker;
    /** From the enemy to the cast, one block long; nothing when he is not known here. */
    private final Vec3 back;
    private final Vec3 aside;
    private double stands;
    private double thick;
    /** When it was drawn first. Its message may come just before a tick, and a part of the short time would be lost. */
    private float began;

    /** Called when the clip of a dash or a dodge begins, just before it does. */
    static void remember(LivingEntityPatch<?> patch) {
        if (EffectSwitches.DODGE.isOn() && BodyShape.isKnown(patch)) {
            // After a respawn the old body has the same number, and the map would keep it as the key.
            STOOD.remove(patch.getOriginal());
            STOOD.put(patch.getOriginal(), BodyShape.of(patch, now()));
        }
    }

    static void at(@Nullable Entity dodged, @Nullable Entity striker) {
        BodyShape stood = dodged == null ? null : STOOD.remove(dodged);
        LivingEntityPatch<?> patch = stood == null ? null : EpicFightCapabilities.getEntityPatch(dodged, LivingEntityPatch.class);
        if (patch != null && EffectSwitches.DODGE.isOn()) {
            DrawnEffects.start(new DodgeCast(patch, stood, striker), now());
        }
    }

    private static float now() {
        return Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
    }

    private DodgeCast(LivingEntityPatch<?> patch, BodyShape stood, @Nullable Entity striker) {
        this.player = patch.getOriginal();
        this.patch = patch;
        this.stood = stood;
        this.striker = striker;
        this.back = striker == null ? Vec3.ZERO : stood.feet().subtract(striker.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 left = back.cross(new Vec3(0.0, 1.0, 0.0));
        // The plates give way to the side to which he did not go.
        this.aside = left.dot(player.position().subtract(stood.feet())) > 0.0 ? left.reverse() : left;
    }

    @Override
    public boolean draw(Brush brush, float sinceTheMessage, float partialTick) {
        if (player.isRemoved() || !player.isAlive() || player.level() != Minecraft.getInstance().level) {
            return false;
        }
        if (VanishView.isUnseen(patch)) {
            // Out of a quick dodge aside he is back at once, and only then the cast has somebody to break away from.
            return DefenseStep.isOutOfSight(patch);
        }
        if (thick == 0.0) {
            // Once: a cast that changed its look while the camera swings would flicker.
            boolean hides = striker != null && brush.isBefore(stood.feet().add(0.0, 1.0, 0.0), striker.position().add(0.0, striker.getBbHeight() / 2.0, 0.0), IN_THE_WAY);
            thick = hides ? THICK * THIN : THICK;
            stands = hides ? STANDS_BEFORE_THE_ENEMY : STANDS;
            began = sinceTheMessage;
        }
        float seconds = sinceTheMessage - began;
        BodyShape stand = BodyShape.of(patch, partialTick);
        boolean hisOwnView = LimbPlace.isHisOwnView(player);
        for (int part = 0; part < PLATES.length; part++) {
            plates(brush, part, stand, seconds, hisOwnView);
        }
        double end = stands + HIGHEST_LATER + RUNS;
        double rim = (seconds - (end - RIM_BEFORE_THE_END)) / RIM_LASTS;
        if (rim >= 0.0 && rim < 1.0 && !hisOwnView) {
            stand.rim(brush, player, 0.004 + RIM * (1.0 - rim), EffectColors.WHITE.at(2));
        }
        return seconds < end - RIM_BEFORE_THE_END + RIM_LASTS;
    }

    private void plates(Brush brush, int which, BodyShape stand, float seconds, boolean hisOwnView) {
        BodyShape.Part part = BodyShape.PARTS.get(which);
        Quaternionf before = stood.turned(which);
        Quaternionf now = stand.turned(which);
        float scale = stand.scale(which);
        for (int i = 0; i < PLATES[which]; i++) {
            double along = part.from() + (part.to() - part.from()) * (i + 0.5) / PLATES[which];
            Vec3 stays = stood.place(which, along);
            double high = stays.y - stood.feet().y;
            stays = stays.add(back.scale(SET_BACK)).add(parted(high, seconds));
            double way = (seconds - stands - high / AS_TALL_AS_HE * HIGHEST_LATER) / RUNS;
            if (way <= 0.0) {
                if (isClear(brush, stays, hisOwnView)) {
                    brush.plate(stays, plate(part, scale, 0.0, 1.0), before, EffectColors.WHITE);
                }
            } else if (way < 1.0) {
                // Slow at first, as if torn off, then fast.
                double share = way * way * (1.6 - 0.6 * way);
                Vec3 place = stays.lerp(stand.place(which, along), share);
                double drawnOut = Math.sin(Math.PI * way);
                if (isClear(brush, place, hisOwnView)) {
                    brush.plate(place, plate(part, scale * (float) (1.0 - 0.1 * drawnOut), 0.0, 1.0 + 0.8 * drawnOut), before.slerp(now, (float) share, new Quaternionf()), EffectColors.WHITE);
                }
            } else if ((way - 1.0) * RUNS < LIES && !hisOwnView) {
                double out = BodyShape.outside(player, part) + LOOKS_OUT * (1.0 - 0.8 * (way - 1.0) * RUNS / LIES);
                brush.plate(stand.place(which, along), plate(part, scale, out, 1.0), now, EffectColors.WHITE);
            }
        }
    }

    private static boolean isClear(Brush brush, Vec3 plate, boolean hisOwnView) {
        return !hisOwnView || brush.distanceTo(plate) > TOO_CLOSE;
    }

    /** @param out so many blocks wider to each side than the part itself */
    private Vector3f plate(BodyShape.Part part, float scale, double out, double drawnOut) {
        return new Vector3f((float) (2.0 * (part.across() + out)), (float) (thick * drawnOut), (float) (2.0 * (part.depth() + out))).mul(scale);
    }

    /** The arm of the enemy goes through the cast and drives the plates at its height apart; they come back as they leave. */
    private Vec3 parted(double high, float seconds) {
        double near = (high - BLOW_AT) / BLOW_PARTS;
        double much = Math.exp(-near * near) * Math.min(1.0, seconds / 0.05) * (1.0 - Mth.smoothstep(Math.clamp((seconds - stands) / 0.08, 0.0, 1.0)));
        return aside.scale(ASIDE * much).add(back.scale(ONWARD * much));
    }
}
