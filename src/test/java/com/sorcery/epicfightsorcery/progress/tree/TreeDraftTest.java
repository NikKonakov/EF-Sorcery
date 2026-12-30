package com.sorcery.epicfightsorcery.progress.tree;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The free draft of the tree page. */
class TreeDraftTest {
    private static final PointWell.Tuning TUNING = new PointWell.Tuning(List.of(1, 3, 5, 8, 10), 2, 3, 2);

    private final TreeDraft draft = new TreeDraft();

    private void click(SkillNode node, StyleStep step) {
        this.draft.click(node, step, TUNING, one -> true);
    }

    @Test
    void clickingPutsAPointInAndTakesItOutAgain() {
        this.click(SkillNode.PIERCE, StyleStep.LAG);
        assertEquals(SkillTree.of(SkillNode.PIERCE), this.draft.wanted());
        this.click(SkillNode.THORNS, StyleStep.LAG);
        assertFalse(this.draft.wanted().has(SkillNode.THORNS), "a second point at Lag");
        this.click(SkillNode.PIERCE, StyleStep.LAG);
        assertEquals(SkillTree.EMPTY, this.draft.wanted());
    }

    @Test
    void whatStoodOnANodeGoesWithIt() {
        for (SkillNode node : List.of(SkillNode.PIERCE, SkillNode.JUMP_AT_ENEMY, SkillNode.RUBBLE, SkillNode.RUBBLE_CHUNK, SkillNode.THORNS)) {
            this.click(node, StyleStep.MASTERY);
        }
        assertEquals(5, this.draft.wanted().nodes().size());
        this.click(SkillNode.PIERCE, StyleStep.MASTERY);
        assertEquals(SkillTree.of(SkillNode.JUMP_AT_ENEMY, SkillNode.THORNS), this.draft.wanted());
    }

    @Test
    void theDraftLastsUntilTheServerSaysSomethingNew() {
        this.click(SkillNode.PIERCE, StyleStep.LAG);
        this.draft.knows(SkillTree.EMPTY);
        assertTrue(this.draft.wanted().has(SkillNode.PIERCE), "the server repeats what he had");
        this.draft.knows(SkillTree.of(SkillNode.THORNS));
        assertEquals(SkillTree.of(SkillNode.THORNS), this.draft.wanted());
        this.click(SkillNode.THORNS, StyleStep.LAG);
        this.draft.reset();
        assertEquals(SkillTree.of(SkillNode.THORNS), this.draft.wanted());
    }

    @Test
    void aVariationTurnsAndComesBackWithItsNode() {
        SkillTree his = SkillTree.of(SkillNode.RICOCHET).with(SkillVariation.REDIRECT);
        this.draft.knows(his);
        this.draft.turnVariation(SkillNode.RICOCHET, one -> true);
        assertEquals(SkillTree.of(SkillNode.RICOCHET), this.draft.wanted());
        this.draft.turnVariation(SkillNode.RICOCHET, one -> true);
        assertEquals(SkillTree.of(SkillNode.RICOCHET).with(SkillVariation.ARROW_CATCH), this.draft.wanted());
        this.draft.turnVariation(SkillNode.RICOCHET, one -> true);
        assertEquals(SkillTree.of(SkillNode.RICOCHET).with(SkillVariation.SCATTER), this.draft.wanted());
        this.draft.turnVariation(SkillNode.RICOCHET, one -> true);
        assertEquals(his, this.draft.wanted());
        this.click(SkillNode.RICOCHET, StyleStep.ECHO);
        this.click(SkillNode.RICOCHET, StyleStep.ECHO);
        assertEquals(his, this.draft.wanted());
        this.draft.turnVariation(SkillNode.PIERCE, one -> true);
        assertEquals(his, this.draft.wanted(), "a node he has not taken has nothing to turn");
    }

    @Test
    void theVowTurnsInTheDraftAndComesBackWithTheReset() {
        SkillTree his = SkillTree.EMPTY.withVows(Vows.NONE.withFound(AncientVow.STILL_CORE).withFound(AncientVow.WEIGHTLESSNESS));
        this.draft.knows(his);
        this.draft.turnVow();
        assertTrue(this.draft.wanted().vows().keeps(AncientVow.WEIGHTLESSNESS));
        this.draft.reset();
        assertEquals(his, this.draft.wanted());
    }
}
