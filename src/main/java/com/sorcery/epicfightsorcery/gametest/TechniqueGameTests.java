package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.BalanceProfile;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of Divergent Fist and its first two stages (roadmap steps 3.2, 3.3 and the Control
 * stage of 6.3). They run inside the real dedicated server of the "server-start" check, like
 * the ones in {@link SorceryGameTests}, which explains how such a test works.
 * <p>
 * No punch is thrown in these tests. They call the same methods the game's events call, in the
 * same order, with a stand-in player and a real zombie. So they prove the rules, the config
 * behind them, the damage type's data file and that Epic Fight accepts the second impact. That
 * Epic Fight's hooks fire for a real punch shows only in the author's game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "techniquegametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class TechniqueGameTests {

    private TechniqueGameTests() {
    }

    /** A stand-in player with fresh Sorcery data, as in {@link FightRulesGameTests}. */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        return player;
    }

    /** What the second impact of a full Focus deals at a stage with the loaded config: no armor on the Sorcerer, default style. */
    private static float fullImpact(TechniqueStage stage) {
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        float spent = DivergentFistRules.planHit(stage, 1.0F, true, false, tuning).focusSpent();
        return DivergentFistRules.impactDamage(stage, spent, 1.0F, tuning);
    }

    /** The technique's numbers reach {@link DivergentFistRules} from the config the server has loaded. */
    @GameTest(template = "empty")
    public static void theTechniqueNumbersComeFromTheLoadedConfig(GameTestHelper helper) {
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        helper.assertTrue(tuning.sparkMinFocus() == SorceryConfig.DIVERGENT_SPARK_MIN_FOCUS.get().floatValue(),
            "divergent.sparkMinFocus did not reach the technique's numbers");
        helper.assertTrue(tuning.controlFocusCost() == SorceryConfig.DIVERGENT_CONTROL_FOCUS_COST.get().floatValue(),
            "divergent.controlFocusCost did not reach the technique's numbers");
        helper.assertTrue(tuning.profile().equals(SorceryConfig.profileNumbers(SorceryConfig.profile())),
            "the numbers of the balance profile in use did not reach the technique's numbers");
        helper.assertTrue(SorceryConfig.ceTuning().gainPerDamageDealt() == tuning.profile().ceGainOnHitDealt()
                && SorceryConfig.ceTuning().gainPerDamageTaken() == tuning.profile().ceGainOnHitTaken(),
            "the cursed energy gains of the balance profile in use did not reach the CE numbers");
        helper.assertTrue(tuning.stunSeconds() == SorceryConfig.DIVERGENT_STUN_SECONDS.get().floatValue(),
            "divergent.impactStunSeconds did not reach the technique's numbers");
        helper.assertTrue(tuning.delaySeconds() == SorceryConfig.DIVERGENT_DELAY_SECONDS.get().floatValue(),
            "divergent.impactDelaySeconds did not reach the technique's numbers");
        helper.assertTrue(tuning.controlTechniqueKills() == SorceryConfig.LADDER_CONTROL_SPARK_KILLS.get(),
            "ladder.control.sparkKills did not reach the technique's numbers");
        helper.succeed();
    }

    /**
     * Spark: a fist hit with a full Focus spends all of it and adds nothing to the punch itself
     * (plan decision 1.1), and after the configured delay the second impact takes health from
     * the same zombie. A half-full Focus brings none and is kept (decision 1.12); a sword
     * brings none and spends its charge on the hit as before.
     */
    @GameTest(template = "empty")
    public static void atSparkAFullFocusFistHitBringsASecondImpact(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-spark-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(ce.capacity());

        // Half a Focus is below Spark's threshold: nothing fires, the punch gets nothing, and
        // the Focus is kept, because a fist has no bonus left to burn it for.
        if (tuning.sparkMinFocus() > 0.5F) {
            data.setFocus(0.5F);
            float addedBelow = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
            DivergentFist.landed(player, zombie, 1.0F);
            helper.assertTrue(addedBelow == 0.0F, "a fist hit below the price added " + addedBelow + " damage");
            helper.assertTrue(data.getFocus() == 0.5F, "a fist hit below the price took from the Focus: " + data.getFocus());
            helper.assertTrue(DivergentFist.waiting(player) == 0, "half a Focus fired the technique at Spark");
        }

        // A full Focus in a sword: weapons never fire it, and the charge goes into the hit as before.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        data.setFocus(1.0F);
        float addedBySword = FocusCharge.spendOnHit(player, zombie, sword);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a sword fired the technique");
        helper.assertTrue(data.getFocus() == 0.0F, "a charged sword hit left something in the Focus");
        if (ce.chargedHitDamage() > 0.0F && SorceryConfig.weaponTuning().efficiency() > 0.0F) {
            helper.assertTrue(addedBySword > 0.0F, "a charged sword hit added no damage");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // A full Focus in a fist.
        data.setFocus(1.0F);
        float added = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(added == 0.0F,
            "the fist hit that fires the technique adds " + added + " damage; the charge belongs to the second impact");
        helper.assertTrue(data.getFocus() == 0.0F, "Spark did not take the whole Focus");
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "no second impact is on its way after a full-Focus fist hit");

        // The second impact waits for its tick, then takes health.
        long now = player.level().getGameTime();
        int delay = DivergentFistRules.delayTicks(tuning);
        helper.assertTrue(DivergentFist.runDue(player, now + delay - 1) == 0, "the second impact came a tick early");
        float healthBefore = zombie.getHealth();
        helper.assertTrue(DivergentFist.runDue(player, now + delay) == 1, "the second impact did not come when it was due");
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(zombie.getHealth() < healthBefore,
                "the second impact took no health: the zombie has " + zombie.getHealth() + " of " + healthBefore);
        }
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a delivered impact is still waiting");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Nothing follows a fist hit that dealt no damage, and a second impact that the target
     * resists completely does not land: no stun, no health lost.
     */
    @GameTest(template = "empty")
    public static void aHitOrAnImpactThatDealsNothingDoesNotCount(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-zero-damage-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);

        // The technique fires on the fist hit, but the hit ends with 0 damage (blocked, or cut to 0).
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 0.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a fist hit that dealt no damage brought a second impact");

        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            // Resistance V takes all of a hit away. Minecraft still says the hit was accepted.
            zombie.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
            float healthBefore = zombie.getHealth();
            DivergentFist.Impact impact = DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
            helper.assertTrue(zombie.getHealth() == healthBefore, "full resistance let the second impact through");
            helper.assertTrue(!impact.landed(), "a second impact that took no health counts as landed");
            helper.assertTrue(!impact.stunned(), "a second impact that took no health stunned the target");
        }

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The hold of a charged Focus (the author's word of 2026-12-21): for {@code focus.holdSeconds}
     * after charging the Focus keeps its level, and only then the leak starts. Time "passes" by
     * telling the rule a later game time, so the test does not wait 20 seconds.
     */
    @GameTest(template = "empty")
    public static void aChargedFocusKeepsItsLevelBeforeItLeaks(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-hold-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        int hold = (int) Math.round(SorceryConfig.FOCUS_HOLD_SECONDS.get() * 20.0);
        long now = player.level().getGameTime();

        data.awaken();
        data.setCursedEnergy(ce.capacity());
        data.setFocus(0.0F);
        // One tick of the held Charge key: the Focus grows, and the hold starts here.
        FocusCharge.charge(player);
        float charged = data.getFocus();
        helper.assertTrue(charged > 0.0F, "one tick of charging added nothing to the Focus");

        if (hold >= 40) {
            FocusCharge.leakAfterHold(player, 20, now + 20);
            helper.assertTrue(data.getFocus() == charged, "the Focus leaked one second after charging: " + data.getFocus());
            FocusCharge.leakAfterHold(player, 20, now + hold);
            helper.assertTrue(data.getFocus() == charged, "the Focus leaked before its hold of " + hold + " ticks was over");
            helper.assertTrue(FocusCharge.holdSecondsLeft(player) > 0.0F, "the hold shows as over right after charging");
        }
        if (ce.focusLeakPerSecond() > 0.0F) {
            // One second after the hold has ended: one second of leak.
            FocusCharge.leakAfterHold(player, 20, now + hold + 20);
            helper.assertTrue(data.getFocus() < charged, "the Focus did not leak after its hold was over");
        }

        // Charging again starts the hold again.
        data.setFocus(0.5F);
        FocusCharge.charge(player);
        float again = data.getFocus();
        if (hold >= 40 && again > 0.5F) {
            FocusCharge.leakAfterHold(player, 20, player.level().getGameTime() + 20);
            helper.assertTrue(data.getFocus() == again, "charging again did not start the hold again");
        }

        data.reset();
        helper.succeed();
    }

    /**
     * What the technique is for (the author's word of 2026-12-21): the second impact comes
     * clearly after the punch, takes health and stuns. Here a second impact that takes health
     * from a real zombie puts it into Epic Fight's "hurt" state, which is the stun.
     */
    @GameTest(template = "empty")
    public static void aSecondImpactThatTakesHealthStunsTheTarget(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-stun-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);

        // The wait between the punch and the impact is the configured seconds, 20 ticks to a second.
        int expectedDelay = Math.max(1, Math.round(SorceryConfig.DIVERGENT_DELAY_SECONDS.get().floatValue() * 20.0F));
        helper.assertTrue(DivergentFistRules.delayTicks(tuning) == expectedDelay,
            "the second impact waits " + DivergentFistRules.delayTicks(tuning) + " ticks, expected " + expectedDelay);

        helper.assertTrue(!TrainingDummy.isStunned(zombie), "the zombie is stunned before anything hit it");
        float healthBefore = zombie.getHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(impact.landed(), "a second impact with damage did not land on a plain zombie");
            helper.assertTrue(zombie.getHealth() < healthBefore, "the second impact took no health");
            if (tuning.stunSeconds() > 0.0F) {
                helper.assertTrue(impact.stunned(), "a second impact that took health did not stun the zombie");
                helper.assertTrue(TrainingDummy.isStunned(zombie),
                    "Epic Fight does not hold the zombie in a hit animation right after the second impact");
            }
        }

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The charged dash punch knocks its target down for longer than the second impact waits, and
     * Epic Fight lets no fighter's hit through to a target that lies on the ground. Here a real
     * zombie is knocked down the way Epic Fight does it. First the fault itself: a plain hit by
     * the player takes nothing. Then the fix (the second half of {@code LivingEntityPatchMixin}):
     * the second impact takes health, gives no stun, and the zombie still lies knocked down.
     */
    @GameTest(template = "empty")
    public static void theSecondImpactReachesAKnockedDownTargetAndLeavesItDown(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-knockdown-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);

        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(zombie, LivingEntityPatch.class);
        helper.assertTrue(patch != null, "Epic Fight keeps no patch for a zombie");
        helper.assertTrue(!Stuns.isKnockedDown(zombie), "the zombie lies knocked down before anything hit it");
        // The length is the clip's own for a knockdown; Epic Fight ignores the number.
        helper.assertTrue(patch.applyStun(StunType.KNOCKDOWN, 2.0F), "Epic Fight has no knockdown clip for a zombie");
        helper.assertTrue(Stuns.isKnockedDown(zombie), "Epic Fight's state does not say knocked down right after the knockdown began");

        float healthBefore = zombie.getHealth();
        zombie.hurt(player.damageSources().playerAttack(player), 3.0F);
        helper.assertTrue(zombie.getHealth() == healthBefore,
            "a plain hit by a player took health from a knocked-down zombie: Epic Fight's rule this test rests on has changed");
        helper.assertTrue(Stuns.isKnockedDown(zombie), "the blocked plain hit got the zombie up");

        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(impact.landed(), "the second impact did not land on a knocked-down zombie");
            helper.assertTrue(zombie.getHealth() < healthBefore, "the second impact took no health from a knocked-down zombie");
            helper.assertTrue(!impact.stunned(), "the second impact stunned a zombie that already lay on the ground");
            helper.assertTrue(zombie.isAlive() && Stuns.isKnockedDown(zombie),
                "the second impact got the knocked-down zombie up, or killed it");
        }

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The training dummy of {@code /sorcery debug dummy}: a second impact lands on it and stuns
     * it like a real mob, and a few ticks later it is at full health again, alive and exactly
     * where it was put.
     */
    @GameTest(template = "empty")
    public static void theTrainingDummyTakesHitsStandsStillAndNeverDies(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-dummy-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        // absoluteVec turns a position inside the test's own little structure into a world position.
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        Husk dummy = TrainingDummy.spawn(helper.getLevel(), feet, 0.0F);
        helper.assertTrue(dummy != null && TrainingDummy.isDummy(dummy), "no training dummy was made");
        helper.assertTrue(dummy.isNoAi(), "the training dummy can still act");

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        float full = dummy.getMaxHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, dummy, TechniqueStage.SPARK, 1.0F);
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(impact.landed() && dummy.getHealth() < full, "the second impact did not take health from the dummy");
            if (tuning.stunSeconds() > 0.0F) {
                helper.assertTrue(impact.stunned() && TrainingDummy.isStunned(dummy), "the second impact did not stun the dummy");
            }
        }
        // More damage than a zombie's whole health, twice: a dummy must outlive any combo.
        dummy.invulnerableTime = 0;
        dummy.hurt(helper.getLevel().damageSources().generic(), 30.0F);
        dummy.invulnerableTime = 0;
        dummy.hurt(helper.getLevel().damageSources().generic(), 30.0F);
        helper.assertTrue(dummy.isAlive(), "60 damage killed the training dummy");

        helper.runAfterDelay(3, () -> {
            helper.assertTrue(dummy.isAlive(), "the training dummy died");
            helper.assertTrue(dummy.getHealth() == dummy.getMaxHealth(),
                "the training dummy did not heal: " + dummy.getHealth() + " of " + dummy.getMaxHealth());
            helper.assertTrue(dummy.position().distanceTo(feet) < 0.01,
                "the training dummy moved from " + feet + " to " + dummy.position());
            helper.assertTrue(TrainingDummy.removeNear(helper.getLevel(), feet, 4.0) == 1, "the training dummy was not removed");
            helper.assertTrue(!dummy.isAlive(), "a removed training dummy is still in the world");
            data.reset();
            helper.succeed();
        });
    }

    /**
     * The dev-only mod MmmMmmMmmMmm (mod id {@code dummmmmmy}, added to the test build on the
     * author's word of 2026-12-21) brings its own target dummy. The mod is not compiled against,
     * so the test finds the dummy's entity type by the mod's namespace. It proves that the mod
     * loads next to Epic Fight on a server and that a second impact counts as landed on its
     * dummy, which shows damage instead of dying. Without the mod there is nothing to test.
     */
    @GameTest(template = "empty")
    public static void theSecondImpactLandsOnTheTargetDummyOfTheDevMod(GameTestHelper helper) {
        if (!ModList.get().isLoaded("dummmmmmy")) {
            helper.succeed();
            return;
        }
        LivingEntity dummy = null;
        for (ResourceLocation id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (id.getNamespace().equals("dummmmmmy") && dummy == null) {
                Entity made = BuiltInRegistries.ENTITY_TYPE.get(id).create(helper.getLevel());
                if (made instanceof LivingEntity living) {
                    dummy = living;
                } else if (made != null) {
                    made.discard();
                }
            }
        }
        helper.assertTrue(dummy != null, "the mod dummmmmmy is loaded but registers no living entity");
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        dummy.moveTo(feet.x, feet.y, feet.z, 0.0F, 0.0F);
        helper.assertTrue(helper.getLevel().addFreshEntity(dummy), "the level refused the mod's target dummy");

        ServerPlayer player = testPlayer(helper, "sorcery-mod-dummy-test");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        DivergentFist.Impact impact = DivergentFist.strike(player, dummy, TechniqueStage.SPARK, 1.0F);
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(impact.landed() && impact.damage() > 0.0F,
                "a second impact on the mod's target dummy did not count as landed: damage " + impact.damage());
        }
        helper.assertTrue(dummy.isAlive(), "the second impact killed the mod's target dummy");

        dummy.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Control: the same technique takes only its price from the Focus, and a second mob hit by
     * the same swing takes nothing.
     */
    @GameTest(template = "empty")
    public static void atControlTheTechniqueTakesOnlyItsPrice(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-control-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, middle);
        Zombie second = helper.spawn(EntityType.ZOMBIE, middle);

        data.awaken();
        data.setTechniqueStage(TechniqueStage.CONTROL);
        data.setCursedEnergy(ce.capacity());
        data.setFocus(1.0F);

        float price = tuning.controlFocusCost();
        float added = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        float left = price >= 1.0F ? 0.0F : 1.0F - price;
        helper.assertTrue(Math.abs(data.getFocus() - left) < 0.001F,
            "after one technique at Control the Focus is " + data.getFocus() + ", expected " + left);
        helper.assertTrue(added == 0.0F,
            "the punch got " + added + " damage from the Focus; at Control too the charge belongs to the second impact");
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "no second impact is on its way at Control");

        // The second zombie of the same swing, in the same tick: nothing fires and nothing is taken.
        float before = data.getFocus();
        helper.assertTrue(FocusCharge.spendOnHit(player, second, ItemStack.EMPTY) == 0.0F,
            "the second mob of one swing got a charged hit");
        helper.assertTrue(data.getFocus() == before, "the second mob of one swing took from the Focus");
        DivergentFist.landed(player, second, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "one swing fired the technique twice");

        DivergentFist.runDue(player, player.level().getGameTime() + DivergentFistRules.delayTicks(tuning));
        zombie.discard();
        second.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * How the stages are reached. A Sorcerer with no stage who puts a full Focus into a fist
     * hit on a mob they are fighting earns Spark, and the technique fires on that very hit. A
     * kill by the second impact is counted, and enough of them open Control.
     * <p>
     * A feat needs a real fight, so the fight is opened directly on the stand-in player's combat
     * state. Feats cannot be earned in creative mode or on a peaceful server; the test server is
     * neither, and the test says so loudly if that ever changes.
     */
    @GameTest(template = "empty")
    public static void sparkIsEarnedByAFullFocusHitAndKillsOpenControl(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-ladder-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());

        // Outside a real fight nothing is earned. With no stage nothing fires, so the fist keeps the Focus.
        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.NONE, "Spark was earned outside a real fight");
        helper.assertTrue(data.getFocus() == 1.0F, "a fist hit with no stage took from the Focus: " + data.getFocus());
        helper.assertTrue(DivergentFist.waiting(player) == 0, "the technique fired with no stage");

        // The zombie "attacks": now it is a real fight.
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(zombie.getUUID());
        helper.assertTrue(FeatGrants.mayEarn(player) && FeatGrants.counts(player, zombie),
            "the stand-in player cannot earn feats on this server (creative mode or peaceful?), so this test proves nothing");

        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.SPARK, "a full-Focus fist hit in a real fight did not earn Spark");
        helper.assertTrue(data.hasFeat(Feats.SPARK.id()), "the Spark feat is not in the player data");
        helper.assertTrue(DivergentFist.waiting(player) == 1, "the hit that earned Spark did not fire the technique");

        // The second impact kills a zombie that is nearly dead: one kill by the technique.
        zombie.setHealth(1.0F);
        data.setTechniqueKills(Math.max(0, tuning.controlTechniqueKills() - 1));
        DivergentFist.runDue(player, player.level().getGameTime() + DivergentFistRules.delayTicks(tuning));
        if (fullImpact(TechniqueStage.SPARK) >= 2.0F && tuning.controlTechniqueKills() > 0) {
            helper.assertTrue(!zombie.isAlive(), "the second impact did not kill a zombie with 1 health");
            helper.assertTrue(data.getTechniqueKills() == tuning.controlTechniqueKills(),
                "the kill by the second impact was not counted: " + data.getTechniqueKills());
            helper.assertTrue(data.getTechniqueStage() == TechniqueStage.CONTROL, "enough kills by the technique did not open Control");
            helper.assertTrue(data.hasFeat(Feats.CONTROL.id()), "the Control feat is not in the player data");
        }

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Plan decision 1.7: the second impact gives no cursed energy. It has its own damage type,
     * so the rule that pays a Sorcerer for a melee hit does not see it. The impact here is a
     * real one on a real zombie, and the game's damage events run as in a fight.
     */
    @GameTest(template = "empty")
    public static void theSecondImpactGivesNoCursedEnergy(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-impact-no-ce-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(10.0F);
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(zombie.getUUID());

        float healthBefore = zombie.getHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
        if (fullImpact(TechniqueStage.SPARK) > 0.0F) {
            helper.assertTrue(impact.landed() && zombie.getHealth() < healthBefore,
                "the second impact took no health, so this test proves nothing");
        }
        helper.assertTrue(data.getCursedEnergy() == 10.0F,
            "the second impact changed the cursed energy from 10 to " + data.getCursedEnergy());

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * A punch that fires the technique but can bring no second impact keeps the Focus (roadmap
     * question 83): the punch that kills its target, and the punch that deals no damage. The
     * hit is driven the way the game's events drive it: the Focus is spent just before the hit,
     * then the hit "lands" with its damage.
     */
    @GameTest(template = "empty")
    public static void aPunchThatBringsNoSecondImpactKeepsTheFocus(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-focus-back-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        if (!(tuning.sparkFocusCost() > 0.0F)) {
            // An edited config in which Spark costs nothing: there is no Focus to give back.
            data.reset();
            helper.succeed();
            return;
        }

        // The punch deals no damage: something stopped it.
        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(data.getFocus() < 1.0F, "a full-Focus fist hit at Spark took nothing from the Focus");
        DivergentFist.landed(player, zombie, 0.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a punch that dealt no damage scheduled a second impact");
        helper.assertTrue(Math.abs(data.getFocus() - 1.0F) < 0.001F,
            "a punch that dealt no damage did not give the Focus back: " + data.getFocus());

        // The punch kills the target by itself. Two ticks later: the technique fires once per
        // tick, so a second punch in the same tick would take nothing and prove nothing.
        helper.runAfterDelay(2, () -> {
            data.setFocus(1.0F);
            FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
            helper.assertTrue(data.getFocus() < 1.0F, "the second full-Focus fist hit took nothing from the Focus");
            zombie.setHealth(0.0F);
            DivergentFist.landed(player, zombie, 5.0F);
            helper.assertTrue(DivergentFist.waiting(player) == 0, "a punch that killed its target scheduled a second impact");
            helper.assertTrue(Math.abs(data.getFocus() - 1.0F) < 0.001F,
                "a punch that killed its target did not give the Focus back: " + data.getFocus());
            zombie.discard();
            data.reset();
            helper.succeed();
        });
    }

    /**
     * The target dies during the wait between the punch and the second impact, for example by
     * the next punch of the combo. The impact has nothing to hit, the Focus was not used, and
     * it goes back (roadmap question 85).
     */
    @GameTest(template = "empty")
    public static void aTargetThatDiesBeforeTheSecondImpactGivesTheFocusBack(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-focus-back-wait-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        if (!(tuning.sparkFocusCost() > 0.0F)) {
            // An edited config in which Spark costs nothing: there is no Focus to give back.
            zombie.discard();
            data.reset();
            helper.succeed();
            return;
        }

        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(data.getFocus() < 1.0F, "a full-Focus fist hit at Spark took nothing from the Focus");
        DivergentFist.landed(player, zombie, 3.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "a full-Focus fist hit at Spark scheduled no second impact");

        zombie.setHealth(0.0F);
        long due = helper.getLevel().getGameTime() + DivergentFistRules.delayTicks(tuning);
        helper.assertTrue(DivergentFist.runDue(player, due) == 1, "the second impact was not due after its delay");
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a second impact is still waiting for a dead target");
        helper.assertTrue(Math.abs(data.getFocus() - 1.0F) < 0.001F,
            "a target that died during the wait did not give the Focus back: " + data.getFocus());

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * A player who dies while a second impact is on its way gets nothing of it after the
     * respawn: the respawned player is handed neither the impact nor the Focus (roadmap
     * question 85). The trap: the game gives the respawned player the id of the dead one, and
     * two entities with the same id are equal, so a map keyed by the player hands the new
     * player the dead one's entry. The game's respawn is not played here. A second stand-in
     * player gets the first one's id, which is what the respawn does; the test first shows the
     * trap, then that {@code forgetAfterDeath} with the dead player closes it.
     */
    @GameTest(template = "empty")
    public static void aDeathForgetsTheSecondImpactOnItsWay(GameTestHelper helper) {
        ServerPlayer dead = testPlayer(helper, "sorcery-impact-death-test");
        ServerPlayer respawned = testPlayer(helper, "sorcery-impact-respawn-test");
        SorceryData data = SorceryPlayers.get(dead);
        SorceryData respawnedData = SorceryPlayers.get(respawned);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setTechniqueStage(TechniqueStage.SPARK);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        respawnedData.awaken();

        data.setFocus(1.0F);
        FocusCharge.spendOnHit(dead, zombie, ItemStack.EMPTY);
        DivergentFist.landed(dead, zombie, 3.0F);
        helper.assertTrue(DivergentFist.waiting(dead) == 1, "a full-Focus fist hit at Spark scheduled no second impact");
        float healthBefore = zombie.getHealth();
        float respawnedFocusBefore = respawnedData.getFocus();

        int ownId = respawned.getId();
        respawned.setId(dead.getId());
        try {
            helper.assertTrue(DivergentFist.waiting(respawned) == 1,
                "a player with the dead player's id is not handed its waiting impact: the trap this test is about has changed");

            DivergentFist.forgetAfterDeath(dead);
            helper.assertTrue(DivergentFist.waiting(respawned) == 0, "a second impact is still waiting for the respawned player");
            long due = helper.getLevel().getGameTime() + DivergentFistRules.delayTicks(tuning);
            helper.assertTrue(DivergentFist.runDue(respawned, due) == 0, "a second impact fell due for the respawned player");
            helper.assertTrue(zombie.getHealth() == healthBefore, "a second impact hit the zombie after the player's death");
            helper.assertTrue(respawnedData.getFocus() == respawnedFocusBefore,
                "the respawned player got Focus from the dead player's punch: " + respawnedData.getFocus());
        } finally {
            // The stand-in players are shared by the server's tests; this one gets its own id back.
            respawned.setId(ownId);
        }

        zombie.discard();
        data.reset();
        respawnedData.reset();
        helper.succeed();
    }

    /**
     * The command scheme of 2026-12-22 (plan decisions 0.16 and 0.17): each of the words sets
     * what it names, only for a source with operator rights, and the words of the old scheme
     * do nothing any more. The lines are typed through the server's own command dispatcher,
     * with the stand-in player as the one who types, so no player name is needed.
     * {@code /sorcery config} alone is not typed here: in a game it opens a screen on the client.
     */
    @GameTest(template = "empty")
    public static void theCommandsOfTheNewSchemeSetWhatTheyName(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-command-test");
        SorceryData data = SorceryPlayers.get(player);
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack operator = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        CommandSourceStack plainPlayer = player.createCommandSourceStack().withPermission(0).withSuppressedOutput();

        server.getCommands().performPrefixedCommand(plainPlayer, "sorcery path sorcerer");
        helper.assertTrue(!data.isSorcerer(), "a source without operator rights changed the path");
        server.getCommands().performPrefixedCommand(operator, "sorcery path sorcerer");
        helper.assertTrue(data.isSorcerer(), "/sorcery path sorcerer did not make a Sorcerer");

        server.getCommands().performPrefixedCommand(operator, "sorcery stage spark");
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.SPARK, "/sorcery stage spark did not set the stage");
        server.getCommands().performPrefixedCommand(operator, "sorcery stage mastery");
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.SPARK, "a stage that is not built yet was set");

        server.getCommands().performPrefixedCommand(operator, "sorcery melee todo");
        helper.assertTrue(data.getFightingStyle() == com.sorcery.epicfightsorcery.data.FightingStyle.BRACED,
            "/sorcery melee todo did not set the style: " + data.getFightingStyle());

        server.getCommands().performPrefixedCommand(operator, "sorcery energy 42");
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F, "/sorcery energy 42 left " + data.getCursedEnergy());
        server.getCommands().performPrefixedCommand(operator, "sorcery energy focus 50");
        helper.assertTrue(Math.abs(data.getFocus() - 0.5F) < 0.001F, "/sorcery energy focus 50 is not half a Focus: " + data.getFocus());
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F, "setting the Focus changed the cursed energy");

        // A feat by its short name; granting it opens its CE step, which is why "cestep" is gone.
        com.sorcery.epicfightsorcery.data.CeStep guard = com.sorcery.epicfightsorcery.data.CeStep.CE_GUARD;
        helper.assertTrue(!data.hasCeStep(guard), "a fresh Sorcerer already has CE Guard");
        server.getCommands().performPrefixedCommand(operator, "sorcery feats grant ce_guard");
        helper.assertTrue(data.hasCeStep(guard) && data.getFeats().contains(Feats.CE_GUARD.id()),
            "/sorcery feats grant ce_guard did not grant the feat and open its step");
        server.getCommands().performPrefixedCommand(operator, "sorcery feats revoke ce_guard");
        helper.assertTrue(!data.getFeats().contains(Feats.CE_GUARD.id()), "/sorcery feats revoke ce_guard left the feat");

        // The words of the old scheme are gone: none of these lines may change anything.
        server.getCommands().performPrefixedCommand(operator, "sorcery set ce 99");
        server.getCommands().performPrefixedCommand(operator, "sorcery set stage control");
        server.getCommands().performPrefixedCommand(operator, "sorcery cestep unlock ce_rush");
        server.getCommands().performPrefixedCommand(operator, "sorcery reset");
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F && data.getTechniqueStage() == TechniqueStage.SPARK
            && !data.hasCeStep(com.sorcery.epicfightsorcery.data.CeStep.CE_RUSH) && data.isSorcerer(),
            "a command of the old scheme still does something");

        // Reading commands must not fail or change anything.
        server.getCommands().performPrefixedCommand(operator, "sorcery");
        server.getCommands().performPrefixedCommand(operator, "sorcery stats");
        helper.assertTrue(data.isSorcerer() && data.getTechniqueStage() == TechniqueStage.SPARK, "a reading command changed the player");

        // The debug word exists in this run, which is not a built jar.
        helper.assertTrue(com.sorcery.epicfightsorcery.command.SorceryCommand.debugIsRegistered(),
            "the debug word is not registered in a run that is not a built jar");
        server.getCommands().performPrefixedCommand(operator, "sorcery debug off");
        helper.assertTrue(!com.sorcery.epicfightsorcery.testui.TestUi.isOn(player), "/sorcery debug off left debug mode on");
        player.removeData(SorceryAttachments.DEBUG_MODE);

        server.getCommands().performPrefixedCommand(operator, "sorcery stats reset");
        helper.assertTrue(!data.isSorcerer() && data.getTechniqueStage() == TechniqueStage.NONE,
            "/sorcery stats reset did not bring back a new player");
        helper.succeed();
    }

    /**
     * Plan decision 1.10: {@code /sorcery config profile} ({@code /sorcery set profile} until the
     * command scheme of 2026-12-22) changes the numbers of the whole world at once. The command is typed here through the server's own command dispatcher: an operator's
     * line switches the profile and the next second impact is stronger; the same line from a
     * source without operator rights changes nothing; a profile that is not built yet cannot
     * be picked (decision 1.16). The profile the server started with is put back at the end,
     * also when a check fails, so no other test sees the change.
     */
    @GameTest(template = "empty")
    public static void theProfileCommandChangesTheNextImpactForOperatorsOnly(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-profile-test");
        SorceryData data = SorceryPlayers.get(player);
        MinecraftServer server = helper.getLevel().getServer();
        // The server's own command source has every right; withPermission lowers it.
        CommandSourceStack operator = server.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        CommandSourceStack plainPlayer = server.createCommandSourceStack().withPermission(0).withSuppressedOutput();
        BalanceProfile before = SorceryConfig.profile();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        try {
            data.awaken();
            data.setTechniqueStage(TechniqueStage.SPARK);

            server.getCommands().performPrefixedCommand(operator, "sorcery config profile balanced");
            helper.assertTrue(SorceryConfig.profile() == BalanceProfile.BALANCED, "an operator could not set the profile balanced");
            float balancedImpact = fullImpact(TechniqueStage.SPARK);
            float balancedGain = SorceryConfig.ceTuning().gainPerDamageDealt();
            zombie.setHealth(zombie.getMaxHealth());
            DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
            float lostInBalanced = zombie.getMaxHealth() - zombie.getHealth();

            server.getCommands().performPrefixedCommand(plainPlayer, "sorcery config profile canon");
            helper.assertTrue(SorceryConfig.profile() == BalanceProfile.BALANCED, "a source without operator rights changed the profile");
            server.getCommands().performPrefixedCommand(operator, "sorcery config profile hardcore");
            helper.assertTrue(SorceryConfig.profile() == BalanceProfile.BALANCED, "a profile that is not built yet was picked");

            server.getCommands().performPrefixedCommand(operator, "sorcery config profile canon");
            helper.assertTrue(SorceryConfig.profile() == BalanceProfile.CANON, "an operator could not set the profile canon");
            helper.assertTrue(SorceryConfig.divergentTuning().profile().equals(SorceryConfig.profileNumbers(BalanceProfile.CANON)),
                "the technique does not use Canon's numbers right after the switch");
            float canonImpact = fullImpact(TechniqueStage.SPARK);
            zombie.setHealth(zombie.getMaxHealth());
            DivergentFist.strike(player, zombie, TechniqueStage.SPARK, 1.0F);
            float lostInCanon = zombie.getMaxHealth() - zombie.getHealth();

            // With the default numbers Canon hits harder and pays more; an edited config may not differ.
            if (canonImpact > balancedImpact) {
                helper.assertTrue(lostInCanon > lostInBalanced,
                    "after the switch to Canon the impact took " + lostInCanon + " health, in Balanced " + lostInBalanced);
            }
            if (SorceryConfig.profileNumbers(BalanceProfile.CANON).ceGainOnHitDealt() != balancedGain) {
                helper.assertTrue(SorceryConfig.ceTuning().gainPerDamageDealt() != balancedGain,
                    "the cursed energy for a hit did not change with the profile");
            }
        } finally {
            SorceryConfig.useProfile(before);
            SorceryConfig.saveProfile();
            zombie.discard();
            data.reset();
        }
        helper.succeed();
    }
}
