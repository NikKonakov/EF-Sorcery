package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The fire on the limbs of one player, as long as any of them burns ({@link LimbFire} says which).
 * <p>
 * On each limb: a coat of flames that runs over the skin; four flames behind it, which a fast limb drags after itself; one small
 * tongue before it; sparks that stay behind; and while it strikes, a blade of light along its way. A special with Focus burns
 * larger and has a violet heart: the upper part of the limb and two of the flames are violet, for the cursed energy that went in.
 * <p>
 * The big flames stand behind the limb and not before it, so that the fist and the enemy stay in sight.
 */
final class BurningLimbs implements DrawnEffect {

    /** Seconds in which a limb catches fire, and in which it goes out. */
    private static final double CATCHES = 0.15;
    private static final double GOES_OUT = 0.22;
    /** How large the fire is on the two fists that wait. */
    private static final double WAITING = 0.55;
    private static final double SPECIAL = 1.25;
    /** From his own eyes the fire is smaller, or it would cover the view. */
    private static final double IN_FIRST_PERSON = 0.42;
    /** The fire has so many pictures in a second. Fire that changes in every frame looks like noise. */
    private static final int PICTURES_A_SECOND = 20;
    /** How long the way of a limb is remembered, in seconds: as long as a spark lives. */
    private static final float REMEMBERS = 0.50F;
    /** The speed of a limb is measured over this many seconds. */
    private static final float SPEED_OVER = 0.05F;
    /** The length of the blade of light, in seconds of the limb's way, and how wide it is in blocks. */
    private static final float BLADE_LASTS = 0.20F;
    private static final double BLADE_WIDTH = 0.38;
    /** A limb slower than this, in blocks a second, draws no blade. */
    private static final double BLADE_FROM_SPEED = 3.0;

    /** The flames behind a limb: where along it each stands, and its size. */
    private static final double[] FLAME_AT = {1.05, 0.75, 0.45, 0.15};
    private static final double[] FLAME_SIZE = {1.0, 0.86, 0.70, 0.55};
    /** No flame is higher than this, in blocks: from behind his shoulder the enemy stands right behind the fist. */
    private static final double HIGHEST = 0.9;
    private static final int SPARKS = 5;
    /** One spark is born in every so many pictures of the fire. */
    private static final int SPARK_EVERY = 2;

    /** Where the end of a limb was. */
    private record Was(float seconds, Vec3 end, Vec3 joint) {}

    /** One limb that burns or is going out. */
    private static final class Fire {
        private double strength;
        private final Deque<Was> way = new ArrayDeque<>();
        /** The moment since which it strikes; the blade begins there. */
        private float strikesSince = Float.MAX_VALUE;
    }

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final LimbFire.Follower follower = new LimbFire.Follower();
    private final Map<Limb, Fire> fires = new EnumMap<>(Limb.class);
    private float last;
    private double size = WAITING;
    private boolean special;

    BurningLimbs(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        boolean blackFlash = BlackFlashView.isHeldBy(player, partialTick);
        if (blackFlash) {
            fires.clear();
        }
        LimbFire.Burns burns = blackFlash ? follower.goesOut() : follower.now(player, patch);
        if (!burns.limbs().isEmpty()) {
            special = burns.special();
            double wanted = !burns.blow() ? WAITING : special ? SPECIAL : 1.0;
            size += (wanted - size) * Math.min(1.0, passed / CATCHES);
        }
        burns.limbs().forEach(limb -> fires.computeIfAbsent(limb, which -> new Fire()));
        if (!player.isRemoved()) {
            Pose pose = patch.getAnimator().getPose(partialTick);
            boolean shows = !BlackFlashView.hidesEnergy(player, partialTick);
            fires.forEach((limb, fire) -> {
                boolean lit = burns.limbs().contains(limb);
                fire.strength = Mth.clamp(fire.strength + (lit ? passed / CATCHES : -passed / GOES_OUT), 0.0, 1.0);
                fire.strikesSince = !lit || !burns.blow() ? Float.MAX_VALUE : Math.min(fire.strikesSince, seconds);
                remember(fire, new Was(seconds, limb.at(patch, pose, 1.0, partialTick), limb.at(patch, pose, 0.0, partialTick)));
                if (shows) {
                    burn(brush, limb, fire, pose, seconds, partialTick);
                }
            });
        }
        fires.values().removeIf(fire -> fire.strength <= 0.0);
        boolean goesOn = !player.isRemoved() && !(burns.limbs().isEmpty() && fires.isEmpty());
        if (!goesOn) {
            LimbFire.isOut(player);
        }
        return goesOn;
    }

    private static void remember(Fire fire, Was now) {
        fire.way.addFirst(now);
        while (fire.way.getLast().seconds() < now.seconds() - REMEMBERS) {
            fire.way.removeLast();
        }
    }

    /** The last picture of the limb that is at least so old, or the oldest there is. */
    private static Was before(Fire fire, float seconds) {
        for (Was was : fire.way) {
            if (was.seconds() <= seconds) {
                return was;
            }
        }
        return fire.way.getLast();
    }

