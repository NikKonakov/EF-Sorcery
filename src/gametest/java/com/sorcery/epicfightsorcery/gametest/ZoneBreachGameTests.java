package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.ZoneBreachRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * GameTests of the Base style's special out of a run in the Zone ({@code combat/special/ZoneBreach}): what his forearms stop and when, that the fist meets the first one
 * on the line, and that he runs as far as set. Everything begins with a press of the special key at the end of a run.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneBreachGameTests {
    private ZoneBreachGameTests() {}

    /** Ticks from the press until he runs, and from then on until he opens his guard with nobody in the way. */
    private static final int WIND_UP = 13;
    private static final int RUN = 18;
    /** So long after the run all of it is over, the hold of a Black Flash too. */
    private static final int THE_REST = 50;
    private static final int ALL = WIND_UP + RUN + THE_REST;

    /** One press, and what came of it. */
    private static final class Try extends ZoneRun {
        private int standsAt = NEVER;
        private int runsAt = NEVER;
        private int strikesAt = NEVER;
        private boolean kicks;
        private int zoneAtTheRun;
        private double ranTo;
        private float turned;

        private Try(GameTestHelper helper) {
            super(helper, "sorcery_test_zone_breach", FightingStyle.DIVERGENT, List.of(SorcerySpecials.ZONE_BREACH, SorcerySpecials.ZONE_BREACH_BLOW));
        }

        private Try isInTheZone() {
            inTheZone();
            return this;
        }

        @Override
        void sees(int tick) {
            standsAt = plays(fight.patch, SorcerySpecials.ZONE_BREACH) && standsAt == NEVER ? tick : standsAt;
            if (isIn(SorcerySpecials.ZONE_BREACH) && time() >= ZoneBreachRules.SETS_OUT && runsAt == NEVER) {
                runsAt = tick;
                zoneAtTheRun = zone();
            }
            if (strikesAt == NEVER) {
                turned = Math.max(turned, Math.abs(fight.patch.getYRot()));
                if (plays(fight.patch, SorcerySpecials.ZONE_BREACH_BLOW)) {
                    strikesAt = tick;
                    ranTo = fight.player.getZ() - RUNWAY.z;
                }
            }
            // By the move and not by its clip: near an enemy it has another one.
            kicks |= SpecialMoves.moveRunning(fight.player).filter(SpecialMove.FLYING_KICK::equals).isPresent()
                && !plays(fight.patch, SorcerySpecials.ZONE_BREACH) && !plays(fight.patch, SorcerySpecials.ZONE_BREACH_BLOW);
        }

        private boolean came() {
            return standsAt != NEVER && !kicks && Math.abs(runsAt - WIND_UP) <= 2 && strikesAt > runsAt;
        }

        private boolean hasHit(int which) {
            return !fight.losses.get(which).isEmpty();
        }

        private void ends(String what, boolean right, List<String> wrong) {
            ends(what, String.format(Locale.ROOT, "stands at tick %d, runs at %d, strikes at %d at %.2f blocks, kicks %s; Zone %d at the run; turned %.1f",
                standsAt, runsAt, strikesAt, ranTo, kicks, zoneAtTheRun, turned), right, wrong);
        }
    }

    /** The whole move, near and far: the first one on the line gets the next Black Flash, and whoever stands behind him or beside the way gets nothing. */
    @GameTest(template = "empty")
    public static void theFirstOneOnTheLineGetsTheFist(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {5.5, 7.0, 9.0}) {
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, ahead, 0.0);
            one.fight.with(EntityType.HUSK, 3.0, 2.2);
            float focus = one.fight.focus();
            one.runs();
            one.presses(ALL, () -> { });
            one.ends("an enemy " + ahead + " blocks ahead", one.came() && one.ranTo < ahead - 1.0 && one.hasHit(0) && one.fight.fell.getFirst() && !one.hasHit(1)
                && one.zoneAtThePress - one.zoneAtTheRun <= 1 && one.flashes == 2 && one.zoneAtTheEnd > one.zoneAtThePress && one.fight.focus() >= focus, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Somebody who is there already when the stance is over gets the fist at once. */
    @GameTest(template = "empty")
    public static void aNearOneGetsTheFistRightOutOfTheStance(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {2.0, 4.0}) {
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, ahead, 0.0);
            one.runs();
            one.presses(ALL, () -> { });
            one.ends("an enemy " + ahead + " blocks ahead", !one.kicks && Math.abs(one.strikesAt - WIND_UP) <= 3 && one.hasHit(0) && one.flashes == 2, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** His own wolf on the line stops him as anybody does, and the fist leaves it alone. */
    @GameTest(template = "empty")
    public static void hisOwnWolfStopsHimAndIsNotStruck(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean his : new boolean[] {false, true}) {
            Try one = new Try(helper).isInTheZone();
            Wolf wolf = (Wolf) one.fight.with(EntityType.WOLF, 7.0, 0.0);
            if (his) {
                wolf.setOwnerUUID(one.fight.player.getUUID());
            }
            one.runs();
            one.presses(ALL, () -> { });
            one.ends(his ? "his own wolf" : "a wild wolf", one.came() && one.ranTo < 6.0 && one.hasHit(0) != his, wrong);
        }
        FormFight.done(helper, wrong);
    }

    private static DamageSource shotFrom(GameTestHelper helper, Mob shooter, boolean front) {
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        arrow.setPos(shooter.position().add(0.0, 1.2, 0.0));
        arrow.setDeltaMovement(new Vec3(0.0, 0.0, front ? -1.5 : 1.5));
        return shooter.damageSources().arrow(arrow, shooter);
    }

    /** His forearms stop blows and shots from the front, and only while he runs. From behind he is hurt, and goes on. */
    @GameTest(template = "empty")
    public static void theForearmsStopWhatComesFromTheFrontWhileHeRuns(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Map<String, Integer> moments = new LinkedHashMap<>();
        moments.put("in the stance", 7);
        moments.put("in the run", WIND_UP + 8);
        moments.put("with the guard open", null);
        for (Map.Entry<String, Integer> moment : moments.entrySet()) {
            Try one = new Try(helper).isInTheZone();
            Mob ahead = one.fight.with(EntityType.HUSK, 12.0, 0.0);
            Mob behind = one.fight.with(EntityType.HUSK, -4.0, 0.0);
            one.runs();
            int[] tick = {0};
            List<Boolean> hurt = new ArrayList<>();
            one.presses(ALL, () -> {
                tick[0]++;
                boolean now = moment.getValue() == null ? one.strikesAt != ZoneRun.NEVER && tick[0] == one.strikesAt + 2 : tick[0] == moment.getValue();
                if (now) {
                    for (DamageSource source : List.of(ahead.damageSources().mobAttack(ahead), shotFrom(helper, ahead, true), behind.damageSources().mobAttack(behind),
                        shotFrom(helper, behind, false))) {
                        one.fight.player.invulnerableTime = 0;
                        hurt.add(one.fight.patch.tryHurt(source, 1.0F).resultType.dealtDamage());
                    }
                }
            });
            boolean covered = moment.getKey().equals("in the run");
            one.ends(moment.getKey() + ": hurt by a blow and a shot from the front, then from behind: " + hurt, one.came() && hurt.equals(List.of(!covered, !covered, true, true)), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With nobody there he runs as far as set, straight on wherever he looks, and strikes the air. */
    @GameTest(template = "empty")
    public static void heRunsStraightOnAndAsFarAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.STRENGTHENED.zoneBreachBlocks.get();
        double[] set = {5.0, 9.0};
        double[] went = new double[2];
        try {
            for (int which = 0; which < set.length; which++) {
                SorceryConfig.STRENGTHENED.zoneBreachBlocks.set(set[which]);
                Try one = new Try(helper).isInTheZone();
                one.runs();
                one.presses(ALL, () -> {
                    if (one.runsAt != ZoneRun.NEVER) {
                        one.fight.player.setYRot(60.0F);
                    }
                });
                went[which] = one.ranTo;
                one.ends("set to " + set[which], one.came() && Math.abs(one.strikesAt - one.runsAt - RUN) <= 2 && one.turned < 1.0F && one.flashes == 1, wrong);
            }
        } finally {
            SorceryConfig.STRENGTHENED.zoneBreachBlocks.set(usual);
        }
        if (Math.abs(went[1] - went[0] - (set[1] - set[0])) > 0.8) {
            wrong.add("he ran to " + went[0] + " and " + went[1]);
        }
        FormFight.done(helper, wrong);
    }

    /** With Focus, outside the Zone, when it is about to end, and with the switch off, the key gives what it gave before. */
    @GameTest(template = "empty")
    public static void everywhereElseTheKeyGivesTheFlyingKick(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"outside the Zone", "about to end", "switched off", "with Focus"}) {
            Try one = new Try(helper);
            if (!what.equals("outside the Zone")) {
                one.inTheZone();
            }
            one.fight.with(EntityType.HUSK, 4.0, 0.0);
            if (what.equals("about to end")) {
                while (one.zone() > 10) {
                    Zone.tick(one.fight.player);
                }
            } else if (what.equals("switched off")) {
                TestSwitch.ZONE_SPECIALS.flip(one.fight.player);
            } else {
                one.withFocus = what.equals("with Focus");
            }
            one.runs();
            one.presses(12, () -> { });
            if (what.equals("switched off")) {
                TestSwitch.ZONE_SPECIALS.flip(one.fight.player);
            }
            one.ends(what, one.standsAt == ZoneRun.NEVER && one.kicks, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The stance is as long as it is set. */
    @GameTest(template = "empty")
    public static void theStanceIsAsLongAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_BREACH).get();
        try {
            for (double seconds : new double[] {1.0, 2.0}) {
                SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_BREACH).set(seconds);
                Try one = new Try(helper).isInTheZone();
                one.runs();
                one.presses(60, () -> { });
                one.ends("set to " + seconds, one.runsAt != ZoneRun.NEVER && Math.abs(one.runsAt - seconds * 20.0) <= 2.0, wrong);
            }
        } finally {
            SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_BREACH).set(usual);
        }
        FormFight.done(helper, wrong);
    }
}
