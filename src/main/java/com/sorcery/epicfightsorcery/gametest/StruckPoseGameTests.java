package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.CeGuardSkill;
import com.sorcery.epicfightsorcery.cemoves.SorcererGuardSkill;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FeetOnTheFloor;
import com.sorcery.epicfightsorcery.fist.StruckPose;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the pose in which a fighter stands after a blow ({@link StruckPose}). They run in the real
 * dedicated server of the "server-start" check. A step, a jump, a push and another player's block end the
 * pose on a client only; that, and how it looks, shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "struckposegametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class StruckPoseGameTests {

    private StruckPoseGameTests() {
    }

    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;
    /** Ticks a click is on its way, a quarter of a second. */
    private static final int SLOW_CONNECTION = 5;
    private static final float TICKS_PER_SECOND = 20.0F;
    /** The author's word of Dec 24: after every hit the attack freezes for half a second to a second. */
    private static final float SHORTEST_POSE = 0.5F;
    private static final float LONGEST_POSE = 1.0F;
    /** Blocks. Less than half a pixel of the player's skin. */
    private static final float ON_THE_FLOOR = 0.03F;

    private static ServerPlayerPatch fighter(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryData data = SorceryPlayers.get(player);
        data.reset();
        data.awaken();
        data.setFightingStyle(style);
        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        player.moveTo(8.5, 100.0, 8.5, 0.0F, 0.0F);
        // Without a floor under him Epic Fight would give him the attack in the air.
        player.setOnGround(true);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        helper.assertTrue(patch != null, "Epic Fight made no player object for the stand-in player");
        patch.toEpicFightMode(false);
        patch.preTick();
        return patch;
    }

    private static AnimationPlayer playing(ServerPlayerPatch patch) {
        return patch.getServerAnimator().animationPlayer;
    }

    private static boolean plays(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        return hit.registryName().equals(playing(patch).getRealAnimation().registryName());
    }

    /** The clip stands: it moved by less than a hundredth of a tick. */
    private static boolean stands(ServerPlayerPatch patch) {
        float moved = playing(patch).getElapsedTime() - playing(patch).getPrevElapsedTime();
        return moved > 0.0F && moved < 0.0005F;
    }

    /** Plays the hit until he stands. */
    private static void playUntilHeStands(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit) && !stands(patch); tick++) {
            patch.preTick();
        }
        helper.assertTrue(plays(patch, hit) && stands(patch), hit.registryName() + ": he never stood");
    }

    /** The same, and until the clip lets him do something else. */
    private static void playUntilHeIsFree(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        playUntilHeStands(helper, patch, hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !patch.getEntityState().canBasicAttack(); tick++) {
            patch.preTick();
        }
        helper.assertTrue(StruckPose.isStandingFree(patch), hit.registryName() + ": the pose was over before he was free");
    }

    private static Pose poseNow(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        return hit.get().getPoseByTime(patch, playing(patch).getElapsedTime(), 1.0F);
    }

    /** The first joint that is not where it was, or null. That the chest breathes is on top of this and not seen here. */
    private static String moved(Pose before, Pose after) {
        for (var joint : before.getJointTransformData().entrySet()) {
            JointTransform now = after.get(joint.getKey());
            Quaternionf was = joint.getValue().rotation();
            if (Math.abs(was.dot(now.rotation())) < 0.9999F || joint.getValue().translation().copy().sub(now.translation()).length() > 0.003F) {
                return joint.getKey();
            }
        }
        return null;
    }

    /** What one hit did, tick by tick, on the server. */
    private static String faultsOf(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        List<String> faults = new ArrayList<>();
        int stood = 0;
        int stoodFree = 0;
        int legsWaited = 0;
        boolean free = true;
        boolean busyOnTheWayBack = true;
        Pose settled = null;
        String moved = null;
        patch.playAnimationInstantly(hit);
        int tick = 0;
        for (; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit); tick++) {
            EntityState state = patch.getEntityState();
            if (tick > 0 && stands(patch)) {
                stood++;
                legsWaited += StruckPose.holdsTheLegs(patch) || !state.canBasicAttack() ? 1 : 0;
                if (state.canBasicAttack()) {
                    stoodFree++;
                }
                free &= stoodFree == 0 || state.canBasicAttack() && state.canUseSkill() && !state.inaction() && !state.movementLocked()
                    && !state.turningLocked();
                // The foot has 0.15 s to come down.
                if (stood == 5) {
                    settled = poseNow(patch, hit);
                } else if (settled != null && moved == null) {
                    moved = moved(settled, poseNow(patch, hit));
                }
            } else if (stood > 0) {
                busyOnTheWayBack &= state.inaction();
            }
            patch.preTick();
        }
        float seconds = stood / TICKS_PER_SECOND;
        if (tick == MORE_TICKS_THAN_ANY_CLIP) {
            faults.add("never ended");
        }
        if (seconds < SHORTEST_POSE || seconds > LONGEST_POSE + 0.01F) {
            faults.add("stood for " + seconds + " s");
        }
        if (!free || stoodFree < stood / 2) {
            faults.add("of " + stood + " ticks he was free in " + stoodFree + ", all the time: " + free);
        }
        if (!busyOnTheWayBack) {
            faults.add("the way back is not walked");
        }
        float legs = SorceryConfig.STYLE_POSE_HOLDS_THE_LEGS_SECONDS.get().floatValue() * TICKS_PER_SECOND;
        if (Math.abs(legsWaited - legs) > 1.5F) {
            faults.add("a movement key waited for " + legsWaited + " ticks");
        }
        if (moved != null) {
            faults.add(moved + " moved");
        }
        if (settled != null) {
            float right = FeetOnTheFloor.height(settled, patch.getArmature(), "Leg_R");
            float left = FeetOnTheFloor.height(settled, patch.getArmature(), "Leg_L");
            if (Math.max(right, left) > ON_THE_FLOOR) {
                Pose drawn = hit.get().getRawPose(StruckPose.of(hit.get()).orElseThrow().standsAt());
                faults.add("the feet are at " + right + " and " + left + ", drawn at "
                    + FeetOnTheFloor.height(drawn, patch.getArmature(), "Leg_R") + " and " + FeetOnTheFloor.height(drawn, patch.getArmature(), "Leg_L"));
            }
        }
        return faults.isEmpty() ? "" : hit.registryName().getPath() + ": " + String.join(", ", faults);
    }

    /**
     * After each of the 24 hits he stands still, on both feet, for half a second to a second of real time at
     * the style's own speed. All that time he can punch, use skills and turn, from the moment he could have
     * done so without the pose. A held movement key waits for the first half second.
     */
    @GameTest(template = "empty")
    public static void afterEveryHitHeStandsForHalfASecondToASecond(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int hits = 0;
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_struck_pose", style);
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                hits++;
                String faults = faultsOf(patch, hit);
                if (!faults.isEmpty()) {
                    wrong.add(faults);
                }
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
        }
        helper.assertTrue(hits == 24 && wrong.isEmpty(), hits + " hits: " + String.join("; ", wrong));
        helper.succeed();
    }

    /** A dodge starts at once out of the pose of every hit. */
    @GameTest(template = "empty")
    public static void aDodgeStartsOutOfEveryPose(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pose_dodge", style);
            SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
            dodge.setSkill(null);
            helper.assertTrue(dodge.setSkill(EpicFightSkills.ROLL.get()), "the stand-in player cannot learn to roll");
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                patch.setStamina(patch.getMaxStamina());
                playUntilHeIsFree(helper, patch, hit);
                CompoundTag forward = new CompoundTag();
                forward.putInt("direction", 0);
                forward.putFloat("yRot", 0.0F);
                boolean cast = dodge.requestCasting(patch, forward);
                if (!cast || plays(patch, hit)) {
                    wrong.add(hit.registryName().getPath() + ": cast " + cast + ", now plays " + playing(patch).getRealAnimation().registryName());
                }
            }
            dodge.setSkill(null);
            SorceryPlayers.get(patch.getOriginal()).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A block goes up at once out of the pose of every hit, ends the pose, and stops a blow in that very tick. */
    @GameTest(template = "empty")
    public static void aBlockStandsOutOfEveryPose(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pose_block", style);
            ServerPlayer player = patch.getOriginal();
            SorceryData data = SorceryPlayers.get(player);
            data.unlockCeStep(CeStep.CE_GUARD);
            SorcererGuardSkill.settle(player);
            Vec3 place = helper.absoluteVec(new Vec3(1.5, 1.0, 0.5));
            player.moveTo(place.x, place.y, place.z, 0.0F, 0.0F);
            player.setYHeadRot(0.0F);
            player.getAbilities().invulnerable = false;
            Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                data.setFocus(0.5F);
                patch.setStamina(patch.getMaxStamina());
                playUntilHeIsFree(helper, patch, hit);
                CeGuardSkill.announce(player, true);
                boolean up = patch.getSkill(SkillSlots.GUARD).requestHold(patch, null) && patch.isHoldingAny();
                boolean stopped = !patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
                patch.preTick();
                boolean poseIsOver = !plays(patch, hit) || !StruckPose.isStandingFree(patch);
                if (!up || !stopped || !poseIsOver) {
                    wrong.add(hit.registryName().getPath() + ": up " + up + ", stopped the blow " + stopped + ", the pose is over " + poseIsOver);
                }
                patch.resetHolding();
            }
            zombie.discard();
            data.reset();
            SorcererGuardSkill.settle(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Asks Epic Fight for a punch, as its client does after a click. */
    private static boolean punch(ServerPlayerPatch patch) {
        return patch.getSkill(SkillSlots.COMBO_ATTACKS).requestCasting(patch, new CompoundTag());
    }

    private static void fullTick(ServerPlayerPatch patch) {
        patch.preTickServer();
        patch.preTick();
    }

    /**
     * What the pose promises is true: a punch in its last moment is the next one of the series, also when
     * the click needs a quarter of a second to reach the server. A good while after it the series begins anew.
     */
    @GameTest(template = "empty")
    public static void thePoseNeverOutlastsTheSeries(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_series_memory", style);
            SkillContainer slot = patch.getSkill(SkillSlots.COMBO_ATTACKS);
            if (slot.getSkill() == null) {
                slot.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
            }
            List<AnimationAccessor<ComboAttackAnimation>> combo = SorceryStyleHits.of(style).combo();
            for (boolean inTime : new boolean[] {true, false}) {
                boolean first = punch(patch) && plays(patch, combo.get(0));
                int stood = 0;
                for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, combo.get(0)); tick++) {
                    fullTick(patch);
                    stood += stands(patch) ? 1 : 0;
                    if (inTime && stood > 0 && !stands(patch)) {
                        break;
                    }
                }
                for (int tick = 0; tick < (inTime ? SLOW_CONNECTION : TICKS_PER_SECOND); tick++) {
                    fullTick(patch);
                }
                boolean second = punch(patch) && plays(patch, combo.get(inTime ? 1 : 0));
                if (!first || stood == 0 || !second) {
                    wrong.add(style.id() + (inTime ? ", a click as the pose ends" : ", a click a second after the clip") + ": first hit " + first
                        + ", stood " + stood + " ticks, then " + playing(patch).getRealAnimation().registryName());
                }
                // Out of the series again: let everything run out.
                for (int tick = 0; tick < 2 * MORE_TICKS_THAN_ANY_CLIP; tick++) {
                    fullTick(patch);
                }
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Before Rhythm a special still waits as long after a hit as the arm would need to come back. From Rhythm on it flows out of the pose. */
    @GameTest(template = "empty")
    public static void theSpecialWaitsOnlyBeforeRhythm(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_test_series_special", FightingStyle.DIVERGENT);
        SorceryData data = SorceryPlayers.get(patch.getOriginal());
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0);
        data.setStyleStep(StyleStep.ECHO);
        playUntilHeStands(helper, patch, hit);
        int waited = 0;
        while (waited < MORE_TICKS_THAN_ANY_CLIP && !SpecialMoves.mayFollow(patch)) {
            patch.preTick();
            waited++;
        }
        boolean outOfThePose = plays(patch, hit) && stands(patch);
        data.setStyleStep(StyleStep.RHYTHM);
        playUntilHeStands(helper, patch, hit);
        boolean flows = SpecialMoves.mayFollow(patch);
        data.reset();
        // 0.44 s of the clip are the way back.
        helper.assertTrue(waited >= 7 && waited <= 10 && outOfThePose, "before Rhythm he waited " + waited + " ticks, still in the pose: " + outOfThePose);
        helper.assertTrue(flows, "at Rhythm no special follows out of the pose");
        helper.succeed();
    }

    /** Whoever eats does not stand with his fist out: the arms would be drawn in the pose while the hand is at the mouth. */
    @GameTest(template = "empty")
    public static void busyHandsEndThePose(GameTestHelper helper) {
        ServerPlayerPatch patch = fighter(helper, "sorcery_test_series_eats", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0);
        playUntilHeStands(helper, patch, hit);
        patch.preTick();
        boolean stood = stands(patch);
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.BREAD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        boolean eats = player.isUsingItem();
        patch.preTick();
        boolean over = !plays(patch, hit);
        player.stopUsingItem();
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
        SorceryPlayers.get(player).reset();
        helper.assertTrue(stood && eats && over, "stood " + stood + ", eats " + eats + ", the pose is over " + over);
        helper.succeed();
    }
}
