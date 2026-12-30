package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges.Answer;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The skill tree in the running game: what a press on "Confirm" does, that a skill is his only while it stands in his tree, and which specials
 * Base has at Lag. The rules without a game are proven by {@code PointWellTest} and {@code SpecialRulesTest}.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SkillTreeGameTests {
    private SkillTreeGameTests() {}

    /** A Sorcerer at a step with an empty tree, out of any fight, in survival, with some levels. */
    private static ServerPlayer chooser(GameTestHelper helper, StyleStep step, int levels) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_tree", FightingStyle.STEP_IN);
        for (Cooldown cooldown : Cooldown.values()) {
            cooldown.end(player);
        }
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        player.getAbilities().instabuild = false;
        player.experienceLevel = levels;
        SorceryPlayers.get(player).setStyleStep(step);
        SorceryPlayers.get(player).setSkillTree(SkillTree.EMPTY);
        return player;
    }

    private static void expect(List<String> wrong, String what, Object expected, Object is) {
        if (!expected.equals(is)) {
            wrong.add(what + ": " + is + " and not " + expected);
        }
    }

    private static void finish(GameTestHelper helper, ServerPlayer player, List<String> wrong) {
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        player.experienceLevel = 0;
        SorceryPlayers.get(player).reset();
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Points are placed for nothing, the first reshuffle is free, and the next costs three levels for each point that moves. */
    @GameTest(template = "empty")
    public static void theFirstReshuffleIsFreeAndTheNextCostsLevels(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayer player = chooser(helper, StyleStep.ECHO, 4);
        SorceryData data = SorceryPlayers.get(player);
        SkillTree first = SkillTree.of(SkillNode.THORNS, SkillNode.CURSED_SPRINT);
        expect(wrong, "placing points", Answer.OK, SkillTreeChanges.confirm(player, first));
        expect(wrong, "the same again", Answer.NOTHING_NEW, SkillTreeChanges.confirm(player, first));
        expect(wrong, "a point placed is no reshuffle", false, data.getSkillTree().firstReshuffleUsed());
        expect(wrong, "thorns are his", true, EnergySkill.THORNS.has(player));
        expect(wrong, "pierce is not", false, EnergySkill.PIERCE.has(player));

        SkillTree second = first.without(SkillNode.THORNS).with(SkillNode.PIERCE);
        expect(wrong, "the first reshuffle", Answer.OK, SkillTreeChanges.confirm(player, second));
        expect(wrong, "levels after it", 4, player.experienceLevel);
        expect(wrong, "it is used", true, data.getSkillTree().firstReshuffleUsed());
        expect(wrong, "thorns are gone", false, EnergySkill.THORNS.has(player));

        // The draft says that his first one is still free. Only the server's own mark counts.
        SkillTree third = SkillTree.of(SkillNode.THORNS, SkillNode.CURSED_SPRINT);
        expect(wrong, "the second reshuffle", Answer.OK, SkillTreeChanges.confirm(player, third));
        expect(wrong, "levels after the second", 1, player.experienceLevel);
        expect(wrong, "the third without levels", Answer.TOO_FEW_LEVELS, SkillTreeChanges.confirm(player, second));
        expect(wrong, "his skills after that", third.nodes(), data.getSkillTree().nodes());
        finish(helper, player, wrong);
    }

    /** Not in a fight, not while the skill he gives up rests, and not with more than his step allows. */
    @GameTest(template = "empty")
    public static void aDraftIsRefusedInAFightWhileASkillRestsAndAgainstTheRules(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayer player = chooser(helper, StyleStep.RHYTHM, 100);
        SorceryData data = SorceryPlayers.get(player);
        SkillTree his = SkillTree.of(SkillNode.CURSED_SPRINT, SkillNode.THORNS);
        data.setSkillTree(his);
        expect(wrong, "a node of a later step", Answer.NOT_ALLOWED, SkillTreeChanges.confirm(player, his.with(SkillNode.REBOUND)));
        expect(wrong, "a node without code", Answer.NOT_ALLOWED, SkillTreeChanges.confirm(player, his.with(SkillNode.CURSED_BOLT)));
        // The tree itself drops a variation whose skill it does not have, so such a draft asks for nothing.
        expect(wrong, "a variation without its skill", Answer.NOTHING_NEW,
            SkillTreeChanges.confirm(player, new SkillTree(his.nodes(), Set.of(SkillVariation.REDIRECT), Vows.NONE, false)));

        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
        expect(wrong, "in a fight", Answer.IN_A_FIGHT, SkillTreeChanges.confirm(player, his.with(SkillNode.PIERCE)));
        player.getData(SorceryAttachments.COMBAT_STATE).clear();

        player.getData(SorceryAttachments.CURSED_RUN).end(160);
        expect(wrong, "giving up a skill that rests", Answer.STILL_RESTING, SkillTreeChanges.confirm(player, his.without(SkillNode.CURSED_SPRINT)));
        expect(wrong, "adding one meanwhile", Answer.OK, SkillTreeChanges.confirm(player, his.with(SkillNode.PIERCE)));
        Cooldown.CURSED_SPRINT.end(player);
        expect(wrong, "after the rest", Answer.OK, SkillTreeChanges.confirm(player, his.without(SkillNode.CURSED_SPRINT)));
        finish(helper, player, wrong);
    }

    /** The tester's switch gives every skill there is and takes all of them, and a step set back takes what it no longer has points for. */
    @GameTest(template = "empty")
    public static void theWholeTreeIsASwitch(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayer player = chooser(helper, StyleStep.LAG, 0);
        expect(wrong, "the switch", true, TestSwitch.WHOLE_TREE.flip(player));
        for (EnergySkill skill : EnergySkill.values()) {
            // A variation is chosen on its skill.
            expect(wrong, skill.shownName(), !skill.isVariation(), skill.has(player));
        }
        expect(wrong, "the switch again", false, TestSwitch.WHOLE_TREE.flip(player));
        expect(wrong, "the tree", SkillTree.EMPTY, SorceryPlayers.get(player).getSkillTree());
        expect(wrong, "the jump needs no point", true, EnergySkill.CURSED_JUMP.has(player));
        finish(helper, player, wrong);
    }

    /**
     * Base at Lag, on the ground without a run: the slot shows the kick out of a run, a press gives nothing, and no movement key changes that.
     * In the air there is the axe kick. With Echo the push is there.
     */
    @GameTest(template = "empty")
    public static void baseHasNothingFromStandingUntilEcho(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_test_tree_lag", FightingStyle.DIVERGENT);
        ServerPlayer player = patch.getOriginal();
        SorceryPlayers.get(player).setStyleStep(StyleStep.LAG);
        player.setPos(SpecialMoveGameTests.HIGH_OVER_THE_FIELD);
        player.setOnGround(true);
        for (Held held : Held.values()) {
            expect(wrong, "shown with " + held, Optional.of(SpecialMove.FLYING_KICK), SpecialPress.moveShown(patch, held));
            ChaseGameTests.press(patch, held);
            expect(wrong, "begun with " + held, Optional.empty(), SpecialMoves.moveRunning(player));
        }
        player.setOnGround(false);
        expect(wrong, "in the air", Optional.of(SpecialMove.AXE_KICK), SpecialPress.moveNow(patch));
        player.setOnGround(true);
        SorceryPlayers.get(player).setStyleStep(StyleStep.ECHO);
        expect(wrong, "at Echo", Optional.of(SpecialMove.TWO_HAND_PUSH), SpecialPress.moveNow(patch));
        DefenseGameTests.leave(patch);
        finish(helper, player, wrong);
    }
}
