package com.sorcery.epicfightsorcery.progress.vow;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * The Ancient Vows of one player: those he has found, and the one he keeps now. It never changes, each change gives a new one. A part of
 * {@code progress/tree/SkillTree}, so it is saved and sent with his skills.
 *
 * @param found every vow whose scroll he has read
 * @param kept  the one in his slot, always one he has found
 */
public record Vows(Set<AncientVow> found, Optional<AncientVow> kept) {

    public static final Vows NONE = new Vows(Set.of(), Optional.empty());

    public Vows {
        EnumSet<AncientVow> all = EnumSet.noneOf(AncientVow.class);
        all.addAll(found);
        found = Collections.unmodifiableSet(all);
        kept = kept.filter(all::contains);
    }

    /** From the ids of a save. An id nobody knows is passed over. */
    public static Vows ofIds(Collection<String> found, String kept) {
        EnumSet<AncientVow> known = EnumSet.noneOf(AncientVow.class);
        found.forEach(id -> AncientVow.byId(id).ifPresent(known::add));
        return new Vows(known, AncientVow.byId(kept));
    }

    public List<String> foundIds() {
        return this.found.stream().map(AncientVow::id).toList();
    }

    /** The id of the one he keeps; empty for none. */
    public String keptId() {
        return this.kept.map(AncientVow::id).orElse("");
    }

    public boolean keeps(AncientVow vow) {
        return this.kept.filter(vow::equals).isPresent();
    }

    /** The same with one more found. The first one goes into the slot by itself: nothing is given up for it. */
    public Vows withFound(AncientVow vow) {
        EnumSet<AncientVow> more = EnumSet.of(vow);
        more.addAll(this.found);
        return new Vows(more, this.found.isEmpty() ? Optional.of(vow) : this.kept);
    }

    /** The same with this one in the slot, or with an empty slot. One he has not found leaves it empty. */
    public Vows withKept(Optional<AncientVow> vow) {
        return new Vows(this.found, vow);
    }

    /** The one a press on the button in the book leads to: each he has found in turn, and then none. */
    public Optional<AncientVow> next() {
        List<AncientVow> order = List.copyOf(this.found);
        int at = this.kept.map(order::indexOf).orElse(-1) + 1;
        return at < order.size() ? Optional.of(order.get(at)) : Optional.empty();
    }
}
