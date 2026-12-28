package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.ThroughProtection;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.StanceWindup;
import com.sorcery.epicfightsorcery.energy.focus.WeaponTuning;
import com.sorcery.epicfightsorcery.energy.skills.JumpAtEnemy;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.progress.feat.FeatGrants;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEntries;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.Unbreakable;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageSources;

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
     * A zombie has just been hit, so the game lets nothing weaker through for half a second. A weak hit through {@link ThroughProtection} hurts it
     * all the same, and the half second goes on as if nothing had been, also when something throws out of the hit.
     */
    @GameTest(template = "empty")
    public static void aHitThroughTheProtectionHurtsAndPutsItBack(GameTestHelper helper) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        DamageSource source = zombie.damageSources().generic();
        zombie.hurt(source, 5.0F);
        int left = zombie.invulnerableTime;
        float before = zombie.getHealth();
        helper.assertTrue(left > 10 && !zombie.hurt(source, 1.0F), "the game itself lets a weaker hit through: this test shows nothing");

        helper.assertTrue(ThroughProtection.hit(zombie, () -> zombie.hurt(source, 1.0F)) && zombie.getHealth() < before, "the weak hit did not hurt");
        helper.assertTrue(zombie.invulnerableTime == left, "the half second was " + left + " ticks and is " + zombie.invulnerableTime);

        boolean thrown = false;
        try {
            ThroughProtection.<Boolean>hit(zombie, () -> {
                throw new IllegalStateException("another mod");
            });
        } catch (IllegalStateException expected) {
            thrown = true;
        }
        helper.assertTrue(thrown && zombie.invulnerableTime == left, "after a hit that threw the half second is " + zombie.invulnerableTime + " ticks and not " + left);
        zombie.discard();
        helper.succeed();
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

        helper.assertTrue(tuning.capacity() == SorceryConfig.ENERGY.capacity.get().floatValue(), "ce.capacity did not reach the CE numbers");
        helper.assertTrue(tuning.reserve() == SorceryConfig.ENERGY.reserve.get().floatValue(), "ce.reserve did not reach the CE numbers");
        helper.assertTrue(tuning.focusLeakPerSecond() == SorceryConfig.ENERGY.focusLeakPerSecond.get().floatValue(),
            "focus.leakPerSecond did not reach the CE numbers");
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-spawner-test");
        BlockPos middle = new BlockPos(1, 1, 1);

        Silverfish ordinary = helper.spawn(EntityType.SILVERFISH, middle);
        helper.assertTrue(CombatTracker.canBeOpponent(player, ordinary), "an ordinary mob cannot be an opponent");

        Silverfish fromSpawner = helper.spawn(EntityType.SILVERFISH, middle);
        // The same call a monster spawner makes for the mob it creates.
        EventHooks.finalizeMobSpawn(fromSpawner, helper.getLevel(),
            helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(middle)), MobSpawnType.SPAWNER, null);
        helper.assertTrue(!CombatTracker.canBeOpponent(player, fromSpawner), "a mob from a monster spawner can be an opponent");

        ArmorStand armorStand = helper.spawn(EntityType.ARMOR_STAND, middle);
        helper.assertTrue(!CombatTracker.canBeOpponent(player, armorStand), "an armor stand can be an opponent");

        ordinary.discard();
        fromSpawner.discard();
        armorStand.discard();
        helper.succeed();
    }

    /**
     * A mob that has the player as its target counts before its first blow has reached him; the same mob without
     * a target does not, and one from a spawner never does. No blow is thrown, so no fight is open and the kill is
     * no clean one: that still asks for an attack that reached the player.
     */
    @GameTest(template = "empty")
    public static void aMobThatIsAfterThePlayerCountsBeforeItsFirstBlow(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-chased-test");
        BlockPos middle = new BlockPos(1, 1, 1);
        Silverfish mob = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, middle);
        helper.assertTrue(!CombatTracker.verdict(player, mob).counts(), "a mob that is after nobody counts");
        mob.setTarget(player);
        helper.assertTrue(CombatTracker.verdict(player, mob).counts(),
            "a mob that is after the player does not count: " + CombatTracker.verdict(player, mob).limit().words());
        helper.assertTrue(!CombatTracker.isCleanFight(player, mob), "a fight without a blow of the mob is a clean one");

        Silverfish fromSpawner = helper.spawnWithNoFreeWill(EntityType.SILVERFISH, middle);
        EventHooks.finalizeMobSpawn(fromSpawner, helper.getLevel(),
            helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(middle)), MobSpawnType.SPAWNER, null);
        fromSpawner.setTarget(player);
        helper.assertTrue(!CombatTracker.verdict(player, fromSpawner).counts(), "a mob from a spawner counts because it is after the player");

        mob.discard();
        fromSpawner.discard();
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-feat-test");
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

        // A feat that opens a technique stage. Granting it also sends the title
        // of ProgressNotice; a stand-in player has no screen, so the test only proves that
        // sending them does not fail.
        helper.assertTrue(FeatGrants.grant(player, Feats.SPARK), "the grant of a stage feat was refused");
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.SPARK, "the feat did not open its technique stage");

        data.reset();
        helper.succeed();
    }

    /**
     * Cursed energy in a running server (step 2.4): a Sorcerer gains it for a hit on a hostile
     * mob, a Human does not, a cow and a spawner mob give nothing, and the reserve is filled and
     * regenerated at its two speeds.
     * <p>
     * The hits are made by calling {@code CursedEnergy.hitDealt} with a stand-in player; no
     * punch is thrown. So this test proves the rules and the config behind them, not that Epic
     * Fight's hooks fire. Only the author's punch in game shows that.
     */
    @GameTest(template = "empty")
    public static void aSorcererGainsCursedEnergyFromRealFights(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-ce-test");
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

        // Out of combat an emptied pool comes back fast up to the reserve...
        data.setCursedEnergy(0.0F);
        CursedEnergy.regenerate(player, 20);
        float fast = Math.max(tuning.regenPerSecond(), tuning.fastRegenPerSecond());
        float afterOneSecond = Math.min(reserve, fast);
        helper.assertTrue(Math.abs(data.getCursedEnergy() - afterOneSecond) < 0.001F,
            "one second of regeneration from empty gave " + data.getCursedEnergy() + ", expected " + afterOneSecond);
        // ...and much slower from there to the capacity.
        float above = Math.min(tuning.capacity(), reserve + 30.0F);
        data.setCursedEnergy(above);
        CursedEnergy.regenerate(player, 20);
        float slowlyMore = Math.min(tuning.capacity(), above + tuning.regenPerSecond());
        helper.assertTrue(Math.abs(data.getCursedEnergy() - slowlyMore) < 0.001F,
            "one second of regeneration above the reserve gave " + data.getCursedEnergy() + ", expected " + slowlyMore);
        helper.assertTrue(tuning.fastRegenPerSecond() == SorceryConfig.ENERGY.regenToReserve.get().floatValue(),
            "ce.regenToReserve did not reach the CE numbers");

        zombie.discard();
        cow.discard();
        fromSpawner.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Roadmap question 32: an arrow or another projectile gives nothing. The hits are real ones
     * with Epic Fight's own damage class, as its battle mode deals them, so this fails when the
     * rule listens to Epic Fight's hooks without asking {@link MeleeHits}. A punch still gives.
     */
    @GameTest(template = "empty")
    public static void onlyABlowGivesCursedEnergy(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-arrow-ce-test");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), null);
        ThrownTrident trident = new ThrownTrident(helper.getLevel(), player, new ItemStack(Items.TRIDENT));

        for (DamageSource shot : List.of(player.damageSources().arrow(arrow, player), player.damageSources().trident(trident, player))) {
            helper.assertTrue(energyFromHit(helper, data, shot) == 0.0F, shot.type().msgId() + " gave cursed energy");
        }
        helper.assertTrue(energyFromHit(helper, data, player.damageSources().playerAttack(player)) > 0.0F, "a punch gave no cursed energy");

        data.reset();
        helper.succeed();
    }

    /** Deals 4 damage of battle mode to a fresh zombie and returns the cursed energy the player got for it. */
    private static float energyFromHit(GameTestHelper helper, SorceryData data, DamageSource source) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        float health = zombie.getHealth();
        data.setCursedEnergy(10.0F);
        zombie.hurt(EpicFightDamageSources.fromVanillaDamageSource(source), 4.0F);
        helper.assertTrue(zombie.getHealth() < health, source.type().msgId() + " took no health in the test");
        zombie.discard();
        return data.getCursedEnergy() - 10.0F;
    }

    /**
     * The Focus in a running server (step 2.6): holding the Charge key fills it from the
     * cursed energy pool, a Human cannot charge, a Focus left alone leaks, a fist hit that
     * fires no technique keeps it (plan decision 1.12), and one weapon hit spends all of it for
     * the added damage the config gives.
     * <p>
     * No key is pressed and no punch is thrown: the test calls the same methods the key packet,
     * the player tick and Epic Fight's hook call. That the key reaches the server and that the
     * hook fires shows only in game.
     */
    @GameTest(template = "empty")
    public static void theFocusChargesLeaksAndIsSpentOnOneHit(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-focus-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        helper.assertTrue(tuning.chargedHitDamage() == SorceryConfig.BALANCE.damage(DamageKey.WEAPON_ENERGY),
            "chargedHitDamage of the balance profile did not reach the CE numbers");

        // The energy key is remembered. Holding it charges nothing.
        TestPlayers.letTheEnergyKeyGo(player);
        helper.assertTrue(!FocusCharge.isKeyHeld(player) && !FocusCharge.asksEnergy(player), "a key that is up asks for energy");
        FocusCharge.setKeyHeld(player, true);
        helper.assertTrue(FocusCharge.isKeyHeld(player) && FocusCharge.asksEnergy(player), "the held energy key was not remembered");
        data.awaken();
        data.setCursedEnergy(tuning.capacity());

        // A Focus left alone leaks.
        data.setFocus(1.0F);
        FocusCharge.leak(player, 20);
        float afterLeak = Math.max(0.0F, 1.0F - tuning.focusLeakPerSecond());
        helper.assertTrue(Math.abs(data.getFocus() - afterLeak) < 0.0001F,
            "after one second a full Focus is " + data.getFocus() + ", expected " + afterLeak);

        // A fist hit with no technique to fire (this hit names no target): the punch gets nothing
        // from the Focus, and the Focus is kept. The charge of a fist is the second impact.
        data.setFocus(1.0F);
        float addedToFist = FocusCharge.spendOnHit(player, ItemStack.EMPTY);
        helper.assertTrue(addedToFist == 0.0F, "a full Focus adds " + addedToFist + " damage to a fist hit, expected none");
        helper.assertTrue(data.getFocus() == 1.0F, "a fist hit that fired nothing took from the Focus: " + data.getFocus());

        // One weapon hit spends everything, for the weapon's share of chargedHitDamage.
        // The stand-in player wears no armor.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        data.setCursedEnergy(tuning.capacity());
        float added = FocusCharge.spendOnHit(player, sword);
        float expected = tuning.chargedHitDamage() * SorceryConfig.weaponTuning().efficiency();
        helper.assertTrue(Math.abs(added - expected) < 0.0001F,
            "a full Focus adds " + added + " damage to a sword hit, expected " + expected);
        helper.assertTrue(data.getFocus() == 0.0F, "the Focus is not empty after the charged sword hit");
        helper.assertTrue(FocusCharge.spendOnHit(player, sword) == 0.0F, "an empty Focus made a hit stronger");
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        data.reset();
        helper.succeed();
    }

    /**
     * Fists stay the best carrier of cursed energy (step 2.7), with real items in a running
     * server: Epic Fight tells a sword from a fist, a sword hit with the Focus adds less than the
     * second impact the same Focus gives a fist and wears the sword, and an unbreakable sword does
     * not wear. A weapon takes no cursed energy on top, and only an almost full Focus.
     * <p>
     * No punch is thrown: the test calls the method Epic Fight's hook calls, with the item the
     * stand-in player holds.
     */
    @GameTest(template = "empty")
    public static void aChargedWeaponHitIsWeakerAndCostsMoreThanAFist(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-weapon-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        WeaponTuning weapon = SorceryConfig.weaponTuning();
        helper.assertTrue(weapon.extraDurabilityLoss() == SorceryConfig.ENERGY.weaponExtraDurabilityLoss.get(),
            "weapon.extraDurabilityLoss did not reach the weapon numbers");

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        ItemStack unbreakable = new ItemStack(Items.IRON_SWORD);
        unbreakable.set(DataComponents.UNBREAKABLE, new Unbreakable(true));

        // What Epic Fight and vanilla say about the items.
        helper.assertTrue(FocusCharge.carrierOf(ItemStack.EMPTY) == CeModel.Carrier.FIST, "an empty hand is not a fist");
        helper.assertTrue(FocusCharge.carrierOf(new ItemStack(Items.STICK)) == CeModel.Carrier.FIST, "a stick is not swung like a fist");
        helper.assertTrue(FocusCharge.carrierOf(sword) == CeModel.Carrier.WEAPON, "an iron sword is not a weapon");
        // Epic Fight 21.17.3 calls the first three fists, because it names no category for them.
        for (ItemStack tool : List.of(new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE), new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.IRON_HOE))) {
            helper.assertTrue(FocusCharge.carrierOf(tool) == CeModel.Carrier.WEAPON, tool + " is not a weapon");
        }
        helper.assertTrue(FocusCharge.carrierOf(unbreakable) == CeModel.Carrier.UNBREAKABLE_WEAPON,
            "an unbreakable iron sword is not an unbreakable weapon");

        data.awaken();
        float pool = tuning.capacity();

        // A fist: nothing on the punch itself and nothing more to pay. What the full Focus is
        // worth to a fist is its second impact, here at the first step, Lag, with no armor.
        data.setFocus(1.0F);
        data.setCursedEnergy(pool);
        float onThePunch = FocusCharge.spendOnHit(player, ItemStack.EMPTY);
        helper.assertTrue(onThePunch == 0.0F, "a charged fist hit added " + onThePunch + " damage to the punch itself");
        helper.assertTrue(data.getCursedEnergy() == pool, "a charged fist hit took cursed energy from the pool");
        float fist = DivergentFistRules.impactDamage(StyleStep.LAG, 1.0F, 1.0F, SorceryConfig.divergentTuning());

        // A sword in the main hand.
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        data.setFocus(1.0F);
        data.setCursedEnergy(pool);
        float withSword = FocusCharge.spendOnHit(player, sword);
        float swordPaid = pool - data.getCursedEnergy();
        float expectedWithSword = tuning.chargedHitDamage() * weapon.efficiency();
        helper.assertTrue(Math.abs(withSword - expectedWithSword) < 0.001F,
            "a charged sword hit adds " + withSword + " damage, expected " + expectedWithSword + " as before");
        // Holds with the default numbers (3.6 against 6); an edited config may turn it round.
        if (weapon.efficiency() < 1.0F && tuning.chargedHitDamage() > 0.0F && fist >= tuning.chargedHitDamage()) {
            helper.assertTrue(withSword < fist,
                "a charged sword hit adds " + withSword + " damage, not less than the second impact of a fist (" + fist + ")");
        }
        helper.assertTrue(withSword >= 0.0F, "a charged sword hit is weaker than an ordinary hit");
        // The Focus has no price, so nothing is owed.
        helper.assertTrue(swordPaid == 0.0F, "a sword hit with the Focus took " + swordPaid + " cursed energy");
        helper.assertTrue(sword.getDamageValue() == weapon.extraDurabilityLoss(),
            "the sword lost " + sword.getDamageValue() + " durability, expected " + weapon.extraDurabilityLoss());
        helper.assertTrue(data.getFocus() == 0.0F, "the Focus is not empty after the charged sword hit");

        // An unbreakable sword: no wear, and nothing instead of it.
        player.setItemInHand(InteractionHand.MAIN_HAND, unbreakable);
        data.setFocus(1.0F);
        data.setCursedEnergy(pool);
        FocusCharge.spendOnHit(player, unbreakable);
        float unbreakablePaid = pool - data.getCursedEnergy();
        helper.assertTrue(unbreakablePaid == 0.0F, "an unbreakable sword hit with the Focus took " + unbreakablePaid + " cursed energy");

        // With less than an almost full Focus a weapon takes nothing: never "a bit".
        float needed = DivergentFistRules.weaponFocusNeeded(SorceryConfig.divergentTuning());
        if (needed > 0.5F) {
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            data.setFocus(0.5F);
            int wearAtHalf = sword.getDamageValue();
            helper.assertTrue(FocusCharge.spendOnHit(player, sword) == 0.0F && data.getFocus() == 0.5F && sword.getDamageValue() == wearAtHalf,
                "a sword hit took from half a Focus: " + data.getFocus() + " left");
            data.setFocus(0.0F);
        }
        helper.assertTrue(unbreakable.getDamageValue() == 0, "an unbreakable sword lost durability");

        // An uncharged sword hit costs nothing and wears nothing extra.
        int wearBefore = sword.getDamageValue();
        data.setCursedEnergy(pool);
        helper.assertTrue(FocusCharge.spendOnHit(player, sword) == 0.0F, "an empty Focus made a sword hit stronger");
        helper.assertTrue(data.getCursedEnergy() == pool && sword.getDamageValue() == wearBefore,
            "a sword hit with an empty Focus cost cursed energy or durability");

        // What death costs, on the data of a running server (step 1.2): the Focus goes, the pool stays.
        data.setFocus(1.0F);
        data.clearOnDeath();
        helper.assertTrue(data.getFocus() == 0.0F, "death did not empty the Focus");
        helper.assertTrue(data.getCursedEnergy() == pool && data.isSorcerer(), "death took cursed energy or the path");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.succeed();
    }

    /**
     * The stance a Sorcerer takes on entering battle mode: the game slows the player for the
     * config's time and then raises the Focus to the config's level for free. A Human takes no
     * stance, it is only shown when the Focus holds the level already, it can be taken again to
     * refill a spent Focus, and losing health cancels it. The slow-down is gone in every case.
     * <p>
     * No key is pressed and nobody is hit: the test calls the methods Epic Fight's mode hook and
     * the player tick call, and lowers the stand-in player's health by hand. That the hook fires
     * when the player switches mode, and how the slow-down feels, shows only in game.
     */
    @GameTest(template = "empty")
    public static void theBattleModeStanceSlowsThenChargesTheFocus(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-stance-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning tuning = SorceryConfig.ceTuning();
        float level = SorceryConfig.ENERGY.focusBattleModeCharge.get().floatValue();
        int windupTicks = stanceTicks(data.getFightingStyle(), 1.0F);
        boolean slows = SorceryConfig.ENERGY.focusBattleModeSlow.get() > 0.0;
        player.setHealth(player.getMaxHealth());

        helper.assertTrue(!FocusCharge.beginStance(player) && !FocusCharge.isInStanceWindup(player),
            "a Human took the stance");
        helper.assertTrue(!isSlowedByStance(player), "a Human was slowed");

        data.awaken();
        data.setCursedEnergy(tuning.capacity());
        if (!(level > 0.0F) || windupTicks < 2) {
            // The config switched the stance off or made it instant: nothing more to check here.
            data.reset();
            helper.succeed();
            return;
        }

        helper.assertTrue(FocusCharge.beginStance(player) && FocusCharge.isInStanceWindup(player),
            "a Sorcerer could not take the stance");
        helper.assertTrue(isSlowedByStance(player) == slows, "the stance's slow-down is " + isSlowedByStance(player));

        // Until the last tick of the wind-up nothing is charged.
        for (int tick = 1; tick < windupTicks; tick++) {
            StanceWindup.Step step = FocusCharge.tickStance(player);
            helper.assertTrue(step == StanceWindup.Step.WINDING, "tick " + tick + " of the wind-up answered " + step);
        }
        helper.assertTrue(data.getFocus() == 0.0F, "the stance charged the Focus before its time was up");
        StanceWindup.Step last = FocusCharge.tickStance(player);
        helper.assertTrue(last == StanceWindup.Step.DONE, "the last tick of the wind-up answered " + last);
        helper.assertTrue(Math.abs(data.getFocus() - level) < 0.0001F,
            "the stance left the Focus at " + data.getFocus() + ", expected " + level);
        helper.assertTrue(data.getCursedEnergy() == tuning.capacity(), "the stance took cursed energy from the pool");
        helper.assertTrue(!FocusCharge.isInStanceWindup(player) && FocusCharge.tickStance(player) == StanceWindup.Step.IDLE,
            "a completed stance went on");
        helper.assertTrue(!isSlowedByStance(player), "the slow-down stayed after the stance was complete");

        // With the charge still there it is only shown: half the time, and nothing is given.
        data.setFocus(level);
        helper.assertTrue(FocusCharge.beginStance(player) && isSlowedByStance(player) == slows,
            "a Sorcerer whose Focus holds the level already did not take the stance again");
        int shown = 1;
        while (shown <= windupTicks && FocusCharge.tickStance(player) == StanceWindup.Step.WINDING) {
            shown++;
        }
        helper.assertTrue(shown == stanceTicks(data.getFightingStyle(), 0.5F), "a stance that gives nothing took " + shown + " ticks of " + windupTicks);
        helper.assertTrue(data.getFocus() == level && !isSlowedByStance(player) && !FocusCharge.isInStanceWindup(player),
            "a stance that gives nothing left the Focus at " + data.getFocus() + ", or it went on");

        // Taken again after the charge was spent: the Focus is refilled.
        data.setFocus(0.0F);
        completeStance(player, windupTicks);
        helper.assertTrue(Math.abs(data.getFocus() - level) < 0.0001F, "the stance did not refill a spent Focus");

        // Losing health cancels the stance, with no charge, and the slow-down ends.
        data.setFocus(0.0F);
        FocusCharge.beginStance(player);
        FocusCharge.tickStance(player);
        player.setHealth(player.getHealth() - 4.0F);
        StanceWindup.Step hit = FocusCharge.tickStance(player);
        helper.assertTrue(hit == StanceWindup.Step.CANCELLED, "losing health answered " + hit);
        helper.assertTrue(data.getFocus() == 0.0F && !FocusCharge.isInStanceWindup(player),
            "a cancelled stance charged the Focus or went on");
        helper.assertTrue(!isSlowedByStance(player), "the slow-down stayed after the stance was cancelled");

        player.setHealth(player.getMaxHealth());
        data.reset();
        helper.succeed();
    }

    /**
     * The author saw the stance once and then never again, because the Focus was full. Now a player sees it every
     * time he enters battle mode. It holds nobody up: his own blow ends it at once, and in a fight it does not slow him either.
     */
    @GameTest(template = "empty")
    public static void theStanceIsShownEveryTimeAndHoldsNobodyUp(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-stance-shown-test");
        SorceryData data = SorceryPlayers.get(player);
        player.setHealth(player.getMaxHealth());
        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.awaken();
        int windupTicks = (int) Math.round(SorceryConfig.ENERGY.focusBattleModeWindupSeconds.get() * CeTuning.TICKS_PER_SECOND);
        if (!(SorceryConfig.ENERGY.focusBattleModeCharge.get() > 0.0) || windupTicks < 4) {
            // The config switched the stance off or made it instant: nothing to check here.
            data.reset();
            helper.succeed();
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        patch.playAnimationInstantly(Animations.BIPED_IDLE);
        patch.preTick();

        data.setFocus(1.0F);
        for (int time = 1; time <= 5; time++) {
            helper.assertTrue(FocusCharge.beginStance(player), "with a full Focus he saw the stance only " + (time - 1) + " times");
            helper.assertTrue(FocusCharge.tickStance(player) == StanceWindup.Step.WINDING, "the stance was over in its first tick");
        }
        patch.playAnimationInstantly(SorceryStyleHits.of(data.getFightingStyle()).combo().getFirst());
        patch.preTick();
        helper.assertTrue(FocusCharge.tickStance(player) == StanceWindup.Step.CANCELLED && !isSlowedByStance(player)
            && !FocusCharge.isInStanceWindup(player), "he strikes, and the stance still holds him");

        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
        patch.playAnimationInstantly(Animations.BIPED_IDLE);
        patch.preTick();
        patch.toVanillaMode(false);
        for (int time = 1; time <= 3; time++) {
            // Out of battle mode and back into it, in the middle of the fight and with a full Focus.
            patch.toEpicFightMode(false);
            helper.assertTrue(FocusCharge.isInStanceWindup(player) && FocusCharge.stanceEntry(player) > 0 && !isSlowedByStance(player),
                "in a fight he saw the stance only " + (time - 1) + " times, or it slowed him");
            patch.toVanillaMode(false);
            helper.assertTrue(!FocusCharge.isInStanceWindup(player), "he has left battle mode and is still on his way into the stance");
        }
        TestSwitch.STANCE_IN_FIGHT.flip(player);
        helper.assertTrue(!FocusCharge.beginStance(player), "with the switch off he took the stance in a fight, with nothing to give");
        TestSwitch.STANCE_IN_FIGHT.flip(player);
        // The charge itself comes once in a fight, however often he takes the stance.
        data.setFocus(0.0F);
        completeStance(player, stanceTicks(data.getFightingStyle(), 1.0F));
        float given = data.getFocus();
        data.setFocus(0.0F);
        helper.assertTrue(FocusCharge.beginStance(player) && !isSlowedByStance(player), "the second stance of a fight was not shown");
        for (int tick = 0; tick < 2 * windupTicks; tick++) {
            FocusCharge.tickStance(player);
        }
        helper.assertTrue(given > 0.0F && data.getFocus() == 0.0F, "the fight gave " + given + " and then " + data.getFocus());

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        data.reset();
        helper.succeed();
    }

    /**
     * The Brawler gets ready with his right arm or with his left one, "50/50". The server draws it,
     * the stance lasts until the clip has run, and everybody is told which one it is. A weapon has no such clip.
     */
    @GameTest(template = "empty")
    public static void theBrawlerGetsReadyWithEitherArmAndHasTheTimeForIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-stance-entry-test");
        SorceryData data = SorceryPlayers.get(player);
        player.setHealth(player.getMaxHealth());
        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.awaken();
        data.setFightingStyle(FightingStyle.STEP_IN);
        if (!FocusCharge.beginStance(player) || stanceTicks(FightingStyle.STEP_IN, 1.0F) == 0) {
            // The config switched the stance off or made it instant: nothing to check here.
            data.reset();
            helper.succeed();
            return;
        }

        int[] drawn = new int[3];
        for (int time = 0; time < 200; time++) {
            helper.assertTrue(FocusCharge.beginStance(player), "he could not take the stance again");
            int entry = FocusCharge.stanceEntry(player);
            helper.assertTrue(entry == 1 || entry == 2, "the server drew the way into the stance number " + entry);
            helper.assertTrue(SorceryPlayers.view(player).entry() == entry, "the clients are told of another way than the one drawn");
            drawn[entry]++;
        }
        // Fair dice give one side fewer than 60 of 200 about once in a hundred million runs.
        helper.assertTrue(drawn[1] >= 60 && drawn[2] >= 60, "of 200 times the right arm came " + drawn[1] + " times, the left one " + drawn[2]);

        // Only shown, and still as long as the clip.
        data.setFocus(1.0F);
        FocusCharge.beginStance(player);
        int ticks = SorceryEntries.ticks(FightingStyle.STEP_IN, FocusCharge.stanceEntry(player));
        helper.assertTrue(ticks >= 30 && ticks <= 42, "his way into the stance takes " + ticks + " ticks; the author's most is two seconds");
        int lasted = 1;
        while (lasted < 200 && FocusCharge.tickStance(player) == StanceWindup.Step.WINDING) {
            lasted++;
        }
        helper.assertTrue(lasted == stanceTicks(FightingStyle.STEP_IN, 0.5F) && lasted >= ticks,
            "the stance is over after " + lasted + " ticks, the clip after " + ticks);
        helper.assertTrue(FocusCharge.stanceEntry(player) == 0 && SorceryPlayers.view(player).entry() == 0, "the clients still show a stance that is over");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        FocusCharge.beginStance(player);
        int withASword = 1;
        while (withASword < 200 && FocusCharge.tickStance(player) == StanceWindup.Step.WINDING) {
            withASword++;
        }
        helper.assertTrue(withASword < lasted, "with a sword the stance waits " + withASword + " ticks for a clip that nobody sees");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        data.reset();
        helper.succeed();
    }

    /** How long a stance with bare hands takes: this share of the config's time, or the style's first way into the stance when that is longer. */
    static int stanceTicks(FightingStyle style, float share) {
        int ticks = (int) Math.round(SorceryConfig.ENERGY.focusBattleModeWindupSeconds.get() * CeTuning.TICKS_PER_SECOND);
        return ticks <= 0 ? 0 : Math.max(Math.round(ticks * share), SorceryEntries.ticks(style, 1));
    }

    private static boolean isSlowedByStance(ServerPlayer player) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        return speed != null && speed.hasModifier(FocusCharge.STANCE_SLOW_ID);
    }

    /**
     * After the last fight, a mob that is after the player keeps them in combat: here, what
     * "after the player" means in a running server. A zombie that has the player as its target
     * and is close counts; the same zombie with no target, or too far away, does not.
     * <p>
     * The target is set by hand, and the stand-in player is moved to the zombie. That a real
     * zombie picks a real player as its target, and that a death is noticed, shows only in game.
     */
    @GameTest(template = "empty")
    public static void aMobThatIsAfterThePlayerIsAThreat(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-threat-test");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        player.setPos(zombie.getX(), zombie.getY(), zombie.getZ());

        helper.assertTrue(!CombatTracker.isThreatened(player, 15.0), "a zombie with no target counts as a threat");

        zombie.setTarget(player);
        helper.assertTrue(CombatTracker.isThreatened(player, 15.0), "a zombie that is after the player is no threat");
        helper.assertTrue(!CombatTracker.isThreatened(player, 0.0), "a radius of 0 did not switch the check off");

        player.setPos(zombie.getX() + 40.0, zombie.getY(), zombie.getZ());
        helper.assertTrue(!CombatTracker.isThreatened(player, 15.0), "a zombie 40 blocks away counts as a threat");

        zombie.discard();
        helper.succeed();
    }

    /** Takes the stance and holds it until it is over. */
    private static void completeStance(ServerPlayer player, int windupTicks) {
        FocusCharge.beginStance(player);
        // One tick more than needed does no harm: a stance that is over answers IDLE.
        for (int tick = 0; tick <= windupTicks; tick++) {
            FocusCharge.tickStance(player);
        }
    }

    /**
     * In one fight the stance gives its charge once: battle mode off and
     * on five times brings the quarter one time. The next fight has its own.
     * <p>
     * The fight is opened directly on the stand-in player's combat state, and the stance is taken by the call
     * the mode switch makes.
     */
    @GameTest(template = "empty")
    public static void inOneFightTheStanceChargesOnce(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-stance-once-test");
        SorceryData data = SorceryPlayers.get(player);
        float level = SorceryConfig.ENERGY.focusBattleModeCharge.get().floatValue();
        int windupTicks = stanceTicks(data.getFightingStyle(), 1.0F);
        player.setHealth(player.getMaxHealth());
        // The game keeps a stand-in player between tests, and with it what its last stance remembers.
        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.awaken();
        if (!(level > 0.0F)) {
            // The config switched the stance off: nothing to check here.
            data.reset();
            helper.succeed();
            return;
        }

        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
        helper.assertTrue(CombatTracker.isInCombat(player), "an attack did not start a fight");
        int given = 0;
        for (int time = 1; time <= 5; time++) {
            data.setFocus(0.0F);
            completeStance(player, windupTicks);
            if (data.getFocus() > 0.0F) {
                given++;
            }
        }
        helper.assertTrue(given == 1, "in one fight the stance charged the Focus " + given + " times");
        helper.assertTrue(!isSlowedByStance(player), "a stance that may not be taken slowed the player");

        // The fight is over: the stance charges again.
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        helper.assertTrue(!CombatTracker.isInCombat(player), "the fight did not end");
        data.setFocus(0.0F);
        completeStance(player, windupTicks);
        helper.assertTrue(data.getFocus() > 0.0F, "after the fight the stance charged nothing");

        player.setData(SorceryAttachments.STANCE_WINDUP, new StanceWindup());
        data.reset();
        helper.succeed();
    }

    /**
     * A Sorcerer's plain punch is stronger than a Human's (Reinforcement, changed after the
     * author's play-test): the config's bonus is added to the fist's damage and the config's
     * multiplier is applied to the sum. A Human gets nothing, and neither does a Sorcerer who
     * holds a weapon in the main hand. What is no weapon leaves the fist a fist:
     * {@code RealEventGameTests.whatAFighterPicksUpDoesNotWeakenTheFist}.
     * <p>
     * No punch is thrown: the test asks for the modifier that is attached to a punch and lets
     * Epic Fight's own calculator work it out for a fist of 1. Real punches are in
     * {@link RealEventGameTests}.
     */
    @GameTest(template = "empty")
    public static void aSorcerersBareFistHitsHarderThanAHumans(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-fist-test");
        SorceryData data = SorceryPlayers.get(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        helper.assertTrue(Reinforcement.fistModifier(player) == null, "a Human's fist was reinforced");

        data.awaken();
        ValueModifier modifier = Reinforcement.fistModifier(player);
        helper.assertTrue(modifier != null, "a Sorcerer's bare fist was not reinforced");
        float bonus = SorceryConfig.BALANCE.damage(DamageKey.FIST_BONUS);
        float multiplier = SorceryConfig.BALANCE.damage(DamageKey.FIST_MULTIPLIER);
        float fist = ValueModifier.calculator().attach(modifier).getResult(1.0F);
        float expected = (1.0F + bonus) * multiplier;
        helper.assertTrue(Math.abs(fist - expected) < 0.0001F,
            "a Sorcerer's fist of 1 deals " + fist + " damage, expected " + expected);
        helper.assertTrue(fist >= 1.0F, "Reinforcement made a fist weaker");

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        helper.assertTrue(Reinforcement.fistModifier(player) == null, "Reinforcement was applied to a sword");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.succeed();
    }

    /**
     * The combat indicator's server half: the player's client is told "in combat" when a fight
     * starts and "not in combat" when it ends, and nothing in between.
     * <p>
     * The fight is opened directly on the stand-in player's combat state; no mob swings at it.
     * A stand-in player has no client, so the packet goes nowhere: the test proves that it can
     * be built and that it is sent only on a change, not that a label appears on a screen.
     */
    @GameTest(template = "empty")
    public static void theClientIsToldWhenAFightStartsAndEnds(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-combat-test");
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        // The first look tells the client whatever is there.
        SorceryPlayers.syncIfChanged(player);

        helper.assertTrue(!SorceryPlayers.syncIfChanged(player), "a player at peace was sent a packet");

        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
        helper.assertTrue(CombatTracker.isInCombat(player), "an attack did not start a fight");
        helper.assertTrue(SorceryPlayers.view(player).inCombat(), "the view of a fighting player does not say \"in combat\"");
        helper.assertTrue(SorceryPlayers.syncIfChanged(player), "the start of a fight was not sent to the client");
        helper.assertTrue(!SorceryPlayers.syncIfChanged(player), "the same answer was sent twice");

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        helper.assertTrue(SorceryPlayers.syncIfChanged(player), "the end of a fight was not sent to the client");
        helper.assertTrue(!SorceryPlayers.syncIfChanged(player), "the same answer was sent twice");

        helper.succeed();
    }

    /**
     * Every rule about a player's hit asks {@link MeleeHits} whose blow it was. A punch is the
     * player's own on both ways a hit can come; his arrow, his thorns and the blow of a mob are not.
     */
    @GameTest(template = "empty")
    public static void onlyWhatThePlayerTouchedIsHisBlow(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-blow-test");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));
        DamageSource punch = player.damageSources().playerAttack(player);
        DamageSource shot = player.damageSources().arrow(arrow, player);

        helper.assertTrue(MeleeHits.isBlowOf(punch, player), "a punch is not the player's blow");
        helper.assertTrue(MeleeHits.vanillaAttacker(punch) == player, "nobody is behind a vanilla punch");
        for (DamageSource other : List.of(shot, player.damageSources().thorns(player), player.damageSources().mobAttack(zombie))) {
            helper.assertTrue(!MeleeHits.isBlowOf(other, player), other.type().msgId() + " counts as the player's blow");
            helper.assertTrue(MeleeHits.vanillaAttacker(other) == null, other.type().msgId() + " has a player behind it");
        }

        // The other way: Epic Fight's hooks, with Epic Fight's own damage class.
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        EpicFightDamageSource battlePunch = EpicFightDamageSources.fromVanillaDamageSource(punch);
        helper.assertTrue(MeleeHits.vanillaAttacker(battlePunch) == null, "a hit of battle mode would be counted twice");
        helper.assertTrue(MeleeHits.epicFightAttacker(new DealDamageEvent.Post(patch, zombie, battlePunch, 1.0F)) == player,
            "nobody is behind a punch of battle mode");
        helper.assertTrue(MeleeHits.epicFightAttacker(new DealDamageEvent.Post(
            patch, zombie, EpicFightDamageSources.fromVanillaDamageSource(shot), 1.0F)) == null, "an arrow counts as a blow of battle mode");
        helper.assertTrue(MeleeHits.epicFightAttacker(new DealDamageEvent.Post(patch, zombie, JumpAtEnemy.source(player), 1.0F)) == null,
            "the end of a cursed jump at an enemy counts as a blow of battle mode");

        arrow.discard();
        zombie.discard();
        helper.succeed();
    }
}
