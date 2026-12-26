package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.flash.FirstFlashTuning;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashHold;
import com.sorcery.epicfightsorcery.flash.FlashModel;
import com.sorcery.epicfightsorcery.flash.FlashStep;
import com.sorcery.epicfightsorcery.flash.FlashTries;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.technique.TimedHit;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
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
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The first Black Flash in the game ({@code flash/FlashStep}): which blow can be it, that it opens the step at once and says so later. The
 * chance itself is checked by {@code FirstFlashTest}; on this server only a certain one happens.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FirstFlashGameTests {
    private FirstFlashGameTests() {}

    private static final int LENGTH = 24;
    /** More than a Black Flash takes: whoever dies of it shows neither a stun nor a mark. */
    private static final double HEALTH = 200.0;

    private static void isTough(LivingEntity enemy) {
        enemy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        enemy.setHealth((float) HEALTH);
    }

    /** At Mastery a delivering special can be it. The step is open from that blow on, and the title waits until the Zone is over. */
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

        Mob plain = DropkickChaseGameTests.husk(helper, 1.0);
        isTough(plain);
        SpecialMoveGameTests.play(patch, SpecialMove.LIVER_BLOW, time -> { });
        boolean early = data.getStyleStep() != StyleStep.MASTERY || plain.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
        plain.discard();

        TestSwitch.FIRST_FLASH.flip(player);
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
        helper.assertTrue(!early, "a special at Mastery was a Black Flash without a chance");
        helper.assertTrue(opened && usedUp && zone && !saidInTheZone,
            "opened: " + opened + ", switch used up: " + usedUp + ", in the Zone: " + zone + ", title in the middle of it: " + saidInTheZone);
        helper.succeed();
    }

    /** A timed hit can be it too: the enemy staggers where he stands, and in that time nothing hurts either of them. */
    @GameTest(template = "empty")
    public static void itComesWithATimedHit(GameTestHelper helper) {
        if (!SorceryConfig.TIMED_HIT.tuning().enabled()) {
            helper.succeed();
            return;
        }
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
        float punch = SorceryConfig.BALANCE.plainPunch(data.getFightingStyle());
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
