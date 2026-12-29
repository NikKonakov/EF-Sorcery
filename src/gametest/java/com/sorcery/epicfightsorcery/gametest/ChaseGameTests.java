package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialEffects;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.FoldingSpecials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Locale;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.AttackResult;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.api.utils.math.Vec3f;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the Trickster's chase ({@code combat/special/Chasing}): a hit lands, the key is pressed, and the
 * right leap follows. Everything of a test but one happens within one tick of the server, so the pause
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

    /** Somebody in the Trickster's style, with no chase behind him, no Focus, at the first step of the ladder. */
    static ServerPlayerPatch mahito(GameTestHelper helper, String name) {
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

    /** A full Focus, at the step from which cursed energy goes into the specials. */
    static void readyToPay(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        data.setFocus(1.0F);
    }

    static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    /** A zombie that survives a whole chase. */
    static Mob toughZombie(GameTestHelper helper) {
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
    static boolean hitLands(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, Mob target) {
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

    /**
     * He opens with a plain punch and holds the energy key from then on. That is how three leaps come out of one
     * Focus: each leap is paid for itself, a third each, and a punch with energy would take its part first.
     */
    private static boolean opensPlainThenHoldsTheKey(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, Mob target) {
        ServerPlayer player = patch.getOriginal();
        TestPlayers.letTheEnergyKeyGo(player);
        boolean landed = hitLands(patch, hit, target);
        // The key goes down a moment after the punch. In the tick of the touch it would be the timed hit of Mastery,
        // which takes a share for the punch first, and three leaps would no longer come out of one Focus
        // (aTapThatIsHeldTimesThePunchAndPaysForTheLeap). A test's clock stands still, so the window is let pass.
        TimedHit.letTheWindowPass(player);
        FocusCharge.setKeyHeld(player, true);
        return landed;
    }

    static boolean press(ServerPlayerPatch patch) {
        return press(patch, ChaseRules.Held.NONE);
    }

    /** With a movement key, sent as the player's client sends it. */
    static boolean press(ServerPlayerPatch patch, ChaseRules.Held held) {
        CompoundTag arguments = new CompoundTag();
        arguments.putInt(StyleSpecialSkill.HELD, held.ordinal());
        return patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, arguments);
    }

    /**
     * Presses the key in every tick, as Epic Fight repeats a press that came early, until a move
     * begins. Returns false when none did before the clip was over.
     */
    static boolean pressUntilItLeaps(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> during) {
        return pressUntilItLeaps(patch, during, ChaseRules.Held.NONE);
    }

    private static boolean pressUntilItLeaps(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> during, ChaseRules.Held held) {
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, during); tick++) {
            if (press(patch, held)) {
                return true;
            }
            tick(patch);
        }
        return false;
    }

    /** The same, but only until he is free after the last hit of a series. */
    private static boolean pressInTheEndlag(ServerPlayerPatch patch, AnimationAccessor<? extends StaticAnimation> during, ChaseRules.Held held) {
        // Epic Fight works out what he may do once a tick, not when the clip begins.
        tick(patch);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, during) && !patch.getEntityState().canUseSkill(); tick++) {
            if (press(patch, held)) {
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
            SpecialMove expected = hit == hits.sprint() || hit == hits.air() ? SpecialMove.CHASE_STORM
                : hit == hits.combo().getLast() ? SpecialMove.CHASE_HEADBUTT : SpecialMove.CHASE_FORWARD;
            String name = hit.registryName().getPath();
            Mob zombie = toughZombie(helper);
            if (!hitLands(patch, hit, zombie)) {
                wrong.add(name + " did not land");
            } else if (SpecialPress.moveNow(patch).orElse(null) != expected || !SpecialPress.mayFollow(patch)) {
                wrong.add(name + " opens " + SpecialPress.moveNow(patch) + ", may follow: " + SpecialPress.mayFollow(patch));
            } else if (!pressUntilItLeaps(patch, hit)
                    || !plays(patch, expected == SpecialMove.CHASE_STORM ? SorcerySpecials.CHASE_STORM_HOP : SpecialClips.firstOf(expected))) {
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
            followed |= SpecialPress.mayFollow(patch);
            leapOffered |= SpecialPress.moveNow(patch).orElse(null) != SpecialMove.CHASE_TOP;
            tick(patch);
        }
        leave(patch);
        helper.assertTrue(busy && !followed && !leapOffered, "busy: " + busy + ", a hit at nobody: may follow " + followed + ", another leap offered " + leapOffered);
        helper.succeed();
    }

    /** The hit landed, but the key was not pressed while its clip lasted. */
    @GameTest(template = "empty")
    public static void tooLateGivesTheSpecialOutOfStanding(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_late");
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        Mob zombie = toughZombie(helper);
        boolean landed = hitLands(patch, hit, zombie);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            tick(patch);
        }
        SpecialMove now = SpecialPress.moveNow(patch).orElse(null);
        zombie.discard();
        leave(patch);
        helper.assertTrue(landed && now == SpecialMove.CHASE_TOP, "landed: " + landed + ", the key gives " + now);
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
        readyToPay(patch.getOriginal());
        Mob zombie = toughZombie(helper);
        LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        List<String> seen = new ArrayList<>();
        List<String> pushes = new ArrayList<>();
        AnimationAccessor<? extends StaticAnimation> clip = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        boolean landed = opensPlainThenHoldsTheKey(patch, SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0), zombie);
        for (SpecialMove leap : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN)) {
            float before = zombie.getHealth();
            zombie.setDeltaMovement(0.0, 0.0, 0.0);
            if (!landed || !pressUntilItLeaps(patch, clip) || !plays(patch, SpecialClips.firstOf(leap))) {
                seen.add(leap + " did not follow");
                break;
            }
            clip = SpecialClips.firstOf(leap);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip) && zombie.getHealth() == before; tick++) {
                tick(patch);
            }
            pushes.add(zombie.getDeltaMovement().toString());
            seen.add(leap.id() + (zombie.getHealth() < before ? "" : " missed")
                + (plays(hurt, SorcerySpecials.STAGGERED) ? " staggers" : plays(hurt, SorcerySpecials.THROWN) ? " throws" : " does nothing")
                + (zombie.getDeltaMovement().z > 0.05 ? "" : " without a push") + (zombie.getDeltaMovement().y > 0.4 ? " upward" : ""));
        }
        ChaseState chase = patch.getOriginal().getData(SorceryAttachments.CHASE);
        boolean over = chase.isOver() && chase.next() == null;
        float focusLeft = SorceryPlayers.get(patch.getOriginal()).getFocus();
        zombie.discard();
        leave(patch);
        List<String> expected = List.of(SpecialMove.CHASE_FORWARD.id() + " staggers", SpecialMove.CHASE_UP.id() + " staggers upward",
            SpecialMove.CHASE_DOWN.id() + " throws");
        helper.assertTrue(seen.equals(expected), "landed " + landed + ", seen: " + seen + ", pushes " + pushes + ", weight " + hurt.getWeight());
        helper.assertTrue(over, "the chase goes on after its last leap");
        // Each of the three was paid for itself: a third each, and the full Focus is gone.
        helper.assertTrue(focusLeft < 0.002F, "three leaps left " + focusLeft + " of a full Focus");
        helper.succeed();
    }

    /** What became of an enemy whom Leap Up hit: how high and how far back he flew, and what else went on. */
    private record Thrown(double up, double back, boolean freeInTheAir, boolean onTheFloor, float hurtByTheFall, boolean leapDownLanded) {}

    /**
     * Leap Up throws a husk up, higher than a player jumps, and about a block back. He is stunned until he is down, the
     * fall does not hurt him, and Leap Down meets him, pressed at once or as late as it can be. Whoever cannot be pushed
     * stays where he is, and so does, on his height, whoever has no gravity: he would not come down again.
     */
    @GameTest(template = "empty")
    public static void leapUpThrowsHimUpAndLeapDownMeetsHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        for (boolean late : new boolean[] {false, true}) {
            Thrown husk = leapUpAt(helper, EntityType.HUSK, false, late);
            if (husk.up() < 1.2 || husk.up() > 1.6 || husk.back() < 0.5 || husk.back() > 1.8 || husk.freeInTheAir() || !husk.onTheFloor()
                    || husk.hurtByTheFall() > 0.0F || !husk.leapDownLanded()) {
                wrong.add((late ? "a late" : "an early") + " Leap Down: " + husk);
            }
        }
        Thrown golem = leapUpAt(helper, EntityType.IRON_GOLEM, false, false);
        if (golem.up() > 0.05 || golem.back() > 0.05 || !golem.leapDownLanded()) {
            wrong.add("a golem: " + golem);
        }
        Thrown floating = leapUpAt(helper, EntityType.HUSK, true, false);
        if (floating.up() > 0.05) {
            wrong.add("without gravity: " + floating);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static Thrown leapUpAt(GameTestHelper helper, EntityType<? extends Mob> type, boolean floats, boolean late) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_leap_up");
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        patch.preTick();
        Mob enemy = SpecialMoveGameTests.put(helper, type, 0.0);
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        enemy.setHealth(400.0F);
        // He would walk away between the leaps.
        enemy.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        enemy.setNoGravity(floats);
        enemy.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 1.0 + enemy.getBbWidth() / 2.0 - 0.3));
        enemy.setOnGround(true);
        Thrown thrown = SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_UP,
            () -> SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_DOWN, () -> upAndDown(patch, enemy, late)));
        enemy.discard();
        leave(patch);
        return thrown;
    }

    /** Both leaps, with the ticks of the player and of the enemy played here, one after the other. */
    private static Thrown upAndDown(ServerPlayerPatch patch, Mob enemy, boolean late) {
        ChaseState chase = patch.getOriginal().getData(SorceryAttachments.CHASE);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        Vec3 stood = null;
        double up = 0.0;
        double back = 0.0;
        boolean freeInTheAir = false;
        boolean pressed = false;
        boolean landed = false;
        float health = enemy.getHealth();
        float hurtByTheFall = 0.0F;
        SpecialMoves.start(patch, SpecialMove.CHASE_UP);
        for (int tick = 0; tick < 2 * MORE_TICKS_THAN_ANY_CLIP; tick++) {
            Vec3 before = enemy.position();
            patch.preTick();
            if (playing.getRealAnimation().get() instanceof SpecialAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            if (enemy.getHealth() < health) {
                landed = stood != null;
                stood = stood == null ? before : stood;
                health = enemy.getHealth();
            }
            float left = playing.getRealAnimation().get().getTotalTime() - playing.getElapsedTime();
            if (stood != null && !pressed && chase.next() != null && (!late || left <= AT_THE_LAST_MOMENT)) {
                pressed = press(patch);
            }
            EventHooks.fireEntityTickPre(enemy);
            enemy.tick();
            EventHooks.fireEntityTickPost(enemy);
            hurtByTheFall += health - enemy.getHealth();
            health = enemy.getHealth();
            if (stood != null && !landed) {
                up = Math.max(up, enemy.getY() - stood.y);
                back = Math.max(back, enemy.getZ() - stood.z);
                freeInTheAir |= enemy.getY() > stood.y + 0.1 && !TrainingDummy.isStunned(enemy);
            }
        }
        return new Thrown(up, back, freeInTheAir, enemy.onGround(), hurtByTheFall, landed);
    }

    /**
     * What a storm of kicks did, and the punch right after it. {@code from}: how far off he was at the press; {@code freeAt}: the first tick
     * after it in which nothing held him, or -1; {@code diedOf}: which blow killed him, or 0.
     */
    private record Stormed(double from, int freeAt, int blows, double aboveTheFloor, boolean bounced, boolean laidDown, boolean punched, int diedOf) {
        boolean asItShould() {
            return blows == 8 && Math.abs(aboveTheFloor - 0.75) <= 0.3 && bounced && !laidDown && freeAt < 0 && punched;
        }
    }

    /**
     * After a low and a high jump alike the storm finds its height, and all eight blows meet the same husk. The heel makes him
     * bounce off the floor and does not knock him down: he can do nothing until the Trickster stands, and the Trickster's next punch hits him.
     */
    @GameTest(template = "empty")
    public static void theStormOfKicksBouncesHimAndTheNextPunchLands(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        for (double jumped : new double[] {0.3, 1.2}) {
            Stormed seen = stormAt(helper, jumped, 1.0, LEAPS_AT_ONCE);
            if (!seen.asItShould()) {
                wrong.add("from " + jumped + " blocks up: " + seen);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The same storm out of the knee, from the floor: pressed as soon as the knee has landed, and in the
     * pause after it. The enemy is held from the knee to the punch that comes after everything.
     */
    @GameTest(template = "empty")
    public static void outOfTheKneeTheSameStormFollowsFromTheFloor(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 16, null);
        for (int waits : new int[] {0, 8}) {
            for (double away : new double[] {1.4, 3.5}) {
                Stormed seen = stormAt(helper, 0.0, away, waits);
                if (!seen.asItShould()) {
                    wrong.add("pressed " + waits + " ticks after the knee, " + away + " blocks away: " + seen);
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 16, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The seven kicks of the storm and the five of the spinning top leave half a heart; the heel and the last kick kill. */
    @GameTest(template = "empty")
    public static void onlyTheLastKickKills(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 12, null);
        Stormed storm = stormAt(helper, 0.3, 1.0, LEAPS_AT_ONCE, 1.5F);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 12, null);
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_last_kick");
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.0);
        husk.setHealth(1.5F);
        float[] health = {1.5F};
        int[] kicks = {0};
        int[] diedOf = {0};
        SpecialMoveGameTests.play(patch, SpecialMove.CHASE_TOP, time -> {
            kicks[0] += husk.getHealth() < health[0] ? 1 : 0;
            health[0] = husk.getHealth();
            diedOf[0] = diedOf[0] == 0 && husk.isDeadOrDying() ? kicks[0] : diedOf[0];
        });
        husk.discard();
        leave(patch);
        helper.assertTrue(storm.blows() == 8 && storm.diedOf() == 8, "the storm: " + storm);
        helper.assertTrue(kicks[0] == 6 && diedOf[0] == 6, "the spinning top: " + kicks[0] + " kicks landed, he died of number " + diedOf[0]);
        helper.succeed();
    }

    /** For {@link #stormAt}: without a hit before it. */
    private static final int LEAPS_AT_ONCE = -1;

    /** @param waits ticks from the knee that has landed to the press, or {@link #LEAPS_AT_ONCE} */
    private static Stormed stormAt(GameTestHelper helper, double jumped, double away, int waits) {
        return stormAt(helper, jumped, away, waits, 400.0F);
    }

    private static Stormed stormAt(GameTestHelper helper, double jumped, double away, int waits, float health) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_storm");
        ServerPlayer player = patch.getOriginal();
        player.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, jumped, 0.0));
        player.setOnGround(waits != LEAPS_AT_ONCE);
        patch.setModelYRot(0.0F, false);
        patch.preTick();
        // One who does not strike back: a blow of his own would end the hold on him.
        Mob husk = DropkickChaseGameTests.husk(helper, away);
        husk.setHealth(health);
        ServerLevelData clock = (ServerLevelData) helper.getLevel().getLevelData();
        long now = clock.getGameTime();
        Stormed seen = SpecialMoveGameTests.withItsWay(waits == LEAPS_AT_ONCE ? SorcerySpecials.CHASE_STORM : SorcerySpecials.CHASE_STORM_HOP,
            () -> stormAndPunch(patch, husk, waits));
        // For everybody else no time has passed.
        clock.setGameTime(now);
        husk.discard();
        leave(patch);
        return seen;
    }

    private static Stormed stormAndPunch(ServerPlayerPatch patch, Mob husk, int waits) {
        LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(husk, LivingEntityPatch.class);
        AnimationAccessor<? extends AttackAnimation> punch = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        int blows = 0;
        double aboveTheFloor = 0.0;
        boolean bounced = false;
        boolean laidDown = false;
        int pressedAt = 0;
        double from = patch.getOriginal().distanceTo(husk);
        int freeAt = -1;
        boolean punches = false;
        boolean punched = false;
        int diedOf = 0;
        boolean storms = waits == LEAPS_AT_ONCE;
        int sinceTheKnee = -1;
        if (storms) {
            SpecialMoves.start(patch, SpecialMove.CHASE_STORM);
        } else {
            patch.playAnimationSynchronized(SorceryStyleHits.of(FightingStyle.FOLDING).sprint(), 0.0F);
        }
        // Within one test the clock of the world stands still, and the hold on the enemy counts by it.
        ServerLevelData clock = (ServerLevelData) husk.level().getLevelData();
        for (int tick = 0; tick < 3 * MORE_TICKS_THAN_ANY_CLIP && !punched && !husk.isRemoved(); tick++) {
            clock.setGameTime(clock.getGameTime() + 1L);
            float health = husk.getHealth();
            patch.preTick();
            if (!punches && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            if (!storms) {
                sinceTheKnee += sinceTheKnee >= 0 || husk.getHealth() < health ? 1 : 0;
                storms = sinceTheKnee >= waits && press(patch);
                pressedAt = tick;
                from = patch.getOriginal().distanceTo(husk);
            } else if (husk.getHealth() < health) {
                aboveTheFloor = blows == 0 ? patch.getOriginal().getY() - husk.getY() : aboveTheFloor;
                blows += punches ? 0 : 1;
                punched = punches;
            }
            diedOf = diedOf == 0 && husk.isDeadOrDying() ? blows : diedOf;
            if (!punches && blows == 8 && patch.getEntityState().canBasicAttack()) {
                patch.playAnimationInstantly(punch);
                punches = true;
            }
            EventHooks.fireEntityTickPre(husk);
            husk.tick();
            EventHooks.fireEntityTickPost(husk);
            bounced |= plays(hurt, SorcerySpecials.BOUNCED);
            laidDown |= Stuns.isKnockedDown(husk);
            if (freeAt < 0 && (blows > 0 || sinceTheKnee >= 0) && !TrainingDummy.isStunned(husk)) {
                freeAt = tick - pressedAt;
            }
        }
        return new Stormed(from, freeAt, blows, aboveTheFloor, bounced, laidDown, punched, diedOf);
    }

    private static final int NEVER = -1;
    /** The tick in which he stands again after the flip. */
    private static final int LANDED = 21;
    /** The key is down when he pushes off. */
    private static final int BEFORE = -2;
    /** From here he pushes off, backwards to the beginning of the runway, and forward again to its end. */
    private static final Vec3 PUSHES_OFF = SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 6.0);

    /**
     * What came of a push off the enemy. The places are blocks along the runway, from where he pushed off.
     *
     * @param rushedAt the tick in which the rush began, 0 without one
     * @param apart    blocks between the two when its fist met him
     * @param went the rush up to the enemy, tick by tick: seconds in the clip, his place, the enemy's
     */
    private record Rushed(boolean far, boolean rushed, boolean missed, double flippedTo, double end, double toHisRight, boolean thrown,
                          boolean freeBefore, int blows, float focusLeft, double fell, int rushedAt, double apart, List<String> went) {}

    /** What the enemy does while the Trickster gathers for the rush. */
    private enum Meanwhile { STAYS, WALKS_AWAY }

    /**
     * With the energy key and enough Focus for two leaps the push-off goes five blocks back, and the rush carries him past the
     * enemy, who flies off to the side. It takes two thirds of the Focus. Without the key, with less Focus and before Mastery there is none.
     */
    @GameTest(template = "empty")
    public static void withEnoughFocusTheLongRushFollowsThePushOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 18, null);
        Rushed full = pushOff(helper, StyleStep.MASTERY, 1.0F, true, Meanwhile.STAYS);
        if (!full.far() || !full.rushed() || full.missed() || full.flippedTo() > -4.3 || full.flippedTo() < -5.7 || full.end() < 4.5 || full.end() > 9.5
                || full.toHisRight() < 1.0 || !full.thrown() || full.freeBefore() || full.blows() != 2 || Math.abs(full.focusLeft() - 1.0F / 3.0F) > 0.002F) {
            wrong.add("a full Focus: " + full);
        }
        Rushed little = pushOff(helper, StyleStep.MASTERY, 0.5F, true, Meanwhile.STAYS);
        if (little.far() || little.rushed() || little.blows() != 1 || Math.abs(little.focusLeft() - 0.5F + 1.0F / 3.0F) > 0.002F) {
            wrong.add("half a Focus: " + little);
        }
        Rushed plain = pushOff(helper, StyleStep.MASTERY, 1.0F, false, Meanwhile.STAYS);
        if (plain.far() || plain.rushed() || plain.blows() != 1) {
            wrong.add("without the key: " + plain);
        }
        Rushed early = pushOff(helper, StyleStep.RHYTHM, 1.0F, true, Meanwhile.STAYS);
        if (early.far() || early.rushed() || early.blows() != 1 || early.focusLeft() < 1.0F) {
            wrong.add("before Mastery: " + early);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 18, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Focus pressed in the middle of the flip, after a plain kick, and here both go where their ways take them: he comes back at him from four blocks behind,
     * and the enemy, who would have glided on, is held, reached and thrown. The rush begins as soon as he has landed, and the fist is really at him.
     */
    @GameTest(template = "empty")
    public static void theLongRushOutOfAPlainFlipReachesHim(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 26, null);
        for (int pressedAt : new int[] {8, 10, 14, 18, 26}) {
            Rushed late = pushOff(helper, StyleStep.MASTERY, 1.0F, pressedAt, Meanwhile.STAYS);
            if (late.far() || !late.rushed() || late.missed() || late.flippedTo() < -4.7 || late.blows() != 2 || !late.thrown() || late.rushedAt() > Math.max(LANDED, pressedAt) + 2 || late.apart() > 3.0
                    || Math.abs(late.focusLeft() - 1.0F / 3.0F) > 0.002F) {
                wrong.add("pressed in tick " + pressedAt + ": " + late);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 26, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * As a Black Flash the long rush hurts him with its blow and with the energy of the Black Flash, and before it there was the kick. Neither of the
     * two has a second impact, so nothing is taken from the Focus. So it is too when Focus was pressed only in the flip.
     */
    @GameTest(template = "empty")
    public static void aLongRushThatIsABlackFlashHasNoSecondImpacts(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 26, null);
        for (int pressedAt : new int[] {BEFORE, 10}) {
            FlashBlowsGameTests.Hurts[] hurts = {null};
            int[] waiting = {-1};
            Rushed seen = pushOff(helper, StyleStep.BLACK_FLASH, 1.0F, pressedAt, (patch, husk) -> {
                ServerPlayer player = patch.getOriginal();
                patch.toEpicFightMode(false);
                FlashGauge.forget(player);
                SorceryPlayers.get(player).setFlow(1.0F);
                FlashGauge.tick(player);
                FlashGauge.tick(player);
                Rushed[] rushed = {null};
                hurts[0] = FlashBlowsGameTests.Hurts.of(husk, all -> rushed[0] = flipAndRush(patch, husk, pressedAt, Meanwhile.STAYS));
                waiting[0] = DivergentFist.waiting(player);
                patch.toVanillaMode(false);
                FlashGauge.forget(player);
                return rushed[0];
            });
            if (!seen.rushed() || seen.missed() || seen.blows() != 2 || hurts[0].energies() != 1 || waiting[0] != 0 || seen.focusLeft() < 0.998F) {
                wrong.add("pressed in tick " + pressedAt + ": " + seen + ", hurt with energy " + hurts[0].energies() + " times, second impacts on their way " + waiting[0]);
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 26, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With nobody left there he flies on, falls and slides; an edge or a wall on his way stops him. */
    @GameTest(template = "empty")
    public static void aLongRushAtNobodyRollsOnAndStopsAtEdgesAndWalls(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 22, null);
        Rushed free = pushOff(helper, StyleStep.MASTERY, 1.0F, true, Meanwhile.WALKS_AWAY);
        if (!free.rushed() || !free.missed() || free.blows() != 1 || free.end() < 10.0 || free.end() > 15.0) {
            wrong.add("nobody there: " + free);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 22, null);
        // The last floor block ends 3.5 blocks after the place where he pushed off, and his feet are 0.3 to each side.
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 9, null);
        Rushed edge = pushOff(helper, StyleStep.MASTERY, 1.0F, true, Meanwhile.WALKS_AWAY);
        if (!edge.rushed() || edge.end() < 1.5 || edge.end() > 3.85 || edge.fell() > 0.1) {
            wrong.add("at an edge: " + edge);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 9, null);
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 18, 10);
        Rushed wall = pushOff(helper, StyleStep.MASTERY, 1.0F, true, Meanwhile.WALKS_AWAY);
        if (!wall.rushed() || wall.end() < 2.0 || wall.end() > 3.3) {
            wrong.add("at a wall: " + wall);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 18, 10);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static Rushed pushOff(GameTestHelper helper, StyleStep step, float focus, boolean energy, Meanwhile meanwhile) {
        return pushOff(helper, step, focus, energy ? BEFORE : NEVER, meanwhile);
    }

    /** @param pressedAt the tick of the flip in which the energy key goes down */
    private static Rushed pushOff(GameTestHelper helper, StyleStep step, float focus, int pressedAt, Meanwhile meanwhile) {
        return pushOff(helper, step, focus, pressedAt, (patch, husk) -> flipAndRush(patch, husk, pressedAt, meanwhile));
    }

    private static Rushed pushOff(GameTestHelper helper, StyleStep step, float focus, int pressedAt, BiFunction<ServerPlayerPatch, Mob, Rushed> does) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_rush");
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setStyleStep(step);
        SorceryPlayers.get(player).setFocus(focus);
        TestPlayers.letTheEnergyKeyGo(player);
        FocusCharge.setKeyHeld(player, pressedAt == BEFORE);
        player.setPos(PUSHES_OFF);
        patch.preTick();
        Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        husk.setHealth(400.0F);
        husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.0);
        husk.setPos(PUSHES_OFF.add(0.0, 0.0, NEAR));
        husk.setOnGround(true);
        Rushed seen = SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_OFF,
            () -> SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_OFF_FAR, () -> does.apply(patch, husk)));
        husk.discard();
        leave(patch);
        return seen;
    }

    private static Rushed flipAndRush(ServerPlayerPatch patch, Mob husk, int pressedAt, Meanwhile meanwhile) {
        ServerPlayer player = patch.getOriginal();
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        boolean far = false;
        boolean rushed = false;
        boolean missed = false;
        double flippedTo = 0.0;
        double lowest = player.getY();
        boolean thrown = false;
        boolean freeBefore = false;
        int blows = 0;
        int rushedAt = 0;
        double apart = -1.0;
        List<String> went = new ArrayList<>();
        SpecialMoves.start(patch, SpecialMove.CHASE_OFF);
        for (int tick = 0; tick < 2 * MORE_TICKS_THAN_ANY_CLIP; tick++) {
            float health = husk.getHealth();
            if (tick == pressedAt) {
                FocusCharge.setKeyHeld(player, true);
            }
            patch.preTick();
            if (playing.getRealAnimation().get() instanceof PhasedClip && playing.getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            blows += husk.getHealth() < health ? 1 : 0;
            far |= plays(patch, SorcerySpecials.CHASE_OFF_FAR);
            rushed |= plays(patch, SorcerySpecials.CHASE_RUSH);
            rushedAt = rushed && rushedAt == 0 ? tick : rushedAt;
            apart = blows == 2 && apart < 0.0 ? husk.position().subtract(player.position()).horizontalDistance() : apart;
            missed |= plays(patch, SorcerySpecials.CHASE_RUSH_MISS);
            if (plays(patch, SorcerySpecials.CHASE_RUSH) && blows == 1) {
                went.add(String.format(Locale.ROOT, "%.2f: %.1f/%.1f", playing.getElapsedTime(), player.getZ() - PUSHES_OFF.z, husk.getZ() - PUSHES_OFF.z));
            }
            if (rushed && !missed && blows == 1 && meanwhile == Meanwhile.WALKS_AWAY) {
                husk.setPos(PUSHES_OFF.add(8.0, 0.0, 0.0));
                husk.setNoGravity(true);
            }
            EventHooks.fireEntityTickPre(husk);
            husk.tick();
            EventHooks.fireEntityTickPost(husk);
            flippedTo = Math.min(flippedTo, player.getZ() - PUSHES_OFF.z);
            lowest = Math.min(lowest, player.getY());
            thrown |= blows == 2 && Stuns.isKnockedDown(husk);
            freeBefore |= far && blows == 1 && meanwhile == Meanwhile.STAYS && !TrainingDummy.isStunned(husk);
        }
        // He looks along +z, so his right is -x.
        return new Rushed(far, rushed, missed, flippedTo, player.getZ() - PUSHES_OFF.z, PUSHES_OFF.x - husk.getX(), thrown, freeBefore, blows,
            SorceryPlayers.get(player).getFocus(), PUSHES_OFF.y - lowest, rushedAt, apart, went);
    }

    /** Where the slow chases are played. They take seconds, so they keep away from the places of the tests that take one tick. */
    private static final Vec3 OWN_FIELD = new Vec3(24.5, 100.0, 24.5);
    private static final Vec3 FIELD_OF_THE_HEADBUTT = new Vec3(56.5, 100.0, 24.5);
    /** The key is pressed when only this much is left of the time in which it gives a leap. */
    private static final float AT_THE_LAST_MOMENT = 0.15F;
    /** After the hit that opens the chase: late in the pause after it, which may be shorter than the time the key gives a leap. */
    private static final int LATE_IN_THE_PAUSE = 13;

    /**
     * A whole chase out of the third hit of the series, in real time, every leap as late as it can be: the enemy
     * is stunned from that hit to the last kick without a gap ({@code combat/rules/HoldStun}), and free after it.
     */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void aSlowChaseHoldsHimFromTheFirstKickToTheLast(GameTestHelper helper) {
        slowly(helper, "sorcery_test_chase_slow", OWN_FIELD, 2, List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN), true);
    }

    /** The last hit opens the headbutt instead of a leap. He is held through its wind-up as well, and it ends the chase. Without energy: with it he is not thrown. */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void aLateHeadbuttFindsHimStillHeld(GameTestHelper helper) {
        slowly(helper, "sorcery_test_headbutt_slow", FIELD_OF_THE_HEADBUTT, 3, List.of(SpecialMove.CHASE_HEADBUTT), false);
    }

    /**
     * @param opener the hit of the series that opens the chase, counted from 0
     * @param pays   he holds the energy key from there on
     */
    private static void slowly(GameTestHelper helper, String name, Vec3 place, int opener, List<SpecialMove> leaps, boolean pays) {
        ServerPlayerPatch patch = mahito(helper, name);
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
        ChunkPos field = new ChunkPos(BlockPos.containing(place));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        // A husk does not burn in the sun.
        Mob husk = EntityType.HUSK.create(helper.getLevel());
        husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        husk.setHealth(400.0F);
        husk.setNoAi(true);
        husk.setNoGravity(true);
        husk.setPersistenceRequired();
        husk.setPos(place.x, place.y, place.z + NEAR);
        helper.assertTrue(helper.getLevel().addFreshEntity(husk), "the husk could not be put into the world");

        List<AnimationAccessor<? extends StaticAnimation>> clips = new ArrayList<>();
        clips.add(SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(opener));
        for (SpecialMove leap : leaps) {
            clips.add(SpecialClips.firstOf(leap));
        }
        ChaseState chase = player.getData(SorceryAttachments.CHASE);
        List<String> story = new ArrayList<>();
        int[] tick = {0};
        int[] landed = {0};
        int[] opened = {0};
        int[] freeSince = {0};
        Runnable end = () -> {
            husk.discard();
            helper.getLevel().setChunkForced(field.x, field.z, false);
            leave(patch);
        };
        helper.onEachTick(() -> {
            // Somebody in a chunk that has only just been loaded does not tick yet, and no stun of his runs.
            if (husk.isRemoved() || !helper.getLevel().isPositionEntityTicking(husk.blockPosition())) {
                return;
            }
            tick[0]++;
            // The stand-in does not travel with his clips, so the enemy is not pushed away from him either.
            player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
            husk.setPos(place.x, place.y, place.z + NEAR);
            husk.setDeltaMovement(Vec3.ZERO);
            boolean stunned = TrainingDummy.isStunned(husk);
            if (landed[0] == clips.size()) {
                freeSince[0] = stunned ? 0 : freeSince[0] + 1;
                if (freeSince[0] > 10) {
                    end.run();
                    helper.succeed();
                }
                return;
            }
            String wrong = null;
            if (landed[0] > 0 && !stunned) {
                wrong = "free after blow " + landed[0];
            }
            if (tick[0] == 10) {
                // The opening punch is plain, so that the whole Focus is there for the leaps.
                TestPlayers.letTheEnergyKeyGo(player);
                patch.preTick();
                patch.playAnimationInstantly(clips.get(0));
            } else if (tick[0] > 10) {
                boolean open = chase.next() != null;
                if (open) {
                    AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                    float left = playing.getRealAnimation().get().getTotalTime() - playing.getElapsedTime();
                    boolean late = landed[0] == 1 ? tick[0] - opened[0] >= LATE_IN_THE_PAUSE : left <= AT_THE_LAST_MOMENT;
                    if (late && press(patch)) {
                        story.add("leap at " + tick[0]);
                        open = false;
                    }
                }
                boolean mayLand = !open;
                tick(patch);
                // Whoever is thrown is out of reach: nothing opens, and the chase is forgotten a little later.
                if (mayLand && (chase.next() != null || chase.isOver() || Stuns.isKnockedDown(husk))) {
                    if (landed[0] == 0 && pays) {
                        // From the punch that landed on he holds the energy key: each leap asks for itself.
                        // A moment after the punch, not at its touch: that would be the timed hit (TimedHitGameTests).
                        TimedHit.letTheWindowPass(player);
                        FocusCharge.setKeyHeld(player, true);
                    }
                    landed[0]++;
                    opened[0] = tick[0];
                    story.add("blow " + landed[0] + " at " + tick[0]);
                    if (chase.isOver() && landed[0] < clips.size()) {
                        wrong = "the chase was over after blow " + landed[0];
                    }
                } else if (mayLand && !plays(patch, clips.get(landed[0]))) {
                    wrong = "blow " + (landed[0] + 1) + " did not come";
                }
            }
            if (wrong != null) {
                end.run();
                helper.fail(wrong + ", tick " + tick[0] + ": " + story);
            }
        });
    }

    /** Too little is as good as nothing, also with the key held at Mastery. */
    @GameTest(template = "empty")
    public static void withTooLittleFocusOnlyOneLeapFollows(GameTestHelper helper) {
        // Less than a leap's third also after the punch and the leap, which are plain and fill the Focus a little.
        String wrong = onlyOnePlainLeap(helper, StyleStep.MASTERY, 0.1F, true);
        helper.assertTrue(wrong.isEmpty(), wrong);
        helper.succeed();
    }

    /** The author's rule: before Mastery he has the plain leaps only, whatever the key and the Focus say. */
    @GameTest(template = "empty")
    public static void beforeMasteryOnlyOnePlainLeapFollows(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (StyleStep step : List.of(StyleStep.LAG, StyleStep.ECHO, StyleStep.RHYTHM)) {
            wrong.add(onlyOnePlainLeap(helper, step, 1.0F, true));
        }
        wrong.removeIf(String::isEmpty);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A plain punch lands and the leap follows. The leap has to be plain: it takes nothing and sends nothing, the enemy
     * keeps his feet, and no second leap opens. Says what is wrong, or nothing.
     */
    private static String onlyOnePlainLeap(GameTestHelper helper, StyleStep step, float focus, boolean energyKey) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_one");
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(step);
        data.setFocus(focus);
        TestPlayers.letTheEnergyKeyGo(player);
        Mob zombie = toughZombie(helper);
        LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        ChaseState chase = player.getData(SorceryAttachments.CHASE);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        boolean punched = hitLands(patch, hit, zombie);
        FocusCharge.setKeyHeld(player, energyKey);
        boolean leapt = punched && pressUntilItLeaps(patch, hit) && plays(patch, SorcerySpecials.CHASE_FORWARD);
        float before = zombie.getHealth();
        boolean second = false;
        boolean lies = false;
        tick(patch);
        while (plays(patch, SorcerySpecials.CHASE_FORWARD) && patch.getEntityState().inaction()) {
            tick(patch);
            second |= chase.next() != null;
            // Before Rhythm nothing at all may start before the next punch may.
            second |= !step.isAtLeast(StyleStep.RHYTHM) && patch.getEntityState().inaction() && press(patch);
            lies |= plays(hurt, SorcerySpecials.THROWN);
        }
        boolean landed = zombie.getHealth() < before;
        float left = data.getFocus();
        int impacts = DivergentFist.waiting(player);
        zombie.discard();
        leave(patch);
        return leapt && landed && left >= focus && impacts == 0 && !second && !lies ? ""
            : step.id() + ", a Focus of " + focus + ", key " + energyKey + ": leapt " + leapt + ", landed " + landed + ", the Focus left " + left
                + ", impacts " + impacts + ", a second leap " + second + ", the zombie lies " + lies;
    }

    /** A zombie with a raised shield that looks at the player. A stand-in player with a guard cannot be hit for real. */
    private static Mob zombieBehindAShield(GameTestHelper helper) {
        Mob zombie = toughZombie(helper);
        Vec3 place = zombie.position();
        zombie.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        zombie.startUsingItem(InteractionHand.OFF_HAND);
        // A shield protects from the sixth tick on.
        for (int tick = 0; tick < 6; tick++) {
            zombie.tick();
        }
        zombie.setPos(place);
        zombie.setDeltaMovement(Vec3.ZERO);
        zombie.setYRot(180.0F);
        zombie.setYHeadRot(180.0F);
        helper.assertTrue(zombie.isBlocking(), "the zombie does not hold its shield up");
        return zombie;
    }

    /** Behind his broken guard a player falls over as well: the guard is down, and he lies. A stand-in cannot be hit, so only that part is played. */
    @GameTest(template = "empty")
    public static void aPlayerWhoseGuardTheHeadbuttBreaksFallsOver(GameTestHelper helper) {
        ServerPlayer blocker = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_guard_falls", FightingStyle.DIVERGENT);
        ServerPlayerPatch guard = SpecialMoveGameTests.patchOf(helper, blocker);
        SorceryPlayers.get(blocker).unlockCeStep(CeStep.CE_GUARD);
        SorcererSkills.settle(blocker);
        blocker.getAbilities().invulnerable = false;
        guard.toEpicFightMode(false);
        guard.preTick();
        CeGuardSkill.announce(blocker, true);
        boolean up = guard.getSkill(SkillSlots.GUARD).requestHold(guard, null) && guard.isHoldingAny();
        SpecialEffects.staysOnTheSpot(blocker, SpecialHit.CHASE_HEADBUTT);
        guard.preTick();
        boolean holds = guard.isHoldingAny();
        boolean falls = plays(guard, SorcerySpecials.THROWN_AFTER);
        SorceryPlayers.get(blocker).reset();
        SorcererSkills.settle(blocker);
        helper.assertTrue(up && !holds && falls, "guard up before: " + up + ", after: " + holds + ", he falls: " + falls);
        helper.succeed();
    }

    /** A shield in front of him stops every ordinary hit, with the energy key held too: no health is lost, the shield stays up, and so does the Focus. */
    @GameTest(template = "empty")
    public static void aRaisedShieldStopsAnOrdinaryHit(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(FightingStyle.FOLDING).combo()) {
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_shield");
            ServerPlayer player = patch.getOriginal();
            readyToPay(player);
            FocusCharge.setKeyHeld(player, true);
            Mob zombie = zombieBehindAShield(helper);
            boolean hurt = hitLands(patch, hit, zombie);
            float focus = SorceryPlayers.get(player).getFocus();
            if (hurt || !zombie.isBlocking() || focus < 0.999F) {
                wrong.add(hit.registryName().getPath() + ": hurt " + hurt + ", shield up " + zombie.isBlocking() + ", Focus " + focus);
            }
            zombie.discard();
            TestPlayers.letTheEnergyKeyGo(player);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The headbutt that ends the series, the stomp and the last kick of the spinning top. Without a block they
     * throw the enemy away, and no leap follows. A raised shield breaks, and he keeps his place: under the headbutt he falls over
     * there, and the chase is over; the other two let him stagger for the config's time, and Leap Forward follows.
     */
    @GameTest(template = "empty")
    public static void aHeavySpecialThrowsAndBehindABrokenBlockHeKeepsHisPlace(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove blow : List.of(SpecialMove.CHASE_HEADBUTT, SpecialMove.CHASE_STOMP, SpecialMove.CHASE_TOP)) {
            for (boolean blocks : new boolean[] {false, true}) {
                ServerPlayerPatch patch = mahito(helper, "sorcery_test_heavy_special");
                ServerPlayer player = patch.getOriginal();
                readyToPay(player);
                TestPlayers.letTheEnergyKeyGo(player);
                Mob zombie = blocks ? zombieBehindAShield(helper) : toughZombie(helper);
                LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
                boolean staysUp = blocks && blow != SpecialMove.CHASE_HEADBUTT;
                float before = zombie.getHealth();
                Vec3 stood = zombie.position();
                patch.preTick();
                SpecialMoves.start(patch, blow);
                AnimationAccessor<? extends StaticAnimation> clip = SpecialClips.firstOf(blow);
                // The quick kicks of the spinning top come first. They hurt too, but the shield stops them.
                float last = before;
                int blows = 0;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !plays(hurt, SorcerySpecials.STAGGERED)
                        && !plays(hurt, SorcerySpecials.THROWN_AFTER); tick++) {
                    tick(patch);
                    blows += zombie.getHealth() < last ? 1 : 0;
                    last = zombie.getHealth();
                }
                // The leap after it has to be paid. The key before the blow would make another move of it.
                FocusCharge.setKeyHeld(player, true);
                // Until the impact is over: only then does he fly.
                for (int tick = 0; tick < Math.round(SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.CHASE_HEADBUTT) * 20.0F) + 5; tick++) {
                    tick(patch);
                }
                boolean staggers = plays(hurt, SorcerySpecials.STAGGERED);
                boolean falls = plays(hurt, SorcerySpecials.THROWN_AFTER);
                Vec3 speed = zombie.getDeltaMovement();
                SpecialMove next = pressUntilItLeaps(patch, clip) ? SpecialMoves.moveRunning(player).orElse(null) : null;
                // With no leap to follow the key gives the special out of standing.
                SpecialMove expected = staysUp ? SpecialMove.CHASE_FORWARD : SpecialRules.pick(FightingStyle.FOLDING, SpecialRules.Situation.STANDING).orElseThrow();
                String now = String.format(Locale.ROOT, "%s, blocks %s: lost %.1f in %d blows, staggers %s, falls %s, shield up %s, speed %s, then %s", blow.id(), blocks,
                    before - zombie.getHealth(), blows, staggers, falls, zombie.isBlocking(), speed, next);
                boolean right = before - zombie.getHealth() > 3.0F && !zombie.isBlocking() && next == expected
                    && (staysUp ? staggers : falls) && (!blocks || blows == 1)
                    && (blocks ? speed.horizontalDistance() < 0.01 && zombie.position().distanceTo(stood) < 0.05 : speed.z > 0.3 && speed.y > 0.1);
                if (!right) {
                    wrong.add(now);
                }
                zombie.discard();
                TestPlayers.letTheEnergyKeyGo(player);
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Whoever stands beside the place where the stomp comes down is hurt and pushed a little, a villager is not, and somebody
     * further away feels nothing. The splash alone opens no leap.
     */
    @GameTest(template = "empty")
    public static void theStompHurtsWhoeverStandsBeside(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_stomp");
        // His fists come down 0.4 blocks ahead of him, and the splash ends 2.5 blocks from there, at the edge of a body.
        Mob beside = SpecialMoveGameTests.put(helper, EntityType.HUSK, 2.4);
        Mob villager = SpecialMoveGameTests.put(helper, EntityType.VILLAGER, 2.0);
        Mob far = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 3.8);
        float villagerBefore = villager.getHealth();
        float farBefore = far.getHealth();
        float besideBefore = beside.getHealth();
        SpecialMoveGameTests.play(patch, SpecialMove.CHASE_STOMP, time -> { });
        float lost = besideBefore - beside.getHealth();
        double push = beside.getDeltaMovement().z;
        SpecialMove next = patch.getOriginal().getData(SorceryAttachments.CHASE).next();
        boolean down = Stuns.isKnockedDown(beside);
        boolean othersUnhurt = villager.getHealth() == villagerBefore && far.getHealth() == farBefore;
        List.of(beside, villager, far).forEach(Mob::discard);
        leave(patch);
        helper.assertTrue(lost > 2.0F && lost < 8.0F && push > 0.2 && !down, "beside: lost " + lost + ", pushed " + push + ", down " + down);
        helper.assertTrue(othersUnhurt, "a villager or somebody far away was hurt");
        helper.assertTrue(next == null, "the splash opened " + next);
        helper.succeed();
    }

    /**
     * The spinning top meets everybody round him, in front, behind and at his side: five quick kicks, which leave them where they
     * are, and one that drives each of them away from him. Only the nearest gets all of it and is thrown (a crowd
     * is the Powerhouse's work). Whoever stands further off feels nothing, and no leap follows.
     */
    @GameTest(template = "empty")
    public static void theSpinningTopMeetsEverybodyAndThrowsTheNearest(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_top");
        Vec3 middle = patch.getOriginal().position();
        List<Vec3> ways = List.of(new Vec3(0.0, 0.0, 1.0), new Vec3(0.0, 0.0, -1.0), new Vec3(1.0, 0.0, 0.0));
        List<Mob> round = new ArrayList<>();
        for (Vec3 way : ways) {
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
            husk.setPos(middle.add(way.scale(round.isEmpty() ? 1.0 : 1.2)));
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            husk.setHealth(200.0F);
            round.add(husk);
        }
        Mob far = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 2.6);
        float farBefore = far.getHealth();
        float[] health = {200.0F, 200.0F, 200.0F};
        int[] kicks = {0, 0, 0};
        boolean[] thrownEarly = {false};
        SpecialMoveGameTests.play(patch, SpecialMove.CHASE_TOP, time -> {
            for (int index = 0; index < round.size(); index++) {
                float now = round.get(index).getHealth();
                kicks[index] += now < health[index] ? 1 : 0;
                health[index] = now;
                thrownEarly[0] |= kicks[index] < 6 && round.get(index).getDeltaMovement().horizontalDistance() > 0.05;
            }
        });
        List<String> wrong = new ArrayList<>();
        for (int index = 0; index < round.size(); index++) {
            Vec3 speed = round.get(index).getDeltaMovement();
            boolean falls = plays(EpicFightCapabilities.getEntityPatch(round.get(index), LivingEntityPatch.class), SorcerySpecials.THROWN_AFTER);
            boolean nearest = index == 0;
            float lost = (200.0F - health[index]) / (200.0F - health[0]);
            boolean right = nearest ? falls && speed.dot(ways.get(index)) > 0.3 && speed.y > 0.1
                : !falls && speed.dot(ways.get(index)) > 0.05 && Math.abs(lost - SorceryConfig.SPECIAL.crowdShare()) < 0.1F;
            if (kicks[index] != 6 || !right) {
                wrong.add(ways.get(index) + ": " + kicks[index] + " kicks, " + lost + " of the health the nearest lost, down " + falls + ", speed " + speed);
            }
        }
        boolean farUnhurt = far.getHealth() == farBefore;
        SpecialMove next = patch.getOriginal().getData(SorceryAttachments.CHASE).next();
        round.forEach(Mob::discard);
        far.discard();
        leave(patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(!thrownEarly[0] && farUnhurt && next == null, "thrown by a quick kick: " + thrownEarly[0] + ", far away unhurt: " + farUnhurt + ", next leap: " + next);
        helper.succeed();
    }

    /**
     * In a crowd only the nearest enemy gets the stomp in full. A second one under the fists and one beside them lose only the
     * config's share of what each would alone, stagger shorter and keep their feet (a crowd is the Powerhouse's work).
     */
    @GameTest(template = "empty")
    public static void theStompIsWeakerInACrowd(GameTestHelper helper) {
        // His fists come down 0.4 blocks ahead: the first two stand under them, the third in the splash.
        List<Vec3> places = List.of(new Vec3(0.0, 0.0, 1.0), new Vec3(0.9, 0.0, 0.4), new Vec3(0.0, 0.0, 2.4));
        List<Stomped> alone = places.stream().map(place -> stompAt(helper, List.of(place)).getFirst()).toList();
        List<Stomped> together = stompAt(helper, places);
        boolean right = together.get(0).down() && Math.abs(together.get(0).lost() / alone.get(0).lost() - 1.0F) < 0.05F;
        for (int index = 1; index < places.size(); index++) {
            Stomped one = alone.get(index);
            Stomped amongOthers = together.get(index);
            // The armor of a husk takes a little more of a weak hit than of a strong one.
            right &= Math.abs(amongOthers.lost() / one.lost() - SorceryConfig.SPECIAL.crowdShare()) < 0.1F && !amongOthers.down()
                && amongOthers.stunTicks() > 0 && amongOthers.stunTicks() < one.stunTicks();
        }
        helper.assertTrue(right, "alone: " + alone + "; together: " + together);
        helper.succeed();
    }

    /** What a stomp has done to somebody: health, the ticks he is stunned or lies, and whether he lies. */
    private record Stomped(float lost, int stunTicks, boolean down) {}

    /** Stomps with a husk at each of these places, seen from the player, who looks along z. */
    private static List<Stomped> stompAt(GameTestHelper helper, List<Vec3> places) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_stomp_crowd");
        Vec3 middle = patch.getOriginal().position();
        List<Mob> husks = new ArrayList<>();
        for (Vec3 place : places) {
            Mob husk = SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0);
            husk.setPos(middle.add(place));
            husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
            husk.setHealth(200.0F);
            husks.add(husk);
        }
        SpecialMoveGameTests.play(patch, SpecialMove.CHASE_STOMP, time -> { });
        List<Stomped> stomped = husks.stream().map(husk -> new Stomped(200.0F - husk.getHealth(), HoldStun.stunLeft(husk), Stuns.isKnockedDown(husk))).toList();
        husks.forEach(Mob::discard);
        leave(patch);
        return stomped;
    }

    /** His special in the air, as in the other styles. A hit in the air that has just landed gives the storm of kicks as before. */
    @GameTest(template = "empty")
    public static void theStompIsTheSpecialInTheAir(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_stomp_key");
        ServerPlayer player = patch.getOriginal();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 6, null);
        // The air hit first, on the floor: a stand-in does not fly.
        Mob zombie = toughZombie(helper);
        boolean landed = hitLands(patch, SorceryStyleHits.of(FightingStyle.FOLDING).air(), zombie);
        Vec3 stood = player.position();
        hangs(player, stood.add(0.0, 1.2, 0.0));
        Optional<SpecialMove> afterTheHit = SpecialPress.moveNow(patch);
        zombie.discard();
        player.setPos(stood);
        player.setOnGround(true);
        leave(patch);
        // Somebody else: the first one is still in the clip of his hit.
        patch = mahito(helper, "sorcery_test_stomp_press");
        player = patch.getOriginal();
        patch.preTick();
        hangs(player, SpecialMoveGameTests.RUNWAY.add(0.0, 1.2, 0.0));
        boolean pressed = press(patch);
        Optional<SpecialMove> begun = SpecialMoves.moveRunning(player);
        player.setPos(stood);
        player.setOnGround(true);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 6, null);
        leave(patch);
        helper.assertTrue(landed && afterTheHit.equals(Optional.of(SpecialMove.CHASE_STORM)), "a hit in the air that landed " + landed + " gives " + afterTheHit);
        helper.assertTrue(pressed && begun.equals(Optional.of(SpecialMove.CHASE_STOMP)), "in the air the key gives " + begun);
        helper.succeed();
    }

    private static void hangs(ServerPlayer player, Vec3 place) {
        player.setPos(place);
        player.setOnGround(false);
    }

    /**
     * One stomp out of the air, with its way.
     *
     * @param rose    blocks he went up from where he pressed the key
     * @param ahead   blocks he went ahead before he fell, and
     * @param slid    while he fell
     * @param tick    in which he was down; -1 = never
     * @param struck  the tick in which the enemy was hurt; -1 = never
     * @param counts  blocks of the fall that count, when the floor stops him
     */
    private record Stomp(double rose, double ahead, double slid, int tick, int struck, float counts) {}

    /** @param away how far away a husk stands; 0 = nobody */
    private static Stomp stompsFrom(GameTestHelper helper, double height, float fallen, double away) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_stomp_height");
        ServerPlayer player = patch.getOriginal();
        Mob husk = away > 0.0 ? SpecialMoveGameTests.put(helper, EntityType.HUSK, 0.0) : null;
        if (husk != null) {
            husk.setPos(SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, away));
            husk.setOnGround(true);
        }
        float health = husk == null ? 0.0F : husk.getHealth();
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        Vec3 pressed = SpecialMoveGameTests.RUNWAY.add(0.0, height, 0.0);
        hangs(player, pressed);
        player.fallDistance = fallen;
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        // The highest place, where he was when he began to fall, and the two ticks.
        double[] top = {pressed.y, pressed.z};
        int[] ticks = {0, -1, -1};
        float[] counts = {-1.0F};
        SpecialMoveGameTests.withItsWay(SorcerySpecials.CHASE_STOMP, () -> {
            SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
            SpecialMoveGameTests.play(patch, SpecialMove.CHASE_STOMP, time -> {
                ticks[0]++;
                if (!(playing.getRealAnimation().get() instanceof SpecialAnimation clip) || ticks[1] >= 0 && ticks[2] >= 0) {
                    return;
                }
                double before = player.getY();
                traveller.go(patch, clip);
                if (player.getY() >= before && ticks[1] < 0) {
                    top[0] = Math.max(top[0], player.getY());
                    top[1] = player.getZ();
                } else {
                    player.fallDistance += (float) Math.max(0.0, before - player.getY());
                }
                if (ticks[1] < 0 && player.onGround()) {
                    ticks[1] = ticks[0];
                    LivingFallEvent fall = new LivingFallEvent(player, player.fallDistance, 1.0F);
                    NeoForge.EVENT_BUS.post(fall);
                    counts[0] = fall.getDistance();
                }
                if (husk != null && ticks[2] < 0 && husk.getHealth() < health) {
                    ticks[2] = ticks[0];
                }
            });
            return true;
        });
        double slid = player.getZ() - top[1];
        if (husk != null) {
            husk.discard();
        }
        player.resetFallDistance();
        leave(patch);
        return new Stomp(top[0] - pressed.y, top[1] - pressed.z, slid, ticks[1], ticks[2], counts[0]);
    }

    /**
     * Out of any height a hop of 1.5 blocks and down onto the enemy, in front of whom he lands; also just before he would have landed, and
     * under a ceiling only as far as there is room. He goes ahead before he falls and not while he does.
     */
    @GameTest(template = "empty")
    public static void theStompHopsUpOutOfAnyHeightAndComesDown(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        for (double height : new double[] {0.4, 1.25, 9.0}) {
            Stomp seen = stompsFrom(helper, height, 0.0F, 2.6);
            boolean soon = seen.tick() > 0 && seen.tick() <= (height < 2.0 ? 19 : 23);
            if (seen.rose() < 1.4 || seen.rose() > 1.65 || Math.abs(seen.ahead() - 1.36) > 0.15 || Math.abs(seen.slid()) > 0.15 || !soon
                    || seen.struck() < seen.tick() || seen.struck() > seen.tick() + 3) {
                wrong.add("from " + height + " blocks: " + seen);
            }
        }
        // Three blocks of air above the floor: his head has 0.8 to rise.
        BlockPos ceiling = BlockPos.containing(SpecialMoveGameTests.RUNWAY).above(3);
        BlockPos.betweenClosed(ceiling.offset(-1, 0, -1), ceiling.offset(1, 0, 3)).forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.STONE.defaultBlockState()));
        Stomp low = stompsFrom(helper, 0.4, 0.0F, 0.0);
        BlockPos.betweenClosed(ceiling.offset(-1, 0, -1), ceiling.offset(1, 0, 3)).forEach(at -> helper.getLevel().setBlockAndUpdate(at, Blocks.AIR.defaultBlockState()));
        if (low.rose() < 0.4 || low.rose() > 0.85 || low.tick() < 0) {
            wrong.add("under a ceiling: " + low);
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The hop is his own and does not hurt him. What he had fallen before it still counts, or the stomp would be a way to survive any fall. */
    @GameTest(template = "empty")
    public static void theFallBeforeTheStompStillCounts(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 6, null);
        Stomp jump = stompsFrom(helper, 1.25, 0.0F, 0.0);
        Stomp tower = stompsFrom(helper, 1.25, 20.0F, 0.0);
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 6, null);
        helper.assertTrue(jump.counts() >= 0.0F && jump.counts() < 2.0F, "out of a jump the fall counts " + jump);
        helper.assertTrue(tower.counts() > 19.0F && tower.counts() < 22.0F, "after twenty blocks the fall counts " + tower);
        helper.succeed();
    }

    /** Out of a run the slow leap is a clip of its own, which goes further. The chase goes on out of it as well. */
    @GameTest(template = "empty")
    public static void theLeapOutOfARunOpensTheChaseToo(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_run");
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
        Mob zombie = toughZombie(helper);
        beginsTheChaseOutOfARun(patch);
        boolean fromTheRun = SpecialMoveGameTests.runsWith(patch, SorcerySpecials.CHASE_RUN, SpecialPhases.CHASE_RUN);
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

    /** He misses clumsily, each leap with an ending of its own; and whichever leap it was, the chase is over. */
    @GameTest(template = "empty")
    public static void aLeapAtNobodyEndsTheChase(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove leap : SpecialMove.values()) {
            if (!leap.isLeap()) {
                continue;
            }
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_miss");
            boolean[] past = {false};
            SpecialMoveGameTests.play(patch, leap, time -> past[0] |= SpecialClips.missOf(leap, false, false).filter(miss -> plays(patch, miss.clip())).isPresent());
            // The leap off the enemy carries him back all the same.
            boolean expected = leap != SpecialMove.CHASE_OFF;
            ChaseState chase = patch.getOriginal().getData(SorceryAttachments.CHASE);
            if (past[0] != expected || !chase.isOver() || chase.next() != null) {
                wrong.add(leap + ": its own ending " + past[0] + ", over " + chase.isOver() + ", next " + chase.next());
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever misses out of a run loses his balance. After the leap from standing he flies past as before. */
    @GameTest(template = "empty")
    public static void aLeapOutOfARunAtNobodyThrowsHimOffBalance(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_run_miss");
        beginsTheChaseOutOfARun(patch);
        boolean[] seen = {false, false};
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
            tick(patch);
            seen[0] |= plays(patch, SorcerySpecials.CHASE_RUN_MISS);
            seen[1] |= plays(patch, SorcerySpecials.CHASE_MISS);
        }
        patch.getOriginal().setSprinting(false);
        leave(patch);
        helper.assertTrue(seen[0] && !seen[1], "off balance: " + seen[0] + ", flies past: " + seen[1]);
        helper.succeed();
    }

    static void beginsTheChaseOutOfARun(ServerPlayerPatch patch) {
        patch.getOriginal().setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            patch.preTick();
            patch.preTickServer();
        }
        SpecialMoves.start(patch, SpecialMove.CHASE_START);
    }

    /** Somebody's blow ends the chase; a fall and thorns do not. */
    @GameTest(template = "empty")
    public static void aBlowTakenEndsTheChase(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_hurt");
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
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
    // The three with a movement key
    // =====================================================================

    /** A floor under the place of the tests, which hangs in the air; {@code floor} false takes it away again, wherever the player has got to. */
    static void floor(ServerPlayerPatch patch, boolean floor) {
        BlockPos under = BlockPos.containing(SpecialMoveGameTests.FIELD).below();
        for (BlockPos at : BlockPos.betweenClosed(under.offset(-3, 0, -4), under.offset(3, 0, 4))) {
            patch.getOriginal().level().setBlockAndUpdate(at, (floor ? Blocks.STONE : Blocks.AIR).defaultBlockState());
        }
    }

    /** Which clip the key gives after the first combo hit on this kind of enemy. The slot has to show that move just before. */
    private static String leapOf(GameTestHelper helper, EntityType<? extends Mob> type, ChaseRules.Held held) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_keys");
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        Mob target = SpecialMoveGameTests.put(helper, type, NEAR);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200.0);
        target.setHealth(200.0F);
        boolean landed = hitLands(patch, hit, target);
        SpecialMove shown = SpecialPress.moveShown(patch, held).orElse(null);
        String got = !landed ? "the hit did not land" : !pressUntilItLeaps(patch, hit, held) ? "nothing"
            : patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName().getPath();
        boolean leftSide = shown == SpecialMove.CHASE_ROUND && held == ChaseRules.Held.LEFT;
        if (landed && (shown == null || !(leftSide ? SorcerySpecials.CHASE_ROUND_LEFT : SpecialClips.firstOf(shown)).registryName().getPath().equals(got))) {
            got += ", but the slot shows " + shown;
        }
        target.discard();
        leave(patch);
        return got;
    }

    /**
     * Each key its clip; without a floor behind him, and at a spider, the leap forward in place of the way round.
     * "Sneak" gives it too: its own move, the low sweep, is put aside (combat/special/PutAside).
     */
    @GameTest(template = "empty")
    public static void aHeldKeyPicksTheLeap(GameTestHelper helper) {
        ServerPlayerPatch place = mahito(helper, "sorcery_test_chase_keys");
        List<String> got = new ArrayList<>();
        got.add(leapOf(helper, EntityType.ZOMBIE, ChaseRules.Held.RIGHT));
        floor(place, true);
        for (ChaseRules.Held held : ChaseRules.Held.values()) {
            got.add(leapOf(helper, EntityType.ZOMBIE, held));
        }
        got.add(leapOf(helper, EntityType.SPIDER, ChaseRules.Held.RIGHT));
        floor(place, false);
        List<String> expected = Stream.of(SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_ROUND_LEFT,
                SorcerySpecials.CHASE_ROUND_RIGHT, SorcerySpecials.CHASE_OFF, SorcerySpecials.CHASE_FORWARD, SorcerySpecials.CHASE_FORWARD)
            .map(clip -> clip.registryName().getPath()).toList();
        helper.assertTrue(got.equals(expected), "no floor, then the five keys, then a spider: " + got);
        helper.succeed();
    }

    /** The kick comes from behind, and at the end his body faces the enemy, without a jump in the picture. */
    @GameTest(template = "empty")
    public static void roundTheEnemyHeEndsTurnedRound(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_round");
            TestPlayers.letTheEnergyKeyGo(patch.getOriginal());
            Mob zombie = SpecialMoveGameTests.putBeforeTheSideKick(helper, EntityType.ZOMBIE);
            // He looks away from the kick, as somebody does whom the Trickster has gone round.
            zombie.setYRot(180.0F);
            zombie.setYBodyRot(180.0F);
            LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
            boolean arched = false;
            float before = zombie.getHealth();
            patch.preTick();
            SpecialMoves.start(patch, SpecialMove.CHASE_ROUND, left);
            AnimationAccessor<? extends StaticAnimation> clip = left ? SorcerySpecials.CHASE_ROUND_LEFT : SorcerySpecials.CHASE_ROUND_RIGHT;
            boolean turned = false;
            double farthest = 0.0;
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip); tick++) {
                Vec3 facedBefore = chestFaces(patch);
                float yawBefore = patch.getYRot();
                tick(patch);
                arched |= plays(hurt, SorcerySpecials.KICKED_IN_THE_BACK);
                if (plays(patch, clip) && Math.abs(Mth.wrapDegrees(patch.getYRot() - yawBefore)) > 90.0F) {
                    turned = true;
                    farthest = Math.toDegrees(Math.acos(Mth.clamp(facedBefore.dot(chestFaces(patch)), -1.0, 1.0)));
                }
            }
            // The drawing itself hardly moves the chest in that tick. Not turned back at all it would jump by half a turn.
            if (!turned || farthest > 45.0 || zombie.getHealth() >= before || !arched) {
                wrong.add(clip.registryName().getPath() + ": turned " + turned + ", the chest jumps by " + farthest
                    + ", the enemy arches his back " + arched + ", health " + before + " to " + zombie.getHealth());
            }
            zombie.discard();
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Blocks between his middle and the enemy's before he goes round: near, and where a hit of the series has left that one. */
    private static final double ROUND_FROM = 1.25;
    private static final double[] ROUND_FROM_THE_SERIES = {1.5, 2.0};

    /**
     * What came of the way round one who stands fast: where he is at the kick, how many blocks behind that one and to the side of the
     * line, how many degrees his body looks past him right after its turn and at the end, and whether the punch that follows meets him.
     */
    private record WentRound(boolean kicked, double behind, double beside, boolean turned, double looksPast, double looksPastAtTheEnd,
                             boolean punched) {

        /** All the way, the author's "full turn": on the line, and turned to him. */
        private boolean endsBehindHim() {
            return kicked && turned && Math.abs(behind - SpecialPaths.BEHIND_THE_ENEMY) < 0.25 && beside < 0.25 && looksPast <= 5.0;
        }
    }

    /**
     * After the way round his body looks at the enemy where he really is, also when that one has moved since the kick, and his next punch
     * lands (the move held him so fast that he could not turn). The player's own view is a client's
     * ({@code client/RoundCamera}, {@code combat/special/EyesOnHim}): here it is put where the body looks.
     */
    @GameTest(template = "empty")
    public static void roundTheEnemyHeLooksAtHimWhereverHeIs(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        for (boolean left : new boolean[] {false, true}) {
            for (double moves : new double[] {0.0, -0.4, 0.4}) {
                WentRound seen = goesRound(helper, left, ROUND_FROM, moves, false);
                if (!seen.endsBehindHim() || !seen.punched()) {
                    wrong.add((left ? "left" : "right") + ", he moves " + moves + ": " + seen);
                }
            }
            for (double from : ROUND_FROM_THE_SERIES) {
                WentRound seen = goesRound(helper, left, from, 0.0, false);
                if (!seen.endsBehindHim() || !seen.punched()) {
                    wrong.add((left ? "left" : "right") + ", from " + from + " blocks: " + seen);
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever is gone after the kick is still looked at where he stood last: the turn ends there, and not a part of it later. */
    @GameTest(template = "empty")
    public static void roundOneWhoDisappearsHeTurnsAsFarAsTheWayGoes(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        for (boolean left : new boolean[] {false, true}) {
            for (double moves : new double[] {0.0, -0.4, 0.4}) {
                WentRound seen = goesRound(helper, left, ROUND_FROM, moves, true);
                if (!seen.endsBehindHim() || seen.looksPastAtTheEnd() > 5.0) {
                    wrong.add((left ? "left" : "right") + ", he moves " + moves + ": " + seen);
                }
            }
        }
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * @param from  blocks between the two at the start
     * @param moves blocks to the side that the enemy goes between the kick and the turn
     * @param gone  he disappears between the two
     */
    private static WentRound goesRound(GameTestHelper helper, boolean left, double from, double moves, boolean gone) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_eyes_on_him");
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setOnGround(true);
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        patch.preTick();
        Mob husk = DropkickChaseGameTests.husk(helper, from);
        husk.setNoAi(true);
        Vec3 place = SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, from);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        AnimationAccessor<SpecialAnimation> clip = left ? SorcerySpecials.CHASE_ROUND_LEFT : SorcerySpecials.CHASE_ROUND_RIGHT;
        float health = husk.getHealth();
        boolean kicked = false;
        boolean turned = false;
        double behind = 0.0;
        double beside = 0.0;
        double looksPast = 180.0;
        SpecialMoves.start(patch, SpecialMove.CHASE_ROUND, left);
        boolean hasMoved = false;
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, clip); tick++) {
            boolean goes = playing.getAnimation().get() == clip.get() && playing.getElapsedTime() > FoldingSpecials.ROUND_KICK_ARRIVES + 0.05F;
            husk.setPos(goes ? place.add(moves, 0.0, 0.0) : place);
            husk.setDeltaMovement(Vec3.ZERO);
            if (hasMoved && gone && !husk.isRemoved()) {
                husk.discard();
            }
            hasMoved = goes;
            float yaw = patch.getYRot();
            patch.preTick();
            if (Math.abs(Mth.wrapDegrees(patch.getYRot() - yaw)) > 45.0F && !turned) {
                turned = true;
                looksPast = looksPast(patch, husk);
            }
            if (turned) {
                // The view of a player who keeps his eyes on him. Once he is free his body turns to where he looks.
                looksAt(player, husk);
            }
            if (plays(patch, clip)) {
                traveller.go(patch, clip.get());
            }
            SpecialMoves.tick(patch);
            if (!kicked && husk.getHealth() < health) {
                kicked = true;
                behind = player.getZ() - place.z;
                beside = Math.abs(player.getX() - place.x);
            }
        }
        double atTheEnd = looksPast(patch, husk);
        health = husk.getHealth();
        AnimationAccessor<? extends AttackAnimation> punch = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        husk.invulnerableTime = 0;
        patch.playAnimationInstantly(punch);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !gone && husk.getHealth() >= health; tick++) {
            husk.setPos(place.add(moves, 0.0, 0.0));
            patch.preTick();
        }
        boolean punched = husk.getHealth() < health;
        husk.discard();
        leave(patch);
        return new WentRound(kicked, behind, beside, turned, looksPast, atTheEnd, punched);
    }

    private static double looksPast(ServerPlayerPatch patch, Mob enemy) {
        return Math.abs(Mth.wrapDegrees(TurnRound.yawTo(patch.getOriginal().position(), enemy.position()) - patch.getYRot()));
    }

    private static void looksAt(ServerPlayer player, Mob enemy) {
        float yaw = TurnRound.yawTo(player.position(), enemy.position());
        player.setYRot(yaw);
        player.setYHeadRot(yaw);
    }

    /** With nobody there his leg pulls him on. His body turns in the clip of the miss then, once, and he ends as turned round as after a hit. */
    @GameTest(template = "empty")
    public static void roundNobodyHeEndsTurnedRoundToo(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_round_miss");
            readyToPay(patch.getOriginal());
            patch.preTick();
            // He starts along his view. A stand-in's view stays as it is, and Epic Fight turns his body back to it once he is free.
            float view = patch.getOriginal().getYRot();
            Vec3 viewed = Vec3.directionFromRotation(0.0F, view);
            SpecialMoves.start(patch, SpecialMove.CHASE_ROUND, left);
            AnimationAccessor<? extends StaticAnimation> clip = left ? SorcerySpecials.CHASE_ROUND_LEFT : SorcerySpecials.CHASE_ROUND_RIGHT;
            AnimationAccessor<? extends StaticAnimation> miss = left ? SorcerySpecials.CHASE_ROUND_LEFT_MISS : SorcerySpecials.CHASE_ROUND_RIGHT_MISS;
            int turns = 0;
            float turned = 0.0F;
            Vec3 faces = viewed;
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && (plays(patch, clip) || plays(patch, miss)); tick++) {
                float yaw = patch.getYRot();
                tick(patch);
                turns += Math.abs(Mth.wrapDegrees(patch.getYRot() - yaw)) > 90.0F ? 1 : 0;
                if (plays(patch, miss) && patch.getAnimator().getPlayerFor(null).getElapsedTime() < 0.8F) {
                    turned = Math.abs(Mth.wrapDegrees(patch.getYRot() - view));
                    faces = chestFaces(patch);
                }
            }
            Vec3 ends = Vec3.directionFromRotation(0.0F, view + (left ? FoldingSpecials.ROUND_TURNS : -FoldingSpecials.ROUND_TURNS));
            double drawnAway = Math.toDegrees(Math.acos(Mth.clamp(faces.dot(ends), -1.0, 1.0)));
            // Half a circle from where he looked at the start.
            if (turns != 1 || Math.abs(turned - FoldingSpecials.ROUND_TURNS) > 2.0F || drawnAway > 60.0) {
                wrong.add(miss.registryName().getPath() + ": turned " + turns + " times, stands " + turned + " degrees from his view "
                    + viewed + ", and the chest looks along " + faces);
            }
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A hit that a raised shield has stopped opens the kick from behind, for a side key and nothing else
     * (it is there for whoever hides behind his shield). After the last hit too, and then it does not wait until he is free.
     */
    @GameTest(template = "empty")
    public static void aBlockedHitOpensTheKickFromBehindForASideKey(GameTestHelper helper) {
        blockedHitOpensTheKick(helper, false);
    }

    @GameTest(template = "empty")
    public static void aBlockedLastHitOpensItBeforeHeIsFree(GameTestHelper helper) {
        blockedHitOpensTheKick(helper, true);
    }

    private static void blockedHitOpensTheKick(GameTestHelper helper, boolean last) {
        List<String> wrong = new ArrayList<>();
        for (ChaseRules.Held held : ChaseRules.Held.values()) {
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_blocked_opens");
            floor(patch, true);
            Mob zombie = zombieBehindAShield(helper);
            List<? extends AnimationAccessor<? extends AttackAnimation>> series = SorceryStyleHits.of(FightingStyle.FOLDING).combo();
            AnimationAccessor<? extends AttackAnimation> hit = last ? series.getLast() : series.getFirst();
            float before = zombie.getHealth();
            patch.preTick();
            patch.playAnimationInstantly(hit);
            // For any other key it is the special for no hit, once the pause has begun.
            SpecialMove got = (last ? pressInTheEndlag(patch, hit, held) : pressUntilItLeaps(patch, hit, held)) ? SpecialMoves.moveRunning(patch.getOriginal()).orElse(null) : null;
            boolean side = held == ChaseRules.Held.LEFT || held == ChaseRules.Held.RIGHT;
            boolean right = zombie.getHealth() == before && zombie.isBlocking()
                && (side ? got == SpecialMove.CHASE_ROUND && plays(patch, held == ChaseRules.Held.LEFT ? SorcerySpecials.CHASE_ROUND_LEFT : SorcerySpecials.CHASE_ROUND_RIGHT)
                    : got == null || got == SpecialRules.pick(FightingStyle.FOLDING, SpecialRules.Situation.STANDING).orElseThrow());
            if (!right) {
                wrong.add(held + ": lost " + (before - zombie.getHealth()) + ", shield up " + zombie.isBlocking() + ", then " + got);
            }
            zombie.discard();
            floor(patch, false);
            leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever has turned his shield towards the kick is not safe: it breaks, he staggers where he stands, and a leap may follow. Without a shield he is pushed away. */
    @GameTest(template = "empty")
    public static void theKickFromBehindGoesThroughAShield(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean left : new boolean[] {false, true}) {
            for (boolean blocks : new boolean[] {false, true}) {
                ServerPlayerPatch patch = mahito(helper, "sorcery_test_side_kick");
                readyToPay(patch.getOriginal());
                TestPlayers.letTheEnergyKeyGo(patch.getOriginal());
                Mob zombie = blocks ? zombieBehindAShield(helper) : toughZombie(helper);
                Mob place = SpecialMoveGameTests.putBeforeTheSideKick(helper, EntityType.ZOMBIE);
                Vec3 stood = place.position();
                place.discard();
                zombie.setPos(stood);
                Vec3 toHim = patch.getOriginal().position().subtract(stood);
                float turnedToHim = (float) Math.toDegrees(Mth.atan2(toHim.z, toHim.x)) - 90.0F;
                zombie.setYRot(turnedToHim);
                zombie.setYHeadRot(turnedToHim);
                LivingEntityPatch<?> hurt = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
                float before = zombie.getHealth();
                patch.preTick();
                SpecialMoves.start(patch, SpecialMove.CHASE_ROUND, left);
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && zombie.getHealth() == before; tick++) {
                    tick(patch);
                }
                // The leap after it has to be paid.
                TimedHit.letTheWindowPass(patch.getOriginal());
                FocusCharge.setKeyHeld(patch.getOriginal(), true);
                tick(patch);
                boolean staggers = plays(hurt, SorcerySpecials.STAGGERED);
                Vec3 speed = zombie.getDeltaMovement();
                boolean stays = speed.horizontalDistance() < 0.01;
                SpecialMove next = patch.getOriginal().getData(SorceryAttachments.CHASE).next();
                if (before - zombie.getHealth() < 2.0F || !staggers || zombie.isBlocking() || stays != blocks || !blocks && speed.dot(toHim) > 0.0 || next == null) {
                    wrong.add((left ? "left" : "right") + ", blocks " + blocks + ": lost " + (before - zombie.getHealth()) + ", staggers " + staggers
                        + ", shield up " + zombie.isBlocking() + ", speed " + speed + ", next " + next);
                }
                zombie.discard();
                leave(patch);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Only the very short step aside is safe. On the way round and in the turn he can be hit. */
    @GameTest(template = "empty")
    public static void theShortStepBeforeTheKickSlipsABlow(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_side_step");
        readyToPay(patch.getOriginal());
        Mob zombie = toughZombie(helper);
        List<Integer> safe = new ArrayList<>();
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.CHASE_ROUND, true);
        for (int tick = 0; tick < 20; tick++) {
            tick(patch);
            if (patch.getEntityState().attackResult(patch.getOriginal().damageSources().mobAttack(zombie)) != AttackResult.ResultType.SUCCESS) {
                safe.add(tick);
            }
        }
        zombie.discard();
        leave(patch);
        helper.assertTrue(!safe.isEmpty() && safe.size() <= 4 && safe.getLast() < 8, "safe in the ticks " + safe);
        helper.succeed();
    }

    /** Where the drawn chest looks in the world: the pose of the clip together with the direction of the body. */
    private static Vec3 chestFaces(ServerPlayerPatch patch) {
        Armature armature = patch.getArmature();
        Pose pose = patch.getAnimator().getPlayerFor(null).getCurrentPose(patch, 1.0F);
        OpenMatrix4f chest = OpenMatrix4f.mul(patch.getModelMatrix(1.0F), armature.getBoundTransformFor(pose, armature.searchJointByName("Chest")), null);
        Vec3f middle = OpenMatrix4f.transform3v(chest, new Vec3f(0.0F, 0.0F, 0.0F), null);
        Vec3f ahead = OpenMatrix4f.transform3v(chest, new Vec3f(0.0F, 0.0F, 1.0F), null);
        return new Vec3(ahead.x - middle.x, ahead.y - middle.y, ahead.z - middle.z).normalize();
    }

    /**
     * Four enemies round him: each is hit once and staggers, and nobody falls. The leg reaches those who were pushed a
     * step away as well, but nobody further off and nobody behind a wall.
     */
    @GameTest(template = "empty")
    public static void theLowSweepHitsEverybodyOnce(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_low");
        readyToPay(patch.getOriginal());
        String everybodyOnce = "[1, 1, 1, 1], somebody fell: false";
        String nobody = "[0, 0, 0, 0], somebody fell: false";
        String near = sweepAt(helper, patch, 1.1);
        int waiting = DivergentFist.waiting(patch.getOriginal());
        leave(patch);
        String aStepAway = sweepAt(helper, mahito(helper, "sorcery_test_chase_low"), 1.7);
        String tooFar = sweepAt(helper, mahito(helper, "sorcery_test_chase_low"), 2.8);

        // One block on each side of him, two high.
        BlockPos stand = patch.getOriginal().blockPosition();
        List<BlockPos> walls = Direction.Plane.HORIZONTAL.stream().map(stand::relative).flatMap(block -> Stream.of(block, block.above())).toList();
        walls.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.STONE.defaultBlockState()));
        String behindAWall = sweepAt(helper, mahito(helper, "sorcery_test_chase_low"), 1.85);
        walls.forEach(block -> helper.getLevel().setBlockAndUpdate(block, Blocks.AIR.defaultBlockState()));
        leave(patch);

        helper.assertTrue(near.equals(everybodyOnce), "close to him: " + near);
        helper.assertTrue(waiting == 1, "the Focus went into " + waiting + " of them");
        helper.assertTrue(aStepAway.equals(everybodyOnce), "1.7 blocks away: " + aStepAway);
        helper.assertTrue(tooFar.equals(nobody), "2.8 blocks away: " + tooFar);
        helper.assertTrue(behindAWall.equals(nobody), "behind a wall: " + behindAWall);
        helper.succeed();
    }

    /** Sweeps with four zombies round him, so far from him. How often was each one hit, and did one fall? */
    private static String sweepAt(GameTestHelper helper, ServerPlayerPatch patch, double away) {
        List<Mob> round = new ArrayList<>();
        for (double[] at : new double[][] {{0.0, away}, {-away, 0.0}, {0.0, -away}, {away, 0.0}}) {
            Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, at[1]);
            zombie.setPos(zombie.getX() + at[0], zombie.getY(), zombie.getZ());
            round.add(zombie);
        }
        int[] hits = new int[round.size()];
        boolean[] fell = {false};
        float[] health = new float[round.size()];
        for (int index = 0; index < health.length; index++) {
            health[index] = round.get(index).getHealth();
        }
        SpecialMoveGameTests.play(patch, SpecialMove.CHASE_LOW, time -> {
            for (int index = 0; index < health.length; index++) {
                Mob zombie = round.get(index);
                if (zombie.getHealth() < health[index]) {
                    hits[index]++;
                    health[index] = zombie.getHealth();
                }
                fell[0] |= Stuns.isKnockedDown(zombie);
            }
        });
        round.forEach(Mob::discard);
        return Arrays.toString(hits) + ", somebody fell: " + fell[0];
    }

    /** Without the energy key a full Focus is as good as none for the chase (the new rules of the Focus), also at Mastery. */
    @GameTest(template = "empty")
    public static void withoutTheEnergyKeyOnlyOnePlainLeapFollows(GameTestHelper helper) {
        String wrong = onlyOnePlainLeap(helper, StyleStep.MASTERY, 1.0F, false);
        helper.assertTrue(wrong.isEmpty(), wrong);
        helper.succeed();
    }

    /**
     * Every leap is paid for itself: one short press of the energy key
     * goes into one leap. That leap takes its third and sends its impact; the next one does not open until the key
     * is pressed again.
     */
    @GameTest(template = "empty")
    public static void aShortPressPaysForOneLeapAndTheNextAsksAgain(GameTestHelper helper) {
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_one_press");
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        TestPlayers.letTheEnergyKeyGo(player);
        readyToPay(player);
        Mob zombie = toughZombie(helper);
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
        boolean landed = hitLands(patch, hit, zombie);
        // The short press, a moment after the plain punch has landed. At its touch a short press is the timed hit
        // and gives the leap nothing; only a key that stays down pays for both.
        TimedHit.letTheWindowPass(player);
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
        boolean leapt = landed && pressUntilItLeaps(patch, hit) && plays(patch, SorcerySpecials.CHASE_FORWARD);
        float before = zombie.getHealth();
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, SorcerySpecials.CHASE_FORWARD) && zombie.getHealth() == before; tick++) {
            tick(patch);
        }
        boolean leapLanded = zombie.getHealth() < before;
        float left = data.getFocus();
        int impacts = DivergentFist.waiting(player);
        ChaseState chase = player.getData(SorceryAttachments.CHASE);
        // The press is used up: the way is open, but the second leap is not given.
        tick(patch);
        SpecialMove withoutAPress = chase.next();
        boolean stillInTheLeap = plays(patch, SorcerySpecials.CHASE_FORWARD);
        // He presses again, in time.
        FocusCharge.setKeyHeld(player, true);
        tick(patch);
        SpecialMove afterAPress = chase.next();
        zombie.discard();
        leave(patch);
        helper.assertTrue(leapt && leapLanded, "landed: " + landed + ", leapt: " + leapt + ", the leap landed: " + leapLanded);
        helper.assertTrue(Math.abs(left - 2.0F / 3.0F) < 0.002F && impacts == 1,
            "the leap with the press left " + left + " of a full Focus and sent " + impacts + " impacts");
        helper.assertTrue(withoutAPress == null, "one short press opened a second leap: " + withoutAPress);
        helper.assertTrue(stillInTheLeap && afterAPress == SpecialMove.CHASE_UP,
            "still in the leap: " + stillInTheLeap + ", after a new press the key gives: " + afterAPress);
        helper.succeed();
    }

    /**
     * The author ("press and hold"): right after a plain punch the key means two things. A tap in the
     * tick of the touch is the timed hit of Mastery and pays for the punch; if the finger stays down, the leap that
     * follows gets energy too and pays for itself. A short tap gives the leap nothing.
     */
    @GameTest(template = "empty")
    public static void aTapThatIsHeldTimesThePunchAndPaysForTheLeap(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean held : new boolean[] {true, false}) {
            String who = held ? "held" : "short";
            ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_tap_" + who);
            ServerPlayer player = patch.getOriginal();
            SorceryData data = SorceryPlayers.get(player);
            TestPlayers.letTheEnergyKeyGo(player);
            readyToPay(player);
            Mob zombie = toughZombie(helper);
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0);
            boolean landed = hitLands(patch, hit, zombie);
            float full = data.getFocus();
            float healthAtTheTouch = zombie.getHealth();
            // The key goes down in the tick of the touch.
            FocusCharge.setKeyHeld(player, true);
            if (!held) {
                FocusCharge.setKeyHeld(player, false);
            }
            float timedTook = healthAtTheTouch - zombie.getHealth();
            float afterTheTap = data.getFocus();
            boolean leapt = landed && pressUntilItLeaps(patch, hit) && plays(patch, SorcerySpecials.CHASE_FORWARD);
            float before = zombie.getHealth();
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, SorcerySpecials.CHASE_FORWARD) && zombie.getHealth() == before; tick++) {
                tick(patch);
            }
            boolean leapLanded = zombie.getHealth() < before;
            float left = data.getFocus();
            int impacts = DivergentFist.waiting(player);
            FocusCharge.setKeyHeld(player, false);
            zombie.discard();
            leave(patch);
            if (!leapt || !leapLanded) {
                wrong.add(who + ": landed " + landed + ", leapt " + leapt + ", the leap landed " + leapLanded);
                continue;
            }
            if (!(timedTook > 0.0F) || !(afterTheTap < full)) {
                wrong.add(who + ": the tap at the touch was no timed hit: it took " + timedTook + " health and left the Focus at " + afterTheTap);
            }
            if (held && (!(left < afterTheTap - 0.1F) || impacts != 1)) {
                wrong.add("held: the leap got no energy: Focus " + afterTheTap + " -> " + left + ", impacts on their way " + impacts);
            }
            if (!held && (left != afterTheTap || impacts != 0)) {
                wrong.add("short: the leap got energy from a tap that was let go: Focus " + afterTheTap + " -> " + left + ", impacts on their way " + impacts);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /** Three leaps share one full Focus: each sends an impact with a third of it. */
    @GameTest(template = "empty")
    public static void everyLeapTakesAThirdOfTheFocus(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = mahito(helper, "sorcery_test_chase_focus");
        ServerPlayer player = patch.getOriginal();
        readyToPay(player);
        Mob zombie = toughZombie(helper);
        int done = 0;
        for (SpecialMove leap : List.of(SpecialMove.CHASE_FORWARD, SpecialMove.CHASE_UP, SpecialMove.CHASE_DOWN)) {
            SpecialMoveGameTests.play(patch, leap, time -> { });
            int waiting = DivergentFist.waiting(player);
            float left = SorceryPlayers.get(player).getFocus();
            float expected = 1.0F - ++done / 3.0F;
            if (waiting != 1 || Math.abs(left - expected) > 0.002F) {
                wrong.add(leap + ": " + waiting + " impacts on their way, Focus left " + left);
            }
            // So that the next leap's impact is counted alone.
            DivergentFist.forgetAfterDeath(player);
        }
        zombie.discard();
        leave(patch);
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
