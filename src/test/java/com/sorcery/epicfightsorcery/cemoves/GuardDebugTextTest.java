package com.sorcery.epicfightsorcery.cemoves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The sentences of {@code /sorcery debug guard}. The author reads them in game to decide what to
 * fix, so a wrong "you can block" would send him looking in the wrong place.
 */
class GuardDebugTextTest {

    private static final String SKILL = "epicfight:guard";

    @Test
    void everythingInPlaceSaysYouCanBlockAndCeGuardPays() {
        List<String> lines = GuardDebugText.checklist("Steve", true, SKILL, "nothing", null, true, true, 1.0F);

        assertEquals("Guard check for Steve", lines.get(0));
        assertTrue(lines.contains("=> You can block: hold the right mouse button and face the attacker."));
        assertTrue(lines.contains("=> CE Guard will pay for the next block from the Focus."));
        assertTrue(lines.contains("[ok] 6. Focus: 100%"));
        assertFalse(String.join("\n", lines).contains("[NO]"));
    }

    @Test
    void vanillaModeIsNamedWithItsKey() {
        List<String> lines = GuardDebugText.checklist("Steve", false, SKILL, "nothing", null, true, true, 1.0F);

        assertTrue(lines.contains("[NO] 1. Battle mode: off. Press R (Epic Fight's switch mode key)."));
        assertTrue(lines.contains("=> You cannot block yet. Fix the lines marked [NO]."));
    }

    @Test
    void aMissingGuardSkillGivesTheCommandAndDoesNotJudgeTheHand() {
        List<String> lines = GuardDebugText.checklist("Steve", true, null, "Bread", null, true, true, 1.0F);

        assertTrue(lines.contains("[NO] 2. Guard skill: none. A Sorcerer gets it within a second. A Human learns it"
            + " from a skill book, or type /epicfight skill add @s guard epicfight:guard"));
        assertTrue(lines.contains("     3. In the hand: Bread. Checked once you have the Guard skill."));
        assertTrue(lines.contains("=> You cannot block yet. Fix the lines marked [NO]."));
    }

    @Test
    void aHandThatCannotGuardSaysWhy() {
        List<String> lines = GuardDebugText.checklist("Steve", true, SKILL, "Bow", "Take a sword.", true, true, 1.0F);

        assertTrue(lines.contains("[NO] 3. In the hand: Bow. Take a sword."));
        assertTrue(lines.contains("=> You cannot block yet. Fix the lines marked [NO]."));
    }

    @Test
    void aHumanWithASwordCanBlockButCeGuardDoesNotPay() {
        List<String> lines = GuardDebugText.checklist("Steve", true, SKILL, "Iron Sword", null, false, false, 1.0F);

        assertTrue(lines.contains("=> You can block: hold the right mouse button and face the attacker."));
        assertTrue(lines.contains("=> CE Guard will not pay for a block yet. Stamina pays."));
    }

    @Test
    void anEmptyFocusOrAClosedStepMeansStaminaPays() {
        List<String> empty = GuardDebugText.checklist("Steve", true, SKILL, "nothing", null, true, true, 0.0F);
        assertTrue(empty.contains("[NO] 6. Focus: 0%, nothing to pay with. Type /sorcery energy focus 100"));
        assertTrue(empty.contains("=> CE Guard will not pay for a block yet. Stamina pays."));

        List<String> closed = GuardDebugText.checklist("Steve", true, SKILL, "nothing", null, true, false, 1.0F);
        assertTrue(closed.contains("[NO] 5. CE Guard step: not open. Earn the feat, or type /sorcery feats grant ce_guard"));
        assertTrue(closed.contains("=> CE Guard will not pay for a block yet. Stamina pays."));
    }

    @Test
    void aPaymentLineShowsWhoPaidWhat() {
        assertEquals(
            "Block cost 0.60 stamina. CE Guard: the Focus paid 0.60 (Focus 100% -> 80%), stamina pays 0.00.",
            GuardDebugText.payment(true, true, 0.6F, 1.0F, 0.8F, 0.0F));
        assertEquals(
            "Block cost 0.60 stamina. CE Guard: the Focus paid 0.30 (Focus 10% -> 0%), stamina pays 0.30.",
            GuardDebugText.payment(true, true, 0.6F, 0.1F, 0.0F, 0.3F));
    }

    @Test
    void aPaymentLineSaysWhyTheFocusPaidNothing() {
        assertEquals("Block cost 0.60 stamina. A Human has no CE Guard: stamina pays all of it.",
            GuardDebugText.payment(false, false, 0.6F, 1.0F, 1.0F, 0.6F));
        assertEquals("Block cost 0.60 stamina. CE Guard is not open yet: stamina pays all of it.",
            GuardDebugText.payment(true, false, 0.6F, 1.0F, 1.0F, 0.6F));
        assertEquals("Block cost 0.60 stamina. CE Guard: the Focus is empty, stamina pays all of it.",
            GuardDebugText.payment(true, true, 0.6F, 0.0F, 0.0F, 0.6F));
    }

