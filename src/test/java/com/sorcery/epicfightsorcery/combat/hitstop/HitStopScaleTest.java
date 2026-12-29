package com.sorcery.epicfightsorcery.combat.hitstop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/** The author's rule, checked on the config's own defaults: the stronger the attack, the stronger its impact. */
class HitStopScaleTest {

    private static final Map<HitKind, String> KEYS = Map.of(
        HitKind.TAKEN, "hitStop.takenSeconds", HitKind.COMBO, "hitStop.comboSeconds", HitKind.SPRINT, "hitStop.sprintFreezeSeconds",
        HitKind.AIR, "hitStop.airFreezeSeconds", HitKind.LAST, "hitStop.lastHitFreezeSeconds", HitKind.SECOND_IMPACT, "hitStop.secondImpactSeconds",
        HitKind.TIMED, "hitStop.timedSeconds", HitKind.SPECIAL, "hitStop.specialFreezeSeconds", HitKind.HEAVY, "hitStop.heavyFreezeSeconds",
        HitKind.BLACK_FLASH, "hitStop.blackFlashStopSeconds");
    private static final String HEAVIEST = "hitStop.heaviestFreezeSeconds";

    private static double defaultOf(String key) {
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            if (SorceryConfig.keyOf(value).equals(key)) {
                return ((Number) value.getDefault()).doubleValue();
            }
        }
        throw new AssertionError("no config key '" + key + "'");
    }

    /** The start values of the config, with the lengths of one of the sets the author compares. */
    private static HitStopRules.Tuning with(HitStopSet set) {
        Map<HitKind, Float> seconds = new EnumMap<>(HitKind.class);
        KEYS.forEach((kind, key) -> seconds.put(kind, (float) defaultOf(key)));
        seconds.put(HitKind.HEAVIEST, (float) defaultOf(HEAVIEST));
        set.seconds().forEach((kind, held) -> seconds.put(kind, held.floatValue()));
        return new HitStopRules.Tuning(true, (float) defaultOf("hitStop.strength"), seconds,
            (float) defaultOf("hitStop.chargedExtraSeconds"));
    }

    private static HitStopRules.Tuning defaults() {
        return with(HitStopSet.START);
    }

    @Test
    void theSettingsBeginWithTheSetTheAuthorPicked() {
        assertEquals(HitKind.values().length, KEYS.size() + 1, "a kind of hit has no config key in this test");
        assertEquals(HitStopSet.MEDIUM, HitStopSet.START);
        assertFalse(HitStopSet.START.seconds().isEmpty());
        HitStopSet.START.seconds().forEach((kind, held) ->
            assertEquals(held, defaultOf(kind == HitKind.HEAVIEST ? HEAVIEST : KEYS.get(kind)), kind.words()));
    }

    /** The second impact, the timed hit and Black Flash have lengths of their own and are in no set. */
    @Test
    void inEverySetTheHeavierBlowIsHeldLongerInEveryStyle() {
        List<HitKind> ladder = List.of(HitKind.COMBO, HitKind.SPRINT, HitKind.LAST, HitKind.SPECIAL, HitKind.HEAVY, HitKind.HEAVIEST);
        for (HitStopSet set : HitStopSet.values()) {
            for (int rung = 1; rung < ladder.size(); rung++) {
                HitKind lighter = ladder.get(rung - 1);
                HitKind heavier = ladder.get(rung);
                assertTrue(HitStopRules.seconds(heavier, false, 1.0F, with(set)) >= HitStopRules.seconds(lighter, false, 1.0F, with(set)), set + ": " + heavier);
            }
            // The last hit of the style whose series is held longest, against a special of the sharpest one.
            float last = HitStopRules.seconds(HitKind.LAST, false, (float) Math.max(defaultOf("style.todo.lastHoldSeconds") / set.seconds(HitKind.LAST), defaultOf("style.todo.hitStopStrength")), with(set));
            float run = HitStopRules.seconds(HitKind.SPRINT, false, (float) defaultOf("style.todo.hitStopStrength"), with(set));
            assertTrue(last >= run, set + ": a last hit " + last + " s, a hit out of a run " + run + " s");
            float special = HitStopRules.seconds(HitKind.SPECIAL, false, (float) defaultOf("style.itadori.hitStopStrength"), with(set));
            assertTrue(special >= last, set + ": a special " + special + " s, a last hit " + last + " s");
        }
    }

    @Test
    void theHitsOfASeriesAreTheSameInEverySet() {
        for (HitStopSet set : HitStopSet.values()) {
            assertEquals(EnumSet.of(HitKind.SPRINT, HitKind.AIR, HitKind.LAST, HitKind.SPECIAL, HitKind.HEAVY, HitKind.HEAVIEST),
                set.seconds().keySet(), set.word());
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
        // Attacks of the black lightning have "many times" the impact of standard attacks.
        for (HitStopSet set : HitStopSet.values()) {
            float flash = HitStopRules.seconds(HitKind.BLACK_FLASH, false, 1.0F, with(set));
            assertTrue(flash >= 5.0F * HitStopRules.seconds(HitKind.COMBO, false, 1.0F, with(set)), set.word());
            assertTrue(flash > HitStopRules.seconds(HitKind.HEAVIEST, false, 1.0F, with(set)), set.word());
        }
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
        // His fists go through the enemy. From contact to contact his series takes half a second at least.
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
