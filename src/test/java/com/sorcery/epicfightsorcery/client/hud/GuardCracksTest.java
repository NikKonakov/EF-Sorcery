package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

/** The sign of the guard cracks as fast as the guard really wears out, falls apart when it breaks and heals when it is lowered. */
class GuardCracksTest {

    /** What Epic Fight adds to the penalty with each blow ({@code guard.json}). */
    private static final float GROWTH = 0.6F;

    private final GuardCracks cracks = new GuardCracks();
    private float penalty;
    private float stamina = 15.0F;
    private long millis = 5000L;

    /** One stopped blow, as Epic Fight counts it. False when it could not be paid: then the guard breaks. */
    private boolean blow(float impact) {
        this.millis += 600L;
        this.penalty += GROWTH;
        float price = this.penalty * impact;
        boolean paid = this.stamina >= price;
        if (paid) {
            // The penalty reaches the client one frame before the stamina.
            this.cracks.update(this.penalty, this.stamina, false, this.millis);
            this.stamina -= price;
        }
        this.now(!paid);
        return paid;
    }

    private GuardCracks.Now now(boolean breaking) {
        this.millis += 16L;
        return this.cracks.update(this.penalty, this.stamina, breaking, this.millis);
    }

    @Test
    void theCracksGrowAndTheLastStepIsTheBlowBeforeTheBreak() {
        assertFalse(this.now(false).seen(), "nothing before the first blow");
        float before = 0.0F;
        boolean holds = this.blow(1.0F);
        while (holds) {
            GuardCracks.Now now = this.now(false);
            assertTrue(now.seen() && now.cracks() >= before);
            before = now.cracks();
            holds = this.blow(1.0F);
        }
        assertEquals(GuardCracks.LAST, before, "the net is torn before the blow that breaks it");
        assertTrue(this.now(true).falling() >= 0.0F);
    }

    @Test
    void theFirstBlowOfAWeakEnemyLeavesItWhole() {
        this.blow(0.5F);
        assertEquals(GuardCracks.WHOLE, this.now(false).cracks());
        assertTrue(this.now(false).seen());
    }

    @Test
    void aStrongEnemyCracksItAtOnce() {
        this.blow(8.0F);
        assertTrue(this.now(false).cracks() >= 2.0F);
    }

    @Test
    void aBrokenSignFallsAndIsGoneUntilTheNextBlow() {
        this.stamina = 0.1F;
        this.blow(1.0F);
        assertTrue(this.now(true).falling() >= 0.0F);
        this.millis += GuardCracks.FALL_MILLIS;
        assertFalse(this.now(false).seen(), "gone, though the penalty still stands");
        this.penalty = 0.0F;
        assertFalse(this.now(false).seen(), "and it does not heal");
        this.stamina = 15.0F;
        this.blow(0.5F);
        assertEquals(new GuardCracks.Now(true, 0.0F, 0.0F, -1.0F).cracks(), this.now(false).cracks(), "a new sign is whole");
    }

    @Test
    void aStaggerWithoutABlowBreaksNothing() {
        this.blow(1.0F);
        this.millis += 1000L;
        assertTrue(this.now(true).falling() < 0.0F);
    }

    @Test
    void theCracksCloseWhenTheCountStartsAgain() {
        this.blow(4.0F);
        float cracked = this.now(false).cracks();
        assertTrue(cracked > 0.0F);
        this.penalty = 0.0F;
        this.now(false);
        this.millis += GuardCracks.HEAL_MILLIS / 2;
        float half = this.now(false).cracks();
        assertTrue(half > 0.0F && half < cracked);
        this.millis += GuardCracks.HEAL_MILLIS;
        assertFalse(this.now(false).seen());
    }

    @Test
    void aBlowThatCostsNothingLeavesNoCrack() {
        this.blow(0.0F);
        assertEquals(GuardCracks.WHOLE, this.now(false).cracks());
    }

    @Test
    void theBlowsLeftAreCountedAsEpicFightTakesThem() {
        // Penalty 0.6 paid; the next cost 1.2, 1.8 and 2.4.
        assertEquals(0, GuardCracks.blowsLeft(1.1F, 0.6F, GROWTH, 1.0F));
        assertEquals(1, GuardCracks.blowsLeft(1.3F, 0.6F, GROWTH, 1.0F));
        assertEquals(2, GuardCracks.blowsLeft(3.1F, 0.6F, GROWTH, 1.0F));
        assertEquals(3, GuardCracks.blowsLeft(5.5F, 0.6F, GROWTH, 1.0F));
    }

    /** The pieces of the broken sign are the cracked sign: none of its pixels is lost or doubled. */
    @Test
    void thePictureHoldsWhatTheCodeCutsOut() throws IOException {
        try (InputStream in = GuardCracksTest.class.getResourceAsStream("/assets/epicfight_sorcery/textures/gui/hud/guard_sign.png")) {
            assertNotNull(in);
            BufferedImage picture = ImageIO.read(in);
            assertEquals(GuardSign.PICTURE_WIDTH, picture.getWidth());
            assertEquals(GuardSign.PICTURE_HEIGHT, picture.getHeight());
            for (int row = 0; row < 2; row++) {
                for (int y = row * GuardSign.CELL; y < (row + 1) * GuardSign.CELL; y++) {
                    for (int x = 0; x < GuardSign.CELL; x++) {
                        int pieces = 0;
                        for (int piece = 0; piece < GuardSign.FLIGHT.length; piece++) {
                            pieces += picture.getRGB((GuardSign.PIECES + piece) * GuardSign.CELL + x, y) >>> 24 != 0 ? 1 : 0;
                        }
                        int cracked = picture.getRGB(GuardCracks.LAST * GuardSign.CELL + x, y) >>> 24 != 0 ? 1 : 0;
                        assertEquals(cracked, pieces, "at " + x + ", " + y);
                    }
                }
            }
        }
    }
}
