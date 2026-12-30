package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.monster.Silverfish;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of what a parry opens: cursed energy fills the Focus, and
 * the special key is the counter of the style. {@code CeGuardGameTests} has the parry itself and raises the guard
 * for both classes.
 * <p>
 * What they cannot see: that the player's own client hears of the parry, the sparks, and whether the
 * counter still finds the attacker staggering. A stand-in player has no client and stands still.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ParryFollowUpGameTests {

    private ParryFollowUpGameTests() {
    }

    /** Longer than every recoil, punch and special; Final Blow charges for two seconds. */
    private static final int MORE_TICKS_THAN_ANY_CLIP = SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE;

    private static final float CLOSE = 0.001F;

    /** A stand-in Sorcerer with bare hands, CE Guard in the slot and nothing behind him, on the ground. */
    private static ServerPlayer sorcerer(GameTestHelper helper, String name, FightingStyle style, StyleStep step) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, name);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setFightingStyle(style);
        data.setStyleStep(step);
        player.setOnGround(true);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.DEFENSE_STATE, new DefenseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorcererSkills.settle(player);
        SpecialSlot.settle(player);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        CeGuardGameTests.patchOf(helper, player).resetHolding();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.DEFENSE_STATE, new DefenseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        SorcererSkills.settle(player);
        SpecialSlot.settle(player);
    }

    /** Raises the guard, as if for the first time, and lets this hit come on the same tick. */
    private static void parry(GameTestHelper helper, ServerPlayer player, DamageSource hit) {
        // The world's clock stands still in a test, so the pause after an earlier press would never end.
        player.setData(SorceryAttachments.PARRY_TIMER, new ParryTimer());
        CeGuardGameTests.raiseGuard(helper, player);
        CeGuardGameTests.patchOf(helper, player).tryHurt(hit, 3.0F);
        helper.assertTrue(CeGuardGameTests.lastVerdict(player) == Verdict.PARRIED, "judged " + CeGuardGameTests.lastVerdict(player));
    }

    /** The same hit a moment after the window: an ordinary block, whose recoil plays. */
    private static void block(GameTestHelper helper, ServerPlayer player, DamageSource hit) {
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        patch.setStamina(patch.getMaxStamina());
        CeGuardGameTests.raiseGuard(helper, player);
        int window = (int) Math.round(SorceryConfig.GUARD.parryWindowSeconds.get() * 20.0);
        player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - window, 0, true);
        CeGuardGameTests.patchOf(helper, player).tryHurt(hit, 3.0F);
        helper.assertTrue(CeGuardGameTests.lastVerdict(player) == Verdict.RAISED_TOO_EARLY, "judged " + CeGuardGameTests.lastVerdict(player));
    }

    private static void ticks(ServerPlayerPatch patch, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
    }

    /** The special key, by the way Epic Fight's own request takes on the server. */
    private static boolean press(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.WEAPON_INNATE).requestCasting(patch, new CompoundTag());
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /** A parry with this Focus and pool; says what is wrong with what is there afterwards, or nothing. */
    private static void fills(GameTestHelper helper, ServerPlayer player, DamageSource hit, List<String> wrong, String what,
                              StyleStep step, float focus, float pool, float focusAfter, float poolAfter) {
        SorceryData data = SorceryPlayers.get(player);
        SpecialFxPayload sentBefore = SpecialFx.lastSent();
        data.setStyleStep(step);
        data.setFocus(focus);
        data.setCursedEnergy(pool);
        parry(helper, player, hit);
        if (Math.abs(data.getFocus() - focusAfter) > CLOSE || Math.abs(data.getCursedEnergy() - poolAfter) > CLOSE) {
            wrong.add(what + ": Focus " + data.getFocus() + " and not " + focusAfter + ", pool " + data.getCursedEnergy() + " and not " + poolAfter);
        }
        // Clients are told how much it was, and of no Focus when it was nothing: then the last they hear of is the parry itself.
        SpecialFxPayload sent = SpecialFx.lastSent();
        boolean told = sent != sentBefore && sent.moment() == FxMoment.FOCUS_FILLED;
        if (told != focusAfter > focus || told && (sent.playerId() != player.getId()
                || Math.abs(sent.strength() - (focusAfter - focus)) > CLOSE)) {
            wrong.add(what + ": the clients were told " + sent);
        }
    }

    /**
     * A parry gives its piece of the bar and takes no cursed energy: a quarter of the piece for somebody who only
     * defends, double after a blow of his own. The step, the pool and a sword in the hand change nothing.
     */
    @GameTest(template = "empty")
    public static void aParryFillsTheFocusByItsPiece(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_fills", FightingStyle.DIVERGENT, StyleStep.LAG);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource hit = player.damageSources().mobAttack(zombie);
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        float cells = gains.parry() * gains.defenceOnly();
        List<String> wrong = new ArrayList<>();

        for (StyleStep step : StyleStep.values()) {
            SorceryPlayers.get(player).setStyleStep(step);
            fills(helper, player, hit, wrong, step.id() + ", empty", step, 0.0F, 50.0F, TestPlayers.cells(player, cells), 50.0F);
        }
        float alone = cells / 2.0F; // Of the two cells at Lag.
        fills(helper, player, hit, wrong, "Mastery, 80%", StyleStep.MASTERY, 0.8F, 50.0F, 0.8F + cells / 6.0F, 50.0F);
        fills(helper, player, hit, wrong, "nearly full", StyleStep.LAG, 0.99F, 50.0F, 1.0F, 50.0F);
        fills(helper, player, hit, wrong, "an empty pool", StyleStep.LAG, 0.0F, 0.0F, alone, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        fills(helper, player, hit, wrong, "with a sword", StyleStep.LAG, 0.0F, 50.0F, alone, 50.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);

        // He has struck a moment ago: attack and defence in turn count double.
        if (!(FocusGain.blowLanded(player, zombie, 3.0F, ItemStack.EMPTY) > 0.0F)) {
            wrong.add("a blow that took health from a zombie filled nothing");
        }
        fills(helper, player, hit, wrong, "after a blow of his own", StyleStep.LAG, 0.0F, 50.0F, gains.parry() * gains.mixed() / 2.0F, 50.0F);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * An archer's arrow counts as his hit, and a mob out of a spawner counts too while the setting for it is on.
     * A parry with the switch in the config off fills nothing, and a plain block gives the small piece of a block.
     */
    @GameTest(template = "empty")
    public static void whoseBlowAParryCountsFor(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_opponent", FightingStyle.DIVERGENT, StyleStep.LAG);
        SorceryData data = SorceryPlayers.get(player);
        BlockPos place = new BlockPos(1, 1, 2);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, place);
        // No zombie: one from a spawner may come as its Cursed twin instead.
        Silverfish spawned = helper.spawn(EntityType.SILVERFISH, place);
        // The same call a monster spawner makes for the mob it creates.
        EventHooks.finalizeMobSpawn(spawned, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(place)), MobSpawnType.SPAWNER, null);
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));
        DamageSource blow = player.damageSources().mobAttack(zombie);
        FocusGainRules.Tuning gains = SorceryConfig.ENERGY.focusGainTuning();
        float alone = gains.parry() * gains.defenceOnly() / 2.0F; // Of the two cells at Lag.
        List<String> wrong = new ArrayList<>();

        // The arrow's own owner counts: Epic Fight makes its own damage source for an arrow and does not hear the second argument.
        arrow.setOwner(zombie);
        fills(helper, player, player.damageSources().arrow(arrow, zombie), wrong, "an archer's arrow", StyleStep.LAG, 0.0F, 50.0F, alone, 50.0F);
        fills(helper, player, player.damageSources().mobAttack(spawned), wrong, "a spawner's mob", StyleStep.LAG, 0.0F, 50.0F, alone, 50.0F);
        boolean spawnersBefore = SorceryConfig.ENERGY.focusGainSpawnerMobs.get();
        SorceryConfig.ENERGY.focusGainSpawnerMobs.set(false);
        try {
            arrow.setOwner(spawned);
            fills(helper, player, player.damageSources().arrow(arrow, spawned), wrong, "an arrow of a spawner's mob, setting off", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
            fills(helper, player, player.damageSources().mobAttack(spawned), wrong, "a spawner's mob, setting off", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
        } finally {
            SorceryConfig.ENERGY.focusGainSpawnerMobs.set(spawnersBefore);
        }
        boolean switchBefore = SorceryConfig.GUARD.parryChargesFocus.get();
        SorceryConfig.GUARD.parryChargesFocus.set(false);
        try {
            fills(helper, player, blow, wrong, "switched off", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
        } finally {
            SorceryConfig.GUARD.parryChargesFocus.set(switchBefore);
        }
        block(helper, player, blow);
        float forABlock = TestPlayers.cells(player, gains.block() * gains.defenceOnly());
        if (Math.abs(data.getFocus() - forABlock) > CLOSE || data.getCursedEnergy() != 50.0F) {
            wrong.add("a plain block: Focus " + data.getFocus() + " and not " + forABlock + ", pool " + data.getCursedEnergy());
        }

        arrow.discard();
        spawned.discard();
        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The pause before the Focus leaks begins anew with a parry. */
    @GameTest(template = "empty")
    public static void aParryStartsTheHoldOfTheFocusAgain(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_hold", FightingStyle.DIVERGENT, StyleStep.MASTERY);
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        long now = player.level().getGameTime();
        int hold = (int) Math.round(SorceryConfig.ENERGY.focusHoldSeconds.get() * 20.0);

        // Charged so long ago that a second more would leak: seen from the end of the hold, the last charge is "now - hold".
        data.setFocus(0.8F);
        FocusCharge.leakAfterHold(player, 20, now - hold);
        float before = FocusCharge.holdSecondsLeft(player);
        parry(helper, player, player.damageSources().mobAttack(zombie));
        float after = FocusCharge.holdSecondsLeft(player);
        float focus = data.getFocus();

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(before == 0.0F && after == hold / 20.0F && focus > 0.8F,
            "seconds of hold before the parry: " + before + ", after it: " + after + ", Focus " + focus);
        helper.succeed();
    }

    // =====================================================================
    // The special key
    // =====================================================================

    /**
     * At every step, Lag and Echo too, the special key after a parry is the counter of the style, and the guard goes down for it. After a plain
     * block it gives no special as long as the guard is up. Once that is let go, a special waits for the end of the recoil before Rhythm, as after a punch.
     */
    @GameTest(template = "empty")
    public static void theSpecialKeyAfterAParryIsTheCounterAtEveryStep(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (StyleStep step : StyleStep.values()) {
                ServerPlayer player = sorcerer(helper, "sorcery_parry_special", style, step);
                ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
                Zombie first = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
                String name = style.id() + " at " + step.id();

                block(helper, player, player.damageSources().mobAttack(first));
                ticks(patch, 4);
                // The world's clock stands still in a test: the time for a Zone is over.
                StyleDefense.close(player);
                boolean busy = patch.getEntityState().inaction();
                press(patch);
                boolean stays = patch.isHoldingAny() && !SpecialMoves.isUnderWay(player);
                patch.resetHolding();
                boolean followed = press(patch);
                if (!busy || !stays || followed != step.isAtLeast(StyleStep.RHYTHM)) {
                    wrong.add(name + ", a plain block: busy " + busy + ", nothing with the guard up " + stays + ", a special followed: " + followed);
                }
                ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
                first.discard();
                // The special of a moment ago would keep the next one waiting.
                player.setData(SorceryAttachments.CHASE, new ChaseState());
                SpecialCooldowns.clear(player);

                Zombie second = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
                parry(helper, player, player.damageSources().mobAttack(second));
                press(patch);
                boolean counters = false;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !counters; tick++) {
                    ticks(patch, 1);
                    counters = SpecialMoveGameTests.plays(patch, SorceryDefense.of(style).answer());
                }
                if (!counters || patch.isHoldingAny() || SpecialMoves.isUnderWay(player)) {
                    wrong.add(name + ", a parry: the counter comes " + counters + ", guard up " + patch.isHoldingAny());
                }
                ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
                second.discard();
                leave(helper, player);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The key is the counter until its time is over or he dodges. Then it gives the special again. The pool is empty, so this is also the parry that filled nothing. */
    @GameTest(template = "empty")
    public static void theCounterLeavesTheSpecialKeyAgain(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_closes", FightingStyle.DIVERGENT, StyleStep.ECHO);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        SorceryPlayers.get(player).setCursedEnergy(0.0F);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource blow = player.damageSources().mobAttack(zombie);
        List<String> wrong = new ArrayList<>();

        parry(helper, player, blow);
        patch.resetHolding();
        expect(wrong, "out of the parry", true, StyleDefense.takesTheSpecialKey(patch));
        patch.playAnimationInstantly(SorceryDefense.of(FightingStyle.DIVERGENT).step(DefenseMove.LEFT));
        expect(wrong, "in the dodge", false, StyleDefense.takesTheSpecialKey(patch));
        ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
        // The world's clock stands still in a test: the time for the special to that side is over.
        StyleDefense.dodgeIsAnswered(player);

        parry(helper, player, blow);
        patch.resetHolding();
        ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
        // The world's clock stands still in a test, so the parry is made older instead.
        int open = StyleDefense.counterTicksLeft(player);
        player.getData(SorceryAttachments.DEFENSE_STATE).open(player.level().getGameTime() - open, open, DefenseState.Opening.PARRY);
        expect(wrong, "when its time is over", false, StyleDefense.takesTheSpecialKey(patch));
        SpecialMove expected = SpecialPress.moveNow(patch).orElse(null);
        if (open != Math.round(SorceryConfig.STYLE.answerSeconds.get() * 20.0) || expected == null || !press(patch) || !SpecialMoveGameTests.begins(patch, expected)) {
            wrong.add("open for " + open + " ticks, then the key gives " + expected + ", under way " + SpecialMoves.isUnderWay(player));
        }
        ticks(patch, MORE_TICKS_THAN_ANY_CLIP);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void expect(List<String> wrong, String when, boolean expected, boolean seen) {
        if (seen != expected) {
            wrong.add("the special key is the counter " + when + ": " + seen);
        }
    }
}
