package com.sorcery.epicfightsorcery.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.feat.Feats;
import net.minecraft.resources.ResourceLocation;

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
 * @param stage      the Divergent Fist ladder stage
 * @param feats      every feat the book lists, done or not, in display order
 * @param hasNew     true while there is progress the player has not looked at;
 *                   it shows the "!" icon
 */
public record BookState(
        SorceryPath path,
        boolean pathChosen,
        Set<CeStep> ceSteps,
        TechniqueStage stage,
        List<BookFeat> feats,
        boolean hasNew
) {

    /** What a client shows before the server has sent anything. */
    public static final BookState EMPTY =
            new BookState(SorceryPath.HUMAN, false, Set.of(), TechniqueStage.NONE, List.of(), false);

    public BookState {
        // Defensive copies, so a snapshot can never change after it was made.
        ceSteps = ceSteps.isEmpty() ? Set.of() : Collections.unmodifiableSet(EnumSet.copyOf(ceSteps));
        feats = List.copyOf(feats);
    }

    /**
     * Builds the book's snapshot from what this client knows about its own player.
     * <p>
     * Path and stage are in every view. CE steps, done feats, the path choice
     * flag and the "something new" flag are in the view's progress part, which
     * the server sends only to the player they belong to. Until that part has
     * arrived, the book shows them as "nothing yet".
     */
    public static BookState fromView(SorceryView view) {
        Set<CeStep> steps = Set.of();
        Set<ResourceLocation> doneFeats = Set.of();
        boolean pathChosen = false;
        boolean hasNew = false;
        if (view.progress().isPresent()) {
            SorceryView.Progress progress = view.progress().get();
            steps = progress.ceSteps();
            doneFeats = progress.feats();
            pathChosen = progress.pathChosen();
            hasNew = progress.unseenProgress();
        }

        List<BookFeat> feats = new ArrayList<>();
        // The feat registry of step 2.3 is the full list; the player data holds only the done ones.
        for (ResourceLocation id : Feats.ids()) {
            feats.add(new BookFeat(id, doneFeats.contains(id)));
        }
        return new BookState(view.path(), pathChosen, steps, view.techniqueStage(), feats, hasNew);
    }

    public boolean isSorcerer() {
        return this.path == SorceryPath.SORCERER;
    }

    public int doneFeatCount() {
        int count = 0;
        for (BookFeat feat : this.feats) {
            if (feat.done()) {
                count++;
            }
        }
        return count;
    }

    /**
     * True when the ladder shows {@code stage} as reached: the player's stage
     * is this one or a later one. The starting stage NONE is never "reached".
     */
    public boolean hasReached(TechniqueStage stage) {
        return stage != TechniqueStage.NONE && this.stage.isAtLeast(stage);
    }
}
