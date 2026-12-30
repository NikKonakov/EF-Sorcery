package com.sorcery.epicfightsorcery.progress.tree;

import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/**
 * What a player tries out on the page of the skill tree before he confirms it. Clicking costs nothing and tells the server nothing, so he can
 * look at any choice his points allow. A click that the rules do not allow changes nothing.
 */
public final class TreeDraft {
    /** What the server last said he has. */
    private SkillTree saved = SkillTree.EMPTY;
    private SkillTree wanted = SkillTree.EMPTY;

    public SkillTree wanted() {
        return this.wanted;
    }

    /** What the server says he has now. When that is something new, his draft was confirmed or is out of date: the page begins with it again. */
    public void knows(SkillTree now) {
        if (!now.equals(this.saved)) {
            this.saved = now;
            this.wanted = now;
        }
    }

    public void reset() {
        this.wanted = this.saved;
    }

    /**
     * Takes the point out of a node, or puts one in. What stood on the node he takes back, a deeper tier or the skill it makes
     * stronger, goes back into the well with it.
     *
     * @param isOn is this skill switched on at this server?
     */
    public void click(SkillNode node, StyleStep step, PointWell.Tuning tuning, Predicate<SkillNode> isOn) {
        if (this.wanted.has(node)) {
            this.wanted = PointWell.fitted(this.wanted.without(node), step, tuning);
        } else if (this.refusal(node, step, tuning, isOn).isEmpty()) {
            SkillTree more = this.wanted.with(node);
            // A node he took out and puts back comes with the variation he has for it: changing his mind twice is not a change.
            this.wanted = this.saved.variationOf(node).map(more::with).orElse(more);
        }
    }

    /** Why no point goes into this node now. One he has already may come back even where the server has switched it off since. */
    public Optional<PointWell.Refusal> refusal(SkillNode node, StyleStep step, PointWell.Tuning tuning, Predicate<SkillNode> isOn) {
        return PointWell.refusal(this.wanted, node, step, tuning, one -> this.saved.has(one) || isOn.test(one));
    }

    /** The next variation of a node he has in the draft: the plain skill, then each variation there is, then the plain one again. */
    public void turnVariation(SkillNode node, Predicate<SkillVariation> isOn) {
        if (!this.wanted.has(node)) {
            return;
        }
        List<SkillVariation> choices = choices(node, isOn);
        int next = this.wanted.variationOf(node).map(choices::indexOf).orElse(-1) + 1;
        this.wanted = next < choices.size() ? this.wanted.with(choices.get(next)) : this.wanted.plain(node);
    }

    /** The next vow of those he has found: the page shows each before he pays for one. */
    public void turnVow() {
        this.wanted = this.wanted.withVows(this.wanted.vows().withKept(this.wanted.vows().next()));
    }

    /** The variations of a node that can be chosen today. */
    public static List<SkillVariation> choices(SkillNode node, Predicate<SkillVariation> isOn) {
        return node.variations().stream().filter(variation -> variation.isBuilt() && isOn.test(variation)).toList();
    }
}
