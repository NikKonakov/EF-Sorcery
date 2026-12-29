package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.MissAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the endings of the four specials out of a run that met nobody: they hold him longer than other misses. How they look is the author's check in game.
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
    }

    /** What the ending of a miss came to: ticks in which it held him, and the moment of the clip in which it let him go. */
    private record Open(int ticks, float letsGoAt) {}

    /** He runs into nothing. */
    private static Open misses(GameTestHelper helper, Run run) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_run_endings", run.style);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        int ticks = 0;
        float letsGoAt = -1.0F;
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
                if (SpecialMoveGameTests.plays(patch, run.miss)) {
                    AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
                    if (patch.getEntityState().canUseSkill()) {
                        letsGoAt = playing.getElapsedTime();
                    } else {
                        ticks++;
                    }
                }
            }
        } finally {
            player.setSprinting(false);
            player.setData(SorceryAttachments.CHASE, new ChaseState());
            SorceryPlayers.get(player).reset();
        }
        return new Open(ticks, letsGoAt);
    }

    /** It holds him for the endlag of the move and the longer time on top, at the speed it was drawn with, and the setting changes only that. */
    @GameTest(template = "empty")
    public static void aMissOutOfARunIsLongerByTheSetting(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        double usual = SorceryConfig.SPECIAL.runMissLongerSeconds.get();
        try {
            for (Run run : Run.values()) {
                for (double longer : new double[] {0.0, 0.5}) {
                    SorceryConfig.SPECIAL.runMissLongerSeconds.set(longer);
                    float wanted = SorceryConfig.SPECIAL.lengths(run.phases).endlagMiss() + (float) longer;
                    Open open = misses(helper, run);
                    if (Math.abs(open.ticks() * TICK - wanted) > 2.0F * TICK || Math.abs(open.letsGoAt() - wanted) > 2.0F * TICK) {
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
}
