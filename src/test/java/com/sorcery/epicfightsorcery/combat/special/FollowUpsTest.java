package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** What the special key gives after a hit that landed, in every style. Plain Java, no Minecraft needed. */
class FollowUpsTest {

    @Test
    void noStyleHasTwoMovesForOneHitAndOneKey() {
        Set<List<Object>> places = new HashSet<>();
        for (FollowUps.Row row : FollowUps.TABLE) {
            assertTrue(places.add(List.of(row.style(), row.hit(), row.held())), "twice: " + row);
        }
    }

    /** A leap counts in the chase and is paid by its rules, so it belongs to that style, and nothing else belongs to it. */
    @Test
    void theLeapsBelongToTheChaseAndToNobodyElse() {
        for (FollowUps.Row row : FollowUps.TABLE) {
            assertEquals(ChaseRules.chases(row.style()), row.move().isLeap(), row.toString());
        }
    }

    @Test
    void theChaseHasALeapAfterEveryHitThatLands() {
        for (Opening hit : Opening.values()) {
            assertEquals(hit != Opening.BLOCKED, FollowUps.of(FightingStyle.FOLDING, hit, Held.NONE).isPresent(), hit.name());
        }
        assertEquals(Optional.of(SpecialMove.CHASE_HEADBUTT), FollowUps.of(FightingStyle.FOLDING, Opening.LAST, Held.NONE));
        assertEquals(Optional.of(SpecialMove.CHASE_ROUND), FollowUps.of(FightingStyle.FOLDING, Opening.LAST, Held.LEFT));
    }

    /** The kick from behind is the answer to a shield, so a hit that was stopped opens it. So it is with the Brawler's knee. Nothing else, in no other style. */
    @Test
    void aBlockedHitOpensOnlyTheKickFromBehindAndTheKnee() {
        for (FightingStyle style : FightingStyle.values()) {
            for (Held held : Held.values()) {
                boolean kicks = style == FightingStyle.FOLDING && (held == Held.LEFT || held == Held.RIGHT);
                boolean knees = style == FightingStyle.STEP_IN && held == Held.NONE;
                assertEquals(kicks ? Optional.of(SpecialMove.CHASE_ROUND) : knees ? Optional.of(SpecialMove.KNEE_UP) : Optional.empty(), FollowUps.of(style, Opening.BLOCKED, held), style + " " + held);
            }
        }
    }

    /** With every key: whoever is stopped wants the guard open, whichever way he walks. */
    @Test
    void behindAGuardEveryKeyGivesTheKnee() {
        ChaseState state = new ChaseState();
        state.hitOpens(FightingStyle.STEP_IN, Opening.BLOCKED);
        for (Held held : Held.values()) {
            assertEquals(SpecialMove.KNEE_UP, state.choice().with(held), held.name());
        }
        assertTrue(state.mayExtend(SpecialMove.KNEE_UP));
    }

    /** The author's pick: the Powerhouse ends his series with both hands from above, whichever movement key is held. */
    @Test
    void todoEndsHisSeriesWithTheHammer() {
        ChaseState state = new ChaseState();
        state.hitOpens(FightingStyle.BRACED, Opening.LAST);
        for (Held held : Held.values()) {
            assertEquals(SpecialMove.HAMMER, state.choice().with(held), held.name());
        }
        for (Opening hit : List.of(Opening.COMBO, Opening.SPRINT, Opening.AIR)) {
            assertTrue(FollowUps.TABLE.stream().noneMatch(row -> row.hit() == hit && row.move() == SpecialMove.HAMMER), hit.name());
        }
    }

    /** The Brawler waits for a blow with "sneak" held, inside the series; after its last hit he leaps up, unless he goes to the side. */
    @Test
    void sneakGivesItadorisStanceAndTheLastHitHisUppercut() {
        for (Opening hit : Opening.values()) {
            for (Held held : Held.values()) {
                boolean waits = hit == Opening.COMBO && held == Held.SNEAK;
                assertEquals(waits, FollowUps.of(FightingStyle.STEP_IN, hit, held).equals(Optional.of(SpecialMove.COUNTER_BARRAGE)), hit + " " + held);
                boolean leaps = hit == Opening.LAST && held == Held.NONE;
                assertEquals(leaps, FollowUps.of(FightingStyle.STEP_IN, hit, held).equals(Optional.of(SpecialMove.RISING_UPPERCUT)), hit + " " + held);
            }
        }
    }

