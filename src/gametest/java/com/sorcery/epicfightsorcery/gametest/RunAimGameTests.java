package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.RUNWAY;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.RamFromAfar;
import com.sorcery.epicfightsorcery.combat.fist.RunAim;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightSkillDataKeys;
import yesman.epicfight.registry.entries.EpicFightSkills;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the ordinary hit out of a run that aims by itself ({@link RunAim}). The player looks straight along the runway in all of them. How the turn
 * looks is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RunAimGameTests {

    private RunAimGameTests() {
    }

    /** Less than this is no turn, in degrees. */
    private static final float STRAIGHT = 1.0F;
    /** Blocks it has gone in two ticks and a little more: the blow came at once, and the direction stands so shortly before it. */
    private static final double AT_ONCE = 2.5 * StyleHitGameTests.MOB_WALKS;

    private static ServerPlayerPatch runner(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, name, style);
        player.setYRot(0.0F);
        SpecialMoveGameTests.runway(helper, Blocks.STONE, 8, null);
        return SpecialMoveGameTests.patchOf(helper, player);
    }

    private static void leave(GameTestHelper helper, ServerPlayerPatch patch) {
        SpecialMoveGameTests.runway(helper, Blocks.AIR, 8, null);
        SorceryPlayers.get(patch.getOriginal()).reset();
    }

    private static Mob stands(GameTestHelper helper, EntityType<? extends Mob> type, Vec3 place) {
        Mob mob = SpecialMoveGameTests.put(helper, type, 0.0);
        mob.setNoAi(true);
        mob.setPos(RUNWAY.add(place));
        mob.setOldPosAndRot();
        return mob;
    }

    /** Where somebody stands so many blocks away and so many degrees beside the look; more than 0 is to the player's right. */
    private static Vec3 at(double blocks, double degrees) {
        // Yaw 0 looks along +z, and a yaw goes clockwise: his right is -x.
        return new Vec3(-Math.sin(Math.toRadians(degrees)) * blocks, 0.0, Math.cos(Math.toRadians(degrees)) * blocks);
    }

    /** Runs and strikes. Answers the yaw of the body when the limb is out. */
    private static float facesAtTheBlow(ServerPlayerPatch patch, FightingStyle style, @Nullable Runnable eachTick) {
        float strikes = SorceryStyleHits.of(style).sprint().get().phases[0].preDelay;
        float[] yaw = {0.0F};
        StyleHitGameTests.charge(patch, style, clipTime -> {
            if (clipTime <= strikes) {
                yaw[0] = Mth.wrapDegrees(patch.getYRot());
            }
            if (eachTick != null) {
                eachTick.run();
            }
        });
        return yaw[0];
    }

    /** The author's case: he runs at a skeleton and presses, and it goes to the side meanwhile. */
    @GameTest(template = "empty")
    public static void aSkeletonThatStepsAsideIsHit(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_run_aim", FightingStyle.DIVERGENT);
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryPlayers.get(patch.getOriginal()).setFightingStyle(style);
            for (double away : new double[] {2.0, 3.0, 4.0}) {
                for (double walks : new double[] {StyleHitGameTests.MOB_WALKS, -StyleHitGameTests.MOB_WALKS}) {
                    Mob skeleton = stands(helper, EntityType.SKELETON, new Vec3(0.0, 0.0, away));
                    float yaw = facesAtTheBlow(patch, style, () -> {
                        if (skeleton.getHealth() == skeleton.getMaxHealth()) {
                            skeleton.setOldPosAndRot();
                            skeleton.setPos(skeleton.position().add(walks, 0.0, 0.0));
                        }
                    });
                    // To +x is to his left, and that is a yaw below 0. Who runs into it from close by strikes before it has gone anywhere.
                    boolean hadToTurn = Math.abs(skeleton.getX() - RUNWAY.x) > AT_ONCE;
                    if (skeleton.getHealth() == skeleton.getMaxHealth() || hadToTurn && yaw * walks >= 0.0) {
                        wrong.add(style.id() + ", " + away + " blocks away, walking " + walks + ": hit " + (skeleton.getHealth() < skeleton.getMaxHealth())
                            + ", he faced " + yaw + ", it stood at " + skeleton.position().subtract(RUNWAY));
                    }
                    skeleton.discard();
                }
            }
        }
        leave(helper, patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** A click out of a run. Right in front of somebody the Powerhouse gives his ordinary first hit, and further away the ram; the others always give theirs. */
    @GameTest(template = "empty")
    public static void theRamComesOnlyFromAfar(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_ram_from_afar", FightingStyle.BRACED);
        ServerPlayer player = patch.getOriginal();
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            SorceryPlayers.get(player).setFightingStyle(style);
            boolean rams = style != FightingStyle.BRACED;
            clicksOutOfTheRun(helper, patch, style, new Vec3(0.0, 0.0, 1.8), rams, "somebody right in front of him", wrong);
            clicksOutOfTheRun(helper, patch, style, new Vec3(0.0, 0.0, 4.0), true, "somebody four blocks away", wrong);
            clicksOutOfTheRun(helper, patch, style, null, true, "nobody there", wrong);
        }
        SorceryPlayers.get(player).setFightingStyle(FightingStyle.BRACED);
        RamFromAfar.toggleForTest(player);
        clicksOutOfTheRun(helper, patch, FightingStyle.BRACED, new Vec3(0.0, 0.0, 1.8), true, "the switch is off", wrong);
        RamFromAfar.toggleForTest(player);
        patch.toVanillaMode(false);
        leave(helper, patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void clicksOutOfTheRun(GameTestHelper helper, ServerPlayerPatch patch, FightingStyle style, @Nullable Vec3 enemy, boolean outOfTheRun,
                                          String when, List<String> wrong) {
        ServerPlayer player = patch.getOriginal();
        patch.toEpicFightMode(false);
        SkillContainer punches = patch.getSkill(SkillSlots.COMBO_ATTACKS);
        if (!punches.hasSkill()) {
            punches.setSkill(EpicFightSkills.COMBO_ATTACKS.get());
        }
        punches.getDataManager().setData(EpicFightSkillDataKeys.COMBO_COUNTER, 0);
        patch.playAnimationInstantly(Animations.BIPED_IDLE);
        player.setPos(RUNWAY);
        player.setOnGround(true);
        player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            patch.preTickServer();
            patch.preTick();
        }
        Mob mob = enemy == null ? null : stands(helper, EntityType.HUSK, enemy);
        punches.requestCasting(patch, new CompoundTag());
        SorceryStyleHits.Hits hits = SorceryStyleHits.of(style);
        if (!SpecialMoveGameTests.plays(patch, outOfTheRun ? hits.sprint() : hits.combo().getFirst())) {
            wrong.add(style.id() + ", " + when + ": plays " + patch.getServerAnimator().animationPlayer.getRealAnimation().registryName());
        }
        player.setSprinting(false);
        if (mob != null) {
            mob.discard();
        }
    }

    /** The one nearest to where he looks, though another one stands nearer to him; and the one at the side when he is alone. */
    @GameTest(template = "empty")
    public static void ofSeveralItGoesAtTheOneHeLooksAt(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_run_aim_two", FightingStyle.DIVERGENT);
        Mob near = stands(helper, EntityType.ZOMBIE, at(2.0, -40.0));
        Mob lookedAt = stands(helper, EntityType.HUSK, at(3.5, 12.0));
        float ofTwo = facesAtTheBlow(patch, FightingStyle.DIVERGENT, null);
        boolean rightOne = lookedAt.getHealth() < lookedAt.getMaxHealth() && near.getHealth() == near.getMaxHealth();
        lookedAt.discard();
        float alone = facesAtTheBlow(patch, FightingStyle.DIVERGENT, null);
        boolean metHim = near.getHealth() < near.getMaxHealth();
        near.discard();
        leave(helper, patch);
        // While he runs the angle to somebody at the side grows.
        helper.assertTrue(rightOne && ofTwo > 6.0F && ofTwo < 25.0F, "of two he faced " + ofTwo + " and met the one he looked at: " + rightOne);
        helper.assertTrue(metHim && alone < -30.0F, "at the one beside him he faced " + alone + " and met him: " + metHim);
        helper.succeed();
    }

    /** Somebody at his shoulder, outside of the cone, does not keep him from the one in front. */
    @GameTest(template = "empty")
    public static void oneAtHisShoulderDoesNotStopTheAim(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_run_aim_shoulder", FightingStyle.DIVERGENT);
        Mob beside = stands(helper, EntityType.ZOMBIE, new Vec3(0.75, 0.0, 0.4));
        Mob inFront = stands(helper, EntityType.HUSK, at(3.0, 25.0));
        facesAtTheBlow(patch, FightingStyle.DIVERGENT, null);
        int aimsAt = patch.getOriginal().getData(SorceryAttachments.SPRINT_AIMS_AT);
        int meant = inFront.getId();
        beside.discard();
        inFront.discard();
        leave(helper, patch);
        helper.assertTrue(aimsAt == meant, "he went at " + aimsAt + " and not at the one in front, " + meant);
        helper.succeed();
    }

    /** Outside of the cone, too far away, above him, no enemy, a blow with energy, and the switch: he goes where he looks. */
    @GameTest(template = "empty")
    public static void everythingElseGoesWhereHeLooks(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_run_aim_not", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        List<String> wrong = new ArrayList<>();
        goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 60.0), "somebody at 60 degrees", wrong);
        goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 180.0), "somebody behind him", wrong);
        goesStraight(helper, patch, EntityType.ZOMBIE, at(SorceryConfig.STYLE.sprintAimBlocks.get() + 0.5, 30.0), "somebody too far away", wrong);
        goesStraight(helper, patch, EntityType.VILLAGER, at(2.5, 30.0), "a villager", wrong);
        goesStraight(helper, patch, EntityType.WOLF, at(2.5, 30.0), "a wolf who wants nothing from him", wrong);
        goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 30.0).add(0.0, 2.5, 0.0), "somebody above him", wrong);

        RunAim.toggleForTest(player);
        goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 30.0), "the switch is off", wrong);
        RunAim.toggleForTest(player);

        // Whom he looks at is not aimed at, and the zombie beside that one is not either.
        for (EntityType<? extends Mob> lookedAt : List.of(EntityType.HUSK, EntityType.VILLAGER)) {
            Mob straightAhead = stands(helper, lookedAt, at(5.0, 0.0));
            goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 40.0), "a " + lookedAt.toShortString() + " straight ahead", wrong);
            straightAhead.discard();
        }

        // Last: a press of the key waits for a while.
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.ECHO);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        FocusCharge.setKeyHeld(player, true);
        goesStraight(helper, patch, EntityType.ZOMBIE, at(2.5, 30.0), "a blow with energy", wrong);
        FocusCharge.setKeyHeld(player, false);

        leave(helper, patch);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    private static void goesStraight(GameTestHelper helper, ServerPlayerPatch patch, EntityType<? extends Mob> type, Vec3 place, String who, List<String> wrong) {
        Mob mob = stands(helper, type, place);
        float yaw = facesAtTheBlow(patch, FightingStyle.STEP_IN, null);
        mob.discard();
        if (Math.abs(yaw) > STRAIGHT || patch.getOriginal().getData(SorceryAttachments.SPRINT_AIMS_AT) != RunAim.NOBODY) {
            wrong.add(who + ": he turned to " + yaw);
        }
    }

    /** A special out of a run with an enemy at the side goes on as it did. */
    @GameTest(template = "empty")
    public static void aSpecialOutOfARunDoesNotTurn(GameTestHelper helper) {
        ServerPlayerPatch patch = runner(helper, "sorcery_test_run_aim_special", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        player.setPos(RUNWAY);
        player.setOnGround(true);
        patch.setModelYRot(0.0F, false);
        patch.preTick();
        Mob zombie = stands(helper, EntityType.ZOMBIE, at(3.0, 30.0));
        SpecialMoves.start(patch, SpecialMove.FLYING_KICK);
        boolean runs = SpecialMoves.moveRunning(player).isPresent();
        float furthest = 0.0F;
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && SpecialMoves.moveRunning(player).isPresent(); tick++) {
            patch.preTick();
            furthest = Math.max(furthest, Math.abs(Mth.wrapDegrees(patch.getYRot())));
        }
        zombie.discard();
        leave(helper, patch);
        helper.assertTrue(runs && furthest < STRAIGHT, "the kick began: " + runs + ", he turned by " + furthest);
        helper.succeed();
    }
}
