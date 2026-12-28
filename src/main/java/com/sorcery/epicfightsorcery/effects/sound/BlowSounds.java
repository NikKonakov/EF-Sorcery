package com.sorcery.epicfightsorcery.effects.sound;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.List;
import java.util.Optional;
import net.minecraft.sounds.SoundEvent;

/**
 * Which sound a blow of the bare hands makes. The author's rule: the light, fast styles share one set
 * of sounds and the heavy ones another. Within a set the kind of the blow decides, the same kind that decides how
 * long the picture is held ({@link HitKind}), so that what sounds heavy also feels heavy.
 */
public final class BlowSounds {
    private BlowSounds() {}

    /** How strong a blow sounds. */
    enum Strength { LIGHT, HEAVY, SPECIAL }

    /** The light, fast styles: the Brawler's and the Trickster's. The plain style and the Powerhouse's are the heavy ones. */
    static boolean isQuick(FightingStyle style) {
        return switch (style) {
            case STEP_IN, FOLDING -> true;
            case DIVERGENT, BRACED -> false;
        };
    }

    static Strength strengthOf(HitKind kind) {
        return switch (kind) {
            case TAKEN, COMBO -> Strength.LIGHT;
            case SPRINT, AIR, LAST, SECOND_IMPACT, TIMED -> Strength.HEAVY;
            case SPECIAL, HEAVY, HEAVIEST, BLACK_FLASH -> Strength.SPECIAL;
        };
    }

    /** The blow lands. Ask only once the game's registries are filled. */
    public static SoundEvent hit(FightingStyle style, HitKind kind) {
        boolean quick = isQuick(style);
        return (switch (strengthOf(kind)) {
            case LIGHT -> quick ? SorcerySounds.HIT_QUICK_LIGHT : SorcerySounds.HIT_MASSIVE_LIGHT;
            case HEAVY -> quick ? SorcerySounds.HIT_QUICK_HEAVY : SorcerySounds.HIT_MASSIVE_HEAVY;
            case SPECIAL -> quick ? SorcerySounds.HIT_QUICK_SPECIAL : SorcerySounds.HIT_MASSIVE_SPECIAL;
        }).get();
    }

    /** A special with a sound of its own: Braced's answer into the belly (the author: "stronger and more serious"). */
    public static SoundEvent intoTheBelly() {
        return SorcerySounds.HIT_MASSIVE_BODY.get();
    }

    /** Another one: Braced's arm to the side ({@link CrowdSound} makes the later ones quieter and lower. */
    public static SoundEvent acrossTheChest() {
        return SorcerySounds.HIT_MASSIVE_SWEEP.get();
    }

    /** The hit of the heavy kicks, of any style. */
    public static SoundEvent soleWithTheBodyBehindIt() {
        return SorcerySounds.HIT_MASSIVE_KICK.get();
    }

    /** The hit of Folding's leaps. */
    public static SoundEvent shinThatWhipsIn() {
        return SorcerySounds.HIT_QUICK_KICK.get();
    }

    /** The hit of Final Blow. It has its weight in it already. */
    public static SoundEvent ofAllHisPower() {
        return SorcerySounds.HIT_FINAL.get();
    }

    /** What sounds under the hit of a heavy special, whatever the style: the weight. It has no hit of its own, so it does not cover the style's. */
    public static SoundEvent weight() {
        return SorcerySounds.IMPACT_WEIGHT.get();
    }

    /** Whoever the blow throws tears off. */
    public static SoundEvent gustOfTheThrown() {
        return SorcerySounds.IMPACT_THROWN.get();
    }

    /** A heel drives an enemy into the floor. */
    public static SoundEvent stoneUnderAHeel() {
        return SorcerySounds.FLOOR_CRACK_SMALL.get();
    }

    /** The limb goes through the air. Epic Fight plays it when the hit window opens, whether the blow lands or not. */
    public static SoundEvent swing(FightingStyle style, HitKind kind) {
        boolean quick = isQuick(style);
        return (strengthOf(kind) == Strength.LIGHT
            ? quick ? SorcerySounds.SWING_QUICK_LIGHT : SorcerySounds.SWING_MASSIVE_LIGHT
            : quick ? SorcerySounds.SWING_QUICK_HEAVY : SorcerySounds.SWING_MASSIVE_HEAVY).get();
    }

    /** A special winds up and can still be broken off. */
    public static SoundEvent windsUp(boolean slowly) {
        return (slowly ? SorcerySounds.WINDUP_LONG : SorcerySounds.WINDUP_SHORT).get();
    }

    /** The wind-up of the one special that nothing breaks off. */
    public static SoundEvent gathersAllHisPower() {
        return SorcerySounds.WINDUP_FINAL.get();
    }

    /** What lies over that hum, so that the charge is heard on small speakers too: a tone that rises with a breath, and a heart that quickens. */
    public static List<SoundEvent> overTheHum() {
        return List.of(SorcerySounds.WINDUP_FINAL_CHARGE.get(), SorcerySounds.WINDUP_FINAL_HEART.get());
    }

    /** The blow of a special begins, and from now on nothing breaks it off. */
    public static SoundEvent begins(boolean heavy) {
        return (heavy ? SorcerySounds.SWING_BLOW_HEAVY : SorcerySounds.SWING_BLOW_LIGHT).get();
    }

    /**
     * What a Zone sounds like that is one shock for everybody and no limb on its way round: Step-in's fist in the floor, Braced's clap.
     * Heard once, whether anybody stands there or not, in place of the swing. Empty for the styles that turn round.
     */
    public static Optional<SoundEvent> ofTheZone(FightingStyle style) {
        return switch (style) {
            case STEP_IN -> Optional.of(SorcerySounds.ZONE_FLOOR.get());
            case BRACED -> Optional.of(SorcerySounds.ZONE_CLAP.get());
            case DIVERGENT, FOLDING -> Optional.empty();
        };
    }

    /** From here on a second impact sounds like that of a whole Focus. Lag never sends less than this. */
    private static final float WHOLE = 0.75F;
    /** Between this and {@link #WHOLE} it is about half a Focus, as at the step Echo. */
    private static final float HALF = 0.4F;

    /** @param energy the part of a full Focus in the second impact, 0 to 1 */
    public static SoundEvent secondImpact(float energy) {
        return (energy >= WHOLE ? SorcerySounds.SECOND_IMPACT_WHOLE
            : energy >= HALF ? SorcerySounds.SECOND_IMPACT_HALF
            : SorcerySounds.SECOND_IMPACT_PART).get();
    }

    /** Is the second impact of so much energy the short one? That one is close to a heavy fist, so the bowl of the Focus is heard with it. */
    public static boolean isTheShortSecondImpact(float energy) {
        return energy < HALF;
    }

    /** The bowl of the Focus once more, as the Focus arrives in the enemy. */
    public static SoundEvent focusArrives() {
        return SorcerySounds.SECOND_IMPACT_FOCUS.get();
    }
}
