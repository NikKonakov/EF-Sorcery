package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FrameBlowTest {

    /** Final Blow, Flying Kick, Dropkick, Headbutt: one for each style, and each of them can become a Black Flash. */
    @Test
    void eachStyleHasTheOneTheAuthorHasNamed() {
        Set<FightingStyle> have = EnumSet.noneOf(FightingStyle.class);
        Set<SpecialHit> blows = EnumSet.noneOf(SpecialHit.class);
        for (FrameBlow frame : FrameBlow.values()) {
            assertTrue(have.add(frame.blow().style()), frame.blow().style() + " has two");
            assertTrue(FlashMove.of(frame.blow()).isPresent(), frame + " can be no Black Flash");
            assertEquals(frame, FrameBlow.of(frame.blow()).orElseThrow());
            blows.add(frame.blow());
        }
        assertEquals(EnumSet.of(SpecialHit.FINAL_BLOW, SpecialHit.FLYING_KICK, SpecialHit.DROPKICK, SpecialHit.CHASE_HEADBUTT), blows);
        assertEquals(EnumSet.allOf(FightingStyle.class), have);
        assertTrue(FrameBlow.of(SpecialHit.LIVER_BLOW).isEmpty(), "every other blow has none");
    }

    /** Red belongs to the Black Flash. Light and dark have to lie far apart, or nobody sees two tones. */
    @Test
    void twoHardTonesAndNoneOfThemRed() {
        for (FrameBlow frame : FrameBlow.values()) {
            assertTrue(light(frame.paper()) > 0.85 && light(frame.ink()) < 0.2, frame + " is not light and dark");
            for (int tone : new int[] {frame.paper(), frame.ink()}) {
                int red = tone >> 16 & 0xFF;
                int others = Math.max(tone >> 8 & 0xFF, tone & 0xFF);
                assertTrue(red - others < 0x30, frame + " has a red tone: " + Integer.toHexString(tone));
            }
        }
    }

    /** Much weaker than a Black Flash: never the whole picture, and gone after a few frames. */
    @Test
    void itStaysRoundTheBlow() {
        double zoom = 1.0 / Math.tan(Math.toRadians(35.0));
        for (double before = 0.1; before < 60.0; before += 0.1) {
            double reach = FrameBlow.reach(before, zoom);
            assertTrue(reach >= 0.2 && reach <= 0.4, before + " blocks before the eyes: " + reach);
        }
        assertTrue(FrameBlow.reach(3.0, zoom) > FrameBlow.reach(5.0, zoom), "farther away it is smaller");
        assertTrue(FrameBlow.LASTS <= 0.1);
    }

    private static double light(int tone) {
        return (0.299 * (tone >> 16 & 0xFF) + 0.587 * (tone >> 8 & 0xFF) + 0.114 * (tone & 0xFF)) / 255.0;
    }
}