    private void burn(Brush brush, Limb limb, Fire fire, Pose pose, float seconds, float partialTick) {
        boolean ownEyes = LimbPlace.isHisOwnView(player);
        double large = size * (ownEyes ? IN_FIRST_PERSON : 1.0);
        int picture = (int) (seconds * PICTURES_A_SECOND);
        Was now = fire.way.getFirst();
        Was earlier = before(fire, seconds - SPEED_OVER);
        double over = Math.max(1.0E-3, now.seconds() - earlier.seconds());
        // The first picture of a fire has no way behind it yet.
        Vec3 speed = fire.way.size() < 2 ? Vec3.ZERO : now.end().subtract(earlier.end()).scale(1.0 / over);
        // A limb that comes down drags its fire upwards after itself.
        Vec3 top = new Vec3(0.0, 1.0, 0.0).subtract(speed.scale(0.22));
        double stretched = 1.0 + Math.min(0.6, brush.seenOf(speed).length() * 0.05);

        // In first person his hands are drawn after everything else, and would hide a coat.
        if (limb.isLong() && !ownEyes) {
            LimbCoat.draw(brush, patch, pose, limb.lower(), limb.length(), false, picture, fire.strength, partialTick);
            if (special) {
                LimbCoat.draw(brush, patch, pose, limb.upper(), limb.length(), true, picture, fire.strength, partialTick);
            }
        }
        boolean glides = ownEyes && VanishView.isGliding();
        if (!glides && fire.strikesSince < Float.MAX_VALUE && speed.length() > BLADE_FROM_SPEED) {
            blade(brush, fire, seconds, large);
        }
        for (int i = 0; i < FLAME_AT.length; i++) {
            boolean violet = special && i % 2 == 1;
            double flickers = 0.9 + 0.2 * Math.sin(seconds * 17.0 + i * 2.0);
            double height = FLAME_SIZE[i] * large * fire.strength * 0.8 * flickers;
            Vec3 foot = now.joint().lerp(now.end(), FLAME_AT[i]).add(0.0, -0.14 * height, 0.0);
            brush.flame(EffectSheet.flame(violet, picture + i * 3), brush.nearer(foot, i % 2 == 1 ? -0.13 : -0.06), height * 1.15, Math.min(HIGHEST, height * 1.15 * stretched), top);
        }
        if (fire.strength > 0.6) {
            brush.standing(EffectSheet.lick(special, picture % (EffectSheet.LICK_PICTURES - 1)), brush.nearer(now.joint().lerp(now.end(), 0.9), ownEyes ? 0.0 : 0.12), 0.42 * large, top);
        }
        if (!glides && Minecraft.getInstance().options.particles().get() == ParticleStatus.ALL) {
            sparks(brush, fire, seconds, large);
        }
    }

    /** Small blocks that come off in one picture of the fire after the other and stay where the limb was. */
    private void sparks(Brush brush, Fire fire, float seconds, double large) {
        for (int i = 0; i < SPARKS; i++) {
            // Counted from the start of the fire, so that a spark keeps its number for as long as it lives.
            int which = (int) (seconds * PICTURES_A_SECOND) / SPARK_EVERY - i;
            float age = seconds - which * SPARK_EVERY / (float) PICTURES_A_SECOND;
            if (age >= REMEMBERS || seconds - age < fire.way.getLast().seconds()) {
                continue;
            }
            RandomSource random = RandomSource.create(which * 341873128712L);
            random.nextFloat();
            Was from = before(fire, seconds - age);
            Vec3 place = from.joint().lerp(from.end(), 0.4 + 0.6 * random.nextDouble())
                .add(new Vec3(random.nextGaussian() * 0.4, 0.2 + 0.8 * random.nextDouble(), random.nextGaussian() * 0.4).scale(age));
            brush.block(place, 0.06 * large * fire.strength * (1.0 - age / REMEMBERS), new Quaternionf().rotationXYZ(age * 9.0F, which, 0.0F),
                special && which % 2 == 0 ? EffectColors.CURSED_ENERGY : EffectColors.FOCUS);
        }
    }

    private static void blade(Brush brush, Fire fire, float seconds, double large) {
        List<Vec3> places = new ArrayList<>();
        List<Double> ages = new ArrayList<>();
        for (Was was : fire.way) {
            double age = (seconds - was.seconds()) / BLADE_LASTS;
            if (age >= 1.0 || was.seconds() < fire.strikesSince) {
                break;
            }
            // Many frames in a second bring places so near to each other that a band through them has no direction.
            if (places.isEmpty() || places.getLast().distanceToSqr(was.end()) > 0.0025) {
                places.add(was.end());
                ages.add(age);
            }
        }
        if (places.size() > 1) {
            brush.band(EffectSheet.blade(), places, ages.stream().mapToDouble(Double::doubleValue).toArray(), BLADE_WIDTH * large);
        }
    }
}
