package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.ZoneGlideRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of the Brawler's special out of a run in the Zone ({@code combat/special/ZoneGlide}): when the key gives it, that its blow is a Black Flash and lengthens the
 * Zone, what the stance costs of the Zone, and how fast he turns. Everything begins with a press of the special key at the end of a run.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneGlideGameTests {
    private ZoneGlideGameTests() {}

    /** Ticks from the press to the burst: Epic Fight counts the first one with the press itself. */
    private static final int WIND_UP = 31;

    /** One press, and what came of it. */
    private static final class Try extends ZoneRun {
        private int glidesAt = ZoneRun.NEVER;
        private int burstsAt = ZoneRun.NEVER;
        private int strikesAt = ZoneRun.NEVER;
        private boolean slides;
        private boolean vanishes;
        private int zoneAtTheBurst;
        private float faced;
        private float sharpestTurn;
        private float turned;

        private Try(GameTestHelper helper) {
            super(helper, "sorcery_test_zone_glide", FightingStyle.STEP_IN, List.of(SorcerySpecials.ZONE_GLIDE, SorcerySpecials.ZONE_BLOW));
        }

        private Try isInTheZone() {
            inTheZone();
            return this;
        }

        private Try hasRun() {
            runs();
            return this;
        }

        @Override
        void sees(int tick) {
            boolean glides = plays(fight.patch, SorcerySpecials.ZONE_GLIDE);
            glidesAt = glides && glidesAt == ZoneRun.NEVER ? tick : glidesAt;
            boolean bursts = isIn(SorcerySpecials.ZONE_GLIDE) && time() >= ZoneGlideRules.BURSTS;
            float turns = Math.abs(fight.patch.getYRot() - faced);
            if (bursts && burstsAt != ZoneRun.NEVER) {
                sharpestTurn = Math.max(sharpestTurn, turns);
                turned += turns;
            }
            faced = fight.patch.getYRot();
            strikesAt = plays(fight.patch, SorcerySpecials.ZONE_BLOW) && strikesAt == ZoneRun.NEVER ? tick : strikesAt;
            slides |= plays(fight.patch, SorcerySpecials.SLIDE);
            vanishes |= plays(fight.patch, SorcerySpecials.SPRINT_START);
            if (bursts && burstsAt == ZoneRun.NEVER) {
                burstsAt = tick;
                zoneAtTheBurst = zone();
            }
        }

        private void ends(String what, boolean right, List<String> wrong) {
            ends(what, String.format(Locale.ROOT, "glides at tick %d, bursts at %d, strikes at %d, slides %s, vanishes %s; Zone %d at the burst; sharpest turn %.2f, turned %.1f",
                glidesAt, burstsAt, strikesAt, slides, vanishes, zoneAtTheBurst, sharpestTurn, turned), right, wrong);
        }
    }

    /** The whole move, without Focus: with the Zone's clock standing in the stance, and the blow of it lands as the next Black Flash, wherever on the way the enemy stands. */
    @GameTest(template = "empty")
    public static void inTheZoneItIsAGlideAndTheNextBlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {3.0, 7.0, 11.0, 15.0}) {
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, ahead, 0.0);
            float focus = one.fight.focus();
            one.hasRun().presses(WIND_UP + 30, () -> { });
            boolean waited = one.zoneAtThePress - one.zoneAtTheBurst <= 1;
            one.ends("an enemy " + ahead + " blocks ahead", one.glidesAt != ZoneRun.NEVER && Math.abs(one.burstsAt - WIND_UP) <= 2 && one.strikesAt > one.burstsAt && waited && one.flashes == 2
                && one.zoneAtTheEnd > one.zoneAtThePress && !one.fight.losses.getFirst().isEmpty() && one.fight.focus() >= focus, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /**
     * In the Zone he can rely on it: also right after the Black Flash before, when the Zone has had all of its own, and out of the end of a jump on the run. The next
     * one goes on getting ready in the stance, and a fist that is none all the same is an ordinary blow. It takes no Focus.
     */
    @GameTest(template = "empty")
    public static void inTheZoneItNeedsNoBlackFlashThatIsReady(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"right after a Black Flash", "soon after it", "a full Zone", "out of a hop", "no Focus at all", "the energy key down, too little Focus"}) {
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, 7.0, 0.0);
            boolean isOne = what.equals("soon after it") || what.equals("out of a hop") || what.contains("Focus");
            if (what.equals("a full Zone")) {
                one.fillsTheZone();
            } else if (what.equals("out of a hop")) {
                one.outOfAHop = true;
            } else if (what.contains("Focus")) {
                one.withFocus = what.startsWith("the energy key");
                SorceryPlayers.get(one.fight.player).setFocus(0.0F);
            } else {
                FlashGauge.spent(one.fight.player, null);
            }
            // The rest is over while he is still in the stance.
            int untilItIsReady = Math.round(SorceryConfig.FLASH.gaugeTuning().zoneRestSeconds() * 20.0F);
            for (int tick = 0; what.equals("soon after it") && tick < untilItIsReady - WIND_UP + 5; tick++) {
                Zone.tick(one.fight.player);
                FlashGauge.tick(one.fight.player);
            }
            int before = Zone.flashes(one.fight.player);
            float focus = one.fight.focus();
            one.hasRun().presses(WIND_UP + 30, () -> { });
            boolean landed = !one.fight.losses.getFirst().isEmpty() && one.glidesAt != ZoneRun.NEVER && !one.slides && !one.vanishes;
            // Right after one it hangs on the way whether the next is ready in time, so there only the glide itself is asked for.
            boolean asExpected = isOne ? one.flashes == before + 1 : !what.equals("a full Zone") || one.flashes == before && one.fight.focus() >= focus;
            one.ends(what + ", " + before + " flashes before", landed && asExpected, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Which of the two he gets is known from the press on: a tap of the energy key after the special key changes nothing any more. */
    @GameTest(template = "empty")
    public static void aTapOfTheEnergyKeyInItChangesNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int[] tap : new int[][] {{2, 0}, {14, 0}, {WIND_UP + 4, 0}, {2, 1}, {14, 1}, {WIND_UP + 4, 1}}) {
            int late = tap[0];
            boolean isFull = tap[1] == 1;
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, 11.0, 0.0);
            if (isFull) {
                one.fillsTheZone();
            }
            int before = Zone.flashes(one.fight.player);
            one.focusAt = late;
            float focus = one.fight.focus();
            one.hasRun().presses(WIND_UP + 30, () -> { });
            one.ends("a tap " + late + " ticks after the special, the Zone full " + isFull, !one.slides && !one.vanishes && Math.abs(one.burstsAt - WIND_UP) <= 2
                && !one.fight.losses.getFirst().isEmpty() && one.flashes == (isFull ? before : 2)
                && one.fight.focus() >= focus, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With Focus, outside the Zone, when it is about to end, and with the switch off, the key gives what it gave before. */
    @GameTest(template = "empty")
    public static void everywhereElseTheKeyGivesWhatItGaveBefore(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"outside the Zone", "about to end", "switched off", "with Focus"}) {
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
                TestSwitch.ZONE_SPECIALS.flip(one.fight.player);
            } else {
                one.withFocus = what.equals("with Focus");
            }
            one.hasRun().presses(12, () -> { });
            if (what.equals("switched off")) {
                TestSwitch.ZONE_SPECIALS.flip(one.fight.player);
            }
            one.ends(what, one.glidesAt == ZoneRun.NEVER && (one.slides || one.vanishes), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Both keys at once are the strengthened special too, although the Focus is there only a moment later: the glide does not begin meanwhile. */
    @GameTest(template = "empty")
    public static void pressedTogetherWithTheFocusItIsTheStrengthenedOne(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        TestPlayers.letTheEnergyKeyGo(one.fight.player);
        one.withFocus = true;
        int[] tick = {0};
        int[] begins = {ZoneRun.NEVER};
        try {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
            one.hasRun().presses(12, () -> {
                tick[0]++;
                begins[0] = begins[0] == ZoneRun.NEVER && (one.slides || one.vanishes) ? tick[0] : begins[0];
            });
        } finally {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        }
        one.ends("both keys at once, begins at " + begins[0], one.glidesAt == ZoneRun.NEVER && begins[0] >= 4, wrong);
        FormFight.done(helper, wrong);
    }

    /** The Zone gives nothing for a stance that is broken off, and with the switch off the time runs in every stance. */
    @GameTest(template = "empty")
    public static void aStanceThatIsBrokenOffCostsItsTime(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int brokenAfter = 20;
        Try broken = new Try(helper).isInTheZone().hasRun();
        int[] tick = {0};
        broken.presses(brokenAfter + 2, () -> {
            if (++tick[0] == brokenAfter) {
                broken.fight.patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
            }
        });
        broken.ends("broken off after " + brokenAfter + " ticks", broken.glidesAt != ZoneRun.NEVER && broken.burstsAt == ZoneRun.NEVER
            && Math.abs(broken.zoneAtThePress - broken.zoneAtTheEnd - brokenAfter) <= 3, wrong);

        Try runsOn = new Try(helper).isInTheZone().hasRun();
        TestSwitch.ZONE_WAITS.flip(runsOn.fight.player);
        runsOn.presses(WIND_UP + 4, () -> { });
        TestSwitch.ZONE_WAITS.flip(runsOn.fight.player);
        runsOn.ends("with the time running", runsOn.burstsAt != ZoneRun.NEVER && Math.abs(runsOn.zoneAtThePress - runsOn.zoneAtTheBurst - runsOn.burstsAt) <= 2, wrong);
        FormFight.done(helper, wrong);
    }

    /** In the glide the body follows the look, but only so fast, and the way bends with it. */
    @GameTest(template = "empty")
    public static void inTheGlideHeTurnsNoFasterThanSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        float look = 30.0F;
        double limit = SorceryConfig.STRENGTHENED.glideTurnsDegrees.get();
        for (boolean steers : new boolean[] {true, false}) {
            Try one = new Try(helper).isInTheZone().hasRun();
            one.presses(WIND_UP + 26, () -> {
                if (steers && one.burstsAt != ZoneRun.NEVER) {
                    one.fight.player.setYRot(look);
                }
            });
            double aside = Math.abs(one.fight.player.getX() - SpecialMoveGameTests.RUNWAY.x);
            double ahead = one.fight.player.getZ() - SpecialMoveGameTests.RUNWAY.z;
            one.ends(steers ? "he looks aside" : "he looks ahead", one.strikesAt != ZoneRun.NEVER && ahead > 7.0 && one.sharpestTurn <= limit + 0.01
                && (steers ? Math.abs(one.turned - look) < 1.0F && aside > 1.5 : aside < 0.2), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The glide goes as far as it is set, and lasts as long. */
    @GameTest(template = "empty")
    public static void heGlidesAsFarAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.STRENGTHENED.glideBlocks.get();
        double[] went = new double[2];
        int[] strikes = new int[2];
        double[] set = {8.0, 14.0};
        try {
            for (int which = 0; which < set.length; which++) {
                SorceryConfig.STRENGTHENED.glideBlocks.set(set[which]);
                Try one = new Try(helper).isInTheZone().hasRun();
                one.presses(WIND_UP + 26, () -> { });
                went[which] = one.fight.player.getZ() - SpecialMoveGameTests.RUNWAY.z;
                strikes[which] = one.strikesAt;
                one.ends("set to " + set[which], one.strikesAt != ZoneRun.NEVER, wrong);
            }
        } finally {
            SorceryConfig.STRENGTHENED.glideBlocks.set(usual);
        }
        if (Math.abs(went[1] - went[0] - (set[1] - set[0])) > 1.0 || strikes[0] != strikes[1]) {
            wrong.add("he went " + went[0] + " and " + went[1] + " blocks and struck at tick " + strikes[0] + " and " + strikes[1]);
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
                Try one = new Try(helper).isInTheZone().hasRun();
                one.presses(60, () -> { });
                one.ends("set to " + seconds, one.burstsAt != ZoneRun.NEVER && Math.abs(one.burstsAt - seconds * 20.0) <= 2.0, wrong);
            }
        } finally {
            SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_GLIDE).set(usual);
        }
        FormFight.done(helper, wrong);
    }
}
