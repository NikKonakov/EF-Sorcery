package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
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
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.api.model.Armature;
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
        ServerPlayer player = TestPlayers.standIn(helper, name);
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
        HitStopRules.Tuning tuning = SorceryConfig.HIT_STOP.hitStopTuning();

        for (FightingStyle style : List.of(FightingStyle.DIVERGENT, FightingStyle.BRACED)) {
            data.setFightingStyle(style);
            float strength = SorceryConfig.seriesHitStopStrength(style, HitKind.COMBO);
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

        boolean configured = SorceryConfig.HIT_STOP.enabled.get();
        try {
            SorceryConfig.HIT_STOP.enabled.set(true);
            // Epic Fight moves a clip by one tick when it is put on; the hit after it must not move it again.
            patch.playAnimationInstantly(punch);
            float clockBefore = patch.getServerAnimator().animationPlayer.getElapsedTime();
            float with = hit(helper, patch, punch);
            helper.assertTrue(last(player).seconds() > 0.0F, "a punch with hit-stop on is not held");
            helper.assertTrue(!patch.getServerAnimator().hardPaused && !patch.getServerAnimator().softPaused,
                "the hit-stop paused Epic Fight's own clip");
            helper.assertTrue(patch.getServerAnimator().animationPlayer.getElapsedTime() == clockBefore,
                "the hit-stop moved the clock of Epic Fight's clip");
            SorceryConfig.HIT_STOP.enabled.set(false);
            float without = hit(helper, patch, punch);
            helper.assertTrue(last(player).seconds() == 0.0F, "a punch with hit-stop off is held");
            helper.assertTrue(near(with, without), "the punch took " + with + " with hit-stop and " + without + " without");
        } finally {
            SorceryConfig.HIT_STOP.enabled.set(configured);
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
        helper.assertTrue(last(player) != null && last(player).kind() == HitKind.TAKEN && last(player).attackerHeld() && last(player).from().isAtOnce(),
            "a zombie's blow is " + last(player));

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /**
     * The box at the fist touches before the arm is stretched. So the hold waits for the struck picture of each blow, in all four
     * styles: not before the touch, and a tenth of a second after it at most.
     */
    @GameTest(template = "empty")
    public static void theHoldWaitsUntilTheBlowHasArrived(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_hit_stop_picture");
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        Armature body = patch.getArmature();
        List<String> wrong = new ArrayList<>();

        List<AssetAccessor<? extends StaticAnimation>> clips = new ArrayList<>(List.of(SorcerySpecials.COUNTER_ANSWER, SorcerySpecials.SLIDE_KICK,
            SorcerySpecials.GROUND_WAVE, SorcerySpecials.BRACE_ANSWER_STRIKE, SorcerySpecials.DROPKICK_CHASE, SorcerySpecials.CHASE_RUN, SorcerySpecials.CHASE_RUN_OVER,
            SorcerySpecials.CHASE_RUSH, SorcerySpecials.CHASE_STORM_HOP, SorcerySpecials.TWO_HAND_PUSH_NEAR, SorcerySpecials.ELBOW_DROP_SHORT,
            SorcerySpecials.ELBOW_DROP_TURNED, SorcerySpecials.ELBOW_STOMP, SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH, SorcerySpecials.ZONE_BLOW, SorcerySpecials.ZONE_SHADOW_BLOW,
            SorcerySpecials.ZONE_ROLLER_BLOW, SorcerySpecials.ZONE_BREACH_BLOW));
        for (FightingStyle style : FightingStyle.values()) {
            clips.addAll(List.of(SorceryStyleHits.of(style).inEpicFightsOrder()));
            clips.add(SorceryDefense.of(style).answer());
            clips.add(SorceryDefense.of(style).zone());
        }
        for (SpecialPhases phases : SpecialPhases.values()) {
            clips.addAll(SpecialClips.nearOf(phases));
        }
        for (SpecialMove move : SpecialMove.values()) {
            clips.add(SpecialClips.firstOf(move));
            SpecialClips.leftOf(move).ifPresent(clips::add);
            SpecialClips.afterADodge(move, false).ifPresent(clips::add);
            SpecialClips.afterADodge(move, true).ifPresent(clips::add);
        }
        for (AssetAccessor<? extends StaticAnimation> clip : clips) {
            // Three moves begin with a stance in which nothing strikes.
            if (clip.get() instanceof AttackAnimation attack) {
                for (int strike = 0; strike < attack.phases.length; strike++) {
                    AttackAnimation.Phase phase = attack.phases[strike];
                    float picture = StruckPicture.of(attack, strike, body);
                    if (picture < phase.preDelay - 0.0005F || picture > Math.min(phase.contact, phase.preDelay + StruckPicture.LATEST) + 0.0005F) {
                        wrong.add(clip.registryName() + ", strike " + strike + ": touched from " + phase.preDelay + " to " + phase.contact
                            + ", held at " + picture);
                    }
                }
            }
        }
        // One for each way a blow can go, measured on the clips: whoever draws one of them anew writes the new number here.
        arrives(wrong, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(2), 0.207F, body);
        arrives(wrong, SorcerySpecials.RISING_UPPERCUT, 0.325F, body);
        arrives(wrong, SorcerySpecials.CHASE_DOWN, 0.613F, body);
        arrives(wrong, SorcerySpecials.CHASE_HEADBUTT, 0.612F, body);
        arrives(wrong, SorcerySpecials.AIR_KICK, 0.350F, body);
        arrives(wrong, SorcerySpecials.AIR_LARIAT, 0.505F, body);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));

        // That is what the clients are told, with the clip whose time they ask. A sword is held at the touch, as before.
        SorceryPlayers.get(player).awaken();
        AnimationAccessor<? extends AttackAnimation> punch =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0);
        hit(helper, patch, punch);
        HitStopPayload.From told = last(player).from();
        helper.assertTrue(told.clip() == punch.get().getId() && near(told.seconds(), StruckPicture.of(punch.get(), 0, body)),
            "the clients are told to wait for " + told);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        hit(helper, patch, patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch).get(0));
        helper.assertTrue(last(player).from().isAtOnce(), "a sword's hit waits for " + last(player).from());
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    private static void arrives(List<String> wrong, AnimationAccessor<? extends AttackAnimation> clip, float at, Armature body) {
        float picture = StruckPicture.of(clip.get(), clip.get().phases.length - 1, body);
        if (Math.abs(picture - at) > 0.015F) {
            wrong.add(clip.registryName() + " is held at " + picture + " and not at " + at);
        }
    }
}
