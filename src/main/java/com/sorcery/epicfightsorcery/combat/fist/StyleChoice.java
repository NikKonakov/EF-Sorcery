package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules.Answer;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryItems;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server: a player chose a fighting style in the book. {@link StyleChoiceRules} decides, and this
 * class makes the change and takes the relics, both in the same moment: whoever is refused pays
 * nothing, and whoever pays has the new style.
 * <p>
 * {@code /sorcery style} does not come here. It is the tester's switch: it sets the style at any
 * time, takes nothing and does not count as the player's choice.
 */
public final class StyleChoice {
    private StyleChoice() {}

    /** Makes the choice if the rules allow it, and says what came of it. */
    public static Answer choose(ServerPlayer player, FightingStyle wanted) {
        SorceryData data = SorceryPlayers.get(player);
        int price = SorceryConfig.STYLE.changeRelics.get();
        Answer answer = StyleChoiceRules.answer(new StyleChoiceRules.Situation(data.isSorcerer(), data.getStyleStep(),
            data.isStyleChosen(), data.getFightingStyle(), relics(player), price, isBusy(player)), wanted);
        if (answer == Answer.IN_A_FIGHT || answer == Answer.NO_RELIC) {
            // The book rarely offers these two: something happened after the click, or a blow is still under
            // way, which the client does not know. A chat line, because the open book hides the action bar.
            player.displayClientMessage(Component.translatable("message.epicfight_sorcery.style." + (answer == Answer.NO_RELIC
                ? "no_relic" : "in_a_fight")), false);
        }
        if (!answer.isYes()) {
            return answer;
        }
        if (answer == Answer.FOR_RELICS && price > 0) {
            // Counted a moment ago on this same thread, so they are all there.
            ContainerHelper.clearOrCountMatchingItems(player.getInventory(), stack -> stack.is(SorceryItems.CURSED_RELIC), price, false);
        }
        // combat/fist/SorcererFist sees the change in the next player tick and has Epic Fight send the new moves.
        data.setFightingStyle(wanted);
        data.setStyleChosen(true);
        return answer;
    }

    /** How many Cursed Relics the player carries, the off hand included. Works on both sides. */
    public static int relics(Player player) {
        return player.getInventory().countItem(SorceryItems.CURSED_RELIC.get());
    }

    /** In a fight, or in the middle of a blow or a special: the moves must not change under it. */
    private static boolean isBusy(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return CombatTracker.isInCombat(player) || SpecialMoves.isUnderWay(player)
            || patch != null && patch.getEntityState().inaction();
    }
}
