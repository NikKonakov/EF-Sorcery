package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * What the Cursed Sense shows this player: the outline of everybody near, through walls, and a thorn of cursed energy that floats before him and
 * points to the nearest Cursed mob.
 * <p>
 * The outline is the game's own, the one of a spectral arrow. {@code mixin/client/MinecraftMixin} says that these glow and
 * {@code mixin/client/EntityMixin} gives the colour, both only here: nothing about the entity changes, and no other player sees it.
 */
public final class SensedOnes implements DrawnEffect {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);
    private static final double WAVE_LASTS = 0.45;
    private static final double WAVE_REACHES = 7.0;
    /** The thorn begins so far from him and is so long, in blocks, and floats so far under his eyes. */
    private static final double THORN_FROM = 1.4;
    private static final double THORN_LONG = 1.2;
    private static final double UNDER_THE_EYES = 0.45;
    private static final double THORN_WIDE = 0.12;
    private static final double GOES = 0.4;

    /** The ids of the entities he senses, and the game time until which he does. */
    private static Set<Integer> sensed = Set.of();
    private static long until;

    private final LivingEntity player;
    private final double lasts;
    /** Where the nearest Cursed mob was when he looked; null when there is none. */
    @Nullable
    private final Vec3 cursed;

    static void at(ClientLevel level, SpecialFxPayload payload) {
        if (!(level.getEntity(payload.playerId()) instanceof LivingEntity player) || !EffectSwitches.CURSED_SENSE.isOn()) {
            return;
        }
        sensed = Set.copyOf(payload.targets());
        until = level.getGameTime() + payload.durationTicks();
        DrawnEffects.start(new SensedOnes(player, payload.durationTicks() / TICKS_PER_SECOND,
            payload.reach() > 0.0F ? new Vec3(payload.x(), payload.y(), payload.z()) : null), 0.0F);
    }

    /** Has this one to be seen through walls now? Asked for every entity in every picture, so the empty set answers first. */
    public static boolean isSensed(Entity entity) {
        return !sensed.isEmpty() && sensed.contains(entity.getId()) && entity.level().getGameTime() < until;
    }

    /** The colour of the outline: bright enough to be told from the dark of a cave. */
    public static int color() {
        return EffectColors.CURSED_ENERGY.at(3) & 0xFFFFFF;
    }

    static void forgetAll() {
        sensed = Set.of();
    }

    private SensedOnes(LivingEntity player, double lasts, @Nullable Vec3 cursed) {
        this.player = player;
        this.lasts = lasts;
        this.cursed = cursed;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts || !DrawnEffects.isThere(player)) {
            return false;
        }
        if (seconds < WAVE_LASTS) {
            brush.energyRing(player.getPosition(partialTick).add(0.0, 0.1, 0.0), UP, seconds / WAVE_LASTS, 0.5, WAVE_REACHES, 0.15);
        }
        if (cursed != null) {
            Vec3 eyes = player.getEyePosition(partialTick);
            Vec3 way = cursed.subtract(eyes).normalize();
            Vec3 from = eyes.add(way.scale(THORN_FROM)).add(0.0, -UNDER_THE_EYES, 0.0);
            double wide = THORN_WIDE * Math.clamp((lasts - seconds) / GOES, 0.0, 1.0);
            // It beats, so that it is found among everything else that is violet.
            double beat = 1.0 + 0.25 * Math.sin(seconds * 12.0);
            brush.thorn(from, from.add(way.scale(THORN_LONG * beat)), wide, EffectColors.CURSED_ENERGY, 3);
        }
        return true;
    }
}
