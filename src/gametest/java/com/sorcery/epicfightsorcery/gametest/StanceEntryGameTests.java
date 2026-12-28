package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.StanceEntry;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.JointTransform;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** GameTests of the two ways into a stance ({@link StanceEntry}): only the first pictures differ. How they look is the author's check in game. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StanceEntryGameTests {

    private StanceEntryGameTests() {}

    /** Seconds in both stances: in the middle of the way into it, and when he stands. */
    private static final float ON_THE_WAY = 0.10F;
    private static final float STANDS = 0.71F;

    /** With the switch off the first pictures are others, and from the stand on both ways show the same. */
    @GameTest(template = "empty")
    public static void theShortEntryChangesOnlyTheFirstPictures(GameTestHelper helper) {
        ServerPlayerPatch patch = CounterGameTests.whoCanBeHurt(helper, "sorcery_test_stance_entry", FightingStyle.DIVERGENT);
        List<String> wrong = new ArrayList<>();
        BooleanSupplier before = StanceEntry.isDrawnWhile(() -> true);
        try {
            for (StaticAnimation stance : List.of(SorcerySpecials.BRACE.get(), SorcerySpecials.ANSWER_STANCE.get())) {
                StanceEntry.isDrawnWhile(() -> true);
                Pose drawn = stance.getPoseByTime(patch, ON_THE_WAY, 1.0F);
                Pose stands = stance.getPoseByTime(patch, STANDS, 1.0F);
                StanceEntry.isDrawnWhile(() -> false);
                float way = turned(drawn, stance.getPoseByTime(patch, ON_THE_WAY, 1.0F));
                float stand = turned(stands, stance.getPoseByTime(patch, STANDS, 1.0F));
                if (way < 4.0F || stand > 1.0F) {
                    wrong.add(stance.getAccessor().registryName() + ": " + way + " degrees apart on the way, " + stand + " in the stand");
                }
            }
        } finally {
            StanceEntry.isDrawnWhile(before);
            CounterGameTests.leave(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Degrees by which the joint that differs most is turned from one picture to the other. A dedicated server knows only the hips of these clips: about 8 on the way. */
    static float turned(Pose one, Pose other) {
        float most = 0.0F;
        for (Map.Entry<String, JointTransform> joint : one.getJointTransformData().entrySet()) {
            Quaternionf between = new Quaternionf(joint.getValue().rotation()).conjugate().mul(other.orElseEmpty(joint.getKey()).rotation());
            most = Math.max(most, (float) Math.toDegrees(2.0 * Math.acos(Math.min(1.0F, Math.abs(between.w)))));
        }
        return most;
    }
}
