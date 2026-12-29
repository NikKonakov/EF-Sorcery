package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Good fighting fills the Focus ({@code energy/focus/FocusGain}): which actions give a piece of the bar, how big it is,
 * and which give nothing. The sizes themselves are checked by {@code FocusGainRulesTest}; here the game decides
 * who counts as an opponent and what counts as one blow.
 * <p>
 * The clock of the world stands still within a test, and one tick holds one blow for the rule, so a test that
 * deals several blows says "the blow is over" between them.
 * A real punch, with its second impact a second later, is in {@code RealEventGameTests}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FocusGainGameTests {
    private FocusGainGameTests() {}

    private static final float CLOSE = 0.001F;

    private static ServerPlayer sorcerer(GameTestHelper helper, String name) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, name);
        SorceryPlayers.get(player).awaken();
        SorcererSkills.settle(player);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        CeGuardGameTests.patchOf(helper, player).resetHolding();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        DivergentFist.forgetAfterDeath(player);
        FocusGain.forget(player);
        SorceryPlayers.get(player).reset();
        SorcererSkills.settle(player);
    }

    /** One blow of his own that took 3 health, as a new blow. @return how much the Focus grew */
    private static float blow(ServerPlayer player, LivingEntity target, ItemStack with) {
        FocusGain.blowIsOver(player);
        return FocusGain.blowLanded(player, target, 3.0F, with);
    }

    private static void expect(List<String> wrong, String what, float got, float expected) {
        if (Math.abs(got - expected) > CLOSE) {
            wrong.add(what + " gave " + got * 100.0F + "% and not " + expected * 100.0F + "%");
        }
    }

    /**
     * The first check of the design: four blows, then a parry, then a blow give 0.24 of a cell four times, then 1.2 and 0.48.
     * Whoever attacks and defends in turn gets double.
     */
    @GameTest(template = "empty")
    public static void fourBlowsAParryAndABlow(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_gain_series");
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        List<String> wrong = new ArrayList<>();

        for (int number = 1; number <= 4; number++) {
            expect(wrong, "blow " + number, blow(player, zombie, ItemStack.EMPTY), 0.24F / 6.0F);
        }
        if (FocusGain.isMixing(player)) {
            wrong.add("he mixes attack and defence before he has defended once");
        }
        expect(wrong, "the parry after them", FocusGain.parried(player, zombie), 1.2F / 6.0F);
        expect(wrong, "the blow after the parry", blow(player, zombie, ItemStack.EMPTY), 0.48F / 6.0F);
        expect(wrong, "all six together", data.getFocus(), 2.64F / 6.0F);
        if (!FocusGain.isMixing(player)) {
            wrong.add("he does not mix attack and defence after a blow and a parry");
        }

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * One swing through several enemies is one blow, a weapon gives half, and a blow that carried energy gives
     * nothing: it was paid from the same bar.
     */
    @GameTest(template = "empty")
    public static void whatCountsAsOneBlow(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_gain_blow");
        SorceryData data = SorceryPlayers.get(player);
        Zombie first = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Husk second = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 2));
        Husk third = helper.spawn(EntityType.HUSK, new BlockPos(0, 1, 2));
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        List<String> wrong = new ArrayList<>();

        // One swing meets three: the first fills, the others are the same blow.
        expect(wrong, "the first enemy of a swing", blow(player, first, ItemStack.EMPTY), TestPlayers.cells(player, gains.blow()));
        expect(wrong, "the second enemy of the same swing", FocusGain.blowLanded(player, second, 3.0F, ItemStack.EMPTY), 0.0F);
        expect(wrong, "the third enemy of the same swing", FocusGain.blowLanded(player, third, 3.0F, ItemStack.EMPTY), 0.0F);

        // A blow that took no health is none.
        FocusGain.blowIsOver(player);
        expect(wrong, "a blow that took no health", FocusGain.blowLanded(player, first, 0.0F, ItemStack.EMPTY), 0.0F);

        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        expect(wrong, "a blow with a sword", blow(player, first, sword), TestPlayers.cells(player, gains.blow() * gains.weaponShare()));
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // One cell at Lag: the punch sends all of it into the second impact, and fills nothing.
        data.setStyleStep(StyleStep.LAG);
        data.setFocus(0.5F);
        FocusCharge.spendOnHit(player, first, ItemStack.EMPTY);
        if (data.getFocus() != 0.0F) {
            wrong.add("a punch at Lag with one cell left " + data.getFocus());
        }
        expect(wrong, "a punch that carried energy", blow(player, first, ItemStack.EMPTY), 0.0F);

        first.discard();
        second.discard();
        third.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * No opponent, no gain: a cow that does not fight back, a villager, another player, a dodge that slipped
     * nothing. A Human has no Focus to fill. A mob out of a spawner counts while the setting says so.
     */
    @GameTest(template = "empty")
    public static void whoIsNoOpponentFillsNothing(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_gain_nobody");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayer other = TestPlayers.standIn(helper, "sorcery_gain_other");
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(1, 1, 2));
        Villager villager = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(0, 1, 2));
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        List<String> wrong = new ArrayList<>();

        expect(wrong, "a blow on a cow", blow(player, cow, ItemStack.EMPTY), 0.0F);
        expect(wrong, "a blow on a villager", blow(player, villager, ItemStack.EMPTY), 0.0F);
        expect(wrong, "a blow on another player", blow(player, other, ItemStack.EMPTY), 0.0F);
        expect(wrong, "a parry of another player", FocusGain.parried(player, other), 0.0F);
        // A dodge with nobody near: it begins, and no blow comes.
        FocusGain.dodgeBegins(player);
        expect(wrong, "a dodge from nobody", FocusGain.dodged(player, null), 0.0F);
        expect(wrong, "all of that together", data.getFocus(), 0.0F);

        // A Human: the same blow on a zombie.
        data.reset();
        expect(wrong, "a Human's blow on a zombie", blow(player, zombie, ItemStack.EMPTY), 0.0F);
        data.awaken();
        expect(wrong, "a Sorcerer's blow on a zombie", blow(player, zombie, ItemStack.EMPTY), TestPlayers.cells(player, gains.blow()));

        // No zombie: one from a spawner may come as its Cursed twin instead. The same call a monster spawner makes for the mob it creates.
        Silverfish spawned = helper.spawn(EntityType.SILVERFISH, new BlockPos(1, 1, 1));
        EventHooks.finalizeMobSpawn(spawned, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(spawned.blockPosition()), MobSpawnType.SPAWNER, null);
        boolean spawnersCount = SorceryConfig.ENERGY.focusGainSpawnerMobs.get();
        try {
            for (boolean set : new boolean[] {true, false}) {
                SorceryConfig.ENERGY.focusGainSpawnerMobs.set(set);
                expect(wrong, "a mob out of a spawner, with its setting " + set, blow(player, spawned, ItemStack.EMPTY), set ? TestPlayers.cells(player, gains.blow()) : 0.0F);
            }
        } finally {
            SorceryConfig.ENERGY.focusGainSpawnerMobs.set(spawnersCount);
        }
        spawned.discard();

        cow.discard();
        villager.discard();
        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Of the blows one dodge slips only the first counts, and the next dodge counts again. Whoever only defends
     * gets a quarter of the piece.
     */
    @GameTest(template = "empty")
    public static void ofTheBlowsOneDodgeSlipsOnlyTheFirstCounts(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_gain_dodge");
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        float alone = TestPlayers.cells(player, gains.dodge() * gains.defenceOnly());
        List<String> wrong = new ArrayList<>();

        FocusGain.dodgeBegins(player);
        expect(wrong, "the first blow he slipped", FocusGain.dodged(player, zombie), alone);
        expect(wrong, "the second blow of the same dodge", FocusGain.dodged(player, zombie), 0.0F);
        FocusGain.dodgeBegins(player);
        expect(wrong, "the first blow of the next dodge", FocusGain.dodged(player, zombie), alone);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The guard goes up, and five blows land on it: one gain. Raised again, the next blow counts again. The
     * blows come the way a zombie's blow comes, through Epic Fight's guard.
     */
    @GameTest(template = "empty")
    public static void ofTheBlowsOnOneRaisedGuardOnlyTheFirstCounts(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_gain_block");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource hit = player.damageSources().mobAttack(zombie);
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        float alone = TestPlayers.cells(player, gains.block() * gains.defenceOnly());
        int window = (int) Math.round(SorceryConfig.GUARD.parryWindowSeconds.get() * 20.0);
        List<String> wrong = new ArrayList<>();

        for (int guard = 1; guard <= 2; guard++) {
            CeGuardGameTests.raiseGuard(helper, player);
            // Raised long ago: none of the blows is a parry.
            player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - window, 0, true);
            for (int number = 1; number <= 5; number++) {
                patch.setStamina(patch.getMaxStamina());
                float before = data.getFocus();
                boolean stopped = !patch.tryHurt(hit, 3.0F).resultType.dealtDamage();
                Verdict verdict = CeGuardGameTests.lastVerdict(player);
                // The later blows cost more and more stamina and may break the guard; for them only the gain is asked.
                if (number == 1 && (!stopped || verdict == Verdict.PARRIED)) {
                    wrong.add("guard " + guard + ", blow 1 was not blocked: stopped " + stopped + ", judged " + verdict);
                }
                expect(wrong, "guard " + guard + ", blow " + number, data.getFocus() - before, number == 1 ? alone : 0.0F);
            }
        }

        zombie.discard();
        player.setData(SorceryAttachments.PARRY_TIMER, new ParryTimer());
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
