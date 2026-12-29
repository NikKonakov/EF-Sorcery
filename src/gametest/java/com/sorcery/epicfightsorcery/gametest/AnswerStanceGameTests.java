package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.CounterGameTests.hits;
import static com.sorcery.epicfightsorcery.gametest.CounterGameTests.tick;
import static com.sorcery.epicfightsorcery.gametest.CounterGameTests.timeIn;
import static com.sorcery.epicfightsorcery.gametest.CounterGameTests.tough;
import static com.sorcery.epicfightsorcery.gametest.CounterGameTests.waits;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadder;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.special.AnswerStance;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.StandsStill;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.property.AnimationProperty.ActionAnimationProperty;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of Base's answer stance ({@link AnswerStance}): he waits behind his forearms, and a blow from the front is answered with the three blows of
 * Return Blow. How it looks and how he travels is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class AnswerStanceGameTests {

    private AnswerStanceGameTests() {
    }

    /** Seconds in the stance: before it listens, while it does, and when it is over. */
    private static final float TOO_EARLY = 0.05F;
    private static final float LISTENS = 0.60F;
    private static final float TOO_LATE = 1.35F;
    /** Blocks between the two. */
    private static final double NEAR = 1.1;

    private static ServerPlayerPatch base(GameTestHelper helper, String name) {
        return CounterGameTests.whoCanBeHurt(helper, name, FightingStyle.DIVERGENT);
    }

    private static void leave(ServerPlayerPatch patch) {
        SpecialCooldowns.clear(patch.getOriginal());
        CounterGameTests.leave(patch);
    }

    private static boolean catches(ServerPlayerPatch patch) {
        return plays(patch, SorcerySpecials.ANSWER_CATCH);
    }

    private static boolean answers(ServerPlayerPatch patch) {
        return plays(patch, SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH);
    }

    /** The blow costs him nothing, his three arrive by themselves, whoever struck stands stunned until the first one, and then the special is over. */
    @GameTest(template = "empty")
    public static void whoeverStrikesAtTheStanceGetsTheThreeBlows(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_stance");
        Mob zombie = tough(helper, NEAR);
        waits(patch, SpecialMove.ANSWER_STANCE, LISTENS);
        boolean hurt = hits(patch, zombie);
        boolean caught = catches(patch);
        int stunned = HoldStun.stunLeft(zombie);
        int firstAfter = 0;
        boolean answered = false;
        List<Float> losses = new ArrayList<>();
        float health = zombie.getHealth();
        for (int tick = 1; tick <= MORE_TICKS_THAN_ANY_MOVE; tick++) {
            tick(patch);
            answered |= answers(patch);
            if (zombie.getHealth() < health) {
                losses.add(health - zombie.getHealth());
                health = zombie.getHealth();
                firstAfter = firstAfter == 0 ? tick : firstAfter;
            }
        }
        boolean over = SpecialMoves.moveRunning(patch.getOriginal()).isEmpty();
        zombie.discard();
        leave(patch);
        helper.assertTrue(!hurt && caught && answered, "the blow hit him: " + hurt + ", he caught it: " + caught + ", he answered: " + answered);
        helper.assertTrue(losses.size() == 3 && losses.get(2) > losses.get(0), "his blows took " + losses);
        helper.assertTrue(stunned >= firstAfter && stunned <= firstAfter + 6, "stunned for " + stunned + " ticks, the first blow came after " + firstAfter);
        helper.assertTrue(over, "the special never ends");
        helper.succeed();
    }

    /** None of the three stances moves him: the sway of its clip stays in the drawing, and what is left of a run is stopped as long as he is not free. */
    @GameTest(template = "empty")
    public static void heStandsOnTheSpotInEveryStance(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Stream.concat(SorcerySpecials.COUNTER_STANCES.stream(), Stream.of(SorcerySpecials.ANSWER_STANCE, SorcerySpecials.BRACE)).forEach(stance -> {
            Vec3f way = stance.get().getProperty(ActionAnimationProperty.COORD_GET)
                .map(moves -> moves.get(stance.get(), null, stance.get().getCoord(), 0.0F, stance.get().getTotalTime())).orElse(null);
            if (way == null || way.x != 0.0F || way.y != 0.0F || way.z != 0.0F) {
                wrong.add(stance.registryName() + " moves him by " + way);
            }
        });
        Map<FightingStyle, SpecialMove> stances = Map.of(FightingStyle.DIVERGENT, SpecialMove.ANSWER_STANCE, FightingStyle.STEP_IN, SpecialMove.COUNTER_BARRAGE,
            FightingStyle.BRACED, SpecialMove.BRACE_ANSWER);
        stances.forEach((style, move) -> {
            ServerPlayerPatch patch = CounterGameTests.whoCanBeHurt(helper, "sorcery_test_still_stance", style);
            boolean before = StandsStill.holds(patch);
            // A few hundredths in, while he still blends into it.
            waits(patch, move, 0.01F);
            boolean during = StandsStill.holds(patch);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                tick(patch);
            }
            if (before || !during || StandsStill.holds(patch)) {
                wrong.add(move + ": held before " + before + ", held in it " + during + ", held after it " + StandsStill.holds(patch));
            }
            leave(patch);
        });
        Vec3 left = StandsStill.withoutTheRun(new Vec3(0.2, -0.1, 0.3));
        helper.assertTrue(left.equals(new Vec3(0.0, -0.1, 0.0)), "of the speed is left " + left);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever strikes from the side of the front half gets them too: he turns to him, wherever he looks himself. */
    @GameTest(template = "empty")
    public static void theAnswerGoesToWhoeverStruckFromTheSide(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double aside : new double[] {-0.95, 0.95}) {
            ServerPlayerPatch patch = base(helper, "sorcery_test_answer_side");
            Mob zombie = tough(helper, 0.55);
            zombie.setPos(zombie.position().add(aside, 0.0, 0.0));
            waits(patch, SpecialMove.ANSWER_STANCE, LISTENS);
            boolean hurt = hits(patch, zombie);
            int landed = 0;
            float health = zombie.getHealth();
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                tick(patch);
                landed += zombie.getHealth() < health ? 1 : 0;
                health = zombie.getHealth();
            }
            if (hurt || landed != 3) {
                wrong.add(aside + " blocks aside: the blow hit him " + hurt + ", " + landed + " of his landed");
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** From behind, from further away, an arrow, and before or after the stance listens: all of that hits him, and no answer comes. */
    @GameTest(template = "empty")
    public static void everythingElseHitsHim(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_hit");
        List<String> wrong = new ArrayList<>();
        Mob near = tough(helper, NEAR);
        Mob behind = tough(helper, -NEAR);
        Mob far = tough(helper, 3.6);
        Arrow arrow = EntityType.ARROW.create(helper.getLevel());
        helper.assertTrue(arrow != null, "no arrow could be made");
        record Case(String what, float at, DamageSource blow) {}
        for (Case one : List.of(new Case("from behind", LISTENS, behind.damageSources().mobAttack(behind)),
                new Case("from 3.6 blocks away", LISTENS, far.damageSources().mobAttack(far)),
                new Case("an arrow", LISTENS, near.damageSources().arrow(arrow, near)),
                new Case("too early", TOO_EARLY, near.damageSources().mobAttack(near)),
                new Case("too late", TOO_LATE, near.damageSources().mobAttack(near)))) {
            waits(patch, SpecialMove.ANSWER_STANCE, one.at());
            boolean hurt = hits(patch, one.blow());
            if (!hurt || catches(patch)) {
                wrong.add(one.what() + ": hit " + hurt + ", he catches it " + catches(patch));
            }
        }
        near.discard();
        behind.discard();
        far.discard();
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Counted from the key: he is ready after two tenths of a second, and for a whole second. A tick to each side of that is left open. */
    @GameTest(template = "empty")
    public static void heCatchesFromTwoTenthsOfASecondOnForASecond(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (int after : new int[] {2, 5, 14, 24, 27}) {
            ServerPlayerPatch patch = base(helper, "sorcery_test_answer_ready");
            Mob zombie = tough(helper, NEAR);
            waits(patch, SpecialMove.ANSWER_STANCE, 0.0F);
            for (int tick = 0; tick < after; tick++) {
                tick(patch);
            }
            boolean hurt = hits(patch, zombie);
            boolean ready = after > 4 && after < 26;
            if (hurt == ready || catches(patch) != ready) {
                wrong.add("a blow " + after + " ticks after the key: hit him " + hurt + ", he catches it " + catches(patch));
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** He catches one blow. While he gives under it every other one hits him, from the front as from behind. */
    @GameTest(template = "empty")
    public static void heCatchesOneBlowAndNoOther(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (double ahead : new double[] {1.6, -NEAR}) {
            ServerPlayerPatch patch = base(helper, "sorcery_test_answer_crowd");
            Mob first = tough(helper, NEAR);
            Mob second = tough(helper, ahead);
            waits(patch, SpecialMove.ANSWER_STANCE, LISTENS);
            boolean caught = !hits(patch, first) && catches(patch);
            tick(patch);
            boolean hurt = hits(patch, second);
            if (!caught || !hurt) {
                wrong.add("second blow from " + ahead + " blocks ahead: first one caught " + caught + ", second one hit him " + hurt);
            }
            first.discard();
            second.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Nobody strikes: he hurts nobody, and he is free only when the stance is over. */
    @GameTest(template = "empty")
    public static void aStanceNobodyStrikesAtOnlyCostsTime(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_alone");
        Mob zombie = tough(helper, NEAR);
        waits(patch, SpecialMove.ANSWER_STANCE, TOO_LATE);
        boolean freeTooEarly = patch.getEntityState().canBasicAttack() || patch.getEntityState().canUseSkill();
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
            tick(patch);
        }
        boolean free = patch.getEntityState().canBasicAttack();
        boolean over = SpecialMoves.moveRunning(patch.getOriginal()).isEmpty();
        float health = zombie.getHealth();
        zombie.discard();
        leave(patch);
        helper.assertTrue(!freeTooEarly && free && over, "free too early " + freeTooEarly + ", free in the end " + free + ", over " + over);
        helper.assertTrue(health == 200.0F, "the stance alone took " + (200.0F - health));
        helper.succeed();
    }

    /** One rest for both ways into Return Blow, whichever was used. */
    @GameTest(template = "empty")
    public static void bothWaysIntoReturnBlowRestTogether(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_rest");
        ServerPlayer player = patch.getOriginal();
        List<String> wrong = new ArrayList<>();
        for (SpecialMove used : List.of(SpecialMove.ANSWER_STANCE, SpecialMove.RETURN_BLOW)) {
            SpecialCooldowns.clear(player);
            boolean before = SpecialCooldowns.isReady(player, SpecialMove.ANSWER_STANCE) && SpecialCooldowns.isReady(player, SpecialMove.RETURN_BLOW);
            SpecialMoves.start(patch, used);
            if (!before || SpecialCooldowns.isReady(player, SpecialMove.ANSWER_STANCE) || SpecialCooldowns.isReady(player, SpecialMove.RETURN_BLOW)) {
                wrong.add("after " + used.id() + ": ready before " + before + ", stance ready " + SpecialCooldowns.isReady(player, SpecialMove.ANSWER_STANCE)
                    + ", Return Blow ready " + SpecialCooldowns.isReady(player, SpecialMove.RETURN_BLOW));
            }
        }
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Struck or not, the stance costs the whole rest once: it begins with the stance, and the answer neither ends it nor begins it anew. */
    @GameTest(template = "empty")
    public static void theStanceCostsTheWholeRest(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int whole = (int) Math.round(SorceryConfig.SPECIAL.cooldowns.get(SpecialMove.RETURN_BLOW).get() * 20.0);
        for (boolean struck : new boolean[] {false, true}) {
            ServerPlayerPatch patch = base(helper, "sorcery_test_answer_whole_rest");
            ServerPlayer player = patch.getOriginal();
            SpecialCooldowns.clear(player);
            Mob zombie = tough(helper, NEAR);
            waits(patch, SpecialMove.ANSWER_STANCE, LISTENS);
            Optional<SpecialCooldown> begun = SpecialCooldowns.of(player, SpecialMove.RETURN_BLOW);
            if (struck) {
                hits(patch, zombie);
            }
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
                tick(patch);
            }
            Optional<SpecialCooldown> after = SpecialCooldowns.of(player, SpecialMove.RETURN_BLOW);
            if (begun.isEmpty() || begun.get().ticks() != whole || !after.equals(begun)) {
                wrong.add((struck ? "struck" : "not struck") + ": the rest was " + begun + " in the stance and " + after + " when it was over, whole is " + whole);
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With its switch off "sneak" gives him what no key gives; the Brawler's stance has nothing to do with it. */
    @GameTest(template = "empty")
    public static void itsSwitchTakesOnlyTheKeyAway(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_switch");
        ServerPlayerPatch brawler = CounterGameTests.whoCanBeHurt(helper, "sorcery_test_answer_other", FightingStyle.STEP_IN);
        Optional<SpecialMove> on = SpecialPress.moveNow(patch, Held.SNEAK);
        AnswerStance.toggleForTest(patch.getOriginal());
        AnswerStance.toggleForTest(brawler.getOriginal());
        Optional<SpecialMove> off = SpecialPress.moveNow(patch, Held.SNEAK);
        Optional<SpecialMove> plain = SpecialPress.moveNow(patch, Held.NONE);
        Optional<SpecialMove> his = SpecialPress.moveNow(brawler, Held.SNEAK);
        AnswerStance.toggleForTest(patch.getOriginal());
        AnswerStance.toggleForTest(brawler.getOriginal());
        Optional<SpecialMove> again = SpecialPress.moveNow(patch, Held.SNEAK);
        leave(patch);
        leave(brawler);
        helper.assertTrue(on.equals(Optional.of(SpecialMove.ANSWER_STANCE)) && again.equals(on), "on it gives " + on + ", on again " + again);
        helper.assertTrue(off.equals(plain) && off.isPresent() && !off.equals(on), "off it gives " + off + ", without a key " + plain);
        helper.assertTrue(his.equals(Optional.of(SpecialMove.COUNTER_BARRAGE)), "the Brawler got " + his);
        helper.succeed();
    }

    /** The answer is Return Blow in the count of kills too, or the step after it would ask for a move that it does not name. */
    @GameTest(template = "empty")
    public static void aKillOfTheAnswerCountsForReturnBlow(GameTestHelper helper) {
        ServerPlayerPatch patch = base(helper, "sorcery_test_answer_kill");
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        StyleLadder.set(player, StyleStep.ECHO);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, NEAR);
        TechniqueGameTests.openFight(helper, player, zombie);
        zombie.setHealth(1.0F);
        waits(patch, SpecialMove.ANSWER_STANCE, LISTENS);
        hits(patch, zombie);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_MOVE; tick++) {
            tick(patch);
        }
        boolean died = !zombie.isAlive();
        Map<String, Integer> kills = Map.copyOf(data.getSpecialKills());
        zombie.discard();
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        leave(patch);
        helper.assertTrue(died && kills.equals(Map.of(SpecialMove.RETURN_BLOW.id(), 1)), "he died: " + died + ", counted as " + kills);
        helper.succeed();
    }
}
