package com.sorcery.epicfightsorcery.dev.fightlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import org.junit.jupiter.api.Test;

/** The fight log's lines say what happened in words a tester can read in the middle of a fight. */
class FightLogTextTest {

    @Test
    void anAttackIsNamedReadablyAndNotByItsClip() {
        assertEquals("Punch 2", FightLogText.moveName("divergent_fist_auto_2"));
        assertEquals("Punch 1", FightLogText.moveName("fist_auto1"));
        assertEquals("Attack 3", FightLogText.moveName("sword_auto3"));
        assertEquals("Dash attack", FightLogText.moveName("divergent_fist_dash"));
        assertEquals("Air attack", FightLogText.moveName("fist_air_slash"));
        // The clips of the fighting styles, whose names do not all say "fist" or "air" as a word of its own.
        assertEquals("Punch 4", FightLogText.moveName("divergent_fist_b_auto_4"));
        assertEquals("Attack 3", FightLogText.moveName("loose_b_auto_3"));
        assertEquals("Dash attack", FightLogText.moveName("compact_b_dash_charge"));
        assertEquals("Air attack", FightLogText.moveName("planted_b_air"));
        assertEquals("Air attack", FightLogText.moveName("loose_b_airslash"));
        assertEquals("Attack 4", FightLogText.moveName("divergent_fist_b_series_4"));
        // The second drawing of a hit.
        assertEquals("Punch 4", FightLogText.moveName("divergent_fist_b_auto_4_follow"));
        assertEquals("Dash attack", FightLogText.moveName("divergent_fist_b_dash_charge"));
        // Not an air attack: "air" is only part of a word here.
        assertEquals("Dropkick", FightLogText.moveName("planted_b_dropkick"));
        // The names the mod registers today: the later drawings of the specials.
        assertEquals("Dropkick", FightLogText.moveName("planted_b_dropkick_drive"));
        assertEquals("Dropkick", FightLogText.moveName("planted_b_dropkick_drive_near"));
        assertEquals("Slide kick", FightLogText.moveName("compact_b_slide_kick_kip"));
        assertEquals("Guard ram", FightLogText.moveName("divergent_fist_b_guard_ram_charge"));
        assertEquals("Slide", FightLogText.moveName("compact_b_slide_rush"));
        assertEquals("Final blow", FightLogText.moveName("compact_b_final_blow_impact"));
        assertEquals("Counter barrage", FightLogText.moveName("compact_b_counter_barrage"));
        assertEquals("Rising uppercut", FightLogText.moveName("compact_b_rising_uppercut"));
        assertEquals("Airborne kick", FightLogText.moveName("compact_b_airborne_kick"));
        assertEquals("Leap low circle", FightLogText.moveName("chase_b_low_circle"));
        assertEquals("Leap forward", FightLogText.moveName("chase_b_forward"));
        assertEquals("Leap forward", FightLogText.moveName("chase_b_forward_far"));
        assertEquals("Dash attack", FightLogText.moveName("chase_b_dash_charge"));
        assertEquals("Repair swing", FightLogText.moveName("repair_swing"));
        // A vanilla punch outside battle mode has no clip.
        assertEquals("Hit", FightLogText.moveName(""));
        assertEquals("Hit", FightLogText.moveName(null));
    }

    @Test
    void aHitSaysDamageAttackAndTarget() {
        assertEquals("Punch 2: 3.8 to Zombie", FightLogText.hit("Punch 2", 3.75F, "Zombie", false, 0.0F, 0.0F));
        assertEquals("Punch 1: 9.8 to Zombie (+6.0 from Focus 100%)",
            FightLogText.hit("Punch 1", 9.75F, "Zombie", true, 6.0F, 1.0F));
        // A charge that added no damage of its own still says what it cost.
        assertEquals("Punch 1: 3.8 to Zombie (Focus 20% spent)",
            FightLogText.hit("Punch 1", 3.75F, "Zombie", true, 0.0F, 0.2F));
        assertEquals("Zombie hit you: 3.0", FightLogText.taken("Zombie", 3.0F));
    }

