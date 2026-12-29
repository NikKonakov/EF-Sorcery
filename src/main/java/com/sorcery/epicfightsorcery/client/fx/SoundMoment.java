package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * The moments of a Black Flash, its Zone and a strengthened special that have a sound in the second set ("in the manner of the show"),
 * and what the first set has there: a sound of its own, or silence; and one that only the first set has. This is the one place that names them, so a picture that moves its
 * phase takes the sound along with the one line that asks for it:
 * <table>
 *   <caption>Where each is asked for</caption>
 *   <tr><td>{@link #SPARK}</td><td>{@link BlackFlashSparks}, as each spark is painted</td></tr>
 *   <tr><td>{@link #HIT}</td><td>the server, {@code combat/special/BlackFlash}; for an ordinary attack {@code client/hitstop/HitStopClient}.
 *       In the second set the blow under it gives way: {@link BlowGivesWay}</td></tr>
 *   <tr><td>{@link #RINGS}</td><td>{@link BlackFlashPicture}, as the first ring opens; a Black Flash without rings has no such sound</td></tr>
 *   <tr><td>{@link #THROW}</td><td>{@link SpecialFxClient}, as the flight of the one it met is drawn, once however many it throws</td></tr>
 *   <tr><td>{@link #ZONE_BEGINS}, {@link #ZONE_ENDS}</td><td>{@link ZoneEdges}, for the player in it alone</td></tr>
 *   <tr><td>{@link #FOCUS_GOES_IN}</td><td>the server, {@code combat/special/Strengthened}</td></tr>
 *   <tr><td>{@link #FOCUS_LANDS}</td><td>the server, {@code combat/special/LandingSound}</td></tr>
 *   <tr><td>{@link #FOCUS_STRIKES}</td><td>the server, {@code combat/special/StrengthenedForm}. Only in the first set: in the second it would say
 *       what {@link #FOCUS_LANDS} says at the same blow</td></tr>
 * </table>
 * Whoever asks for a moment knows nothing of the two sets. {@link SwitchedSounds} asks {@link #heard} as the game is about to play it.
 */
enum SoundMoment {
    SPARK(EffectSwitches.SPARK_TICK, SorcerySounds.FLASH_SPARK, SorcerySounds.SET2_SPARK),
    HIT(EffectSwitches.FLASH_HIT, SorcerySounds.FLASH_HIT, SorcerySounds.SET2_HIT),
    RINGS(EffectSwitches.RINGS_SOUND, null, SorcerySounds.SET2_RINGS),
    THROW(EffectSwitches.THROW_SOUND, null, SorcerySounds.SET2_THROW),
    ZONE_BEGINS(EffectSwitches.ZONE_BEGINS_SOUND, null, SorcerySounds.SET2_ZONE_BEGINS),
    ZONE_ENDS(EffectSwitches.ZONE_ENDS_SOUND, null, SorcerySounds.SET2_ZONE_ENDS),
    FOCUS_GOES_IN(EffectSwitches.FOCUS_GOES_IN_SOUND, null, SorcerySounds.SET2_FOCUS_GOES_IN),
    FOCUS_LANDS(EffectSwitches.FOCUS_LANDS_SOUND, null, SorcerySounds.SET2_FOCUS_LANDS),
    FOCUS_STRIKES(EffectSwitches.SPECIAL_VOICE, SorcerySounds.ENERGY_VOICE_STRIKE, null);

    private static final Map<ResourceLocation, SoundMoment> BY_SOUND = new HashMap<>();

    static {
        for (SoundMoment moment : values()) {
            BY_SOUND.put(moment.asked().getId(), moment);
        }
    }

    /** Its own switch: off, the moment is silent in both sets. */
    final ClientSwitch ownSwitch;
    /** Null where the first set is silent. */
    @Nullable private final DeferredHolder<SoundEvent, SoundEvent> first;
    /** Null where the second set is silent. */
    @Nullable private final DeferredHolder<SoundEvent, SoundEvent> second;

    SoundMoment(ClientSwitch ownSwitch, @Nullable DeferredHolder<SoundEvent, SoundEvent> first, @Nullable DeferredHolder<SoundEvent, SoundEvent> second) {
        this.ownSwitch = ownSwitch;
        this.first = first;
        this.second = second;
    }

    /** The sound by which the rest of the mod asks for this moment, whichever set is on. */
    DeferredHolder<SoundEvent, SoundEvent> asked() {
        return first != null ? first : second;
    }

    /** The moment that this sound asks for, or null. */
    @Nullable
    static SoundMoment of(ResourceLocation sound) {
        return BY_SOUND.get(sound);
    }

    /** What is played in this moment; null = nothing. */
    @Nullable
    ResourceLocation heard(boolean ownSwitchIsOn, boolean secondSet) {
        DeferredHolder<SoundEvent, SoundEvent> sound = secondSet ? second : first;
        return ownSwitchIsOn && sound != null ? sound.getId() : null;
    }

    /** For a moment that this client sees and the server does not send. */
    void playAt(ClientLevel level, Vec3 place) {
        level.playLocalSound(place.x, place.y, place.z, asked().get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
    }

    /** This moment in a picture that is drawn many times a second. @param at seconds after the picture begins */
    Once once(float at) {
        return new Once(this, at);
    }

    /** Plays a moment of one picture at its time, and only once. */
    static final class Once {
        private final SoundMoment moment;
        private final float at;
        private boolean wasDue;

        private Once(SoundMoment moment, float at) {
            this.moment = moment;
            this.at = at;
        }

        /** True the first time the picture is that old. */
        boolean isDue(float seconds) {
            if (wasDue || seconds < at) {
                return false;
            }
            wasDue = true;
            return true;
        }

        void drawn(float seconds, Supplier<ClientLevel> level, Vec3 place) {
            if (isDue(seconds) && level.get() != null) {
                moment.playAt(level.get(), place);
            }
        }
    }
}
