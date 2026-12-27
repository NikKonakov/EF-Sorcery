package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.SpecialPhases;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.ZoneGlideRules;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of the Brawler's special out of a run in the Zone ({@code special/ZoneGlide}): when the key gives it, that its blow is a Black Flash and lengthens the
 * Zone, what the stance costs of the Zone, and how fast he turns. Everything begins with a press of the special key at the end of a run.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneGlideGameTests {
    private ZoneGlideGameTests() {}

    private static final int NEVER = -1;
    /** Ticks from the press to the burst: Epic Fight counts the first one with the press itself. */
    private static final int WIND_UP = 31;
    /** Blocks over the floor at the end of a jump on the run: he runs all the same. */
    private static final double HOP = 0.3;

    /** One press, and what came of it. */
    private static final class Try {
        private final FormFight fight;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        private int glidesAt = NEVER;
        private int burstsAt = NEVER;
        private int strikesAt = NEVER;
        private boolean slides;
        private boolean vanishes;
        /** The tick after the special in which the energy key is tapped; 0 = it was down before. */
        private int focusAt;
        private boolean outOfAHop;
        private int zoneAtThePress;
        private int zoneAtTheBurst;
        private int zoneAtTheEnd;
        private int flashes;
        private float sharpestTurn;
        private float turned;

        private Try(GameTestHelper helper) {
            fight = new FormFight(helper, "sorcery_test_zone_glide", FightingStyle.STEP_IN).withAFullGauge();
            // The stand-in is the same in every round, and the one before has left him in its clip.
            fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
            fight.player.setYRot(0.0F);
            fight.patch.setModelYRot(0.0F, false);
            fight.patch.preTick();
            Zone.clear(fight.player);
        }

        private int zone() {
            return SorceryPlayers.get(fight.player).getZoneTicksLeft();
        }

        private Try inTheZone() {
            Zone.flashLanded(fight.player, Optional.of(FlashMove.FINAL_BLOW), 0.0F);
            for (int tick = 0; tick < 5 && !Zone.isIn(fight.player); tick++) {
                Zone.tick(fight.player);
            }
            return this;
        }

        private Try runs() {
            fight.player.setSprinting(true);
            for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
                fight.patch.preTick();
                fight.patch.preTickServer();
            }
            return this;
        }

        /** @param eachTick what else happens, after everything of this tick */
        private Try presses(int ticks, Runnable eachTick) {
            if (focusAt == 0) {
                FocusCharge.setKeyHeld(fight.player, true);
            } else {
                TestPlayers.letTheEnergyKeyGo(fight.player);
            }
            zoneAtThePress = zone();
            if (outOfAHop) {
                fight.player.setPos(fight.player.position().add(0.0, HOP, 0.0));
                fight.player.setOnGround(false);
            }
            ChaseGameTests.press(fight.patch);
            float[] faced = {fight.patch.getYRot()};
            fight.goesOn(ticks, tick -> {
                if (tick == focusAt) {
                    FocusCharge.setKeyHeld(fight.player, true);
                } else if (focusAt != 0 && tick == focusAt + 1) {
                    FocusCharge.setKeyHeld(fight.player, false);
                }
                boolean glides = plays(fight.patch, SorcerySpecials.ZONE_GLIDE);
                glidesAt = glides && glidesAt == NEVER ? tick : glidesAt;
                boolean bursts = glides && !fight.patch.getAnimator().getPlayerFor(null).getAnimation().get().isLinkAnimation()
                    && fight.patch.getAnimator().getPlayerFor(null).getElapsedTime() >= ZoneGlideRules.BURSTS;
                float turns = Math.abs(fight.patch.getYRot() - faced[0]);
                if (bursts && burstsAt != NEVER) {
                    sharpestTurn = Math.max(sharpestTurn, turns);
                    turned += turns;
                }
                faced[0] = fight.patch.getYRot();
                boolean strikes = plays(fight.patch, SorcerySpecials.ZONE_BLOW);
                strikesAt = strikes && strikesAt == NEVER ? tick : strikesAt;
                slides |= plays(fight.patch, SorcerySpecials.SLIDE);
                vanishes |= plays(fight.patch, SorcerySpecials.SPRINT_START);
                if (glides) {
                    traveller.go(fight.patch, SorcerySpecials.ZONE_GLIDE.get());
                } else if (strikes) {
                    traveller.go(fight.patch, SorcerySpecials.ZONE_BLOW.get());
                }
                Zone.tick(fight.player);
                FlashGauge.tick(fight.player);
                if (bursts && burstsAt == NEVER) {
                    burstsAt = tick;
                    zoneAtTheBurst = zone();
                }
                flashes = Math.max(flashes, Zone.flashes(fight.player));
                eachTick.run();
            });
            zoneAtTheEnd = zone();
            return this;
        }

        private void ends(String what, boolean right, List<String> wrong) {
            String all = String.format(Locale.ROOT, "%s: glides at tick %d, bursts at %d, strikes at %d, slides %s, vanishes %s; Zone %d at the press, %d at the burst, %d at the end; "
                + "%d flashes; sharpest turn %.2f, turned %.1f; stands %s from the start", what, glidesAt, burstsAt, strikesAt, slides, vanishes, zoneAtThePress, zoneAtTheBurst, zoneAtTheEnd,
                flashes, sharpestTurn, turned, fight.player.position().subtract(SpecialMoveGameTests.RUNWAY));
            Zone.clear(fight.player);
            fight.isOver(all, right, wrong);
        }
    }

    /** The whole move: with the Zone's clock standing in the stance, and the blow of it lands as the next Black Flash, wherever on the way the enemy stands. */
    @GameTest(template = "empty")
    public static void inTheZoneItIsAGlideAndTheNextBlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {3.0, 7.0, 11.0}) {
            Try one = new Try(helper).inTheZone();
            one.fight.with(EntityType.HUSK, ahead, 0.0);
            one.runs().presses(WIND_UP + 30, () -> { });
            boolean waited = one.zoneAtThePress - one.zoneAtTheBurst <= 1;
            one.ends("an enemy " + ahead + " blocks ahead", one.glidesAt != NEVER && Math.abs(one.burstsAt - WIND_UP) <= 2 && one.strikesAt > one.burstsAt && waited && one.flashes == 2
                && one.zoneAtTheEnd > one.zoneAtThePress && !one.fight.losses.getFirst().isEmpty() && one.fight.focus() > 0.0F, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /**
     * In the Zone he can rely on it: also right after the Black Flash before, when the Zone has had all of its own, and out of the end of a jump on the run. The next
     * one goes on getting ready in the stance, and a fist that is none all the same is a blow with the energy of every special, for its price.
     */
    @GameTest(template = "empty")
    public static void inTheZoneItNeedsNoBlackFlashThatIsReady(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"right after a Black Flash", "a second later", "a full Zone", "out of a hop"}) {
            Try one = new Try(helper).inTheZone();
            one.fight.with(EntityType.HUSK, 7.0, 0.0);
            boolean isOne = what.equals("a second later") || what.equals("out of a hop");
            if (what.equals("a full Zone")) {
                for (int more = 0; more < 10 && !Zone.isFull(one.fight.player); more++) {
                    Zone.flashLanded(one.fight.player, Optional.of(FlashMove.FINAL_BLOW), 0.0F);
                }
            } else if (what.equals("out of a hop")) {
                one.outOfAHop = true;
            } else {
                FlashGauge.spent(one.fight.player, null);
            }
            for (int tick = 0; what.equals("a second later") && tick < 20; tick++) {
                Zone.tick(one.fight.player);
                FlashGauge.tick(one.fight.player);
            }
            int before = Zone.flashes(one.fight.player);
            float focus = one.fight.focus();
            one.runs().presses(WIND_UP + 30, () -> { });
            boolean landed = !one.fight.losses.getFirst().isEmpty() && one.glidesAt != NEVER && !one.slides && !one.vanishes;
            // Right after one it hangs on the way whether the next is ready in time, so there only the glide itself is asked for.
            boolean asExpected = isOne ? one.flashes == before + 1 : !what.equals("a full Zone") || one.flashes == before && one.fight.focus() < focus;
            one.ends(what + ", " + before + " flashes before", landed && asExpected, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The author taps the energy key and does not hold it. A tap a moment after the special key still makes the glide of the slide; once he has thrown himself down it is too late. */
    @GameTest(template = "empty")
    public static void aTapOfTheEnergyKeyAMomentLaterMakesItTheGlideToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int late : new int[] {2, 8, 14}) {
            Try one = new Try(helper).inTheZone();
            one.fight.with(EntityType.HUSK, 11.0, 0.0);
            one.focusAt = late;
            one.runs().presses(WIND_UP + 36, () -> { });
            boolean glides = one.slides && one.glidesAt >= late && one.glidesAt <= late + 1 && one.burstsAt != NEVER && one.flashes == 2;
            one.ends("a tap " + late + " ticks after the special", late < 14 ? glides : one.slides && one.glidesAt == NEVER, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Outside the Zone, when it is about to end, and with the switch off, the key gives what it gave before. */
    @GameTest(template = "empty")
    public static void everywhereElseTheKeyGivesWhatItGaveBefore(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"outside the Zone", "about to end", "switched off", "no Focus"}) {
            Try one = new Try(helper);
            if (!what.equals("outside the Zone")) {
                one.inTheZone();
            }
            one.fight.with(EntityType.HUSK, 7.0, 0.0);
            if (what.equals("about to end")) {
                while (one.zone() > 10) {
                    Zone.tick(one.fight.player);
                }
            } else if (what.equals("switched off")) {
                TestSwitch.ZONE_GLIDE.flip(one.fight.player);
            } else if (what.equals("no Focus")) {
                SorceryPlayers.get(one.fight.player).setFocus(0.0F);
            }
            one.runs().presses(12, () -> { });
            if (what.equals("switched off")) {
                TestSwitch.ZONE_GLIDE.flip(one.fight.player);
            }
            one.ends(what, one.glidesAt == NEVER && (one.slides || one.vanishes), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With the energy key pressed together with the special it waits for the Focus, as the vanishing sprint does. */
    @GameTest(template = "empty")
    public static void pressedTogetherWithTheFocusItWaitsForIt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).inTheZone();
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
        TestPlayers.letTheEnergyKeyGo(one.fight.player);
        one.runs().presses(12, () -> { });
        one.ends("both keys at once", Math.abs(one.glidesAt - 5) <= 1 && !one.slides && !one.vanishes, wrong);
        // The same with a tap after the special: the Focus comes a quarter of a second later, or at once where that would be too late.
        for (int late : new int[] {2, 8}) {
            Try tapped = new Try(helper).inTheZone();
            tapped.focusAt = late;
            tapped.runs().presses(16, () -> { });
            tapped.ends("a tap " + late + " ticks after the special", tapped.slides && tapped.glidesAt >= late && tapped.glidesAt <= late + 6, wrong);
        }
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        FormFight.done(helper, wrong);
    }

    /** The Zone gives nothing for a stance that is broken off, and with the switch off the time runs in every stance. */
    @GameTest(template = "empty")
    public static void aStanceThatIsBrokenOffCostsItsTime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int brokenAfter = 20;
        Try broken = new Try(helper).inTheZone().runs();
        int[] tick = {0};
        broken.presses(brokenAfter + 2, () -> {
            if (++tick[0] == brokenAfter) {
                broken.fight.patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
            }
        });
        broken.ends("broken off after " + brokenAfter + " ticks", broken.glidesAt != NEVER && broken.burstsAt == NEVER
            && Math.abs(broken.zoneAtThePress - broken.zoneAtTheEnd - brokenAfter) <= 3, wrong);

        Try runsOn = new Try(helper).inTheZone().runs();
        TestSwitch.ZONE_WAITS.flip(runsOn.fight.player);
        runsOn.presses(WIND_UP + 4, () -> { });
        TestSwitch.ZONE_WAITS.flip(runsOn.fight.player);
        runsOn.ends("with the time running", runsOn.burstsAt != NEVER && Math.abs(runsOn.zoneAtThePress - runsOn.zoneAtTheBurst - runsOn.burstsAt) <= 2, wrong);
        FormFight.done(helper, wrong);
    }

    /** In the glide the body follows the look, but only so fast, and the way bends with it. */
    @GameTest(template = "empty")
    public static void inTheGlideHeTurnsNoFasterThanSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float look = 30.0F;
        double limit = SorceryConfig.STRENGTHENED.glideTurnsDegrees.get();
        for (boolean steers : new boolean[] {true, false}) {
            Try one = new Try(helper).inTheZone().runs();
            one.presses(WIND_UP + 26, () -> {
                if (steers && one.burstsAt != NEVER) {
                    one.fight.player.setYRot(look);
                }
            });
            double aside = Math.abs(one.fight.player.getX() - SpecialMoveGameTests.RUNWAY.x);
            double ahead = one.fight.player.getZ() - SpecialMoveGameTests.RUNWAY.z;
            one.ends(steers ? "he looks aside" : "he looks ahead", one.strikesAt != NEVER && ahead > 7.0 && one.sharpestTurn <= limit + 0.01
                && (steers ? Math.abs(one.turned - look) < 1.0F && aside > 1.5 : aside < 0.2), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The stance is as long as it is set. */
    @GameTest(template = "empty")
    public static void theStanceIsAsLongAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_GLIDE).get();
        try {
            for (double seconds : new double[] {1.0, 2.0}) {
                SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_GLIDE).set(seconds);
                Try one = new Try(helper).inTheZone().runs().presses(60, () -> { });
                one.ends("set to " + seconds, one.burstsAt != NEVER && Math.abs(one.burstsAt - seconds * 20.0) <= 2.0, wrong);
            }
        } finally {
            SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_GLIDE).set(usual);
        }
        FormFight.done(helper, wrong);
    }
}
