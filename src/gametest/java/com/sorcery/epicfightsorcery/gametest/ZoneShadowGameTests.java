package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.Vanishing;
import com.sorcery.epicfightsorcery.combat.special.ZoneShadow;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of the Trickster's special out of a run in the Zone ({@code combat/special/ZoneShadow}): when the key gives it, whom he picks, that nobody else is met, what stops
 * him, and that its blow is a Black Flash. Everything begins with a press of the special key at the end of a run.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneShadowGameTests {
    private ZoneShadowGameTests() {}

    /** Ticks from the press until he is gone, and from then on until he is there again. */
    private static final int WIND_UP = 50;
    private static final int GONE = 10;
    /** So long after the wind-up all of it is over, the hold of a Black Flash too. */
    private static final int THE_REST = 50;

    /** One press, and what came of it. */
    private static final class Try extends ZoneRun {
        private int standsAt = NEVER;
        private int goneAt = NEVER;
        private int thereAgainAt = NEVER;
        private boolean leaps;
        private int images;
        private boolean wasUnseen;
        private LivingEntity picked;
        private boolean hurtWhileGone;

        private Try(GameTestHelper helper) {
            super(helper, "sorcery_test_zone_shadow", FightingStyle.FOLDING, List.of(SorcerySpecials.ZONE_SHADOW, SorcerySpecials.ZONE_SHADOW_GONE, SorcerySpecials.ZONE_SHADOW_BLOW));
        }

        private Try isInTheZone() {
            inTheZone();
            return this;
        }

        @Override
        void sees(int tick) {
            standsAt = plays(fight.patch, SorcerySpecials.ZONE_SHADOW) && standsAt == NEVER ? tick : standsAt;
            boolean gone = plays(fight.patch, SorcerySpecials.ZONE_SHADOW_GONE);
            goneAt = gone && goneAt == NEVER ? tick : goneAt;
            thereAgainAt = plays(fight.patch, SorcerySpecials.ZONE_SHADOW_BLOW) && thereAgainAt == NEVER ? tick : thereAgainAt;
            leaps |= plays(fight.patch, SorcerySpecials.CHASE_RUN) || plays(fight.patch, SorcerySpecials.CHASE_RUN_OVER)
                || SpecialMoves.moveRunning(fight.player).filter(SpecialMove.CHASE_FORWARD::equals).isPresent();
            boolean unseen = gone && Vanishing.isGone(fight.patch);
            images += wasUnseen && gone && !unseen ? 1 : 0;
            wasUnseen = unseen;
            picked = picked == null ? ZoneShadow.picked(fight.patch) : picked;
            if (gone) {
                hurtWhileGone |= fight.patch.tryHurt(fight.player.damageSources().generic(), 1.0F).resultType.dealtDamage();
            }
        }

        private boolean cameAsItShould() {
            return standsAt != NEVER && !leaps && Math.abs(goneAt - WIND_UP) <= 3 && Math.abs(thereAgainAt - goneAt - GONE) <= 1;
        }

        private boolean hasHit(int which) {
            return !fight.losses.get(which).isEmpty();
        }

        private void ends(String what, boolean right, List<String> wrong) {
            ends(what, String.format(Locale.ROOT, "stands at tick %d, gone at %d, there again at %d, leaps %s; picked %s; seen %d times on the way, hurt there %s", standsAt, goneAt,
                thereAgainAt, leaps, picked == null ? "nobody" : picked.position().subtract(RUNWAY), images, hurtWhileGone), right, wrong);
        }
    }

    private static void blocks(GameTestHelper helper, int ahead, int until, int from, int high, Block block) {
        BlockPos start = BlockPos.containing(RUNWAY);
        BlockPos.betweenClosed(start.offset(-4, from, ahead), start.offset(4, high, until)).forEach(at -> helper.getLevel().setBlockAndUpdate(at, block.defaultBlockState()));
    }

    /** The whole move, near and far: the Zone's clock stands in the stance, he goes past whoever stands beside the way, and the blow is the next Black Flash. */
    @GameTest(template = "empty")
    public static void heGoesToTheOneHeHasPickedAndNobodyElseIsMet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {5.0, 9.0, 14.0}) {
            Try one = new Try(helper).isInTheZone();
            Mob far = one.fight.with(EntityType.HUSK, ahead, 0.0);
            one.fight.with(EntityType.HUSK, 4.0, 1.7);
            one.runs();
            one.presses(WIND_UP + GONE + THE_REST, () -> { });
            one.ends("an enemy " + ahead + " blocks ahead", one.cameAsItShould() && one.picked == far && one.hasHit(0) && !one.hasHit(1) && one.fight.fell.getFirst()
                && one.flashes == 2 && one.zoneAtTheEnd > one.zoneAtThePress && one.images == 3 && !one.hurtWhileGone, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The one he looks at comes before one who is nearer; with nobody at the crosshair it is the nearest in front of him, and with nobody in front he leaps. */
    @GameTest(template = "empty")
    public static void hePicksWhomHeLooksAt(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"looks at the far one", "looks at nobody", "only one behind him", "too far"}) {
            Try one = new Try(helper).isInTheZone();
            Mob right = switch (what) {
                case "looks at the far one" -> {
                    Mob far = one.fight.with(EntityType.HUSK, 11.0, 0.0);
                    one.fight.with(EntityType.HUSK, 6.0, 3.0);
                    yield far;
                }
                case "looks at nobody" -> {
                    one.fight.with(EntityType.HUSK, 10.0, 4.0);
                    yield one.fight.with(EntityType.HUSK, 6.0, -3.0);
                }
                case "only one behind him" -> {
                    one.fight.with(EntityType.HUSK, -3.0, 0.0);
                    yield null;
                }
                default -> {
                    one.fight.with(EntityType.HUSK, SorceryConfig.STRENGTHENED.zoneShadowBlocks.get() + 2.0, 0.0);
                    yield null;
                }
            };
            one.runs();
            one.presses(12, () -> { });
            one.ends(what, one.picked == right && (right == null ? one.leaps && one.standsAt == ZoneRun.NEVER : one.standsAt != ZoneRun.NEVER && !one.leaps), wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** He can rely on it: also when the next Black Flash is not ready, and then it is an ordinary blow. It takes no Focus. */
    @GameTest(template = "empty")
    public static void withoutABlackFlashThatIsReadyItIsAnOrdinaryBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.HUSK, 8.0, 0.0);
        one.fillsTheZone();
        int before = Zone.flashes(one.fight.player);
        float focus = one.fight.focus();
        one.runs();
        one.presses(WIND_UP + GONE + THE_REST, () -> { });
        one.ends("a full Zone, " + before + " flashes before", one.cameAsItShould() && one.hasHit(0) && one.flashes == before && one.fight.focus() >= focus, wrong);
        FormFight.done(helper, wrong);
    }

    /** Which of the two he gets is known from the press on: a tap of the energy key after the special key changes nothing any more. */
    @GameTest(template = "empty")
    public static void aTapOfTheEnergyKeyInItChangesNothing(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int[] tap : new int[][] {{2, 0}, {12, 0}, {2, 1}, {12, 1}}) {
            int late = tap[0];
            boolean isFull = tap[1] == 1;
            Try one = new Try(helper).isInTheZone();
            one.fight.with(EntityType.HUSK, 12.0, 0.0);
            if (isFull) {
                one.fillsTheZone();
            }
            int before = Zone.flashes(one.fight.player);
            float focus = one.fight.focus();
            one.focusAt = late;
            one.runs();
            one.presses(WIND_UP + GONE + THE_REST, () -> { });
            one.ends("a tap " + late + " ticks after the special, the Zone full " + isFull, one.cameAsItShould() && one.hasHit(0)
                && one.flashes == (isFull ? before : 2)
                && one.fight.focus() >= focus, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Outside the Zone, when it is about to end, with Focus and with the switch off he leaps as before. */
    @GameTest(template = "empty")
    public static void everywhereElseHeLeaps(GameTestHelper helper) {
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
            one.runs();
            one.presses(12, () -> { });
            if (what.equals("switched off")) {
                TestSwitch.ZONE_SPECIALS.flip(one.fight.player);
            }
            one.ends(what, one.standsAt == ZoneRun.NEVER && one.leaps, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** Pressed in the last bit of a jump on the run. */
    @GameTest(template = "empty")
    public static void outOfTheEndOfAJumpItComesToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        one.fight.with(EntityType.HUSK, 9.0, 0.0);
        one.outOfAHop = true;
        one.runs();
        one.presses(12, () -> { });
        one.ends("out of a jump", one.standsAt != ZoneRun.NEVER && !one.leaps, wrong);
        FormFight.done(helper, wrong);
    }

    /** It is a whole move: when it kills and the energy key is down from the stance on, no leap at somebody else follows by itself. */
    @GameTest(template = "empty")
    public static void noLeapFollowsByItself(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Try one = new Try(helper).isInTheZone();
        LeapsGoOn.switchForTest(one.fight.player, true);
        one.fight.with(EntityType.HUSK, 8.0, 0.0).setHealth(1.0F);
        one.fight.with(EntityType.HUSK, 11.0, 0.5);
        int[] tick = {0};
        one.runs();
        // Long enough for a leap: it could follow only once he is free again.
        one.presses(WIND_UP + GONE + THE_REST + 20, () -> {
            if (++tick[0] == WIND_UP - 5) {
                FocusCharge.setKeyHeld(one.fight.player, true);
            }
        });
        LeapsGoOn.switchForTest(one.fight.player, false);
        one.ends("it kills", one.cameAsItShould() && one.hasHit(0) && !one.hasHit(1), wrong);
        FormFight.done(helper, wrong);
    }

    /** Whoever walks away or stands a block higher is reached; a wall in between stops him, and he strikes at the air. */
    @GameTest(template = "empty")
    public static void heFollowsWhoeverWalksButNoWallLetsHimThrough(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (String what : new String[] {"walks away", "a block higher", "behind a wall"}) {
            Try one = new Try(helper).isInTheZone();
            Mob enemy = one.fight.with(EntityType.HUSK, 10.0, 0.0);
            if (what.equals("a block higher")) {
                blocks(helper, 7, 14, 0, 0, Blocks.STONE);
                enemy.setPos(enemy.position().add(0.0, 1.0, 0.0));
            }
            one.runs();
            int[] tick = {0};
            one.presses(WIND_UP + GONE + THE_REST, () -> {
                tick[0]++;
                if (what.equals("walks away") && one.goneAt != ZoneRun.NEVER && one.thereAgainAt == ZoneRun.NEVER) {
                    enemy.setPos(enemy.position().add(0.1, 0.0, 0.2));
                } else if (what.equals("behind a wall") && tick[0] == WIND_UP / 2) {
                    blocks(helper, 6, 6, 0, 3, Blocks.STONE);
                }
            });
            boolean stopped = one.fight.player.getZ() - RUNWAY.z < 6.0 && one.flashes == 1 && !one.hasHit(0);
            one.ends(what, one.cameAsItShould() && (what.equals("behind a wall") ? stopped : one.hasHit(0) && one.flashes == 2), wrong);
            blocks(helper, 5, 14, 0, 3, Blocks.AIR);
        }
        FormFight.done(helper, wrong);
    }

    /** When the picked one dies in the stance the next one is picked, and with nobody left he stands up, and it has cost him nothing. */
    @GameTest(template = "empty")
    public static void whenThePickedOneDiesHeTakesTheNext(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean another : new boolean[] {true, false}) {
            Try one = new Try(helper).isInTheZone();
            Mob first = one.fight.with(EntityType.HUSK, 7.0, 0.0);
            if (another) {
                one.fight.with(EntityType.HUSK, 9.0, 2.0);
            }
            one.runs();
            float focus = one.fight.focus();
            int[] tick = {0};
            one.presses(WIND_UP + GONE + THE_REST, () -> {
                if (++tick[0] == 25) {
                    first.discard();
                }
            });
            boolean right = another ? one.cameAsItShould() && one.hasHit(1) && one.flashes == 2
                : one.standsAt != ZoneRun.NEVER && one.goneAt == ZoneRun.NEVER && one.flashes == 1 && one.fight.focus() >= focus - 0.001F;
            one.ends(another ? "another one is there" : "nobody is left", right, wrong);
        }
        FormFight.done(helper, wrong);
    }

    /** The Zone gives nothing for a stance that is broken off. */
    @GameTest(template = "empty")
    public static void inTheStanceABlowBreaksHimOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int brokenAfter = 30;
        Try broken = new Try(helper).isInTheZone();
        broken.fight.with(EntityType.HUSK, 9.0, 0.0);
        broken.runs();
        int[] tick = {0};
        broken.presses(brokenAfter + 2, () -> {
            if (++tick[0] == brokenAfter) {
                broken.fight.patch.playAnimationInstantly(Animations.BIPED_HIT_LONG);
            }
        });
        broken.ends("broken off after " + brokenAfter + " ticks", broken.standsAt != ZoneRun.NEVER && broken.goneAt == ZoneRun.NEVER
            && Math.abs(broken.zoneAtThePress - broken.zoneAtTheEnd - brokenAfter) <= 3, wrong);
        FormFight.done(helper, wrong);
    }

    /** The stance is as long as it is set. */
    @GameTest(template = "empty")
    public static void theStanceIsAsLongAsSet(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_SHADOW).get();
        try {
            for (double seconds : new double[] {1.5, 3.5}) {
                SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_SHADOW).set(seconds);
                Try one = new Try(helper).isInTheZone();
                one.fight.with(EntityType.HUSK, 9.0, 0.0);
                one.runs();
                one.presses(80, () -> { });
                one.ends("set to " + seconds, one.goneAt != ZoneRun.NEVER && Math.abs(one.goneAt - seconds * 20.0) <= 3.0, wrong);
            }
        } finally {
            SorceryConfig.SPECIAL.windUp(SpecialPhases.ZONE_SHADOW).set(usual);
        }
        FormFight.done(helper, wrong);
    }
}
