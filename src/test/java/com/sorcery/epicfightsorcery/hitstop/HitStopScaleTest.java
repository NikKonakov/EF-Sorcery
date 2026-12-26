package com.sorcery.epicfightsorcery.hitstop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/** The author's rule, checked on the config's own defaults: the stronger the attack, the stronger its impact. */
class HitStopScaleTest {

    /** The timed hit and Black Flash are not built, so their lengths stand in the section "Not used yet". */
    private static final Map<HitKind, String> KEYS = Map.of(
        HitKind.TAKEN, "hitStop.takenSeconds", HitKind.COMBO, "hitStop.comboSeconds", HitKind.SPRINT, "hitStop.sprintSeconds",
        HitKind.AIR, "hitStop.airSeconds", HitKind.LAST, "hitStop.lastHitSeconds", HitKind.SECOND_IMPACT, "hitStop.secondImpactSeconds",
        HitKind.TIMED, "notUsedYet.hitStop.timedSeconds", HitKind.SPECIAL, "hitStop.specialSeconds", HitKind.HEAVY, "hitStop.heavySeconds",
        HitKind.BLACK_FLASH, "notUsedYet.hitStop.blackFlashSeconds");

    private static double defaultOf(String key) {
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            if (SorceryConfig.keyOf(value).equals(key)) {
                return ((Number) value.getDefault()).doubleValue();
            }
        }
        throw new AssertionError("no config key '" + key + "'");
    }

    private static HitStopRules.Tuning defaults() {
        Map<HitKind, Float> seconds = new EnumMap<>(HitKind.class);
        KEYS.forEach((kind, key) -> seconds.put(kind, (float) defaultOf(key)));
        return new HitStopRules.Tuning(true, (float) defaultOf("hitStop.strength"), seconds,
            (float) defaultOf("hitStop.chargedExtraSeconds"));
    }

    @Test
    void everyKindOfHitHasALengthAndTheyGrowInTheOrderOfTheKinds() {
        assertEquals(HitKind.values().length, KEYS.size(), "a kind of hit has no config key in this test");
        float before = 0.0F;
        for (HitKind kind : HitKind.values()) {
            float seconds = HitStopRules.seconds(kind, false, 1.0F, defaults());
            assertTrue(seconds > 0.0F, kind + " holds nothing");
            assertTrue(seconds >= before, kind + " is held shorter than the lighter kind before it");
            before = seconds;
        }
    }

    @Test
    void theStepsBetweenLightAndHeavyCanBeFelt() {
        float combo = HitStopRules.seconds(HitKind.COMBO, false, 1.0F, defaults());
        float chargedCombo = HitStopRules.seconds(HitKind.COMBO, true, 1.0F, defaults());
        float last = HitStopRules.seconds(HitKind.LAST, false, 1.0F, defaults());
        float impact = HitStopRules.seconds(HitKind.SECOND_IMPACT, false, 1.0F, defaults());
        // One picture at 60 pictures a second is 0.017 s; two of them are the least that shows.
        assertTrue(chargedCombo - combo > 0.033F, "a charged punch feels like a plain one");
        assertTrue(last - combo > 0.033F, "the last punch feels like the first");
        assertTrue(impact >= 2.0F * combo, "the second impact is not clearly heavier than a punch");
    }

    @Test
    void blackFlashIsManyTimesHeavierThanAPlainHit() {
        // The author, Dec 23: attacks of the black lightning have "many times" the impact of standard attacks.
        float flash = HitStopRules.seconds(HitKind.BLACK_FLASH, false, 1.0F, defaults());
        assertTrue(flash >= 5.0F * HitStopRules.seconds(HitKind.COMBO, false, 1.0F, defaults()));
        assertTrue(flash >= 2.0F * HitStopRules.seconds(HitKind.SPECIAL, false, 1.0F, defaults()));
    }

    @Test
    void aComboNeverStandsStillInARow() {
        // The heaviest style and a charged punch: the picture must be back with the game before
        // the next punch lands. The bare hands swing 4 times a second, this
        // style slower. The fastest style (4.6 times) has shorter holds.
        double heaviest = defaultOf("style.todo.hitStopStrength");
        for (boolean charged : new boolean[] {false, true}) {
            float hold = HitStopRules.seconds(HitKind.COMBO, charged, (float) heaviest, defaults());
            assertTrue(hold + HitStopRules.catchUpSeconds(hold) < 0.25F, "charged=" + charged + ": " + hold + " s");
        }
    }

    @Test
    void todosSeriesIsHeldLongerButNeverIntoItsNextBlow() {
        // His fists go through the enemy (the author, Dec 26). From contact to contact his series takes half a second at least.
        double series = defaultOf("style.todo.seriesHitStop");
        assertTrue(series > defaultOf("style.todo.hitStopStrength"), "his series is no heavier than the rest");
        for (boolean charged : new boolean[] {false, true}) {
            float hold = HitStopRules.seconds(HitKind.COMBO, charged, (float) series, defaults());
            assertTrue(hold + HitStopRules.catchUpSeconds(hold) < 0.5F, "charged=" + charged + ": " + hold + " s");
        }
    }

    @Test
    void todoIsHeavierAndItadoriSharper() {
        assertTrue(defaultOf("style.todo.hitStopStrength") > 1.0);
        assertTrue(defaultOf("style.itadori.hitStopStrength") < 1.0);
    }
}
