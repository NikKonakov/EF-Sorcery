package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.SorcererFist;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackAnimationProperty;
import yesman.epicfight.api.animation.property.AnimationProperty.StaticAnimationProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.HurtableEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * GameTests of the bare-hand moveset (roadmap step 3.1) and of the fighting styles built on it. They run inside the real dedicated
 * server of the "server-start" check, like the ones in {@link SorceryGameTests}, which explains
 * how such a test works.
 * <p>
 * These are the tests that prove the mixin: they ask Epic Fight's own object for a player what
 * the player holds, the question the mixin answers. If the mixin were not woven into Epic Fight,
 * or the preset could not be built in a running server, they fail. They do not prove how the
 * moves look or that a click starts the combo; that is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "barehandgametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class BareHandGameTests {

    private BareHandGameTests() {
    }

    /** A stand-in player with fresh Sorcery data and empty hands, as in {@link FightRulesGameTests}. */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        return player;
    }

    /**
     * A Sorcerer's empty main hand is the Divergent Fist weapon for Epic Fight, with its combo and
     * its stance; a Human's is not; a sword stays a sword; the off hand is never swapped.
     */
    @GameTest(template = "empty")
    public static void aSorcerersEmptyMainHandHoldsTheDivergentFistMoveset(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_bare_hand");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");

        // A Human: Epic Fight's own "nothing in the hand".
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "a Human's empty hand is no longer Epic Fight's empty hand");

        data.awaken();
        CapabilityItem fist = SorcererFist.capability(FightingStyle.DIVERGENT);
        helper.assertTrue(fist != null, "the Divergent Fist preset could not be built in a running server");
        CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        helper.assertTrue(held == fist, "the mixin did not give a Sorcerer's empty main hand the Divergent Fist capability");
        helper.assertTrue(held.getWeaponCategory() == CapabilityItem.WeaponCategories.FIST,
            "the bare-hand capability is not in the fist category, so the charged hit and the guard would not know it");

        // The combo Epic Fight would play: three hits, the dash attack, the air attack.
        List<AnimationAccessor<? extends AttackAnimation>> combo = held.getAutoAttackMotion(patch);
        helper.assertTrue(combo != null && combo.size() == 5, "the bare-hand combo does not have five entries");
        helper.assertTrue(combo.get(0).equals(SorceryAnimations.DIVERGENT_FIST_AUTO_1),
            "the first hit of the bare-hand combo is not the Divergent Fist jab");
        helper.assertTrue(combo.get(3).equals(SorceryAnimations.DIVERGENT_FIST_DASH),
            "the dash attack of the bare-hand combo is not the Divergent Fist dash");
        // The standing clip Epic Fight sends to the clients.
        helper.assertTrue(SorceryAnimations.DIVERGENT_FIST_B_IDLE.equals(
                held.getLivingMotionModifier(patch, InteractionHand.MAIN_HAND).get(LivingMotions.IDLE)),
            "the bare-hand capability does not bring the Divergent Fist stance");

        // The off hand is left alone.
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.OFF_HAND).isEmpty(),
            "the empty off hand was swapped too");

        // An item Epic Fight has no weapon data for counts as an empty hand.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.TORCH));
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) == fist,
            "a Sorcerer with a torch in hand does not use the Divergent Fist moves");

        // A real weapon keeps its own moves.
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
        CapabilityItem sword = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
        helper.assertTrue(sword != fist && !sword.isEmpty(), "a sword in a Sorcerer's hand lost its own moves");

        // Back to a Human with empty hands: Epic Fight's own answer again.
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        data.reset();
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "the Divergent Fist moves stayed on a player who is a Human again");
        helper.succeed();
    }

    /**
     * Each fighting style gives the empty hand its own capability, whose ground combo differs
     * from the Divergent Fist one in exactly the hit the rule names, with the delivered study
     * clip in that place; the style's numbers come from the loaded config.
     */
    @GameTest(template = "empty")
    public static void everyFightingStyleSwapsItsOneHitOfTheCombo(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_styles");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        List<AnimationAccessor<? extends AttackAnimation>> plain =
            SorcererFist.capability(FightingStyle.DIVERGENT).getAutoAttackMotion(patch);
        Map<FightingStyle, AnimationAccessor<? extends AttackAnimation>> ownClip = Map.of(
            FightingStyle.STEP_IN, SorceryAnimations.LAB_STEP_IN_CROSS,
            FightingStyle.BRACED, SorceryAnimations.LAB_BRACED_SWEEP,
            FightingStyle.FOLDING, SorceryAnimations.LAB_FOLDING_REACH);

        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
            helper.assertTrue(held == SorcererFist.capability(style) && held != null,
                "the empty hand of a Sorcerer in the style " + style.id() + " does not hold that style's capability");
            helper.assertTrue(SorcererFist.styleOf(held).equals(Optional.of(style)),
                "the capability of the style " + style.id() + " is not recognised as that style's");
            helper.assertTrue(held.getWeaponCategory() == CapabilityItem.WeaponCategories.FIST,
                "the style " + style.id() + " is not in the fist category");

            List<AnimationAccessor<? extends AttackAnimation>> combo = held.getAutoAttackMotion(patch);
            helper.assertTrue(combo != null && combo.size() == plain.size(),
                "the combo of the style " + style.id() + " has another length than the Divergent Fist combo");
            int swapped = FightingStyleRules.swappedComboHit(style);
            for (int hit = 0; hit < combo.size(); hit++) {
                if (hit == swapped) {
                    helper.assertTrue(combo.get(hit).equals(ownClip.get(style)),
                        "hit " + (hit + 1) + " of the style " + style.id() + " is not its own clip");
                } else {
                    helper.assertTrue(combo.get(hit).equals(plain.get(hit)),
                        "hit " + (hit + 1) + " of the style " + style.id() + " differs from the Divergent Fist combo");
                }
            }

            FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style);
            helper.assertTrue(Math.abs(FightingStyleEffects.impactDamage(player, 4.0F) - 4.0F * modifiers.impactDamage()) < 0.0001F,
                "the second impact of the style " + style.id() + " does not use style." + style.id() + ".impactDamage");
        }
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.DIVERGENT).isPlain(), "the default style changes a number");
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.STEP_IN).attackSpeed()
                == SorceryConfig.STYLE_ITADORI_ATTACK_SPEED.get().floatValue(),
            "style.itadori.attackSpeed did not reach the style's numbers");

        // A Human has no style in use, whatever is saved.
        data.reset();
        data.setFightingStyle(FightingStyle.BRACED);
        helper.assertTrue(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).isEmpty(),
            "a Human with a saved style got a Sorcerer's bare-hand moves");
        helper.assertTrue(FightingStyleEffects.impactDamage(player, 4.0F) == 4.0F, "a Human's style changed the second impact");

        data.reset();
        helper.succeed();
    }

    /**
     * The stance reaches the player's clips by the tick, and again after a respawn. A respawned
     * player is a new object with the old one's id and Epic Fight's own clips; here the clips are
     * taken away by hand to stand for that, because the stand-in player cannot die.
     */
    @GameTest(template = "empty")
    public static void theStanceComesBackAfterARespawn(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_respawn");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        SorcererFist.forgetSentClips(player);
        data.awaken();
        data.setFightingStyle(FightingStyle.BRACED);

        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(SorceryFightingStyles.living(FightingStyle.BRACED).idle().equals(
                patch.getAnimator().getLivingAnimation(LivingMotions.IDLE, null)),
            "the tick did not give the player the stance of the style");

        patch.getAnimator().resetLivingAnimations();
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(patch.getAnimator().getLivingAnimation(LivingMotions.IDLE, null) == null,
            "the clips are sent again without a respawn, so this test proves nothing");

        SorcererFist.forgetSentClips(player);
        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
        helper.assertTrue(SorceryFightingStyles.isStyleStance(
                patch.getAnimator().getLivingAnimation(LivingMotions.IDLE, null)),
            "after a respawn the player does not get the stance of the style back");

        data.reset();
        helper.succeed();
    }

    /**
     * Each fighting style has stance, walk and run slots of its own, and Epic Fight gets the
     * clips of the style a Sorcerer fights in (the author's word of 2026-12-21). The test does not
     * care which clip is in a slot. It checks that the slot's clip is the one that reaches Epic
     * Fight, and that no two styles share a stance, a walk or a run.
     */
    @GameTest(template = "empty")
    public static void everyStyleBringsItsOwnStanceWalkAndRun(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_living");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        Set<ResourceLocation> seen = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
            helper.assertTrue(held == SorcererFist.capability(style) && held != null,
                "the empty hand of a Sorcerer in the style " + style.id() + " does not hold that style's capability");
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> motions =
                held.getLivingMotionModifier(patch, InteractionHand.MAIN_HAND);
            for (LivingMotion motion : List.of(LivingMotions.IDLE, LivingMotions.WALK, LivingMotions.CHASE, LivingMotions.RUN)) {
                helper.assertTrue(motions.get(motion) != null, "the style " + style.id() + " has no clip for " + motion);
            }
            SorceryFightingStyles.Living living = SorceryFightingStyles.living(style);
            helper.assertTrue(living.idle().equals(motions.get(LivingMotions.IDLE)),
                "the stance slot of the style " + style.id() + " does not reach Epic Fight");
            helper.assertTrue(living.walk().equals(motions.get(LivingMotions.WALK)) && living.walk().equals(motions.get(LivingMotions.CHASE)),
                "the walk slot of the style " + style.id() + " does not reach Epic Fight");
            helper.assertTrue(living.run().equals(motions.get(LivingMotions.RUN)),
                "the run slot of the style " + style.id() + " does not reach Epic Fight");
            for (AnimationAccessor<? extends StaticAnimation> clip : List.of(living.idle(), living.walk(), living.run())) {
                helper.assertTrue(seen.add(clip.registryName()),
                    "the style " + style.id() + " shares the clip " + clip.registryName() + " with another style or slot");
            }
            helper.assertTrue(SorceryFightingStyles.isStyleStance(motions.get(LivingMotions.IDLE)),
                "the stance of the style " + style.id() + " is not recognised as a style's stance");
        }

        data.reset();
        helper.succeed();
    }

    /**
     * The one speed rule ({@code FightingStyleRules.followsAttackSpeed}): every hit of every
     * style's ground combo follows attack speed. The three study clips are known not to yet;
     * they are stand-ins that go away with the new clips. Any other clip that breaks the rule,
     * for example a newly delivered one, fails this test by name.
     */
    @GameTest(template = "empty")
    public static void everyGroundHitFollowsAttackSpeedExceptTheKnownStandIns(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_speed_rule");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        Set<AnimationAccessor<? extends AttackAnimation>> knownStandIns = Set.of(
            SorceryAnimations.LAB_STEP_IN_CROSS, SorceryAnimations.LAB_BRACED_SWEEP, SorceryAnimations.LAB_FOLDING_REACH);

        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            List<AnimationAccessor<? extends AttackAnimation>> combo =
                patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
            int last = FightingStyleRules.finisherIndex(combo.size());
            helper.assertTrue(last >= 0 && FightingStyleRules.slotOf(last, combo.size()) == FightingStyleRules.HitSlot.GROUND,
                "the combo of the style " + style.id() + " has no last ground hit");
            for (int hit = 0; hit < combo.size(); hit++) {
                AnimationAccessor<? extends AttackAnimation> clip = combo.get(hit);
                boolean basis = clip.get().getProperty(AttackAnimationProperty.BASIS_ATTACK_SPEED).isPresent();
                boolean ownSpeed = clip.get().getProperty(StaticAnimationProperty.PLAY_SPEED_MODIFIER).isPresent();
                boolean keeps = FightingStyleRules.keepsSpeedRule(FightingStyleRules.slotOf(hit, combo.size()), basis, ownSpeed);
                helper.assertTrue(keeps || knownStandIns.contains(clip),
                    "hit " + (hit + 1) + " of the style " + style.id() + " (" + clip.registryName()
                        + ") does not follow attack speed: a ground hit needs BASIS_ATTACK_SPEED and no PLAY_SPEED_MODIFIER");
            }
        }

        data.reset();
        helper.succeed();
    }

    /**
     * The last hit of a style's ground combo stuns and pushes by the style's numbers, on the
     * real road: a zombie is hurt with Epic Fight's own damage for that clip, as an attack in
     * battle mode would do it, and the mod's listeners take over the stun and give the push.
     * The same damage with the first clip of the combo gets no push from the style.
     */
    @GameTest(template = "empty")
    public static void theLastHitOfAComboStunsAndPushesByTheStylesNumbers(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery_test_finisher");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        data.setFightingStyle(FightingStyle.BRACED);
        FightingStyleRules.Finisher configured = SorceryConfig.styleFinisher(FightingStyle.BRACED);
        helper.assertTrue(Math.abs(configured.stunSeconds() - SorceryConfig.STYLE_TODO_FINISHER_STUN.get().floatValue()) < 0.0001F
                && Math.abs(configured.knockbackBlocks() - SorceryConfig.STYLE_TODO_FINISHER_KNOCKBACK.get().floatValue()) < 0.0001F,
            "style.todo.finisherStunSeconds and finisherKnockbackBlocks did not reach the style's finisher");

        List<AnimationAccessor<? extends AttackAnimation>> combo =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        AnimationAccessor<? extends AttackAnimation> lastClip = combo.get(FightingStyleRules.finisherIndex(combo.size()));

        // 1. Called directly with fixed numbers: the stun, then the push away from "from".
        Zombie direct = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        HurtableEntityPatch<?> directPatch = EpicFightCapabilities.getEntityPatch(direct, HurtableEntityPatch.class);
        helper.assertTrue(directPatch != null, "Epic Fight does not animate a plain zombie");
        FightingStyleRules.Finisher heavy = new FightingStyleRules.Finisher(1.0F, 3.0F);
        Vec3 from = direct.position().add(0.0, 0.0, -1.0);
        FightingStyleEffects.Finished done = FightingStyleEffects.finish(direct, heavy, from);
        float expected = FightingStyleRules.pushStrength(3.0F, directPatch.getWeight());
        helper.assertTrue(done.stunned() && TrainingDummy.isStunned(direct), "the finisher did not stun a plain zombie");
        helper.assertTrue(Math.abs(done.pushStrength() - expected) < 0.0001F, "the finisher pushed with " + done.pushStrength()
            + ", expected " + expected + " for a target that weighs " + directPatch.getWeight());
        double resisted = 1.0 - direct.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
        Vec3 motion = direct.getDeltaMovement();
        helper.assertTrue(Math.abs(motion.z - expected * resisted) < 0.01 && Math.abs(motion.x) < 0.01,
            "after the finisher the zombie moves by " + motion + " a tick, expected " + (expected * resisted) + " straight away from the attacker");
        direct.discard();

        // 2. A target that cannot be stunned is not pushed either.
        Zombie immune = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        immune.addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, 200));
        FightingStyleEffects.Finished nothing = FightingStyleEffects.finish(immune, heavy, immune.position().add(0.0, 0.0, -1.0));
        helper.assertTrue(!nothing.stunned() && nothing.pushStrength() == 0.0F && !TrainingDummy.isStunned(immune),
            "a stun-immune zombie was stunned or pushed by the finisher");
        immune.discard();

        if (configured.stuns() && configured.pushes()) {
            // 3. The real road, last clip of the combo: Epic Fight's own stun is off, the style's stun and push are on.
            Zombie finished = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            HurtableEntityPatch<?> finishedPatch = EpicFightCapabilities.getEntityPatch(finished, HurtableEntityPatch.class);
            EpicFightDamageSource lastHit = patch.getDamageSource(lastClip, InteractionHand.MAIN_HAND);
            float healthBefore = finished.getHealth();
            finished.hurt(lastHit, 4.0F);
            helper.assertTrue(finished.getHealth() < healthBefore, "the test hit took no health from the zombie");
            float pushed = FightingStyleRules.pushStrength(configured.knockbackBlocks(), finishedPatch.getWeight())
                * (float) (1.0 - finished.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE));
            double speed = finished.getDeltaMovement().horizontalDistance();
            helper.assertTrue(TrainingDummy.isStunned(finished), "the last hit of the Braced combo did not stun the zombie");
            helper.assertTrue(Math.abs(speed - pushed) < 0.01,
                "after the last hit of the Braced combo the zombie moves " + speed + " blocks a tick, expected " + pushed);
            finished.discard();

            // 4. The same damage with the first clip of the combo: no push of the style.
            Zombie plain = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            EpicFightDamageSource firstHit = patch.getDamageSource(combo.get(0), InteractionHand.MAIN_HAND);
            plain.hurt(firstHit, 4.0F);
            double plainSpeed = plain.getDeltaMovement().horizontalDistance();
            helper.assertTrue(Math.abs(plainSpeed - pushed) > 0.05,
                "the first hit of the Braced combo pushed the zombie like the last one (" + plainSpeed + " blocks a tick)");
            plain.discard();
        }

        data.reset();
        helper.succeed();
    }
}
