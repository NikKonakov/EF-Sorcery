package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHitRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.EnergyKey;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the timed hit of the step Mastery: a tap of the energy key as the
 * fist touches lands the energy with the fist. They run inside the real dedicated server of the "server-start"
 * check, like the ones in {@link SorceryGameTests}, which explains how such a test works.
 * <p>
 * No Epic Fight punch is thrown here. Like {@link TechniqueGameTests}, they call the methods the game's events
 * call, in the same order, with a stand-in player and a real zombie; the clock of the world stands still within a
 * test, so a tap gets its game time by hand. They prove the rules on real entities and the loaded config. That
 * Epic Fight's hook fires for a real punch, and that the key's packet arrives in time, shows only in the author's game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "timedhitgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class TimedHitGameTests {

    private TimedHitGameTests() {
    }

    private static final float SMALL = 1.0E-4F;

    /** The part of a full Focus one punch takes at Mastery. */
    private static float share() {
        return StyleLadderRules.share(StyleStep.MASTERY, SorceryConfig.DIVERGENT.styleLadderTuning());
    }

    /** What the energy of one punch at Mastery deals as a second impact: no armor on the Sorcerer, default style. */
    private static float lateImpact() {
        return DivergentFistRules.impactDamage(StyleStep.MASTERY, share(), 1.0F, SorceryConfig.divergentTuning());
    }

    /** A Sorcerer at Mastery with a full Focus whose energy key nobody has touched. */
    private static ServerPlayer master(GameTestHelper helper, String name) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.MASTERY);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        TestPlayers.letTheEnergyKeyGo(player);
        return player;
    }

    /** The key went down long before this blow and is still held: every blow gets energy, and none is timed. */
    private static void holdTheKeySinceLong(ServerPlayer player) {
        EnergyKey key = new EnergyKey();
        // Two seconds ago, also in a world that is younger than that: longer than the pause after a miss.
        key.down(player.level().getGameTime() - 40L, SorceryConfig.ENERGY.energyKeyPressTicks(), false, false);
        player.setData(SorceryAttachments.ENERGY_KEY, key);
    }

    /** The numbers of the timed hit reach the rules from the config the server has loaded. */
    @GameTest(template = "empty")
    public static void theNumbersOfTheTimedHitComeFromTheLoadedConfig(GameTestHelper helper) {
        TimedHitRules.Tuning tuning = SorceryConfig.TIMED_HIT.tuning();
        helper.assertTrue(tuning.enabled() == SorceryConfig.TIMED_HIT.enabled.get(), "timedHit.enabled did not reach the rules");
        helper.assertTrue(tuning.tapSeconds() == SorceryConfig.TIMED_HIT.tapSeconds.get().floatValue(), "timedHit.tapSeconds did not reach the rules");
        helper.assertTrue(tuning.earlySeconds() == SorceryConfig.TIMED_HIT.earlySeconds.get().floatValue(), "timedHit.earlySeconds did not reach the rules");
        helper.assertTrue(tuning.lagSeconds() == SorceryConfig.TIMED_HIT.lagSeconds.get().floatValue(), "timedHit.lagSeconds did not reach the rules");
        helper.assertTrue(tuning.missSeconds() == SorceryConfig.TIMED_HIT.missSeconds.get().floatValue(), "timedHit.missSeconds did not reach the rules");
        helper.assertTrue(tuning.damageTimes() == SorceryConfig.TIMED_HIT.damageTimes.get().floatValue(), "timedHit.damageTimes did not reach the rules");
        helper.succeed();
    }

    /**
     * A plain punch at Mastery, and a tap a tick after the touch: the punch takes its share of the Focus now, the
     * energy takes health at once, nothing is left on the waiting list, and the zombie is not stunned. The same
     * energy as a second impact takes less.
     */
    @GameTest(template = "empty")
    public static void aTapAtTheTouchLandsTheEnergyWithTheFist(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = master(helper, "sorcery-timed-hit-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Zombie other = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();

        TimedHit.touched(player, zombie, 1.0F, true, false);
        helper.assertTrue(data.getFocus() == 1.0F, "the touch alone took from the Focus: " + data.getFocus());
        helper.assertTrue(!TimedHit.runDue(player), "a key nobody has touched timed the blow");

        float before = zombie.getHealth();
        helper.assertTrue(TimedHit.tapped(player, now + 1), "a tap one tick after the touch was no timed hit");
        float taken = before - zombie.getHealth();
        helper.assertTrue(taken > 0.0F, "the timed hit took no health at once");
        helper.assertTrue(Math.abs(data.getFocus() - (1.0F - share())) < SMALL, "the timed hit did not take one share: Focus " + data.getFocus());
        helper.assertTrue(DivergentFist.waiting(player) == 0, "a timed hit left a second impact on its way");
        helper.assertTrue(!TrainingDummy.isStunned(zombie), "a timed hit stunned the zombie");
        helper.assertTrue(!TimedHit.tapped(player, now + 2), "one touch was timed twice");

        // The same energy a second later, on a zombie like the first.
        float otherBefore = other.getHealth();
        DivergentFist.strike(player, other, StyleStep.MASTERY, share());
        float late = otherBefore - other.getHealth();
        if (SorceryConfig.TIMED_HIT.tuning().damageTimes() > 1.0F) {
            helper.assertTrue(taken > late, "the timed hit took " + taken + ", the second impact " + late + ": it is not worth more");
        }

        zombie.discard();
        other.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The key is held, so the punch carries energy the usual way and its second impact waits. A held key times
     * nothing. A new tap at the touch brings that impact forward: it lands now, takes no second share, and nothing
     * comes a second later.
     */
    @GameTest(template = "empty")
    public static void aTapBringsTheWaitingImpactForward(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = master(helper, "sorcery-timed-forward-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();
        holdTheKeySinceLong(player);

        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "a punch with the key held sent no second impact");
        TimedHit.touched(player, zombie, 1.0F, true, false);
        helper.assertTrue(!TimedHit.runDue(player) && DivergentFist.waiting(player) == 1, "a key held for two seconds timed the blow");

        float focus = data.getFocus();
        float before = zombie.getHealth();
        helper.assertTrue(TimedHit.tapped(player, now + 2), "a tap two ticks after the touch was no timed hit");
        helper.assertTrue(zombie.getHealth() < before, "the impact that was brought forward took no health");
        helper.assertTrue(data.getFocus() == focus, "the tap took a second share: Focus " + data.getFocus() + ", before " + focus);
        helper.assertTrue(DivergentFist.waiting(player) == 0, "the impact is still on the waiting list");
        int delay = DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());
        helper.assertTrue(DivergentFist.runDue(player, now + delay) == 0, "the impact came a second time when it was due");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The key went down in the tick of the touch, a moment before the fist: the blow took its energy as usual, and
     * when the tick is over that energy lands with the fist.
     */
    @GameTest(template = "empty")
    public static void aTapJustBeforeTheTouchCountsWhenTheTickIsOver(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = master(helper, "sorcery-timed-early-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        // The key goes down now, in the tick of the touch.
        EnergyKey key = new EnergyKey();
        key.down(player.level().getGameTime(), SorceryConfig.ENERGY.energyKeyPressTicks(), true, false);
        player.setData(SorceryAttachments.ENERGY_KEY, key);

        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 1.0F);
        helper.assertTrue(DivergentFist.waiting(player) == 1, "a punch with the key down sent no second impact");
        float before = zombie.getHealth();
        TimedHit.touched(player, zombie, 1.0F, true, false);
        helper.assertTrue(zombie.getHealth() == before, "the energy landed from inside the punch's own damage");
        helper.assertTrue(TimedHit.runDue(player), "a tap in the tick of the touch was no timed hit");
        helper.assertTrue(zombie.getHealth() < before && DivergentFist.waiting(player) == 0, "the energy did not land when the tick was over");
        helper.assertTrue(!TimedHit.runDue(player), "the same touch landed twice");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /** A tap after the window is a press like any other: nothing lands, nothing is taken, and the touch is forgotten. */
    @GameTest(template = "empty")
    public static void aTapAfterTheWindowChangesNothing(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery-timed-late-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();

        TimedHit.touched(player, zombie, 1.0F, true, false);
        // A stand-in player has no client behind him: no way there and back is added.
        long closes = TimedHitRules.closesAt(now, 0, SorceryConfig.TIMED_HIT.tuning());
        float before = zombie.getHealth();
        helper.assertTrue(!TimedHit.tapped(player, closes + 1), "a tap one tick after the window was a timed hit");
        helper.assertTrue(zombie.getHealth() == before && data.getFocus() == 1.0F, "a late tap took health or Focus");
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "after a late tap the old touch was timed after all");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /** Nothing is timed before Mastery, in a special, with a weapon, for a blow that took nothing, or switched off in the test menu. */
    @GameTest(template = "empty")
    public static void onlyAnOrdinaryFistBlowOfMasteryIsTimed(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery-timed-only-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();
        float before = zombie.getHealth();

        data.setStyleStep(StyleStep.RHYTHM);
        TimedHit.touched(player, zombie, 1.0F, true, false);
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a blow at Rhythm was timed");
        data.setStyleStep(StyleStep.MASTERY);
        TimedHit.touched(player, zombie, 1.0F, true, true);
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a blow of a special was timed");
        TimedHit.touched(player, zombie, 1.0F, false, false);
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a blow with a weapon was timed");
        TimedHit.touched(player, zombie, 0.0F, true, false);
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a blow that took nothing was timed");
        TestSwitch.TIMED_HIT.flip(player);
        TimedHit.touched(player, zombie, 1.0F, true, false);
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a blow was timed with the switch of the test menu off");
        TestSwitch.TIMED_HIT.flip(player);
        helper.assertTrue(zombie.getHealth() == before && data.getFocus() == 1.0F, "one of them took health or Focus");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * With less than a share in the Focus a tap takes nothing and lands nothing. The touch stays for its window:
     * the same tap with enough Focus is a timed hit.
     */
    @GameTest(template = "empty")
    public static void withLessThanAShareTheTapTakesNothing(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F) || !(share() < 1.0F)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = master(helper, "sorcery-timed-poor-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();
        float little = share() / 2.0F;
        data.setFocus(little);

        TimedHit.touched(player, zombie, 1.0F, true, false);
        float before = zombie.getHealth();
        helper.assertTrue(!TimedHit.tapped(player, now + 1), "a tap with half a share in the Focus was a timed hit");
        helper.assertTrue(zombie.getHealth() == before && data.getFocus() == little, "a tap without a share took health or Focus");
        data.setFocus(1.0F);
        helper.assertTrue(TimedHit.tapped(player, now + 2), "with enough Focus the same touch could not be timed any more");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * A plain punch fills the Focus a little, and a blow with energy fills nothing. A tap makes the plain punch a
     * blow with energy after it has filled the Focus, so the tap takes its share from the Focus as it stood before
     * the punch: the timed hit costs what the ordinary strengthened attack costs, not less.
     */
    @GameTest(template = "empty")
    public static void aTimedHitCostsWhatTheOrdinaryWayCosts(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F) || !(share() < 0.5F)) {
            helper.succeed();
            return;
        }
        ServerPlayer player = master(helper, "sorcery-timed-price-test");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        long now = player.level().getGameTime();
        data.setFocus(0.5F);

        // The plain punch lands: the Focus grows, and its window opens.
        FocusGain.blowIsOver(player);
        float gained = FocusGain.blowLanded(player, zombie, 1.0F, ItemStack.EMPTY);
        TimedHit.touched(player, zombie, 1.0F, true, false);
        boolean timed = TimedHit.tapped(player, now + 1);
        float left = data.getFocus();

        zombie.discard();
        FocusGain.forget(player);
        data.reset();
        helper.assertTrue(timed, "a tap one tick after the touch was no timed hit");
        if (SorceryConfig.ENERGY.focusGainTuning().blow() > 0.0F) {
            helper.assertTrue(gained > 0.0F, "the plain punch filled nothing, so this test proved nothing");
        }
        helper.assertTrue(Math.abs(left - (0.5F - share())) < SMALL,
            "after a plain punch (+" + gained + ") and a timed hit the Focus is " + left + ", not half a bar less one share");
        helper.succeed();
    }

    /**
     * Through the game's own doors: the punch is a real one of a player in battle mode, so Epic Fight's hook has to
     * reach {@link TimedHit}, and the key goes down the way the client's message brings it
     * ({@code FocusCharge.setKeyHeld}). In the tick of the touch that press is the timed hit: it pays for the punch
     * and lands the energy now. While the key stays down it is a held key and gives energy to what follows; let go,
     * it gives nothing more (the leap after it: {@code ChaseGameTests.aTapThatIsHeldTimesThePunchAndPaysForTheLeap}).
     */
    @GameTest(template = "empty")
    public static void aPressAtTheTouchOfARealPunchIsTheTimedHit(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled() || !(lateImpact() > 0.0F)) {
            helper.succeed();
            return;
        }
        ServerPlayerPatch patch = ChaseGameTests.mahito(helper, "sorcery_test_timed_real");
        ServerPlayer player = patch.getOriginal();
        SorceryData data = SorceryPlayers.get(player);
        ChaseGameTests.readyToPay(player);
        TestPlayers.letTheEnergyKeyGo(player);
        Mob zombie = ChaseGameTests.toughZombie(helper);

        boolean landed = ChaseGameTests.hitLands(patch, SorceryStyleHits.of(FightingStyle.FOLDING).combo().get(0), zombie);
        float focus = data.getFocus();
        float health = zombie.getHealth();
        FocusCharge.setKeyHeld(player, true);
        float taken = health - zombie.getHealth();
        float paid = focus - data.getFocus();
        int waiting = DivergentFist.waiting(player);
        boolean whileDown = FocusCharge.asksEnergy(player);
        FocusCharge.setKeyHeld(player, false);
        boolean letGo = FocusCharge.asksEnergy(player);

        zombie.discard();
        ChaseGameTests.leave(patch);
        helper.assertTrue(landed, "the plain punch never landed");
        helper.assertTrue(taken > 0.0F, "the key went down in the tick of a real punch's touch and no energy landed");
        helper.assertTrue(Math.abs(paid - share()) < SMALL, "the timed hit of a real punch took " + paid + " of the Focus, not one share");
        helper.assertTrue(waiting == 0, "a timed hit left a second impact on its way");
        helper.assertTrue(whileDown, "a key that stays down after a timed hit gives no energy to what follows");
        helper.assertTrue(!letGo, "a tap that timed a blow and was let go still gives energy to what follows");
        helper.succeed();
    }
}
