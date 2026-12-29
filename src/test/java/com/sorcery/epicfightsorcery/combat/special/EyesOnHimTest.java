package com.sorcery.epicfightsorcery.combat.special;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.DoubleUnaryOperator;
import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

/** The view goes round an enemy with the player, and his mouse only helps. */
class EyesOnHimTest {

    private static final float PICTURE = 1.0F / 60.0F;
    private static final float ENDS = 1.11F;
    /** To the left, as when the Trickster goes round on the right: half a circle in half a second. */
    private static final float ROUND = -180.0F;
    /** Seconds from the beginning to the end of the view as drawn. */
    private static final float VIEW = 0.37F;

    private record Seen(float misses, float furthestOff, boolean letGo) {}

    /**
     * @param enemy degrees a second by which the bearing goes on changing after the way round
     * @param mouse degrees a second the player's hand adds at a moment
     */
    private static Seen goRound(float enemy, DoubleUnaryOperator mouse) {
        return goRound(ROUND, enemy, mouse);
    }

    /** @param degrees how far this move goes round him */
    private static Seen goRound(float degrees, float enemy, DoubleUnaryOperator mouse) {
        EyesOnHim eyes = new EyesOnHim(degrees, new TurnRound.Turn(ENDS, degrees, ENDS - VIEW, ENDS).quickest());
        // Across the seam of a yaw on purpose.
        float start = -150.0F;
        float view = start + 6.0F;
        float bearing = start;
        float furthest = 0.0F;
        for (float seconds = 0.0F; seconds < ENDS; seconds += PICTURE) {
            float part = Mth.clamp((seconds - 0.05F) / 0.5F, 0.0F, 1.0F);
            bearing = start + degrees * part * part * (3.0F - 2.0F * part) + Math.max(0.0F, seconds - 0.55F) * enemy;
            view += (float) mouse.applyAsDouble(seconds) * PICTURE;
            view += eyes.follow(view, Mth.wrapDegrees(bearing), PICTURE, ENDS - seconds);
            furthest = Math.max(furthest, Math.abs(Mth.wrapDegrees(bearing - view)));
        }
        return new Seen(Mth.wrapDegrees(bearing - view), furthest, eyes.hasLetGo());
    }

    @Test
    void withoutTheMouseTheEnemyStaysInThePicture() {
        Seen seen = goRound(0.0F, seconds -> 0.0);
        assertEquals(0.0F, seen.misses(), 3.0F);
        assertTrue(seen.furthestOff() < 45.0F, "at most " + seen.furthestOff() + " degrees away from the middle");
    }

    /** A side special goes round him by its own angle: the Trickster's by half a circle, the Brawler's by a quarter, the others' by an eighth. */
    @Test
    void theViewTurnsAsFarAsTheMoveGoesAndStops() {
        for (float degrees : new float[] {180.0F, 90.0F, 45.0F}) {
            for (float way : new float[] {-degrees, degrees}) {
                for (float hand : new float[] {0.0F, 1.0F}) {
                    Seen seen = goRound(way, 0.0F, seconds -> seconds < 0.7 ? hand * way / 0.7 : 0.0);
                    assertEquals(0.0F, seen.misses(), 3.0F, way + " degrees, his hand turns " + hand + " of it");
                }
            }
        }
    }

    @Test
    void anEnemyWhoWalksAsideIsFollowed() {
        assertEquals(0.0F, goRound(120.0F, seconds -> 0.0).misses(), 6.0F);
        assertEquals(0.0F, goRound(-120.0F, seconds -> 0.0).misses(), 6.0F);
    }

    /** What went wrong in the game: he turned with the enemy himself, and the turn of the move came on top of it. */
    @Test
    void whoeverTurnsAlongByHimselfDoesNotEndTurnedTooFar() {
        Seen seen = goRound(0.0F, seconds -> seconds < 0.7 ? ROUND / 0.7 : 0.0);
        assertEquals(0.0F, seen.misses(), 3.0F);
        assertTrue(!seen.letGo() && seen.furthestOff() < 60.0F, "at most " + seen.furthestOff() + " degrees away from the middle");
    }

    @Test
    void whoeverTurnsAwayHasHisViewForHimself() {
        Seen seen = goRound(0.0F, seconds -> seconds > 0.3 && seconds < 0.5 ? 700.0 : 0.0);
        assertTrue(seen.letGo() && Math.abs(seen.misses()) > 60.0F, "ends " + seen.misses() + " degrees away from the enemy");
    }

