package com.sorcery.epicfightsorcery.client.hud;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.data.StyleStep;
import org.junit.jupiter.api.Test;

/** What the energy display sees in a Focus that changes: charging, a blow, or nothing. */
class EnergyMotionTest {

    private final EnergyMotion motion = new EnergyMotion();

    @Test
    void theFirstNumberIsNeitherChargingNorABlow() {
        EnergyMotion.Now now = this.motion.update(0.7F, 5000L);
        assertFalse(now.charging());
        assertFalse(now.flash());
        assertEquals(0.7F, now.spentUpTo());
    }

    @Test
    void aGrowingFocusIsChargingUntilItStops() {
        this.motion.update(0.1F, 0L);
        assertTrue(this.motion.update(0.2F, 50L).charging());
        // Between two updates of the server the number stands still for some frames.
        assertTrue(this.motion.update(0.2F, 200L).charging());
        assertFalse(this.motion.update(0.2F, 50L + EnergyMotion.CHARGING_MILLIS).charging());
    }

    @Test
    void aBlowStandsWhiteThenMeltsDownToWhatIsLeft() {
        this.motion.update(1.0F, 0L);
        EnergyMotion.Now hit = this.motion.update(0.5F, 100L);
        assertTrue(hit.flash());
        assertEquals(1.0F, hit.spentUpTo());

        EnergyMotion.Now early = this.motion.update(0.5F, 100L + EnergyMotion.WHITE_MILLIS + 50L);
        EnergyMotion.Now late = this.motion.update(0.5F, 100L + EnergyMotion.BLOW_MILLIS - 20L);
        assertFalse(early.flash());
        assertTrue(early.spentUpTo() > late.spentUpTo() && late.spentUpTo() > 0.5F, early + ", " + late);
        assertTrue(early.fading() < late.fading());

        assertEquals(0.5F, this.motion.update(0.5F, 100L + EnergyMotion.BLOW_MILLIS).spentUpTo());
    }

    @Test
    void theSlowLeakIsNoBlow() {
        this.motion.update(0.9F, 0L);
        // Two percent of a full Focus, once a second.
        EnergyMotion.Now leaked = this.motion.update(0.88F, 900L);
        assertFalse(leaked.flash());
        assertEquals(0.88F, leaked.spentUpTo());
    }

    @Test
    void afterAGapTheOldNumberSaysNothing() {
        this.motion.update(1.0F, 0L);
        assertFalse(this.motion.update(0.0F, EnergyMotion.FORGET_MILLIS + 1L).flash());
    }

    @Test
    void theEmptyFocusAfterARespawnIsNoBlow() {
        this.motion.update(1.0F, 0L);
        this.motion.forget();
        EnergyMotion.Now now = this.motion.update(0.0F, 16L);
        assertFalse(now.flash());
        assertEquals(0.0F, now.spentUpTo());
    }

    @Test
    void chargingAgainOverAMeltingPieceNeverPointsBackwards() {
        this.motion.update(0.5F, 0L);
        this.motion.update(0.0F, 10L);
        EnergyMotion.Now now = this.motion.update(0.6F, 200L);
        assertTrue(now.charging());
        assertEquals(0.6F, now.spentUpTo());
    }

    @Test
    void aNewStepIsNewsForAMoment() {
        EnergyMotion motion = new EnergyMotion();
        // The step a player joins the world with is nothing new.
        assertEquals(0.0F, motion.stepNews(StyleStep.RHYTHM, 1000L));
        assertEquals(0.0F, motion.stepNews(StyleStep.RHYTHM, 1016L));
        assertEquals(1.0F, motion.stepNews(StyleStep.LAG, 1032L));
        assertEquals(0.5F, motion.stepNews(StyleStep.LAG, 1032L + EnergyMotion.STEP_NEWS_MILLIS / 2), 0.01F);
        assertEquals(0.0F, motion.stepNews(StyleStep.LAG, 1032L + EnergyMotion.STEP_NEWS_MILLIS));
        // Another player object, as after a respawn: again nothing new.
        assertEquals(1.0F, motion.stepNews(StyleStep.ECHO, 5000L));
        motion.forget();
        assertEquals(0.0F, motion.stepNews(StyleStep.MASTERY, 5016L));
    }
}
