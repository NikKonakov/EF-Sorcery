package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.fist.StyleChoice;
import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules.Answer;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import java.util.UUID;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the fighting style a player chooses in the book ({@code combat/fist/StyleChoice}): what the
 * server allows, and that it takes the relics once and only for a change that really happens. The
 * window itself is the author's check in game.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StyleChoiceGameTests {

    private StyleChoiceGameTests() {
    }

    /** A Sorcerer at this step with empty pockets and no fight behind them. */
    private static ServerPlayer sorcererAt(GameTestHelper helper, String name, StyleStep step) {
        ServerPlayer player = TestPlayers.standIn(helper, name);
        // NeoForge keeps the stand-in between tests, and so what it carried.
        player.getInventory().clearContent();
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(step);
        return player;
    }

    private static void giveRelics(ServerPlayer player, int count) {
        player.getInventory().add(new ItemStack(SorceryItems.CURSED_RELIC.get(), count));
    }

    private static void choose(GameTestHelper helper, ServerPlayer player, FightingStyle wanted, Answer expected) {
        Answer answer = StyleChoice.choose(player, wanted);
        helper.assertTrue(answer == expected, wanted.id() + " was answered with " + answer + ", expected " + expected);
    }

    private static void has(GameTestHelper helper, ServerPlayer player, FightingStyle style, boolean chosen, int relics) {
        SorceryData data = SorceryPlayers.get(player);
        helper.assertTrue(data.getFightingStyle() == style && data.isStyleChosen() == chosen && StyleChoice.relics(player) == relics,
            "expected " + style.id() + ", chosen " + chosen + ", relics " + relics + "; the player has "
                + data.getFightingStyle().id() + ", chosen " + data.isStyleChosen() + ", relics " + StyleChoice.relics(player));
    }

    /** At Rhythm the first choice costs nothing, also when the player carries relics. */
    @GameTest(template = "empty")
    public static void theFirstStyleIsFree(GameTestHelper helper) {
        ServerPlayer player = sorcererAt(helper, "sorcery-style-first-test", StyleStep.RHYTHM);
        giveRelics(player, 2);
        choose(helper, player, FightingStyle.STEP_IN, Answer.FREE);
        has(helper, player, FightingStyle.STEP_IN, true, 2);
        helper.succeed();
    }

    /** Staying with Base is the first choice too: the next change has a price. */
    @GameTest(template = "empty")
    public static void stayingWithBaseIsAChoice(GameTestHelper helper) {
        ServerPlayer player = sorcererAt(helper, "sorcery-style-stay-test", StyleStep.RHYTHM);
        choose(helper, player, FightingStyle.DIVERGENT, Answer.FREE);
        has(helper, player, FightingStyle.DIVERGENT, true, 0);
        if (SorceryConfig.STYLE.changeRelics.get() > 0) {
            choose(helper, player, FightingStyle.BRACED, Answer.NO_RELIC);
            has(helper, player, FightingStyle.DIVERGENT, true, 0);
        }
        helper.succeed();
    }

    /** Before Rhythm, and for a Human, a wish changes nothing. */
    @GameTest(template = "empty")
    public static void nobodyChoosesBeforeRhythm(GameTestHelper helper) {
        for (StyleStep step : new StyleStep[] {StyleStep.LAG, StyleStep.ECHO}) {
            ServerPlayer player = sorcererAt(helper, "sorcery-style-early-test", step);
            giveRelics(player, 1);
            choose(helper, player, FightingStyle.STEP_IN, Answer.TOO_EARLY);
            has(helper, player, FightingStyle.DIVERGENT, false, 1);
        }
        ServerPlayer human = TestPlayers.standIn(helper, "sorcery-style-human-test");
        choose(helper, human, FightingStyle.STEP_IN, Answer.NO_SORCERER);
        helper.assertTrue(SorceryPlayers.get(human).getFightingStyle() == FightingStyle.DIVERGENT, "a Human got a style");
        helper.succeed();
    }

    /** A change uses up its price once, from any slot, and nothing else; the same style again takes nothing. */
    @GameTest(template = "empty")
    public static void aChangeTakesTheRelicOnce(GameTestHelper helper) {
        int price = SorceryConfig.STYLE.changeRelics.get();
        ServerPlayer player = sorcererAt(helper, "sorcery-style-change-test", StyleStep.MASTERY);
        SorceryPlayers.get(player).setStyleChosen(true);
        ItemStack bread = new ItemStack(Items.BREAD, 3);
        player.getInventory().add(bread.copy());
        giveRelics(player, price + 1);

        choose(helper, player, FightingStyle.FOLDING, Answer.FOR_RELICS);
        has(helper, player, FightingStyle.FOLDING, true, 1);
        // The click comes twice, as over a slow connection.
        choose(helper, player, FightingStyle.FOLDING, Answer.SAME_STYLE);
        has(helper, player, FightingStyle.FOLDING, true, 1);
        helper.assertTrue(player.getInventory().countItem(Items.BREAD) == 3, "the change took something else as well");

        // The off hand counts as carrying, too.
        player.getInventory().clearContent();
        if (price > 0) {
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(SorceryItems.CURSED_RELIC.get(), price));
        }
        choose(helper, player, FightingStyle.BRACED, Answer.FOR_RELICS);
        has(helper, player, FightingStyle.BRACED, true, 0);
        helper.succeed();
    }

    /** In a fight the answer is no, and it takes nothing; after the fight the same wish is granted. */
    @GameTest(template = "empty")
    public static void nobodyChangesTheStyleInAFight(GameTestHelper helper) {
        ServerPlayer player = sorcererAt(helper, "sorcery-style-fight-test", StyleStep.RHYTHM);
        int price = SorceryConfig.STYLE.changeRelics.get();
        giveRelics(player, Math.max(1, price));
        int relics = StyleChoice.relics(player);
        player.getData(SorceryAttachments.COMBAT_STATE).opponentAttacked(UUID.randomUUID());
        choose(helper, player, FightingStyle.STEP_IN, Answer.IN_A_FIGHT);
        has(helper, player, FightingStyle.DIVERGENT, false, relics);
        SorceryPlayers.get(player).setStyleChosen(true);
        choose(helper, player, FightingStyle.STEP_IN, Answer.IN_A_FIGHT);
        has(helper, player, FightingStyle.DIVERGENT, true, relics);

        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        choose(helper, player, FightingStyle.STEP_IN, Answer.FOR_RELICS);
        has(helper, player, FightingStyle.STEP_IN, true, relics - price);
        helper.succeed();
    }

    /** The moves are not swapped under a special that is still running. */
    @GameTest(template = "empty")
    public static void nobodyChangesTheStyleInTheMiddleOfASpecial(GameTestHelper helper) {
        ServerPlayer player = SpecialMoveGameTests.sorcerer(helper, "sorcery_test_style_in_special", FightingStyle.DIVERGENT);
        player.getData(SorceryAttachments.COMBAT_STATE).clear();
        SorceryPlayers.get(player).setStyleStep(StyleStep.RHYTHM);
        ServerPlayerPatch patch = SpecialMoveGameTests.patchOf(helper, player);
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.RETURN_BLOW);
        choose(helper, player, FightingStyle.STEP_IN, Answer.IN_A_FIGHT);
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
            patch.preTick();
            SpecialMoves.tick(patch);
        }
        choose(helper, player, FightingStyle.STEP_IN, Answer.FREE);
        SorceryPlayers.get(player).reset();
        helper.succeed();
    }

    /** The tester's command goes on working at any step, takes nothing and is not the player's choice. */
    @GameTest(template = "empty")
    public static void theCommandIsNoChoice(GameTestHelper helper) {
        ServerPlayer player = sorcererAt(helper, "sorcery-style-command-test", StyleStep.RHYTHM);
        giveRelics(player, 1);
        CommandSourceStack operator = player.createCommandSourceStack().withPermission(2).withSuppressedOutput();
        helper.getLevel().getServer().getCommands().performPrefixedCommand(operator, "sorcery style todo");
        has(helper, player, FightingStyle.BRACED, false, 1);
        // Back to Lag and up again: the choice is open and free once more.
        SorceryPlayers.get(player).setStyleChosen(true);
        helper.getLevel().getServer().getCommands().performPrefixedCommand(operator, "sorcery stage lag");
        helper.getLevel().getServer().getCommands().performPrefixedCommand(operator, "sorcery stage rhythm");
        choose(helper, player, FightingStyle.STEP_IN, Answer.FREE);
        has(helper, player, FightingStyle.STEP_IN, true, 1);
        helper.succeed();
    }
}
