package com.sorcery.epicfightsorcery.book;

import com.sorcery.epicfightsorcery.book.BookMove.Group;
import com.sorcery.epicfightsorcery.book.BookMove.Key;
import com.sorcery.epicfightsorcery.book.BookMove.Press;
import com.sorcery.epicfightsorcery.book.BookMove.When;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import java.util.ArrayList;
import java.util.List;

/**
 * The guide to the moves on the Style page (the author's request of Dec 24: "a guide for the
 * moveset is missing"): what each fighting style can do and with which key.
 * <p>
 * A new move is one line in {@link #specials} and two texts in {@code en_us.json}. The rules of the
 * specials are in {@code special/}; {@code MovesPageTest} asks them, so a move that changes its
 * moment there and not here fails the build.
 */
public final class MovesPage {

    /** What every Sorcerer can do, whatever the style. */
    private static final List<BookMove> FOR_ALL = List.of(
            new BookMove("charge", Group.ENERGY, When.ALWAYS, Key.CHARGE, Press.HOLD),
            new BookMove("block", Group.ENERGY, When.ALWAYS, Key.GUARD, Press.HOLD),
            new BookMove("parry", Group.ENERGY, When.ALWAYS, Key.GUARD, Press.IN_TIME),
            new BookMove("dash", Group.ENERGY, When.ALWAYS, Key.DODGE, Press.TAP));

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

    private static List<BookMove> specials(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> List.of(
                    special(SpecialMove.RETURN_BLOW, When.STANDING),
                    special(SpecialMove.GUARD_CRASH, When.RUNNING));
            case STEP_IN -> List.of(
                    special(SpecialMove.FINAL_BLOW, When.STANDING),
                    special(SpecialMove.SLIDE, When.RUNNING));
            case BRACED -> List.of(
                    special(SpecialMove.LIFT_SLAM, When.STANDING),
                    special(SpecialMove.DROPKICK, When.RUNNING),
                    special(SpecialMove.ELBOW_DROP, When.IN_THE_AIR));
            case FOLDING -> List.of(
                    special(SpecialMove.CHASE_FORWARD, When.AFTER_COMBO),
                    special(SpecialMove.CHASE_UP, When.AFTER_SPRINT),
                    special(SpecialMove.CHASE_DOWN, When.AFTER_AIR),
                    special(SpecialMove.CHASE_START, When.NO_HIT));
        };
    }

    /** The moves of one part of the page. */
    public static List<BookMove> part(List<BookMove> moves, Group group) {
        return moves.stream().filter(move -> move.group() == group).toList();
    }

    /**
     * The line under the specials. For Folding it holds two numbers: how many leaps one chase has
     * with a charged Focus, and how many without.
     */
    public static String noteKey(FightingStyle style) {
        return "book.epicfight_sorcery.moves.note." + (style == FightingStyle.FOLDING ? "chase" : "after_punch");
    }

    /** The name of a fighting style as the player reads it. */
    public static String styleKey(FightingStyle style) {
        return "book.epicfight_sorcery.fighting_style." + style.id();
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
