package com.sorcery.epicfightsorcery.book;

/**
 * One line of the guide on the Style page: a move, when it comes and what the player presses.
 * Its texts are found by {@link #id}. Plain Java, so that the lists can be tested without the game.
 *
 * @param id    the last part of its text keys
 * @param group the part of the page it stands in
 * @param when  what the player is doing when the key is pressed
 * @param key   what is pressed; which button that is, the player's own settings say
 * @param press how it is pressed
 */
public record BookMove(String id, Group group, When when, Key key, Press press) {

    /**
     * What a move is. The specials stand by what they do in a combo (the author, Dec 25). Every special has one of the
     * four: it needs no hit before it, or it comes after one and the enemy stays near, or it waits for a blow, or it ends the series.
     */
    public enum Group {
        HITS("hit", false),
        STARTERS("starter", true),
        EXTENDERS("extender", true),
        COUNTERS("counter", true),
        ENDERS("ender", true),
        ENERGY("energy", false);

        private final String id;
        private final boolean special;

        Group(String id, boolean special) {
            this.id = id;
            this.special = special;
        }

        public boolean special() {
            return this.special;
        }

        /** One word beside a special that follows a hit: what it does in a combo. A starter has none, the page's upper part is theirs. */
        public String roleKey() {
            return "book.epicfight_sorcery.moves.role." + this.id;
        }
    }

    public enum When {
        IN_A_ROW("in_a_row"),
        STANDING("standing"),
        /** The same with "left" or "right" held or right after a dodge to that side, or with "back" held. */
        TO_THE_SIDE("to_the_side"),
        BACKWARDS("backwards"),
        RUNNING("running"),
        IN_THE_AIR("in_the_air"),
        /** Right after a hit of the ground combo has landed; the next three with this movement key held. */
        AFTER_COMBO("after_combo"),
        COMBO_AND_SIDE("combo_and_side"),
        COMBO_AND_BACK("combo_and_back"),
        COMBO_AND_SNEAK("combo_and_sneak"),
        /** Right after the last hit of the ground combo has landed. */
        AFTER_LAST("after_last"),
        /** Right after the hit out of a run or the one in the air has landed: both open the same leap. */
        AFTER_SPRINT_OR_AIR("after_sprint_or_air"),
        /** Nothing has to be said about it. */
        ALWAYS("always");

        private final String id;

        When(String id) {
            this.id = id;
        }

        /** Does the move come only after a hit that has landed? */
        public boolean afterAHit() {
            return switch (this) {
                case AFTER_COMBO, COMBO_AND_SIDE, COMBO_AND_BACK, COMBO_AND_SNEAK, AFTER_LAST, AFTER_SPRINT_OR_AIR -> true;
                default -> false;
            };
        }

        /** A few words beside the move's name. */
        public String nameKey() {
            return "book.epicfight_sorcery.moves.when." + this.id;
        }
    }

    public enum Key { ATTACK, SPECIAL, CHARGE, GUARD, DODGE, BATTLE_MODE }

    public enum Press {
        TAP,
        HOLD,
        /** A tap does one thing and holding another; the description says which. */
        EITHER
    }

    public String nameKey() {
        return nameKey(this.id);
    }

    public static String nameKey(String id) {
        return "book.epicfight_sorcery.move." + id;
    }

    /** What is special about it, as a table ({@code client/book/HintTable}): a few words for a hit, a miss, a block. */
    public String descriptionKey() {
        return this.nameKey() + ".desc";
    }
}
