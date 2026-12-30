package com.sorcery.epicfightsorcery.progress.book;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.FollowUps;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Group;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Key;
import com.sorcery.epicfightsorcery.progress.book.BookMove.Press;
import com.sorcery.epicfightsorcery.progress.book.BookMove.When;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The guide to the moves on the Style page (the author: "a guide for the
 * moveset is missing"): what each fighting style can do and with which key.
 * <p>
 * The specials come from the rules in {@code combat/special/}. So a move that is new there, gone or at
 * another moment changes this page by itself; written by hand are only its name and what is special about it in
 * {@code en_us.json}, and {@code BookLangTest} fails while they are missing.
 */
public final class MovesPage {

    private static final BookMove BLOCK = new BookMove("block", Group.ENERGY, When.ALWAYS, Key.GUARD, Press.HOLD);
    private static final BookMove DASH = new BookMove("dash", Group.ENERGY, When.ALWAYS, Key.DODGE, Press.TAP);
    /** What every Sorcerer can do, whatever the style. The parry is the same button as the block and stands in its text. */
    private static final List<BookMove> FOR_ALL = List.of(
            new BookMove("charge", Group.ENERGY, When.ALWAYS, Key.CHARGE, Press.EITHER),
            BLOCK,
            DASH);
    /** Those of them that every style does in its own way ({@link #styleKey}). */
    private static final List<BookMove> OWN_IN_EVERY_STYLE = List.of(BLOCK, DASH);

    /** Every move of a style, in the order of the page. */
    public static List<BookMove> of(FightingStyle style) {
        List<BookMove> moves = new ArrayList<>();
        moves.add(hit(style, "combo", When.IN_A_ROW));
        moves.add(hit(style, "sprint", When.RUNNING));
        moves.add(hit(style, "air", When.IN_THE_AIR));
        moves.addAll(specials(style));
        moves.addAll(FOR_ALL);
        return List.copyOf(moves);
    }

    /** The same for a player at this step: only what he has already ({@link SpecialRules#isOpen}). */
    public static List<BookMove> of(FightingStyle style, StyleStep step) {
        List<String> closed = Arrays.stream(SpecialMove.values()).filter(move -> !SpecialRules.isOpen(style, step, move)).map(SpecialMove::id).toList();
        return of(style).stream().filter(line -> !closed.contains(line.id())).toList();
    }

    /**
     * The specials as the rules give them: first what the key gives standing, running and in the air, then the
     * leaps out of a hit that landed, for a style that has them. {@code combat/special/}
     * is asked, so this list cannot say anything else than the game does. At the end they are put by their part in a combo,
     * and in each part this order stays.
     * <p>
     * A leap that only another leap opens has no line of its own: it needs energy, and the text of the first leap says how many
     * come in a row.
     */
    private static List<BookMove> specials(FightingStyle style) {
        List<BookMove> specials = new ArrayList<>();
        for (Situation situation : Situation.values()) {
            // Three of the styles do the same after a long fall as out of a jump: one line.
            SpecialRules.pick(style, situation).filter(move -> situation != Situation.LONG_FALL || !SpecialRules.pick(style, Situation.AIR).equals(Optional.of(move)))
                .map(move -> special(move, whenIn(situation))).ifPresent(specials::add);
            if (situation == Situation.STANDING) {
                SpecialRules.toTheSide(style).map(move -> special(move, When.TO_THE_SIDE)).ifPresent(specials::add);
            }
            addMoveOfTheKey(style, situation, ChaseRules.Held.SNEAK, When.SNEAKING, specials);
        }
        if (ChaseRules.chases(style)) {
            for (ChaseRules.Opening landed : ChaseRules.Opening.values()) {
                // Two hits may open the same leap: one line for both. A hit that was stopped opens one with a key only, and its text says so.
                FollowUps.of(style, landed, ChaseRules.Held.NONE).map(leap -> special(leap, whenAfter(landed)))
                    .filter(leap -> !specials.contains(leap)).ifPresent(specials::add);
                if (landed == ChaseRules.Opening.COMBO) {
                    addLeapsByKey(specials);
                }
            }
        } else {
            addFollowUps(style, specials);
        }
        specials.sort(Comparator.comparing(BookMove::group));
        return specials;
    }

    /** A move of its own that this movement key gives without a hit before it. */
    private static void addMoveOfTheKey(FightingStyle style, Situation situation, ChaseRules.Held held, When when, List<BookMove> specials) {
        SpecialRules.pick(style, situation, held).filter(move -> SpecialRules.pick(style, situation).filter(move::equals).isEmpty())
            .map(move -> special(move, when)).ifPresent(specials::add);
    }

    /**
     * What the key gives after a hit in a style without a chase ({@link FollowUps}). Left and right are one move, and one that
     * follows more than one hit has its line at the first of them. A move that does something else in the combo after a hit than
     * from standing has two lines, one in each part, each with its own moment.
     */
    private static void addFollowUps(FightingStyle style, List<BookMove> specials) {
        for (ChaseRules.Opening landed : ChaseRules.Opening.values()) {
            for (ChaseRules.Held held : ChaseRules.Held.values()) {
                FollowUps.of(style, landed, held).map(move -> special(move, landed == ChaseRules.Opening.COMBO ? whenHeld(held) : whenAfter(landed)))
                    .filter(line -> specials.stream().noneMatch(other -> other.id().equals(line.id()) && other.group() == line.group()))
                    .ifPresent(specials::add);
            }
        }
    }

    /** What a held movement key makes of the leap after a combo hit. */
    private static void addLeapsByKey(List<BookMove> specials) {
        for (ChaseRules.Held held : ChaseRules.Held.values()) {
            SpecialMove move = ChaseRules.towards(held);
            // Left and right are one move. The same one from standing has its own line, in the other part.
            if (move != null && specials.stream().noneMatch(other -> other.id().equals(move.id()) && other.when().afterAHit())) {
                specials.add(special(move, whenHeld(held)));
            }
        }
    }

    /** True for a leap that no hit and no other moment opens, only a leap before it. */
    static boolean needsALeap(SpecialMove leap) {
        FightingStyle style = FightingStyle.FOLDING;
        return leap.isLeap() && !PutAside.is(leap) && !FollowUps.gives(style, leap)
                && Arrays.stream(Situation.values()).noneMatch(situation -> SpecialRules.pick(style, situation).filter(leap::equals).isPresent());
    }

    /** The leaps that only follow another leap and have no line on the page, for whoever counts every move of a style. */
    static Stream<BookMove> leapsWithoutALine(FightingStyle style) {
        return ChaseRules.chases(style)
                ? Arrays.stream(SpecialMove.values()).filter(MovesPage::needsALeap).map(leap -> special(leap, When.AFTER_COMBO))
                : Stream.empty();
    }

    /**
     * What this style does with a move that every Sorcerer has: its block and its dash are its own
     * ({@code combat/defense/StyleDefense}). Empty for the other moves.
     */
    public static Optional<String> styleKey(FightingStyle style, BookMove move) {
        return OWN_IN_EVERY_STYLE.contains(move) ? Optional.of(move.nameKey() + "." + style.id()) : Optional.empty();
    }

    private static When whenAfter(ChaseRules.Opening landed) {
        return switch (landed) {
            case COMBO, BLOCKED -> When.AFTER_COMBO;
            case LAST -> When.AFTER_LAST;
            case SPRINT, AIR -> When.AFTER_SPRINT_OR_AIR;
        };
    }

    private static When whenHeld(ChaseRules.Held held) {
        return switch (held) {
            case LEFT, RIGHT -> When.COMBO_AND_SIDE;
            case BACK -> When.COMBO_AND_BACK;
            case SNEAK -> When.COMBO_AND_SNEAK;
            case NONE -> When.AFTER_COMBO;
        };
    }

    private static When whenIn(Situation situation) {
        return switch (situation) {
            case STANDING -> When.STANDING;
            case RUNNING -> When.RUNNING;
            case AIR -> When.IN_THE_AIR;
            case LONG_FALL -> When.AFTER_A_FALL;
            // The rules give no special here.
            case NONE -> When.ALWAYS;
        };
    }

    /** What a special does in a combo. The ones that prolong it are those with a cooldown that wait for no blow; any other ends the series. */
    private static Group partInACombo(SpecialMove move, When when) {
        if (!when.afterAHit()) {
            return Group.STARTERS;
        }
        SpecialCard card = SpecialCard.of(move);
        return card.waitsForABlow() ? Group.COUNTERS : card.rests() ? Group.EXTENDERS : Group.ENDERS;
    }

    /** The moves of one part of the page. */
    public static List<BookMove> part(List<BookMove> moves, Group group) {
        return moves.stream().filter(move -> move.group() == group).toList();
    }

    private static BookMove hit(FightingStyle style, String id, When when) {
        return new BookMove(style.id() + "." + id, Group.HITS, when, Key.ATTACK, Press.TAP);
    }

    private static BookMove special(SpecialMove move, When when) {
        return new BookMove(move.id(), partInACombo(move, when), when, Key.SPECIAL, Press.HOLD);
    }

    private MovesPage() {
    }
}
