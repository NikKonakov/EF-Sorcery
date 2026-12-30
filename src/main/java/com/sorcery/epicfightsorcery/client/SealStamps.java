package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.client.SpecialFrame.Piece;
import com.sorcery.epicfightsorcery.client.ui.UiTheme;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules.Situation;
import com.sorcery.epicfightsorcery.combat.special.ZoneMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The small stamps on the upper rim of the special's slot: with which movement key the special key can give a Black Flash. They say in a
 * look what a list of names said in lines (roadmap question 462).
 * <p>
 * Which keys those are is read from the card of each special ({@link SpecialCard}), so a changed key changes its stamp by itself.
 * <p>
 * Plain Java: {@code SealStampsTest} asks it without the game.
 */
final class SealStamps {
    private SealStamps() {}

    /** A key as a player says it, in the order of the row. The letters are its picture: # is ink. */
    enum Stamp {
        /** No movement key: somebody who stands. */
        STAND("..##..", "..##..", ".####.", "#.##.#", "..##..", ".#..#."),
        /** Left or right: an arrow to both sides. */
        SIDE("......", ".#..#.", "######", "######", ".#..#.", "......"),
        /** Down, onto the ground. */
        SNEAK("..##..", "..##..", "######", ".####.", "..##..", "######"),
        /** The backward key: an arrow that turns round. Only the Trickster has it, for the long rush after Push Off. */
        BACK("..#...", ".##...", "#####.", ".##..#", "..#..#", "...##."),
        /** Two arrows forward. */
        RUN("#..#..", ".#..#.", "..#..#", "..#..#", ".#..#.", "#..#..");

        private final String[] rows;

        Stamp(String... rows) {
            this.rows = rows;
        }

        private static Stamp of(Held held) {
            return switch (held) {
                case NONE -> STAND;
                case LEFT, RIGHT -> SIDE;
                case BACK -> BACK;
                case SNEAK -> SNEAK;
            };
        }
    }

    enum State {
        /** With the energy key this would be a Black Flash. */
        READY,
        /** It can be one, and not at this moment: the Focus is too low, or its blow would land too late. */
        DIM,
        /** It has been one twice in this Zone ({@code ZoneState.usedUp}). */
        CROSSED
    }

    /**
     * One special that can be a Black Flash.
     *
     * @param stamps with which keys it comes
     * @param zone   what the Zone makes of it, when this is about that move
     */
    record Way(SpecialMove move, Set<Stamp> stamps, Optional<ZoneMove> zone) {

        private boolean isUsedUp(Set<FlashMove> usedUp) {
            return usedUp.stream().anyMatch(this::delivers);
        }

        private boolean delivers(FlashMove flash) {
            if (zone.isPresent()) {
                return flash == ofTheZone(zone.get());
            }
            // Push Off itself is never one: the long rush after it is.
            return move == SpecialMove.CHASE_OFF ? flash == FlashMove.LONG_RUSH : move.hits().contains(flash.blow());
        }
    }

    /** A new Zone special does not compile without its Black Flash. */
    private static FlashMove ofTheZone(ZoneMove move) {
        return switch (move) {
            case GLIDE -> FlashMove.ZONE_GLIDE;
            case SHADOW -> FlashMove.ZONE_SHADOW;
            case ROLLER -> FlashMove.ZONE_ROLLER;
            case BREACH -> FlashMove.ZONE_BREACH;
        };
    }

    /** Every special of this style that can be a Black Flash, with its keys. The last hit of a series is none: there the energy is timed, and no key is held. */
    static List<Way> ways(FightingStyle style, boolean isInZone) {
        List<Way> ways = new ArrayList<>();
        for (SpecialCard card : SpecialCard.all()) {
            if (card.style() != style) {
                continue;
            }
            if (FlashMove.leadsToOne(card.move(), style)) {
                ways.add(new Way(card.move(), stampsOf(card), Optional.empty()));
            }
            if (isInZone && card.inTheZone().isPresent()) {
                ways.add(new Way(card.move(), EnumSet.of(Stamp.RUN), card.inTheZone()));
            }
        }
        return ways;
    }

    private static Set<Stamp> stampsOf(SpecialCard card) {
        Set<Stamp> stamps = EnumSet.noneOf(Stamp.class);
        card.keys().forEach(key -> stamps.add(Stamp.of(key.held())));
        if (card.openings().contains(Situation.STANDING)) {
            stamps.add(Stamp.STAND);
        }
        if (card.openings().contains(Situation.RUNNING)) {
            stamps.add(Stamp.RUN);
        }
        return stamps;
    }

    /**
     * The row of stamps. Two specials can share a key, as on the run in the Zone: the stamp is ready when one of them is, and crossed out
     * only when all of them are used up.
     *
     * @param isReady would it be a Black Flash with the energy key on?
     */
    static Map<Stamp, State> states(List<Way> ways, Set<FlashMove> usedUp, Predicate<Way> isReady) {
        Map<Stamp, State> states = new EnumMap<>(Stamp.class);
        for (Way way : ways) {
            State state = way.isUsedUp(usedUp) ? State.CROSSED : isReady.test(way) ? State.READY : State.DIM;
            // The better one of the two: they stand in this order in State.
            way.stamps().forEach(stamp -> states.merge(stamp, state, (one, other) -> one.compareTo(other) <= 0 ? one : other));
        }
        return states;
    }

    /** A stamp is so wide and so high. */
    static final int SIZE = 8;
    private static final int GAP = 1;
    /** They reach over the window's edge up to the row of the moves that rest, and no higher. */
    private static final int TOP = -SpecialCooldownView.GAP_TO_SLOT;

    static List<Piece> pieces(Map<Stamp, State> states) {
        List<Piece> pieces = new ArrayList<>();
        int x = (SpecialWindow.SIZE - states.size() * SIZE - (states.size() - 1) * GAP) / 2;
        // An EnumMap goes through its keys in the order of the row.
        for (Map.Entry<Stamp, State> entry : states.entrySet()) {
            stamp(pieces, entry.getKey(), entry.getValue(), x);
            x += SIZE + GAP;
        }
        return pieces;
    }

    private static void stamp(List<Piece> pieces, Stamp stamp, State state, int left) {
        // Paper without its four corners.
        int paper = state == State.READY ? UiTheme.PAPER : UiTheme.PAPER_DIM;
        pieces.add(new Piece(left + 1, TOP, SIZE - 2, SIZE, paper));
        pieces.add(new Piece(left, TOP + 1, SIZE, SIZE - 2, paper));
        for (int row = 0; row < stamp.rows.length; row++) {
            for (int column = 0; column < stamp.rows[row].length(); column++) {
                if (stamp.rows[row].charAt(column) == '#') {
                    pieces.add(Piece.dot(left + 1 + column, TOP + 1 + row, UiTheme.INK));
                }
            }
        }
        if (state == State.CROSSED) {
            // One stroke of the brush from corner to corner.
            for (int i = 0; i < SIZE; i++) {
                pieces.add(Piece.dot(left + i, TOP + SIZE - 1 - i, SpecialFrame.FLASH_RED));
                if (i > 0) {
                    pieces.add(Piece.dot(left + i, TOP + SIZE - i, SpecialFrame.FLASH_BLACK));
                }
            }
        }
    }
}
