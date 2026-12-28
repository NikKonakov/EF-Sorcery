package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadder;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.progress.feat.FeatGrants;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * GameTests of Divergent Fist and the four steps of its style ladder (roadmap steps 3.2 and 3.3,
 * build plan {@code docs/archive/divergent-fist-v0.1.md} blocks 1 and 2). They run inside the real
 * dedicated server of the "server-start" check, like the ones in {@link SorceryGameTests}, which
 * explains how such a test works.
 * <p>
 * No Epic Fight punch is thrown in these tests. They call the same methods the game's events
 * call, in the same order, with a stand-in player and a real zombie; two of them send a plain
 * vanilla punch ({@code Player.attack}'s damage) where the game's own events must do the work. So they prove the rules, the config
 * behind them, the damage type's data file and that Epic Fight accepts the second impact. That
 * Epic Fight's hooks fire for a real punch shows only in the author's game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "techniquegametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class TechniqueGameTests {

    private TechniqueGameTests() {
    }

    /** What one second impact of a full Focus deals at a step with the loaded config: no armor on the Sorcerer, default style. */
    private static float fullImpact(StyleStep step) {
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        float spent = DivergentFistRules.planHit(step, 1.0F, true, true, false, tuning).focusSpent();
        return DivergentFistRules.impactDamage(step, spent, 1.0F, tuning);
    }

    /** Opens a real fight between the stand-in player and a mob, as a mob's attack does in a game. */
    static void openFight(GameTestHelper helper, ServerPlayer player, LivingEntity mob) {
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(mob.getUUID());
        helper.assertTrue(FeatGrants.mayEarn(player) && FeatGrants.counts(player, mob),
            "the stand-in player cannot earn anything on this server (creative mode or peaceful?), so this test proves nothing");
    }

    /** The numbers of Divergent Fist and of the style ladder reach the rules from the config the server has loaded. */
    @GameTest(template = "empty")
    public static void theFistNumbersComeFromTheLoadedConfig(GameTestHelper helper) {
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        StyleLadderRules.Tuning ladder = tuning.ladder();
        helper.assertTrue(ladder.equals(SorceryConfig.DIVERGENT.styleLadderTuning()),
            "Divergent Fist and the style ladder read two different sets of step numbers");
        helper.assertTrue(ladder.lagMinFocus() == SorceryConfig.DIVERGENT.lagMinFocus.get().floatValue(),
            "steps.lagMinFocus did not reach the ladder's numbers");
        helper.assertTrue(ladder.impactsLag() == SorceryConfig.DIVERGENT.impactsLag.get()
                && ladder.impactsEcho() == SorceryConfig.DIVERGENT.impactsEcho.get()
                && ladder.impactsRhythm() == SorceryConfig.DIVERGENT.impactsRhythm.get()
                && ladder.impactsMastery() == SorceryConfig.DIVERGENT.impactsMastery.get(),
            "the impacts per step did not reach the ladder's numbers");
        helper.assertTrue(ladder.echoKills() == SorceryConfig.DIVERGENT.echoKills.get()
                && ladder.killsPerSpecial() == SorceryConfig.DIVERGENT.rhythmKillsPerSpecial.get()
                && ladder.specialKillSeconds() == SorceryConfig.DIVERGENT.rhythmKillSeconds.get().floatValue()
                && ladder.masteryCleanKills() == SorceryConfig.DIVERGENT.masteryCleanKills.get()
                && ladder.combatMinutes() == SorceryConfig.DIVERGENT.combatMinutes.get(),
            "the goals of the steps did not reach the ladder's numbers");
        helper.assertTrue(tuning.profile().equals(SorceryConfig.BALANCE.profileNumbers(SorceryConfig.BALANCE.profile())),
            "the numbers of the balance profile in use did not reach the fist's numbers");
        helper.assertTrue(SorceryConfig.ceTuning().gainPerDamageDealt() == tuning.profile().ceGainOnHitDealt()
                && SorceryConfig.ceTuning().gainPerDamageTaken() == tuning.profile().ceGainOnHitTaken(),
            "the cursed energy gains of the balance profile in use did not reach the CE numbers");
        helper.assertTrue(tuning.stunSeconds() == SorceryConfig.DIVERGENT.stunSeconds.get().floatValue(),
            "divergent.impactStunSeconds did not reach the fist's numbers");
        helper.assertTrue(tuning.delaySeconds() == SorceryConfig.DIVERGENT.delaySeconds.get().floatValue(),
            "divergent.impactDelaySeconds did not reach the fist's numbers");
        helper.succeed();
    }

    /**
     * Lag, the step every Sorcerer starts on (plan decision 2.3: nothing has to be earned
     * first): a fist hit with a full Focus spends all of it and adds nothing to the punch itself
     * (plan decision 1.1), and after the configured delay the second impact takes health from
     * the same zombie. A half-full Focus brings none and is kept (decision 1.12); a sword
     * brings none and spends its charge on the hit as before.
     */
    @GameTest(template = "empty")
    public static void atLagAFullFocusFistHitBringsASecondImpact(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-spark-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        // No step is set: a Sorcerer who has just awakened is at Lag.
        helper.assertTrue(data.getStyleStep() == StyleStep.LAG, "a new Sorcerer does not start at Lag: " + data.getStyleStep());
        data.setCursedEnergy(ce.capacity());

        // Half a Focus is below Lag's threshold: nothing fires, the punch gets nothing, and
        // the Focus is kept, because a fist has no bonus left to burn it for.
        if (DivergentFistRules.focusNeeded(StyleStep.LAG, tuning) > 0.5F) {
            data.setFocus(0.5F);
            float addedBelow = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
            DivergentFist.landed(player, zombie, 1.0F);
            helper.assertTrue(addedBelow == 0.0F, "a fist hit below the price added " + addedBelow + " damage");
            helper.assertTrue(data.getFocus() == 0.5F, "a fist hit below the price took from the Focus: " + data.getFocus());
            helper.assertTrue(DivergentFist.waiting(player) == 0, "half a Focus fired Divergent Fist at Lag");
        }

        // A full Focus in a sword: weapons never fire it, and the charge goes into the hit as before.
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        data.setFocus(1.0F);
        float addedBySword = FocusCharge.spendOnHit(player, zombie, sword);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a sword fired Divergent Fist");
        helper.assertTrue(data.getFocus() == 0.0F, "a charged sword hit left something in the Focus");
        if (ce.chargedHitDamage() > 0.0F && SorceryConfig.weaponTuning().efficiency() > 0.0F) {
            helper.assertTrue(addedBySword > 0.0F, "a charged sword hit added no damage");
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // A full Focus in a fist.
        data.setFocus(1.0F);
        float added = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(added == 0.0F,
            "the fist hit that fires Divergent Fist adds " + added + " damage; the charge belongs to the second impact");
        helper.assertTrue(data.getFocus() == 0.0F, "Lag did not take the whole Focus");
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "no second impact is on its way after a full-Focus fist hit");

        // The second impact waits for its tick, then takes health.
        long now = player.level().getGameTime();
        int delay = DivergentFistRules.delayTicks(tuning);
        helper.assertTrue(DivergentFist.runDue(player, now + delay - 1) == 0, "the second impact came a tick early");
        float healthBefore = zombie.getHealth();
        helper.assertTrue(DivergentFist.runDue(player, now + delay) == 1, "the second impact did not come when it was due");
        if (fullImpact(StyleStep.LAG) > 0.0F) {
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-zero-damage-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);

        // Divergent Fist fires on the fist hit, but the hit ends with 0 damage (blocked, or cut to 0).
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 0.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a fist hit that dealt no damage brought a second impact");

        if (fullImpact(StyleStep.LAG) > 0.0F) {
            // Resistance V takes all of a hit away. Minecraft still says the hit was accepted.
            zombie.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 4));
            float healthBefore = zombie.getHealth();
            DivergentFist.Impact impact = DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
            helper.assertTrue(zombie.getHealth() == healthBefore, "full resistance let the second impact through");
            helper.assertTrue(!impact.landed(), "a second impact that took no health counts as landed");
            helper.assertTrue(!impact.stunned(), "a second impact that took no health stunned the target");
        }

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The hold of a charged Focus: for {@code focus.holdSeconds}
     * after charging the Focus keeps its level, and only then the leak starts. Time "passes" by
     * telling the rule a later game time, so the test does not wait 20 seconds.
     */
    @GameTest(template = "empty")
    public static void aChargedFocusKeepsItsLevelBeforeItLeaks(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-hold-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        int hold = (int) Math.round(SorceryConfig.ENERGY.focusHoldSeconds.get() * 20.0);
        long now = player.level().getGameTime();

        data.awaken();
        data.setCursedEnergy(ce.capacity());
        data.setFocus(0.0F);
        // A blow that lands fills the Focus, and the hold starts here.
        Zombie filler = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        FocusGain.blowIsOver(player);
        FocusGain.blowLanded(player, filler, 3.0F, ItemStack.EMPTY);
        float charged = data.getFocus();
        helper.assertTrue(charged > 0.0F, "a blow that landed added nothing to the Focus");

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

        // The next gain starts the hold again.
        data.setFocus(0.5F);
        FocusGain.blowIsOver(player);
        FocusGain.blowLanded(player, filler, 3.0F, ItemStack.EMPTY);
        float again = data.getFocus();
        if (hold >= 40 && again > 0.5F) {
            FocusCharge.leakAfterHold(player, 20, player.level().getGameTime() + 20);
            helper.assertTrue(data.getFocus() == again, "the next gain did not start the hold again");
        }
        filler.discard();

        data.reset();
        helper.succeed();
    }

    /**
     * What Divergent Fist is for: the second impact comes
     * clearly after the punch, takes health and stuns. Here a second impact that takes health
     * from a real zombie puts it into Epic Fight's "hurt" state, which is the stun.
     */
    @GameTest(template = "empty")
    public static void aSecondImpactThatTakesHealthStunsTheTarget(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-stun-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setStyleStep(StyleStep.LAG);

        // The wait between the punch and the impact is the configured seconds, 20 ticks to a second.
        int expectedDelay = Math.max(1, Math.round(SorceryConfig.DIVERGENT.delaySeconds.get().floatValue() * 20.0F));
        helper.assertTrue(DivergentFistRules.delayTicks(tuning) == expectedDelay,
            "the second impact waits " + DivergentFistRules.delayTicks(tuning) + " ticks, expected " + expectedDelay);

        helper.assertTrue(!TrainingDummy.isStunned(zombie), "the zombie is stunned before anything hit it");
        float healthBefore = zombie.getHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        if (fullImpact(StyleStep.LAG) > 0.0F) {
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-knockdown-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setStyleStep(StyleStep.LAG);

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

        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        if (fullImpact(StyleStep.LAG) > 0.0F) {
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
     * The training dummy of {@code /sorcery dummy}: a second impact lands on it and stuns
     * it like a real mob, and a few ticks later it is at full health again, alive and exactly
     * where it was put.
     */
    @GameTest(template = "empty")
    public static void theTrainingDummyTakesHitsStandsStillAndNeverDies(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-dummy-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        // absoluteVec turns a position inside the test's own little structure into a world position.
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        Husk dummy = TrainingDummy.spawn(helper.getLevel(), feet, 0.0F);
        helper.assertTrue(dummy != null && TrainingDummy.isDummy(dummy), "no training dummy was made");
        helper.assertTrue(dummy.isNoAi(), "the training dummy can still act");

        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        float full = dummy.getMaxHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, dummy, StyleStep.LAG, 1.0F);
        if (fullImpact(StyleStep.LAG) > 0.0F) {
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
     * The dummy that can be thrown ({@code /sorcery dummy flying}; the author: "a dummy for debugging that can be thrown",
     * "when it is not touched, it teleports to the place where it was spawned"). It does nothing by itself, a push moves it,
     * and it is back at its place only once nobody has hit it for the set time: a hit in between starts the count anew.
     * Stunned, its name says so, and no longer when the stun is over.
     */
    @GameTest(template = "empty", timeoutTicks = 300)
    public static void theDummyThatFliesIsMovedByAPushAndIsBackOnceNobodyHitsIt(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        // Its body falls like any mob's, so it gets a floor of its own.
        for (int x = 0; x < 3; x++) {
            for (int z = 0; z < 3; z++) {
                helper.setBlock(new BlockPos(x, 0, z), Blocks.STONE);
            }
        }
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        double usual = SorceryConfig.WORLD.dummyBackAfterSeconds.get();
        // One second, the shortest: 20 ticks.
        SorceryConfig.WORLD.dummyBackAfterSeconds.set(1.0);
        Husk dummy = TrainingDummy.spawn(level, feet, 0.0F, TrainingDummy.Kind.ENDLESS, true);
        helper.assertTrue(dummy != null && TrainingDummy.isDummy(dummy) && TrainingDummy.flies(dummy) && !TrainingDummy.isMortal(dummy),
            "no dummy that flies was made");
        helper.assertTrue(!dummy.isNoAi(), "nothing can move the dummy that flies");
        helper.assertTrue(dummy.getAttributeValue(Attributes.MOVEMENT_SPEED) == 0.0, "the dummy that flies can walk");
        String plain = TrainingDummy.nameOf(TrainingDummy.Kind.ENDLESS, TrainingDummy.Helpless.NO).getString();
        helper.assertTrue(TrainingDummy.nameOf(TrainingDummy.Kind.ENDLESS, TrainingDummy.Helpless.KNOCKED_DOWN).getString().contains("KNOCKED DOWN"),
            "a dummy on its back has no word for it");

        helper.runAfterDelay(4, () -> {
            helper.assertTrue(dummy.goalSelector.getAvailableGoals().isEmpty() && dummy.targetSelector.getAvailableGoals().isEmpty()
                && dummy.getTarget() == null, "the dummy that flies still wants something");
            helper.assertTrue(dummy.position().distanceTo(feet) < 0.05, "left alone, the dummy went from " + feet + " to " + dummy.position());
            helper.assertTrue(dummy.getName().getString().equals(plain), "its name is " + dummy.getName().getString());
            dummy.setDeltaMovement(0.0, 0.3, 0.12);
            dummy.hurtMarked = true;
        });
        helper.runAfterDelay(16, () -> {
            helper.assertTrue(dummy.position().distanceTo(feet) > 0.2, "a push did not move the dummy that flies: " + dummy.position());
            // 12 ticks after the push: without this hit it would be back 8 ticks from now.
            dummy.invulnerableTime = 0;
            dummy.hurt(level.damageSources().generic(), 1.0F);
        });
        helper.runAfterDelay(30, () ->
            helper.assertTrue(dummy.position().distanceTo(feet) > 0.2, "the dummy was back although it had just been hit"));
        helper.runAfterDelay(100, () -> {
            helper.assertTrue(dummy.isAlive() && dummy.position().distanceTo(feet) < 0.05,
                "nobody hit the dummy for four seconds and it is not back: " + dummy.position() + ", its place " + feet);
            // A stun as a blow of the mod gives it, a second long: one asked of Epic Fight directly is over after three ticks (combat/rules/Stuns).
            helper.assertTrue(Stuns.apply(dummy, 1.0F) && TrainingDummy.isStunned(dummy), "the dummy took no stun");
        });
        helper.runAfterDelay(103, () -> helper.assertTrue(dummy.getName().getString().contains("STUNNED") && dummy.isCustomNameVisible(),
            "three ticks into a stun of a second the dummy's name is " + dummy.getName().getString() + ", stunned: " + TrainingDummy.isStunned(dummy)));
        helper.runAfterDelay(180, () -> {
            helper.assertTrue(!TrainingDummy.isStunned(dummy) && dummy.getName().getString().equals(plain),
                "after the stun its name is " + dummy.getName().getString());
            SorceryConfig.WORLD.dummyBackAfterSeconds.set(usual);
            helper.assertTrue(TrainingDummy.removeNear(level, feet, 4.0) == 1, "the dummy that flies was not removed");
            helper.succeed();
        });
    }

    /**
     * The dummy that shoots ({@code /sorcery dummy shooter}; the author: "a dummy that can shoot forward"). It stands like the
     * ordinary one, and at the set pace an arrow of its own leaves it the way it looks, not in its first tick. Each arrow is
     * taken away at once here: the room is small and other tests stand around it.
     */
    @GameTest(template = "empty")
    public static void theDummyThatShootsLetsAnArrowGoStraightAheadAtItsPace(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        double usual = SorceryConfig.WORLD.dummyShotEverySeconds.get();
        // Half a second, the fastest: 10 ticks.
        SorceryConfig.WORLD.dummyShotEverySeconds.set(0.5);
        Husk dummy = TrainingDummy.spawn(level, feet, 0.0F, TrainingDummy.Kind.SHOOTER, true);
        helper.assertTrue(dummy != null && TrainingDummy.isDummy(dummy) && TrainingDummy.shoots(dummy) && !TrainingDummy.isMortal(dummy),
            "no dummy that shoots was made");
        helper.assertTrue(dummy.isNoAi() && !TrainingDummy.flies(dummy), "the dummy that shoots can leave its place");
        helper.assertTrue(TrainingDummy.kindOf(dummy) == TrainingDummy.Kind.SHOOTER, "it is known as " + TrainingDummy.kindOf(dummy));
        // Yaw 0 looks along +z.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, 0.0F);
        AABB around = AABB.ofSize(feet, 12.0, 8.0, 12.0);
        List<Integer> shotAt = new ArrayList<>();
        for (int tick = 0; tick <= 24; tick++) {
            int now = tick;
            helper.runAfterDelay(tick, () -> {
                for (Arrow arrow : level.getEntitiesOfClass(Arrow.class, around, each -> each.getOwner() == dummy)) {
                    helper.assertTrue(arrow.getDeltaMovement().normalize().dot(ahead) > 0.95,
                        "its arrow flies " + arrow.getDeltaMovement() + ", ahead is " + ahead);
                    helper.assertTrue(arrow.pickup == AbstractArrow.Pickup.DISALLOWED, "its arrow can be picked up");
                    shotAt.add(now);
                    arrow.discard();
                }
            });
        }
        helper.runAfterDelay(25, () -> {
            SorceryConfig.WORLD.dummyShotEverySeconds.set(usual);
            helper.assertTrue(shotAt.size() == 2, "in 25 ticks at a pace of 10 it shot at " + shotAt);
            helper.assertTrue(shotAt.getFirst() >= 8 && shotAt.get(1) - shotAt.getFirst() == 10, "it shot at " + shotAt);
            helper.assertTrue(dummy.position().distanceTo(feet) < 0.01, "the dummy that shoots moved to " + dummy.position());
            helper.assertTrue(TrainingDummy.removeNear(level, feet, 4.0) == 1, "the dummy that shoots was not removed");
            helper.succeed();
        });
    }

    /**
     * The dummy that can die ({@code /sorcery dummy mortal}, the author's request):
     * it has a husk's ordinary health, a player's hit on it opens a real fight
     * although it never attacks, a kill of it by the second impact counts toward Echo, and
     * a second and a half after its death a new one stands at the same place. That time is
     * made to "pass" by handing the respawn list a later tick.
     */
    @GameTest(template = "empty")
    public static void theMortalDummyDiesCountsForTheStepsAndComesBack(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-mortal-dummy-test");
        SorceryData data = SorceryPlayers.get(player);
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();
        Vec3 feet = helper.absoluteVec(new Vec3(1.5, 1.0, 1.5));
        AABB around = AABB.ofSize(feet, 2.0, 2.0, 2.0);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        Husk dummy = TrainingDummy.spawn(level, feet, 0.0F, TrainingDummy.Kind.MORTAL);
        helper.assertTrue(dummy != null && TrainingDummy.isDummy(dummy) && TrainingDummy.isMortal(dummy), "no mortal dummy was made");
        helper.assertTrue(dummy.isNoAi(), "the mortal dummy can still act");
        helper.assertTrue(dummy.getMaxHealth() <= 40.0F, "the mortal dummy has the endless dummy's health: " + dummy.getMaxHealth());
        // The Cursed one is a Cursed mob, which is what Mastery asks for.
        Husk cursed = TrainingDummy.spawn(level, feet.add(0.0, 0.0, 1.0), 0.0F, TrainingDummy.Kind.CURSED);
        helper.assertTrue(cursed != null && TrainingDummy.isMortal(cursed) && cursed.getType().is(SorceryTags.CURSED_MOBS),
            "the Cursed dummy is not a Cursed mob that can die");
        cursed.discard();

        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        helper.assertTrue(!FeatGrants.counts(player, dummy), "a dummy nobody has hit already counts as a real fight");

        // The player's punch: the dummy never attacked, and still the fight is open now.
        float full = dummy.getHealth();
        dummy.hurt(player.damageSources().playerAttack(player), 2.0F);
        helper.assertTrue(dummy.getHealth() < full, "the player's hit took no health from the mortal dummy");
        helper.assertTrue(FeatGrants.mayEarn(player) && FeatGrants.counts(player, dummy),
            "the player's hit on a mortal dummy did not open a real fight (creative mode or peaceful?)");

        if (fullImpact(StyleStep.LAG) >= 2.0F) {
            int before = data.getStyleCount();
            dummy.setHealth(1.0F);
            dummy.invulnerableTime = 0;
            DivergentFist.Impact impact = DivergentFist.strike(player, dummy, StyleStep.LAG, 1.0F);
            helper.assertTrue(impact.killed() && !dummy.isAlive(), "the second impact did not kill a mortal dummy with 1 health");
            helper.assertTrue(data.getStyleCount() == before + 1 || data.getStyleStep() == StyleStep.ECHO,
                "the kill of a mortal dummy did not count toward Echo: count " + data.getStyleCount());

            helper.assertTrue(TrainingDummy.respawnsWaiting() >= 1, "a dead mortal dummy is not due to come back");
            helper.assertTrue(TrainingDummy.runRespawns(server, server.getTickCount() + TrainingDummy.RESPAWN_TICKS - 1L) == 0,
                "the mortal dummy came back a tick early");
            helper.assertTrue(TrainingDummy.runRespawns(server, server.getTickCount() + (long) TrainingDummy.RESPAWN_TICKS) >= 1,
                "the mortal dummy did not come back after its second and a half");
            List<Husk> back = level.getEntitiesOfClass(Husk.class, around, husk -> husk.isAlive() && TrainingDummy.isMortal(husk));
            helper.assertTrue(back.size() == 1, back.size() + " living mortal dummies stand at the place of the dead one");
            helper.assertTrue(back.get(0).getHealth() == back.get(0).getMaxHealth() && back.get(0).position().distanceTo(feet) < 0.01,
                "the new mortal dummy is not at full health at the old place");
        }

        TrainingDummy.removeNear(level, feet, 4.0);
        helper.assertTrue(level.getEntitiesOfClass(Husk.class, around, TrainingDummy::isDummy).stream().noneMatch(Husk::isAlive),
            "a removed mortal dummy is still in the world");
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.succeed();
    }

    /**
     * The dev-only mod MmmMmmMmmMmm (mod id {@code dummmmmmy}, added to the test build on the
     * author's word) brings its own target dummy. The mod is not compiled against,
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

        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-mod-dummy-test");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        DivergentFist.Impact impact = DivergentFist.strike(player, dummy, StyleStep.LAG, 1.0F);
        if (fullImpact(StyleStep.LAG) > 0.0F) {
            helper.assertTrue(impact.landed() && impact.damage() > 0.0F,
                "a second impact on the mod's target dummy did not count as landed: damage " + impact.damage());
        }
        helper.assertTrue(dummy.isAlive(), "the second impact killed the mod's target dummy");

        dummy.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Echo: a punch takes only its share of the Focus, one full Focus divided by the impacts of
     * the step (plan decision 2.2), and a second mob hit by the same swing takes nothing.
     */
    @GameTest(template = "empty")
    public static void atEchoAPunchTakesOnlyItsShare(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-echo-share-test");
        SorceryData data = SorceryPlayers.get(player);
        CeTuning ce = SorceryConfig.ceTuning();
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, middle);
        Zombie second = helper.spawn(EntityType.ZOMBIE, middle);

        data.awaken();
        data.setStyleStep(StyleStep.ECHO);
        data.setCursedEnergy(ce.capacity());
        data.setFocus(1.0F);

        float price = StyleLadderRules.share(StyleStep.ECHO, tuning.ladder());
        float added = FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        float left = price >= 1.0F ? 0.0F : 1.0F - price;
        helper.assertTrue(Math.abs(data.getFocus() - left) < 0.001F,
            "after one punch at Echo the Focus is " + data.getFocus() + ", expected " + left);
        helper.assertTrue(added == 0.0F,
            "the punch got " + added + " damage from the Focus; at Echo too the charge belongs to the second impact");
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "no second impact is on its way at Echo");

        // The second zombie of the same swing, in the same tick: nothing fires and nothing is taken.
        float before = data.getFocus();
        helper.assertTrue(FocusCharge.spendOnHit(player, second, ItemStack.EMPTY) == 0.0F,
            "the second mob of one swing got a charged hit");
        helper.assertTrue(data.getFocus() == before, "the second mob of one swing took from the Focus");
        DivergentFist.landed(player, second, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "one swing fired Divergent Fist twice");

        DivergentFist.runDue(player, player.level().getGameTime() + DivergentFistRules.delayTicks(tuning));
        zombie.discard();
        second.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * Lag to Echo (plan decision 2.4): kills by the second impact in a real fight are counted,
     * and enough of them open Echo. A kill outside a real fight is not counted. The new step
     * starts its own count from zero (rule 5), and the step is marked to be sent to the
     * player's client at once, for the book (decision 4.4).
     */
    @GameTest(template = "empty")
    public static void killsByTheSecondImpactOpenEcho(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-echo-test");
        SorceryData data = SorceryPlayers.get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        int goal = StyleLadderRules.goal(StyleStep.LAG, ladder, 0);
        if (!(fullImpact(StyleStep.LAG) >= 2.0F)) {
            // An edited config in which the second impact cannot kill a mob with 1 health: nothing to show.
            data.reset();
            helper.succeed();
            return;
        }

        // A kill of a mob that never attacked: no real fight, nothing counted.
        Zombie bystander = helper.spawn(EntityType.ZOMBIE, middle);
        bystander.setHealth(1.0F);
        DivergentFist.strike(player, bystander, StyleStep.LAG, 1.0F);
        helper.assertTrue(!bystander.isAlive(), "the second impact did not kill a zombie with 1 health");
        helper.assertTrue(data.getStyleCount() == 0, "a kill outside a real fight was counted: " + data.getStyleCount());

        // One kill short of the goal, then the kill that reaches it.
        data.setStyleCount(goal - 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, middle);
        openFight(helper, player, zombie);
        zombie.setHealth(1.0F);
        data.clearSyncFlags();
        DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        helper.assertTrue(!zombie.isAlive(), "the second impact did not kill the zombie of the real fight");
        helper.assertTrue(data.getStyleStep() == StyleStep.ECHO,
            goal + " kills by the second impact did not open Echo: " + data.getStyleStep());
        helper.assertTrue(data.getStyleCount() == 0, "Echo's own count did not start from zero: " + data.getStyleCount());
        helper.assertTrue(data.needsProgressSync(),
            "the new step is not marked to be sent to the client, so the book would not show it");
        helper.assertTrue(data.hasUnseenProgress(), "a new step did not put the \"!\" on the book");
        // The old technique ladder is not touched by the fists any more (decision 2.11).
        helper.assertTrue(data.getTechniqueStage() == TechniqueStage.NONE && !data.hasFeat(Feats.SPARK.id()),
            "the fists still move the old technique ladder");

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.succeed();
    }

    /**
     * Echo to Rhythm: kills with each special of the style, so many with each one.
     * A kill is a special's when that special hit the enemy last and he died soon after it, in a real fight. A kill
     * nobody's special made, one outside a real fight, one that came too late, and one more than a special needs
     * count for nothing; the last kill that is missing opens Rhythm. The count is marked to be sent to the
     * client kill by kill (decision 4.4).
     */
    @GameTest(template = "empty")
    public static void killsWithEachSpecialOpenRhythm(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-rhythm-test");
        SorceryData data = SorceryPlayers.get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, middle);
        Zombie bystander = helper.spawn(EntityType.ZOMBIE, middle);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        data.awaken();
        StyleLadder.set(player, StyleStep.ECHO);
        openFight(helper, player, zombie);
        List<SpecialMove> specials = SpecialRules.all(data.getFightingStyle());
        int each = StyleLadderRules.killsPerSpecial(ladder);
        int goal = StyleLadderRules.goal(StyleStep.ECHO, ladder, specials.size());
        long now = player.level().getGameTime();
        helper.assertTrue(specials.size() >= 2 && goal == specials.size() * each,
            "the test needs a style with two specials: " + specials + ", goal " + goal);
        SpecialMove first = specials.get(0);
        SpecialMove second = specials.get(1);

        // Kills that do not count: of a mob that never attacked, too long after the special, with a special of another style.
        StyleLadder.specialKilled(player, bystander, first, now);
        StyleLadder.specialKilled(player, zombie, first, now - StyleLadderRules.specialKillTicks(ladder) - 1);
        StyleLadder.specialKilled(player, zombie, SpecialMove.FINAL_BLOW, now);
        helper.assertTrue(data.getStyleCount() == 0 && data.getSpecialKills().isEmpty(),
            "a kill that is no special's was counted: " + data.getSpecialKills());

        // The first special gets all it needs, and one more that helps nobody.
        data.clearSyncFlags();
        for (int kill = 0; kill <= each; kill++) {
            StyleLadder.specialKilled(player, zombie, first, now);
        }
        helper.assertTrue(data.getStyleCount() == each && data.getSpecialKills().getOrDefault(first.id(), 0) == each,
            each + 1 + " kills with " + first + " count as " + data.getStyleCount() + ", expected " + each + ": " + data.getSpecialKills());
        helper.assertTrue(data.needsProgressSync(), "the growing count is not marked to be sent to the client");
        helper.assertTrue(StyleLadder.specialRows(player).get(0).isDone() && !StyleLadder.specialRows(player).get(1).isDone(),
            "the rows for the book are wrong: " + StyleLadder.specialRows(player));
        helper.assertTrue(data.getStyleStep() == StyleStep.ECHO, "kills with one special alone opened " + data.getStyleStep());

        // Every other special but the last kill of the last one.
        for (SpecialMove move : specials.subList(1, specials.size())) {
            for (int kill = 0; kill < each; kill++) {
                if (move != second || kill < each - 1) {
                    StyleLadder.specialKilled(player, zombie, move, now);
                }
            }
        }
        helper.assertTrue(data.getStyleStep() == StyleStep.ECHO && data.getStyleCount() == goal - 1,
            "one kill short of the goal: step " + data.getStyleStep() + ", " + data.getStyleCount() + " of " + goal);

        // The last one comes the way the game brings it: the special's blow marks the zombie, then it dies of a punch.
        StyleLadder.specialHit(player, zombie, second);
        zombie.setHealth(1.0F);
        zombie.hurt(player.damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(!zombie.isAlive(), "the punch did not kill a zombie with 1 health");
        helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM,
            each + " kills with each of " + specials + " did not open Rhythm: step " + data.getStyleStep() + ", kills " + data.getSpecialKills());
        helper.assertTrue(data.getStyleCount() == 0 && data.getSpecialKills().isEmpty(), "Rhythm's own count did not start from zero");

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        zombie.discard();
        bystander.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * An enemy who dies without a special's blow on him is nobody's kill, and the newest special gets the one who has two:
     * the game's own death event decides, for a death by anything.
     */
    @GameTest(template = "empty")
    public static void theNewestSpecialGetsTheKillWhateverHeDiesOf(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-special-kill-test");
        SorceryData data = SorceryPlayers.get(player);
        BlockPos middle = new BlockPos(1, 1, 1);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.awaken();
        StyleLadder.set(player, StyleStep.ECHO);
        List<SpecialMove> specials = SpecialRules.all(data.getFightingStyle());
        SpecialMove older = specials.get(0);
        SpecialMove newer = specials.get(1);

        // No special hit him: a punch kills, and nothing is counted.
        Zombie plain = helper.spawn(EntityType.ZOMBIE, middle);
        openFight(helper, player, plain);
        plain.setHealth(1.0F);
        plain.hurt(player.damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(!plain.isAlive() && data.getSpecialKills().isEmpty(), "a kill without a special counted: " + data.getSpecialKills());

        // Two specials hit him, then he dies of something that is not the player's: a fall, here the world's own damage.
        Zombie thrown = helper.spawn(EntityType.ZOMBIE, middle);
        openFight(helper, player, thrown);
        StyleLadder.specialHit(player, thrown, older);
        StyleLadder.specialHit(player, thrown, newer);
        thrown.setHealth(1.0F);
        thrown.hurt(player.damageSources().fall(), 5.0F);
        helper.assertTrue(!thrown.isAlive(), "the fall did not kill a zombie with 1 health");
        helper.assertTrue(data.getSpecialKills().equals(Map.of(newer.id(), 1)),
            "the kill went to " + data.getSpecialKills() + ", expected one for " + newer);

        // At another step nothing is remembered.
        StyleLadder.set(player, StyleStep.LAG);
        Zombie early = helper.spawn(EntityType.ZOMBIE, middle);
        openFight(helper, player, early);
        StyleLadder.specialHit(player, early, older);
        StyleLadder.set(player, StyleStep.ECHO);
        early.setHealth(1.0F);
        early.hurt(player.damageSources().fall(), 5.0F);
        helper.assertTrue(data.getSpecialKills().isEmpty(), "a special's blow from before Echo counted: " + data.getSpecialKills());

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.succeed();
    }

    /**
     * A real special through Epic Fight: Return Blow at a zombie in reach that has little health left. The blow's own
     * damage event marks the zombie and the death event counts the kill for Return Blow.
     */
    @GameTest(template = "empty")
    public static void aRealSpecialThatKillsIsCounted(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_special_kill", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        SorceryData data = SorceryPlayers.get(player);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        StyleLadder.set(player, StyleStep.ECHO);
        Mob zombie = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        openFight(helper, player, zombie);
        zombie.setHealth(1.0F);

        SpecialMoveGameTests.play(patch, SpecialMove.RETURN_BLOW, time -> { });
        boolean died = !zombie.isAlive();
        Map<String, Integer> kills = Map.copyOf(data.getSpecialKills());

        zombie.discard();
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.assertTrue(died, "Return Blow did not kill a zombie with 1 health in reach");
        helper.assertTrue(kills.equals(Map.of(SpecialMove.RETURN_BLOW.id(), 1)), "the kill of a real Return Blow was counted as " + kills);
        helper.succeed();
    }

    /**
     * A step counts from zero when its turn comes (plan section 8, rule 5), also inside one
     * blow: the kill that opens Rhythm does not open Mastery as well when the dead mob was a Cursed
     * one and the fight was clean so far. The punch is a real one of the bare hand, so the game's
     * death event reaches the ladder as in a fight.
     */
    @GameTest(template = "empty")
    public static void theKillThatOpensRhythmDoesNotOpenMasteryToo(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-one-step-per-punch-test");
        SorceryData data = SorceryPlayers.get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        data.awaken();
        StyleLadder.set(player, StyleStep.ECHO);
        LivingEntity cursed = helper.spawn(SorceryEntities.CURSED_ZOMBIE.get(), new BlockPos(1, 1, 1));
        openFight(helper, player, cursed);
        helper.assertTrue(CombatTracker.isCleanFight(player, cursed), "the fight is not clean before the punch");

        // One kill short: every special has its kills but the last one, which lacks one.
        List<SpecialMove> specials = SpecialRules.all(data.getFightingStyle());
        SpecialMove last = specials.get(specials.size() - 1);
        for (SpecialMove move : specials) {
            for (int kill = 0; kill < StyleLadderRules.killsPerSpecial(ladder) - (move == last ? 1 : 0); kill++) {
                data.addSpecialKill(move.id());
            }
        }

        StyleLadder.specialHit(player, cursed, last);
        cursed.setHealth(1.0F);
        cursed.hurt(player.damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(!cursed.isAlive(), "the punch did not kill a Cursed zombie with 1 health");
        helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM,
            "the kill that was missing, of a Cursed mob, left the step at " + data.getStyleStep() + ", expected Rhythm");
        helper.assertTrue(data.getStyleCount() == 0, "Rhythm's count did not start from zero: " + data.getStyleCount());

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.succeed();
    }

    /**
     * Rhythm to Mastery (plan decision 2.6): the kill of a Cursed mob with the bare hands, in a
     * fight in which the Sorcerer lost no health, opens Mastery. A kill after losing health does
     * not, and neither does the kill of a mob that is not a Cursed one. The mobs are killed for
     * real, so the game's own death event is what tells the ladder.
     */
    @GameTest(template = "empty")
    public static void aCleanKillOfACursedMobOpensMastery(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-mastery-test");
        SorceryData data = SorceryPlayers.get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();
        BlockPos middle = new BlockPos(1, 1, 1);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        data.awaken();
        StyleLadder.set(player, StyleStep.RHYTHM);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        if (!(DivergentFistRules.impactDamage(StyleStep.RHYTHM, 1.0F, 1.0F, SorceryConfig.divergentTuning()) >= 2.0F)) {
            // An edited config in which the second impact cannot kill a mob with 1 health: nothing to show.
            data.reset();
            helper.succeed();
            return;
        }
        data.setStyleCount(StyleLadderRules.goal(StyleStep.RHYTHM, ladder, 0) - 1);
        int before = data.getStyleCount();

        // A plain zombie killed in a clean fight: not a Cursed mob.
        Zombie plain = helper.spawn(EntityType.ZOMBIE, middle);
        openFight(helper, player, plain);
        plain.setHealth(1.0F);
        DivergentFist.strike(player, plain, StyleStep.RHYTHM, 1.0F);
        helper.assertTrue(!plain.isAlive(), "the second impact did not kill a zombie with 1 health");
        helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM && data.getStyleCount() == before,
            "the kill of a plain zombie counted toward Mastery");

        // A Cursed mob, but the Sorcerer lost health in that fight.
        LivingEntity hurtFight = helper.spawn(SorceryEntities.CURSED_ZOMBIE.get(), middle);
        helper.assertTrue(hurtFight.getType().is(SorceryTags.CURSED_MOBS),
            "the Cursed zombie is not on the tag of Cursed mobs, so this test proves nothing");
        openFight(helper, player, hurtFight);
        player.getData(SorceryAttachments.COMBAT_STATE).playerLostHealth();
        helper.assertTrue(!CombatTracker.isCleanFight(player, hurtFight), "a fight in which the player lost health still counts as clean");
        hurtFight.setHealth(1.0F);
        DivergentFist.strike(player, hurtFight, StyleStep.RHYTHM, 1.0F);
        helper.assertTrue(!hurtFight.isAlive(), "the second impact did not kill a Cursed zombie with 1 health");
        helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM && data.getStyleCount() == before,
            "a kill in a fight in which the Sorcerer lost health counted toward Mastery");

        // A Cursed mob in a clean fight, killed by a plain punch of the bare hand this time: the
        // game's own damage and death events tell the ladder, as for a punch outside battle mode.
        LivingEntity cleanFight = helper.spawn(SorceryEntities.CURSED_ZOMBIE.get(), middle);
        openFight(helper, player, cleanFight);
        helper.assertTrue(CombatTracker.isCleanFight(player, cleanFight), "a fight that has just begun is not clean");
        cleanFight.setHealth(1.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        cleanFight.hurt(player.damageSources().playerAttack(player), 5.0F);
        helper.assertTrue(!cleanFight.isAlive(), "the punch did not kill the second Cursed zombie");
        helper.assertTrue(data.getStyleStep() == StyleStep.MASTERY,
            "the clean kill of a Cursed mob did not open Mastery: step " + data.getStyleStep() + ", count " + data.getStyleCount());

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        data.reset();
        helper.succeed();
    }

    /**
     * The second way (plan decision 2.7): enough minutes of real combat at a step open the next
     * one, and only the minutes of the step the Sorcerer is on count. Decision 2.8: the step is
     * one for all four fighting styles.
     */
    @GameTest(template = "empty")
    public static void combatMinutesOpenTheNextStepAndAStyleChangeKeepsIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-minutes-test");
        SorceryData data = SorceryPlayers.get(player);
        StyleLadderRules.Tuning ladder = SorceryConfig.DIVERGENT.styleLadderTuning();

        data.awaken();
        int minutes = StyleLadderRules.combatMinutesGoal(StyleStep.LAG, ladder);
        if (minutes <= 0) {
            // An edited config with the second way switched off: the gate stays shut whatever the clock says.
            data.setStyleCombatTicks(StyleStep.LAG, 100000 * 60 * 20);
            helper.assertTrue(!StyleLadder.checkGate(player), "the second way opened a step although it is switched off");
            data.reset();
            helper.succeed();
            return;
        }
        int ticks = minutes * 60 * 20;

        // Minutes fought at another step do not count for this one.
        data.setStyleCombatTicks(StyleStep.ECHO, ticks);
        data.setStyleCombatTicks(StyleStep.LAG, ticks - 1);
        helper.assertTrue(!StyleLadder.checkGate(player) && data.getStyleStep() == StyleStep.LAG,
            "the step opened before the combat minutes were full");

        data.setStyleCombatTicks(StyleStep.LAG, ticks);
        helper.assertTrue(StyleLadder.checkGate(player), minutes + " minutes of real combat at Lag did not open the next step");
        helper.assertTrue(data.getStyleStep() == StyleStep.ECHO, "the second way opened " + data.getStyleStep() + " and not Echo");
        // Echo's own clock was filled above, so the next look opens Rhythm: each step has its own clock.
        helper.assertTrue(StyleLadder.checkGate(player) && data.getStyleStep() == StyleStep.RHYTHM,
            "the minutes fought at Echo did not count for Echo");
        helper.assertTrue(!StyleLadder.checkGate(player) && data.getStyleStep() == StyleStep.RHYTHM,
            "a step opened with no minutes fought at it");

        // One progress for all four styles.
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            helper.assertTrue(data.getStyleStep() == StyleStep.RHYTHM, "changing the style to " + style.id() + " changed the step");
        }

        // The last step has nothing after it.
        StyleLadder.set(player, StyleStep.MASTERY);
        data.setStyleCombatTicks(StyleStep.MASTERY, ticks);
        data.setStyleCount(1000);
        helper.assertTrue(!StyleLadder.checkGate(player) && data.getStyleStep() == StyleStep.MASTERY, "something opened after Mastery");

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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-impact-no-ce-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(10.0F);
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(zombie.getUUID());

        float healthBefore = zombie.getHealth();
        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        if (fullImpact(StyleStep.LAG) > 0.0F) {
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
     * A punch that fires Divergent Fist but can bring no second impact keeps the Focus (roadmap
     * question 83): the punch that kills its target, and the punch that deals no damage. The
     * hit is driven the way the game's events drive it: the Focus is spent just before the hit,
     * then the hit "lands" with its damage.
     */
    @GameTest(template = "empty")
    public static void aPunchThatBringsNoSecondImpactKeepsTheFocus(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-focus-back-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());

        // The punch deals no damage: something stopped it.
        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(data.getFocus() < 1.0F, "a full-Focus fist hit at Lag took nothing from the Focus");
        DivergentFist.landed(player, zombie, 0.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a punch that dealt no damage scheduled a second impact");
        helper.assertTrue(Math.abs(data.getFocus() - 1.0F) < 0.001F,
            "a punch that dealt no damage did not give the Focus back: " + data.getFocus());

        // The punch kills the target by itself. Two ticks later: Divergent Fist fires once per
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-focus-back-wait-test");
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());

        data.setFocus(1.0F);
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        helper.assertTrue(data.getFocus() < 1.0F, "a full-Focus fist hit at Lag took nothing from the Focus");
        DivergentFist.landed(player, zombie, 3.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "a full-Focus fist hit at Lag scheduled no second impact");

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
        ServerPlayer dead = TestPlayers.standIn(helper, "sorcery-impact-death-test");
        ServerPlayer respawned = TestPlayers.standIn(helper, "sorcery-impact-respawn-test");
        SorceryData data = SorceryPlayers.get(dead);
        SorceryData respawnedData = SorceryPlayers.get(respawned);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        respawnedData.awaken();

        data.setFocus(1.0F);
        FocusCharge.spendOnHit(dead, zombie, ItemStack.EMPTY);
        DivergentFist.landed(dead, zombie, 3.0F);
        helper.assertTrue(DivergentFist.waiting(dead) == 1, "a full-Focus fist hit at Lag scheduled no second impact");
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
     * The command scheme (plan decisions 0.16 and 0.17): each of the words sets
     * what it names, only for a source with operator rights, and the words of the old scheme
     * do nothing any more. The lines are typed through the server's own command dispatcher,
     * with the stand-in player as the one who types, so no player name is needed.
     * {@code /sorcery config} alone is not typed here: in a game it opens a screen on the client.
     */
    @GameTest(template = "empty")
    public static void theCommandsOfTheNewSchemeSetWhatTheyName(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-command-test");
        SorceryData data = SorceryPlayers.get(player);
        MinecraftServer server = helper.getLevel().getServer();
        CommandSourceStack operator = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        CommandSourceStack plainPlayer = player.createCommandSourceStack().withPermission(0).withSuppressedOutput();

        server.getCommands().performPrefixedCommand(plainPlayer, "sorcery path sorcerer");
        helper.assertTrue(!data.isSorcerer(), "a source without operator rights changed the path");
        server.getCommands().performPrefixedCommand(operator, "sorcery path sorcerer");
        helper.assertTrue(data.isSorcerer(), "/sorcery path sorcerer did not make a Sorcerer");

        // Plan decision 2.13: each of the steps can be set, and the count of the next goal starts from zero.
        for (StyleStep step : StyleStep.values()) {
            data.setStyleCount(3);
            server.getCommands().performPrefixedCommand(operator, "sorcery stage " + step.id());
            helper.assertTrue(data.getStyleStep() == step, "/sorcery stage " + step.id() + " left the step at " + data.getStyleStep());
            helper.assertTrue(data.getStyleCount() == 0, "/sorcery stage " + step.id() + " kept the old count");
        }
        // Setting the step the player is already on is a fresh start at it: its combat minutes go too,
        // or the second way would open the next step again a moment later.
        data.setStyleCombatTicks(StyleStep.MASTERY, 5000);
        data.setStyleCombatTicks(StyleStep.LAG, 7000);
        server.getCommands().performPrefixedCommand(operator, "sorcery stage mastery");
        helper.assertTrue(data.getStyleCombatTicks(StyleStep.MASTERY) == 0 && data.getStyleCombatTicks(StyleStep.LAG) == 7000,
            "/sorcery stage on the same step did not clear that step's combat minutes, or cleared another step's");
        data.setStyleCombatTicks(StyleStep.LAG, 0);
        // The same holds for a step the player was not on: the command's answer says "starts from zero".
        data.setStyleCombatTicks(StyleStep.ECHO, 3000);
        server.getCommands().performPrefixedCommand(operator, "sorcery stage echo");
        helper.assertTrue(data.getStyleCombatTicks(StyleStep.ECHO) == 0, "/sorcery stage echo kept Echo's old combat minutes");
        // The words of the old technique ladder name no step: nothing changes.
        server.getCommands().performPrefixedCommand(operator, "sorcery stage spark");
        server.getCommands().performPrefixedCommand(operator, "sorcery stage control");
        server.getCommands().performPrefixedCommand(operator, "sorcery stage maximum");
        helper.assertTrue(data.getStyleStep() == StyleStep.ECHO && data.getTechniqueStage() == TechniqueStage.NONE,
            "a word of the old technique ladder still sets something: step " + data.getStyleStep() + ", stage " + data.getTechniqueStage());
        helper.assertTrue(data.getFeats().isEmpty(), "/sorcery stage granted a feat");

        server.getCommands().performPrefixedCommand(operator, "sorcery style todo");
        helper.assertTrue(data.getFightingStyle() == FightingStyle.BRACED,
            "/sorcery style todo did not set the style: " + data.getFightingStyle());

        server.getCommands().performPrefixedCommand(operator, "sorcery energy 42");
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F, "/sorcery energy 42 left " + data.getCursedEnergy());
        server.getCommands().performPrefixedCommand(operator, "sorcery focus 50");
        helper.assertTrue(Math.abs(data.getFocus() - 0.5F) < 0.001F, "/sorcery focus 50 is not half a Focus: " + data.getFocus());
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F, "setting the Focus changed the cursed energy");

        // A feat by its short name; granting it opens its CE step, which is why "cestep" is gone.
        com.sorcery.epicfightsorcery.core.data.CeStep guard = com.sorcery.epicfightsorcery.core.data.CeStep.CE_GUARD;
        helper.assertTrue(!data.hasCeStep(guard), "a fresh Sorcerer already has CE Guard");
        server.getCommands().performPrefixedCommand(operator, "sorcery trial ce_guard");
        helper.assertTrue(data.hasCeStep(guard) && data.getFeats().contains(Feats.CE_GUARD.id()),
            "/sorcery trial ce_guard did not grant the feat and open its step");
        // The path that nobody can pick yet is not among the names.
        server.getCommands().performPrefixedCommand(operator, "sorcery path heavenly_restriction");
        helper.assertTrue(data.isSorcerer(), "/sorcery path took a path that is locked in this version");

        // The words of the older schemes are gone: none of these lines may change anything.
        server.getCommands().performPrefixedCommand(operator, "sorcery melee mahito");
        server.getCommands().performPrefixedCommand(operator, "sorcery energy focus 10");
        server.getCommands().performPrefixedCommand(operator, "sorcery feats grant ce_rush");
        helper.assertTrue(data.getFightingStyle() == FightingStyle.BRACED && Math.abs(data.getFocus() - 0.5F) < 0.001F,
            "a command of the scheme of 2026-12-22 still does something");
        server.getCommands().performPrefixedCommand(operator, "sorcery set ce 99");
        server.getCommands().performPrefixedCommand(operator, "sorcery set stage control");
        server.getCommands().performPrefixedCommand(operator, "sorcery cestep unlock ce_rush");
        server.getCommands().performPrefixedCommand(operator, "sorcery reset");
        helper.assertTrue(Math.abs(data.getCursedEnergy() - 42.0F) < 0.001F && data.getStyleStep() == StyleStep.ECHO
            && !data.hasCeStep(com.sorcery.epicfightsorcery.core.data.CeStep.CE_RUSH) && data.isSorcerer(),
            "a command of the old scheme still does something");

        // Reading commands must not fail or change anything.
        server.getCommands().performPrefixedCommand(operator, "sorcery");
        server.getCommands().performPrefixedCommand(operator, "sorcery stats");
        helper.assertTrue(data.isSorcerer() && data.getStyleStep() == StyleStep.ECHO, "a reading command changed the player");

        // The words for testing exist in this run, which is not a built jar.
        helper.assertTrue(com.sorcery.epicfightsorcery.core.command.SorceryCommand.debugIsRegistered(),
            "the words for testing are not registered in a run that is not a built jar");
        // Plan decisions 4.8 and 4.9: only "test goals" lets the goals of the later steps travel
        // to the player's own client; typed again, it hides them.
        helper.assertTrue(!SorceryPlayers.view(player).progress().orElseThrow().style().showAll(),
            "the goals of every step are sent to a client that did not ask for them");
        server.getCommands().performPrefixedCommand(operator, "sorcery test goals");
        helper.assertTrue(SorceryPlayers.view(player).progress().orElseThrow().style().showAll(),
            "/sorcery test goals did not open the goals of every step");
        server.getCommands().performPrefixedCommand(operator, "sorcery test goals");
        helper.assertTrue(!SorceryPlayers.view(player).progress().orElseThrow().style().showAll(),
            "/sorcery test goals typed again did not hide the goals");
        // Every switch has its word, and a switch works in test mode only, so the first one starts it.
        server.getCommands().performPrefixedCommand(operator, "sorcery test off");
        helper.assertTrue(!TestUi.isOn(player), "/sorcery test off left test mode on");
        for (TestSwitch each : TestSwitch.values()) {
            boolean was = each.isOn(player);
            server.getCommands().performPrefixedCommand(operator, "sorcery test " + each.word());
            helper.assertTrue(each.isOn(player) != was && TestUi.isOn(player), "/sorcery test " + each.word() + " did not switch it");
        }
        server.getCommands().performPrefixedCommand(operator, "sorcery test");
        helper.assertTrue(!TestUi.isOn(player), "/sorcery test did not switch test mode off");
        for (TestSwitch each : TestSwitch.values()) {
            helper.assertTrue(!each.isChanged(player), "with test mode off " + each + " is not as usual");
        }
        server.getCommands().performPrefixedCommand(operator, "sorcery test");
        helper.assertTrue(TestUi.isOn(player), "/sorcery test typed again did not switch test mode on");
        player.removeData(SorceryAttachments.DEBUG_MODE);

        server.getCommands().performPrefixedCommand(operator, "sorcery stats reset");
        helper.assertTrue(!data.isSorcerer() && data.getStyleStep() == StyleStep.LAG && data.getTechniqueStage() == TechniqueStage.NONE,
            "/sorcery stats reset did not bring back a new player");
        helper.succeed();
    }

    /**
     * An old name of a command answers with the new one ({@code core/command/OldNames}): the server's own
     * dispatcher knows no such command, so this also proves that NeoForge's event comes for a line
     * that fits none. Someone without operator rights gets Minecraft's usual answer.
     */
    @GameTest(template = "empty")
    public static void anOldCommandNameAnswersWithTheNewOne(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-old-names-test");
        MinecraftServer server = helper.getLevel().getServer();
        List<String> heard = new ArrayList<>();
        CommandSource listener = new CommandSource() {
            @Override
            public void sendSystemMessage(Component message) {
                heard.add(message.getString());
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        CommandSourceStack typing = player.createCommandSourceStack().withSource(listener);
        server.getCommands().performPrefixedCommand(typing.withPermission(2), "/sorcery melee todo");
        helper.assertTrue(heard.equals(List.of("The command has a new name: /sorcery style powerhouse")), "/sorcery melee todo was answered with " + heard);
        heard.clear();
        server.getCommands().performPrefixedCommand(typing.withPermission(0), "/sorcery melee todo");
        helper.assertTrue(heard.stream().noneMatch(line -> line.contains("style powerhouse")), "a player without operator rights is told about the command");
        helper.succeed();
    }

    /**
     * Plan decision 1.10: {@code /sorcery config profile}
     * changes the numbers of the whole world at once. The command is typed here through the server's own command dispatcher: an operator's
     * line switches the profile and the next second impact is stronger; the same line from a
     * source without operator rights changes nothing; a profile that is not built yet cannot
     * be picked (decision 1.16). The profile the server started with is put back at the end,
     * also when a check fails, so no other test sees the change.
     */
    @GameTest(template = "empty")
    public static void theProfileCommandChangesTheNextImpactForOperatorsOnly(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-profile-test");
        SorceryData data = SorceryPlayers.get(player);
        MinecraftServer server = helper.getLevel().getServer();
        // The server's own command source has every right; withPermission lowers it.
        CommandSourceStack operator = server.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        CommandSourceStack plainPlayer = server.createCommandSourceStack().withPermission(0).withSuppressedOutput();
        BalanceProfile before = SorceryConfig.BALANCE.profile();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        try {
            data.awaken();
            data.setStyleStep(StyleStep.LAG);

            server.getCommands().performPrefixedCommand(operator, "sorcery config profile balanced");
            helper.assertTrue(SorceryConfig.BALANCE.profile() == BalanceProfile.BALANCED, "an operator could not set the profile balanced");
            float balancedImpact = fullImpact(StyleStep.LAG);
            float balancedGain = SorceryConfig.ceTuning().gainPerDamageDealt();
            zombie.setHealth(zombie.getMaxHealth());
            DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
            float lostInBalanced = zombie.getMaxHealth() - zombie.getHealth();

            server.getCommands().performPrefixedCommand(plainPlayer, "sorcery config profile canon");
            helper.assertTrue(SorceryConfig.BALANCE.profile() == BalanceProfile.BALANCED, "a source without operator rights changed the profile");
            server.getCommands().performPrefixedCommand(operator, "sorcery config profile hardcore");
            helper.assertTrue(SorceryConfig.BALANCE.profile() == BalanceProfile.BALANCED, "a profile that is not built yet was picked");

            server.getCommands().performPrefixedCommand(operator, "sorcery config profile canon");
            helper.assertTrue(SorceryConfig.BALANCE.profile() == BalanceProfile.CANON, "an operator could not set the profile canon");
            helper.assertTrue(SorceryConfig.divergentTuning().profile().equals(SorceryConfig.BALANCE.profileNumbers(BalanceProfile.CANON)),
                "the second impact does not use Canon's numbers right after the switch");
            float canonImpact = fullImpact(StyleStep.LAG);
            zombie.setHealth(zombie.getMaxHealth());
            DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
            float lostInCanon = zombie.getMaxHealth() - zombie.getHealth();

            // With the default numbers Canon hits harder and pays more; an edited config may not differ.
            if (canonImpact > balancedImpact) {
                helper.assertTrue(lostInCanon > lostInBalanced,
                    "after the switch to Canon the impact took " + lostInCanon + " health, in Balanced " + lostInBalanced);
            }
            if (SorceryConfig.BALANCE.profileNumbers(BalanceProfile.CANON).ceGainOnHitDealt() != balancedGain) {
                helper.assertTrue(SorceryConfig.ceTuning().gainPerDamageDealt() != balancedGain,
                    "the cursed energy for a hit did not change with the profile");
            }
        } finally {
            SorceryConfig.BALANCE.useProfile(before);
            SorceryConfig.BALANCE.saveProfile();
            zombie.discard();
            data.reset();
        }
        helper.succeed();
    }
}