    /** Base answers behind his forearms after every hit on the ground; a side key inside the series is the roll with the back kick. */
    @Test
    void afterAHitTheBaseGivesReturnBlow() {
        for (Opening hit : List.of(Opening.COMBO, Opening.LAST)) {
            assertEquals(Optional.of(SpecialMove.RETURN_BLOW), FollowUps.of(FightingStyle.DIVERGENT, hit, Held.NONE), hit.name());
        }
        for (Held side : List.of(Held.LEFT, Held.RIGHT)) {
            assertEquals(Optional.of(SpecialMove.BACK_KICK), FollowUps.of(FightingStyle.DIVERGENT, Opening.COMBO, side), side.name());
            assertEquals(Optional.empty(), FollowUps.of(FightingStyle.DIVERGENT, Opening.LAST, side), side.name());
        }
        for (Opening hit : List.of(Opening.SPRINT, Opening.AIR)) {
            assertFalse(FollowUps.any(FightingStyle.DIVERGENT, hit), hit.name());
        }
    }

    /** Base waits for a blow with "sneak" held, inside the series; after its last hit the key has no row, and Return Blow comes. */
    @Test
    void sneakGivesTheBaseItsStance() {
        assertEquals(Optional.of(SpecialMove.ANSWER_STANCE), FollowUps.of(FightingStyle.DIVERGENT, Opening.COMBO, Held.SNEAK));
        ChaseState state = new ChaseState();
        state.hitOpens(FightingStyle.DIVERGENT, Opening.LAST);
        assertEquals(SpecialMove.RETURN_BLOW, state.choice().with(Held.SNEAK));
    }

    /** Whoever holds a key without a row gets the move without a key; with no such move either, the key gives nothing new. */
    @Test
    void aKeyWithoutARowGivesTheMoveWithoutAKey() {
        FollowUpChoice storm = new FollowUpChoice(FightingStyle.FOLDING, Optional.of(SpecialMove.CHASE_STORM), Optional.of(Opening.AIR), Optional.empty());
        FollowUpChoice onlyKeys = new FollowUpChoice(FightingStyle.FOLDING, Optional.empty(), Optional.of(Opening.COMBO), Optional.empty());
        for (Held held : Held.values()) {
            assertEquals(SpecialMove.CHASE_STORM, storm.with(held), held.name());
        }
        assertNull(onlyKeys.with(Held.NONE));
        assertEquals(SpecialMove.CHASE_OFF, onlyKeys.with(Held.BACK));
    }

    /** The Powerhouse between two hits of the series. */
    @Test
    void theShoulderFollowsAComboHit() {
        for (Held held : Held.values()) {
            assertEquals(held == Held.NONE ? Optional.of(SpecialMove.SHOULDER_SHOVE) : Optional.empty(), FollowUps.of(FightingStyle.BRACED, Opening.COMBO, held)
                .filter(move -> move == SpecialMove.SHOULDER_SHOVE), held.name());
        }
        assertTrue(FollowUps.gives(FightingStyle.BRACED, SpecialMove.SHOULDER_SHOVE));
        assertTrue(FollowUps.TABLE.stream().noneMatch(row -> row.move() == SpecialMove.GROUND_BLOW));
        for (Held side : new Held[] {Held.LEFT, Held.RIGHT}) {
            assertEquals(Optional.of(SpecialMove.SIDE_SWEEP), FollowUps.of(FightingStyle.BRACED, Opening.COMBO, side));
        }
        assertEquals(Optional.of(SpecialMove.BRACE_ANSWER), FollowUps.of(FightingStyle.BRACED, Opening.COMBO, Held.SNEAK));
        assertEquals(Optional.empty(), FollowUps.of(FightingStyle.BRACED, Opening.COMBO, Held.BACK));
    }

