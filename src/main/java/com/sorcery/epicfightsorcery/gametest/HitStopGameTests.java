package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import com.sorcery.epicfightsorcery.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSources;

/**
 * GameTests of the hit-stop's server half: which kind of hit it takes a real Epic Fight hit for,
 * how long it asks for, and that the fight itself stays as it was. They run inside the real
 * dedicated server of the "server-start" check. What a held picture looks like needs a game
 * window; that is the author's check.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HitStopGameTests {

    private HitStopGameTests() {
    }

    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        forget(player);
        return player;
    }

    private static void forget(ServerPlayer player) {
        player.setData(SorceryAttachments.LAST_HIT_STOP, Optional.empty());
    }

    private static HitStop.LastHitStop last(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_HIT_STOP).orElse(null);
    }

    /** The player is in this clip and it deals 4 damage to a fresh zombie. Returns the health it took. */
    private static float hit(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> clip) {
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        float before = zombie.getHealth();
        patch.playAnimationInstantly(clip);
        zombie.hurt(patch.getDamageSource(clip, InteractionHand.MAIN_HAND), 4.0F);
        float taken = before - zombie.getHealth();
        zombie.discard();
        return taken;
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 0.0005F;
    }

    /** A real hit of Epic Fight's battle mode, with the first and the last clip of the combo, plain and charged, in two styles. */
    @GameTest(template = "empty")
    public static void theHeavierHitIsHeldLonger(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_hit_stop");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        HitStopRules.Tuning tuning = SorceryConfig.hitStopTuning();

        for (FightingStyle style : List.of(FightingStyle.DIVERGENT, FightingStyle.BRACED)) {
            data.setFightingStyle(style);
            float strength = SorceryConfig.styleHitStopStrength(style);
            List<AnimationAccessor<? extends AttackAnimation>> combo =
                patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);

            data.setFocus(0.0F);
            forget(player);
            helper.assertTrue(hit(helper, patch, combo.get(0)) > 0.0F, "the test hit took no health from the zombie");
            HitStop.LastHitStop first = last(player);
            helper.assertTrue(first != null && first.kind() == HitKind.COMBO && !first.charged() && first.attackerHeld(),
                style + ": the first punch is " + first);
            helper.assertTrue(near(first.seconds(), HitStopRules.seconds(HitKind.COMBO, false, strength, tuning)),
                style + ": the first punch is held " + first.seconds() + " s");

            hit(helper, patch, combo.get(FightingStyleRules.finisherIndex(combo.size())));
            HitStop.LastHitStop finisher = last(player);
            helper.assertTrue(finisher.kind() == HitKind.LAST && finisher.seconds() > first.seconds(),
                style + ": the last punch is " + finisher);

            hit(helper, patch, combo.get(combo.size() - 2));
            helper.assertTrue(last(player).kind() == HitKind.SPRINT, style + ": the sprint attack is " + last(player));

            // A full Focus: the same first punch now sends a second impact and is heavier.
            data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
            data.setFocus(1.0F);
            hit(helper, patch, combo.get(0));
            helper.assertTrue(last(player).charged() && last(player).seconds() > first.seconds(),
                style + ": the charged punch is " + last(player));
            DivergentFist.forgetAfterDeath(player);
            OncePerSwing.swingOver(player);
        }
        data.reset();
        helper.succeed();
    }

    /** With hit-stop on and off the same hit takes the same health, and Epic Fight's clip is neither paused nor moved. */
    @GameTest(template = "empty")
    public static void theFightItselfIsTheSameWithAndWithoutHitStop(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_hit_stop_rules");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        data.awaken();
        AnimationAccessor<? extends AttackAnimation> punch =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0);

        boolean configured = SorceryConfig.HIT_STOP_ENABLED.get();
        try {
            SorceryConfig.HIT_STOP_ENABLED.set(true);
            // Epic Fight moves a clip by one tick when it is put on; the hit after it must not move it again.
            patch.playAnimationInstantly(punch);
            float clockBefore = patch.getServerAnimator().animationPlayer.getElapsedTime();
            float with = hit(helper, patch, punch);
            helper.assertTrue(last(player).seconds() > 0.0F, "a punch with hit-stop on is not held");
            helper.assertTrue(!patch.getServerAnimator().hardPaused && !patch.getServerAnimator().softPaused,
                "the hit-stop paused Epic Fight's own clip");
            helper.assertTrue(patch.getServerAnimator().animationPlayer.getElapsedTime() == clockBefore,
                "the hit-stop moved the clock of Epic Fight's clip");
            SorceryConfig.HIT_STOP_ENABLED.set(false);
            float without = hit(helper, patch, punch);
            helper.assertTrue(last(player).seconds() == 0.0F, "a punch with hit-stop off is held");
            helper.assertTrue(near(with, without), "the punch took " + with + " with hit-stop and " + without + " without");
        } finally {
            SorceryConfig.HIT_STOP_ENABLED.set(configured);
        }

        // Outside battle mode there is no Epic Fight pose to hold.
        forget(player);
        patch.toVanillaMode(false);
        try {
            hit(helper, patch, punch);
            helper.assertTrue(last(player) == null, "a hit outside battle mode is held: " + last(player));
        } finally {
            patch.toEpicFightMode(false);
        }
        data.reset();
        helper.succeed();
    }

    /** The second impact holds only its target; a mob's blow holds both; an arrow and thorns hold nobody. */
    @GameTest(template = "empty")
    public static void secondImpactsAndBlowsTakenAreHeldToo(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_hit_stop_other");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        data.awaken();
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        DivergentFist.Impact impact = DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        helper.assertTrue(impact.landed(), "the test's second impact did not land");
        helper.assertTrue(last(player) != null && last(player).kind() == HitKind.SECOND_IMPACT && !last(player).attackerHeld(),
            "the second impact is " + last(player));

        // An arrow shot earlier lands while the player is in a punch: it is the player's hit, but not the punch.
        AnimationAccessor<? extends AttackAnimation> punch =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0);
        Zombie shot = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        Arrow arrow = new Arrow(helper.getLevel(), player, new ItemStack(Items.ARROW), null);
        forget(player);
        patch.playAnimationInstantly(punch);
        float healthBefore = shot.getHealth();
        shot.hurt(EpicFightDamageSources.fromVanillaDamageSource(player.damageSources().arrow(arrow, player)), 4.0F);
        helper.assertTrue(shot.getHealth() < healthBefore, "the test arrow took no health");
        helper.assertTrue(last(player) == null, "an arrow is held like a punch: " + last(player));
        shot.discard();

        // The stand-in player cannot be hurt, so Epic Fight's "damage was taken" event is posted by hand.
        forget(player);
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.post(
            new TakeDamageEvent.Post(patch, player.damageSources().thorns(zombie), 2.0F));
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.post(
            new TakeDamageEvent.Post(patch, player.damageSources().mobAttack(zombie), 0.0F));
        helper.assertTrue(last(player) == null, "thorns or a blow without damage are held: " + last(player));
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.post(
            new TakeDamageEvent.Post(patch, player.damageSources().mobAttack(zombie), 2.0F));
        helper.assertTrue(last(player) != null && last(player).kind() == HitKind.TAKEN && last(player).attackerHeld(),
            "a zombie's blow is " + last(player));

        zombie.discard();
        data.reset();
        helper.succeed();
    }
}