    @Test
    void theSecondImpactSaysDamageEffectAndDelay() {
        assertEquals("Second impact: 6.0 to Zombie, stun 0.8 s, 1.0 s after punch",
            FightLogText.secondImpact("Zombie", 6.0F, true, 0.8F, false, 20L));
        assertEquals("Second impact: 6.0 to Zombie, killed, 1.0 s after punch",
            FightLogText.secondImpact("Zombie", 6.0F, false, 0.8F, true, 20L));
        // An impact a test made has no punch before it.
        assertEquals("Second impact: 6.0 to Zombie, no stun",
            FightLogText.secondImpact("Zombie", 6.0F, false, 0.8F, false, -1L));
        assertEquals("Second impact stopped: Zombie took none of 6.0", FightLogText.secondImpactStopped("Zombie", 6.0F));
        assertEquals("Divergent Fist: impact in 1.0 s for 1 of 4 cells", FightLogText.techniqueFires("1 of 4 cells", 20));
        assertEquals("Divergent Fist did not fire: 0.6 of 4 cells, needs 1", FightLogText.techniqueFocusTooLow("0.6 of 4 cells", "1"));
        assertEquals("Divergent Fist: the punch killed the target, Focus kept", FightLogText.techniqueNoImpact(true));
        assertEquals("Divergent Fist: the punch dealt no damage, Focus kept", FightLogText.techniqueNoImpact(false));
        assertEquals("Second impact lost: the target is gone, Focus kept", FightLogText.secondImpactLost(true));
        assertEquals("Second impact lost: the target is gone, or you died", FightLogText.secondImpactLost(false));
    }

    @Test
    void theTimedHitSaysDamageAndHowFarTheTapWasFromTheTouch() {
        assertEquals("Timed hit: 4.5 to Zombie, tap at the touch", FightLogText.timedHit("Zombie", 4.5F, false, 0L));
        assertEquals("Timed hit: 4.5 to Zombie, tap 0.10 s after the touch", FightLogText.timedHit("Zombie", 4.5F, false, 2L));
        assertEquals("Timed hit: 4.5 to Zombie, killed, tap 0.05 s after the touch", FightLogText.timedHit("Zombie", 4.5F, true, 1L));
        assertEquals("Timed hit missed: tap 0.10 s too early", FightLogText.timedHitMissed(true, 2L));
        assertEquals("Timed hit missed: tap 0.05 s too late", FightLogText.timedHitMissed(false, 1L));
        assertEquals("Timed hit held off: key pressed 0.25 s before, wait 0.50 s", FightLogText.timedHitHeldOff(5L, 10L));
    }

    @Test
    void aKillSaysWhetherItCountedAndWhyNot() {
        assertEquals("Kill counts for Echo, 2 of 5", FightLogText.killCounts(StyleStep.ECHO, 2, 5, ""));
        assertEquals("Kill counts for Echo, 2 of 5, only by debug mode (creative)",
            FightLogText.killCounts(StyleStep.ECHO, 2, 5, "creative"));
        assertEquals("Kill does not count for Mastery: you lost health in this fight",
            FightLogText.killDoesNotCount(StyleStep.MASTERY, "you lost health in this fight"));
    }

    @Test
    void theLastHitOfAComboSaysWhoGotWhichEffect() {
        assertEquals("Last hit: Zombie stunned 0.6 s, pushed 1.0 blocks",
            FightLogText.finisher("Last hit", "Zombie", true, true, 0.6F, true, true, 1.0F));
        assertEquals("Last hit: Zombie stunned 0.5 s", FightLogText.finisher("Last hit", "Zombie", true, true, 0.5F, false, false, 0.0F));
        assertEquals("Last hit: Iron Golem cannot be stunned, no push",
            FightLogText.finisher("Last hit", "Iron Golem", true, false, 0.6F, true, false, 1.0F));
        assertEquals("Last hit: Zombie takes the clip's stun, pushed 0.5 blocks",
            FightLogText.finisher("Last hit", "Zombie", false, false, 0.0F, true, true, 0.5F));
        assertEquals("Last hit: Zombie stunned 0.6 s, no push on this target",
            FightLogText.finisher("Last hit", "Zombie", true, true, 0.6F, true, false, 1.0F));
        assertEquals("Counter: Zombie stunned 1.4 s, pushed 0.4 blocks",
            FightLogText.finisher("Counter", "Zombie", true, true, 1.4F, true, true, 0.4F));
    }

