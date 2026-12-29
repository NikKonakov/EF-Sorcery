package com.sorcery.epicfightsorcery.client.fx;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;

/**
 * The wind-up of a heavy blow: splinters of air run into the limb that will strike, more and faster until just before the blow. It
 * says where the blow comes from and that there is still time to break it off, and it is gone when it was broken off.
 */
final class GatheringAir implements DrawnEffect {

    /** Blocks from the limb at which a splinter begins, and where it is gone. */
    private static final double FAR = 0.80;
    private static final double NEAR = 0.13;
    private static final double LONG = 0.30;
    private static final double WIDE = 0.055;
    /** Seconds in which one of them runs in, at the beginning and at the end of the wind-up. */
    private static final double SLOW = 0.40;
    private static final double FAST = 0.20;
    /** The air is still for a moment before the blow. */
    private static final float STILL = 0.07F;
    private static final double IN_FIRST_PERSON = 0.55;
    private static final double AROUND_THE_BODY = 1.5;

    private final MoveClip move;
    private final AirLook look;
    private final float lasts;

    static void at(@Nullable Entity player, Optional<ResourceLocation> clip, int ticks) {
        if (EffectSwitches.WIND_UP.isOn()) {
            MoveClip.of(player, clip).ifPresent(move -> DrawnEffects.start(new GatheringAir(move, ticks / 20.0F), 0.0F));
        }
    }

    private GatheringAir(MoveClip move, float lasts) {
        this.move = move;
        this.look = AirLook.of(move.player());
        this.lasts = Math.max(0.1F, lasts);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        Optional<AttackAnimation> clip = move.playing();
        if (clip.isEmpty()) {
            return !move.isOver(seconds);
        }
        AttackAnimation.Phase first = clip.get().phases[0];
        float left = first.preDelay - move.seconds();
        if (left < STILL || move.burns()) {
            return false;
        }
        if (!move.isHidden(partialTick)) {
            Pose pose = move.pose(partialTick);
            double grown = Math.clamp(seconds / lasts, 0.0, 1.0);
            boolean ownEyes = LimbPlace.isHisOwnView(move.player());
            for (Limb limb : MoveClip.strikesWith(clip.get(), first.preDelay)) {
                double size = (limb.isLong() ? 1.0 : AROUND_THE_BODY) * (ownEyes ? IN_FIRST_PERSON : 1.0);
                splinters(move.place(limb, pose, limb.isLong() ? 0.9 : 0.5, partialTick), look, seconds, grown, size)
                    .forEach(splinter -> splinter.draw(brush, look.colors()));
            }
        }
        return true;
    }

    /**
     * The splinters of one picture.
     *
     * @param grown how far the wind-up is, 0 to 1
     */
    static List<Splinter> splinters(Vec3 into, AirLook look, double seconds, double grown, double size) {
        double takes = SLOW + (FAST - SLOW) * grown;
        double now = Splinter.stepped(seconds);
        return IntStream.range(0, look.lines).filter(line -> line < 3 + (look.lines - 3) * grown * 1.5).mapToObj(line -> {
            double turns = now / takes + line * 0.618;
            int round = (int) Math.floor(turns);
            double share = turns - round;
            // Spread evenly over a ball, and each time a little elsewhere.
            double height = 1.0 - 2.0 * ((line + Splinter.chance(round, line)) / look.lines);
            double angle = line * 2.4 + Splinter.chance(round, line + 40) * 1.2;
            double from = NEAR + (FAR - NEAR) * (1.0 - share);
            double wide = WIDE * look.wide * size * (0.55 + 0.45 * grown) * Math.min(1.0, 3.0 * share + 0.25);
            Vec3 head = out(angle + look.curve * share, height).scale(from * size);
            Vec3 middle = out(angle + look.curve * (share - 0.18), height).scale((from + LONG * 0.5) * size);
            Vec3 tail = out(angle + look.curve * (share - 0.36), height).scale((from + LONG) * size);
            return new Splinter(List.of(into.add(head), into.add(head.lerp(middle, 0.5)), into.add(middle), into.add(tail)), wide, look.blunt);
        }).toList();
    }

    private static Vec3 out(double angle, double height) {
        double level = Math.sqrt(Math.max(0.0, 1.0 - height * height));
        return new Vec3(Math.cos(angle) * level, height, Math.sin(angle) * level);
    }
}
