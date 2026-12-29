package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** The cooldown of a special that prolongs a combo. Plain Java, no Minecraft needed. */
class SpecialCooldownTest {

    @Test
    void itEndsWhenItsTimeIsUp() {
        SpecialCooldown blow = new SpecialCooldown(SpecialMove.LIVER_BLOW, 1000L, SpecialCooldown.ticksOf(12.0));
        assertEquals(12.0F, blow.seconds());
        assertEquals(12.0F, blow.secondsLeft(1000L, 0.0F));
        assertEquals(11.975F, blow.secondsLeft(1000L, 0.5F), 0.0001F);
        assertEquals(0.05F, blow.secondsLeft(1239L, 0.0F), 0.0001F);
        assertFalse(blow.isOver(1239L));
        assertTrue(blow.isOver(1240L));
        assertEquals(0.0F, blow.secondsLeft(5000L, 0.0F));
        assertTrue(blow.isOver(999L), "the clock was set back");
    }

    /** The author changes the number while he plays, and it counts at once. */
    @Test
    void aNewLengthCountsForTheOneThatRuns() {
        SpecialCooldown storm = new SpecialCooldown(SpecialMove.CHASE_STORM, 1000L, 240);
        assertEquals(storm, storm.lasting(240));
        assertEquals(10.0F, storm.lasting(400).secondsLeft(1200L, 0.0F));
        assertTrue(storm.lasting(100).isOver(1100L));
        assertTrue(storm.lasting(0).isOver(1000L));
    }

    /** One for Base, two for the Powerhouse, three for the Brawler and for the Trickster. Each belongs to one style. */
    @Test
    void whoHasOne() {
        for (FightingStyle style : FightingStyle.values()) {
            assertEquals(style == FightingStyle.DIVERGENT ? 1 : style == FightingStyle.BRACED ? 2 : 3,
                SpecialCooldown.MOVES.stream().filter(move -> SpecialCooldown.belongsTo(move, style)).count(), style.id());
        }
        for (SpecialMove move : SpecialCooldown.MOVES) {
            assertEquals(1, Arrays.stream(FightingStyle.values()).filter(style -> SpecialCooldown.belongsTo(move, style)).count(), move.id());
        }
        assertTrue(FollowUps.TABLE.stream().filter(row -> FollowUps.extendsTheSeries(row.move(), row.hit())).allMatch(row -> SpecialCooldown.MOVES.contains(row.move())),
            "whatever goes on with a series has one");
        // Another special in the place of one that goes on with the series would end the series.
        assertTrue(FollowUps.TABLE.stream().filter(row -> FollowUps.extendsTheSeries(row.move(), row.hit())).noneMatch(row -> SpecialCooldown.leavesItsKey(row.move())));
    }
}
