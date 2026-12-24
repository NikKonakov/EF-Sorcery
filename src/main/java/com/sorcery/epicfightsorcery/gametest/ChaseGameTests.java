package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of Mahito's chase ({@code special/Chasing}): a hit lands, the key is pressed, and the
 * right leap follows. Everything of a test happens within one tick of the server, so the pause
 * between two chases is not seen here; {@code ChaseRulesTest} has it.
 * <p>
 * What they cannot see: how far he leaps, because the player's own client moves the player and a
 * stand-in has none. The enemy stands where the kick is drawn to meet him.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ChaseGameTests {

    private ChaseGameTests() {
    }

    /** Longer than every clip of the style. */
    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;

    /** From here all ten reach: the knee and the kick in the air are the shortest. */
    private static final double NEAR = 0.8;

    /** Somebody in Mahito's style, with no chase behind him, no Focus, at the first step of the ladder. */
    private static ServerPlayerPatch mahito(GameTestHelper helper, String name) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, name, FightingStyle.FOLDING);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.LAG);
        data.setFocus(0.0F);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SpecialSlot.settle(player);
        return SpecialMoveGameTests.patchOf(helper, player);
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    /** A zombie that survives a whole chase. */
    private static Mob toughZombie(GameTestHelper helper) {
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, NEAR);
        zombie.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        zombie.setHealth(200.0F);
        return zombie;
    }

    private static void tick(ServerPlayerPatch patch) {
        patch.preTick();
        SpecialMoves.tick(patch);
    }

    private static boolean plays(LivingEntityPatch<?> patch, AnimationAccessor<? extends StaticAnimation> clip) {
        return SpecialMoveGameTests.plays(patch, clip);
    }

    /** Plays an ordinary hit until it has landed; false when it never does. */
    private static boolean hitLands(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, Mob target) {
        patch.preTick();
        float before = target.getHealth();
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit); tick++) {
            tick(patch);
            if (target.getHealth() < before) {
                return true;
            }
        }
        return false;
    }

    private static boolean press(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, new CompoundTag());
    }

    /**
     * Presses the key in every tick, as Epic Fight repeats a press that came early, until a move
     * begins. Returns false when none did before the clip was over.
     */
    private static boolean pressUntilItLeaps(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> during) {
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, during); tick++) {
            if (press(patch)) {
                return true;
            }
            tick(patch);
        }
        return false;
    }

    // =====================================================================
    // The hit that landed opens the leap
    // =====================================================================

    /** At the first step of the ladder already, where nothing else may follow out of a hit. */
    @GameTest(template = "empty")
    public static void aHitThatLandedOpensTheLeapThatFits(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_opens");
        SorceryStyleHits.Hits hits = SorceryStyleHits.of(FightingStyle.FOLDING);
        List<AnimationAccessor<? extends AttackAnimation>> order = List.of(hits.inEpicFightsOrder());
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<? extends AttackAnimation> hit : order) {
            SpecialMove expected = hit == hits.sprint() ? SpecialMove.CHASE_UP : hit == hits.air() ? SpecialMove.CHASE_DOWN : SpecialMove.CHASE_FORWARD;
            String name = hit.registryName().getPath();
            Mob zombie = toughZombie(helper);
            if (!hitLands(patch, hit, zombie)) {
                wrong.add(name + " did not land");
            } else if (SpecialMoves.moveNow(patch).orElse(null) != expected || !SpecialMoves.mayFollow(patch)) {
                wrong.add(name + " opens " + SpecialMoves.moveNow(patch) + ", may follow: " + SpecialMoves.mayFollow(patch));
            } else if (!pressUntilItLeaps(patch, hit) || !plays(patch, SorcerySpecials.of(expected))) {
                wrong.add(name + ": the key did not give " + expected);
            }
            zombie.discard();
            // The next one begins a chase of its own.
            leave(patch);
            patch = mahito(helper, "sorcery_test_chase_opens");
        }
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aHitThatMissedOpensNothing(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_closed");
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        patch.preTick();
        patch.playAnimationInstantly(hit);
        // Epic Fight works out what the player may do once a tick, not when the clip begins.
        tick(patch);
        boolean busy = patch.getEntityState().inaction();
        boolean followed = false;
        boolean leapOffered = false;
        // Until the pause after the hit: out of it a special may start whatever the hit met.
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit) && !BlowPause.hasBegun(patch); tick++) {
            followed |= SpecialMoves.mayFollow(patch);
            leapOffered |= SpecialMoves.moveNow(patch).orElse(null) != SpecialMove.CHASE_START;
            tick(patch);
        }
        leave(patch);
        helper.assertTrue(busy && !followed && !leapOffered, "busy: " + busy + ", a hit at nobody: may follow " + followed + ", another leap offered " + leapOffered);
        helper.succeed();
    }

    /** The hit landed, but the key was not pressed while its clip lasted. */
    @GameTest(template = "empty")
    public static void tooLateGivesTheSlowLeap(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_late");
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        Mob zombie = toughZombie(helper);
        boolean landed = hitLands(patch, hit, zombie);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            tick(patch);
        }
        SpecialMove now = SpecialMoves.moveNow(patch).orElse(null);
        zombie.discard();
        leave(patch);
        helper.assertTrue(landed && now == SpecialMove.CHASE_START, "landed: " + landed + ", the key gives " + now);
        helper.succeed();
    }

    // =====================================================================
    // Leap after leap
    // =====================================================================

    /**
     * A whole chase, each leap out of the one before: forward, up, down. The first two make the
     * enemy stagger on his feet, so that the next one finds him standing; the last lays him down.
     */
    @GameTest(template = "empty")
    public static void threeLeapsWithFocusAndTheLastOneThrows(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_three");
        SorceryPlayers.get(patch.getOriginal()).setFocus(1.0F);
        Mob zombie = toughZombie(helper);
        LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        List<String> seen = new ArrayList<>();
        List<String> pushes = new ArrayList<>();
        AnimationAccessor<? extends StaticAnimation> clip = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        boolean landed = hitLands(patch, SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0), zombie);
        for (SpecialMove leap : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN)) {
            float before = zombie.getHealth();
            zombie.setDeltaMovement(0.0, 0.0, 0.0);
            if (!landed || !pressUntilItLeaps(patch, clip) || !plays(patch, SorcerySpecials.of(leap))) {
                seen.add(leap + " did not follow");
                break;
            }
            clip = SorcerySpecials.of(leap);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip) && zombie.getHealth() == before; tick++) {
                tick(patch);
            }
            pushes.add(zombie.getDeltaMovement().toString());
            seen.add(leap.id() + (zombie.getHealth() < before ? "" : " missed")
                + (plays(hurt, SorcerySpecials.STAGGERED) ? " staggers" : plays(hurt, SorcerySpecials.THROWN) ? " throws" : " does nothing")
                + (zombie.getDeltaMovement().z > 0.05 ? "" : " without a push") + (zombie.getDeltaMovement().y > 0.1 ? " upward" : ""));
        }
        ChaseState chase = patch.getOriginal().getData(SorceryAttachments.CHASE);
        boolean over = chase.isOver() && chase.next() == null;
        zombie.discard();
        leave(patch);
        List<String> expected = List.of(SpecialMove.CHASE_FORWARD.id() + " staggers", SpecialMove.CHASE_UP.id() + " staggers upward",
            SpecialMove.CHASE_DOWN.id() + " throws");
        helper.assertTrue(seen.equals(expected), "landed " + landed + ", seen: " + seen + ", pushes " + pushes + ", weight " + hurt.getWeight());
        helper.assertTrue(over, "the chase goes on after its last leap");
        helper.succeed();
    }

    /** Too little is as good as nothing: the scrap goes into the one leap and opens no second one. */
    @GameTest(template = "empty")
    public static void withTooLittleFocusOnlyOneLeapFollows(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_one");
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        data.setFocus(0.2F);
        Mob zombie = toughZombie(helper);
        LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        boolean leapt = hitLands(patch, hit, zombie) && pressUntilItLeaps(patch, hit);
        float before = zombie.getHealth();
        boolean second = false;
        boolean lies = false;
        // At Lag nothing else may start before the next punch may.
        tick(patch);
        while (plays(patch, SorcerySpecials.CHASE_FORWARD) && patch.getEntityState().inaction()) {
            tick(patch);
            second |= patch.getEntityState().inaction() && press(patch);
            lies |= plays(hurt, SorcerySpecials.THROWN);
        }
        boolean landed = zombie.getHealth() < before;
        float left = data.getFocus();
        zombie.discard();
        leave(patch);
        helper.assertTrue(leapt && landed, "leapt: " + leapt + ", landed: " + landed);
        helper.assertTrue(left == 0.0F, "the Focus left is " + left);
        helper.assertTrue(!second && !lies, "a second leap: " + second + ", the zombie lies: " + lies);
        helper.succeed();
    }

    /** Out of a run the slow leap is a clip of its own, which goes further. The chase goes on out of it as well. */
    @GameTest(template = "empty")
    public static void theLeapOutOfARunOpensTheChaseToo(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_run");
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setFocus(1.0F);
        Mob zombie = toughZombie(helper);
        player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            patch.preTick();
            patch.preTickServer();
        }
        SpecialMoves.start(patch, SpecialMove.CHASE_START);
        boolean fromTheRun = plays(patch, SorcerySpecials.CHASE_RUN);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && zombie.getHealth() == zombie.getMaxHealth(); tick++) {
            tick(patch);
        }
        tick(patch);
        SpecialMove next = player.getData(SorceryAttachments.CHASE).next();
        player.setSprinting(false);
        zombie.discard();
        leave(patch);
        helper.assertTrue(fromTheRun && next == SpecialMove.CHASE_UP, "began out of a run: " + fromTheRun + ", the next leap: " + next);
        helper.succeed();
    }

    /** Forward he flies past and stands open; and whichever leap it was, the chase is over. */
    @GameTest(template = "empty")
    public static void aLeapAtNobodyEndsTheChase(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove leap : SpecialMove.values()) {
            if (!leap.isLeap()) {
                continue;
            }
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_miss");
            boolean[] past = {false};
            SpecialMoveGameTests.play(patch, leap, time -> past[0] |= plays(patch, SorcerySpecials.missOf(leap).orElseThrow().clip()));
            boolean expected = leap == SpecialMove.CHASE_START || leap == SpecialMove.CHASE_FORWARD;
            ChaseState chase = patch.getOriginal().getData(SorceryAttachments.CHASE);
            if (past[0] != expected || !chase.isOver() || chase.next() != null) {
                wrong.add(leap + ": flies past " + past[0] + ", over " + chase.isOver() + ", next " + chase.next());
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Somebody's blow ends the chase; a fall and thorns do not. */
    @GameTest(template = "empty")
    public static void aBlowTakenEndsTheChase(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_hurt");
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setFocus(1.0F);
        Mob zombie = toughZombie(helper);
        SpecialMoves.start(patch, SpecialMove.CHASE_FORWARD);
        ChaseState chase = player.getData(SorceryAttachments.CHASE);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && chase.next() == null; tick++) {
            tick(patch);
        }
        SpecialMove before = chase.next();
        taken(patch, player.damageSources().fall());
        taken(patch, zombie.damageSources().thorns(zombie));
        SpecialMove afterFall = chase.next();
        taken(patch, zombie.damageSources().mobAttack(zombie));
        SpecialMove afterBlow = chase.next();
        boolean over = chase.isOver();
        zombie.discard();
        leave(patch);
        helper.assertTrue(before == SpecialMove.CHASE_UP && afterFall == SpecialMove.CHASE_UP, "before: " + before + ", after a fall and thorns: " + afterFall);
        helper.assertTrue(afterBlow == null && over, "after a blow: " + afterBlow + ", over: " + over);
        helper.succeed();
    }

    /** Tells Epic Fight's hook "damage was taken", as it does itself after a hit. A stand-in player cannot be hurt for real. */
    private static void taken(ServerPlayerPatch patch, DamageSource source) {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.postWithListener(new TakeDamageEvent.Post(patch, source, 1.0F), patch.getEventListener());
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /** Three leaps share one full Focus, at every step of the ladder: each sends an impact with a third of it. */
    @GameTest(template = "empty")
    public static void everyLeapTakesAThirdOfTheFocus(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (StyleStep step : StyleStep.values()) {
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_focus");
            ServerPlayer player = patch.getOriginal();
            SorceryData data = SorceryPlayers.get(player);
            data.setStyleStep(step);
            data.setFocus(1.0F);
            Mob zombie = toughZombie(helper);
            int done = 0;
            for (SpecialMove leap : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN)) {
                SpecialMoveGameTests.play(patch, leap, time -> { });
                int waiting = DivergentFist.waiting(player);
                float expected = 1.0F - ++done / 3.0F;
                if (waiting != 1 || Math.abs(data.getFocus() - expected) > 0.002F) {
                    wrong.add(step.id() + ", " + leap + ": " + waiting + " impacts on their way, Focus left " + data.getFocus());
                }
                // So that the next leap's impact is counted alone.
                DivergentFist.forgetAfterDeath(player);
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Epic Fight's stagger is registered a second time by the mod: was its file found? */
    @GameTest(template = "empty")
    public static void theStaggerIsEpicFightsOwnClip(GameTestHelper helper) {
        float seconds = SorcerySpecials.STAGGERED.get().getTotalTime();
        helper.assertTrue(seconds > 0.5F && seconds < 1.5F, "the stagger is " + seconds + " s long");
        helper.succeed();
    }
}
