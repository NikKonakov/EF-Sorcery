package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.CooldownsPayload;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgePayload;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.SprintStartPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashComingPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashLandedPayload;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLookPayload;
import com.sorcery.epicfightsorcery.combat.guard.GuardPressPayload;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotPayload;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.special.ChasePayload;
import com.sorcery.epicfightsorcery.combat.special.FeintPayload;
import com.sorcery.epicfightsorcery.combat.special.OutcomePayload;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldownsPayload;
import com.sorcery.epicfightsorcery.core.command.MenuAnswerPayload;
import com.sorcery.epicfightsorcery.core.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.network.SorceryStatePayload;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogPayload;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelPayload;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.ChargeKeyPayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignsPayload;
import com.sorcery.epicfightsorcery.energy.skills.BreakFreePayload;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpPayload;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyPayload;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.progress.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChooseStylePayload;
import com.sorcery.epicfightsorcery.progress.tree.network.ConfirmTreePayload;
import com.sorcery.epicfightsorcery.progress.feat.FeatEarnedPayload;
import com.sorcery.epicfightsorcery.progress.feat.FeatGrants;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import com.sorcery.epicfightsorcery.progress.vow.network.ChooseVowPayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.ConnectionProtocol;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageSources;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.registration.NetworkRegistry;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.IdentifierProvider;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * GameTests that go through the game's real events.
 * <p>
 * The tests in {@link FightRulesGameTests} call the mod's rule methods directly, with a
 * stand-in player the game never hurts or ticks. They prove the rules. They cannot see whether
 * the mod listens to the right event, or tells an arrow from a punch: two bugs of that kind
 * (an arrow gave cursed energy; thorns got the fist bonus) passed every one of them.
 * <p>
 * Here a hit, a kill, a respawn or a packet is a real one, and no listener of the mod is called by
 * hand. Only what is there beforehand (a stance, a held key, a feat) is set up directly. A real survival player
 * ({@link TestPlayers}) punches, is bitten, logs in, respawns and "sends" packets, and the test
 * then looks at what the mod did about it. If a listener for punches, damage taken, the player tick,
 * respawn, coming into view or a kill were removed from the mod's set-up, or registered for the
 * wrong event, one of these tests would fail. Portals and the way back from the End are not covered.
 * <p>
 * What is still not real: there is no client and no second machine. That an icon shows on a
 * screen and that a pose plays is seen only in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "realeventgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class RealEventGameTests {

    private RealEventGameTests() {
    }

    /**
     * These tests run by themselves, after or before all others: a real player can be hit by a mob
     * of a test next door.
     */
    static final String BATCH = "sorcery_real_players";

    private static final BlockPos MIDDLE = new BlockPos(1, 1, 1);

    /** Vanilla protects a player from all damage for 60 ticks after joining; a little more to be safe. */
    static final int SPAWN_PROTECTION_TICKS = 70;

    private static final float SMALL = 0.001F;

    // =====================================================================
    // A shot is no blow
    // =====================================================================

    /**
     * A Sorcerer's arrow and thrown trident give no cursed energy and leave the Focus alone; a
     * punch gives cursed energy and spends the Focus, both as a plain vanilla punch and as an
     * attack made the way Epic Fight's battle mode makes one.
     * <p>
     * A shot's damage is built by the same call the flying arrow or trident makes when it hits.
     * Epic Fight wraps that damage in its own class and posts its "deliver damage" hooks for it,
     * with the shooter as the one responsible. That is the road on which an arrow used to be
     * counted as a hit, so the test first makes sure the damage really is on that road.
     * <p>
     * The battle mode punch waits until the second impact of the first punch is over, because
     * one swing brings only one. A husk and not a zombie: a zombie burns in daylight.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void aPunchGivesCursedEnergyAndAShotDoesNot(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        // Half full: room to gain, and nothing regenerates within one tick.
        float half = SorceryConfig.ceTuning().capacity() / 2.0F;

        // Half a Focus too: a shot must not fill it, and a full one has no room to show that.
        float someFocus = 0.5F;
        for (Projectile shot : List.of(shotOf(helper, player, EntityType.ARROW), shotOf(helper, player, EntityType.TRIDENT))) {
            DamageSource damage = shotDamage(shot, player);
            String name = damage.type().msgId();
            helper.assertTrue(damage instanceof EpicFightDamageSource,
                "Epic Fight did not wrap the damage of the " + name + ", so this test is not on the road it is meant to check");
            data.setCursedEnergy(half);
            data.setFocus(someFocus);
            float dealt = damageDealt(husk, () -> husk.hurt(damage, 4.0F));
            shot.discard();
            helper.assertTrue(dealt > 0.0F, "the " + name + " did no damage");
            helper.assertTrue(data.getCursedEnergy() == half,
                "the " + name + " gave cursed energy: " + half + " became " + data.getCursedEnergy());
            helper.assertTrue(data.getFocus() == someFocus, "the " + name + " changed the Focus: " + someFocus + " became " + data.getFocus());
        }

        // A plain vanilla punch, as outside battle mode.
        assertPunchCounts(helper, player, husk, half, "a punch", () -> punch(player, husk));

        // The same punch the way battle mode makes it: through Epic Fight's player patch.
        int impactOver = DivergentFistRules.delayTicks(SorceryConfig.divergentTuning()) + 5;
        helper.runAfterDelay(impactOver, () -> {
            assertPunchCounts(helper, player, husk, half, "a battle mode punch", () -> battleModePunch(helper, player, husk));
            husk.discard();
            helper.succeed();
        });
    }

    /**
     * Good fighting fills the Focus: a punch that lands gives its piece, as a plain vanilla punch and as battle
     * mode makes one. A punch that sent energy gives nothing, and neither does its second impact a second later.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void aPunchFillsTheFocusAndALateHitDoesNot(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        FocusGain.forget(player);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        float piece = TestPlayers.cells(player, SorceryConfig.ENERGY.focusGainTuning().blow());
        // Less than the one cell a punch takes, also with the piece on top: the punch sends no energy and stays a plain blow.
        float half = 0.3F;
        helper.assertTrue(DivergentFistRules.focusNeeded(StyleStep.LAG, SorceryConfig.divergentTuning()) > half + piece,
            "so little Focus fires Divergent Fist at Lag, so this test cannot see a plain punch");

        data.setFocus(half);
        TestPlayers.forgetReceived(player);
        helper.assertTrue(damageDealt(husk, () -> punch(player, husk)) > 0.0F, "a punch did no damage");
        helper.assertTrue(Math.abs(data.getFocus() - (half + piece)) < SMALL, "a punch that landed left the Focus at " + data.getFocus());
        // His own game is told, so that the display can show why the bar grew.
        helper.assertTrue(TestPlayers.received(player, FocusSignsPayload.class).stream()
                .anyMatch(told -> Math.abs(told.gain() - piece) < SMALL && !told.doubled()),
            "the player's game was not told about the piece the punch gave");

        // Two ticks later, so that it is a new blow. Exactly the cell a punch sends.
        int impactOver = DivergentFistRules.delayTicks(SorceryConfig.divergentTuning()) + 5;
        helper.runAfterDelay(2, () -> {
            data.setFocus(TestPlayers.cells(player, 1.0F));
            helper.assertTrue(damageDealt(husk, () -> punch(player, husk)) > 0.0F, "a punch with a cell of Focus did no damage");
            helper.assertTrue(data.getFocus() == 0.0F, "a punch that sent the only cell left " + data.getFocus());
            float healthAfterThePunch = husk.getHealth();
            helper.runAfterDelay(impactOver, () -> {
                helper.assertTrue(husk.getHealth() < healthAfterThePunch, "no second impact came");
                helper.assertTrue(data.getFocus() == 0.0F, "the second impact filled the Focus: " + data.getFocus());

                data.setFocus(half);
                helper.assertTrue(damageDealt(husk, () -> battleModePunch(helper, player, husk)) > 0.0F, "a battle mode punch did no damage");
                helper.assertTrue(Math.abs(data.getFocus() - (half + piece)) < SMALL,
                    "a battle mode punch that landed left the Focus at " + data.getFocus());
                husk.discard();
                helper.succeed();
            });
        });
    }

    /**
     * The energy key, with real punches. Without it a punch is plain and
     * a full Focus stays full, however many land. A short press goes into the next punch that lands and is used
     * up by it. A second press takes the first one back.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void withoutTheEnergyKeyAPunchIsPlainAndAPressGoesIntoTheNextOne(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        FocusGain.forget(player);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);

        // Twenty punches with a full Focus and no key: no second impact, and the Focus is still full.
        TestPlayers.letTheEnergyKeyGo(player);
        data.setKnowsEnergyKey(false);
        data.setFocus(1.0F);
        for (int number = 1; number <= 20; number++) {
            helper.assertTrue(damageDealt(husk, () -> punch(player, husk)) > 0.0F, "punch " + number + " did no damage");
        }
        helper.assertTrue(data.getFocus() == 1.0F, "twenty punches without the key left the Focus at " + data.getFocus());
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a punch without the key sent a second impact");
        helper.assertTrue(!data.knowsEnergyKey(), "plain punches count as having found the energy key");

        // A short press. A miss reaches nobody and asks nothing, so the press is still there for the punch that lands.
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
        helper.assertTrue(FocusCharge.asksEnergy(player), "a short press does not wait");
        helper.assertTrue(damageDealt(husk, () -> punch(player, husk)) > 0.0F, "the punch after the press did no damage");
        // A new Sorcerer is at Lag, where the punch sends one of the two cells.
        helper.assertTrue(data.getFocus() == 0.5F && DivergentFist.waiting(player) == 1,
            "the punch after a press left the Focus at " + data.getFocus() + " and sent " + DivergentFist.waiting(player) + " impacts");
        helper.assertTrue(!FocusCharge.asksEnergy(player), "the press was not used up by the punch it went into");
        helper.assertTrue(data.knowsEnergyKey(), "after the first blow with energy the line about the key would still be shown");

        // The punch after it is plain again.
        data.setFocus(1.0F);
        damageDealt(husk, () -> punch(player, husk));
        helper.assertTrue(data.getFocus() == 1.0F && DivergentFist.waiting(player) == 1, "one press went into two punches");

        // Press, and press again: taken back.
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
        FocusCharge.setKeyHeld(player, true);
        FocusCharge.setKeyHeld(player, false);
        helper.assertTrue(!FocusCharge.asksEnergy(player), "a second press did not take the first one back");
        damageDealt(husk, () -> punch(player, husk));
        helper.assertTrue(data.getFocus() == 1.0F, "a press that was taken back went into a punch");

        DivergentFist.forgetAfterDeath(player);
        husk.discard();
        helper.succeed();
    }

    /**
     * With the key held everything gets energy: at Mastery a full Focus is six punches, each with its second
     * impact, and the seventh punch is plain because nothing is left.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void withTheKeyHeldAFullFocusAtMasteryIsSixImpacts(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.MASTERY);
        FocusGain.forget(player);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);
        helper.assertTrue(FocusCharge.isKeyHeld(player), "a test player does not hold the energy key");
        data.setFocus(1.0F);
        int delay = DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());
        helper.assertTrue(delay > 7, "the second impact comes after " + delay + " ticks: too soon to count seven punches before the first");
        // One punch a tick: one tick holds one blow for the rule.
        punchesInARow(helper, player, husk, 1, () -> {
            helper.assertTrue(DivergentFist.waiting(player) == 6,
                "seven punches at Mastery sent " + DivergentFist.waiting(player) + " impacts, expected six");
            // The seventh was plain and filled the Focus like any blow that lands.
            float piece = SorceryConfig.ENERGY.focusGainTuning().blow() / 6.0F;
            helper.assertTrue(Math.abs(data.getFocus() - piece) < SMALL, "after six impacts and a plain punch the Focus is " + data.getFocus());
            DivergentFist.forgetAfterDeath(player);
            husk.discard();
            helper.succeed();
        });
    }

    /** Seven punches, one a tick, then {@code after}. */
    private static void punchesInARow(GameTestHelper helper, ServerPlayer player, LivingEntity target, int number, Runnable after) {
        helper.assertTrue(damageDealt(target, () -> punch(player, target)) > 0.0F, "punch " + number + " did no damage");
        if (number == 7) {
            after.run();
        } else {
            helper.runAfterDelay(1, () -> punchesInARow(helper, player, target, number + 1, after));
        }
    }

    /** With a full Focus this punch must do damage, give cursed energy and spend the Focus. */
    private static void assertPunchCounts(GameTestHelper helper, ServerPlayer player, LivingEntity target, float energy,
                                          String name, Runnable punch) {
        SorceryData data = SorceryPlayers.get(player);
        data.setCursedEnergy(energy);
        data.setFocus(1.0F);
        helper.assertTrue(damageDealt(target, punch) > 0.0F, name + " did no damage");
        helper.assertTrue(data.getCursedEnergy() > energy, name + " gave no cursed energy: " + data.getCursedEnergy());
        helper.assertTrue(data.getFocus() < 1.0F, name + " did not spend the Focus: " + data.getFocus());
    }

    // =====================================================================
    // Reinforcement is for the fist only
    // =====================================================================

    /**
     * Reinforcement makes a Sorcerer's punch stronger, on both roads, by exactly what the rule
     * says, and the fighting style multiplies the result once. Nothing else a bare-handed
     * Sorcerer deals changes: thorns, an arrow and a thrown trident do the same damage for a
     * Sorcerer as for a Human.
     * <p>
     * The same player makes every hit as a Human first and then as a Sorcerer in every style, on
     * a pig, which has no armor, so the health the pig loses is the damage of the hit.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void reinforcementMakesOnlyThePunchStronger(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, MIDDLE);
        Projectile arrow = shotOf(helper, player, EntityType.ARROW);
        Projectile trident = shotOf(helper, player, EntityType.TRIDENT);
        // Made anew for every hit: Epic Fight's damage object collects changes.
        Map<String, Supplier<DamageSource>> notFists = Map.of("thorns", () -> helper.getLevel().damageSources().thorns(player),
            "an arrow", () -> shotDamage(arrow, player), "a trident", () -> shotDamage(trident, player));

        float humanPunch = damageDealt(pig, () -> punch(player, pig));
        float humanBattlePunch = damageDealt(pig, () -> battleModePunch(helper, player, pig));
        helper.assertTrue(humanPunch > 0.0F && humanBattlePunch > 0.0F,
            "a Human's hit did no damage: punch " + humanPunch + ", battle mode punch " + humanBattlePunch);
        Map<String, Float> human = new HashMap<>();
        notFists.forEach((name, source) -> human.put(name, damageDealt(pig, () -> pig.hurt(source.get(), 3.0F))));

        data.awaken();
        ValueModifier fist = Reinforcement.fistModifier(player);
        helper.assertTrue(fist != null, "a bare-handed Sorcerer has no Reinforcement");
        // (1 + 2) x 1.25, the plain punch of roadmap question 41, times the share of the first step (question 452). The rest of this test asks the mod itself how strong a fist is.
        helper.assertTrue(Math.abs(reinforced(fist, 1.0F) - 2.4F) < SMALL, "a fist of 1 becomes " + reinforced(fist, 1.0F) + " and not 2.4");
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            float ofStyle = SorceryConfig.styleModifiers(style).fistDamage();
            assertDamage(helper, style.id() + ": a punch", damageDealt(pig, () -> punch(player, pig)),
                reinforced(fist, humanPunch) * ofStyle);
            assertDamage(helper, style.id() + ": a battle mode punch", damageDealt(pig, () -> battleModePunch(helper, player, pig)),
                reinforced(fist, humanBattlePunch) * ofStyle);
            notFists.forEach((name, source) ->
                assertDamage(helper, style.id() + ": " + name, damageDealt(pig, () -> pig.hurt(source.get(), 3.0F)), human.get(name)));
        }

        // A skill like Epic Fight's Berserker multiplies the whole fist, bonus included.
        float before = damageDealt(pig, () -> battleModePunch(helper, player, pig));
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        patch.getEventListener().registerEvent(EpicFightEventHooks.Entity.MODIFY_ATTACK_DAMAGE,
            event -> event.attachValueModifier(ValueModifier.multiplier(1.5F)),
            IdentifierProvider.constant("epicfight_sorcery:test_berserker"));
        assertDamage(helper, "with a skill that makes hits 1.5 times as strong, a battle mode punch",
            damageDealt(pig, () -> battleModePunch(helper, player, pig)), before * 1.5F);

        arrow.discard();
        trident.discard();
        pig.discard();
        helper.succeed();
    }

    /**
     * What lands in the hand in the middle of a fight leaves the fist as strong as it was (the author: "sometimes
     * the damage drops to one"). The game puts loot that is picked up into the first
     * free slot, and for a bare-handed fighter that is the hand. The hand goes on swinging the fists' moves, so
     * the punch has to stay a Sorcerer's punch, on both roads. A weapon is no fist, a tool that fights with moves
     * of its own neither, and what the other hand holds changes nothing.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void whatAFighterPicksUpDoesNotWeakenTheFist(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryPlayers.get(player).awaken();
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, MIDDLE);
        float bare = damageDealt(pig, () -> punch(player, pig));
        float bareInBattleMode = damageDealt(pig, () -> battleModePunch(helper, player, pig));
        helper.assertTrue(Reinforcement.appliesTo(player) && bare > 0.0F && bareInBattleMode > 0.0F,
            "a bare-handed Sorcerer's punch is not reinforced: " + bare + ", in battle mode " + bareInBattleMode);

        // The call the game makes for an item the player walks over.
        player.getInventory().add(new ItemStack(Items.ROTTEN_FLESH));
        helper.assertTrue(player.getMainHandItem().is(Items.ROTTEN_FLESH),
            "the loot did not land in the empty hand, so this test shows nothing: " + player.getMainHandItem());
        assertDamage(helper, "with loot in the hand, a punch", damageDealt(pig, () -> punch(player, pig)), bare);
        assertDamage(helper, "with loot in the hand, a battle mode punch",
            damageDealt(pig, () -> battleModePunch(helper, player, pig)), bareInBattleMode);

        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.COBBLESTONE));
        assertDamage(helper, "with a block in the hand, a battle mode punch",
            damageDealt(pig, () -> battleModePunch(helper, player, pig)), bareInBattleMode);

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.TORCH));
        assertDamage(helper, "with a torch in the other hand, a battle mode punch",
            damageDealt(pig, () -> battleModePunch(helper, player, pig)), bareInBattleMode);

        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        // On purpose: a tool with moves and damage of its own is a weapon, as much as a sword.
        for (ItemStack weapon : List.of(new ItemStack(Items.IRON_SWORD), new ItemStack(Items.IRON_AXE), new ItemStack(Items.IRON_PICKAXE))) {
            player.setItemInHand(InteractionHand.MAIN_HAND, weapon);
            helper.assertTrue(!Reinforcement.appliesTo(player) && Reinforcement.fistModifier(player) == null,
                weapon + " in the hand counts as a reinforced fist");
        }

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        pig.discard();
        helper.succeed();
    }

    private static float reinforced(ValueModifier fist, float damage) {
        return ValueModifier.calculator().attach(fist).getResult(damage);
    }

    private static void assertDamage(GameTestHelper helper, String hit, float dealt, float expected) {
        helper.assertTrue(expected > 0.0F && Math.abs(dealt - expected) < SMALL, hit + " did " + dealt + " damage, expected " + expected);
    }

    // =====================================================================
    // What clients are told
    // =====================================================================

    /**
     * A mob's real hit starts a fight, gives a little cursed energy, and the player's own
     * client is told "in combat" by the per-tick sync, in a real packet.
     * <p>
     * The husk has no will of its own; the test makes it swing with the same call its attack
     * goal makes. A husk and not a zombie, because the test has to wait out the player's spawn
     * protection and a zombie burns in daylight.
     */
    @GameTest(template = "empty", batch = BATCH, timeoutTicks = 200)
    public static void aMobsHitStartsAFightAndThePlayersClientIsTold(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity() / 2.0F);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, MIDDLE);

        helper.runAfterDelay(SPAWN_PROTECTION_TICKS, () -> {
            helper.assertTrue(!CombatTracker.isInCombat(player), "the player is in combat before anything hit them");
            TestPlayers.forgetReceived(player);
            float energyBefore = data.getCursedEnergy();
            float healthBefore = player.getHealth();

            husk.doHurtTarget(player);

            helper.assertTrue(player.getHealth() < healthBefore, "the husk's hit did no damage");
            helper.assertTrue(CombatTracker.isInCombat(player) && CombatTracker.isFighting(player, husk),
                "a husk's hit did not start a fight");
            helper.assertTrue(data.getCursedEnergy() > energyBefore,
                "a hit taken in a real fight gave no cursed energy: " + data.getCursedEnergy());

            // Nothing in the test sends anything: the next player tick has to.
            helper.runAfterDelay(3, () -> {
                boolean told = false;
                for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                    told |= payload.entityId() == player.getId() && payload.view().inCombat();
                }
                helper.assertTrue(told, "the player's client was not told \"in combat\"");
                husk.discard();
                helper.succeed();
            });
        });
    }

    /**
     * A player who comes into view while another player is half way through the stance is told
     * about the stance, and is told nothing that is not theirs to know.
     * <p>
     * A stance that is told only when it starts is missed by a player who walks up a second
     * later. The test makes the call the game's tracker makes when one player starts to see another, and reads the packet
     * the watcher gets: the stance flag is set, and the other player's cursed energy, Focus
     * and progress are not in it.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void aPlayerWhoComesIntoViewLearnsTheStanceAndNoNumbers(GameTestHelper helper) {
        ServerPlayer inStance = TestPlayers.join(helper);
        ServerPlayer watcher = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(inStance);
        data.awaken();
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());

        helper.assertTrue(FocusCharge.beginStance(inStance), "he takes no stance, so there is nothing to tell anyone");
        TestPlayers.forgetReceived(watcher);

        // What the game calls when "inStance" comes into "watcher"'s view.
        EventHooks.onStartEntityTracking(inStance, watcher);

        SorceryView seen = null;
        for (SorceryStatePayload payload : TestPlayers.received(watcher, SorceryStatePayload.class)) {
            if (payload.entityId() == inStance.getId()) {
                seen = payload.view();
            }
        }
        helper.assertTrue(seen != null, "the watcher was told nothing about the player who came into view");
        helper.assertTrue(seen.inStance(), "the watcher was not told that the player is in a stance");
        helper.assertTrue(seen.isSorcerer(), "the watcher was not told the player's path");
        helper.assertTrue(seen.own().isEmpty(), "the watcher was sent another player's cursed energy and Focus");
        helper.assertTrue(seen.progress().isEmpty(), "the watcher was sent another player's progress");

        helper.succeed();
    }

    /**
     * The same news for somebody who is watching already: when a stance begins, nothing in the test
     * sends it, and the watcher's client is told by the next player tick. Who is a watcher is
     * decided by the game's own tracker; two players who stand together see each other.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void whoIsWatchingIsToldWhenAStanceBegins(GameTestHelper helper) {
        ServerPlayer inStance = TestPlayers.join(helper);
        ServerPlayer watcher = TestPlayers.join(helper);
        SorceryPlayers.get(inStance).awaken();
        SorceryPlayers.get(inStance).setCursedEnergy(SorceryConfig.ceTuning().capacity());

        // The game needs a moment to send the watcher the ground and then the other player.
        helper.runAfterDelay(20, () -> {
            TestPlayers.forgetReceived(watcher);
            helper.assertTrue(FocusCharge.beginStance(inStance), "he takes no stance, so there is nothing to tell anyone");
            helper.runAfterDelay(3, () -> {
                boolean told = false;
                for (SorceryStatePayload payload : TestPlayers.received(watcher, SorceryStatePayload.class)) {
                    told |= payload.entityId() == inStance.getId() && payload.view().inStance() && payload.view().own().isEmpty();
                }
                helper.assertTrue(told, "a player who was watching was not told that a stance began");
                helper.succeed();
            });
        });
    }

    /**
     * A respawn after death, made with the call the server makes: the new player entity keeps
     * the path and the cursed energy, has an empty Focus, has forgotten the held Charge key,
     * and its client is sent the whole state again.
     * <p>
     * The player is not actually killed first; the server's respawn call treats the old entity
     * as dead either way, and that is the part the mod listens to.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void aRespawnKeepsThePathEmptiesTheFocusAndTellsTheClient(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        float energy = SorceryConfig.ceTuning().capacity() / 2.0F;
        data.setCursedEnergy(energy);
        data.setFocus(1.0F);
        FocusCharge.setKeyHeld(player, true);
        TestPlayers.forgetReceived(player);

        // "false": not everything is kept, which is what makes it a death and not a trip home from the End.
        ServerPlayer reborn = helper.getLevel().getServer().getPlayerList()
            .respawn(player, false, Entity.RemovalReason.KILLED);

        SorceryData kept = SorceryPlayers.get(reborn);
        helper.assertTrue(reborn != player, "the respawn made no new player entity");
        helper.assertTrue(kept.isSorcerer() && kept.hasCeStep(CeStep.REINFORCEMENT), "death took the path or a CE step");
        helper.assertTrue(kept.getCursedEnergy() == energy, "death changed the cursed energy: " + kept.getCursedEnergy());
        helper.assertTrue(kept.getFocus() == 0.0F, "death did not empty the Focus: " + kept.getFocus());
        helper.assertTrue(!FocusCharge.isKeyHeld(reborn) && !FocusCharge.asksEnergy(reborn), "the new player entity still holds the energy key");

        SorceryView told = null;
        for (SorceryStatePayload payload : TestPlayers.received(reborn, SorceryStatePayload.class)) {
            if (payload.entityId() == reborn.getId()) {
                told = payload.view();
            }
        }
        helper.assertTrue(told != null, "the client was told nothing about its new player entity");
        helper.assertTrue(told.isSorcerer() && told.own().isPresent() && told.progress().isPresent(),
            "the client was not sent the whole state after the respawn");
        helper.assertTrue(told.focus() == 0.0F && told.cursedEnergy() == energy,
            "the client was sent a Focus of " + told.focus() + " and " + told.cursedEnergy() + " cursed energy");

        helper.succeed();
    }

    // =====================================================================
    // The packets and the awakening
    // =====================================================================

    /**
     * Every packet of the mod is registered, in the direction it travels, and three that a
     * client sends reach their handlers: the energy key, the book's path choice and "I opened
     * the book". After the path choice the server tells the client by itself.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void thePacketsAreRegisteredAndReachTheirHandlers(GameTestHelper helper) {
        // CLIENTBOUND: a client receives it. SERVERBOUND: the server receives it. PayloadsTest fails when a packet is in neither list.
        List.of(SorceryStatePayload.TYPE, FeatEarnedPayload.TYPE, HitStopPayload.TYPE, ChasePayload.TYPE, OutcomePayload.TYPE,
            SprintStartPayload.TYPE, FocusSignsPayload.TYPE, SpecialCooldownsPayload.TYPE, PerfectDodgePayload.TYPE, CooldownsPayload.TYPE,
            SpecialFxPayload.TYPE, FlashLandedPayload.TYPE, FlashComingPayload.TYPE, TestPanelPayload.TYPE, FightLogPayload.TYPE, MenuAnswerPayload.TYPE, EmptySlotPayload.TYPE)
            .forEach(type -> assertRegistered(helper, type, PacketFlow.CLIENTBOUND));
        List.of(ChargeKeyPayload.TYPE, GuardPressPayload.TYPE, FeintPayload.TYPE, ChoosePathPayload.TYPE, ChooseStylePayload.TYPE, ConfirmTreePayload.TYPE, ChooseVowPayload.TYPE, BookOpenedPayload.TYPE,
            MenuCommandPayload.TYPE, EmptySlotPayload.TYPE, BreakFreePayload.TYPE, SkillKeyPayload.TYPE, CursedJumpPayload.TYPE, ZoneLookPayload.TYPE)
            .forEach(type -> assertRegistered(helper, type, PacketFlow.SERVERBOUND));

        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        helper.assertTrue(!TestPlayers.received(player, SorceryStatePayload.class).isEmpty(),
            "a player who logged in was not sent their state");

        // The energy key. A joined test player holds it (TestPlayers.join); this one starts as somebody who has
        // not touched it, or the press below would be the second one, which takes the energy back.
        TestPlayers.letTheEnergyKeyGo(player);
        TestPlayers.sendFromClient(player, new ChargeKeyPayload(true));
        helper.assertTrue(FocusCharge.isKeyHeld(player) && FocusCharge.asksEnergy(player),
            "the \"energy key down\" packet did not reach the server's rules");
        TestPlayers.sendFromClient(player, new ChargeKeyPayload(false));
        helper.assertTrue(!FocusCharge.isKeyHeld(player), "the \"energy key up\" packet did not reach the server's rules");
        helper.assertTrue(FocusCharge.asksEnergy(player), "a short press does not wait for the next blow");

        // The book's one-time path choice.
        TestPlayers.forgetReceived(player);
        TestPlayers.sendFromClient(player, new ChoosePathPayload(SorceryPath.SORCERER));
        helper.assertTrue(data.isSorcerer() && data.hasChosenPath(), "the path choice did not reach the server's rules");
        helper.assertTrue(data.getCursedEnergy() > 0.0F, "a new Sorcerer has no cursed energy");
        helper.assertTrue(data.getFocus() == 1.0F && data.hasFocusGift(), "a new Sorcerer got no first Focus: " + data.getFocus());
        // The choice is made once: a second packet changes nothing.
        TestPlayers.sendFromClient(player, new ChoosePathPayload(SorceryPath.HUMAN));
        helper.assertTrue(data.isSorcerer(), "a second path choice was accepted");

        // A feat: the server tells the client, and "I opened the book" clears the "!".
        helper.assertTrue(FeatGrants.grant(player, Feats.CE_GUARD), "the feat was not granted");
        helper.assertTrue(!TestPlayers.received(player, FeatEarnedPayload.class).isEmpty(),
            "the client was not told about the feat");
        helper.assertTrue(data.hasUnseenProgress(), "a new feat did not set the book's \"!\"");
        TestPlayers.sendFromClient(player, new BookOpenedPayload());
        helper.assertTrue(!data.hasUnseenProgress(), "the \"book opened\" packet did not reach the server's rules");

        // Nothing in the test sends the new state: the next player tick has to.
        helper.runAfterDelay(3, () -> {
            SorceryView told = null;
            for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                if (payload.entityId() == player.getId() && payload.view().progress().isPresent()) {
                    told = payload.view();
                }
            }
            helper.assertTrue(told != null, "the client was not told about the new path and the feat");
            // The short press of above still waits, or has gone out: either way the new Sorcerer's game was told how the key stands.
            helper.assertTrue(!TestPlayers.received(player, FocusSignsPayload.class).isEmpty(),
                "the game of a new Sorcerer was not told whether the energy key is on");
            helper.assertTrue(told.isSorcerer(), "the client was not told the new path");
            helper.assertTrue(told.progress().get().feats().contains(Feats.CE_GUARD.id()),
                "the client was not told about the feat in the book's data");
            helper.assertTrue(!told.progress().get().unseenProgress(), "the client was not told that the book was seen");
            helper.succeed();
        });
    }

    /**
     * The awakening through a real kill: a Human who ate a relic and is at low health becomes a
     * Sorcerer by killing a zombie with a punch, and not by killing one with an arrow. After
     * it, the player's client is told the new path.
     */
    @GameTest(template = "empty", batch = BATCH)
    public static void aLowHealthPunchKillAwakensAndAnArrowKillDoesNot(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.setRelicEaten(true);
        player.setHealth(1.0F);

        // Each zombie is left with so little health that any hit kills it.
        Zombie shot = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        shot.setHealth(0.05F);
        Projectile arrow = shotOf(helper, player, EntityType.ARROW);
        shot.hurt(shotDamage(arrow, player), 4.0F);
        arrow.discard();
        helper.assertTrue(!shot.isAlive(), "the arrow did not kill the zombie");
        helper.assertTrue(!data.isSorcerer(), "a kill with an arrow awakened the player");

        Zombie punched = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, MIDDLE);
        punched.setHealth(0.05F);
        TestPlayers.forgetReceived(player);
        punch(player, punched);
        helper.assertTrue(!punched.isAlive(), "the punch did not kill the zombie");
        helper.assertTrue(data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT),
            "a punch kill at low health did not awaken the player");
        helper.assertTrue(data.getCursedEnergy() > 0.0F, "the awakened player has no cursed energy");

        // Nothing in the test sends the new state: the next player tick has to.
        helper.runAfterDelay(3, () -> {
            boolean told = false;
            for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                told |= payload.entityId() == player.getId() && payload.view().isSorcerer();
            }
            helper.assertTrue(told, "the client was not told that the player is a Sorcerer now");
            helper.succeed();
        });
    }

    // =====================================================================
    // Helpers
    // =====================================================================

    /**
     * Lets one hit land on a target at full health and answers how much health it took. The
     * short time after a hit in which vanilla ignores further hits is cleared first, so several
     * hits can be measured in one tick.
     */
    private static float damageDealt(LivingEntity target, Runnable hit) {
        target.setHealth(target.getMaxHealth());
        target.invulnerableTime = 0;
        float before = target.getHealth();
        hit.run();
        return before - target.getHealth();
    }

    /**
     * A plain vanilla punch with whatever the player holds: the call the server makes when a
     * client reports a left click on an entity. The attack cooldown is reset first, so every
     * punch of a test is made at the same, low, strength.
     */
    static void punch(ServerPlayer player, Entity target) {
        player.resetAttackStrengthTicker();
        player.attack(target);
    }

    /**
     * A bare-hand hit the way Epic Fight's battle mode makes one: Epic Fight's player patch
     * builds its own kind of damage and delivers it. In game an attack animation makes these
     * two calls when the fist reaches the target.
     */
    static void battleModePunch(GameTestHelper helper, ServerPlayer player, Entity target) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        helper.assertTrue(patch != null, "Epic Fight has no player patch for the test player");
        EpicFightDamageSource damage = patch.getDamageSource(Animations.FIST_AUTO1, InteractionHand.MAIN_HAND);
        patch.attack(damage, target, InteractionHand.MAIN_HAND);
    }

    /**
     * An arrow or a trident that belongs to the player and is in the level, but does not fly: it
     * is put on the player's position and the test takes it out again in the same tick. Being in
     * the level matters, because that is when Epic Fight notes who shot it.
     */
    private static Projectile shotOf(GameTestHelper helper, ServerPlayer owner, EntityType<? extends Projectile> kind) {
        Projectile shot = kind.create(helper.getLevel());
        helper.assertTrue(shot != null, "the game could not create " + kind);
        shot.setOwner(owner);
        shot.setPos(owner.getX(), owner.getY(), owner.getZ());
        helper.getLevel().addFreshEntity(shot);
        return shot;
    }

    /** The damage this shot would deal, made with the call it makes itself when it hits. */
    private static DamageSource shotDamage(Projectile shot, ServerPlayer owner) {
        DamageSources sources = shot.level().damageSources();
        return shot instanceof AbstractArrow arrow && !(shot instanceof ThrownTrident)
            ? sources.arrow(arrow, owner) : sources.trident(shot, owner);
    }

    private static void assertRegistered(GameTestHelper helper, CustomPacketPayload.Type<?> type, PacketFlow receivedBy) {
        helper.assertTrue(NetworkRegistry.getCodec(type.id(), ConnectionProtocol.PLAY, receivedBy) != null,
            "the packet " + type.id() + " is not registered for the " + receivedBy + " direction");
    }
}