    @Test
    void aBlockedLineTellsTheFeatStory() {
        assertEquals("Blocked 13.0 damage from Vindicator. The CE Guard feat is earned: CE Guard is open now.",
            GuardDebugText.blocked("Vindicator", 13.0F, true, false, true, 10.0F));
        assertEquals(
            "Blocked 3.0 damage from Zombie. No feat: it needs a hit above 10.0 from a hostile mob,"
                + " outside creative mode and peaceful difficulty.",
            GuardDebugText.blocked("Zombie", 3.0F, true, false, false, 10.0F));
        // Nothing to add once CE Guard is open, or for a Human.
        assertEquals("Blocked 3.0 damage from Zombie.", GuardDebugText.blocked("Zombie", 3.0F, true, true, false, 10.0F));
        assertEquals("Blocked 3.0 damage from Zombie.", GuardDebugText.blocked("Zombie", 3.0F, false, false, false, 10.0F));
    }

    @Test
    void aGuardKeyLineSaysWhetherTheGuardWentUp() {
        assertEquals("Guard raised.", GuardDebugText.guardKey(true, true));
        assertEquals("Guard key pressed, but what you hold cannot guard.", GuardDebugText.guardKey(false, true));
        assertEquals("Guard key pressed, but you cannot guard right now (in the air, stunned or busy).",
            GuardDebugText.guardKey(true, false));
    }

    @Test
    void aBlockSaysWhyItWasNoParryOnlyWhenThatHelps() {
        assertEquals("0.30 s too early", GuardDebugText.noParry(check(ParryTimer.Verdict.RAISED_TOO_EARLY, 13, 5)));
        assertEquals("0.05 s too early", GuardDebugText.noParry(check(ParryTimer.Verdict.RAISED_TOO_EARLY, 8, 0)));
        assertEquals("", GuardDebugText.noParry(check(ParryTimer.Verdict.RAISED_TOO_EARLY, 60, 52)), "a guard held on purpose");
        assertEquals("raised again too soon", GuardDebugText.noParry(check(ParryTimer.Verdict.TAPPED, 2, 0)));
        assertEquals("not pressed again", GuardDebugText.noParry(check(ParryTimer.Verdict.KEPT_HELD, 2, 0)));
        assertEquals("one per block", GuardDebugText.noParry(check(ParryTimer.Verdict.ALREADY_PARRIED, 4, 0)));
        assertEquals("", GuardDebugText.noParry(check(ParryTimer.Verdict.PARRIED, 2, 0)));
        assertEquals("", GuardDebugText.noParry(check(ParryTimer.Verdict.NO_WINDOW, 0, 0)));
    }

    @Test
    void thePanelSaysWhatTheParryWouldDoNow() {
        assertEquals("OPEN, 0.25 s left", GuardDebugText.parryNow(check(ParryTimer.Verdict.PARRIED, 3, 0), true, 8, 13));
        assertEquals("over, this is a block now", GuardDebugText.parryNow(check(ParryTimer.Verdict.RAISED_TOO_EARLY, 9, 1), true, 8, 7));
        assertEquals("none: raised again too soon", GuardDebugText.parryNow(check(ParryTimer.Verdict.TAPPED, 1, 0), true, 8, 15));
        assertEquals("wait 0.50 s", GuardDebugText.parryNow(check(ParryTimer.Verdict.PARRIED, 6, 0), false, 8, 10));
        assertEquals("ready", GuardDebugText.parryNow(check(ParryTimer.Verdict.NO_WINDOW, 0, 0), false, 8, 0));
        assertEquals("off in the config", GuardDebugText.parryNow(check(ParryTimer.Verdict.NO_WINDOW, 0, 0), true, 0, 0));
    }

    @Test
    void theFileSaysHowEveryHitOnTheGuardWasJudged() {
        assertEquals("parried, guard up for 0.15 s", GuardDebugText.parryCheck(check(ParryTimer.Verdict.PARRIED, 3, 0)));
        for (ParryTimer.Verdict verdict : ParryTimer.Verdict.values()) {
            assertEquals(verdict == ParryTimer.Verdict.PARRIED, !GuardDebugText.parryCheck(check(verdict, 3, 0)).startsWith("not parried"),
                verdict.name());
        }
    }

    private static ParryTimer.Result check(ParryTimer.Verdict verdict, int held, int late) {
        return new ParryTimer.Result(verdict, held, late);
    }

    @Test
    void aParryThatFilledTheFocusSaysWhatItPaid() {
        assertEquals("The parry moved 20.0 cursed energy into the Focus, 30.0 left. Enough for the charged specials to come: yes.",
            GuardDebugText.parryFilled(50.0F, 30.0F, true));
        assertEquals("The parry moved 5.0 cursed energy into the Focus, 0.0 left. Enough for the charged specials to come: no.",
            GuardDebugText.parryFilled(5.0F, 0.0F, false));
    }
}
