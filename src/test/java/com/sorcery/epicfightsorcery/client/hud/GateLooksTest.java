package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.UiSize;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The gates: their sizes, their picture, and what is painted over it, without a game window. */
class GateLooksTest {

    private static final FocusBlows.Share HALF = new FocusBlows.Share(0.0F, 0.5F);
    /** Echo with 80%: one of two blows is ready. */
    private static final FocusBlows ONE_OF_TWO = new FocusBlows(2, 0.5F, 1, HALF, 4.5F);

    private static EnergyStatus status(float focus, FocusBlows blows, EnergyMotion.Now motion, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, focus, blows, motion, FocusPress.Now.NOTHING, 1234L, calm, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F);
    }

    private static EnergyStatus still(float focus, FocusBlows blows) {
        return status(focus, blows, new EnergyMotion.Now(false, false, focus, 1.0F), false);
    }

    // ---------------------------------------------------------------
    // Sizes
    // ---------------------------------------------------------------

    @Test
    void aGateIsNeverWiderThanTheRoomBesideTheHotbar() {
        for (int gui = 200; gui <= 1000; gui++) {
            for (boolean offhand : new boolean[] {false, true}) {
                int room = CeHudLayout.room(gui, offhand);
                for (UiSize size : List.of(GateLooks.lowSizeFor(room),
                        GateLooks.sizeFor(room, GateLooks.ROUND_SMALLEST, GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT),
                        GateLooks.sizeFor(room, EyeLook.WIDTH, EyeLook.WIDTH, EyeLook.HEIGHT),
                        GateLooks.sizeFor(room, GateLooks.WIDE_SMALLEST, GateLooks.WIDE_LARGEST, GateLooks.GATE_HEIGHT))) {
                    assertTrue(size.width() == 0 || size.width() <= room, size + " in " + room);
                }
            }
        }
    }

    @Test
    void theUsualScreensShowTheShapeThePlayerChose() {
        // 1920x1080 at the interface size the game picks (4), and the small window the game starts in.
        for (int gui : new int[] {480, 427}) {
            int room = CeHudLayout.room(gui, false);
            assertEquals(new UiSize(GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT),
                GateLooks.sizeFor(room, GateLooks.ROUND_SMALLEST, GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT));
            assertEquals(GateLooks.GATE_HEIGHT, GateLooks.sizeFor(room, GateLooks.WIDE_SMALLEST, GateLooks.WIDE_LARGEST, GateLooks.GATE_HEIGHT).height());
        }
        // The narrowest screen of the game: the low gate stands in, and beside the offhand slot its narrowest form.
        assertEquals(GateLooks.LOW_HEIGHT, GateLooks.sizeFor(CeHudLayout.room(320, false), 106, 106, GateLooks.ROUND_HEIGHT).height());
        assertTrue(GateLooks.LOW_HEIGHT != GateLooks.ROUND_HEIGHT && GateLooks.LOW_HEIGHT != EyeLook.HEIGHT, "a gate knows by its height that the low one stands in");
        assertTrue(GateLooks.lowSizeFor(CeHudLayout.room(320, false)).width() >= GateLooks.LOW_SMALLEST + GateLooks.LOW_FREE);
        assertTrue(GateLooks.lowSizeFor(CeHudLayout.room(320, true)).width() > 0);
        assertEquals(0, GateLooks.lowSizeFor(10).width());
    }

    @Test
    void theRoundGateGetsShorterBeforeTheScreenCutsItsOrnaments() {
        for (int gui = 380; gui <= 430; gui++) {
            int room = CeHudLayout.room(gui, false);
            UiSize size = GateLooks.sizeFor(room, GateLooks.ROUND_SMALLEST, GateLooks.ROUND_WIDTH, GateLooks.ROUND_HEIGHT);
            assertEquals(GateLooks.ROUND_HEIGHT, size.height(), "still the round gate at " + gui);
            assertTrue(size.width() + GateFrame.BESIDE <= room, "its ornaments are on the screen at " + gui);
        }
        // The widest number still stands clear of the left post when the bar is shortest.
        int[] first = {Integer.MAX_VALUE};
        GateLooks.damagePlate((x0, y0, x1, y1, color) -> first[0] = Math.min(first[0], x0), GateLooks.ROUND_SMALLEST, still(0.8F, new FocusBlows(2, 0.5F, 1, HALF, 12.5F)));
        assertTrue(first[0] > 8, "the plate begins at " + first[0]);
    }

    // ---------------------------------------------------------------
    // The picture
    // ---------------------------------------------------------------

    @Test
    void everyPartLiesInThePictureAndHasADrawing() throws IOException {
        BufferedImage picture;
        try (InputStream in = GateLooksTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/hud/gates.png")) {
            assertNotNull(in, "gates.png is missing");
            picture = ImageIO.read(in);
        }
        assertEquals(GateArt.PICTURE_WIDTH, picture.getWidth());
        assertEquals(GateArt.PICTURE_HEIGHT, picture.getHeight());

        everyDrawing(picture, 1, GateArt.WIDE, GateArt.WIDE_ARCH_LIT, GateArt.ROUND_WINDOW, GateArt.ROUND_WINDOW_LIT,
            GateArt.LOW_LEFT, GateArt.LOW_RIGHT, GateArt.LOW_MIDDLE, GateArt.CHARM, GateArt.CHARM_SMALL, GateArt.ENERGY,
            GateArt.FOCUS_HIGH, GateArt.FOCUS_LOW);
        everyDrawing(picture, GateArt.EYE_FLASH + 1, GateArt.EYE);
        everyDrawing(picture, GateArt.KEYSTONE_FLASH + 1, GateArt.KEYSTONE);
        everyDrawing(picture, 2, GateArt.SPARK);
        // The three states of the Focus stand below each other.
        for (GateArt fill : List.of(GateArt.FOCUS_HIGH, GateArt.FOCUS_LOW)) {
            for (int state = 0; state <= GateArt.FOCUS_NEXT; state++) {
                assertTrue(drawn(picture, fill.u(), fill.v() + state * fill.height(), fill.width(), fill.height()) == fill.width() * fill.height());
            }
        }
        // A fill has to be as long as the longest bar it is cut from: the low gate's.
        assertTrue(GateArt.FOCUS_LOW.width() >= GateLooks.LOW_LARGEST - 13);
    }

    private static void everyDrawing(BufferedImage picture, int count, GateArt... parts) {
        for (GateArt part : parts) {
            for (int number = 0; number < count; number++) {
                assertTrue(drawn(picture, part.u() + number * part.width(), part.v(), part.width(), part.height()) > 0,
                    part + ", drawing " + number + " is empty");
            }
        }
    }

    private static int drawn(BufferedImage picture, int left, int top, int width, int height) {
        int count = 0;
        for (int y = top; y < top + height; y++) {
            for (int x = left; x < left + width; x++) {
                count += picture.getRGB(x, y) >>> 24 == 0 ? 0 : 1;
            }
        }
        return count;
    }

    // ---------------------------------------------------------------
    // The frame that grows
    // ---------------------------------------------------------------

    @Test
    void everyStepHasAFrameOfItsOwnAndAWhiteOneForItsLight() throws IOException {
        BufferedImage picture;
        try (InputStream in = GateLooksTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/hud/gate_frames.png")) {
            assertNotNull(in, "gate_frames.png is missing");
            picture = ImageIO.read(in);
        }
        assertEquals(GateFrame.PICTURE_WIDTH, picture.getWidth());
        assertEquals(GateFrame.PICTURE_HEIGHT, picture.getHeight());
        for (GateFrame.Part part : GateFrame.ALL) {
            assertTrue(part.u() + Growth.STEPS * part.width() <= picture.getWidth() && part.v() + part.height() <= GateFrame.LIGHT, part.toString());
            for (int step = 1; step < Growth.STEPS; step++) {
                int left = part.u() + step * part.width();
                int differs = 0;
                for (int y = part.v(); y < part.v() + part.height(); y++) {
                    for (int x = left; x < left + part.width(); x++) {
                        differs += picture.getRGB(x, y) == picture.getRGB(x - part.width(), y) ? 0 : 1;
                        // The light has the shape of the drawing, without its dark edge.
                        assertTrue(picture.getRGB(x, y + GateFrame.LIGHT) >>> 24 == 0 || picture.getRGB(x, y) >>> 24 != 0, part + " at " + x + ", " + y);
                    }
                }
                // The rivets under the beam begin with the crystals.
                assertTrue(differs > 0 || part == GateFrame.DROP && step == 1, part + ", step " + step + " looks like the one before");
            }
        }
    }

    @Test
    void theOrnamentsAreOnTheScreenBesideAndUnderAGate() {
        for (GateFrame.Part part : GateFrame.ALL) {
            assertTrue(part.left() >= -GateFrame.BESIDE - 1 || part == GateFrame.RING || part == GateFrame.RING_ORNAMENTS, part.toString());
        }
        for (int gui = 360; gui <= 1000; gui++) {
            int room = CeHudLayout.room(gui, false);
            assertTrue(GateLooks.sizeFor(room, GateLooks.WIDE_SMALLEST, GateLooks.WIDE_LARGEST, GateLooks.GATE_HEIGHT).width() + GateFrame.BESIDE <= room, "at " + gui);
            assertTrue(GateLooks.lowSizeFor(room).width() + GateFrame.BESIDE <= room, "at " + gui);
        }
        assertTrue(GateFrame.BESIDE <= GateLooks.LOW_FREE + CeHudLayout.GAP, "the right post's ornaments stay beside the hotbar");
    }

    // ---------------------------------------------------------------
    // The ring
    // ---------------------------------------------------------------

    /** The ring's color halfway through its band, at a turn of 0 to 1 clockwise from the top. */
    private static int at(int[] pixels, double turn, double distance) {
        int x = (int) Math.floor(FocusRing.SIZE / 2.0 + Math.sin(turn * 2 * Math.PI) * distance);
        int y = (int) Math.floor(FocusRing.SIZE / 2.0 - Math.cos(turn * 2 * Math.PI) * distance);
        return pixels[y * FocusRing.SIZE + x];
    }

    @Test
    void theRingShowsWhatIsReadyAndWhatIsNot() {
        int[] pixels = FocusRing.pixels(pressed(0.8F, ONE_OF_TWO, new FocusPress.Now(1.0F, -1.0F, 0.0F), false));
        int next = at(pixels, 0.25, 12.7);
        int notYet = at(pixels, 0.65, 12.7);
        assertEquals(0xFF51DBF8, next);
        assertTrue(notYet == 0xFF0C295E || notYet == 0xFF1E55AE, Integer.toHexString(notYet));
        assertEquals(0, at(pixels, 0.9, 12.7), "the empty part shows the track of the picture");
        // The golden line runs along the ready half only.
        assertEquals(GateArt.GOLD, at(pixels, 0.25, 16.5));
        assertEquals(0, at(pixels, 0.75, 16.5));
        assertEquals(0, at(FocusRing.pixels(still(0.8F, ONE_OF_TWO)), 0.25, 16.5), "no line while the next blow is a plain one");
        // Cords at the top and halfway.
        assertEquals(GateArt.CORD_LIGHT, at(pixels, 0.5, 12.7));
    }

    @Test
    void anEmptyRingPaintsOnlyItsMark() {
        for (int color : FocusRing.pixels(still(0.0F, new FocusBlows(1, 0.9F, 0, null, 0.0F)))) {
            assertTrue(color == 0 || color == GateArt.CORD_LIGHT || color == GateArt.CORD_DARK, Integer.toHexString(color));
        }
    }

    @Test
    void aBlowDoesNotFlashWhiteForAPlayerWhoWantsNoFlashes() {
        EnergyMotion.Now blow = new EnergyMotion.Now(false, true, 1.0F, 0.0F);
        assertTrue(contains(FocusRing.pixels(status(0.5F, ONE_OF_TWO, blow, false)), GateArt.WHITE));
        assertTrue(!contains(FocusRing.pixels(status(0.5F, ONE_OF_TWO, blow, true)), GateArt.WHITE));
        // Nor does the glint on a full ring, which is never as white as a blow.
        assertTrue(!contains(FocusRing.pixels(still(1.0F, ONE_OF_TWO)), GateArt.WHITE));
    }

    private static boolean contains(int[] pixels, int color) {
        for (int pixel : pixels) {
            if (pixel == color) {
                return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------
    // The bars
    // ---------------------------------------------------------------

    @Test
    void whatLiesOverTheFocusBarStaysWithItsRows() {
        for (int width = 42; width <= 85; width++) {
            for (float focus : new float[] {0.0F, 0.01F, 0.5F, 0.99F, 1.0F}) {
                int bar = width;
                GateBars.overFocus((x0, y0, x1, y1, color) -> assertTrue(
                    x0 >= 9 && x1 <= 10 + bar && y0 >= 19 && y1 <= 33 && x0 < x1 && y0 < y1,
                    x0 + "," + y0 + " to " + x1 + "," + y1 + " on a bar of " + bar), 10, 20, bar, 10, still(focus, ONE_OF_TWO));
            }
        }
    }

    @Test
    void lagHasItsMarkAtNinetyPercent() {
        assertEquals(63, GateBars.markColumns(new FocusBlows(1, 0.9F, 0, null, 0.0F), 70)[0]);
        assertEquals(0, GateBars.markColumns(FocusBlows.NONE, 70).length);
    }

    // ---------------------------------------------------------------
    // The activated Focus
    // ---------------------------------------------------------------

    private static EnergyStatus pressed(float focus, FocusBlows blows, FocusPress.Now press, boolean calm) {
        return new EnergyStatus(57.0F, 100.0F, 30.0F, focus, blows, new EnergyMotion.Now(false, false, focus, 1.0F), press, 1234L, calm, true, Growth.settled(1, 0), EnergyFlow.Now.still(0.57F), 0.0F);
    }

    @Test
    void theEyeOfAnActivatedFocusIsHigherThanTheOpenEyeOfThePicture() {
        assertTrue(2 * ArmedEye.HALF_HEIGHT + 1 >= GateArt.EYE.height() * 3 / 2, "it has to differ by its shape from a full Focus");
        for (int halfWidth : new int[] {ArmedEye.HALF_WIDTH, ArmedEye.SMALL_HALF_WIDTH}) {
            assertEquals(5, ArmedEye.lid(0, halfWidth, 5.0F));
            assertEquals(0, ArmedEye.lid(halfWidth + 3, halfWidth, 5.0F));
        }
    }

    @Test
    void theActivatedEyeStaysInTheWindowAndIsStillForAPlayerWhoWantsNoFlashes() {
        for (float armed = 0.0F; armed < 3.0F; armed += 0.02F) {
            EnergyStatus status = pressed(0.8F, ONE_OF_TWO, new FocusPress.Now(armed, -1.0F, 0.0F), false);
            int half = FocusRing.SIZE / 2 + 1;
            ArmedEye.large((x0, y0, x1, y1, color) -> assertTrue(x0 >= -half && x1 <= half + 1 && y0 >= -half && y1 <= half + 1 && x0 < x1 && y0 < y1,
                x0 + "," + y0 + " to " + x1 + "," + y1), 0, 0, status);
        }
        assertEquals(ArmedEye.breath(0.2F, true), ArmedEye.breath(0.9F, true));
    }

    @Test
    void aPressInVainShowsThePieceThatIsMissing() {
        FocusBlows none = new FocusBlows(2, 0.5F, 0, null, 0.0F);
        EnergyStatus vain = pressed(0.3F, none, new FocusPress.Now(-1.0F, 0.2F, 0.0F), false);
        assertEquals(new FocusBlows.Share(0.3F, 0.5F), vain.missing());
        assertEquals(GateArt.GREY, at(FocusRing.pixels(vain), 0.4, 12.7));
        assertEquals(0, at(FocusRing.pixels(vain), 0.6, 12.7));
        assertEquals(0, at(FocusRing.pixels(still(0.3F, none)), 0.4, 12.7), "without a press nothing is marked");
        // The Focus has grown enough since the press: nothing is missing any more.
        assertEquals(null, pressed(0.6F, ONE_OF_TWO, new FocusPress.Now(-1.0F, 0.2F, 0.0F), false).missing());
    }

    // ---------------------------------------------------------------
    // The damage
    // ---------------------------------------------------------------

    /** The cut-out as pixels, 30 wide and two rows higher than it is. */
    private static int[] cutOut(FocusPress.Now press, boolean calm) {
        int[] pixels = new int[30 * (DamageNiche.HEIGHT + 2)];
        DamageNiche.cutOut((x0, y0, x1, y1, color) -> {
            for (int y = y0; y < y1; y++) {
                for (int x = x0; x < x1; x++) {
                    pixels[y * 30 + x] = color;
                }
            }
        }, 0, 0, 30, pressed(0.8F, ONE_OF_TWO, press, calm));
        return pixels;
    }

    @Test
    void theCutOutIsFullOfLightOnlyWhileTheNextBlowBringsTheDamage() {
        int middle = 5 * 30 + 15;
        int dark = cutOut(FocusPress.Now.NOTHING, false)[middle];
        int lit = cutOut(new FocusPress.Now(1.0F, -1.0F, 0.0F), false)[middle];
        assertTrue((lit >> 8 & 255) - (dark >> 8 & 255) > 150, "a number that is always there must not read as always ready");
        // It lights up from the left; a player who wants no flashes gets it at once.
        assertEquals(dark, cutOut(new FocusPress.Now(0.0F, -1.0F, 0.0F), false)[5 * 30 + 28]);
        assertTrue(cutOut(new FocusPress.Now(0.0F, -1.0F, 0.0F), true)[5 * 30 + 28] != dark);
    }

    @Test
    void theLineUnderTheDamageBurnsDownUntilTheSecondImpactLands() {
        int before = 31;
        for (float left : new float[] {1.0F, 0.6F, 0.3F, 0.01F, 0.0F}) {
            int[] pixels = cutOut(new FocusPress.Now(-1.0F, -1.0F, left), false);
            int length = 0;
            while (length < 30 && pixels[DamageNiche.HEIGHT * 30 + length] == GateArt.GOLD) {
                length++;
            }
            assertTrue(length < before, "at " + left);
            assertEquals(left > 0.0F, length > 0);
            before = length;
        }
    }
}
