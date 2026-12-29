package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The fire of a timed hit goes through the enemy: it has to come out behind him, be seen by the one who struck him, and stay out of a wall. */
class TimedHitFireTest {

    private static final double HIS_WIDTH = 0.6;
    private static final float HOLD = 0.18F;
    private static final Vec3 WAY = new Vec3(0.0, 0.0, 1.0);
    private static final Vec3 HIS_MIDDLE = new Vec3(0.0, 1.17, 1.2);
    private static final Vec3 FIST = new Vec3(-0.16, 1.32, 0.9);
    private static final Vec3 EYES_OF_THE_ONE_WHO_STRUCK = new Vec3(0.0, 1.62, 0.0);
    private static final Vec3 EYES_AT_THE_SIDE = new Vec3(4.0, 1.4, 1.2);
    private static final int DRAWINGS = 40;

    private static TimedHitFire fire(double width, TimedHitFire.Walls walls) {
        return new TimedHitFire(FIST, HIS_MIDDLE, WAY, width, HOLD, false, 14, false, walls);
    }

    private static List<TimedHitFire.Line> inTheOpen(Vec3 eyes, double width, int turn) {
        return fire(width, (from, to) -> null).behindHim(eyes, 1.0, 0.0, turn);
    }

    /** A wall across the way of the blow. */
    private static TimedHitFire.Walls wallAt(double z) {
        return (from, to) -> to.z < z ? null : new TimedHitFire.Wall(from.lerp(to, (z - from.z) / (to.z - from.z)), new Vec3(0.0, 0.0, -1.0));
    }

    private static double besideTheBlow(Vec3 place) {
        return Math.hypot(place.x - FIST.x, place.y - FIST.y);
    }

    @Test
    void itStandsOutOfHisBackWhileTheyAreHeldAndShootsOutWhenTheyMoveOn() {
        double hisBack = HIS_MIDDLE.z + HIS_WIDTH / 2.0;
        double held = TimedHitFire.reach(HOLD * 0.9, HOLD);
        for (int turn = 0; turn < DRAWINGS; turn++) {
            Vec3 tip = fire(HIS_WIDTH, (from, to) -> null).behindHim(EYES_AT_THE_SIDE, held, 0.0, turn).getFirst().places().getLast();
            assertTrue(tip.z > hisBack + 0.6, "held, it is only " + (tip.z - hisBack) + " blocks out of him");
        }
        assertTrue(TimedHitFire.reach(HOLD + 0.001, HOLD) > held + 0.1, "nothing happens as they move on");
    }

    @Test
    void whoLooksAlongTheBlowSeesItRoundTheEnemy() {
        for (double width : new double[] {HIS_WIDTH, 1.4}) {
            for (int turn = 0; turn < DRAWINGS; turn++) {
                int seen = 0;
                for (TimedHitFire.Line line : inTheOpen(EYES_OF_THE_ONE_WHO_STRUCK, width, turn)) {
                    Vec3 tip = line.places().getLast().subtract(EYES_OF_THE_ONE_WHO_STRUCK);
                    double aside = Math.abs(tip.x) * HIS_MIDDLE.z / tip.z;
                    double height = EYES_OF_THE_ONE_WHO_STRUCK.y + tip.y * HIS_MIDDLE.z / tip.z;
                    seen += aside > width / 2.0 || height > 1.95 ? 1 : 0;
                }
                assertTrue(seen >= 5, "only " + seen + " tongues look out behind somebody " + width + " wide");
            }
        }
    }

    @Test
    void fromTheSideItGoesStraightOn() {
        for (TimedHitFire.Line line : inTheOpen(EYES_AT_THE_SIDE, HIS_WIDTH, 3)) {
            Vec3 goes = line.places().getLast().subtract(line.places().getFirst());
            assertTrue(goes.z > 0.75 * goes.length(), "a tongue goes " + goes + " and not on with the blow");
        }
    }

    @Test
    void aWallBehindHimStopsItAndItSpreadsOverIt() {
        for (double wall : new double[] {1.55, 2.0, 2.6}) {
            for (int turn = 0; turn < DRAWINGS; turn++) {
                List<TimedHitFire.Line> stopped = fire(HIS_WIDTH, wallAt(wall)).behindHim(EYES_AT_THE_SIDE, 1.0, 0.0, turn);
                List<TimedHitFire.Line> open = inTheOpen(EYES_AT_THE_SIDE, HIS_WIDTH, turn);
                for (int i = 0; i < stopped.size(); i++) {
                    for (Vec3 place : stopped.get(i).places()) {
                        assertTrue(place.z <= wall - 0.05, "the fire stands " + (place.z - wall) + " blocks in the wall");
                    }
                    double cutOff = open.get(i).places().getLast().z - wall;
                    if (i > 0 && cutOff > 0.2) {
                        assertTrue(besideTheBlow(stopped.get(i).places().getLast()) > besideTheBlow(open.get(i).places().getLast()) + 0.1, "it ends at the wall and does not spread");
                    }
                }
            }
        }
    }

    @Test
    void itLeavesHimAndIsGone() {
        assertEquals(0.0, TimedHitFire.root(HOLD, HOLD), "it leaves him while it still comes");
        double before = 0.0;
        for (double seconds = HOLD + 0.1; seconds < HOLD + 0.5; seconds += 0.05) {
            double root = TimedHitFire.root(seconds, HOLD);
            assertTrue(root > before, "it stops leaving him at " + seconds);
            before = root;
        }
        assertEquals(1.0, TimedHitFire.root(HOLD + 0.5, HOLD), 1.0E-6, "something of it is left");
    }

    @Test
    void eachDrawingIsAnotherOne() {
        for (int turn = 1; turn < DRAWINGS; turn++) {
            assertNotEquals(inTheOpen(EYES_AT_THE_SIDE, HIS_WIDTH, turn - 1).get(2).places(), inTheOpen(EYES_AT_THE_SIDE, HIS_WIDTH, turn).get(2).places());
        }
    }
}
