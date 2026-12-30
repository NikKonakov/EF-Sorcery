package com.sorcery.epicfightsorcery.progress.tree;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.sorcery.epicfightsorcery.progress.vow.Vows;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * What one player has chosen in the skill tree. It never changes: each change gives a new one, so that the book can hold a draft
 * beside the real one and compare the two. Saved in {@code core/data/SorceryData} and shown to his own client in
 * {@code SorceryView.Progress}. Whether a choice is allowed is not asked here but in {@link PointWell}.
 *
 * @param nodes              the nodes he has a point in
 * @param variations         the variations he has switched on: at most one for each node, and none without its node
 * @param vows               the Ancient Vows he has found, and the one he keeps
 * @param firstReshuffleUsed false while the next reshuffle costs nothing
 */
public record SkillTree(Set<SkillNode> nodes, Set<SkillVariation> variations, Vows vows, boolean firstReshuffleUsed) {

    /** Nothing chosen yet, and the free reshuffle still there. */
    public static final SkillTree EMPTY = new SkillTree(Set.of(), Set.of(), Vows.NONE, false);

    /** Reads ids it does not know as nothing, so that a node taken out of the game does not cost a player the whole save. */
    public static final Codec<SkillTree> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        Codec.STRING.listOf().lenientOptionalFieldOf("nodes", List.of()).forGetter(SkillTree::nodeIds),
        Codec.STRING.listOf().lenientOptionalFieldOf("variations", List.of()).forGetter(SkillTree::variationIds),
        Codec.STRING.listOf().lenientOptionalFieldOf("vows_found", List.of()).forGetter(tree -> tree.vows().foundIds()),
        Codec.STRING.lenientOptionalFieldOf("vow", "").forGetter(tree -> tree.vows().keptId()),
        Codec.BOOL.lenientOptionalFieldOf("first_reshuffle_used", false).forGetter(SkillTree::firstReshuffleUsed)
    ).apply(instance, (nodes, variations, found, kept, used) -> ofIds(nodes, variations, Vows.ofIds(found, kept), used)));

    public SkillTree {
        nodes = copy(SkillNode.class, nodes);
        EnumSet<SkillVariation> one = EnumSet.noneOf(SkillVariation.class);
        for (SkillVariation variation : copy(SkillVariation.class, variations)) {
            if (nodes.contains(variation.node()) && one.stream().noneMatch(other -> other.node() == variation.node())) {
                one.add(variation);
            }
        }
        variations = Collections.unmodifiableSet(one);
    }

    /** Every node with code, more than any step has points for. For testing. */
    public static SkillTree whole() {
        return of(Arrays.stream(SkillNode.values()).filter(SkillNode::isBuilt).toArray(SkillNode[]::new));
    }

    /** A choice of nodes alone, for tests and testers. */
    public static SkillTree of(SkillNode... nodes) {
        return new SkillTree(Set.of(nodes), Set.of(), Vows.NONE, false);
    }

    /** From the ids of a save or a packet. An id nobody knows is passed over. */
    public static SkillTree ofIds(Collection<String> nodes, Collection<String> variations, Vows vows, boolean firstReshuffleUsed) {
        EnumSet<SkillNode> known = EnumSet.noneOf(SkillNode.class);
        nodes.forEach(id -> SkillNode.byId(id).ifPresent(known::add));
        EnumSet<SkillVariation> on = EnumSet.noneOf(SkillVariation.class);
        variations.forEach(id -> SkillVariation.byId(id).ifPresent(on::add));
        return new SkillTree(known, on, vows, firstReshuffleUsed);
    }

    public List<String> nodeIds() {
        return this.nodes.stream().map(SkillNode::id).toList();
    }

    public List<String> variationIds() {
        return this.variations.stream().map(SkillVariation::id).toList();
    }

    public boolean has(SkillNode node) {
        return this.nodes.contains(node);
    }

    public boolean has(SkillVariation variation) {
        return this.variations.contains(variation);
    }

    /** The variation of this node that is on; empty for the skill's usual way. */
    public Optional<SkillVariation> variationOf(SkillNode node) {
        return this.variations.stream().filter(variation -> variation.node() == node).findFirst();
    }

    /** The same with a point in this node. */
    public SkillTree with(SkillNode node) {
        EnumSet<SkillNode> more = EnumSet.of(node);
        more.addAll(this.nodes);
        return new SkillTree(more, this.variations, this.vows, this.firstReshuffleUsed);
    }

    /** The same without this node, its variation and every node that is a stronger form of it. */
    public SkillTree without(SkillNode node) {
        EnumSet<SkillNode> fewer = EnumSet.noneOf(SkillNode.class);
        this.nodes.stream().filter(other -> other != node && other.needs().filter(node::equals).isEmpty()).forEach(fewer::add);
        return new SkillTree(fewer, this.variations, this.vows, this.firstReshuffleUsed);
    }

    /** The same with this variation on, in place of the one its node had. */
    public SkillTree with(SkillVariation variation) {
        EnumSet<SkillVariation> now = this.othersThan(variation.node());
        now.add(variation);
        return new SkillTree(this.nodes, now, this.vows, this.firstReshuffleUsed);
    }

    /** The same with this skill working in its usual way. */
    public SkillTree plain(SkillNode node) {
        return new SkillTree(this.nodes, this.othersThan(node), this.vows, this.firstReshuffleUsed);
    }

    public SkillTree withFirstReshuffleUsed(boolean used) {
        return new SkillTree(this.nodes, this.variations, this.vows, used);
    }

    public SkillTree withVows(Vows vows) {
        return new SkillTree(this.nodes, this.variations, vows, this.firstReshuffleUsed);
    }

    private EnumSet<SkillVariation> othersThan(SkillNode node) {
        EnumSet<SkillVariation> others = EnumSet.noneOf(SkillVariation.class);
        this.variations.stream().filter(variation -> variation.node() != node).forEach(others::add);
        return others;
    }

    private static <E extends Enum<E>> Set<E> copy(Class<E> type, Set<E> values) {
        // EnumSet.copyOf fails on an empty list, so start empty and add.
        EnumSet<E> copy = EnumSet.noneOf(type);
        copy.addAll(values);
        return Collections.unmodifiableSet(copy);
    }
}
