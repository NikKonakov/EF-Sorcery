package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.SorcererFist;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.registry.SorceryAnimations;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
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
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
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

    /**
     * A Sorcerer's empty main hand is the Divergent Fist weapon for Epic Fight, with its combo and
     * its stance; a Human's is not; a sword stays a sword; the off hand is never swapped.
     */
    @GameTest(template = "empty")
    public static void aSorcerersEmptyMainHandHoldsTheDivergentFistMoveset(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_bare_hand");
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

        // The hits Epic Fight would play. StyleHitGameTests looks at them one by one, for every style.
        List<AnimationAccessor<? extends AttackAnimation>> combo = held.getAutoAttackMotion(patch);
        helper.assertTrue(combo != null && combo.equals(List.of(SorceryStyleHits.of(FightingStyle.DIVERGENT).inEpicFightsOrder())),
            "the bare-hand combo is not the plain style's");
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
     * Each fighting style gives the empty hand its own capability in the fist category, and the
     * style's numbers come from the loaded config. Its hits are the matter of
     * {@link StyleHitGameTests}.
     */
    @GameTest(template = "empty")
    public static void everyFightingStyleIsAFistWithItsOwnNumbers(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_styles");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            CapabilityItem held = patch.getHoldingItemCapability(InteractionHand.MAIN_HAND);
            helper.assertTrue(held == SorcererFist.capability(style) && held != null,
                "the empty hand of a Sorcerer in the style " + style.id() + " does not hold that style's capability");
            helper.assertTrue(SorcererFist.styleOf(held).equals(Optional.of(style)),
                "the capability of the style " + style.id() + " is not recognised as that style's");
            helper.assertTrue(held.getWeaponCategory() == CapabilityItem.WeaponCategories.FIST,
                "the style " + style.id() + " is not in the fist category");

            FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style);
            helper.assertTrue(Math.abs(FightingStyleEffects.impactDamage(player, 4.0F) - 4.0F * modifiers.impactDamage()) < 0.0001F,
                "the second impact of the style " + style.id() + " does not use the profile's secondImpact");
        }
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.DIVERGENT).attackSpeed() == 1.0F
            && SorceryConfig.styleModifiers(FightingStyle.DIVERGENT).impactDamage() == 1.0F, "the default style changes the speed or the second impact");
        helper.assertTrue(SorceryConfig.styleModifiers(FightingStyle.STEP_IN).attackSpeed()
                == SorceryConfig.STYLE.stepInAttackSpeed.get().floatValue(),
            "style.itadori.attackSpeed did not reach the style's numbers");

        // Epic Fight is given the speed of the style: every swing asks for it like this.
        ModConfigSpec.DoubleValue speed = SorceryConfig.STYLE.stepInAttackSpeed;
        double shipped = speed.get();
        try {
            data.setFightingStyle(FightingStyle.STEP_IN);
            speed.set(1.0);
            float usual = patch.getAttackSpeed(InteractionHand.MAIN_HAND);
            speed.set(1.5);
            float faster = patch.getAttackSpeed(InteractionHand.MAIN_HAND);
            data.setFightingStyle(FightingStyle.DIVERGENT);
            float ofAnother = patch.getAttackSpeed(InteractionHand.MAIN_HAND);
            helper.assertTrue(usual > 0.0F && Math.abs(faster - 1.5F * usual) < 0.001F && Math.abs(ofAnother - usual) < 0.001F,
                "at half as fast again the hits of Brawler go at " + faster + " and those of the plain style at " + ofAnother + ", usual is " + usual);
        } finally {
            speed.set(shipped);
        }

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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_respawn");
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
     * clips of the style a Sorcerer fights in. The test does not
     * care which clip is in a slot. It checks that the slot's clip is the one that reaches Epic
     * Fight, and that no two styles share a stance, a walk or a run.
     */
    @GameTest(template = "empty")
    public static void everyStyleBringsItsOwnStanceWalkAndRun(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_living");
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
     * style's ground combo follows attack speed. A clip that breaks the rule, for example a newly
     * delivered one, fails this test by name.
     */
    @GameTest(template = "empty")
    public static void everyGroundHitFollowsAttackSpeed(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_speed_rule");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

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
                helper.assertTrue(keeps,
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
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_finisher");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        data.setFightingStyle(FightingStyle.BRACED);
        FightingStyleRules.Finisher configured = SorceryConfig.STYLE.finisher(FightingStyle.BRACED);
        helper.assertTrue(Math.abs(configured.stunSeconds() - SorceryConfig.STYLE.bracedFinisherStun.get().floatValue()) < 0.0001F
                && Math.abs(configured.knockbackBlocks() - SorceryConfig.STYLE.bracedFinisherKnockback.get().floatValue()) < 0.0001F,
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
        FightingStyleEffects.Finished done = FightingStyleEffects.finish(direct, heavy, Stuns::apply, from);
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
        FightingStyleEffects.Finished nothing = FightingStyleEffects.finish(immune, heavy, Stuns::apply, immune.position().add(0.0, 0.0, -1.0));
        helper.assertTrue(!nothing.stunned() && nothing.pushStrength() == 0.0F && !TrainingDummy.isStunned(immune),
            "a stun-immune zombie was stunned or pushed by the finisher");
        immune.discard();

        helper.assertTrue(configured.stuns() && configured.pushes(), "the finisher of Braced must stun and push, the config says " + configured);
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

        data.reset();
        helper.succeed();
    }

    /** The Brawler's fourth hit goes into the body. The enemy bends over and keeps his feet; the hit before it only makes him flinch. */
    @GameTest(template = "empty")
    public static void theLastHitOfTheStepInSeriesBendsTheEnemy(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_body_blow");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();
        data.setFightingStyle(FightingStyle.STEP_IN);
        List<AnimationAccessor<? extends AttackAnimation>> combo =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        int last = FightingStyleRules.finisherIndex(combo.size());
        for (int place : new int[] {last - 1, last}) {
            Zombie hit = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            hit.hurt(patch.getDamageSource(combo.get(place), InteractionHand.MAIN_HAND), 4.0F);
            LivingEntityPatch<?> hitPatch = EpicFightCapabilities.getEntityPatch(hit, LivingEntityPatch.class);
            boolean bends = hitPatch != null && SpecialMoveGameTests.plays(hitPatch, SorcerySpecials.BENT_OVER);
            helper.assertTrue(bends == (place == last), "hit " + (place + 1) + " of the Step-in series " + (bends ? "bends" : "does not bend") + " the zombie");
            helper.assertTrue(hit.getDeltaMovement().y < 0.05, "hit " + (place + 1) + " of the Step-in series lifts the zombie");
            hit.discard();
        }
        data.reset();
        helper.succeed();
    }
}
