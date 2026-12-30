package com.sorcery.epicfightsorcery.gametest;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.flash.FirstFlashTuning;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.FlashStep;
import com.sorcery.epicfightsorcery.combat.flash.FlashStrike;
import com.sorcery.epicfightsorcery.combat.flash.FlashTries;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The first Black Flash in the game ({@code combat/flash/FlashStep}): which blow can be it, that it opens the step at once and says so later. The
 * chance itself is checked by {@code FirstFlashTest}; on this server only a certain one happens.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FirstFlashGameTests {

    /** What was measured stands in the log of the check, also when the test passes. */
    private static final Logger LOGGER = LogUtils.getLogger();

    private FirstFlashGameTests() {}

    private static final int LENGTH = 24;
    /** More than a Black Flash takes: whoever dies of it shows neither a stun nor a mark. */
    private static final double HEALTH = 200.0;

    private static void isTough(LivingEntity enemy) {
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        enemy.setHealth((float) HEALTH);
    }

    /** At Mastery a delivering special with Focus can be it, and none without. The step is open from that blow on, and the title waits until the Zone is over. */
    @GameTest(template = "empty")
    public static void itComesWithASpecialAndOpensTheStep(GameTestHelper helper) {
        SpecialMoveGameTests.runway(helper, Blocks.STONE, LENGTH, null);
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_first_flash", FightingStyle.STEP_IN);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        FlashGauge.forget(player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        patch.toEpicFightMode(false);

        TestSwitch.FIRST_FLASH.flip(player);
        Mob plain = DropkickChaseGameTests.husk(helper, 1.0);
        isTough(plain);
        SpecialMoveGameTests.play(patch, SpecialMove.LIVER_BLOW, time -> { });
        boolean early = data.getStyleStep() != StyleStep.MASTERY || plain.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        plain.discard();

        data.setFocus(1.0F);
        SpecialCooldowns.clear(player);
        player.setPos(SpecialMoveGameTests.RUNWAY);
        player.setYRot(0.0F);
        patch.setModelYRot(0.0F, false);
        Mob husk = DropkickChaseGameTests.husk(helper, 1.0);
        isTough(husk);
        SpecialMoveGameTests.play(patch, SpecialMove.LIVER_BLOW, time -> { });
        boolean opened = data.getStyleStep() == StyleStep.BLACK_FLASH && husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        boolean usedUp = !TestSwitch.FIRST_FLASH.isOn(player);
        boolean saidInTheZone = FlashStep.tick(player);
        // The picture, and then the whole Zone.
        for (int tick = 0; tick < 2 * FlashModel.TICKS && !Zone.isIn(player); tick++) {
            Zone.tick(player);
        }
        boolean zone = Zone.isIn(player);
        husk.discard();
        patch.toVanillaMode(false);
        DivergentFist.forgetAfterDeath(player);
        SpecialCooldowns.clear(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        player.removeData(SorceryAttachments.FLASH_STEP_NOTICE);
        FlashGauge.forget(player);
        data.reset();
        SpecialMoveGameTests.runway(helper, Blocks.AIR, LENGTH, null);
        helper.assertTrue(!early, "a special without Focus was the first Black Flash");
        helper.assertTrue(opened && usedUp && zone && !saidInTheZone,
            "opened: " + opened + ", switch used up: " + usedUp + ", in the Zone: " + zone + ", title in the middle of it: " + saidInTheZone);
        helper.succeed();
    }

    /** A timed hit can be it too: the enemy staggers where he stands, and in that time nothing hurts either of them. */
    @GameTest(template = "empty")
    public static void itComesWithATimedHit(GameTestHelper helper) {
        helper.assertTrue(SorceryConfig.TIMED_HIT.tuning().enabled(), "the timed hit is off in the settings of this run");
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-first-flash-fist");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.MASTERY);
        data.setFocus(1.0F);
        FlashGauge.forget(player);
        TestPlayers.letTheEnergyKeyGo(player);
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        isTough(husk);
        long now = player.level().getGameTime();

        TestSwitch.FIRST_FLASH.flip(player);
        TimedHit.touched(player, husk, 1.0F, true, false);
        boolean timed = TimedHit.tapped(player, now + 1);
        float lost = (float) HEALTH - husk.getHealth();
        float punch = SorceryConfig.BALANCE.plainPunch(data.getFightingStyle(), data.getStyleStep());
        boolean held = FlashHold.isHeld(player) && FlashHold.isHeld(husk) && !husk.hurt(husk.damageSources().generic(), 5.0F);
        StyleStep step = data.getStyleStep();
        boolean marked = husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        boolean notYet = !FlashStep.tick(player);
        // As if the Zone were over.
        Zone.clear(player);
        player.setData(SorceryAttachments.FLASH_STEP_NOTICE, now);
        boolean said = FlashStep.tick(player) && !FlashStep.tick(player);

        husk.discard();
        player.setData(SorceryAttachments.FLASH_HOLD, FlashHold.NONE);
        FlashGauge.forget(player);
        data.reset();
        helper.assertTrue(timed && step == StyleStep.BLACK_FLASH && marked, "timed: " + timed + ", step " + step + ", marked: " + marked);
        helper.assertTrue(lost > 3.0F * punch, "it took " + lost + ", and a plain punch takes " + punch);
        helper.assertTrue(held, "the picture stands, and something else hurt the enemy");
        helper.assertTrue(notYet && said, "waited for the end of the Zone: " + notYet + ", said once: " + said);
        helper.succeed();
    }

    /** With a full gauge the last hit of a series is one when its energy is timed, in every style. No other hit is, and none without the timing. */
    @GameTest(template = "empty")
    public static void theLastHitOfASeriesIsOneWhenItIsTimed(GameTestHelper helper) {
        helper.assertTrue(SorceryConfig.TIMED_HIT.tuning().enabled(), "the timed hit is off in the settings of this run");
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            List<AnimationAccessor<ComboAttackAnimation>> series = SorceryStyleHits.of(style).combo();
            String last = seriesHit(helper, style, series.getLast(), true, false);
            String untimed = seriesHit(helper, style, series.getLast(), false, false);
            String before = seriesHit(helper, style, series.getFirst(), true, false);
            String switchedOff = seriesHit(helper, style, series.getLast(), true, true);
            if (!last.equals(FLASHED) || !untimed.equals(NONE) || !before.equals(NONE) || !switchedOff.equals(NONE)) {
                wrong.add(style + ": the last hit timed: " + last + ", not timed: " + untimed + ", the first hit timed: " + before + ", switched off: " + switchedOff);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The energy of the timed hit and that of the Black Flash are one strong blow: he is hurt by the fist and once after it. */
    @GameTest(template = "empty")
    public static void theEnergyOfATimedBlackFlashHurtsOnce(GameTestHelper helper) {
        helper.assertTrue(SorceryConfig.TIMED_HIT.tuning().enabled(), "the timed hit is off in the settings of this run");
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (boolean flashes : new boolean[] {true, false}) {
                Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
                isTough(husk);
                List<AnimationAccessor<ComboAttackAnimation>> series = SorceryStyleHits.of(style).combo();
                FlashBlowsGameTests.Hurts hurts = FlashBlowsGameTests.Hurts.of(husk,
                    all -> seriesHit(helper, style, flashes ? series.getLast() : series.getFirst(), true, false, husk));
                float lost = (float) HEALTH - husk.getHealth();
                float flash = FlashStrike.extraDamage(SorceryConfig.BALANCE.plainPunch(style, StyleStep.BLACK_FLASH), FlashMove.Type.EXTENDER, SorceryConfig.FLASH.strikeTuning());
                if (hurts.energies() != 1 || flashes != lost > 0.9F * flash) {
                    wrong.add(style + (flashes ? ", a Black Flash" : ", a timed hit") + ": hurt " + hurts.energies() + " times, lost " + lost + ", the Black Flash adds " + flash);
                }
                husk.discard();
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The fist touches before the arm is stretched. The picture of a Black Flash at the end of a series, with all that is drawn of it, begins
     * when the arm is there: until then the clip goes on, there it stands, and the two are held for so much longer.
     */
    @GameTest(template = "empty")
    public static void theFlashAtTheEndOfASeriesWaitsForTheArm(GameTestHelper helper) {
        helper.assertTrue(SorceryConfig.TIMED_HIT.tuning().enabled(), "the timed hit is off in the settings of this run");
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(style).combo().getLast();
            Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
            isTough(husk);
            ServerPlayer player = fullAndReady(helper, style);
            ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
            AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < 40 && playing.getElapsedTime() < hit.get().phases[0].preDelay; tick++) {
                patch.preTick();
            }
            float touched = playing.getElapsedTime();
            OncePerSwing.swingOver(player);
            TimedHit.touched(player, husk, 1.0F, true, false);
            boolean tapped = TimedHit.tapped(player, player.level().getGameTime() + 1);
            float arm = Math.round(StruckPicture.of(hit.get(), 0, patch.getArmature()) * 1000.0F) / 1000.0F;
            HitStopPayload.From drawn = player.getData(SorceryAttachments.LAST_HIT_STOP).map(HitStop.LastHitStop::from).orElse(HitStopPayload.From.AT_ONCE);
            float held = player.getData(SorceryAttachments.FLASH_HOLD).seconds();
            for (int tick = 0; tick < 8; tick++) {
                patch.preTick();
            }
            float stands = playing.getElapsedTime();
            LOGGER.info("The last hit of {}: the fist touches at {} s, the arm is there at {} s, the two are held for {} s", style.id(), touched, arm, held);
            boolean inTime = drawn.clip() == hit.get().getId() && drawn.seconds() == arm && stands == Math.max(touched, arm);
            float longer = held - BlackFlash.freezeSeconds();
            if (!tapped || !inTime || touched < arm != longer > 0.0F || longer > 4 * StruckPicture.LATEST) {
                wrong.add(style.id() + ": tapped " + tapped + ", touched at " + touched + ", the arm at " + arm + ", drawn from " + drawn + ", the clip stands at " + stands
                    + ", held " + held);
            }
            husk.discard();
            forget(player, patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Whoever the last hit of a series kills is still there when the picture goes on, and the game takes him away a second after that. */
    @GameTest(template = "empty")
    public static void whoeverTheEndOfASeriesKillsStaysInThePicture(GameTestHelper helper) {
        helper.assertTrue(SorceryConfig.TIMED_HIT.tuning().enabled(), "the timed hit is off in the settings of this run");
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        husk.setHealth(1.0F);
        seriesHit(helper, FightingStyle.DIVERGENT, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getLast(), true, false, husk);
        helper.assertTrue(husk.isDeadOrDying() && FlashHold.isHeld(husk), "dead: " + husk.isDeadOrDying() + ", held by the picture: " + FlashHold.isHeld(husk));
        int picture = Math.round(husk.getData(SorceryAttachments.FLASH_HOLD).seconds() * FlashModel.TICKS);
        helper.runAfterDelay(picture, () -> helper.assertTrue(!husk.isRemoved(), "his body was gone before the picture went on"));
        helper.runAfterDelay(picture + TAKEN_AWAY, () -> {
            helper.assertTrue(husk.isRemoved(), "his body is never taken away");
            helper.succeed();
        });
    }

    /** Ticks: the second after which the game takes a body away, and a few more. */
    private static final int TAKEN_AWAY = 26;
    private static final String FLASHED = "a Black Flash";
    private static final String NONE = "none";

    private static String seriesHit(GameTestHelper helper, FightingStyle style, AnimationAccessor<ComboAttackAnimation> hit, boolean timed, boolean switchedOff) {
        Mob husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        isTough(husk);
        String result = seriesHit(helper, style, hit, timed, switchedOff, husk);
        husk.discard();
        return result;
    }

    private static String seriesHit(GameTestHelper helper, FightingStyle style, AnimationAccessor<ComboAttackAnimation> hit, boolean timed, boolean switchedOff,
            Mob husk) {
        ServerPlayer player = fullAndReady(helper, style);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        if (switchedOff) {
            TestSwitch.SERIES_FLASH.flip(player);
        }
        patch.playAnimationInstantly(hit);
        OncePerSwing.swingOver(player);
        TimedHit.touched(player, husk, 1.0F, true, false);
        boolean tapped = timed && TimedHit.tapped(player, player.level().getGameTime() + 1);
        boolean spent = data.getFlow() == 0.0F;
        boolean marked = husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        // Only so long as its picture can stand.
        for (int tick = 0; tick < 2 * FlashModel.TICKS && !Zone.isIn(player); tick++) {
            Zone.tick(player);
        }
        boolean coming = Zone.isIn(player);

        if (switchedOff) {
            TestSwitch.SERIES_FLASH.flip(player);
        }
        forget(player, patch);
        return tapped != timed ? "the tap was not in time" : spent && marked && coming ? FLASHED : !spent && !marked && !coming ? NONE
            : "gauge spent " + spent + ", marked " + marked + ", Zone " + coming;
    }

    /** In battle mode, at the step Black Flash, with Focus and a full gauge. */
    private static ServerPlayer fullAndReady(GameTestHelper helper, FightingStyle style) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_series_flash", style);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.BLACK_FLASH);
        data.setFocus(1.0F);
        FlashGauge.forget(player);
        TestPlayers.letTheEnergyKeyGo(player);
        SpecialMoveGameTests.patchOf(helper, player).toEpicFightMode(false);
        data.setFlow(1.0F);
        FlashGauge.tick(player);
        FlashGauge.tick(player);
        return player;
    }

    private static void forget(ServerPlayer player, ServerPlayerPatch patch) {
        player.setData(SorceryAttachments.FLASH_HOLD, FlashHold.NONE);
        Zone.clear(player);
        TimedHit.letTheWindowPass(player);
        DivergentFist.forgetAfterDeath(player);
        FlashGauge.forget(player);
        patch.toVanillaMode(false);
        SorceryPlayers.get(player).reset();
    }

    /** A blow counts as a try only on a real enemy and after enough fighting. The last try is certain, and what counts is kept with his progress. */
    @GameTest(template = "empty")
    public static void aTryNeedsARealEnemyAndTime(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-first-flash-tries");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.MASTERY);
        FirstFlashTuning tuning = SorceryConfig.FLASH.stepTuning();
        int gap = Math.round(tuning.gapSeconds() * FlashModel.TICKS);

        FlashStep.comesWithTheFist(player, false);
        int unreal = data.getFlashTries().counted();
        FlashStep.comesWithTheFist(player, true);
        FlashStep.comesWithTheFist(player, true);
        int first = data.getFlashTries().counted();
        data.addStyleCombatTicks(StyleStep.MASTERY, gap);
        FlashStep.comesWithTheFist(player, true);
        int second = data.getFlashTries().counted();
        data.setFlashTries(new FlashTries(tuning.certainAt() - 1, 1.0F, "", 0));
        boolean certain = FlashStep.comesWithTheFist(player, true);
        data.setStyleStep(StyleStep.BLACK_FLASH);
        boolean afterwards = FlashStep.comesWithTheFist(player, true);
        data.reset();
        helper.assertTrue(unreal == 0 && first == 1 && second == 2, "tries on a dummy " + unreal + ", at once " + first + ", after the time " + second);
        helper.assertTrue(certain && !afterwards, "the last try was certain: " + certain + ", with the step open there was one more: " + afterwards);
        helper.succeed();
    }
}
