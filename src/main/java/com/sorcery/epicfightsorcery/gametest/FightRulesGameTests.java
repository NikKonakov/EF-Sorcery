package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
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
}