    /** One hit opens one follow-up, for as long as its clip plays, and a blow taken closes it. */
    @Test
    void aHitOfAnyStyleOpensWhatTheTableSays() {
        for (FightingStyle style : FightingStyle.values()) {
            for (Opening hit : Opening.values()) {
                for (int end = 0; end < 3; end++) {
                    ChaseState state = new ChaseState();
                    state.hitOpens(style, hit);
                    assertEquals(FollowUps.any(style, hit), state.isWayOpen(), style + " " + hit);
                    if (!state.isWayOpen()) {
                        continue;
                    }
                    for (Held held : Held.values()) {
                        assertEquals(FollowUps.of(style, hit, held).or(() -> FollowUps.of(style, hit, Held.NONE)).orElse(null), state.choice().with(held));
                    }
                    switch (end) {
                        case 0 -> state.followUpBegins();
                        case 1 -> state.tooLate();
                        default -> state.end();
                    }
                    assertNull(state.choice());
                    assertFalse(state.isWayOpen());
                    assertFalse(state.isOver(), "it is no chase");
                }
            }
        }
    }

    /** Return Blow, the liver blow, the knee and the side sweep after a hit before the last go on with the series; nothing else does. How often is asked of their cooldowns. */
    @Test
    void eachStyleGoesOnWithItsSeriesByItsOwnSpecials() {
        for (FollowUps.Row row : FollowUps.TABLE) {
            boolean toASide = row.held() == Held.LEFT || row.held() == Held.RIGHT;
            boolean extended = row.hit() == Opening.COMBO
                && (row.style() == FightingStyle.STEP_IN || row.style() == FightingStyle.BRACED) && toASide || row.move() == SpecialMove.KNEE_UP
                || row.move() == SpecialMove.RETURN_BLOW && row.hit() == Opening.COMBO;
            assertEquals(extended, FollowUps.extendsTheSeries(row.move(), row.hit()), row.toString());
        }
        ChaseState state = new ChaseState();
        assertFalse(state.mayExtend(SpecialMove.LIVER_BLOW), "out of standing");
        state.hitOpens(FightingStyle.STEP_IN, Opening.LAST);
        assertFalse(state.mayExtend(SpecialMove.LIVER_BLOW), "after the last hit");
        for (int hit = 0; hit < 2; hit++) {
            state.hitOpens(FightingStyle.STEP_IN, Opening.COMBO);
            assertTrue(state.mayExtend(SpecialMove.LIVER_BLOW));
            assertFalse(state.mayExtend(SpecialMove.FINAL_BLOW));
            assertEquals(SpecialMove.LIVER_BLOW, state.choice().with(Held.LEFT));
            state.followUpBegins();
            assertFalse(state.mayExtend(SpecialMove.LIVER_BLOW), "one hit opens one");
        }
    }

    /** What a key alone asks for: only that decides whether the player has to wait for it. */
    @Test
    void aKeySaysWhichMoveItAsksFor() {
        FollowUpChoice again = new FollowUpChoice(FightingStyle.FOLDING, Optional.of(SpecialMove.CHASE_FORWARD), Optional.of(Opening.COMBO), Optional.of(SpecialMove.CHASE_ROUND));
        assertEquals(Optional.of(SpecialMove.CHASE_ROUND), again.ofKey(Held.LEFT));
        assertEquals(Optional.of(SpecialMove.CHASE_OFF), again.ofKey(Held.BACK));
        assertEquals(Optional.empty(), again.ofKey(Held.NONE));
        assertEquals(Optional.empty(), again.ofKey(Held.SNEAK));
    }

    /** What comes from neutral only is no answer to a hit. */
    @Test
    void whatNeedsNeutralFollowsNoHit() {
        assertTrue(SpecialRules.onlyFromNeutral(SpecialMove.FINAL_BLOW));
        assertTrue(FollowUps.TABLE.stream().map(FollowUps.Row::move).noneMatch(SpecialRules::onlyFromNeutral));
    }

    /** Whoever changes the style takes nothing with him from the one before. */
    @Test
    void theHitOfAnotherStyleReplacesAnOpenLeap() {
        ChaseState state = new ChaseState();
        state.hitLanded(Opening.COMBO, false, 1000L, new ChaseRules.Limits(3, 1, 40, true));
        state.hitOpens(FightingStyle.STEP_IN, Opening.SPRINT);
        assertFalse(state.isWayOpen());
    }
}
