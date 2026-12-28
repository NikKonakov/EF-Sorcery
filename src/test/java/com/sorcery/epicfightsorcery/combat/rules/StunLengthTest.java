package com.sorcery.epicfightsorcery.combat.rules;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class StunLengthTest {

    /** The flinches of Epic Fight's mobs: a human's or a creeper's, a spider's, an enderman's (blend, clip). */
    private static final float[][] FLINCHES = {{0.05F, 0.05F}, {0.08F, 0.1667F}, {0.05F, 0.125F}};

    @Test
    void theStunTakesAsManyTicksAsAskedFor() {
        for (float[] flinch : FLINCHES) {
            for (int ticks = 8; ticks <= 60; ticks++) {
                float extra = StunLength.extraBlend(ticks, flinch[0], flinch[1]);
                assertEquals(ticks, StunLength.ticks(extra, flinch[0], flinch[1]), "blend " + flinch[0] + ", clip " + flinch[1]);
            }
        }
    }

    @Test
    void aStunShorterThanTheClipIsTheClip() {
        assertEquals(0.0F, StunLength.extraBlend(0, 0.05F, 0.05F));
        assertEquals(0.0F, StunLength.extraBlend(2, 0.05F, 0.75F));
    }
}
