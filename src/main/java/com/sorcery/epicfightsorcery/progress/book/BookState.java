package com.sorcery.epicfightsorcery.progress.book;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.sorcery.epicfightsorcery.combat.fist.StyleChoiceRules;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;

/**
 * Everything the book shows for one player, as one read-only snapshot.
 * <p>
 * It is not stored and not sent anywhere. The client builds it with
 * {@link #fromView} from the copy of the player data that the server sent
 * (see {@code SorceryView}), and the screen only draws it.
 *
 * @param path       the player's path; Human until they choose or awaken
 * @param pathChosen true once the one-time choice on the Path tab was used
 * @param ceSteps    the CE track steps that are open
 * @param style      how far the player is on the style ladder, and whether the style was chosen, for the Style tab
 * @param fightingStyle the fighting style of the bare hands, for the guide to its moves
 * @param relicEaten true once the player has eaten a Cursed Relic, for the Trials page
 * @param hasNew     true while there is progress the player has not looked at;
 *                   it shows the "!" icon
 * @param awakeningUnseen true from the awakening until the book is opened the first time after it
 */
public record BookState(
        SorceryPath path,
        boolean pathChosen,
        Set<CeStep> ceSteps,
        StyleProgress style,
        FightingStyle fightingStyle,
        boolean relicEaten,
        boolean hasNew,
        boolean awakeningUnseen
) {

    /** What a client shows before the server has sent anything. */
    public static final BookState EMPTY =
            new BookState(SorceryPath.HUMAN, false, Set.of(), StyleProgress.EMPTY, FightingStyle.DEFAULT, false, false,
                    false);

    public BookState {
        // A copy, so a snapshot can never change after it was made.
        ceSteps = ceSteps.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(ceSteps));
    }

    /**
     * Builds the book's snapshot from what this client knows about its own player.
     * <p>
     * The path is in every view. CE steps, the relic, the path choice
     * flag and the "something new" flag are in the view's progress part, which
     * the server sends only to the player they belong to. Until that part has
     * arrived, the book shows them as "nothing yet".
     */
    public static BookState fromView(SorceryView view) {
        Set<CeStep> steps = Set.of();
        boolean pathChosen = false;
        boolean relicEaten = false;
        boolean hasNew = false;
        boolean awakeningUnseen = false;
        // Another player's view has no progress part: their book would show the first step and no numbers.
        StyleProgress style = StyleProgress.EMPTY;
        if (view.progress().isPresent()) {
            SorceryView.Progress progress = view.progress().get();
            steps = progress.ceSteps();
            pathChosen = progress.pathChosen();
            relicEaten = progress.relicEaten();
            hasNew = progress.unseenProgress();
            awakeningUnseen = progress.awakeningUnseen();
            // The step, and the numbers of the next goal only: the server sends no others
            // (core/data/SorceryPlayers). A step's place in the StyleStep enum is its place on StylePage.LADDER.
            SorceryView.Style numbers = progress.style();
            style = new StyleProgress(view.styleStep().place(), numbers.count(), numbers.goal(),
                numbers.combatMinutes(), numbers.combatMinutesGoal(), numbers.showAll(), numbers.chosen(), specialsOf(numbers));
        }

        return new BookState(view.path(), pathChosen, steps, style, view.fightingStyle(), relicEaten, hasNew, awakeningUnseen);
    }

    /** The specials of the next goal. One this client does not know, sent by a newer server, has no row. */
    private static List<StyleProgress.SpecialGoal> specialsOf(SorceryView.Style numbers) {
        return numbers.specials().stream().flatMap(special -> Arrays.stream(SpecialMove.values())
            .filter(move -> move.id().equals(special.specialId()))
            .map(move -> new StyleProgress.SpecialGoal(move, special.done(), special.goal()))).toList();
    }

    public boolean isSorcerer() {
        return this.path == SorceryPath.SORCERER;
    }

    /** True while the step Rhythm calls the player to choose a fighting style. */
    public boolean styleCalls() {
        return StyleChoiceRules.calls(this.isSorcerer(), this.styleStep(), this.style.chosen());
    }

    public StyleStep styleStep() {
        return StyleStep.values()[Math.min(this.style.step(), StyleStep.values().length - 1)];
    }
}
