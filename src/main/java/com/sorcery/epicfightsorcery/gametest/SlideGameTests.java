package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.HoldRules;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.TransformSheet;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.StunnedEvent;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of Itadori's slide and its kick. The author, Dec 25: whoever was touched gets the kick, and only a block stops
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
                if (kicks || SpecialMoveGameTests.plays(patch, SorcerySpecials.SLIDE)) {
                    traveller.go(patch, (kicks ? SorcerySpecials.SLIDE_KICK : SorcerySpecials.SLIDE).get());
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
                } else if (touched != NEVER && !held.getEntityState().hurt()) {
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
            return String.format(Locale.ROOT, "touched in tick %d with %.2f between them, kicked in tick %d, free for %d ticks, nearest %.2f, "
                + "flew %.2f back and %.2f up, %s", touched, sole, kicked, free, nearest, back, up, went);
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

        // Somebody else has held him up to the limit, and now it is his turn.
        Slide hisTurn = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        int most = (int) Math.round(SorceryConfig.HOLD_MOST_IN_A_ROW_SECONDS.get() * 20.0);
        int turn = (int) Math.round(SorceryConfig.HOLD_TURN_SECONDS.get() * 20.0);
        long now = helper.getLevel().getGameTime();
        hisTurn.enemy.getData(SorceryAttachments.HOLD_RULES).contact(now - most, new UUID(0L, 1L), most, new HoldRules.Limits(most, turn));
        checkTheKick("in his turn", hisTurn.play(), wrong);

        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void checkTheKick(String what, Slide slide, List<String> wrong) {
        boolean flies = slide.back > 4.2 && slide.back < 7.0 && slide.up > 0.2 && slide.up < 0.6;
        // The player flies on behind him and never through him.
        if (!slide.isKickedInTime() || slide.free > 0 || !flies || slide.nearest < 0.45 || slide.rolled) {
            wrong.add(what + ": " + slide);
        }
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

    /** Whom the touch alone has killed he leaves behind: he kicks no empty air, and the next one on the way gets both blows. */
    @GameTest(template = "empty")
    public static void heSlidesOnWhenTheTouchHasKilled(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        // The one who lives stands further on, or behind the player, where he plays no part.
        for (double lives : new double[] {9.0, -1.8}) {
            Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, lives));
            Mob weak = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.0);
            weak.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 7.0));
            weak.setHealth(0.5F);
            boolean[] kicks = {false};
            slide.play(tick -> kicks[0] |= SpecialMoveGameTests.plays(slide.patch, SorcerySpecials.SLIDE_KICK));
            boolean killed = weak.isDeadOrDying();
            weak.discard();
            BlowOutcome outcome = slide.player.getData(SorceryAttachments.SPECIAL_OUTCOME);
            boolean right = lives > 0.0 ? slide.isKickedInTime() : !kicks[0] && !slide.rolled && outcome == BlowOutcome.HIT;
            if (!killed || !right) {
                wrong.add("with one who lives at " + lives + ": killed the weak one " + killed + ", kicked " + kicks[0] + ", rolled " + slide.rolled
                    + ", came to " + outcome + ", " + slide);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** From the touch until the kick has landed a blow of somebody else hurts him and stops nothing. Before and after it does. */
    @GameTest(template = "empty")
    public static void aBlowOfSomebodyElseDoesNotBreakTheKick(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 20, null);
        Slide slide = new Slide(helper, EntityType.HUSK, new Vec3(0.0, 0.0, 5.0));
        List<Integer> firm = new ArrayList<>();
        List<Integer> stands = new ArrayList<>();
        slide.play(tick -> {
            if (!stunsHim(slide.patch)) {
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
        // The kick lands in the tick called "kicked", and with that his reward is safe.
        for (List<Integer> ticks : List.of(firm, stands)) {
            helper.assertTrue(slide.isKickedInTime() && !ticks.isEmpty() && ticks.get(0) == slide.touched && ticks.contains(slide.kicked - 1)
                && ticks.get(ticks.size() - 1) <= slide.kicked, "firm in " + firm + ", not pushed in " + stands + ", " + slide);
        }
        helper.succeed();
    }

    /** Asks as Epic Fight does before every stun. */
    private static boolean stunsHim(ServerPlayerPatch patch) {
        StunnedEvent event = new StunnedEvent(null, patch, StunType.SHORT);
        EpicFightEventHooks.Entity.ON_STUNNED.postWithListener(event, patch.getEventListener());
        return !event.isCanceled();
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
                safe[0] += hit && stunsHim(slide.patch) ? 0 : 1;
            }
        });
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 20, null);
        helper.assertTrue(slide.touched == NEVER && rolls[0] >= 20 && safe[0] == 0, "he rolls for " + rolls[0] + " ticks and is safe in " + safe[0]
            + " of them, " + slide);
        helper.succeed();
    }

    /** The author, Dec 25: first at high speed, and then he brakes sharply and goes over into the roll. */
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
            if (SpecialMoveGameTests.plays(slide.patch, SorcerySpecials.SLIDE) && time >= 0.9F) {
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
