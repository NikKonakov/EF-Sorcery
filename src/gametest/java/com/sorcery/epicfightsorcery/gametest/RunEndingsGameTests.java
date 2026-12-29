package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.RunEndings;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the endings of the four specials out of a run ({@link RunEndings}): the new ones with the longer miss, and those of before behind the switch of the
 * test menu. How they look is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RunEndingsGameTests {

    private RunEndingsGameTests() {}

    private static final float TICK = 0.05F;

    /** A special out of a run and the clip of its miss. */
    private enum Run {
        BASE(FightingStyle.DIVERGENT, SpecialMove.FLYING_KICK, SpecialPhases.FLYING_KICK, SorcerySpecials.FLYING_KICK_MISS),
        BRAWLER(FightingStyle.STEP_IN, SpecialMove.SLIDE, SpecialPhases.SLIDE, SorcerySpecials.SLIDE_MISS),
        POWERHOUSE(FightingStyle.BRACED, SpecialMove.DROPKICK, SpecialPhases.DROPKICK, SorcerySpecials.DROPKICK_MISS),
        TRICKSTER(FightingStyle.FOLDING, SpecialMove.CHASE_START, SpecialPhases.CHASE_RUN, SorcerySpecials.CHASE_RUN_MISS);

        private final FightingStyle style;
        private final SpecialMove move;
        private final SpecialPhases phases;
        private final AnimationAccessor<MissAnimation> miss;

        Run(FightingStyle style, SpecialMove move, SpecialPhases phases, AnimationAccessor<MissAnimation> miss) {
            this.style = style;
            this.move = move;
            this.phases = phases;
            this.miss = miss;
        }

        private AnimationAccessor<MissAnimation> missOfBefore() {
            return SpecialClips.asBefore(new SpecialClips.Miss(miss, 0.0F)).clip();
        }
    }

    /** What the ending of a miss came to: ticks in which it held him, and the moment of the clip in which it let him go. */
    private record Open(int ticks, float letsGoAt, boolean otherClip) {}

    /** He runs into nothing. */
    private static Open misses(GameTestHelper helper, Run run, boolean asBefore) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_run_endings", run.style);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        AnimationAccessor<MissAnimation> meant = asBefore ? run.missOfBefore() : run.miss;
        AnimationAccessor<MissAnimation> other = asBefore ? run.miss : run.missOfBefore();
        int ticks = 0;
        float letsGoAt = -1.0F;
        boolean otherClip = false;
        if (asBefore) {
            RunEndings.toggleForTest(player);
        }
        try {
            if (run == Run.TRICKSTER) {
                ChaseGameTests.beginsTheChaseOutOfARun(patch);
            } else {
                patch.preTick();
                SpecialMoves.start(patch, run.move);
            }
            for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE && letsGoAt < 0.0F; tick++) {
                patch.preTick();
                SpecialMoves.tick(patch);
                otherClip |= SpecialMoveGameTests.plays(patch, other);
                if (SpecialMoveGameTests.plays(patch, meant)) {
                    AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                    if (patch.getEntityState().canUseSkill()) {
                        letsGoAt = playing.getElapsedTime();
                    } else {
                        ticks++;
                    }
                }
            }
        } finally {
            if (asBefore) {
                RunEndings.toggleForTest(player);
            }
            player.setSprinting(false);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SorceryPlayers.get(player).reset();
        }
        return new Open(ticks, letsGoAt, otherClip);
    }

    /** The new ending holds him for the endlag of the move and the longer time on top, at the speed it was drawn with, and the number of the test menu changes only that. */
    @GameTest(template = "empty")
    public static void aMissOutOfARunIsLongerByTheSetting(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.runMissLongerSeconds.get();
        try {
            for (Run run : Run.values()) {
                for (double longer : new double[] {0.0, 0.5}) {
                    SorceryConfig.SPECIAL.runMissLongerSeconds.set(longer);
                    float wanted = SorceryConfig.SPECIAL.lengths(run.phases).endlagMiss() + (float) longer;
                    Open open = misses(helper, run, false);
                    if (open.otherClip() || Math.abs(open.ticks() * TICK - wanted) > 2.0F * TICK || Math.abs(open.letsGoAt() - wanted) > 2.0F * TICK) {
                        wrong.add(run + ", longer by " + longer + ": " + open + ", meant were " + wanted + " s");
                    }
                }
            }
        } finally {
            SorceryConfig.SPECIAL.runMissLongerSeconds.set(usual);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** With the switch off the old clip plays, and it knows nothing of the longer time. */
    @GameTest(template = "empty")
    public static void theEndingsOfBeforeKeepTheirOldMiss(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.runMissLongerSeconds.get();
        SorceryConfig.SPECIAL.runMissLongerSeconds.set(1.0);
        try {
            for (Run run : Run.values()) {
                float wanted = SorceryConfig.SPECIAL.lengths(run.phases).endlagMiss();
                Open open = misses(helper, run, true);
                if (open.otherClip() || Math.abs(open.ticks() * TICK - wanted) > 2.0F * TICK) {
                    wrong.add(run + ": " + open + ", meant were " + wanted + " s");
                }
            }
        } finally {
            SorceryConfig.SPECIAL.runMissLongerSeconds.set(usual);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * A clip whose last part, or for the run after the roll whose first part, has two drawings.
     *
     * @param differs a moment in which the hips are turned another way, the only thing a dedicated server knows of the picture
     * @param same    a moment that has one drawing only
     */
    private record Drawn(AnimationAccessor<SpecialAnimation> clip, float differs, float same) {}

    /** With the switch off the picture after a hit is the old one, and everything before the landing stays. */
    @GameTest(template = "empty")
    public static void afterAHitTheSwitchChangesOnlyThePicturesOfTheEnding(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_run_endings_hit", FightingStyle.DIVERGENT);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        List<Drawn> all = new ArrayList<>(List.of(new Drawn(SorcerySpecials.FLYING_KICK, 1.90F, 1.05F), new Drawn(SorcerySpecials.SLIDE_KICK, 0.63F, 0.30F),
            new Drawn(SorcerySpecials.DROPKICK, 1.80F, 1.45F), new Drawn(SorcerySpecials.DROPKICK_CHASE, 0.0F, 0.60F), new Drawn(SorcerySpecials.CHASE_RUN, 1.33F, 0.75F),
            new Drawn(SorcerySpecials.CHASE_RUN_OVER, 1.51F, 1.00F)));
        SpecialClips.nearOf(SpecialPhases.FLYING_KICK).forEach(near -> all.add(new Drawn(near, 1.90F, 1.05F)));
        SpecialClips.nearOf(SpecialPhases.DROPKICK).forEach(near -> all.add(new Drawn(near, 1.80F, 1.45F)));
        SpecialClips.nearOf(SpecialPhases.CHASE_RUN).forEach(near -> all.add(new Drawn(near, 1.33F, 0.75F)));
        List<String> wrong = new ArrayList<>();
        for (Drawn drawn : all) {
            SpecialAnimation clip = drawn.clip().get();
            Pose differs = clip.getPoseByTime(patch, drawn.differs(), 1.0F);
            Pose same = clip.getPoseByTime(patch, drawn.same(), 1.0F);
            RunEndings.toggleForTest(player);
            try {
                float ending = StanceEntryGameTests.turned(differs, clip.getPoseByTime(patch, drawn.differs(), 1.0F));
                float before = StanceEntryGameTests.turned(same, clip.getPoseByTime(patch, drawn.same(), 1.0F));
                if (ending < 1.2F || before > 0.6F) {
                    wrong.add(drawn.clip().registryName() + ": the hips are " + ending + " degrees apart in the ending and " + before + " elsewhere");
                }
            } finally {
                RunEndings.toggleForTest(player);
            }
        }
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
