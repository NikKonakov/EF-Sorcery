package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The shapes of torn air: behind a limb, round a body and in a wind-up. */
class TornAirTest {

    private static final double PICTURE = 0.0125;
    private static final Vec3 HIP = new Vec3(0.0, 1.0, 0.0);

    /** A leg one block long swings a quarter of a circle in so many seconds. */
    private static TornAir.Way swung(double seconds) {
        TornAir.Way way = new TornAir.Way();
        int pictures = (int) Math.round(seconds / PICTURE);
        for (int i = 0; i <= pictures; i++) {
            double angle = Math.PI / 2.0 * i / pictures;
            Vec3 along = new Vec3(0.0, -Math.cos(angle), Math.sin(angle));
            way.goesOn(HIP.add(along.scale(0.5)), HIP.add(along), PICTURE);
        }
        return way;
    }

    @Test
    void aFastLimbTearsTheAirAndASlowOneDoesNot() {
        assertFalse(swung(0.15).torn(AirLook.BASE, 1.0).isEmpty());
        assertTrue(swung(0.80).torn(AirLook.BASE, 1.0).isEmpty(), "a leg that is only lifted");
    }

    @Test
    void itHangsWhereTheLimbWent() {
        Splinter blade = swung(0.15).torn(AirLook.BASE, 1.0).getFirst();
        for (Vec3 place : blade.way()) {
            assertEquals(1.0, place.distanceTo(HIP), 0.03, "on the circle of the instep");
        }
        assertTrue(blade.way().getFirst().z > blade.way().getLast().z, "its head is at the limb");
    }

    @Test
    void itClosesWhenTheLimbIsNoLongerFollowed() {
        TornAir.Way way = swung(0.15);
        double wide = way.torn(AirLook.BASE, 1.0).getFirst().wide();
        way.waits(0.10);
        List<Splinter> later = way.torn(AirLook.BASE, 1.0);
        assertTrue(later.isEmpty() || later.getFirst().wide() < wide, "it gets thinner");
        way.waits(0.15);
        assertTrue(way.torn(AirLook.BASE, 1.0).isEmpty(), "and is gone");
    }

    @Test
    void itStandsStillWithAHeldPictureButNotForEver() {
        TornAir.Way way = swung(0.15);
        Vec3 joint = HIP.add(0.0, 0.0, 0.5);
        Vec3 end = HIP.add(0.0, 0.0, 1.0);
        for (double held = 0.0; held < 0.35; held += PICTURE) {
            way.goesOn(joint, end, PICTURE);
        }
        assertFalse(way.torn(AirLook.BASE, 1.0).isEmpty(), "the picture of a heavy hit is still held");
        for (double held = 0.0; held < 0.40; held += PICTURE) {
            way.goesOn(joint, end, PICTURE);
        }
        assertTrue(way.torn(AirLook.BASE, 1.0).isEmpty(), "he only stands there with his leg out");
    }

    @Test
    void everyStyleTearsItInAShapeOfItsOwn() {
        Set<String> shapes = new HashSet<>();
        for (AirLook look : AirLook.values()) {
            List<Splinter> torn = swung(0.15).torn(look, 1.0);
            shapes.add(torn.size() + " pieces, blunt " + torn.getFirst().blunt());
        }
        assertEquals(AirLook.values().length, shapes.size(), shapes.toString());
    }

    @Test
    void outOfHisOwnEyesNothingHangsRightBeforeThem() {
        List<Splinter> torn = List.of(new Splinter(new Vec3(0.0, 0.0, 0.4), new Vec3(0.0, 0.0, 2.0), 0.1, false),
            new Splinter(new Vec3(0.5, 0.0, 1.5), new Vec3(-0.5, 0.0, 1.5), 0.1, false));
        assertEquals(List.of(torn.get(1)), TornAir.farEnough(torn, Vec3.ZERO));
    }

    @Test
    void aSplinterEndsInPointsAndABluntOneDoesNot() {
        Splinter sharp = new Splinter(Vec3.ZERO, new Vec3(0.0, 0.0, 1.0), 0.2, false);
        Splinter blunt = new Splinter(Vec3.ZERO, new Vec3(0.0, 0.0, 1.0), 0.2, true);
        assertEquals(0.0, sharp.widthAt(0.0) + sharp.widthAt(1.0), 1.0E-9);
        assertTrue(blunt.widthAt(0.0) > 0.5 && blunt.widthAt(1.0) > 0.2);
        for (Splinter splinter : List.of(sharp, blunt)) {
            double widest = 0.0;
            for (double share = 0.0; share <= 1.0; share += 0.01) {
                widest = Math.max(widest, splinter.widthAt(share));
            }
            assertEquals(1.0, widest, 0.05);
        }
    }

