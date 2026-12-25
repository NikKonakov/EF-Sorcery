package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.runway;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Todo's hammer: the special after the last hit of his series, both hands from above (the author's pick of Dec 25). That hit
 * has thrown the enemy back, so where it matters both of them move, as in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HammerGameTests {
    private HammerGameTests() {}

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int TICKS = 90;
    private static final int LENGTH = 12;

    /**
     * What came of the last hit and the key after it.
     *
     * @param begins ticks from the last hit to the beginning of the hammer
     * @param lands  ticks from the last hit to the blow
     * @param blows  how often the enemy lost health
     * @param thrown how far the last hit has thrown him when the hammer meets him
     * @param gap    blocks between the two then
     */
    private record Seen(boolean pressed, int begins, int lands, int blows, double thrown, double gap, boolean fell, boolean energy) {}

    private static void leave(ServerPlayer player) {
        TestPlayers.letTheEnergyKeyGo(player);
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    /** Only after the last hit of the series, and only when it has landed. */
    @GameTest(template = "empty")
    public static void onlyTheLastHitThatLandedOpensTheHammer(GameTestHelper helper) {
        SorceryStyleHits.Hits hits = SorceryStyleHits.of(FightingStyle.BRACED);
        AnimationAccessor<? extends AttackAnimation> last = hits.combo().getLast();
        List<AnimationAccessor<? extends AttackAnimation>> all = List.of(hits.inEpicFightsOrder());
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<? extends AttackAnimation> hit : all) {
            ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_opens", FightingStyle.BRACED);
            ServerPlayerPatch patch = patchOf(helper, player);
            Mob zombie = ChaseGameTests.toughZombie(helper);
            boolean landed = ChaseGameTests.hitLands(patch, hit, zombie);
            boolean opened = SpecialMoves.moveNow(patch).filter(move -> move == SpecialMove.HAMMER).isPresent();
            if (!landed || opened != (hit == last)) {
                wrong.add(hit.registryName().getPath() + ": landed " + landed + ", opened the hammer " + opened);
            }
            zombie.discard();
            leave(player);
        }
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_opens", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        patch.preTick();
        patch.playAnimationInstantly(last);
        for (int tick = 0; tick < TICKS && plays(patch, last); tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
            if (SpecialMoves.moveNow(patch).filter(move -> move == SpecialMove.HAMMER).isPresent()) {
                wrong.add("a hit at nobody opened the hammer");
                break;
            }
        }
        leave(player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * He lands the last hit, waits so many ticks in the pause after it and presses the special key.
     *
     * @param step   the step of the style ladder he is on; he holds the energy key and has a full Focus from the hit on
     */
    private static Seen endsTheSeries(GameTestHelper helper, int waits, StyleStep step) {
        runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(step);
        SpecialSlot.settle(player);
        player.setPos(RUNWAY);
        Mob enemy = DropkickChaseGameTests.husk(helper, 1.2);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        TestPlayers.letTheEnergyKeyGo(player);
        patch.preTick();
        patch.playAnimationInstantly(SorceryStyleHits.of(FightingStyle.BRACED).combo().getLast());
        boolean pressed = false;
        boolean fell = false;
        int blows = 0;
        int paused = 0;
        int struck = 0;
        int begins = -1;
        int lands = -1;
        double thrown = 0.0;
        double gap = -1.0;
        for (int tick = 0; tick < TICKS && blows < 2; tick++) {
            float health = enemy.getHealth();
            patch.preTick();
            if (plays(patch, SorcerySpecials.HAMMER) && playing.getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
            if (enemy.getHealth() < health && ++blows == 1) {
                struck = tick;
                data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
                data.setFocus(1.0F);
                FocusCharge.setKeyHeld(player, true);
            }
            if (blows == 1 && !pressed && BlowPause.hasBegun(patch) && paused++ >= waits) {
                pressed = ChaseGameTests.press(patch);
                begins = pressed ? tick - struck : -1;
            }
            if (blows == 2) {
                lands = tick - struck;
                thrown = enemy.getZ() - RUNWAY.z - 1.2;
                gap = enemy.position().subtract(player.position()).horizontalDistance();
                fell = Stuns.isKnockedDown(enemy);
            } else {
                DropkickChaseGameTests.tick(enemy);
            }
        }
        boolean energy = SpecialMoves.beganWithEnergy(player);
        enemy.discard();
        // To the end of the clip: out of the middle of it the next hit of this stand-in would meet nobody.
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        leave(player);
        runway(helper, Blocks.AIR, LENGTH, null);
        return new Seen(pressed, begins, lands, blows, thrown, gap, fell, energy);
    }

    /**
     * The last hit throws the enemy three blocks back, and Todo goes after him: at once and at the end of the pause the hammer
     * still meets him, and he lies. Before Mastery it is a plain one.
     */
    @GameTest(template = "empty")
    public static void theHammerReachesWhomTheLastHitHasThrown(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (StyleStep step : List.of(StyleStep.LAG, StyleStep.MASTERY)) {
            for (int waits : new int[] {0, 7}) {
                Seen seen = endsTheSeries(helper, waits, step);
                LOGGER.info("The hammer after the last hit, {}, {} ticks later: {}", step.id(), waits, seen);
                if (!seen.pressed || seen.blows != 2 || !seen.fell || seen.thrown < 1.5 || seen.gap < 0.6 || seen.gap > 1.9
                        || seen.energy != (step == StyleStep.MASTERY)) {
                    wrong.add(step.id() + ", waits " + waits + ": " + seen);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Far from the places of the other tests: this one takes as many ticks of the game as in the game. */
    private static final Vec3 SLOW_FIELD = new Vec3(72.5, 100.0, 24.5);

    /**
     * How long somebody is held is counted by the game's clock, so here every tick is one of the game. He presses late in the
     * pause, and the enemy, thrown as far as the last hit throws him, can do nothing until the hammer meets him.
     */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void afterALatePressTheEnemyIsHeldUntilTheHammer(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_late", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        SpecialSlot.settle(player);
        ChunkPos field = new ChunkPos(BlockPos.containing(SLOW_FIELD));
        helper.getLevel().setChunkForced(field.x, field.z, true);
        helper.getLevel().getChunk(field.x, field.z);
        Mob enemy = put(helper, EntityType.HUSK, 0.0);
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        enemy.setHealth(400.0F);
        enemy.setNoAi(true);
        enemy.setNoGravity(true);
        enemy.setPersistenceRequired();
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        int[] tick = {0};
        int[] blows = {0};
        int[] paused = {0};
        boolean[] pressed = {false};
        helper.onEachTick(() -> {
            if (enemy.isRemoved()) {
                return;
            }
            // The stand-in does not travel, so the enemy comes to where Todo would have got to.
            boolean arrives = plays(patch, SorcerySpecials.HAMMER) && playing.getElapsedTime() > 0.40F;
            player.moveTo(SLOW_FIELD.x, SLOW_FIELD.y, SLOW_FIELD.z, 0.0F, 0.0F);
            enemy.setPos(SLOW_FIELD.add(0.0, 0.0, blows[0] == 0 ? 1.2 : arrives ? 1.0 : 4.2));
            enemy.setDeltaMovement(Vec3.ZERO);
            String wrong = blows[0] == 1 && !TrainingDummy.isStunned(enemy) ? "he is free before the hammer" : null;
            float health = enemy.getHealth();
            if (++tick[0] == 10) {
                patch.preTick();
                patch.playAnimationInstantly(SorceryStyleHits.of(FightingStyle.BRACED).combo().getLast());
            } else if (tick[0] > 10) {
                if (blows[0] == 1 && !pressed[0] && BlowPause.hasBegun(patch) && paused[0]++ >= 7) {
                    pressed[0] = ChaseGameTests.press(patch);
                }
                patch.preTick();
                SpecialMoves.tick(patch);
                blows[0] += enemy.getHealth() < health ? 1 : 0;
            }
            boolean done = blows[0] == 2;
            wrong = done && !(pressed[0] && Stuns.isKnockedDown(enemy)) ? "he does not lie" : tick[0] > 120 ? "no second blow" : wrong;
            if (wrong != null || done) {
                enemy.discard();
                helper.getLevel().setChunkForced(field.x, field.z, false);
                leave(player);
                if (wrong != null) {
                    helper.fail(wrong + ", tick " + tick[0] + ", blows " + blows[0] + ", pressed " + pressed[0]);
                }
                helper.succeed();
            }
        });
    }

    /** Whoever is under the fists gets all of it, whoever stands close by a small part; a villager and one further off get nothing. */
    @GameTest(template = "empty")
    public static void theHammerHurtsThoseCloseByLess(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_around", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        Mob under = put(helper, EntityType.HUSK, 1.0);
        Mob beside = put(helper, EntityType.HUSK, 2.7);
        Mob far = put(helper, EntityType.HUSK, 4.0);
        Mob villager = put(helper, EntityType.VILLAGER, 2.6);
        SpecialMoveGameTests.play(patch, SpecialMove.HAMMER, time -> { });
        float all = under.getMaxHealth() - under.getHealth();
        float part = beside.getMaxHealth() - beside.getHealth();
        float none = far.getMaxHealth() - far.getHealth() + villager.getMaxHealth() - villager.getHealth();
        List.of(under, beside, far, villager).forEach(Mob::discard);
        leave(player);
        helper.assertTrue(part > 0.0F && part < all * 0.6F && none == 0.0F,
            "under the fists " + all + ", close by " + part + ", a villager and one further off " + none);
        helper.succeed();
    }

    /** A raised shield does not help: it goes down, and he lies all the same. */
    @GameTest(template = "empty")
    public static void theHammerGoesThroughAShield(GameTestHelper helper) {
        runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_shield", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setPos(RUNWAY);
        Mob enemy = DropkickChaseGameTests.husk(helper, 1.2);
        DropkickChaseGameTests.raisesAShield(helper, enemy, 1.2);
        boolean[] fell = {false};
        SpecialMoveGameTests.play(patch, SpecialMove.HAMMER, time -> fell[0] |= Stuns.isKnockedDown(enemy));
        float lost = enemy.getMaxHealth() - enemy.getHealth();
        enemy.discard();
        leave(player);
        runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(fell[0] && lost > 0.0F, "he fell: " + fell[0] + ", he lost " + lost);
        helper.succeed();
    }

    /** Where he ends when nobody is there, counted along the runway; -1 when the ending of a miss did not come. */
    private static double missesOn(GameTestHelper helper, int floor, @Nullable Integer wallAt) {
        runway(helper, Blocks.STONE, floor, wallAt);
        ServerPlayer player = sorcerer(helper, "sorcery_test_hammer_miss", FightingStyle.BRACED);
        ServerPlayerPatch patch = patchOf(helper, player);
        player.setPos(RUNWAY);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        boolean missed = false;
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.HAMMER);
        for (int tick = 0; tick < TICKS; tick++) {
            patch.preTick();
            missed |= plays(patch, SorcerySpecials.HAMMER_MISS);
            if (SpecialMoves.isUnderWay(player) && playing.getRealAnimation().get() instanceof ActionAnimation clip) {
                traveller.go(patch, clip);
            }
            SpecialMoves.tick(patch);
        }
        double end = player.getZ() - RUNWAY.z;
        leave(player);
        runway(helper, Blocks.AIR, floor, wallAt);
        return missed ? end : -1.0;
    }

    /** Nobody there: the fists fly up again and he goes on forward, but neither over an edge nor through a wall. */
    @GameTest(template = "empty")
    public static void aHammerAtNobodyPullsHimOn(GameTestHelper helper) {
        double free = missesOn(helper, 6, null);
        double edge = missesOn(helper, 0, null);
        double wall = missesOn(helper, 6, 2);
        helper.assertTrue(free > 1.5 && free < 2.6, "with nothing in the way he ends at " + free);
        helper.assertTrue(edge >= 0.0 && edge < 0.85, "with an edge half a block ahead he ends at " + edge);
        helper.assertTrue(wall > 0.9 && wall < 1.25, "with a wall 1.5 blocks ahead he ends at " + wall);
        helper.succeed();
    }
}
