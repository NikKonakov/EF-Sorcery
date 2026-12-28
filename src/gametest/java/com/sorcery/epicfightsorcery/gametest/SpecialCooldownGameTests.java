package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.FollowUps;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldownsPayload;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the cooldown of the specials that prolong a combo ({@link SpecialCooldowns}, the author's wish). That a press for
 * nothing leaves the click for the next hit alone is decided on the player's own client and shows only in the game: here the press is refused
 * and the series stays where it was.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpecialCooldownGameTests {
    private SpecialCooldownGameTests() {}

    private static final int TICKS_PER_SECOND = 20;
    /** Longer than every hit and every special here. */
    private static final int TICKS = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;
    /** The ordinary hit that would come next, counted from 0. A special that began would set it back to 0. */
    private static final int NEXT_HIT = 2;

    /** Which ordinary hit opens the special, and with which movement key. */
    private record Case(FightingStyle style, AnimationAccessor<? extends AttackAnimation> hit, Held held, SpecialMove move) {}

    private static List<Case> cases() {
        return List.of(
            new Case(FightingStyle.DIVERGENT, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getFirst(), Held.NONE, SpecialMove.RETURN_BLOW),
            new Case(FightingStyle.STEP_IN, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst(), Held.NONE, SpecialMove.KNEE_UP),
            new Case(FightingStyle.STEP_IN, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst(), Held.RIGHT, SpecialMove.LIVER_BLOW),
            new Case(FightingStyle.BRACED, SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst(), Held.LEFT, SpecialMove.SIDE_SWEEP),
            new Case(FightingStyle.FOLDING, SorceryStyleHits.of(FightingStyle.FOLDING).combo().getFirst(), Held.NONE, SpecialMove.CHASE_FORWARD),
            new Case(FightingStyle.FOLDING, SorceryStyleHits.of(FightingStyle.FOLDING).combo().getFirst(), Held.RIGHT, SpecialMove.CHASE_ROUND),
            new Case(FightingStyle.FOLDING, SorceryStyleHits.of(FightingStyle.FOLDING).sprint(), Held.NONE, SpecialMove.CHASE_STORM));
    }

    /**
     * What came of the hit and of the special key, pressed in every tick from its first one on.
     *
     * @param landed it has hurt the enemy
     * @param shown  what the slot showed when it had
     * @param began  the special that a press began before the clip of the hit was over
     * @param next   which ordinary hit comes next then
     */
    private record Seen(boolean landed, Optional<SpecialMove> shown, Optional<SpecialMove> began, int next) {}

    private static void leave(ServerPlayer player) {
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    private static void tick(ServerPlayerPatch patch) {
        patch.preTick();
        SpecialMoves.tick(patch);
        SpecialCooldowns.tick(patch.getOriginal());
    }

    /** From the same place each time, at an enemy of its own. He is gone when the special begins, so it meets nobody. */
    private static Seen hitsAndPresses(GameTestHelper helper, ServerPlayerPatch patch, Case one, Vec3 place) {
        ServerPlayer player = patch.getOriginal();
        player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        player.setOnGround(true);
        patch.setModelYRot(0.0F, false);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (punches.getSkill() == null) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        tick(patch);
        Mob zombie = ChaseGameTests.toughZombie(helper);
        float before = zombie.getHealth();
        boolean landed = false;
        Optional<SpecialMove> shown = Optional.empty();
        Optional<SpecialMove> began = Optional.empty();
        patch.playAnimationInstantly(one.hit);
        for (int tick = 0; tick < TICKS && plays(patch, one.hit); tick++) {
            tick(patch);
            if (!landed && zombie.getHealth() < before) {
                landed = true;
                shown = SpecialPress.moveShown(patch, one.held);
                // Not sooner: a hit out of a run begins the series anew by itself.
                punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, NEXT_HIT);
            }
            if (plays(patch, one.hit) && ChaseGameTests.press(patch, one.held)) {
                began = SpecialMoves.moveRunning(player);
                break;
            }
        }
        zombie.discard();
        return new Seen(landed, shown, began, punches.getDataManager().getDataValue(EpicFightSkillDataKeys.COMBO_COUNTER));
    }

    /**
     * Each of them, asked for after a hit that lands: it comes once. While it waits the slot still shows it, the key gives neither it nor any other
     * special, and the series stands where it stood. When its time is over it comes again. It met nobody in between, so a miss lets it wait too.
     */
    @GameTest(template = "empty")
    public static void eachOfThemComesOnceAndThenWaits(GameTestHelper helper) {
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long now = clock.getGameTime();
        List<String> wrong = new ArrayList<>();
        for (Case one : cases()) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_cooldown", one.style);
            ServerPlayerPatch patch = patchOf(helper, player);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SpecialSlot.settle(player);
            Vec3 place = player.position();
            // The way round the enemy needs a floor.
            ChaseGameTests.floor(patch, true);
            Seen first = hitsAndPresses(helper, patch, one, place);
            for (int tick = 0; tick < TICKS; tick++) {
                tick(patch);
            }
            Seen waiting = hitsAndPresses(helper, patch, one, place);
            float seconds = SpecialCooldowns.of(player, one.move).map(SpecialCooldown::seconds).orElse(0.0F);
            clock.setGameTime(now + Math.round(seconds * TICKS_PER_SECOND) - 1L);
            boolean tooEarly = SpecialCooldowns.isReady(player, one.move);
            clock.setGameTime(clock.getGameTime() + 1L);
            boolean ready = SpecialCooldowns.isReady(player, one.move);
            Seen again = hitsAndPresses(helper, patch, one, place);
            Optional<SpecialMove> it = Optional.of(one.move);
            if (!first.landed || !first.began.equals(it) || !waiting.landed || !waiting.shown.equals(it) || waiting.began.isPresent() || waiting.next != NEXT_HIT
                    || Math.abs(seconds - SpecialCooldown.DEFAULT_SECONDS) > 0.001 || tooEarly || !ready || !again.landed || !again.began.equals(it)) {
                wrong.add(one.move.id() + " with " + one.held + ": first " + first + ", waiting " + waiting + " for " + seconds + " s, ready a tick too early "
                    + tooEarly + ", ready " + ready + ", again " + again);
            }
            player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
            ChaseGameTests.floor(patch, false);
            // To the end of the clip: out of the middle of it the next one of this stand-in would begin wrongly.
            for (int tick = 0; tick < TICKS; tick++) {
                tick(patch);
            }
            leave(player);
            clock.setGameTime(now);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The three that wait for a blow: while one of them has to wait itself, "sneak" gives in the series what no key gives. For Base that is Return Blow,
     * which rests together with his stance, so nothing begins.
     */
    @GameTest(template = "empty")
    public static void aCounterThatWaitsLeavesItsKey(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (Case one : List.of(
                new Case(FightingStyle.STEP_IN, SorceryStyleHits.of(FightingStyle.STEP_IN).combo().getFirst(), Held.SNEAK, SpecialMove.COUNTER_BARRAGE),
                new Case(FightingStyle.BRACED, SorceryStyleHits.of(FightingStyle.BRACED).combo().getFirst(), Held.SNEAK, SpecialMove.BRACE_ANSWER),
                new Case(FightingStyle.DIVERGENT, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getFirst(), Held.SNEAK, SpecialMove.ANSWER_STANCE))) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_cooldown_counter", one.style);
            ServerPlayerPatch patch = patchOf(helper, player);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SpecialSlot.settle(player);
            Vec3 place = player.position();
            Seen first = hitsAndPresses(helper, patch, one, place);
            for (int tick = 0; tick < TICKS; tick++) {
                tick(patch);
            }
            Seen waiting = hitsAndPresses(helper, patch, one, place);
            Optional<SpecialMove> other = FollowUps.of(one.style, ChaseRules.Opening.COMBO, Held.NONE);
            Optional<SpecialMove> free = other.filter(move -> move.strikesAs() != one.move.strikesAs());
            if (!first.began.equals(Optional.of(one.move)) || SpecialCooldowns.isReady(player, one.move) || !waiting.shown.equals(other) || !waiting.began.equals(free)) {
                wrong.add(one.move.id() + ": first " + first + ", waiting " + waiting);
            }
            for (int tick = 0; tick < TICKS; tick++) {
                tick(patch);
            }
            leave(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Each has its own; the setting counts at once and 0 is none; another style, the way back to Human and the test tools end it. */
    @GameTest(template = "empty")
    public static void aSettingAndAnotherStyleEndIt(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_cooldown_ends", FightingStyle.FOLDING);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        ModConfigSpec.DoubleValue setting = SorceryConfig.SPECIAL.cooldowns.get(SpecialMove.CHASE_FORWARD);
        double before = setting.get();
        List<String> wrong = new ArrayList<>();
        try {
            SpecialMoves.start(patch, SpecialMove.CHASE_FORWARD);
            SpecialMoves.start(patch, SpecialMove.CHASE_UP);
            expect(wrong, "one leap was used", player, SpecialMove.CHASE_FORWARD);
            SpecialMoves.start(patch, SpecialMove.CHASE_ROUND);
            expect(wrong, "two were used", player, SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_ROUND);
            setting.set(30.0);
            SpecialCooldowns.tick(player);
            float longer = SpecialCooldowns.of(player, SpecialMove.CHASE_FORWARD).map(SpecialCooldown::seconds).orElse(0.0F);
            if (longer != 30.0F) {
                wrong.add("set to 30 s it lasts " + longer);
            }
            setting.set(0.0);
            SpecialCooldowns.tick(player);
            expect(wrong, "one was set to 0", player, SpecialMove.CHASE_ROUND);
            SpecialMoves.start(patch, SpecialMove.CHASE_FORWARD);
            expect(wrong, "it was used at 0", player, SpecialMove.CHASE_ROUND);
            data.setFightingStyle(FightingStyle.STEP_IN);
            SpecialCooldowns.tick(player);
            expect(wrong, "the style is another one", player);
            SpecialMoves.start(patch, SpecialMove.LIVER_BLOW);
            expect(wrong, "the other style's was used", player, SpecialMove.LIVER_BLOW);
            SpecialCooldowns.clear(player);
            expect(wrong, "the test tools have cleared it", player);
            SpecialMoves.start(patch, SpecialMove.LIVER_BLOW);
            data.reset();
            SpecialCooldowns.tick(player);
            expect(wrong, "he is a Human again", player);
        } finally {
            setting.set(before);
            leave(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** "No cooldowns" of the test menu: what waits is ready at once, nothing that is used waits, the client hears of it, and with test mode off it is as before. */
    @GameTest(template = "empty")
    public static void withoutCooldownsEachOfThemComesAgainAtOnce(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        ServerPlayerPatch patch = patchOf(helper, player);
        List<String> wrong = new ArrayList<>();
        TestUi.setOn(player, true);
        data.setFightingStyle(FightingStyle.DIVERGENT);
        SpecialMoves.start(patch, SpecialMove.RETURN_BLOW);
        expect(wrong, "it was used with the switch off", player, SpecialMove.RETURN_BLOW);
        TestSwitch.NO_COOLDOWNS.flip(player);
        expect(wrong, "the switch went on", player);
        for (Case one : cases()) {
            data.setFightingStyle(one.style);
            SpecialMoves.start(patch, one.move);
            SpecialCooldowns.tick(player);
            expect(wrong, one.move.id() + " was used without cooldowns", player);
        }
        TestUi.setOn(player, false);
        data.setFightingStyle(FightingStyle.DIVERGENT);
        SpecialMoves.start(patch, SpecialMove.RETURN_BLOW);
        expect(wrong, "test mode went off", player, SpecialMove.RETURN_BLOW);
        List<Integer> told = TestPlayers.received(player, SpecialCooldownsPayload.class).stream().map(payload -> payload.waiting().size()).toList();
        if (!told.equals(List.of(1, 0, 1))) {
            wrong.add("the client was told of so many that wait: " + told);
        }
        leave(player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void expect(List<String> wrong, String when, ServerPlayer player, SpecialMove... waiting) {
        List<SpecialMove> found = SpecialCooldowns.of(player).stream().map(SpecialCooldown::move).toList();
        if (!found.equals(List.of(waiting))) {
            wrong.add("after " + when + ", what waits is " + found);
        }
    }

    /** The slot can count the seconds down only when the player's own client is told: at the beginning, and when it is cleared. */
    @GameTest(template = "empty")
    public static void thePlayersClientIsTold(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setFightingStyle(FightingStyle.DIVERGENT);
        SpecialMoves.start(patchOf(helper, player), SpecialMove.RETURN_BLOW);
        SpecialCooldowns.clear(player);
        List<List<SpecialMove>> told = TestPlayers.received(player, SpecialCooldownsPayload.class).stream()
            .map(payload -> payload.waiting().stream().map(SpecialCooldown::move).toList()).toList();
        helper.assertTrue(told.equals(List.of(List.of(SpecialMove.RETURN_BLOW), List.of())), "the client was told " + told);
        helper.succeed();
    }
}