    @Test
    void itIsDrawnInPicturesAndNothingFlickersWithinOne() {
        assertEquals(Splinter.stepped(0.070), Splinter.stepped(0.130));
        assertEquals(1, Splinter.picture(0.070));
        assertEquals(Splinter.chance(4, 2), Splinter.chance(4, 2));
        Set<Double> chances = new HashSet<>();
        for (int picture = 0; picture < 10; picture++) {
            for (int line = 0; line < 10; line++) {
                double chance = Splinter.chance(picture, line);
                assertTrue(chance >= 0.0 && chance < 1.0);
                chances.add(chance);
            }
        }
        assertTrue(chances.size() > 95, "only " + chances.size() + " of 100 differ");
    }

    /** Runs along +z for this long. */
    private static BodyLines ran(double blocksASecond, double seconds) {
        BodyLines lines = new BodyLines(AirLook.BASE, 0.6, 1.8);
        for (double now = 0.0; now <= seconds; now += PICTURE) {
            lines.goesOn(new Vec3(0.0, 0.9, blocksASecond * now), now);
        }
        return lines;
    }

    @Test
    void aRushLeavesLinesBehindHimAndASprintDoesNot() {
        assertTrue(ran(12.0, 0.3).isSeen(0.3));
        assertFalse(ran(5.6, 0.3).hasBeenFast(), "a sprint");
        List<Splinter> lines = ran(12.0, 0.3).lines(0.3);
        assertFalse(lines.isEmpty());
        for (Splinter line : lines) {
            for (Vec3 place : line.way()) {
                assertTrue(place.z < 12.0 * 0.3, "behind the middle of his body");
                assertTrue(Math.hypot(place.x / 0.3, (place.y - 0.9) / 0.9) > 0.9, "beside his body and not on it: " + place);
            }
        }
    }

    @Test
    void theLinesEndSoonAfterHeStops() {
        BodyLines lines = ran(12.0, 0.3);
        for (double now = 0.3; now <= 0.6; now += PICTURE) {
            lines.goesOn(new Vec3(0.0, 0.9, 3.6), now);
        }
        assertTrue(lines.hasBeenFast());
        assertFalse(lines.isSeen(0.6));
        assertTrue(lines.lines(0.6).isEmpty() && lines.lines(0.6, Vec3.ZERO).isEmpty());
    }

    @Test
    void whoIsMovedByAPortalHasNotRun() {
        BodyLines lines = new BodyLines(AirLook.BASE, 0.6, 1.8);
        for (double now = 0.0; now < 0.4; now += PICTURE) {
            lines.goesOn(new Vec3(now < 0.2 ? 0.0 : 30.0, 0.9, 0.0), now);
        }
        assertFalse(lines.hasBeenFast());
    }

    @Test
    void outOfHisOwnEyesTheMiddleOfTheViewStaysFree() {
        Vec3 eyes = new Vec3(0.0, 1.62, 3.6);
        for (Splinter line : ran(12.0, 0.3).lines(0.3, eyes)) {
            for (Vec3 place : line.way()) {
                Vec3 seen = place.subtract(eyes);
                assertTrue(Math.hypot(seen.x, seen.y) / Math.max(0.1, seen.z) > 0.28, "nearer than 16 degrees to the middle: " + seen);
            }
        }
    }

    @Test
    void theAirGathersRoundTheLimbAndMoreOfItTowardsTheBlow() {
        Vec3 fist = new Vec3(3.0, 1.0, 2.0);
        for (AirLook look : AirLook.values()) {
            int first = GatheringAir.splinters(fist, look, 0.0, 0.0, 1.0).size();
            int last = GatheringAir.splinters(fist, look, 0.5, 1.0, 1.0).size();
            assertTrue(first >= 3 && last > first && last == look.lines, look + ": " + first + ", then " + last);
            double farthest = 0.0;
            double nearest = 9.0;
            for (double now = 0.0; now < 0.6; now += 0.03) {
                for (Splinter splinter : GatheringAir.splinters(fist, look, now, now / 0.6, 1.0)) {
                    double head = splinter.way().getFirst().distanceTo(fist);
                    farthest = Math.max(farthest, head);
                    nearest = Math.min(nearest, head);
                    assertTrue(head > 0.1 && splinter.way().getLast().distanceTo(fist) > head, "its head is the end at the fist");
                    assertTrue(splinter.way().getLast().distanceTo(fist) < 1.3);
                }
            }
            assertTrue(farthest > 0.6 && nearest < 0.3, look + ": it comes in from " + farthest + " to " + nearest);
        }
    }
}
