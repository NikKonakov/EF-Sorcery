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

    /** The hit of a heavy kick of a light style. */
    public static SoundEvent soleOfALightStyle() {
        return SorcerySounds.HIT_QUICK_SOLE.get();
    }

    /** The hit of a fist of a light style that has a leap or a run behind it. */
    public static SoundEvent fistWithALeapBehindIt() {
        return SorcerySounds.HIT_QUICK_SMASH.get();
    }

    /** The hit of the Trickster's forehead. */
    public static SoundEvent boneOnBone() {
        return SorcerySounds.HIT_QUICK_BONE.get();
    }

    /** The hit of a heavy style that goes down into the floor. */
    public static SoundEvent intoTheFloor() {
        return SorcerySounds.HIT_MASSIVE_SMASH.get();
    }

    /** The hit of Base's crossed forearms. */
    public static SoundEvent bodyAgainstBody() {
        return SorcerySounds.HIT_MASSIVE_RAM.get();
    }

    /** The hit of Final Blow. It has its weight in it already. */
    public static SoundEvent ofAllHisPower() {
        return SorcerySounds.HIT_FINAL.get();
    }

    /** What sounds under the hit of a heavy special, whatever the style: the weight. It has no hit of its own, so it does not cover the style's. */
    public static SoundEvent weight() {
        return SorcerySounds.IMPACT_WEIGHT.get();
    }

    /** What sounds under a strong special that has no {@link #weight}. Like that one it has no hit in it. */
    public static SoundEvent depth() {
        return SorcerySounds.IMPACT_DEPTH.get();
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

    /** The same for a leg, which goes a longer way through the air than a fist. */
    public static SoundEvent legBegins(boolean heavy) {
        return (heavy ? SorcerySounds.SWING_LEG_HEAVY : SorcerySounds.SWING_LEG_LIGHT).get();
    }

    /** He comes down after a special that has lifted him. @param onHisBody and not on his feet; that sounds the same for all styles */
    public static SoundEvent comesDown(FightingStyle style, boolean onHisBody) {
        return (onHisBody ? SorcerySounds.LAND_BODY : isQuick(style) ? SorcerySounds.LAND_QUICK : SorcerySounds.LAND_MASSIVE).get();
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

    /** From so many cells on a second impact sounds like the greatest one: the heavy specials. */
    private static final float WHOLE = 3.0F;
    /** Between this and {@link #WHOLE} it is the middle one. One cell, a strengthened punch, is less. */
    private static final float HALF = 2.0F;
    /** A share of the Focus that was counted into cells comes back with a rounding. */
    private static final float ROUNDING = 0.01F;

    /** @param cells the cells of energy in the second impact */
    public static SoundEvent secondImpact(float cells) {
        return (cells >= WHOLE - ROUNDING ? SorcerySounds.SECOND_IMPACT_WHOLE
            : cells >= HALF - ROUNDING ? SorcerySounds.SECOND_IMPACT_HALF
            : SorcerySounds.SECOND_IMPACT_PART).get();
    }

    /** Is the second impact of so many cells the short one? That one is close to a heavy fist, so the bowl of the Focus is heard with it. */
    public static boolean isTheShortSecondImpact(float cells) {
        return cells < HALF - ROUNDING;
    }

    /** The bowl of the Focus once more, as the Focus arrives in the enemy. */
    public static SoundEvent focusArrives() {
        return SorcerySounds.SECOND_IMPACT_FOCUS.get();
    }
}