    /** The Trickster's dash round an enemy: half a circle, most of it in a quarter of a second. His hand may still be turning when it ends, and still he looks at the enemy. */
    @Test
    void inTheDashTheViewIsThereInTimeToo() {
        for (float mouse : new float[] {0.0F, -180.0F / 0.4F}) {
            EyesOnHim eyes = new EyesOnHim(-180.0F, 794.0F);
            float view = 0.0F;
            float bearing = 0.0F;
            for (float seconds = 0.0F; seconds < 0.44F; seconds += PICTURE) {
                float part = Mth.clamp((seconds - 0.03F) / 0.34F, 0.0F, 1.0F);
                bearing = -185.0F * part * part * (3.0F - 2.0F * part);
                view += mouse * PICTURE;
                view += eyes.follow(view, Mth.wrapDegrees(bearing), PICTURE, 0.44F - seconds);
            }
            assertEquals(0.0F, Mth.wrapDegrees(bearing - view), 20.0F, "with " + mouse + " degrees a second of his own");
        }
    }

    /** Seconds in which the view makes two thirds of its way: as long pictures as this make the numbers below easy to reckon. */
    private static final float LONG = 0.09F;

    /** To the left, with an enemy who already stands there. No limit to how quickly the view turns. */
    private static EyesOnHim toTheLeft() {
        return new EyesOnHim(-180.0F, 100_000.0F);
    }

    /** The way that is left is 90 degrees, then what is left of it. The hand turns 20 of them itself: the view has only the rest to go. */
    @Test
    void whatTheHandTurnsTowardsHimIsNotTurnedASecondTime() {
        EyesOnHim eyes = toTheLeft();
        float view = eyes.follow(0.0F, -90.0F, LONG, 1.0F);
        assertEquals(-56.89F, view, 0.05F);
        view -= 20.0F;
        assertEquals(-8.29F, eyes.follow(view, -90.0F, LONG, 1.0F), 0.05F);
        view -= 8.29F;
        // Now it goes ten degrees past him. That much stays for a moment and fades, and then he is in the middle again.
        assertEquals(1.91F, eyes.follow(-100.0F, -90.0F, LONG, 1.0F), 0.05F);
        view = -98.09F;
        for (int picture = 0; picture < 20; picture++) {
            view += eyes.follow(view, -90.0F, LONG, 1.0F);
        }
        assertEquals(-90.0F, view, 0.1F);
        assertFalse(eyes.hasLetGo());
    }

    /** However wildly he turns the way the move goes anyway, only an eighth of a circle past the enemy counts. */
    @Test
    void pastHimOnlyAnEighthOfACircleCounts() {
        EyesOnHim eyes = toTheLeft();
        eyes.follow(0.0F, 0.0F, LONG, 1.0F);
        assertEquals(43.37F, eyes.follow(-100.0F, 0.0F, LONG, 1.0F), 0.05F);
        assertFalse(eyes.hasLetGo());
    }

    @Test
    void onceHeHasTurnedAwayTheViewStaysHis() {
        EyesOnHim stays = toTheLeft();
        stays.follow(0.0F, 0.0F, LONG, 1.0F);
        stays.follow(44.0F, 0.0F, LONG, 1.0F);
        assertFalse(stays.hasLetGo());

        EyesOnHim leaves = toTheLeft();
        leaves.follow(0.0F, 0.0F, LONG, 1.0F);
        assertEquals(0.0F, leaves.follow(46.0F, 0.0F, LONG, 1.0F));
        assertTrue(leaves.hasLetGo());
        assertEquals(0.0F, leaves.follow(0.0F, -90.0F, LONG, 1.0F), "his hand has come back, and the view is still his");
    }

    @Test
    void theViewTurnsNoQuickerThanItMayAndHurriesAtTheEnd() {
        assertEquals(-9.0F, new EyesOnHim(-180.0F, 100.0F).follow(0.0F, -90.0F, LONG, 1.0F), 0.01F);
        assertEquals(9.0F, new EyesOnHim(180.0F, 100.0F).follow(0.0F, 90.0F, LONG, 1.0F), 0.01F);
        assertEquals(-87.54F, toTheLeft().follow(0.0F, -90.0F, LONG, 0.1F), 0.05F);
    }
}
