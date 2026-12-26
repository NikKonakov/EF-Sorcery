package com.sorcery.epicfightsorcery.book;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Stream;

/**
 * The orders the guide to the moves can have (the author, Dec 26). Each one asks another question about a move and gathers those with
 * the same answer under one heading. How many a move meets has no order of its own: its sign says it in every one.
 */
public enum MoveOrder {
    WHEN(GuideMove::moment),
    PURPOSE(GuideMove::purpose),
    BLOCK(GuideMove::block);

    /** A heading with its moves. */
    public record Section(MoveTrait head, List<GuideMove> moves) {}

    /** More signs than this beside a name would be a riddle. */
    static final int MOST_SIGNS = 2;

    private final Function<GuideMove, MoveTrait> question;

    MoveOrder(Function<GuideMove, MoveTrait> question) {
        this.question = question;
    }

    public String nameKey() {
        return "book.epicfight_sorcery.moves.order." + this.name().toLowerCase(Locale.ROOT);
    }

    /** The headings in the order of {@link MoveTrait}; one without a move is left out. */
    public List<Section> sections(List<GuideMove> moves) {
        return Arrays.stream(MoveTrait.values()).map(head -> new Section(head, moves.stream().filter(move -> this.question.apply(move) == head).toList()))
                .filter(section -> !section.moves().isEmpty()).toList();
    }

    /** What else is worth a sign beside a special, without what its heading says. Where there is too much, the block gives way: it has an order of its own. */
    public List<MoveTrait> signsOf(GuideMove move) {
        if (move.isHit()) {
            return List.of();
        }
        return Stream.of(Optional.of(move.purpose()), move.crowdSign(), Optional.of(move.block())).flatMap(Optional::stream)
                .filter(trait -> trait.isMarked() && trait != this.question.apply(move)).limit(MOST_SIGNS).sorted().toList();
    }
}
