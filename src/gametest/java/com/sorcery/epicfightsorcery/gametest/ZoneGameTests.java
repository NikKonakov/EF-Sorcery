package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLookPayload;
import com.sorcery.epicfightsorcery.combat.flash.ZoneTuning;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.network.SorceryStatePayload;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Husk;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Zone in the game ({@code combat/flash/Zone}). Its lengths are checked by {@code ZoneModelTest} and {@code ZoneStateTest}, and that a real
 * Black Flash opens it by {@link BlackFlashGameTests}; here the game decides what a blow in it does, what a blow with energy costs, and
 * what ends it.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ZoneGameTests {
    private ZoneGameTests() {}

    /** The Zone is on, and its first tick has passed. */
    private static void opens(GameTestHelper helper, ServerPlayer player, Optional<FlashMove> move) {
        Zone.flashLanded(player, move, 0.0F);
        Zone.tick(player);
        helper.assertTrue(Zone.isIn(player), "a Black Flash opened no Zone");
    }

    private static void letPass(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            Zone.tick(player);
        }
    }

    private static float secondsLeft(ServerPlayer player) {
        return SorceryPlayers.get(player).getZoneTicksLeft() / (float) FlashModel.TICKS;
    }

    /** A punch in it is harder, a blow with energy works with an empty Focus and takes nothing, and everybody near is told. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void inTheZonePunchesAreHarderAndEnergyIsFree(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.BLACK_FLASH);
        FocusGain.forget(player);
        FlashGauge.forget(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        patch.toEpicFightMode(false);
        TestPlayers.letTheEnergyKeyGo(player);
        Husk outside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        Husk inside = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));

        // Vanilla makes a punch weaker that comes soon after another one, so both have had time.
        helper.runAfterDelay(30, () -> {
            float before = lostBy(outside, () -> RealEventGameTests.battleModePunch(helper, player, outside));
            helper.runAfterDelay(30, () -> {
                opens(helper, player, Optional.of(FlashMove.FINAL_BLOW));
                float now = lostBy(inside, () -> RealEventGameTests.battleModePunch(helper, player, inside));
                float factor = SorceryConfig.FLASH.zoneTuning().damageFactor();
                // His armor takes a little less of a harder blow, so the factor is not met exactly.
                helper.assertTrue(before > 0.0F && Math.abs(now / before - factor) < 0.05F,
                    "a punch took " + before + " outside the Zone and " + now + " in it, expected x" + factor);

                helper.runAfterDelay(2, () -> {
                    data.setFocus(0.0F);
                    TimedHit.letTheWindowPass(player);
                    FocusCharge.setKeyHeld(player, true);
                    inside.invulnerableTime = 0;
                    RealEventGameTests.battleModePunch(helper, player, inside);
                    int sent = DivergentFist.waiting(player);
                    float focus = data.getFocus();
                    boolean told = false;
                    for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                        told |= payload.entityId() == player.getId() && payload.view().inZone()
                            && payload.view().zone().secondsLeft(player.level().getGameTime()) > 0.0F;
                    }
                    DivergentFist.forgetAfterDeath(player);
                    Zone.clear(player);
                    outside.discard();
                    inside.discard();
                    helper.assertTrue(sent == 1 && focus == 0.0F, "with an empty Focus the punch sent " + sent + " impacts and left the Focus at " + focus);
                    helper.assertTrue(told, "his game was not told that he is in the Zone");
                    helper.succeed();
                });
            });
        });
    }

    private static float lostBy(Husk target, Runnable hit) {
        float before = target.getHealth();
        hit.run();
        return before - target.getHealth();
    }

    /** It runs out, a blow taken takes time from it, and afterwards the gauge is empty and sleeps as long as the Zone has lasted. */
    @GameTest(template = "empty")
    public static void itRunsOutAndTheGaugeSleepsAfterIt(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, "sorcery_test_zone_end");
        SorceryData data = SorceryPlayers.get(player);
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        opens(helper, player, Optional.of(FlashMove.COUNTER_BARRAGE));
        helper.assertTrue(secondsLeft(player) == tuning.middleSeconds(), "a Zone out of the defence began with " + secondsLeft(player) + " s");
        Zone.blowTaken(player);
        helper.assertTrue(secondsLeft(player) == tuning.middleSeconds() - tuning.secondsLostPerBlow(), "after a blow " + secondsLeft(player) + " s were left");

        data.setFlow(0.7F);
        int left = data.getZoneTicksLeft();
        letPass(player, left);
        helper.assertTrue(!Zone.isIn(player) && data.getFlow() == 0.0F, "after its last tick the gauge stands at " + data.getFlow());
        helper.assertTrue(FlashGauge.view(player).asleep(), "the gauge does not sleep");
        letPass(player, left);
        helper.assertFalse(FlashGauge.view(player).asleep(), "it sleeps longer than the Zone has lasted");
        leave(helper, player);
        helper.succeed();
    }

    /**
     * Everybody is told how long it still lasts, and once is enough until something happens to it. The picture of a further Black
     * Flash takes no time from it.
     */
    @GameTest(template = "empty")
    public static void everybodyIsToldHowLongItLastsAndItsClockStandsInAPicture(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, "sorcery_test_zone_clock");
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        opens(helper, player, Optional.empty());
        long now = player.level().getGameTime();
        float begun = Zone.shown(player).secondsLeft(now);
        Zone.blowTaken(player);
        float struck = Zone.shown(player).secondsLeft(now);

        float freeze = 0.5F;
        Zone.flashLanded(player, Optional.empty(), freeze);
        ZoneView further = Zone.shown(player);
        int before = SorceryPlayers.get(player).getZoneTicksLeft();
        int stands = Math.round(freeze * FlashModel.TICKS);
        letPass(player, stands);
        int after = SorceryPlayers.get(player).getZoneTicksLeft();
        letPass(player, 1);
        int runs = SorceryPlayers.get(player).getZoneTicksLeft();
        boolean same = further.secondsLeft(now) == further.secondsLeft(now + stands) && further.secondsLeft(now + stands + 1) < further.secondsLeft(now);
        leave(helper, player);
        helper.assertTrue(begun == tuning.shortSeconds() && struck == begun - tuning.secondsLostPerBlow(),
            "the others were told " + begun + " s, and after a blow " + struck + " s");
        helper.assertTrue(before == after && runs == before - 1 && same,
            "in the picture it went from " + before + " to " + after + " ticks, then to " + runs + "; the others count " + further);
        helper.succeed();
    }

    /** What the Zone looks like on his body is his own choice. It goes from his client to the server, and from there to whoever sees him. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void theOthersSeeTheLookHeChose(GameTestHelper helper) {
        ServerPlayer player = prepared(helper, TestPlayers.join(helper));
        ServerPlayer watcher = TestPlayers.join(helper);
        opens(helper, player, Optional.empty());
        ZoneLook before = Zone.shown(player).look();
        TestPlayers.sendFromClient(player, new ZoneLookPayload(ZoneLook.TAILS));
        TestPlayers.forgetReceived(watcher);
        EventHooks.onStartEntityTracking(player, watcher);
        List<ZoneLook> told = TestPlayers.received(watcher, SorceryStatePayload.class).stream()
            .filter(payload -> payload.entityId() == player.getId()).map(payload -> payload.view().zone().look()).toList();
        helper.assertTrue(before == ZoneLook.SPIKES, "without a choice it is " + before);
        helper.assertTrue(told.equals(List.of(ZoneLook.TAILS)), "he chose the tails, and the watcher was told " + told);
        helper.succeed();
    }

    /** A repeated move lengthens it by half of its own Zone, a new one by a whole one. */
    @GameTest(template = "empty")
    public static void aNewMoveLengthensItMoreThanARepeatedOne(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, "sorcery_test_zone_moves");
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        Optional<FlashMove> liver = Optional.of(FlashMove.LIVER_BLOW);
        opens(helper, player, liver);
        float again = adds(player, liver);
        float other = adds(player, Optional.empty());
        leave(helper, player);
        helper.assertTrue(near(again, tuning.shortSeconds() * tuning.nextShare()) && near(other, tuning.shortSeconds() * tuning.newShare()),
            "the same move added " + again + " s, a new one " + other + " s");
        helper.succeed();
    }

    private static float adds(ServerPlayer player, Optional<FlashMove> move) {
        float before = secondsLeft(player);
        Zone.flashLanded(player, move, 0.0F);
        return secondsLeft(player) - before;
    }

    private static boolean near(float seconds, float wanted) {
        return Math.abs(seconds - wanted) < 0.06F;
    }

    /** The Black Flash that opens the Zone gives a share of the full bar back. One that only lengthens it gives nothing, and neither does one while the Zone is switched off. */
    @GameTest(template = "empty")
    public static void aNewZoneGivesEnergyBackOnce(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, "sorcery_test_zone_refill");
        SorceryData data = SorceryPlayers.get(player);
        float back = SorceryConfig.ceTuning().capacity() * SorceryConfig.BALANCE.number(ProfileNumber.ZONE_ENTRY_SHARE);
        TestSwitch.ZONE.flip(player);
        data.setCursedEnergy(10.0F);
        Zone.flashLanded(player, Optional.empty(), 0.0F);
        float without = data.getCursedEnergy();
        TestSwitch.ZONE.flip(player);
        opens(helper, player, Optional.empty());
        float opened = data.getCursedEnergy();
        adds(player, Optional.of(FlashMove.FINAL_BLOW));
        float further = data.getCursedEnergy();
        leave(helper, player);
        helper.assertTrue(back > 0.0F && without == 10.0F && Math.abs(opened - 10.0F - back) < 0.01F && further == opened,
            "switched off " + without + ", opened " + opened + ", lengthened " + further + "; a new Zone gives " + back);
        helper.succeed();
    }

    /** Leaving battle mode ends it, and so does the switch of the test menu, which then lets none begin. */
    @GameTest(template = "empty")
    public static void leavingBattleModeAndTheSwitchEndIt(GameTestHelper helper) {
        ServerPlayer player = fighter(helper, "sorcery_test_zone_leaves");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        opens(helper, player, Optional.empty());
        letPass(player, 20);
        patch.toVanillaMode(false);
        letPass(player, 2);
        helper.assertTrue(FlashGauge.view(player).asleep(), "without battle mode the gauge does not sleep after it");
        helper.assertTrue(!Zone.isIn(player), "it goes on outside battle mode");

        patch.toEpicFightMode(false);
        opens(helper, player, Optional.empty());
        TestSwitch.ZONE.flip(player);
        boolean ended = !Zone.isIn(player);
        Zone.flashLanded(player, Optional.empty(), 0.0F);
        letPass(player, 1);
        boolean none = !Zone.isIn(player);
        TestSwitch.ZONE.flip(player);
        leave(helper, player);
        helper.assertTrue(ended && none, "switched off, the Zone " + (ended ? "began again" : "went on"));
        helper.succeed();
    }

    /**
     * The tester's Zone without end: it is there in battle mode without a Black Flash and below the step of it, neither time, blows nor many Black
     * Flashes end it, the gauge is ready again after each, and the others are told once. Battle mode left and entered brings it back, and switched off
     * it runs out as any other.
     */
    @GameTest(template = "empty")
    public static void theTestersZoneNeedsNothingAndDoesNotEnd(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayer player = fighter(helper, "sorcery_test_zone_endless");
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).setStyleStep(StyleStep.MASTERY);
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        long now = player.level().getGameTime();
        bothPass(player, 5);
        expects(wrong, !Zone.isIn(player) && SorceryPlayers.get(player).getFlow() == 0.0F, "there is one with the switch off");
        TestSwitch.ZONE_ENDLESS.flip(player);
        bothPass(player, 3);
        expects(wrong, Zone.isIn(player) && FlashGauge.isLockedBeforeThisBlow(player), "no Zone or no full gauge after three ticks");
        ZoneView told = Zone.shown(player);
        for (int flash = 1; flash <= 2 * tuning.maxFlashes(); flash++) {
            FlashGauge.spent(player, null);
            Zone.flashLanded(player, Optional.empty(), 0.5F);
            Zone.blowTaken(player);
            bothPass(player, 5);
            expects(wrong, !FlashGauge.isLockedBeforeThisBlow(player), "ready while the picture of Black Flash " + flash + " stands");
            bothPass(player, 10);
            expects(wrong, FlashGauge.isLockedBeforeThisBlow(player) && FlashGauge.staysLockedFor(player, 10_000), "not ready after Black Flash " + flash);
        }
        bothPass(player, 2 * Math.round(tuning.longSeconds() * FlashModel.TICKS));
        expects(wrong, Zone.isIn(player) && told.equals(Zone.shown(player)) && told.secondsLeft(now) == tuning.shortSeconds(), "told " + told + ", later " + Zone.shown(player));

        patch.toVanillaMode(false);
        bothPass(player, 2);
        expects(wrong, !Zone.isIn(player) && SorceryPlayers.get(player).getFlow() == 0.0F, "it goes on outside battle mode");
        patch.toEpicFightMode(false);
        bothPass(player, 3);
        expects(wrong, Zone.isIn(player) && FlashGauge.isLockedBeforeThisBlow(player), "it does not come back with battle mode");

        TestSwitch.ZONE_ENDLESS.flip(player);
        bothPass(player, 1);
        expects(wrong, Zone.isIn(player), "it breaks off when it is switched off");
        bothPass(player, Math.round(tuning.shortSeconds() * FlashModel.TICKS));
        expects(wrong, !Zone.isIn(player) && FlashGauge.view(player).asleep(), "switched off it does not run out");
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void expects(List<String> wrong, boolean isSo, String otherwise) {
        if (!isSo) {
            wrong.add(otherwise);
        }
    }

    /** The Zone and the gauge, as in a tick of the game. */
    private static void bothPass(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            FlashGauge.tick(player);
            Zone.tick(player);
        }
    }

    private static ServerPlayer fighter(GameTestHelper helper, String name) {
        return prepared(helper, CeGuardGameTests.testPlayer(helper, name));
    }

    /** He may have a Black Flash, and is in battle mode. */
    private static ServerPlayer prepared(GameTestHelper helper, ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.BLACK_FLASH);
        FlashGauge.forget(player);
        CeGuardGameTests.patchOf(helper, player).toEpicFightMode(false);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        CeGuardGameTests.patchOf(helper, player).toVanillaMode(false);
        FlashGauge.forget(player);
        SorceryPlayers.get(player).reset();
    }
}
