package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.ParryTimer;
import com.sorcery.epicfightsorcery.cemoves.ParryTimer.Verdict;
import com.sorcery.epicfightsorcery.cemoves.SorcererGuardSkill;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.ChaseState;
import com.sorcery.epicfightsorcery.special.SpecialCast;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.special.SpecialSlot;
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
 * GameTests of what a parry opens (the author's pick of Dec 24): cursed energy fills the Focus, and
 * a special may follow at once. {@code CeGuardGameTests} has the parry itself and raises the guard
 * for both classes.
 * <p>
 * What they cannot see: that the player's own client hears of the parry, the sparks, and whether the
 * special still finds the attacker staggering. A stand-in player has no client and stands still.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ParryFollowUpGameTests {

    private ParryFollowUpGameTests() {
    }

    /** Longer than every recoil, punch and special. */
    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;

    private static final float CLOSE = 0.001F;

    /** A stand-in Sorcerer with bare hands, CE Guard in the slot and nothing behind him, on the ground. */
    private static ServerPlayer sorcerer(GameTestHelper helper, String name, FightingStyle style, StyleStep step) {
        ServerPlayer player = CeGuardGameTests.testPlayer(helper, name);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setFightingStyle(style);
        data.setStyleStep(step);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setOnGround(true);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorcererGuardSkill.settle(player);
        SpecialSlot.settle(player);
        return player;
    }

    private static void leave(GameTestHelper helper, ServerPlayer player) {
        CeGuardGameTests.patchOf(helper, player).resetHolding();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setData(SorceryAttachments.CHASE, new ChaseState());
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
        SorcererGuardSkill.settle(player);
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
        int window = (int) Math.round(SorceryConfig.GUARD_PARRY_WINDOW_SECONDS.get() * 20.0);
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
        data.setStyleStep(step);
        data.setFocus(focus);
        data.setCursedEnergy(pool);
        parry(helper, player, hit);
        if (Math.abs(data.getFocus() - focusAfter) > CLOSE || Math.abs(data.getCursedEnergy() - poolAfter) > CLOSE) {
            wrong.add(what + ": Focus " + data.getFocus() + " and not " + focusAfter + ", pool " + data.getCursedEnergy() + " and not " + poolAfter);
        }
    }

    /**
     * As far as a charged special needs it, for the price of the Charge key: all of it at Lag, half
     * from Echo on. A higher Focus stays, a poor pool pays what it can, and a sword in the hand
     * changes nothing.
     */
    @GameTest(template = "empty")
    public static void aParryFillsTheFocusFromThePool(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_fills", FightingStyle.DIVERGENT, StyleStep.LAG);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource hit = player.damageSources().mobAttack(zombie);
        float price = SorceryConfig.ceTuning().ceCostOfFullFocus();
        List<String> wrong = new ArrayList<>();

        fills(helper, player, hit, wrong, "Lag, empty", StyleStep.LAG, 0.0F, 50.0F, 1.0F, 50.0F - price);
        for (StyleStep step : List.of(StyleStep.ECHO, StyleStep.RHYTHM, StyleStep.MASTERY)) {
            fills(helper, player, hit, wrong, step.id() + ", empty", step, 0.0F, 50.0F, 0.5F, 50.0F - price / 2.0F);
        }
        fills(helper, player, hit, wrong, "Mastery, 80%", StyleStep.MASTERY, 0.8F, 50.0F, 0.8F, 50.0F);
        fills(helper, player, hit, wrong, "a poor pool", StyleStep.LAG, 0.0F, price / 4.0F, 0.25F, 0.0F);
        fills(helper, player, hit, wrong, "an empty pool", StyleStep.LAG, 0.0F, 0.0F, 0.0F, 0.0F);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        fills(helper, player, hit, wrong, "with a sword", StyleStep.LAG, 0.0F, 50.0F, 1.0F, 50.0F - price);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * An archer's arrow counts as his hit. A mob out of a spawner is parried like any other and fills
     * nothing, and neither does a plain block or a parry with the switch in the config off.
     */
    @GameTest(template = "empty")
    public static void onlyAParryOfARealOpponentFillsTheFocus(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_opponent", FightingStyle.DIVERGENT, StyleStep.LAG);
        SorceryData data = SorceryPlayers.get(player);
        BlockPos place = new BlockPos(1, 1, 2);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, place);
        Zombie spawned = helper.spawn(EntityType.ZOMBIE, place);
        // The same call a monster spawner makes for the mob it creates.
        EventHooks.finalizeMobSpawn(spawned, helper.getLevel(), helper.getLevel().getCurrentDifficultyAt(helper.absolutePos(place)), MobSpawnType.SPAWNER, null);
        Arrow arrow = helper.spawn(EntityType.ARROW, new BlockPos(1, 2, 1));
        DamageSource blow = player.damageSources().mobAttack(zombie);
        float price = SorceryConfig.ceTuning().ceCostOfFullFocus();
        List<String> wrong = new ArrayList<>();

        fills(helper, player, player.damageSources().arrow(arrow, zombie), wrong, "an archer's arrow", StyleStep.LAG, 0.0F, 50.0F, 1.0F, 50.0F - price);
        fills(helper, player, player.damageSources().arrow(arrow, spawned), wrong, "an arrow of a spawner's mob", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
        fills(helper, player, player.damageSources().mobAttack(spawned), wrong, "a spawner's mob", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
        SorceryConfig.GUARD_PARRY_CHARGES_FOCUS.set(false);
        try {
            fills(helper, player, blow, wrong, "switched off", StyleStep.LAG, 0.0F, 50.0F, 0.0F, 50.0F);
        } finally {
            SorceryConfig.GUARD_PARRY_CHARGES_FOCUS.set(true);
        }
        block(helper, player, blow);
        if (data.getFocus() != 0.0F || data.getCursedEnergy() != 50.0F) {
            wrong.add("a plain block: Focus " + data.getFocus() + ", pool " + data.getCursedEnergy());
        }

        arrow.discard();
        spawned.discard();
        zombie.discard();
        leave(helper, player);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    // =====================================================================
    // The special
    // =====================================================================

    /**
     * 0.2 s after a parry the key gives the special of the style, at Lag and Echo too, and the guard
     * goes down for it. After a plain block it waits before Rhythm, as after a punch.
     */
    @GameTest(template = "empty")
    public static void aSpecialMayFollowAParryAtOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (StyleStep step : StyleStep.values()) {
                ServerPlayer player = sorcerer(helper, "sorcery_parry_special", style, step);
                ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
                Zombie first = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
                String name = style.id() + " at " + step.id();

                block(helper, player, player.damageSources().mobAttack(first));
                ticks(patch, 4);
                boolean busy = patch.getEntityState().inaction();
                boolean followed = press(patch);
                if (!busy || followed != step.isAtLeast(StyleStep.RHYTHM)) {
                    wrong.add(name + ", a plain block: busy " + busy + ", a special followed: " + followed);
                }
                ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
                first.discard();
                // Mahito's leap of a moment ago would keep the next one waiting.
                player.setData(SorceryAttachments.CHASE, new ChaseState());

                Zombie second = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
                parry(helper, player, player.damageSources().mobAttack(second));
                ticks(patch, 4);
                busy = patch.getEntityState().inaction();
                SpecialMove expected = SpecialMoves.moveNow(patch).orElse(null);
                if (!busy || !press(patch) || expected == null || !SpecialMoveGameTests.plays(patch, SorcerySpecials.of(expected))) {
                    wrong.add(name + ", a parry: busy " + busy + ", expected " + expected + ", did not begin");
                }
                if (patch.isHoldingAny()) {
                    wrong.add(name + ": the guard stays up during the special");
                }
                ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
                second.discard();
                leave(helper, player);
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** At Lag: a punch out of the parry closes the way again, and so does the end of the recoil. */
    @GameTest(template = "empty")
    public static void whatAParryOpensEndsWithItsRecoil(GameTestHelper helper) {
        ServerPlayer player = sorcerer(helper, "sorcery_parry_closes", FightingStyle.DIVERGENT, StyleStep.LAG);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        DamageSource blow = player.damageSources().mobAttack(zombie);

        parry(helper, player, blow);
        ticks(patch, 4);
        boolean afterParry = SpecialMoves.mayFollow(patch);
        patch.resetHolding();
        patch.playAnimationInstantly(SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0));
        // Epic Fight works out what the player may do once a tick, not when the clip begins.
        ticks(patch, 1);
        boolean afterPunch = SpecialMoves.mayFollow(patch) || press(patch);
        ticks(patch, MORE_TICKS_THAN_ANY_CLIP);

        parry(helper, player, blow);
        ticks(patch, MORE_TICKS_THAN_ANY_CLIP);
        block(helper, player, blow);
        ticks(patch, 1);
        boolean afterTheNextBlock = SpecialMoves.mayFollow(patch);

        zombie.discard();
        leave(helper, player);
        helper.assertTrue(afterParry && !afterPunch && !afterTheNextBlock, "a special may follow the parry: " + afterParry
            + ", the punch after it: " + afterPunch + ", the plain block after it: " + afterTheNextBlock);
        helper.succeed();
    }
}
