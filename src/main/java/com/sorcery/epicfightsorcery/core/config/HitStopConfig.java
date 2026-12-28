package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * How long the picture is held when a blow lands. Section {@code hitStop}.
 * Read a value as {@code SorceryConfig.HIT_STOP.name.get()}, only while a world is running.
 */
public final class HitStopConfig {
    // ---- hit-stop (not in the design doc) ----
    public final ModConfigSpec.BooleanValue enabled;
    public final ModConfigSpec.DoubleValue strength;
    public final ModConfigSpec.DoubleValue chargedExtra;
    /** The hold of every kind of hit, in seconds. Read them through {@link #hitStopTuning}. */
    final Map<HitKind, ModConfigSpec.DoubleValue> held = new EnumMap<>(HitKind.class);

    HitStopConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Hit-stop: when a hit lands, the picture of both fighters stands still for a moment and then catches up.",
            "The heavier the hit, the longer it stands. Only the picture stops: damage, stuns, the second impact's delay",
            "and the moment the next punch can start stay as they are. 0 seconds switches one kind of hit off.",
            "One picture at 60 pictures a second is 0.017 seconds. All numbers are first guesses for the playtest.").push("hitStop");
        enabled = file.track(builder.comment("Hit-stop on or off.").define("enabled", true));
        strength = file.track(builder
            .comment("Multiplier on every hit-stop at once: 0.5 = half as long, 2.0 = twice as long. No hold is longer than 1 second, and a Black Flash no longer than 2.")
            .defineInRange("strength", 1.0, 0.0, 5.0));
        define(file, HitKind.TAKEN, "takenSeconds", 0.05, "A mob's blow reaches the player.");
        define(file, HitKind.COMBO, "comboSeconds", 0.05, "A hit of the ground combo before its last one: a tick you hardly notice.");
        // The keys of a set are not called "...HoldSeconds": the file of a player who has started the build of Dec 26 with the long set would keep that one.
        define(file, HitKind.SPRINT, "sprintFreezeSeconds", HitStopSet.START.seconds(HitKind.SPRINT), "The attack out of a sprint.");
        define(file, HitKind.AIR, "airFreezeSeconds", HitStopSet.START.seconds(HitKind.AIR), "The attack in the air.");
        define(file, HitKind.LAST, "lastHitFreezeSeconds", HitStopSet.START.seconds(HitKind.LAST), "The last hit of the ground combo, and the skill of an Epic Fight weapon.");
        chargedExtra = file.track(builder
            .comment("Seconds added to a hit that spends Focus: a punch that sends a second impact, or a charged weapon hit.")
            .defineInRange("chargedExtraSeconds", 0.04, 0.0, 1.0));
        define(file, HitKind.SECOND_IMPACT, "secondImpactSeconds", 0.15, "The second impact of Divergent Fist. Only the target is held.");
        define(file, HitKind.TIMED, "timedSeconds", 0.18, "The timed hit of the step Mastery: the energy lands with the fist. Both fighters are held.");
        define(file, HitKind.SPECIAL, "specialFreezeSeconds", HitStopSet.START.seconds(HitKind.SPECIAL), "The last blow of a special move. The style's hitStopStrength does not count for any special.",
            "The Trickster's leaps and Side Sweep, which meet one enemy after the other, count as an attack out of a sprint.");
        define(file, HitKind.HEAVY, "heavyFreezeSeconds", HitStopSet.START.seconds(HitKind.HEAVY), "A special that puts all its weight into one blow: the kick of the slide, the Air Kick, the last blow of Counter Barrage and many more.",
            "Here not only the picture waits: the attacker goes on, and the enemy flies away, when it is over.");
        define(file, HitKind.HEAVIEST, "heaviestFreezeSeconds", HitStopSet.START.seconds(HitKind.HEAVIEST), "The same for the strongest blow of all, Final Blow.");
        // Not "...FreezeSeconds": the file of a player of an earlier build holds a shorter number under that name.
        define(file, HitKind.BLACK_FLASH, "blackFlashStopSeconds", 1.4, "A Black Flash, whichever special delivers it. Both fighters wait, and nothing hurts either of them meanwhile.",
            "The first one and every further one in the Zone stand equally long.");
        builder.pop();
    }

    /**
     * The hit-stop numbers as plain values, for {@link HitStopRules}. Like {@link SorceryConfig#ceTuning()},
     * call it only while a world is running.
     */
    public HitStopRules.Tuning hitStopTuning() {
        Map<HitKind, Float> seconds = new EnumMap<>(HitKind.class);
        held.forEach((kind, value) -> seconds.put(kind, value.get().floatValue()));
        return new HitStopRules.Tuning(enabled.get(), strength.get().floatValue(), seconds,
            chargedExtra.get().floatValue());
    }

    /** How long the clips of both fighters wait after a blow with weight: as long as the picture is held. 0 for any other blow, and with the hit-stop switched off. */
    public float impactSeconds(SpecialHit hit) {
        return impactSeconds(hit.impact());
    }

    /** The same for a fall that waits as long as blows of this kind do. */
    public float impactSeconds(@Nullable HitKind kind) {
        return hitStopSeconds(kind, 1.0F);
    }

    /** The setting behind the length of a Black Flash, for the test menu. */
    public ModConfigSpec.DoubleValue blackFlashSeconds() {
        return held.get(HitKind.BLACK_FLASH);
    }

    /** Seconds the picture is held after a hit of this kind without energy. @param styleStrength {@link StyleConfig#hitStopStrength} */
    public float hitStopSeconds(@Nullable HitKind kind, float styleStrength) {
        return HitStopRules.seconds(kind, false, styleStrength, hitStopTuning());
    }

    /** Which of the three ladders to compare the settings hold now; empty when a number was changed by hand. */
    public Optional<HitStopSet> hitStopSet() {
        return Arrays.stream(HitStopSet.values()).filter(set -> set.seconds().entrySet().stream()
            .allMatch(each -> held.get(each.getKey()).get().equals(each.getValue()))).findFirst();
    }

    /** Defines the hold of one kind of hit. */
    private void define(ConfigFile file, HitKind kind, String key, double seconds, String... comment) {
        ModConfigSpec.Builder builder = file.builder();
        held.put(kind, file.track(builder.comment(comment).defineInRange(key, seconds, 0.0, HitStopRules.longest(kind))));
    }
}
