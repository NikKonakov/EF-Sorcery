package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FeetOnTheFloor;
import com.sorcery.epicfightsorcery.fist.SeriesHit;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the pose in which a fighter stands between two hits of a series ({@link SeriesHit}). They
 * run in the real dedicated server of the "server-start" check. A step, a jump and another player's block end
 * the pose on a client only; that, and how it looks, shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "seriesposegametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class SeriesPoseGameTests {

    private SeriesPoseGameTests() {
    }

    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;
    private static final float TICKS_PER_SECOND = 20.0F;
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

    private static boolean plays(ServerPlayerPatch patch, AnimationAccessor<ComboAttackAnimation> hit) {
        return hit.registryName().equals(playing(patch).getRealAnimation().registryName());
    }

    /** The clip stands: it moved by less than a hundredth of a tick. */
    private static boolean stands(ServerPlayerPatch patch) {
        float moved = playing(patch).getElapsedTime() - playing(patch).getPrevElapsedTime();
        return moved > 0.0F && moved < 0.0005F;
    }

    /** Plays the hit until he stands. */
    private static void playUntilHeStands(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<ComboAttackAnimation> hit) {
        patch.playAnimationInstantly(hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit) && !stands(patch); tick++) {
            patch.preTick();
        }
        helper.assertTrue(plays(patch, hit) && stands(patch), hit.registryName() + ": he never stood");
    }

    private static Pose poseNow(ServerPlayerPatch patch, AnimationAccessor<ComboAttackAnimation> hit) {
        return hit.get().getPoseByTime(patch, playing(patch).getElapsedTime(), 1.0F);
    }

    /** The first joint that is not where it was, or null. */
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

    /**
     * After hits 1 to 3 of every style he stands still, on both feet, from the moment the next hit may start
     * (Todo's third and Mahito's kick a little later) until the series is about to be forgotten. All that time
     * he can punch and use skills, and nothing takes him for busy. After the last hit nothing stands.
     */
    @GameTest(template = "empty")
    public static void heStandsInTheStruckPoseWhileTheSeriesCanGoOn(GameTestHelper helper) {
        float window = SorceryConfig.STYLE_SERIES_POSE_SECONDS.get().floatValue() * TICKS_PER_SECOND;
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_series_pose", style);
            List<AnimationAccessor<ComboAttackAnimation>> combo = SorceryStyleHits.of(style).combo();
            for (int index = 0; index < combo.size(); index++) {
                AnimationAccessor<ComboAttackAnimation> hit = combo.get(index);
                String name = hit.registryName().getPath();
                int freeAfter = -1;
                int stood = 0;
                int stoodLast = -1;
                boolean alwaysFree = true;
                Pose settled = null;
                String moved = null;
                patch.playAnimationInstantly(hit);
                int tick = 0;
                for (; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit); tick++) {
                    EntityState state = patch.getEntityState();
                    if (freeAfter < 0 && tick > 0 && state.canBasicAttack()) {
                        freeAfter = tick;
                    }
                    if (tick > 0 && stands(patch)) {
                        stood++;
                        stoodLast = tick;
                        alwaysFree &= state.canBasicAttack() && state.canUseSkill() && !state.inaction();
                        // The foot has 0.15 s to come down.
                        if (stood == 5) {
                            settled = poseNow(patch, hit);
                        } else if (settled != null && moved == null) {
                            moved = moved(settled, poseNow(patch, hit));
                        }
                    }
                    patch.preTick();
                }
                if (tick == MORE_TICKS_THAN_ANY_CLIP) {
                    wrong.add(name + " never ended");
                } else if (index == combo.size() - 1) {
                    if (stood > 0) {
                        wrong.add(name + " is the last hit and stood for " + stood + " ticks");
                    }
                } else if (settled == null || Math.abs(stoodLast - freeAfter - window) > 2.0F) {
                    wrong.add(name + ": the next hit could start at tick " + freeAfter + ", he stood until " + stoodLast);
                } else if (!alwaysFree || moved != null) {
                    wrong.add(name + ": free all the time " + alwaysFree + ", moved: " + moved);
                } else {
                    float right = FeetOnTheFloor.height(settled, patch.getArmature(), "Leg_R");
                    float left = FeetOnTheFloor.height(settled, patch.getArmature(), "Leg_L");
                    if (Math.max(right, left) > ON_THE_FLOOR) {
                        wrong.add(name + ": the feet are at " + right + " and " + left);
                    }
                }
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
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
     * What the pose promises is true: a punch in its last moment is the next one of the series. A good while
     * after it the series begins anew.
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
                for (int tick = 0; !inTime && tick < TICKS_PER_SECOND; tick++) {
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
        AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0);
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
        AnimationAccessor<ComboAttackAnimation> hit = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().get(0);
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
