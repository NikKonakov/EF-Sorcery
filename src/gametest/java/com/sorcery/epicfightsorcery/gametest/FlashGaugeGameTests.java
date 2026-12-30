package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashTuning;
import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FlashShown;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.network.SorceryStatePayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The gauge of Black Flash in the game ({@code combat/flash/FlashGauge}): which blows and defences feed it, what lowers it, and
 * that a full one is locked. The sizes themselves are checked by {@code FlashModelTest} and {@code FlashStateTest}; here the
 * game decides who counts as an opponent and what counts as one blow.
 * <p>
 * All tests but the last call the rules with a stand-in player, whom the game never ticks and cannot hurt: a test says "the
 * blow is over" between two blows and lets the ticks pass itself. The last one has a real player: a punch of battle mode, a
 * husk's hit and the player tick reach the gauge through the mod's own listeners, and his game is told.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FlashGaugeGameTests {
    private FlashGaugeGameTests() {}

    private static final float CLOSE = 0.001F;

    /** A Sorcerer who has the step Black Flash, in battle mode, with an empty gauge. */
    private static ServerPlayer master(GameTestHelper helper, String name) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, name);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.BLACK_FLASH);
        SorcererSkills.settle(player);
        FlashGauge.forget(player);
        CeGuardGameTests.patchOf(helper, player).toEpicFightMode(false);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        CeGuardGameTests.patchOf(helper, player).toVanillaMode(false);
        FlashGauge.forget(player);
        FocusGain.forget(player);
        SorceryPlayers.get(player).reset();
        SorcererSkills.settle(player);
    }

    /** One ordinary attack of his own that took 3 health, as a new blow. @return how much the gauge grew */
    private static float blow(ServerPlayer player, LivingEntity target, String clip) {
        FlashGauge.blowIsOver(player);
        return FlashGauge.blowLanded(player, target, 3.0F, ItemStack.EMPTY, null, clip);
    }

    /** One blow of a special, as a new special when the test says so. */
    private static float special(ServerPlayer player, LivingEntity target, SpecialMove move, boolean newSpecial) {
        if (newSpecial) {
            FlashGauge.blowIsOver(player);
        }
        return FlashGauge.blowLanded(player, target, 3.0F, ItemStack.EMPTY, move, "special " + move.id());
    }

    private static void letPass(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            FlashGauge.tick(player);
        }
    }

    private static void expect(List<String> wrong, String what, float got, float expected) {
        if (Math.abs(got - expected) > CLOSE) {
            wrong.add(what + " gave " + got * 100.0F + "% and not " + expected * 100.0F + "%");
        }
    }

    /**
     * The first check of the design: as many different ordinary attacks as the gauge has pieces fill it. The full gauge is locked: neither a
     * blow he takes nor time lowers it, his game is told until when, and when the lock ends unused half is left.
     */
    @GameTest(template = "empty")
    public static void enoughDifferentBlowsFillItAndTheLockHoldsItFull(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery_flash_full");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float piece = tuning.pieceHit() / tuning.piecesToFull();
        int lockTicks = FlashModel.lockTicks(tuning);
        long now = player.level().getGameTime();
        List<String> wrong = new ArrayList<>();

        int enough = (int) Math.ceil(tuning.piecesToFull() / tuning.pieceHit());
        for (int number = 1; number < enough; number++) {
            expect(wrong, "blow " + number, blow(player, zombie, "clip " + number), piece);
        }
        if (FlashGauge.view(player).isLocked(now)) {
            wrong.add("the gauge is locked before it is full");
        }
        blow(player, zombie, "clip " + enough);
        expect(wrong, enough + " different blows together", data.getFlow(), 1.0F);
        FlashView view = FlashGauge.view(player);
        if (!view.isLocked(now) || view.lockedUntil() != now + lockTicks || view.lockTicks() != lockTicks) {
            wrong.add("his game is told " + view + " about a gauge that has just filled at tick " + now);
        }
        if (FlashGauge.shown(player) != FlashShown.ALWAYS) {
            wrong.add("the others see " + FlashGauge.shown(player) + " on the fists of a player whose gauge is locked");
        }

        expect(wrong, "a blow that takes half his hearts from a locked gauge", FlashGauge.blowTaken(player, 0.5F), 0.0F);
        expect(wrong, "one more blow into a locked gauge", blow(player, zombie, "clip " + (enough + 1)), 0.0F);
        letPass(player, lockTicks - 1);
        expect(wrong, "the gauge one tick before the lock ends", data.getFlow(), 1.0F);
        letPass(player, 1);
        expect(wrong, "the gauge after an unused lock", data.getFlow(), tuning.afterLock());
        if (FlashGauge.view(player).lockedUntil() != 0L) {
            wrong.add("his game is still told of a lock after it has ended");
        }

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * One swing through two enemies is one blow, the same blow again gives a third, a special gives two pieces once, and
     * the first special after an ordinary attack a third piece. A weapon, a blow that took no health, a cow that does not fight back, a
     * Human and a Sorcerer below Mastery fill nothing.
     */
    @GameTest(template = "empty")
    public static void whatCountsAsABlowForTheGauge(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery_flash_blow");
        SorceryData data = SorceryPlayers.get(player);
        Zombie first = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Husk second = helper.spawn(EntityType.HUSK, new BlockPos(2, 1, 2));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(0, 1, 2));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float piece = tuning.pieceHit() / tuning.piecesToFull();
        float specialPiece = tuning.pieceSpecial() / tuning.piecesToFull();
        float chainPiece = tuning.pieceChain() / tuning.piecesToFull();
        List<String> wrong = new ArrayList<>();

        // One swing meets two: the first fills, the other is the same blow.
        expect(wrong, "the first enemy of a swing", blow(player, first, "jab"), piece);
        expect(wrong, "the second enemy of the same swing", FlashGauge.blowLanded(player, second, 3.0F, ItemStack.EMPTY, null, "jab"), 0.0F);
        expect(wrong, "the same blow again", blow(player, first, "jab"), piece * tuning.repeatShare());
        expect(wrong, "a blow that took no health", FlashGauge.blowLanded(player, first, 0.0F, ItemStack.EMPTY, null, "cross"), 0.0F);
        FlashGauge.blowIsOver(player);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        expect(wrong, "a parry with a sword in his hand", FlashGauge.defended(player), 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        expect(wrong, "a blow with a sword", FlashGauge.blowLanded(player, first, 3.0F, new ItemStack(Items.IRON_SWORD), null, "cross"), 0.0F);
        expect(wrong, "a blow on a cow that does not fight back", blow(player, cow, "cross"), 0.0F);

        // A special right after the ordinary attacks above: its two pieces and the one for the series, once for all its blows.
        expect(wrong, "the first blow of a special out of a series", special(player, first, SpecialMove.RETURN_BLOW, true), specialPiece + chainPiece);
        expect(wrong, "the next blow of the same special", special(player, first, SpecialMove.RETURN_BLOW, false), 0.0F);
        expect(wrong, "a second special right behind the first", special(player, first, SpecialMove.FINAL_BLOW, true), specialPiece);

        // The chain is open for a time after an ordinary attack: once it has passed, a special gives its two pieces alone.
        expect(wrong, "a new ordinary attack", blow(player, first, "cross"), piece);
        letPass(player, Math.round(tuning.chainWindowSeconds() * FlashModel.TICKS) + 1);
        expect(wrong, "a special long after the last ordinary attack", special(player, first, SpecialMove.FLYING_KICK, true), specialPiece);

        float soFar = data.getFlow();
        data.setStyleStep(StyleStep.RHYTHM);
        expect(wrong, "a blow of a Sorcerer below Mastery", blow(player, first, "hook"), 0.0F);
        data.setStyleStep(StyleStep.BLACK_FLASH);
        data.reset();
        expect(wrong, "a Human's blow", blow(player, first, "hook"), 0.0F);
        if (soFar <= 0.0F) {
            wrong.add("nothing had filled the gauge before the checks of who fills nothing");
        }

        first.discard();
        second.discard();
        cow.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A parry and a blow he slipped feed the gauge by the same call that fills the Focus ({@code energy/focus/FocusGain}): of the blows
     * one dodge slips only the first counts, and a defence is never "the same again".
     */
    @GameTest(template = "empty")
    public static void aParryAndADodgedBlowFeedIt(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery_flash_parry");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float piece = tuning.pieceDefence() / tuning.piecesToFull();
        List<String> wrong = new ArrayList<>();

        FocusGain.parried(player, zombie);
        expect(wrong, "a parry", data.getFlow(), piece);
        FocusGain.parried(player, zombie);
        expect(wrong, "a second parry", data.getFlow(), 2.0F * piece);
        FocusGain.dodgeBegins(player);
        FocusGain.dodged(player, zombie);
        expect(wrong, "the first blow a dodge slips", data.getFlow(), 3.0F * piece);
        FocusGain.dodged(player, zombie);
        expect(wrong, "the second blow the same dodge slips", data.getFlow(), 3.0F * piece);
        FocusGain.blocked(player, zombie);
        expect(wrong, "a blow stopped by the guard", data.getFlow(), 3.0F * piece);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Timed after the touch or a little before it, an ordinary attack is worth the pieces of a timed hit; at a cow that does not fight back nothing. */
    @GameTest(template = "empty")
    public static void aTimedHitIsWorthMoreThanItsAttack(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery_flash_timed");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        Cow cow = helper.spawn(EntityType.COW, new BlockPos(0, 1, 2));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float whole = tuning.pieceTimedHit() / tuning.piecesToFull();
        long now = player.level().getGameTime();
        List<String> wrong = new ArrayList<>();

        blow(player, zombie, "jab");
        FlashGauge.timedHit(player, zombie, now);
        expect(wrong, "an attack and a tap after it", data.getFlow(), whole);
        FlashGauge.blowIsOver(player);
        FlashGauge.timedHit(player, zombie, now);
        expect(wrong, "a tap before its attack is counted", data.getFlow(), whole);
        FlashGauge.blowLanded(player, zombie, 3.0F, ItemStack.EMPTY, null, "cross");
        expect(wrong, "the attack after that tap", data.getFlow(), 2.0F * whole);
        FlashGauge.timedHit(player, cow, now);
        expect(wrong, "a tap at a cow that does not fight back", data.getFlow(), 2.0F * whole);

        zombie.discard();
        cow.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A blow that takes a third of his hearts takes six tenths of the gauge with the first values; after the idle time the
     * gauge drains; and whoever leaves battle mode has none left.
     */
    @GameTest(template = "empty")
    public static void aBlowTakenTimeAndLeavingBattleModeLowerIt(GameTestHelper helper) {
        ServerPlayer player = master(helper, "sorcery_flash_loss");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float piece = tuning.pieceHit() / tuning.piecesToFull();
        List<String> wrong = new ArrayList<>();

        for (int number = 1; number <= 9; number++) {
            blow(player, zombie, "clip " + number);
        }
        expect(wrong, "nine different blows", data.getFlow(), 9.0F * piece);
        float quarter = 0.25F;
        expect(wrong, "a blow that takes a quarter of his hearts", FlashGauge.blowTaken(player, quarter), quarter * tuning.lossPerHealthShare());
        float left = data.getFlow();

        int idle = Math.round(tuning.graceSeconds() * FlashModel.TICKS);
        letPass(player, idle);
        expect(wrong, "the gauge when the idle time is just over", data.getFlow(), left);
        letPass(player, FlashModel.TICKS);
        expect(wrong, "the gauge after one second of draining", data.getFlow(), Math.max(0.0F, left - 1.0F / tuning.drainSeconds()));

        blow(player, zombie, "one more");
        if (!(data.getFlow() > 0.0F)) {
            wrong.add("a new blow did not fill a drained gauge");
        }
        patch.toVanillaMode(false);
        letPass(player, 1);
        expect(wrong, "the gauge of a player who has left battle mode", data.getFlow(), 0.0F);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * With a real player and no call into the gauge: a punch the way battle mode makes one fills it, a husk's hit lowers it,
     * the player tick begins the lock of a full gauge, and the state his game is sent says so.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void aRealPunchAHitTakenAndTheTickReachTheGauge(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.BLACK_FLASH);
        FlashGauge.forget(player);
        Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(1, 1, 1));
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float piece = tuning.pieceHit() / tuning.piecesToFull();

        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
            patch.toEpicFightMode(false);

            RealEventGameTests.battleModePunch(helper, player, husk);
            helper.assertTrue(Math.abs(data.getFlow() - piece) < CLOSE, "a battle mode punch that landed left the gauge at " + data.getFlow());

            data.setFlow(0.9F);
            husk.doHurtTarget(player);
            helper.assertTrue(data.getFlow() < 0.9F, "a husk's hit left the gauge at " + data.getFlow());

            // Nothing in the test begins the lock or sends anything: the next player ticks have to.
            data.setFlow(1.0F);
            TestPlayers.forgetReceived(player);
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(patch.isEpicFightMode(), "he has left battle mode by himself, so the gauge is empty and the test sees nothing");
                boolean told = false;
                for (SorceryStatePayload payload : TestPlayers.received(player, SorceryStatePayload.class)) {
                    FlashView flash = payload.view().flash();
                    told |= payload.entityId() == player.getId() && flash.gauge() >= 1.0F && flash.lockedUntil() > player.level().getGameTime();
                }
                helper.assertTrue(told, "the player's game was not told that his full gauge is locked");
                husk.discard();
                helper.succeed();
            });
        });
    }
}
