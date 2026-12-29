package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.HeldStill;
import com.sorcery.epicfightsorcery.combat.rules.HoldRules;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the Brawler's slide and its kick. Whoever was touched gets the kick, and only a block stops
 * it. The player's way and the ticks of the enemy are played here, one after the other, as in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SlideGameTests {

    private SlideGameTests() {
    }

    private static final int NEVER = -1;

    /** One slide at one enemy, tick by tick. */
    private static final class Slide {
        private final ServerPlayer player;
        private final ServerPlayerPatch patch;
        private final Mob enemy;
        private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        private Vec3 stoodAtTheTouch;
        private Vec3 stoodAtTheKick;
        private int touched = NEVER;
        private int kicked = NEVER;
        /** From the player's middle to the enemy's, when the kick began. */
        private double sole;
        /** The same when they were nearest, at any time. */
        private double nearest = Double.POSITIVE_INFINITY;
        /** Ticks between the touch and the kick in which the enemy could have acted. */
        private int free;
        private double back;
        private double up;
        /** The most he went from the place of the touch, and rose, before the kick. */
        private double slippedAway;
        private boolean rolled;
        private final List<String> went = new ArrayList<>();

        private Slide(GameTestHelper helper, EntityType<? extends Mob> type, Vec3 place) {
            this.player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_slide", FightingStyle.STEP_IN);
            this.patch = SpecialMoveGameTests.patchOf(helper, player);
            player.setPos(SpecialMoveGameTests.RUNWAY);
            patch.setModelYRot(0.0F, false);
            patch.preTick();
            this.enemy = SpecialMoveGameTests.put(helper, type, 0.0);
            enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
            enemy.setHealth(400.0F);
            enemy.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
            enemy.setPos(SpecialMoveGameTests.RUNWAY.add(place));
            enemy.setOnGround(true);
        }

        /** @param eachTick hears the number of the tick after the player's part of it */
        private Slide play(Consumer<Integer> eachTick) {
            LivingEntityPatch<?> held = EpicFightCapabilities.getEntityPatch(enemy, LivingEntityPatch.class);
            SpecialMoves.start(patch, SpecialMove.SLIDE);
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && !enemy.isRemoved(); tick++) {
                float health = enemy.getHealth();
                Vec3 before = enemy.position();
                patch.preTick();
                boolean kicks = SpecialMoveGameTests.plays(patch, SorcerySpecials.SLIDE_KICK);
                if ((kicks || SpecialMoveGameTests.runsWith(patch, SorcerySpecials.SLIDE, SpecialPhases.SLIDE))
                        && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                    traveller.go(patch, clip);
                }
                SpecialMoves.tick(patch);
                rolled |= SpecialMoveGameTests.plays(patch, SorcerySpecials.SLIDE_MISS);
                if (enemy.getHealth() < health && touched == NEVER) {
                    touched = tick;
                    stoodAtTheTouch = before;
                    sole = enemy.position().subtract(player.position()).horizontalDistance();
                } else if (enemy.getHealth() < health && kicked == NEVER) {
                    kicked = tick;
                    stoodAtTheKick = before;
                } else if (touched != NEVER && kicked == NEVER) {
                    slippedAway = Math.max(slippedAway, Math.max(before.subtract(stoodAtTheTouch).horizontalDistance(), before.y - stoodAtTheTouch.y));
                }
                eachTick.accept(tick);
                EventHooks.fireEntityTickPre(enemy);
                enemy.tick();
                EventHooks.fireEntityTickPost(enemy);
                if (touched != NEVER) {
                    nearest = Math.min(nearest, enemy.position().subtract(player.position()).horizontalDistance());
                    went.add(String.format(Locale.ROOT, "%.2f/%.2f", player.getZ() - SpecialMoveGameTests.RUNWAY.z,
                        enemy.getZ() - SpecialMoveGameTests.RUNWAY.z));
                }
                if (kicked != NEVER) {
                    back = enemy.position().subtract(stoodAtTheKick).horizontalDistance();
                    up = Math.max(up, enemy.getY() - stoodAtTheKick.y);
                } else if (touched != NEVER && !(held == null ? HeldStill.isHeld(enemy) : held.getEntityState().hurt())) {
                    free++;
                }
            }
            enemy.discard();
            SorceryPlayers.get(player).reset();
            return this;
        }

        private Slide play() {
            return play(tick -> { });
        }

        /** The kick comes 0.38 seconds after the touch, in whole ticks. */
        private boolean isKickedInTime() {
            return touched != NEVER && kicked - touched >= 6 && kicked - touched <= 10;
        }

        @Override
        public String toString() {
            return String.format(Locale.ROOT, "touched in tick %d with %.2f between them, slipped %.2f away, kicked in tick %d, free for %d ticks, "
                + "nearest %.2f, flew %.2f back and %.2f up, %s", touched, sole, slippedAway, kicked, free, nearest, back, up, went);
        }
    }

    /** Near and far, a little to the side, from behind, killed by the kick, and in his own turn: he is held, kicked and thrown. */
    @GameTest(template = "empty")
    public static void whoeverIsTouchedGetsTheKickAndFlies(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        for (double away : new double[] {1.2, 3.0, 6.0, 8.5}) {
            checkTheKick("at " + away + " blocks", new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, away)).play(), wrong);
        }
        checkTheKick("a little to the side", new Slide(helper, EntityType.HUSK, new Vec3(0.7, 0.0, 5.0)).play(), wrong);

        Slide fromBehind = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        fromBehind.enemy.setYRot(0.0F);
        fromBehind.enemy.setYBodyRot(0.0F);
        fromBehind.enemy.setYHeadRot(0.0F);
        checkTheKick("from behind", fromBehind.play(), wrong);

        Slide killed = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        killed.enemy.setHealth(6.0F);
        checkTheKick("killed by the kick", killed.play(), wrong);
        if (!killed.enemy.isDeadOrDying()) {
            wrong.add("the one with little health does not die of the kick: " + killed);
        }

        // Somebody else has held him up to the limit, and now it is his turn.
        Slide hisTurn = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        int most = (int) Math.round(SorceryConfig.DIVERGENT.holdMostInARowSeconds.get() * 20.0);
        int turn = (int) Math.round(SorceryConfig.DIVERGENT.holdTurnSeconds.get() * 20.0);
        long now = helper.getLevel().getGameTime();
        hisTurn.enemy.getData(SorceryAttachments.HOLD_RULES).contact(now - most, new UUID(0L, 1L), most, new HoldRules.Limits(most, turn));
        checkTheKick("in his turn", hisTurn.play(), wrong);

        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void checkTheKick(String what, Slide slide, List<String> wrong) {
        // Whoever it kills flies further (combat/rules/KillingBlow).
        float times = slide.enemy.isDeadOrDying() ? SorceryConfig.STYLE.killingBlowTimes.get().floatValue() : 1.0F;
        boolean flies = slide.back > 4.2 * times && slide.back < Math.min(7.0 * times, KillingBlowRules.MOST + 0.5) && slide.up > 0.2 && slide.up < 0.6;
        // The player flies on behind him and never through him.
        if (!slide.isKickedInTime() || slide.free > 0 || slide.slippedAway > 0.1 || !flies || slide.nearest < 0.45 || slide.rolled) {
            wrong.add(what + ": " + slide);
        }
    }

    /**
     * Seen by the author: a small slime was thrown out of reach by the touch. Epic Fight does not animate slimes, and a small one weighs
     * a twentieth of a zombie. Standing, hopping towards him and hopping away: it stays where the touch has met it, and the kick comes.
     */
    @GameTest(template = "empty")
    public static void aSlimeWaitsForTheKickToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        for (int size : new int[] {1, 2}) {
            for (double away : new double[] {1.5, 4.0, 6.5}) {
                for (double hops : new double[] {0.0, -0.12, 0.12}) {
                    Slide slide = new Slide(helper, EntityType.SLIME, new Vec3(0.0, 0.0, away));
                    ((Slime) slide.enemy).setSize(size, true);
                    slide.enemy.setYRot(hops > 0.0 ? 0.0F : 180.0F);
                    // Its size gives it a speed. Until the touch it does not hop out of his way by its own will, and from then on it would.
                    AttributeInstance speed = slide.enemy.getAttribute(Attributes.MOVEMENT_SPEED);
                    double own = speed.getBaseValue();
                    speed.setBaseValue(0.0);
                    slide.play(tick -> {
                        if (slide.touched != NEVER) {
                            speed.setBaseValue(own);
                        }
                        // Until the touch it is to hop this way.
                        if (slide.touched == NEVER && hops != 0.0 && slide.enemy.onGround() && tick % 3 == 0) {
                            slide.enemy.setDeltaMovement(0.0, 0.42, hops);
                        }
                    });
                    if (!slide.isKickedInTime() || slide.free > 0 || slide.slippedAway > 0.1 || slide.rolled) {
                        wrong.add("size " + size + " at " + away + " blocks, hops " + hops + ": " + slide);
                    }
                    // A middle one that dies leaves small ones behind.
                    helper.getLevel().getEntitiesOfClass(Slime.class, new AABB(BlockPos.containing(SpecialMoveGameTests.RUNWAY)).inflate(60.0)).forEach(Slime::discard);
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A golem is neither stunned nor thrown. He gets both blows all the same, and the player stays in front of him. */
    @GameTest(template = "empty")
    public static void nobodyFliesThroughAGolem(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        for (double away : new double[] {1.5, 5.0, 8.5}) {
            Slide slide = new Slide(helper, EntityType.IRON_GOLEM, new Vec3(0.0, 0.0, away)).play();
            if (!slide.isKickedInTime() || slide.nearest < 0.45) {
                wrong.add("a golem at " + away + " blocks: " + slide);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Somebody right behind the one he touches is neither touched nor kicked. */
    @GameTest(template = "empty")
    public static void onlyTheOneHeTouchedIsKicked(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        Mob other = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.0);
        other.setPos(SpecialMoveGameTests.RUNWAY.add(0.4, 0.0, 5.3));
        float before = other.getHealth();
        slide.play();
        float lost = before - other.getHealth();
        other.discard();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(slide.isKickedInTime() && lost == 0.0F, "the one behind lost " + lost + ", " + slide);
        helper.succeed();
    }

    /** The touch never kills (the author: "the kick, always"): somebody with next to no health gets the kick too, and dies of it. */
    @GameTest(template = "empty")
    public static void theWeakestGetsTheKickToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        for (float health : new float[] {0.4F, 1.0F, 1.2F}) {
            Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
            slide.enemy.setHealth(health);
            boolean[] diedEarly = {false};
            slide.play(tick -> diedEarly[0] |= slide.kicked == NEVER && slide.enemy.isDeadOrDying());
            if (diedEarly[0] || !slide.isKickedInTime() || !slide.enemy.isDeadOrDying()) {
                wrong.add("with " + health + " health: died before the kick " + diedEarly[0] + ", died " + slide.enemy.isDeadOrDying() + ", " + slide);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * From the touch until the kick has landed, and on while the picture of the kick stands, a blow of somebody else neither hurts nor stops
     * him. Nobody stops or pushes him from the moment the sole is out until he is free again after the kick; in
     * the run before that anybody does.
     */
    @GameTest(template = "empty")
    public static void aBlowOfSomebodyElseDoesNotBreakTheKick(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        List<Integer> firm = new ArrayList<>();
        List<Integer> stands = new ArrayList<>();
        List<Integer> unhurt = new ArrayList<>();
        slide.player.getAbilities().invulnerable = false;
        slide.play(tick -> {
            if (!slide.patch.tryHurt(slide.player.damageSources().generic(), 1.0F).resultType.dealtDamage()) {
                unhurt.add(tick);
            }
            if (!SpecialMoveGameTests.stunsHim(slide.patch)) {
                firm.add(tick);
            }
            Vec3 speed = slide.player.getDeltaMovement();
            slide.player.knockback(1.0, 0.0, 1.0);
            if (slide.player.getDeltaMovement().equals(speed)) {
                stands.add(tick);
            }
            slide.player.setDeltaMovement(speed);
        });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        // The kick lands in the tick called "kicked". Its picture stands for a third of a second after that.
        boolean unhurtAsMeant = !unhurt.isEmpty() && unhurt.get(0) == slide.touched && unhurt.contains(slide.kicked - 1) && UntouchableGameTests.inARow(unhurt)
            && unhurt.getLast() <= slide.kicked + 14;
        helper.assertTrue(slide.isKickedInTime() && unhurtAsMeant, "not hurt in " + unhurt + ", " + slide);
        for (List<Integer> ticks : List.of(firm, stands)) {
            helper.assertTrue(ticks.containsAll(unhurt) && !ticks.contains(0) && ticks.getFirst() <= slide.touched && ticks.getLast() >= unhurt.getLast(),
                "firm in " + firm + ", not pushed in " + stands + ", not hurt in " + unhurt + ", " + slide);
        }
        helper.succeed();
    }

    /** Nobody there: no kick, but a roll, and in it he can be hit and stunned like anybody. */
    @GameTest(template = "empty")
    public static void aSlideThatMeetsNobodyEndsInARollInWhichHeCanBeHit(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        // Behind him, so it plays no part.
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, -1.8));
        int[] rolls = {0};
        int[] safe = {0};
        slide.play(tick -> {
            if (SpecialMoveGameTests.plays(slide.patch, SorcerySpecials.SLIDE_MISS)) {
                rolls[0]++;
                boolean hit = slide.patch.getEntityState().attackResult(slide.player.damageSources().generic()) == AttackResult.ResultType.SUCCESS;
                safe[0] += hit && SpecialMoveGameTests.stunsHim(slide.patch) ? 0 : 1;
            }
        });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(slide.touched == NEVER && rolls[0] >= 20 && safe[0] == 0, "he rolls for " + rolls[0] + " ticks and is safe in " + safe[0]
            + " of them, " + slide);
        helper.succeed();
    }

    /** First at high speed, and then he brakes sharply and goes over into the roll. */
    @GameTest(template = "empty")
    public static void heSlidesAtFullSpeedAndBrakesIntoTheRoll(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        // Behind him, so it plays no part.
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, -1.8));
        List<Double> onTheHip = new ArrayList<>();
        double[] stood = {0.0};
        slide.play(tick -> {
            double stands = slide.player.getZ() - SpecialMoveGameTests.RUNWAY.z;
            float time = slide.patch.getAnimator().getPlayerFor(null).getPrevElapsedTime();
            if (SpecialMoveGameTests.runsWith(slide.patch, SorcerySpecials.SLIDE, SpecialPhases.SLIDE) && time >= 0.8F) {
                onTheHip.add(stands - stood[0]);
            }
            stood[0] = stands;
        });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        // A sprint goes 0.28 blocks in a tick.
        helper.assertTrue(onTheHip.size() >= 10 && onTheHip.size() <= 13 && onTheHip.stream().allMatch(step -> step > 0.52 && step < 0.66),
            "on the hip he goes " + onTheHip + " in each tick");

        TransformSheet roll = SorcerySpecials.SLIDE_MISS.get().getCoord();
        float first = blocksInATick(roll, 0.0F);
        float braked = blocksInATick(roll, 0.15F);
        helper.assertTrue(first > 0.45F && braked < 0.3F && braked > 0.15F, "the brake goes from " + first + " to " + braked + " blocks in a tick");
        helper.succeed();
    }

    private static float blocksInATick(TransformSheet way, float from) {
        return way.getInterpolatedTranslation(from).z - way.getInterpolatedTranslation(from + 0.05F).z;
    }

    /** In the wind-up he can turn to somebody beside his way, and the sole comes to that one. */
    @GameTest(template = "empty")
    public static void theSlideGoesToWhomHeHasTurnedTo(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        float yaw = -35.0F;
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 11.0));
        slide.play(tick -> {
            if (tick == 7) {
                Vec3 place = slide.player.position().add(SpecialPaths.ahead(yaw).scale(3.0));
                slide.enemy.setPos(place.x, place.y, place.z);
                slide.player.setYRot(yaw);
                slide.patch.setModelYRot(yaw, false);
            }
        });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(slide.isKickedInTime() && Math.abs(slide.sole - 0.95) < 0.36, slide.toString());
        helper.succeed();
    }
}
