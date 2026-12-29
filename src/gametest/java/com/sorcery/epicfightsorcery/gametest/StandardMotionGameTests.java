package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.stance.IdleScene;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryEntries;
import com.sorcery.epicfightsorcery.registry.SorceryGestures;
import com.sorcery.epicfightsorcery.registry.SorceryIdleScenes;
import com.sorcery.epicfightsorcery.registry.SorceryStandardMotions;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.Horse;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.LivingMotion;
import yesman.epicfight.api.animation.LivingMotions;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the crouch, crouched step, jump, fall and landing clips of the fighting styles
 * ({@link SorceryStandardMotions}). They run in the real dedicated server of the "server-start"
 * check. They prove that the clips reach Epic Fight and cost the player no more time than its
 * own; how the clips look is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "standardmotiongametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class StandardMotionGameTests {

    private StandardMotionGameTests() {
    }

    /**
     * For each style Epic Fight is asked which clips an empty hand brings. The five of the style and its gesture
     * have to come back, and no two styles share one.
     */
    @GameTest(template = "empty")
    public static void everyStyleCrouchesJumpsAndLandsInItsOwnWay(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_motions");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        Set<ResourceLocation> seen = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> held =
                patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getLivingMotionModifier(patch, InteractionHand.MAIN_HAND);
            SorceryStandardMotions.Motions motions = SorceryStandardMotions.of(style);
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> expected = Map.of(
                LivingMotions.KNEEL, motions.kneel(),
                LivingMotions.SNEAK, motions.sneak(),
                LivingMotions.JUMP, motions.jump(),
                LivingMotions.FALL, motions.fall(),
                LivingMotions.LANDING_RECOVERY, motions.landing(),
                SorceryGestures.MOTION, SorceryGestures.of(style));
            expected.forEach((motion, clip) -> {
                helper.assertTrue(clip.equals(held.get(motion)), "the style " + style.id() + " does not bring its own clip for " + motion);
                helper.assertTrue(seen.add(clip.registryName()), "two styles share the clip " + clip.registryName());
            });
        }

        data.reset();
        helper.succeed();
    }

    /** Whoever stands with bare hands has the scenes of his style ready, each under a motion of its own. */
    @GameTest(template = "empty")
    public static void everyStyleBringsItsScenesForStandingStill(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_idle_scenes");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        Set<Object> seen = new HashSet<>();
        for (IdleScene scene : IdleScene.values()) {
            helper.assertTrue(seen.add(SorceryIdleScenes.motionOf(scene)), "two scenes share the motion of " + scene);
        }
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> held =
                patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getLivingMotionModifier(patch, InteractionHand.MAIN_HAND);
            for (IdleScene scene : IdleScene.values()) {
                AnimationAccessor<StaticAnimation> clip = SorceryIdleScenes.of(style).get(scene);
                helper.assertTrue(clip != null && clip.equals(held.get(SorceryIdleScenes.motionOf(scene))),
                    "the style " + style.id() + " does not bring its own clip for " + scene);
                helper.assertTrue(seen.add(clip.registryName()) && clip.get().getTotalTime() > 0.0F,
                    "the style " + style.id() + " shares the clip for " + scene + ", or it is empty");
                helper.assertTrue(clip.get().isRepeat() == scene.isLoop(), scene + " of the style " + style.id() + " repeats, or does not");
            }
        }

        data.reset();
        helper.succeed();
    }

    /** Whoever enters battle mode with bare hands has the ways into the stance of his style ready, each under a motion of its own. */
    @GameTest(template = "empty")
    public static void everyStyleBringsItsWaysIntoTheStance(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery_test_entries");
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        data.awaken();

        Set<Object> seen = new HashSet<>();
        for (FightingStyle style : FightingStyle.values()) {
            data.setFightingStyle(style);
            Map<LivingMotion, AnimationAccessor<? extends StaticAnimation>> held =
                patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getLivingMotionModifier(patch, InteractionHand.MAIN_HAND);
            for (int number = 1; number <= SorceryEntries.of(style).size(); number++) {
                AnimationAccessor<StaticAnimation> clip = SorceryEntries.of(style).get(number - 1);
                helper.assertTrue(clip.equals(held.get(SorceryEntries.motionOf(number))), "the style " + style.id() + " does not bring its way " + number);
                helper.assertTrue(seen.add(clip.registryName()) && !clip.get().isRepeat(), "the clip " + clip.registryName() + " is shared or repeats");
            }
        }
        helper.assertTrue(SorceryEntries.of(FightingStyle.STEP_IN).size() == 2, "the Brawler has not one way for each arm");

        data.reset();
        helper.succeed();
    }

    /** A landing locks the player for its whole length, so it may not be longer than Epic Fight's own. */
    @GameTest(template = "empty")
    public static void aLandingLocksNoLongerThanEpicFightsOwn(GameTestHelper helper) {
        float own = Animations.BIPED_LANDING.get().getTotalTime();
        for (FightingStyle style : FightingStyle.values()) {
            float ours = SorceryStandardMotions.of(style).landing().get().getTotalTime();
            helper.assertTrue(ours > 0.0F && ours <= own + 0.001F,
                "the landing of the style " + style.id() + " takes " + ours + " s, Epic Fight's own " + own + " s");
        }
        helper.succeed();
    }

    /**
     * A rider hurt by the mount's fall gets Epic Fight's reaction in the saddle, not the style's
     * landing; on foot, and from any other damage, the landing plays on. A stand-in player takes no
     * damage and cannot mount (NeoForge refuses both), so the test tells the game itself that he was
     * hurt and gives the player a vehicle by hand.
     */
    @GameTest(template = "empty")
    public static void aRiderDoesNotLandOnTheHorsesBack(GameTestHelper helper) {
        Horse horse = helper.spawn(EntityType.HORSE, new BlockPos(1, 2, 1));
        boolean[] rides = {false};
        ServerPlayer player = new FakePlayer(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes("sorcery_test_rider".getBytes(StandardCharsets.UTF_8)), "sorcery_test_rider")) {
            @Override
            public Entity getVehicle() {
                return rides[0] ? horse : null;
            }
        };
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        AnimationAccessor<? extends StaticAnimation> landing = SorceryStandardMotions.of(FightingStyle.BRACED).landing();

        patch.getAnimator().playAnimation(landing, 0.0F);
        helper.assertTrue(SorceryStandardMotions.isLanding(patch.getAnimator().getPlayerFor(null).getRealAnimation()), "the landing does not play");
        hurt(player, player.damageSources().fall());
        helper.assertTrue(SorceryStandardMotions.isLanding(patch.getAnimator().getPlayerFor(null).getRealAnimation()), "a player on foot lands as if he rode");
        rides[0] = true;
        hurt(player, player.damageSources().cactus());
        helper.assertTrue(SorceryStandardMotions.isLanding(patch.getAnimator().getPlayerFor(null).getRealAnimation()), "a cactus counts as a fall");
        hurt(player, player.damageSources().fall());
        helper.assertTrue(Animations.BIPED_HIT_ON_MOUNT.equals(patch.getAnimator().getPlayerFor(null).getRealAnimation()),
            "a rider still plays the landing of a player on foot");

        horse.discard();
        helper.succeed();
    }

    /** What the game says on its bus right after damage has been dealt. */
    private static void hurt(ServerPlayer player, DamageSource source) {
        NeoForge.EVENT_BUS.post(new LivingDamageEvent.Post(player, new DamageContainer(source, 4.0F)));
    }

    /** At the normal sneaking speed the crouched step plays as made, at twice the speed twice as fast, and standing still it stops. */
    @GameTest(template = "empty")
    public static void theCrouchedStepFollowsTheGround(GameTestHelper helper) {
        float sneaking = 4.317F * 0.3F / 5.0F;
        helper.assertTrue(Math.abs(SorceryStandardMotions.sneakPlaySpeed(sneaking) - 1.0F) < 0.001F, "the crouched step does not play as made at the sneaking speed");
        helper.assertTrue(Math.abs(SorceryStandardMotions.sneakPlaySpeed(2.0F * sneaking) - 2.0F) < 0.001F, "the crouched step does not keep up with a faster sneak");
        helper.assertTrue(SorceryStandardMotions.sneakPlaySpeed(0.0F) == 0.0F, "the crouched step goes on while the player stands still");
        helper.succeed();
    }
}
