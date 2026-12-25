package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.Key;
import com.sorcery.epicfightsorcery.book.BookMove.Press;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialRules;
import com.sorcery.epicfightsorcery.special.SpecialRules.Situation;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The guide to the moves on the Style page (the author's request of Dec 24: "a guide for the
 * moveset is missing"): what each fighting style can do and with which key.
 * <p>
 * The specials come from the rules in {@code special/}. So a move that is new there, gone or at
 * another moment changes this page by itself; written by hand are only its two texts in
 * {@code en_us.json}, and {@code BookLangTest} fails while they are missing.
 */
public final class MovesPage {

    private static final BookMove BLOCK = new BookMove("block", Group.ENERGY, When.ALWAYS, Key.GUARD, Press.HOLD);
    private static final BookMove DASH = new BookMove("dash", Group.ENERGY, When.ALWAYS, Key.DODGE, Press.TAP);
    /** What every Sorcerer can do, whatever the style. */
    private static final List<BookMove> FOR_ALL = List.of(
            new BookMove("charge", Group.ENERGY, When.ALWAYS, Key.CHARGE, Press.EITHER),
            BLOCK,
            new BookMove("parry", Group.ENERGY, When.ALWAYS, Key.GUARD, Press.IN_TIME),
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

    /**
     * The specials as the rules give them: first the leaps out of a hit that landed, for a style that
     * has them, then what the key gives without one. {@code special/} is asked, so this list cannot
     * say anything else than the game does.
     */
    private static List<BookMove> specials(FightingStyle style) {
        List<BookMove> specials = new ArrayList<>();
        boolean chases = ChaseRules.chases(style);
        if (chases) {
            for (ChaseRules.Opening landed : ChaseRules.Opening.values()) {
                specials.add(special(ChaseRules.after(landed), whenAfter(landed)));
                if (landed == ChaseRules.Opening.COMBO) {
                    addLeapsByKey(specials);
                }
            }
        }
        for (Situation situation : Situation.values()) {
            // For a style that chases, standing or running matters less than that no hit has landed.
            SpecialRules.pick(style, situation)
                    .map(move -> special(move, chases ? When.NO_HIT : whenIn(situation)))
                    .filter(move -> !specials.contains(move))
                    .ifPresent(specials::add);
        }
        return specials;
    }

    /** What a held movement key makes of the leap after a combo hit. */
    private static void addLeapsByKey(List<BookMove> specials) {
        for (ChaseRules.Held held : ChaseRules.Held.values()) {
            SpecialMove move = ChaseRules.towards(held);
            // Left and right are one move.
            if (move != null && specials.stream().noneMatch(other -> other.id().equals(move.id()))) {
                specials.add(special(move, whenHeld(held)));
            }
        }
    }

    /**
     * The names of the leaps after which the key gives this move too, besides its own moment
     * ({@link BookMove#when}). Empty for every move that is no leap. A leap that throws the enemy away is not named: only a
     * broken block lets the next one follow it, and its own text says so.
     */
    public static List<String> leapsBefore(BookMove move) {
        return Arrays.stream(SpecialMove.values())
                .filter(leap -> leap.isLeap() && ChaseRules.leavesHimStanding(leap) && ChaseRules.after(leap).id().equals(move.id()))
                .map(leap -> BookMove.nameKey(leap.id())).toList();
    }

    /** The names of the leaps in the order in which one leads to the next, from the leap after a combo hit on. */
    public static List<String> chain() {
        List<String> names = new ArrayList<>();
        SpecialMove leap = ChaseRules.after(ChaseRules.Opening.COMBO);
        while (!names.contains(BookMove.nameKey(leap.id()))) {
            names.add(BookMove.nameKey(leap.id()));
            leap = ChaseRules.after(leap);
        }
        return names;
    }

    /**
     * What this style does with a move that every Sorcerer has: its block and its dash are its own
     * ({@code defense/StyleDefense}). Empty for the other moves.
     */
    public static Optional<String> styleKey(FightingStyle style, BookMove move) {
        return OWN_IN_EVERY_STYLE.contains(move) ? Optional.of(move.nameKey() + "." + style.id()) : Optional.empty();
    }

    private static When whenAfter(ChaseRules.Opening landed) {
        return switch (landed) {
            case COMBO -> When.AFTER_COMBO;
            case LAST -> When.AFTER_LAST;
            case SPRINT -> When.AFTER_SPRINT;
            case AIR -> When.AFTER_AIR;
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
            // The rules give no special here.
            case NONE -> When.ALWAYS;
        };
    }

    /** The moves of one part of the page. */
    public static List<BookMove> part(List<BookMove> moves, Group group) {
        return moves.stream().filter(move -> move.group() == group).toList();
    }

    /**
     * The line under the specials. For a style that chases it is given how many leaps one chase has with a
     * charged Focus, how many without, and the leaps in their order ({@link #chain}).
     */
    public static String noteKey(FightingStyle style) {
        return "book.epicfight_sorcery.moves.note." + (ChaseRules.chases(style) ? "chase" : "after_punch");
    }

    private static BookMove hit(FightingStyle style, String id, When when) {
        return new BookMove(style.id() + "." + id, Group.HITS, when, Key.ATTACK, Press.TAP);
    }

    private static BookMove special(SpecialMove move, When when) {
        return new BookMove(move.id(), Group.SPECIALS, when, Key.SPECIAL, Press.HOLD);
    }

    private MovesPage() {
    }
}
