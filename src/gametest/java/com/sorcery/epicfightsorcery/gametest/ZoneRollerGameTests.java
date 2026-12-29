package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.ZoneRollerRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of the Powerhouse's special out of a run in the Zone ({@code combat/special/ZoneRoller}): that he pushes everybody he meets ahead of him and throws them apart,
 * who and what stops him, whom he leaves alone, and that he runs straight on. Everything begins with a press of the special key at the end of a run.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneRollerGameTests {
    private ZoneRollerGameTests() {}

    /** Ticks from the press until he runs, and from then on until his foot stops him. */
    private static final int WIND_UP = 15;
    private static final int RUN = 23;
    /** So long after the run all of it is over, the hold of a Black Flash too. */
    private static final int THE_REST = 60;
    private static final int ALL = WIND_UP + RUN + THE_REST;

    /** One press, and what came of it. */
    private static final class Try extends ZoneRun {
        private int standsAt = NEVER;
        private int runsAt = NEVER;
        private int strikesAt = NEVER;
        private boolean kicks;
        private int zoneAtTheRun;
        private boolean hurtOnTheWay;
        /** Blocks from the start of the runway, when the fists begin. */
        private final List<Double> pushedTo = new ArrayList<>();
        private double ranTo;
        private float turned;
        /** Whom the blow has thrown beside the one the Black Flash met: their trails. */
        private final Set<Integer> moreTrails = new HashSet<>();
        /** Every trail behind somebody who flies, of a Black Flash or of a special: whose it is. */
        private final List<Integer> trails = new ArrayList<>();
        private SpecialFxPayload seen = SpecialFx.lastSent();

        private Try(GameTestHelper helper) {
            super(helper, "sorcery_test_zone_roller", FightingStyle.BRACED, List.of(SorcerySpecials.ZONE_ROLLER, SorcerySpecials.ZONE_ROLLER_BLOW));
        }

        private Try isInTheZone() {
            inTheZone();
            return this;
        }

        @Override
        void sees(int tick) {
            for (SpecialFxPayload sent : SpecialFx.sentSince(seen)) {
                if (sent.moment() == FxMoment.FLASH_THROWS || sent.moment() == FxMoment.IS_THROWN) {
                    trails.addAll(sent.targets());
                }
                if (strikesAt != NEVER && sent.moment() == FxMoment.FLASH_THROWS && sent.blow() == 1) {
                    moreTrails.addAll(sent.targets());
                }
            }
            seen = SpecialFx.lastSent();
            standsAt = plays(fight.patch, SorcerySpecials.ZONE_ROLLER) && standsAt == NEVER ? tick : standsAt;
            if (isIn(SorcerySpecials.ZONE_ROLLER) && time() >= ZoneRollerRules.SETS_OUT && runsAt == NEVER) {
                runsAt = tick;
                zoneAtTheRun = zone();
            }
            if (strikesAt == NEVER) {
                hurtOnTheWay |= fight.losses.stream().anyMatch(lost -> !lost.isEmpty());
                turned = Math.max(turned, Math.abs(fight.patch.getYRot()));
                if (plays(fight.patch, SorcerySpecials.ZONE_ROLLER_BLOW)) {
                    strikesAt = tick;
                    ranTo = fight.player.getZ() - RUNWAY.z;
                    fight.mobs.forEach(mob -> pushedTo.add(mob.getZ() - RUNWAY.z));
                }
            }
            // By the move and not by its clip: near an enemy it has another one.
            kicks |= SpecialMoves.moveRunning(fight.player).filter(SpecialMove.DROPKICK::equals).isPresent()
                && !plays(fight.patch, SorcerySpecials.ZONE_ROLLER) && !plays(fight.patch, SorcerySpecials.ZONE_ROLLER_BLOW);
        }

        private boolean came() {
            return standsAt != NEVER && !kicks && Math.abs(runsAt - WIND_UP) <= 2 && strikesAt > runsAt && !hurtOnTheWay;
        }

        private boolean ranToTheEnd() {
            return came() && Math.abs(strikesAt - runsAt - RUN) <= 2;
        }

        /** Nobody flies without a trail, and nobody with two of them over each other. */
        private boolean everybodyLeavesOneTrail() {
            return trails.stream().sorted().toList().equals(fight.mobs.stream().map(Mob::getId).sorted().toList());
        }

        private boolean hasHit(int which) {
            return !fight.losses.get(which).isEmpty();
        }

        private void ends(String what, boolean right, List<String> wrong) {
            ends(what, String.format(Locale.ROOT, "stands at tick %d, runs at %d, strikes at %d at %.2f blocks, kicks %s; Zone %d at the run; hurts on the way %s; pushed to %s; turned %.1f; more trails %s, all trails %s",
                standsAt, runsAt, strikesAt, ranTo, kicks, zoneAtTheRun, hurtOnTheWay, pushedTo, turned, moreTrails, trails), right, wrong);
        }
    }

    private static void wall(GameTestHelper helper, int ahead, Block block) {
        BlockPos start = BlockPos.containing(RUNWAY);
        BlockPos.betweenClosed(start.offset(-4, 0, ahead), start.offset(4, 3, ahead)).forEach(at -> helper.getLevel().setBlockAndUpdate(at, block.defaultBlockState()));
    }

    /**
     * The whole move into one and into three: nobody is hurt on the way, all of them are ahead of him at its end, and one blow throws them. Whoever flies
     * beside the one the Black Flash has met leaves a trail too, and a single enemy only the one trail of {@code BlackFlash}. Nobody leaves two.
     */
    @GameTest(template = "empty")
    public static void everybodyHeMeetsGoesAlongAndIsThrown(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double[] ahead : new double[][] {{1.6}, {3.0}, {5.5}, {1.8, 4.5, 6.0}}) {
            Try one = new Try(helper).isInTheZone();
            for (int which = 0; which < ahead.length; which++) {
                one.fight.with(EntityType.HUSK, ahead[which], 0.35 * (which % 2 == 0 ? which : -which));
            }
            float focus = one.fight.focus();
            one.runs();
            one.presses(ALL, () -> { });
            boolean all = true;
            for (int which = 0; which < ahead.length; which++) {
                all &= one.hasHit(which) && one.fight.fell.get(which) && !one.pushedTo.isEmpty() && one.pushedTo.get(which) > one.ranTo + 0.6;
            }
            one.ends(ahead.length + " of them, the first " + ahead[0] + " blocks ahead", one.ranToTheEnd() && all && one.zoneAtThePress - one.zoneAtTheRun <= 1
                && one.flashes == 2 && one.zoneAtTheEnd > one.zoneAtThePress && one.fight.focus() >= focus && one.moreTrails.isEmpty() == (ahead.length == 1)
                && one.everybodyLeavesOneTrail(), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** A golem beside the one the Black Flash meets is too heavy to be thrown by it: he gets the lines of every other special, and not its black trail. */
    @GameTest(template = "empty")
    public static void whoeverIsTooHeavyLeavesTheUsualTrail(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.HUSK, 3.0, 0.0);
        Mob golem = one.fight.with(EntityType.IRON_GOLEM, 6.0, 0.0);
        one.runs();
        one.presses(ALL, () -> { });
        one.ends("a husk before a golem", one.came() && one.hasHit(0) && one.hasHit(1) && one.flashes == 2
            && !one.moreTrails.contains(golem.getId()) && one.everybodyLeavesOneTrail(), wrong);
        FormFight.done(helper, wrong);
    }

    /** A golem, a raised shield and a wall: there the fists come at once, and a shield stops them. */
    @GameTest(template = "empty")
    public static void whoeverIsNotToBePushedStopsHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"a golem", "a shield", "a wall"}) {
            Try one = new Try(helper).isInTheZone();
            double ahead = 4.5;
            switch (what) {
                case "a golem" -> one.fight.with(EntityType.IRON_GOLEM, ahead, 0.0);
                case "a shield" -> DropkickChaseGameTests.raisesAShield(helper, one.fight.with(EntityType.HUSK, ahead, 0.0), ahead);
                default -> wall(helper, 5, Blocks.STONE);
            }
            one.runs();
            one.presses(ALL, () -> { });
            boolean struck = what.equals("a golem") ? one.hasHit(0) : one.fight.mobs.isEmpty() || !one.hasHit(0);
            boolean early = one.came() && one.strikesAt - one.runsAt <= RUN - 4 && one.ranTo < ahead;
            wall(helper, 5, Blocks.AIR);
            one.ends(what, early && struck, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Somebody whom he pushes against a wall is struck there, and is not left between the two. */
    @GameTest(template = "empty")
    public static void whoeverHePushesAgainstAWallIsStruckThere(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (EntityType<? extends Mob> type : List.of(EntityType.HUSK, EntityType.SPIDER)) {
            Try one = new Try(helper).isInTheZone();
            wall(helper, 6, Blocks.STONE);
            one.fight.with(type, 4.0, 0.0);
            one.runs();
            one.presses(ALL, () -> { });
            wall(helper, 6, Blocks.AIR);
            one.ends(type.toShortString() + " before a wall", one.came() && one.strikesAt - one.runsAt <= RUN - 3 && one.hasHit(0) && one.flashes == 2, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** With nobody else there the fists do not take a villager for an enemy. */
    @GameTest(template = "empty")
    public static void aVillagerAtTheEndIsNotStruck(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.VILLAGER, 2.2 + SorceryConfig.STRENGTHENED.zoneRollerBlocks.get() + 1.0, 0.0);
        one.runs();
        one.presses(ALL, () -> { });
        one.ends("only a villager", one.ranToTheEnd() && !one.hasHit(0) && one.flashes == 1, wrong);
        FormFight.done(helper, wrong);
    }

    /** A villager on the way is passed and not touched, and so is an enemy who stands beside it, still within his reach. */
    @GameTest(template = "empty")
    public static void heLeavesTheOthersAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.HUSK, 6.0, 0.0);
        one.fight.with(EntityType.VILLAGER, 3.5, 0.3);
        one.fight.with(EntityType.HUSK, 3.5, 1.5);
        one.runs();
        one.presses(ALL, () -> { });
        one.ends("a villager and one beside the way", one.ranToTheEnd() && one.hasHit(0) && !one.hasHit(1) && !one.hasHit(2)
            && one.pushedTo.get(1) < 4.0 && one.pushedTo.get(2) < 4.0, wrong);
        FormFight.done(helper, wrong);
    }

    /** His own wolf on the way is passed too and not touched. */
    @GameTest(template = "empty")
    public static void heLeavesHisOwnWolfAlone(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.HUSK, 6.0, 0.0);
        ((Wolf) one.fight.with(EntityType.WOLF, 3.5, 0.3)).setOwnerUUID(one.fight.player.getUUID());
        one.runs();
        one.presses(ALL, () -> { });
        one.ends("his own wolf on the way", one.ranToTheEnd() && one.hasHit(0) && !one.hasHit(1) && one.pushedTo.get(1) < 4.0, wrong);
        FormFight.done(helper, wrong);
    }

    /** With nobody there he runs as far as set, straight on wherever he looks, and strikes the air. */
    @GameTest(template = "empty")
    public static void heRunsStraightOnAndAsFarAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.STRENGTHENED.zoneRollerBlocks.get();
        double[] set = {5.0, 9.0};
        double[] went = new double[2];
        try {
            for (int which = 0; which < set.length; which++) {
                SorceryConfig.STRENGTHENED.zoneRollerBlocks.set(set[which]);
                Try one = new Try(helper).isInTheZone();
                one.runs();
                one.presses(ALL, () -> {
                    if (one.runsAt != ZoneRun.NEVER) {
                        one.fight.player.setYRot(60.0F);
                    }
                });
                went[which] = one.ranTo;
                one.ends("set to " + set[which], one.ranToTheEnd() && one.turned < 1.0F && one.flashes == 1, wrong);
            }
        } finally {
            SorceryConfig.STRENGTHENED.zoneRollerBlocks.set(usual);
        }
        if (Math.abs(went[1] - went[0] - (set[1] - set[0])) > 0.8) {
            wrong.add("he ran to " + went[0] + " and " + went[1]);
        }
        FormFight.done(helper, wrong);
    }

    /** With Focus, outside the Zone, when it is about to end, and with the switch off, the key gives what it gave before. */
    @GameTest(template = "empty")
    public static void everywhereElseTheKeyGivesTheDropkick(GameTestHelper helper) {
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

    /** In the stance a blow breaks him off, and once he runs nothing does. */
    @GameTest(template = "empty")
    public static void onlyInTheStanceABlowBreaksHimOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int at : new int[] {8, WIND_UP + 6}) {
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, 6.0, 0.0);
            // He stands behind the player, so nobody meets him.
            Mob behind = one.fight.with(EntityType.HUSK, -3.0, 0.0);
            one.runs();
            int[] tick = {0};
            boolean[] staggers = {false};
            one.presses(ALL, () -> {
                if (++tick[0] == at) {
                    one.fight.player.invulnerableTime = 0;
                    one.fight.player.hurt(one.fight.player.damageSources().mobAttack(behind), 1.0F);
                    staggers[0] = SpecialMoveGameTests.stunsHim(one.fight.patch);
                    if (staggers[0]) {
                        one.fight.patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
                    }
                }
            });
            one.ends("struck at tick " + at, staggers[0] == at < WIND_UP
                && (at < WIND_UP ? one.runsAt == ZoneRun.NEVER && !one.hasHit(0) : one.ranToTheEnd() && one.hasHit(0)), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The stance is as long as it is set. */
    @GameTest(template = "empty")
    public static void theStanceIsAsLongAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_ROLLER).get();
        try {
            for (double seconds : new double[] {1.0, 2.0}) {
                SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_ROLLER).set(seconds);
                Try one = new Try(helper).isInTheZone();
                one.runs();
                one.presses(60, () -> { });
                one.ends("set to " + seconds, one.runsAt != ZoneRun.NEVER && Math.abs(one.runsAt - seconds * 20.0) <= 2.0, wrong);
            }
        } finally {
            SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_ROLLER).set(usual);
        }
        FormFight.done(helper, wrong);
    }
}