    @Test
    void aBlockSaysWhoPaid() {
        assertEquals("Block cost 2.0 stamina, energy paid 20%", FightLogText.blockPaid(2.0F, 0.5F, 0.3F));
        assertEquals("Block cost 2.0 stamina, stamina paid all", FightLogText.blockPaid(2.0F, 0.0F, 0.0F));
        assertEquals("Blocked Zombie: 3.0", FightLogText.blocked("Zombie", 3.0F, ""));
        assertEquals("Training dummy: stun ended after 0.9 s", FightLogText.stunEnded("Training dummy", 18));
    }

    @Test
    void aParryAndANearMissSayHowTheTimingWas() {
        assertEquals("PARRIED Zombie: 3.0, 0.2 s into the block", FightLogText.parried("Zombie", 3.0F, 3));
        assertEquals("PARRIED Zombie: 3.0", FightLogText.parried("Zombie", 3.0F, -1));
        assertEquals("Parry: Focus 20% -> 100%", FightLogText.parryFilled(0.2F, 1.0F));
        String nearMiss = FightLogText.blocked("Zombie", 3.0F, "0.30 s too early");
        assertEquals("Blocked Zombie: 3.0, no parry: 0.30 s too early", nearMiss);
        assertEquals(nearMiss, FightLogLines.fit(nearMiss));
    }

    @Test
    void theLinesForTheScreenAreShort() {
        // The screen part is about 60 letters wide at the usual names.
        assertTrue(FightLogText.secondImpact("Zombie", 6.0F, true, 0.8F, false, 20L).length() <= 60);
        assertTrue(FightLogText.timedHit("Zombie", 4.5F, true, 2L).length() <= 60);
        assertTrue(FightLogText.timedHitHeldOff(99L, 100L).length() <= 60);
        assertTrue(FightLogText.finisher("Last hit", "Zombie", true, true, 0.6F, true, true, 1.0F).length() <= 60);
        assertTrue(FightLogText.hit("Punch 1", 9.75F, "Zombie", true, 6.0F, 1.0F).length() <= 60);
    }

    @Test
    void aLineOfTheFileHasTimeOwnerAndDetails() {
        assertEquals("12:03:55 t=2400 Dev | Punch 2: 3.8 to Zombie | clip=divergent_fist_auto_2",
            FightLogText.fileLine("12:03:55", 2400L, "Dev", "Punch 2: 3.8 to Zombie", "clip=divergent_fist_auto_2"));
        // A line the screen does not show has only its details.
        assertEquals("12:03:55 t=2400 Dev | Guard raised.", FightLogText.fileLine("12:03:55", 2400L, "Dev", "", "Guard raised."));
        assertEquals("now: ce=18.0 focus=40% step=echo style=itadori profile=balanced",
            FightLogText.state(18.0F, 0.4F, "echo", "itadori", "balanced"));
    }

    @Test
    void aNameWithALineBreakCannotSplitALineOfTheFile() {
        String line = FightLogText.fileLine("12:03:55", 1L, "Dev", "Hit: 1.0 to Bad\nName", "");
        assertFalse(line.contains("\n"));
        assertTrue(line.endsWith("Bad Name"));
    }

    @Test
    void aKillWithASpecialNamesTheSpecialAndBothCountsAndTheNextLineSaysTheStepIsOpen() {
        assertEquals("Kill counts for Rhythm: Flying kick 2 of 3, 5 of 12 in all",
            FightLogText.specialKillCounts("Flying kick", 2, 3, 5, 12, ""));
        assertEquals("Kill counts for Rhythm: Flying kick 3 of 3, 12 of 12 in all, only by debug mode (the mob never attacked you)",
            FightLogText.specialKillCounts("Flying kick", 3, 3, 12, 12, "the mob never attacked you"));
        assertEquals("Rhythm is open", FightLogText.stepOpened(StyleStep.RHYTHM));
    }
}
