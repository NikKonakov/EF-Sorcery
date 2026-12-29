package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.effects.sound.SoundStop;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * One hears when a special can be broken off and when it can't any more (the author: "a player has to be able to see all the
 * time what can be broken off and what cannot").
 * <ol>
 *   <li><b>The wind-up:</b> a quiet breath and cloth that rise, and stop dead where the blow begins.</li>
 *   <li><b>The blow:</b> a sharp rush of air, loudest at once, in the tick in which {@link Protection} begins. It takes the place of the
 *       clip's first swing, which came with the hit and was covered by it.</li>
 * </ol>
 * Both moments are asked of the clip ({@link SpecialAnimation#secondsUntilItStrikes}, {@link SpecialTiming#strikes}), so they follow
 * every new drawing and every setting. No wind-up is heard while {@link Protection} holds already; a slip or a roll in it changes
 * nothing. Final Blow is protected from the press on, so it has a sound of its own, a dense hum, and no breath. Over the hum lie a
 * rising tone and a heart ({@link BlowSounds#overTheHum}), and all of it stops {@link #SILENCE} before the blow.
 * <p>
 * The picture of both moments begins here too, so that eye and ear are told the same ({@link SpecialTraces}).
 * <p>
 * Server only. One for each clip of a special, kept by its {@link SpecialCast}.
 */
final class WindUpSound {

    /** Real seconds each file rises: up to its end the blow has to be there. */
    private static final float SHORT = 0.30F;
    private static final float LONG = 0.75F;
    private static final float HUM = 2.00F;
    /** A wind-up of at least so many seconds gets the long one. */
    private static final float IS_LONG = 0.60F;
    /** Less than this is over before one hears it rise. */
    private static final float TOO_SHORT = 0.15F;
    /** A file may be played faster, so that it ends with a shorter wind-up. Above this it would squeak, and is cut off at the blow. */
    private static final float FASTEST = 1.25F;
    private static final float TICK = 0.05F;
    /** So long before its blow the hum of Final Blow and what lies over it fall silent: two ticks in which nothing of his is heard. */
    private static final float SILENCE = 0.10F;

    private final StaticAnimation clip;
    private boolean begun;
    private boolean blowHeard;
    /** What rises now, and the game tick in which its file is over. */
    @Nullable private SoundEvent rises;
    /** What is heard over the hum of Final Blow; nothing for every other wind-up. */
    private List<SoundEvent> over = List.of();
    private long isOverAt;
    private float wholeWindUp = -1.0F;

    private WindUpSound(StaticAnimation clip) {
        this.clip = clip;
    }

    /**
     * Once a tick, after the clip has moved on.
     *
     * @param playing the clip of this part of the special
     * @param time    seconds in it, 0 while the body still blends into it
     */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, StaticAnimation playing, float time) {
        if (cast.sound == null || cast.sound.clip != playing) {
            stop(patch.getOriginal(), cast);
            cast.sound = new WindUpSound(playing);
        }
        if (playing instanceof SpecialAnimation special && special.tellsItsBlow()) {
            cast.sound.follows(patch, cast, special, cast.part == SpecialCast.Part.MOVE ? cast.leavesOut : 0.0F, time);
        }
    }

    /** The special is over, or something else has taken its place: nothing rises any more. */
    static void stop(ServerPlayer player, SpecialCast cast) {
        if (cast.sound != null) {
            cast.sound.falls(player);
        }
    }

    private void follows(ServerPlayerPatch patch, SpecialCast cast, SpecialAnimation special, float leavesOut, float time) {
        ServerPlayer player = patch.getOriginal();
        if (blowHeard) {
            return;
        }
        if (time >= special.strikesAt()) {
            blowHeard = true;
            falls(player);
            play(player, special.soundOfTheBlow(), 1.0F);
            SpecialTraces.blowGoes(player, cast, special);
            return;
        }
        float left = special.secondsUntilItStrikes(patch, leavesOut, time);
        if (wholeWindUp < 0.0F) {
            wholeWindUp = special.wholeWindUp(patch, leavesOut);
        }
        boolean hum = special.forProtection(patch).fromThePress();
        if (hum && rises != null && left <= SILENCE + TICK / 2.0F) {
            falls(player);
        }
        float lasts = hum ? HUM : wholeWindUp >= IS_LONG - TICK / 2.0F ? LONG : SHORT;
        if (begun || left > lasts + TICK / 2.0F) {
            return;
        }
        begun = true;
        if (left >= TOO_SHORT && (hum || SpecialProtection.protectionOf(player) == Protection.NONE)) {
            float pitch = Mth.clamp(lasts / left, 1.0F, FASTEST);
            rises = hum ? BlowSounds.gathersAllHisPower() : BlowSounds.windsUp(lasts == LONG);
            isOverAt = player.level().getGameTime() + Math.round(lasts / pitch / TICK);
            play(player, rises, pitch);
            if (hum) {
                over = BlowSounds.overTheHum();
                over.forEach(sound -> play(player, sound, pitch));
            }
            SpecialTraces.windsUp(player, cast, special, left);
        }
    }

    private void falls(ServerPlayer player) {
        // In the last tick it ends by itself.
        if (rises != null && player.level().getGameTime() < isOverAt - 1) {
            SoundStop.stop(player, rises);
            over.forEach(sound -> SoundStop.stop(player, sound));
        }
        rises = null;
        over = List.of();
    }

    /** It goes along with him: many wind up while they run. */
    private static void play(ServerPlayer player, SoundEvent sound, float pitch) {
        player.level().playSound(null, player, sound, player.getSoundSource(), 1.0F, pitch);
    }
}
