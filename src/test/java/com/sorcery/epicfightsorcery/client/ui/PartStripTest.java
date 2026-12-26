package com.sorcery.epicfightsorcery.client.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.BiConsumer;
import org.junit.jupiter.api.Test;

/** The strip of buttons beside a part: every button can be hit, wherever the part stands and at every "GUI Scale". */
class PartStripTest {

    /** The longest strip there is: a part with looks that also switches the edge of the screen. */
    private static final List<PartButton> LONGEST = List.of(PartButton.PREVIOUS_LOOK, PartButton.NEXT_LOOK, PartButton.SMALLER,
        PartButton.LARGER, PartButton.HIDE, PartButton.RESET, PartButton.COMPANION);
    private static final List<PartButton> SHORTEST = List.of(PartButton.SMALLER, PartButton.LARGER, PartButton.HIDE, PartButton.RESET);

    /** Parts of several sizes, everywhere on a full screen at every scale, also on the smallest one the game gives, 320 x 240. */
    private static void everywhere(BiConsumer<PartStrip, HudBox> check) {
        for (int guiScale = 1; guiScale <= 8; guiScale++) {
            for (UiSize pixels : new UiSize[] {new UiSize(1920, 1080), new UiSize(3840, 2160), new UiSize(320 * guiScale, 240 * guiScale)}) {
                UiSize screen = new UiSize(pixels.width() / guiScale, pixels.height() / guiScale);
                if (screen.width() < 320 || screen.height() < 240) {
                    // The game does not offer this scale for this window.
                    continue;
                }
                for (UiSize part : new UiSize[] {new UiSize(16, 16), new UiSize(24, 24), new UiSize(103, 30), new UiSize(182, 9), new UiSize(60, 200)}) {
                    for (int x = 0; x <= 4; x++) {
                        for (int y = 0; y <= 12; y++) {
                            HudBox box = new HudBox((screen.width() - part.width()) * x / 4, (screen.height() - part.height()) * y / 12,
                                part.width(), part.height());
                            for (List<PartButton> buttons : List.of(LONGEST, SHORTEST)) {
                                PartStrip strip = PartStrip.of(box, box.y(), buttons, screen, guiScale);
                                HudBox all = strip.box();
                                assertTrue(all.x() >= 0 && all.y() >= 0 && all.x() + all.width() <= screen.width()
                                    && all.y() + all.height() <= screen.height(), "off the screen: " + all + " on " + screen);
                                check.accept(strip, box);
                            }
                        }
                    }
                }
            }
        }
    }

    private static boolean meet(HudBox a, HudBox b) {
        return a.x() < b.x() + b.width() && b.x() < a.x() + a.width() && a.y() < b.y() + b.height() && b.y() < a.y() + a.height();
    }

    @Test
    void noButtonLiesOnAnotherOneAndEachIsWhereItIsDrawn() {
        everywhere((strip, part) -> {
            for (int i = 0; i < strip.buttons().size(); i++) {
                HudBox button = strip.buttonBox(i);
                assertEquals(strip.buttons().get(i), strip.buttonAt(button.x() + button.width() / 2.0, button.y() + button.height() / 2.0));
                assertTrue(strip.box().contains(button.x(), button.y()));
                for (int other = i + 1; other < strip.buttons().size(); other++) {
                    assertFalse(meet(button, strip.buttonBox(other)), "two buttons on each other");
                }
            }
        });
    }

    @Test
    void theStripLeavesThePartFree() {
        everywhere((strip, part) -> {
            // Only a part as high as the screen has no room above it and none below it.
            if (part.height() < 200) {
                assertFalse(meet(strip.box(), part), "the strip " + strip.box() + " lies on its part " + part);
            }
        });
    }

    @Test
    void theMouseReachesTheStripFromThePartWithoutLosingIt() {
        HudBox part = new HudBox(100, 100, 80, 20);
        PartStrip strip = PartStrip.of(part, 100, SHORTEST, new UiSize(640, 360), 3);
        int bottom = strip.y() + strip.size();
        for (int y = bottom; y < 100; y++) {
            assertTrue(strip.keeps(part, 110, y), "lost at " + y);
        }
        assertFalse(strip.keeps(part, 110, 130));
        assertNull(strip.buttonAt(110, bottom + 1), "the space between is no button");
    }

    @Test
    void theStripStandsAboveTheHighestLook() {
        // The part is 20 high now, its highest look at the same place would start at 60.
        PartStrip strip = PartStrip.of(new HudBox(100, 100, 80, 20), 60, LONGEST, new UiSize(640, 360), 3);
        assertTrue(strip.y() + strip.size() <= 60);
        // And the mouse keeps it on the long way up, from anywhere on the part.
        HudBox part = new HudBox(100, 100, 80, 20);
        for (int y = strip.y(); y < 100; y++) {
            for (int x : new int[] {100, 140, 179}) {
                assertTrue(strip.keeps(part, x, y), "lost at " + x + ", " + y);
            }
        }
        assertFalse(strip.keeps(part, 140, 110), "on the part itself a smaller one can lie");
    }

    @Test
    void aButtonIsLargeEnoughAtEveryScale() {
        for (int guiScale = 1; guiScale <= 8; guiScale++) {
            assertTrue(PartStrip.buttonSize(guiScale) * guiScale >= 32, "at " + guiScale);
        }
    }
}
