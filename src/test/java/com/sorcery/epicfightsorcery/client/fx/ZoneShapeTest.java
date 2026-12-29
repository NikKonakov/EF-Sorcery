package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

/** The pieces of the Zone are its only clock on the body, so in every look all ten have to be there to be counted, and none may hide another. */
class ZoneShapeTest {

    private static final int PIECES = 10;
    /** From the middle of an arm to its edge, with the sleeve of the skin. */
    private static final double ARM = 0.17;
    private static final ZoneShape.Body BODY = new ZoneShape.Body(new Vec3(0.0, 1.13, -0.15), new Vec3(-1.0, 0.0, 0.0), new Vec3(0.0, 1.0, 0.0), new Vec3(0.0, 0.0, -1.0), List.of(
        new ZoneShape.Arm(new Vec3(-0.34, 1.30, 0.0), new Vec3(-0.42, 1.02, -0.05), new Vec3(-0.30, 1.20, 0.25)),
        new ZoneShape.Arm(new Vec3(0.34, 1.30, 0.0), new Vec3(0.42, 1.02, 0.10), new Vec3(0.24, 1.30, 0.34))));

    private static List<Vec3> places(ZoneLook look, int which, double left, double seconds) {
        return ZoneShape.of(look).places(BODY, ZoneShape.Piece.of(which, 1.0, 1.0, left, ZoneShape.Light.PLAIN, seconds, false));
    }

    private static Vec3 middle(List<Vec3> places) {
        return places.stream().reduce(Vec3.ZERO, Vec3::add).scale(1.0 / places.size());
    }

    private static double length(List<Vec3> places) {
        double length = 0.0;
        for (int i = 1; i < places.size(); i++) {
            length += places.get(i).distanceTo(places.get(i - 1));
        }
        return length;
    }

    @Test
    void inEveryLookEachSecondHasAPlaceOfItsOwn() {
        for (ZoneLook look : ZoneLook.values()) {
            List<Vec3> middles = new ArrayList<>();
            for (int which = 0; which < PIECES; which++) {
                List<Vec3> places = places(look, which, 1.0, 4.2);
                assertTrue(places.size() >= 5, look + " has too few places to break into three");
                middles.add(middle(places));
            }
            for (int one = 0; one < PIECES; one++) {
                for (int other = 0; other < one; other++) {
                    double apart = middles.get(one).distanceTo(middles.get(other));
                    assertTrue(apart > 0.07, look + ": the seconds " + one + " and " + other + " are only " + apart + " blocks apart");
                }
            }
        }
    }

    @Test
    void theSecondThatRunsTakesTheTailAndTheSpikeWithIt() {
        for (ZoneLook look : List.of(ZoneLook.TAILS, ZoneLook.SPIKES)) {
            for (int which = 0; which < PIECES; which++) {
                double whole = length(places(look, which, 1.0, 2.0));
                double half = length(places(look, which, 0.5, 2.0));
                double hardly = length(places(look, which, 0.1, 2.0));
                assertTrue(half < 0.85 * whole && hardly < 0.85 * half, look + " " + which + ": " + whole + ", " + half + ", " + hardly);
            }
        }
    }

    @Test
    void theBallsStandEvenlyOnTheRingAndTheLastIsAtTheTop() {
        List<Vec3> balls = new ArrayList<>();
        for (int which = 0; which < PIECES; which++) {
            balls.add(places(ZoneLook.BALLS, which, 1.0, 1.0).get(2));
        }
        Vec3 middle = middle(balls);
        double radius = balls.getFirst().distanceTo(middle);
        for (Vec3 ball : balls) {
            assertEquals(radius, ball.distanceTo(middle), 1.0E-6);
            assertTrue(ball.y <= balls.getFirst().y, "the last second is the highest");
        }
        double next = 2.0 * radius * Math.sin(Math.PI / PIECES);
        for (Vec3 ball : balls) {
            assertEquals(next, balls.stream().filter(other -> other != ball).mapToDouble(ball::distanceTo).min().orElseThrow(), 1.0E-6);
        }
    }

    @Test
    void theRingsGoRoundTheArmsAndNotThroughThem() {
        for (int which = 0; which < PIECES; which++) {
            ZoneShape.Arm arm = BODY.arms().get(which % 2);
            for (int moment = 0; moment < 20; moment++) {
                List<Vec3> ring = places(ZoneLook.RINGS, which, 1.0, moment * 0.3);
                assertEquals(0.0, ring.getFirst().distanceTo(ring.getLast()), 1.0E-9, "it is closed");
                Vec3 middle = middle(ring.subList(1, ring.size()));
                double beside = Math.min(fromTheLine(middle, arm.shoulder(), arm.elbow()), fromTheLine(middle, arm.elbow(), arm.hand()));
                assertTrue(beside < 0.05, "ring " + which + " hangs " + beside + " beside the arm");
                // The half of the arm it is on: a bent arm brings the other half close to it.
                boolean isForearm = fromTheLine(middle, arm.elbow(), arm.hand()) < 0.05;
                for (Vec3 place : ring) {
                    double away = isForearm ? fromTheLine(place, arm.elbow(), arm.hand()) : fromTheLine(place, arm.shoulder(), arm.elbow());
                    assertTrue(away > ARM, "ring " + which + " is in the arm, " + away + " from its middle");
                }
            }
        }
    }

    private static double fromTheLine(Vec3 place, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double along = Math.clamp(place.subtract(from).dot(way) / way.lengthSqr(), 0.0, 1.0);
        return place.distanceTo(from.add(way.scale(along)));
    }

    @Test
    void whoWantsNoFlashesSeesTheSameDrawingAllTheTime() {
        for (int which = 0; which < PIECES; which++) {
            for (double seconds = 0.0; seconds < 5.0; seconds += 0.3) {
                assertEquals(0, ZoneShape.Piece.of(which, 1.0, 1.0, 1.0, ZoneShape.Light.PLAIN, seconds, true).turn());
            }
        }
    }

    @Test
    void aSavedChoiceIsFoundAgainAndEveryLookHasAName() throws Exception {
        assertEquals(ZoneLook.values().length, Arrays.stream(ZoneLook.values()).map(ZoneLook::id).distinct().count());
        assertEquals(ZoneLook.SPIKES, ZoneLook.of(null));
        assertEquals(ZoneLook.SPIKES, ZoneLook.of("a look of another version"));
        try (Reader file = new InputStreamReader(ZoneShapeTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json"), StandardCharsets.UTF_8)) {
            JsonObject names = JsonParser.parseReader(file).getAsJsonObject();
            for (ZoneLook look : ZoneLook.values()) {
                assertEquals(look, ZoneLook.of(look.id()));
                assertTrue(names.has("ui.epicfight_sorcery.zone_body.look." + look.id()), "no name for " + look);
            }
        }
    }
}
