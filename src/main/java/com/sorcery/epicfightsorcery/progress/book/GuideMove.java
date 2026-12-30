package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Group;
import com.sorcery.epicfightsorcery.progress.book.BookMove.When;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * One move of a style with everything the guide sorts it by. {@link MovesPage} says when a move comes, in one or two lines; here
 * each move stands once. What it is good for comes from the rules and the blows of the fight and never from its texts, so a move that is
 * changed there changes its place in the guide by itself, and a new one cannot be forgotten: {@link StyleStrengths} does not compile without it.
 * <p>
 * Plain Java, so that the lists can be tested without the game.
 *
 * @param lines   its lines in the guide: from neutral, after a hit, or both in this order
 * @param special null for an ordinary hit
 * @param moment  from neutral, inside a series, or both
 * @param purpose what it does in a fight
 * @param block   what a raised guard does to it
 * @param crowd   does it meet everybody near?
 * @param flash   can it be a Black Flash? Of the ordinary hits the last one of the series can, when its energy is timed ({@code combat/special/BlackFlash.mayEndTheSeries})
 */
public record GuideMove(List<BookMove> lines, SpecialMove special, MoveTrait moment, MoveTrait purpose, MoveTrait block, boolean crowd,
                        boolean flash) {

    /** Whoever meets as many as this at once is for a crowd, also when the others get only a share, as from the Trickster's round kicks and the Brawler's counter. */
    private static final double A_CROWD = 2.0;

    /**
     * The moves a player of this style has at this step, the specials first.
     *
     * @param breaksBlock does this blow get past a raised guard? A setting, so whoever draws the guide asks the config
     */
    public static List<GuideMove> of(FightingStyle style, StyleStep step, Predicate<SpecialHit> breaksBlock) {
        List<BookMove> lines = MovesPage.of(style, step).stream().filter(line -> line.group() != Group.ENERGY).toList();
        List<GuideMove> moves = lines.stream().map(BookMove::id).distinct()
                .map(id -> of(style, lines.stream().filter(line -> line.id().equals(id)).toList(), breaksBlock)).toList();
        return Stream.concat(moves.stream().filter(move -> !move.isHit()), moves.stream().filter(GuideMove::isHit)).toList();
    }

    private static GuideMove of(FightingStyle style, List<BookMove> lines, Predicate<SpecialHit> breaksBlock) {
        BookMove first = lines.get(0);
        SpecialMove special = first.group() == Group.HITS ? null : StyleStrengths.specialOf(first);
        return new GuideMove(lines, special, momentOf(lines), purposeOf(lines), special == null ? MoveTrait.STOPPED : blockOf(special, breaksBlock),
                StyleStrengths.enemies(style, first) >= A_CROWD, special == null ? first.when() == When.IN_A_ROW : SpecialCard.of(special).forms().contains(SpecialCard.Form.BLACK_FLASH));
    }

    private static MoveTrait momentOf(List<BookMove> lines) {
        boolean fromNeutral = lines.stream().anyMatch(line -> !line.when().afterAHit());
        boolean inASeries = lines.stream().anyMatch(line -> line.when().afterAHit());
        return !inASeries ? MoveTrait.NEUTRAL : fromNeutral ? MoveTrait.BOTH : MoveTrait.COMBO;
    }

    /** What begins a fight and goes on with a series too stands where it goes on: starters every style has enough of. */
    private static MoveTrait purposeOf(List<BookMove> lines) {
        return switch (lines.get(lines.size() - 1).group()) {
            case EXTENDERS -> MoveTrait.EXTENDER;
            case COUNTERS -> MoveTrait.COUNTER;
            case ENDERS -> MoveTrait.ENDER;
            case HITS, STARTERS, ENERGY -> MoveTrait.STARTER;
        };
    }

    /** The last blow of the move decides: the ones before it only lead to it. */
    private static MoveTrait blockOf(SpecialMove special, Predicate<SpecialHit> breaksBlock) {
        SpecialHit last = special.hits().getLast();
        if (!breaksBlock.test(last)) {
            return MoveTrait.STOPPED;
        }
        return last.staggersWhoeverBlocks() || last.fellsWhoeverBlocks() ? MoveTrait.BREAKS : MoveTrait.THROUGH;
    }

    /** The line that names it and says what is special about it. */
    public BookMove line() {
        return this.lines.get(0);
    }

    public boolean isHit() {
        return this.special == null;
    }

    /** Right after a dodge to a side from neutral, and with a side key held after a hit. */
    public boolean isToTheSide() {
        return this.moment == MoveTrait.BOTH && this.line().when() == When.TO_THE_SIDE;
    }

    /** When it comes, in a few words. @param underItsMoment the heading says already whether it needs a hit before it */
    public String whenKey(boolean underItsMoment) {
        if (this.isToTheSide()) {
            return "book.epicfight_sorcery.moves.when.side_or_dodge";
        }
        return underItsMoment ? this.line().when().nameKey() : this.line().when().aloneKey();
    }

    Optional<MoveTrait> crowdSign() {
        return this.crowd ? Optional.of(MoveTrait.CROWD) : Optional.empty();
    }
}
