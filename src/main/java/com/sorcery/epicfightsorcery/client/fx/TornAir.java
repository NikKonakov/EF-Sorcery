package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;

/**
 * The air behind an arm or a leg that strikes with weight, in the shape of the player's style. It hangs where the limb went, also when
 * the blow meets nobody, and it stands still with him while the picture of a hit is held.
 */
final class TornAir implements DrawnEffect {

    /** So much of the way before the blow is torn too: many blows are over within one tick, and would have none. */
    private static final float BEGINS_BEFORE = 0.16F;
    private static final float SAMPLES = 0.0125F;
    private static final double IN_FIRST_PERSON = 0.42;
    /** Out of his own eyes a piece that comes nearer than this, in blocks, is left out: it would cover the view for a moment. */
    private static final double TOO_NEAR = 0.9;

    private final MoveClip move;
    private final AirLook look;
    private final Map<Limb, Way> ways = new EnumMap<>(Limb.class);
    private float last;

    static void at(@Nullable Entity player, Optional<ResourceLocation> clip) {
        if (EffectSwitches.TORN_AIR.isOn()) {
            MoveClip.of(player, clip).ifPresent(move -> DrawnEffects.start(new TornAir(move), 0.0F));
        }
    }

    private TornAir(MoveClip move) {
        this.move = move;
        this.look = AirLook.of(move.player());
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        float passed = Math.max(0.0F, seconds - last);
        last = seconds;
        Optional<AttackAnimation> clip = move.playing();
        if (move.burns()) {
            return false;
        }
        boolean goesOn = clip.isEmpty() && !move.isOver(seconds);
        if (clip.isPresent()) {
            AttackAnimation attack = clip.get();
            float at = move.seconds();
            goesOn = at <= attack.phases[attack.phases.length - 1].contact;
            if (goesOn) {
                for (Limb limb : MoveClip.strikesWith(attack, at)) {
                    ways.computeIfAbsent(limb, any -> before(attack, limb, at, partialTick));
                }
            }
            Pose pose = move.pose(partialTick);
            ways.forEach((limb, way) -> way.goesOn(move.place(limb, pose, 0.0, partialTick), move.place(limb, pose, 1.0, partialTick), passed));
        } else {
            ways.values().forEach(way -> way.waits(passed));
        }
        boolean shows = !move.isHidden(partialTick);
        boolean ownEyes = LimbPlace.isHisOwnView(move.player());
        double size = ownEyes ? IN_FIRST_PERSON : 1.0;
        Vec3 eyes = move.player().getEyePosition(partialTick);
        for (Way way : ways.values()) {
            List<Splinter> torn = way.torn(look, size);
            goesOn |= !torn.isEmpty();
            if (shows) {
                (ownEyes ? farEnough(torn, eyes) : torn).forEach(splinter -> splinter.draw(brush, look.colors()));
            }
        }
        return goesOn;
    }

    /** What does not cover the view of somebody who looks from here. */
    static List<Splinter> farEnough(List<Splinter> torn, Vec3 eyes) {
        return torn.stream().filter(splinter -> splinter.awayFrom(eyes) > TOO_NEAR).toList();
    }

    /** The way the limb has come before the effect began, out of the clip itself. */
    private Way before(AttackAnimation clip, Limb limb, float at, float partialTick) {
        Way way = new Way();
        for (float then = Math.max(0.0F, at - BEGINS_BEFORE); then < at; then += SAMPLES) {
            Pose pose = move.poseAt(clip, then);
            way.goesOn(move.place(limb, pose, 0.0, partialTick), move.place(limb, pose, 1.0, partialTick), SAMPLES);
        }
        return way;
    }

    /** Where one limb was. Plain geometry, so that a test can swing it. */
    static final class Way {
        /** A limb slower than this, in blocks a second, does not tear the air. */
        private static final double FAST = 5.0;
        private static final double LASTS = 0.17;
        private static final double LONGEST = 2.1;
        /** Shorter than this it is a spot and no way. */
        private static final double SHORTEST = 0.25;
        /** Places nearer than this have no direction between them. */
        private static final double APART = 0.05;
        /** A limb that moves less than this from one picture to the next is held, and its torn air with it, for so many seconds at most. */
        private static final double HELD = 0.003;
        private static final double HELD_LONGEST = 0.45;
        private static final int CORNERS = 7;
        /** The gap between two pieces, as a share of one. */
        private static final double GAP = 0.22;

        private record Was(Vec3 joint, Vec3 end, double at) {}

        private final Deque<Was> fast = new ArrayDeque<>();
        private Vec3 lastJoint;
        private Vec3 lastEnd;
        private double sinceRemembered;
        private double clock;
        private double held;

        void goesOn(Vec3 joint, Vec3 end, double passed) {
            if (lastEnd == null) {
                lastJoint = joint;
                lastEnd = end;
                return;
            }
            double moved = end.distanceTo(lastEnd);
            if (moved < HELD && held < HELD_LONGEST) {
                held += passed;
                return;
            }
            clock += passed;
            sinceRemembered += passed;
            if (moved >= APART) {
                if (moved >= FAST * sinceRemembered) {
                    if (fast.isEmpty()) {
                        fast.addFirst(new Was(lastJoint, lastEnd, clock - sinceRemembered));
                    }
                    fast.addFirst(new Was(joint, end, clock));
                }
                lastJoint = joint;
                lastEnd = end;
                sinceRemembered = 0.0;
            }
            forget();
        }

        /** The limb is no longer followed, and what it tore closes. */
        void waits(double passed) {
            clock += passed;
            forget();
        }

        private void forget() {
            while (!fast.isEmpty() && fast.getLast().at() < Splinter.stepped(clock) - LASTS) {
                fast.removeLast();
            }
        }

        /** What is seen of it in this picture; empty when it was too slow or is gone. */
        List<Splinter> torn(AirLook look, double size) {
            List<Splinter> torn = new ArrayList<>();
            if (fast.size() < 2) {
                return torn;
            }
            // Its end thins out in steps, as the picture of it is drawn.
            double thin = Math.clamp(1.0 - (Splinter.stepped(clock) - fast.getFirst().at()) / LASTS, 0.0, 1.0);
            for (AirLook.Strand strand : look.strands) {
                List<Vec3> way = fast.stream().map(was -> was.joint().lerp(was.end(), strand.along())).toList();
                double length = Splinter.length(way);
                if (length < SHORTEST || thin <= 0.0) {
                    continue;
                }
                double ends = Math.min(1.0, LONGEST / length);
                double each = (ends - strand.later() * ends) / strand.pieces();
                for (int piece = 0; piece < strand.pieces(); piece++) {
                    double from = strand.later() * ends + each * piece;
                    double to = from + each * (piece == strand.pieces() - 1 ? 1.0 : 1.0 - GAP);
                    // Each piece is thinner than the one before it, so the whole still runs out behind the limb.
                    double wide = strand.wide() * size * (0.35 + 0.65 * thin) * (1.0 - 0.55 * piece / strand.pieces());
                    torn.add(new Splinter(Splinter.part(way, from, to, CORNERS), wide, look.blunt));
                }
            }
            return torn;
        }
    }
}
