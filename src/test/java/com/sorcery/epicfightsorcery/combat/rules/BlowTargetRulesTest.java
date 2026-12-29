package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargetRules.Who;
import org.junit.jupiter.api.Test;

/** Whom a blow may meet: one line for each kind of body the game has. */
class BlowTargetRulesTest {

    @Test
    void aMonsterIsAnEnemy() {
        is("enemy", new Who(false, false, false, true, false, false));
        is("enemy", new Who(false, false, false, true, false, true));
    }

    @Test
    void whoeverIsCalmAtHeartIsAnEnemyOnlyWhileHeIsAfterThePlayer() {
        is("bystander", new Who(false, false, false, true, true, false));
        is("enemy", new Who(false, false, false, true, true, true));
    }

    @Test
    void aVillagerOrACowIsABystanderAndAWolfThatAttacksIsNone() {
        is("bystander", new Who(false, false, false, false, false, false));
        is("enemy", new Who(false, false, false, false, true, true));
    }

    @Test
    void anotherPlayerIsMetOnlyWhereTheGameAllowsIt() {
        is("rival", new Who(false, true, true, false, false, false));
        is("spared", new Who(false, true, false, false, false, false));
    }

    @Test
    void hisOwnAreAlwaysSpared() {
        is("spared", new Who(true, false, false, false, true, false));
        is("spared", new Who(true, false, false, true, false, true));
        is("spared", new Who(true, true, true, false, false, false));
    }

    private static void is(String what, Who who) {
        String found = BlowTargetRules.isEnemy(who) ? "enemy" : BlowTargetRules.isRival(who) ? "rival" : BlowTargetRules.mayHurt(who) ? "bystander" : "spared";
        assertEquals(what, found, who.toString());
    }
}
