package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.AnimationManager;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;

/**
 * GameTests of the studies ({@link StudyClips}): the server knows them, they can be played, and they change nothing. How they look is the
 * author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StudyClipGameTests {

    private StudyClipGameTests() {}

    private static final float TICK = 0.05F;

    /** The order gives a clip its number, and with the studies behind all others no clip has another number than in the built jar. */
    @GameTest(template = "empty")
    public static void theStudiesComeAfterEveryClipOfTheMod(GameTestHelper helper) {
        int first = StudyClips.all().stream().mapToInt(AnimationAccessor::id).min().orElse(0);
        helper.assertTrue(first > 0, "no study is registered");
        List<String> behind = new ArrayList<>();
        AnimationManager.getInstance().getAnimations(clip -> clip.registryName().getNamespace().equals(EpicFightSorcery.MOD_ID)).forEach((id, clip) -> {
            if (clip.id() >= first && StudyClips.all().stream().noneMatch(clip::equals)) {
                behind.add(id.getPath());
            }
        });
        helper.assertTrue(behind.isEmpty(), "registered after the first study: " + behind);
        helper.succeed();
    }

    /** Played as the command plays it, a study holds him for as long as it is drawn, lets him go, and whoever stands in its way loses nothing. */
    @GameTest(template = "empty")
    public static void aStudyPlaysToItsEndAndHurtsNobody(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (AnimationAccessor<ActionAnimation> study : StudyClips.all()) {
            FormFight fight = new FormFight(helper, "sorcery_test_study", FightingStyle.DIVERGENT);
            fight.with(EntityType.HUSK, 1.0, 0.0);
            fight.patch.playAnimationSynchronized(study, 0.0F);
            int[] ticks = {0};
            fight.goesOn(FormFight.TICKS, tick -> {
                if (SpecialMoveGameTests.plays(fight.patch, study) && !fight.patch.getEntityState().canUseSkill()) {
                    ticks[0]++;
                }
            });
            float drawn = study.get().getTotalTime();
            // The blend in front of it belongs to the time that he is held.
            boolean wholeLength = ticks[0] * TICK > drawn - 2.0F * TICK && ticks[0] * TICK < drawn + 6.0F * TICK;
            fight.isOver(study.registryName().getPath() + " held him for " + ticks[0] + " ticks and is " + drawn + " s long",
                drawn > 1.0F && wholeLength && fight.losses.get(0).isEmpty(), wrong);
        }
        FormFight.done(helper, wrong);
    }
}
