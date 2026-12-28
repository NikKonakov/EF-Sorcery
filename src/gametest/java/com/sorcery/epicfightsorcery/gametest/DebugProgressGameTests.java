package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadder;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.FightVerdict;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogPayload;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * What counts as progress in ordinary play and in debug mode
 * (in creative, with debug mode on, a kill by the second impact did not count). A real player
 * punches a real husk, and the second impact comes by itself after its delay, as in a game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "debugprogressgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class DebugProgressGameTests {

    private DebugProgressGameTests() {
    }

    private static final BlockPos MIDDLE = new BlockPos(1, 1, 1);

    /** Ordinary play: the husk attacked first, so the kill by the second impact is one toward Echo. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void inSurvivalAKillByTheSecondImpactCountsAfterAnAttack(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.SURVIVAL, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            husk.doHurtTarget(player);
            helper.assertTrue(CombatTracker.isFighting(player, husk), "the husk's attack did not open a fight");
            killWithTheImpact(helper, player, husk, () -> {
                helper.assertTrue(progressed(player), "the kill did not count toward Echo");
                helper.succeed();
            });
        });
    }

    /** Ordinary play: in survival a mob that never attacked and is after nobody does not count. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inSurvivalAKillWithoutAnAttackDoesNotCount(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.SURVIVAL, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        // Without its AI it does not turn on whoever strikes it. "No free will" alone leaves it that.
        husk.setNoAi(true);
        killWithTheImpact(helper, player, husk, () -> {
            helper.assertTrue(!progressed(player), "the kill of a mob that is after nobody counted without debug mode");
            helper.succeed();
        });
    }

    /** Ordinary play: a husk that is after the player counts, although no blow of it has reached him. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inSurvivalAKillOfAMobThatIsAfterHimCounts(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.SURVIVAL, false);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        husk.setTarget(player);
        killWithTheImpact(helper, player, husk, () -> {
            helper.assertTrue(progressed(player), "the kill of a mob that was after the player did not count toward Echo");
            helper.succeed();
        });
    }

    /** Ordinary play: nothing is earned in creative. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inCreativeNothingCountsWithoutDebugMode(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.CREATIVE, false);
        killWithTheImpact(helper, player, helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE), () -> {
            helper.assertTrue(!progressed(player), "a kill in creative counted without debug mode");
            helper.assertTrue(!CombatTracker.isInCombat(player), "the player is in combat in creative without debug mode");
            helper.succeed();
        });
    }

    /** The author's case: creative, debug mode on, the mob never attacked. It counts, and the fight log says why. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void inCreativeAKillCountsInDebugMode(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.CREATIVE, true);
        killWithTheImpact(helper, player, helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE), () -> {
            helper.assertTrue(progressed(player), "the kill in creative did not count although debug mode is on");
            helper.assertTrue(TestPlayers.received(player, FightLogPayload.class).stream()
                    .anyMatch(line -> line.line().startsWith("Kill counts for Echo") && line.line().contains("only by debug mode (creative)")),
                "the fight log does not say that the kill counted only by debug mode");
            helper.succeed();
        });
    }

    /**
     * The other goals in creative with debug mode: a kill with a special counts toward Rhythm, the combat
     * minutes run, the clean kill of a Cursed mob counts, a mob from a spawner is an opponent. When debug mode
     * goes off, the fight it opened is over and its clock stops.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void debugModeLiftsTheLimitsForEveryGoalUntilItGoesOff(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, GameType.CREATIVE, true);
        SorceryData data = SorceryPlayers.get(player);
        data.setFocus(0.0F);

        StyleLadder.set(player, StyleStep.RHYTHM);
        Husk cursed = helper.spawnWithNoFreeWill(SorceryEntities.CURSED_HUSK.get(), MIDDLE);
        cursed.setHealth(0.05F);
        RealEventGameTests.punch(player, cursed);
        helper.assertTrue(!cursed.isAlive(), "the punch did not kill the Cursed husk");
        helper.assertTrue(data.getStyleStep() == StyleStep.MASTERY || data.getStyleCount() == 1,
            "a clean kill of a Cursed mob did not count toward Mastery");

        // A silverfish, because a husk from a spawner is sometimes swapped for a Cursed one.
        Silverfish fromSpawner = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, MIDDLE);
        EventHooks.finalizeMobSpawn(fromSpawner, helper.getLevel(),
            helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(MIDDLE)), MobSpawnType.SPAWNER, null);
        StyleLadder.set(player, StyleStep.ECHO);
        // The next tick, because one swing is one hit.
        helper.runAfterDelay(2, () -> {
            RealEventGameTests.punch(player, fromSpawner);
            SpecialMove special = SpecialRules.all(data.getFightingStyle()).getFirst();
            StyleLadder.specialKilled(player, fromSpawner, special, player.level().getGameTime());
            helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM || data.getStyleCount() == 1,
                "a kill with " + special + " of a mob from a spawner did not count toward Rhythm: " + data.getSpecialKills());
            StyleLadder.set(player, StyleStep.ECHO);
            helper.runAfterDelay(5, () -> {
                int fought = data.getStyleCombatTicks(StyleStep.ECHO);
                helper.assertTrue(fought > 0, "the combat minutes do not run");

                // In survival, so that nothing but debug mode can have kept the fight open.
                player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
                // An attack of a mob that counts only in debug mode opens no more than debug mode does.
                CombatTracker.fightWithDummy(player, fromSpawner);
                TestUi.setOn(player, false);
                FightVerdict verdict = CombatTracker.verdict(player, fromSpawner);
                helper.assertTrue(!verdict.counts() && verdict.limit() == FightVerdict.Limit.SPAWNER, "after debug mode the answer is " + verdict);
                helper.runAfterDelay(3, () -> {
                    helper.assertTrue(!CombatTracker.isInOpenFight(player), "the fight that debug mode opened goes on without it");
                    helper.assertTrue(data.getStyleCombatTicks(StyleStep.ECHO) <= fought + 1, "the combat minutes run on without debug mode");
                    fromSpawner.discard();
                    helper.succeed();
                });
            });
        });
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /** A real player who is a Sorcerer at the first step, Lag, with a full Focus. */
    private static ServerPlayer sorcerer(GameTestHelper helper, GameType mode, boolean debugMode) {
        ServerPlayer player = TestPlayers.join(helper);
        player.gameMode.changeGameModeForPlayer(mode);
        TestUi.setOn(player, debugMode);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        return player;
    }

    /** One charged punch, the wait for its second impact, which kills the husk, and then the check. */
    private static void killWithTheImpact(GameTestHelper helper, ServerPlayer player, Husk husk, Runnable check) {
        SorceryPlayers.get(player).setFocus(1.0F);
        RealEventGameTests.punch(player, husk);
        helper.assertTrue(husk.isAlive(), "the punch killed the husk before its second impact");
        husk.setHealth(0.05F);
        helper.runAfterDelay(DivergentFistRules.delayTicks(SorceryConfig.divergentTuning()) + 5, () -> {
            helper.assertTrue(!husk.isAlive(), "the second impact did not kill the husk");
            check.run();
        });
    }

    /** Has the kill moved the Sorcerer toward Echo, or to it when one kill is enough? */
    private static boolean progressed(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return data.getStyleStep() != StyleStep.LAG || data.getStyleCount() == 1;
    }
}
