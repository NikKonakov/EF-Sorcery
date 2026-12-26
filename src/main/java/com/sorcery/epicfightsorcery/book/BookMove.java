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
     * The parts of the page. The specials stand by what they do in a combo (the author, Dec 25). Every special has one of the
     * four: it needs no hit before it, or it comes after one and the enemy stays near, or it waits for a blow, or it ends the series.
     */
    public enum Group {
        HITS("hits", false),
        STARTERS("starters", true),
        EXTENDERS("extenders", true),
        COUNTERS("counters", true),
        ENDERS("enders", true),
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

        /** A few words beside the name: what makes a special one of these. Only for the parts of the specials. */
        public String ruleKey() {
            return this.nameKey() + ".rule";
        }

        public String nameKey() {
            return "book.epicfight_sorcery.moves." + this.id;
        }
    }

    public enum When {
        IN_A_ROW("in_a_row"),
        STANDING("standing"),
        /** The same with "left" or "right" held, and after a hit of the ground combo too. */
        TO_THE_SIDE("to_the_side"),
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
        boolean afterAHit() {
            return switch (this) {
                case AFTER_COMBO, COMBO_AND_SIDE, COMBO_AND_BACK, COMBO_AND_SNEAK, AFTER_LAST, AFTER_SPRINT_OR_AIR -> true;
                default -> false;
            };
        }

        /** A few words beside the move's name. */
        public String nameKey() {
            return "book.epicfight_sorcery.moves.when." + this.id;
        }

        /**
         * The same as a sentence for the cursor. It may name the keys for left, right, back and sneak, in this order.
         */
        public String sentenceKey() {
            return "book.epicfight_sorcery.moves.at." + this.id;
        }
    }

    public enum Key { ATTACK, SPECIAL, CHARGE, GUARD, DODGE }

    public enum Press {
        TAP("tap"),
        HOLD("hold"),
        /** A tap does one thing and holding another; the description says which. */
        EITHER("either"),
        /** Just before a blow lands. */
        IN_TIME("in_time");

        private final String id;

        Press(String id) {
            this.id = id;
        }

        /** One or two words beside the key. A {@link #TAP} has none: there the key says enough. */
        public String nameKey() {
            return "book.epicfight_sorcery.moves.press." + this.id;
        }

        /** The same as a sentence with the key's name in it. */
        public String sentenceKey() {
            return "book.epicfight_sorcery.moves.how." + this.id;
        }
    }

    public String nameKey() {
        return nameKey(this.id);
    }

    public static String nameKey(String id) {
        return "book.epicfight_sorcery.move." + id;
    }

    public String descriptionKey() {
        return this.nameKey() + ".desc";
    }
}
