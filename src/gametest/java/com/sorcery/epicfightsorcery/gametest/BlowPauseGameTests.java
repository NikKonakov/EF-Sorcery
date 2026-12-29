package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.BlowPause;
import com.sorcery.epicfightsorcery.combat.fist.BodySettles;
import com.sorcery.epicfightsorcery.combat.fist.FeetOnTheFloor;
import com.sorcery.epicfightsorcery.combat.fist.PauseMotion;
import com.sorcery.epicfightsorcery.combat.fist.SeriesEnd;
import com.sorcery.epicfightsorcery.combat.fist.SprintHit;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialSlot;
import com.sorcery.epicfightsorcery.combat.special.StyleSpecialSkill;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryFightingStyles;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.ComboAttackAnimation;
import yesman.epicfight.api.animation.types.EntityState;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.asset.JsonAssetLoader;
import yesman.epicfight.api.model.Armature;
import yesman.epicfight.api.utils.math.OpenMatrix4f;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the pause after a blow ({@link BlowPause}). They run in the real dedicated server of the
 * "server-start" check. A jump, a push and another player's block end the pause on a client only, and only a
 * client has movement keys; that, and how it looks, shows only in the game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "blowpausegametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class BlowPauseGameTests {

    private BlowPauseGameTests() {
    }

    private static final int MORE_TICKS_THAN_ANY_CLIP = 60;
    /** Ticks a click is on its way, a quarter of a second. */
    private static final int SLOW_CONNECTION = 5;
    private static final float TICKS_PER_SECOND = 20.0F;
    /** The author's word: half a second after every ordinary hit. A tick is 0.05 s. */
    private static final float SHORTEST_PAUSE = 0.45F;
    private static final float LONGEST_PAUSE = 0.60F;
    /** Blocks. Less than half a pixel of the player's skin. */
    private static final float ON_THE_FLOOR = 0.03F;
    /** Blocks from the knee to the middle of the sole. */
    private static final double SOLE = 0.386;

    private static ServerPlayerPatch fighter(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setFightingStyle(style);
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
        SpecialMoveGameTests.withoutTheRoll(() -> {
            patch.playAnimationInstantly(hit);
            for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit) && !stands(patch); tick++) {
                patch.preTick();
            }
            return null;
        });
        helper.assertTrue(plays(patch, hit) && stands(patch), hit.registryName() + ": he never stood");
    }

    /** The same, and until the clip lets him do something else. */
    private static void playUntilHeIsFree(GameTestHelper helper, ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        playUntilHeStands(helper, patch, hit);
        for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && !patch.getEntityState().canBasicAttack(); tick++) {
            patch.preTick();
        }
        helper.assertTrue(BlowPause.isStandingFree(patch), hit.registryName() + ": the pose was over before he was free");
    }

    /**
     * How high the higher foot is above the floor in the pause, in blocks: as he comes to stand, while his knees
     * give and when he has gathered himself. A leg that is held up on purpose does not count while the other foot
     * stands. A dedicated server loads only the joints on the way to the striking
     * limb, so the whole drawing is read here as a client reads it.
     */
    private static float higherFoot(AnimationAccessor<? extends AttackAnimation> hit) {
        FightingStyle style = PauseMotion.styleOf(hit.registryName().getPath());
        Armature body = hit.get().getArmature().get();
        Pose stance = wholePose(SorceryFightingStyles.living(style).idle(), 0.0F);
        float highest = Float.NEGATIVE_INFINITY;
        for (float stood : new float[] {0.0F, 0.1F, 0.6F}) {
            Pose drawn = wholePose(hit, BlowPause.of(hit.get()).orElseThrow().standsAt());
            if (!BodySettles.isWhole(drawn) || !BodySettles.isWhole(stance)) {
                return Float.NaN;
            }
            BodySettles.Blow struck = BodySettles.blow(drawn, body);
            FeetOnTheFloor.plant(drawn, body, 1.0F);
            BodySettles.settle(drawn, stance, body, struck, style, stood, 1.0F);
            float right = FeetOnTheFloor.height(drawn, body, "Leg_R");
            float left = FeetOnTheFloor.height(drawn, body, "Leg_L");
            boolean oneIsHeldUp = Math.max(right, left) >= FeetOnTheFloor.ON_PURPOSE;
            highest = Math.max(highest, oneIsHeldUp ? Math.min(right, left) : Math.max(right, left));
        }
        return highest;
    }

    private static Pose wholePose(AnimationAccessor<? extends StaticAnimation> clip, float seconds) {
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID,
            "animmodels/animations/" + clip.registryName().getPath() + ".json");
        return new JsonAssetLoader((ResourceManager) null, file).loadAllJointsClipForAnimation(clip.get()).getPoseInTime(seconds);
    }

    /** What one hit did, tick by tick, on the server. */
    private static String faultsOf(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        List<String> faults = new ArrayList<>();
        int stood = 0;
        int stoodFree = 0;
        boolean free = true;
        boolean busyOnTheWayBack = true;
        int legsWait = 0;
        patch.playAnimationInstantly(hit);
        int tick = 0;
        for (; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit); tick++) {
            EntityState state = patch.getEntityState();
            if (tick > 0 && stands(patch)) {
                stood++;
                legsWait += BlowPause.holdsTheLegs(patch) || state.movementLocked() ? 1 : 0;
                if (state.canBasicAttack()) {
                    stoodFree++;
                }
                free &= stoodFree == 0 || state.canBasicAttack() && state.canUseSkill() && !state.inaction() && !state.movementLocked()
                    && !state.turningLocked();
            } else if (stood > 0) {
                busyOnTheWayBack &= state.inaction() && !BlowPause.holdsTheLegs(patch);
            }
            patch.preTick();
        }
        float seconds = stood / TICKS_PER_SECOND;
        if (tick == MORE_TICKS_THAN_ANY_CLIP) {
            faults.add("never ended");
        }
        // Out of a sprint he first has to wait: such a hit opens no series at once.
        float rest = hit.get() instanceof SprintHit ? SorceryConfig.STYLE.sprintNextHitSeconds.get().floatValue() : 0.0F;
        if (seconds < SHORTEST_PAUSE || seconds > LONGEST_PAUSE + rest) {
            faults.add("stood for " + seconds + " s");
        }
        // The last hit of a series costs him the first part of the pose (SeriesEndGameTests).
        int costs = hit.get() instanceof SeriesEnd ? Math.round(SorceryConfig.STYLE.seriesEndlagSeconds.get().floatValue() * TICKS_PER_SECOND) : 0;
        if (!free || stoodFree < (stood - costs) / 2) {
            faults.add("of " + stood + " ticks he was free in " + stoodFree + ", all the time: " + free);
        }
        if (!busyOnTheWayBack) {
            faults.add("on the way back he does not go with the clip");
        }
        // On the last tick the clock has reached the end of the pause, and the legs are free.
        if (legsWait < stood - 1) {
            faults.add("a movement key waits only " + legsWait + " of " + stood + " ticks");
        }
        float foot = higherFoot(hit);
        if (!(foot <= ON_THE_FLOOR)) {
            faults.add("a foot is " + foot + " blocks above the floor");
        }
        return faults.isEmpty() ? "" : hit.registryName().getPath() + ": " + String.join(", ", faults);
    }

    /**
     * After each of the 24 hits he stands still, on both feet or on the one that did not kick, for half a second of real time at the style's
     * own speed. All that time he can punch, use skills and turn, from the moment he could have done so
     * without the pause, and a held movement key waits. Only the hit out of a sprint and the last one of a series keep him longer.
     */
    @GameTest(template = "empty")
    public static void everyHitEndsInAPauseOfHalfASecond(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int hits = 0;
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pause_length", style);
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                hits++;
                String faults = SpecialMoveGameTests.withoutTheRoll(() -> faultsOf(patch, hit));
                if (!faults.isEmpty()) {
                    wrong.add(faults);
                }
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
        }
        helper.assertTrue(hits == 24 && wrong.isEmpty(), hits + " hits: " + String.join("; ", wrong));
        helper.succeed();
    }

    /** The side kick of the plain style stays out in the pause, he stands on one leg. The foot sinks a little, no more. */
    @GameTest(template = "empty")
    public static void aKickStaysOutWhileHeStands(GameTestHelper helper) {
        AnimationAccessor<? extends AttackAnimation> kick = SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getLast();
        Armature body = kick.get().getArmature().get();
        Pose stance = wholePose(SorceryFightingStyles.living(FightingStyle.DIVERGENT).idle(), 0.0F);
        float stands = BlowPause.of(kick.get()).orElseThrow().standsAt();
        float drawn = FeetOnTheFloor.height(wholePose(kick, stands), body, "Leg_L");
        double out = footFromTheOther(wholePose(kick, stands), body);
        List<String> wrong = new ArrayList<>();
        for (float stood : new float[] {0.05F, 0.15F, 0.3F, 0.5F}) {
            Pose pose = wholePose(kick, stands);
            BodySettles.settle(pose, stance, body, BodySettles.blow(pose, body), FightingStyle.DIVERGENT, stood, 1.0F);
            float now = FeetOnTheFloor.height(pose, body, "Leg_L");
            if (!(Math.abs(now - drawn) < 0.15F)) {
                wrong.add("after " + stood + " s the foot is " + now + " blocks up, drawn " + drawn);
            }
            double stillOut = footFromTheOther(pose, body);
            if (!(stillOut > out * 0.9)) {
                wrong.add("after " + stood + " s the foot is " + stillOut + " blocks out, drawn " + out);
            }
            if (!(FeetOnTheFloor.height(pose, body, "Leg_R") <= ON_THE_FLOOR)) {
                wrong.add("after " + stood + " s the other foot is off the floor");
            }
        }
        helper.assertTrue(drawn > 0.5F && wrong.isEmpty(), "drawn " + drawn + "; " + String.join("; ", wrong));
        helper.succeed();
    }

    /** Blocks along the floor from the foot he stands on to the one he kicks with. */
    private static double footFromTheOther(Pose pose, Armature body) {
        OpenMatrix4f kicks = body.getBoundTransformFor(pose, body.searchJointByName("Leg_L"));
        OpenMatrix4f stands = body.getBoundTransformFor(pose, body.searchJointByName("Leg_R"));
        return Math.hypot(kicks.m30 - stands.m30 + SOLE * (kicks.m10 - stands.m10), kicks.m32 - stands.m32 + SOLE * (kicks.m12 - stands.m12));
    }

    /** The weight runs on into the blow: right after it the chest is further forward than drawn, and leaning on means forward. */
    @GameTest(template = "empty")
    public static void theChestLeansOnWithTheBlow(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(style).combo().getFirst();
            Armature body = hit.get().getArmature().get();
            Pose stance = wholePose(SorceryFightingStyles.living(style).idle(), 0.0F);
            float stands = BlowPause.of(hit.get()).orElseThrow().standsAt();
            float drawn = chestForward(wholePose(hit, stands), stance, body);
            Pose on = wholePose(hit, stands);
            BodySettles.leanOn(on, 5.0F);
            Pose back = wholePose(hit, stands);
            BodySettles.leanOn(back, -5.0F);
            Pose settled = wholePose(hit, stands);
            BodySettles.settle(settled, stance, body, BodySettles.blow(settled, body), style, 0.1F, 1.0F);
            if (!(chestForward(on, stance, body) > drawn && chestForward(back, stance, body) < drawn && chestForward(settled, stance, body) > drawn)) {
                wrong.add(style + ": drawn " + drawn + ", leaning on " + chestForward(on, stance, body) + ", back " + chestForward(back, stance, body)
                    + ", in the pause " + chestForward(settled, stance, body));
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** How far the chest leans to where he looks in his stance: 0 upright, 1 lying on his face. */
    private static float chestForward(Pose pose, Pose stance, Armature body) {
        OpenMatrix4f head = body.getBoundTransformFor(stance, body.searchJointByName("Head"));
        OpenMatrix4f chest = body.getBoundTransformFor(pose, body.searchJointByName("Chest"));
        return -(chest.m10 * head.m20 + chest.m12 * head.m22) / (float) Math.hypot(head.m20, head.m22);
    }

    /**
     * The first Black Flash can come with any hit. Its clip then stands with the picture, in the blow as well as in the pause, no skill
     * begins, and afterwards it goes on from the same moment: the picture must not jump to where the arm would have been.
     */
    @GameTest(template = "empty")
    public static void everyHitWaitsForThePictureOfABlackFlash(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_flash_stands", style);
            ServerPlayer player = patch.getOriginal();
            SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
            dodge.setSkill(null);
            helper.assertTrue(dodge.setSkill(EpicFightSkills.ROLL.get()), "the stand-in player cannot learn to roll");
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                patch.setStamina(patch.getMaxStamina());
                SpecialMoveGameTests.withoutTheRoll(() -> {
                    patch.playAnimationInstantly(hit);
                    for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit)
                            && playing(patch).getElapsedTime() < hit.get().phases[0].contact; tick++) {
                        patch.preTick();
                    }
                    return null;
                });
                String inTheBlow = faultsOfTheStand(patch, hit, dodge);
                playUntilHeIsFree(helper, patch, hit);
                String inThePause = faultsOfTheStand(patch, hit, dodge);
                if (!inTheBlow.isEmpty() || !inThePause.isEmpty()) {
                    wrong.add(hit.registryName().getPath() + ": in the blow " + inTheBlow + ", in the pause " + inThePause);
                }
            }
            player.setData(SorceryAttachments.FLASH_HOLD, FlashHold.NONE);
            dodge.setSkill(null);
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static String faultsOfTheStand(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit, SkillContainer dodge) {
        ServerPlayer player = patch.getOriginal();
        float before = playing(patch).getElapsedTime();
        FlashHold hold = FlashHold.begins(player, 0.8F, true, 0.0F);
        player.setData(SorceryAttachments.FLASH_HOLD, hold);
        for (int tick = 0; tick < 16; tick++) {
            patch.preTick();
        }
        float after = playing(patch).getElapsedTime();
        CompoundTag forward = new CompoundTag();
        forward.putInt("direction", 0);
        forward.putFloat("yRot", 0.0F);
        boolean dodged = dodge.requestCasting(patch, forward);
        player.setData(SorceryAttachments.FLASH_HOLD, hold.isOverAt(player.level().getGameTime()));
        patch.preTick();
        float moved = playing(patch).getElapsedTime() - after;
        return plays(patch, hit) && before == after && !dodged && moved > 0.0F && moved < 0.2F ? ""
            : "it went from " + before + " to " + after + " while it should stand, then on by " + moved + ", dodged: " + dodged;
    }

    /** A dodge starts at once out of the pause of every hit. */
    @GameTest(template = "empty")
    public static void aDodgeStartsOutOfEveryPause(GameTestHelper helper) {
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

    /** Out of a sprint a block may go up right after the contact, but tapping it does not bring the next hit any sooner. */
    @GameTest(template = "empty")
    public static void aTappedBlockDoesNotCutTheRestAfterASprintHit(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_sprint_rest", style);
            AnimationAccessor<? extends AttackAnimation> hit = SorceryStyleHits.of(style).sprint();
            SorcererSkills.settle(patch.getOriginal());
            patch.setStamina(patch.getMaxStamina());
            playUntilHeStands(helper, patch, hit);
            patch.preTick();
            boolean up = patch.getSkill(SkillSlots.GUARD).requestHold(patch, null) && patch.isHoldingAny();
            patch.preTick();
            patch.resetHolding();
            patch.preTick();
            boolean free = patch.getEntityState().canBasicAttack();
            if (!up || free || !plays(patch, hit)) {
                wrong.add(style.id() + ": block up " + up + ", free to punch " + free + ", plays " + playing(patch).getRealAnimation().registryName());
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
            SorcererSkills.settle(patch.getOriginal());
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * An attack can be broken off in its wind-up, before it goes through. So nobody stops an ordinary hit while its blow
     * is under way, from the moment its window opens until it closes, and before and after that anybody does ({@code combat/special/Protection}).
     */
    @GameTest(template = "empty")
    public static void anOrdinaryBlowThatIsUnderWayIsNotBrokenOff(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        int[] held = {0};
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_blow_under_way", style);
            for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                List<Integer> firm = new ArrayList<>();
                List<Integer> underWay = new ArrayList<>();
                SpecialMoveGameTests.withoutTheRoll(() -> {
                    patch.playAnimationInstantly(hit);
                    for (int tick = 0; tick < MORE_TICKS_THAN_ANY_CLIP; tick++) {
                        patch.preTick();
                        if (!plays(patch, hit)) {
                            break;
                        }
                        float time = playing(patch).getElapsedTime();
                        AttackAnimation.Phase blow = hit.get().getPhaseByTime(time);
                        if (time >= blow.preDelay && time < blow.contact) {
                            underWay.add(tick);
                        }
                        if (!SpecialMoveGameTests.stunsHim(patch)) {
                            firm.add(tick);
                        }
                    }
                    return null;
                });
                held[0] += firm.size();
                if (!firm.equals(underWay)) {
                    wrong.add(hit.registryName().getPath() + ": no stun in the ticks " + firm + ", the blow was under way in " + underWay);
                }
            }
            SorceryPlayers.get(patch.getOriginal()).reset();
        }
        helper.assertTrue(wrong.isEmpty() && held[0] > 0, "in " + held[0] + " ticks of all hits he could not be stunned; " + String.join("; ", wrong));
        helper.succeed();
    }

    /** A block goes up at once out of the pause of every hit, ends it, and stops a blow in that very tick. */
    @GameTest(template = "empty")
    public static void aBlockStandsOutOfEveryPause(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pose_block", style);
            ServerPlayer player = patch.getOriginal();
            SorceryData data = SorceryPlayers.get(player);
            data.unlockCeStep(CeStep.CE_GUARD);
            SorcererSkills.settle(player);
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
                boolean poseIsOver = !plays(patch, hit) || !BlowPause.isStandingFree(patch);
                if (!up || !stopped || !poseIsOver) {
                    wrong.add(hit.registryName().getPath() + ": up " + up + ", stopped the blow " + stopped + ", the pose is over " + poseIsOver);
                }
                patch.resetHolding();
            }
            zombie.discard();
            data.reset();
            SorcererSkills.settle(player);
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
    public static void thePauseNeverOutlastsTheSeries(GameTestHelper helper) {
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

    /**
     * The two ways out of the pause: go on with the series, or end it with a
     * special. The special really begins, out of every hit of every style, already at the first step. Before
     * the hit window has closed nothing may follow. The Brawler's slow special comes from neutral only, so out of his series he asks for his
     * counter with "sneak": it needs nobody, and the blow to the side goes round somebody.
     */
    @GameTest(template = "empty")
    public static void aSpecialEndsTheSeriesOutOfEveryPauseAtEveryStep(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pause_special", style);
            SorceryData data = SorceryPlayers.get(patch.getOriginal());
            SpecialSlot.settle(patch.getOriginal());
            for (StyleStep step : StyleStep.values()) {
                data.setStyleStep(step);
                for (AnimationAccessor<? extends AttackAnimation> hit : SorceryStyleHits.of(style).inEpicFightsOrder()) {
                    SkillContainer key = patch.getSkill(SkillSlots.WEAPON_INNATE);
                    boolean sneaks = style == FightingStyle.STEP_IN && SorceryStyleHits.of(style).combo().contains(hit);
                    CompoundTag held = new CompoundTag();
                    held.putInt(StyleSpecialSkill.HELD, (sneaks ? ChaseRules.Held.SNEAK : ChaseRules.Held.NONE).ordinal());
                    // The cooldown of the special is not asked here (SpecialCooldownGameTests).
                    SpecialCooldowns.clear(patch.getOriginal());
                    patch.playAnimationInstantly(hit);
                    patch.preTick();
                    boolean early = key.requestCasting(patch, held);
                    playUntilHeIsFree(helper, patch, hit);
                    boolean cast = key.requestCasting(patch, held);
                    // No hit has landed, so this is the special from standing, and at Lag Base has none.
                    boolean hasOne = style != FightingStyle.DIVERGENT || step.isAtLeast(StyleStep.ECHO);
                    if (early || cast != hasOne || plays(patch, hit) == hasOne) {
                        wrong.add(hit.registryName().getPath() + " at " + step + ": in the middle of the hit " + early + ", in the pause " + cast
                            + ", now plays " + playing(patch).getRealAnimation().registryName());
                    }
                }
            }
            data.reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * Somebody who jumps or walks off an edge after a ground hit is no longer standing there: on the server the
     * pause runs on and ends in time, or the series and Folding's leap would stay open as long as he falls. After
     * the attack in the air he comes down in the pose, and what is left of the half second counts from the landing.
     */
    @GameTest(template = "empty")
    public static void onlyTheAttackInTheAirWaitsForTheLanding(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            ServerPlayerPatch patch = fighter(helper, "sorcery_test_pause_air", style);
            ServerPlayer player = patch.getOriginal();
            SorceryStyleHits.Hits hits = SorceryStyleHits.of(style);
            for (AnimationAccessor<ComboAttackAnimation> hit : hits.combo()) {
                playUntilHeStands(helper, patch, hit);
                player.setOnGround(false);
                float seconds = secondsHeStands(patch, hit);
                if (seconds > LONGEST_PAUSE) {
                    wrong.add(hit.registryName().getPath() + ": off the floor he stands for " + seconds + " s");
                }
                player.setOnGround(true);
            }
            player.setOnGround(false);
            patch.playAnimationInstantly(hits.air());
            // Longer than any of these clips lasts without the floor to wait for.
            for (int tick = 0; tick < 2 * MORE_TICKS_THAN_ANY_CLIP; tick++) {
                patch.preTick();
            }
            boolean waited = BlowPause.isStandingFree(patch);
            player.setOnGround(true);
            float seconds = secondsHeStands(patch, hits.air());
            // What he stood before he was free is over already: at most 0.2 s of the half second.
            if (!waited || seconds < SHORTEST_PAUSE - 0.2F || seconds > LONGEST_PAUSE) {
                wrong.add(hits.air().registryName().getPath() + ": waits for the floor " + waited + ", then stands for " + seconds + " s");
            }
            SorceryPlayers.get(player).reset();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static float secondsHeStands(ServerPlayerPatch patch, AnimationAccessor<? extends AttackAnimation> hit) {
        int stood = 0;
        while (stood < 2 * MORE_TICKS_THAN_ANY_CLIP && plays(patch, hit) && BlowPause.isStandingFree(patch)) {
            patch.preTick();
            stood++;
        }
        return stood / TICKS_PER_SECOND;
    }

    /** Whoever eats does not stand with his fist out: the arms would be drawn in the pose while the hand is at the mouth. */
    @GameTest(template = "empty")
    public static void busyHandsEndThePause(GameTestHelper helper) {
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
