package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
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
     * A stand-in player for a test. NeoForge's "fake player" is a real server-side player object
     * with no client behind it: packets sent to it go nowhere. Each test asks for its own name,
     * and resets the Sorcery data first, because NeoForge keeps a fake player between tests.
     */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        // nameUUIDFromBytes gives the same id for the same name every time.
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(java.nio.charset.StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        return player;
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

    /**
     * A feat goes through the whole server-side grant (step 2.3): it is granted once, opens its
     * CE step, a Human cannot earn it, and the "feat earned" packet can be built and sent.
     * <p>
     * The unit test {@code FeatsTest} covers the data half. Only a running server has a player
     * to grant to.
     */
    @GameTest(template = "empty")
    public static void aFeatIsGrantedOnceAndOpensItsStep(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-feat-test");
        SorceryData data = SorceryPlayers.get(player);

        helper.assertTrue(!FeatGrants.mayEarn(player), "a Human may earn feats");
        helper.assertTrue(!FeatGrants.earn(player, Feats.CE_RUSH), "a Human earned a feat");
        helper.assertTrue(data.getFeats().isEmpty(), "a refused feat was recorded");

        data.awaken();
        helper.assertTrue(FeatGrants.grant(player, Feats.CE_GUARD), "the first grant of a feat was refused");
        helper.assertTrue(!FeatGrants.grant(player, Feats.CE_GUARD), "the same feat was granted twice");
        helper.assertTrue(data.hasFeat(Feats.CE_GUARD.id()), "the granted feat is not in the player data");
        helper.assertTrue(data.hasCeStep(CeStep.CE_GUARD), "the feat did not open its CE step");
        helper.assertTrue(data.hasUnseenProgress(), "the feat did not set the book's \"!\"");

        data.reset();
        helper.succeed();
    }

    /**
     * Cursed energy in a running server (step 2.4): a Sorcerer gains it for a hit on a hostile
     * mob, a Human does not, a cow and a spawner mob give nothing, and the reserve is filled and
     * regenerated as decided in step 2.1.
     * <p>
     * The hits are made by calling {@code CursedEnergy.hitDealt} with a stand-in player; no
     * punch is thrown. So this test proves the rules and the config behind them, not that Epic
     * Fight's hooks fire. Only the author's punch in game shows that.
     */
    @GameTest(template = "empty")
    public static void aSorcererGainsCursedEnergyFromRealFights(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-ce-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, middle);
        Cow cow = helper.spawn(EntityType.COW, middle);
        Silverfish fromSpawner = helper.spawn(EntityType.SILVERFISH, middle);
        EventHooks.finalizeMobSpawn(fromSpawner, helper.getLevel(),
            helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(middle)), MobSpawnType.SPAWNER, null);

        // A Human gains nothing and has no reserve.
        CursedEnergy.hitDealt(player, zombie, 6.0F, 20.0F);
        CursedEnergy.fillToReserve(player);
        helper.assertTrue(data.getCursedEnergy() == 0.0F, "a Human has cursed energy: " + data.getCursedEnergy());

        // A new Sorcerer starts with the reserve. The stand-in player wears no armor.
        data.awaken();
        CursedEnergy.fillToReserve(player);
        float reserve = tuning.reserve();
        helper.assertTrue(data.getCursedEnergy() == reserve, "a new Sorcerer has " + data.getCursedEnergy() + " cursed energy, expected the reserve " + reserve);

        // 6 damage on a zombie.
        float expected = Math.min(tuning.capacity(), reserve + 6.0F * tuning.gainPerDamageDealt());
        CursedEnergy.hitDealt(player, zombie, 6.0F, 20.0F);
        helper.assertTrue(Math.abs(data.getCursedEnergy() - expected) < 0.001F,
            "after a 6 damage hit on a zombie the Sorcerer has " + data.getCursedEnergy() + " cursed energy, expected " + expected);

        // A cow never attacked and is not hostile; a spawner mob never counts.
        CursedEnergy.hitDealt(player, cow, 6.0F, 10.0F);
        CursedEnergy.hitDealt(player, fromSpawner, 6.0F, 8.0F);
        helper.assertTrue(Math.abs(data.getCursedEnergy() - expected) < 0.001F, "a cow or a spawner mob gave cursed energy");

        // A hit from a mob the player is not fighting gives nothing either.
        CursedEnergy.hitTaken(player, zombie, 4.0F);
        helper.assertTrue(Math.abs(data.getCursedEnergy() - expected) < 0.001F, "a hit outside a real fight gave cursed energy");

        // Out of combat an emptied pool creeps back, and never past the reserve.
        data.setCursedEnergy(0.0F);
        CursedEnergy.regenerate(player, 20);
        float afterOneSecond = Math.min(reserve, tuning.regenPerSecond());
        helper.assertTrue(Math.abs(data.getCursedEnergy() - afterOneSecond) < 0.001F,
            "one second of regeneration gave " + data.getCursedEnergy() + ", expected " + afterOneSecond);
        data.setCursedEnergy(reserve + 30.0F);
        CursedEnergy.regenerate(player, 20);
        helper.assertTrue(data.getCursedEnergy() == reserve + 30.0F, "cursed energy above the reserve changed out of combat");

        zombie.discard();
        cow.discard();
        fromSpawner.discard();
        data.reset();
        helper.succeed();
    }
}
