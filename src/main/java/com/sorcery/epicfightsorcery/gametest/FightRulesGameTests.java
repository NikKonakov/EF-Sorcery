package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Silverfish;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * GameTests of roadmap milestone M2, "Fight rules and Cursed Energy". They run inside the real
 * dedicated server of the "server-start" check, like the ones in {@link SorceryGameTests}, which
 * explains how such a test works.
 * <p>
 * M2 has its own class so that two pull requests which both add a test do not edit the same
 * lines. NeoForge finds every class with {@link GameTestHolder}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "fightrulesgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class FightRulesGameTests {

    private FightRulesGameTests() {
    }

    /**
     * The cursed energy numbers reach {@link CeModel} from the config the server has loaded
     * (step 2.1).
     * <p>
     * A unit test can only read config defaults, because a server config has no values until a
     * world runs. Here the world runs: if one of the four new keys were rejected, or
     * {@code SorceryConfig.ceTuning()} read a wrong key, this is where it would show.
     */
    @GameTest(template = "empty")
    public static void cursedEnergyNumbersComeFromTheLoadedConfig(GameTestHelper helper) {
        CeTuning tuning = SorceryConfig.ceTuning();

        float weakest = CeModel.armorStrength(tuning.armorFullPenaltyPoints(), tuning);
        float expected = 1.0F - tuning.armorMaxPenalty();
        helper.assertTrue(Math.abs(weakest - expected) < 0.0001F,
            "cursed energy strength at armor.fullPenaltyPoints is " + weakest + ", expected " + expected);
        helper.assertTrue(CeModel.armorStrength(0, tuning) == 1.0F, "cursed energy is not at full strength without armor");

        helper.assertTrue(tuning.capacity() == SorceryConfig.CE_CAPACITY.get().floatValue(), "ce.capacity did not reach the CE numbers");
        helper.assertTrue(tuning.reserve() == SorceryConfig.CE_RESERVE.get().floatValue(), "ce.reserve did not reach the CE numbers");
        helper.assertTrue(tuning.ceCostOfFullBuffer() == SorceryConfig.BUFFER_CE_COST_FULL.get().floatValue(),
            "buffer.ceCostFull did not reach the CE numbers");
        helper.assertTrue(tuning.chargePerSecondOutOfCombat() == SorceryConfig.BUFFER_CHARGE_SPEED_OUT_OF_COMBAT.get().floatValue(),
            "buffer.chargeSpeedOutOfCombat did not reach the CE numbers");
        helper.succeed();
    }

    /**
     * Who can be an opponent in a real fight, asked of real entities in a running server
     * (step 2.2): an ordinary mob can, a mob from a monster spawner cannot, and something that
     * is not a mob cannot.
     * <p>
     * The unit tests cover the rule itself. This test covers what they cannot see: that NeoForge
     * really remembers the spawn type on the mob, which is where the tracker reads it from.
     * A silverfish is used because it has no cursed twin: a zombie "from a spawner" is swapped
     * for a Cursed Zombie one time in five, which would make the test fail now and then.
     */
    @GameTest(template = "empty")
    public static void mobsFromASpawnerAreNotOpponents(GameTestHelper helper) {
        BlockPos middle = new BlockPos(1, 1, 1);

        Silverfish ordinary = helper.spawn(EntityType.SILVERFISH, middle);
        helper.assertTrue(CombatTracker.canBeOpponent(ordinary), "an ordinary mob cannot be an opponent");

        Silverfish fromSpawner = helper.spawn(EntityType.SILVERFISH, middle);
        // The same call a monster spawner makes for the mob it creates.
        EventHooks.finalizeMobSpawn(fromSpawner, helper.getLevel(),
            helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(middle)), MobSpawnType.SPAWNER, null);
        helper.assertTrue(!CombatTracker.canBeOpponent(fromSpawner), "a mob from a monster spawner can be an opponent");

        ArmorStand armorStand = helper.spawn(EntityType.ARMOR_STAND, middle);
        helper.assertTrue(!CombatTracker.canBeOpponent(armorStand), "an armor stand can be an opponent");

        ordinary.discard();
        fromSpawner.discard();
        armorStand.discard();
        helper.succeed();
    }
}
