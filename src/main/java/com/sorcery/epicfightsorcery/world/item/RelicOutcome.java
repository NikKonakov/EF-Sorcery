package com.sorcery.epicfightsorcery.world.item;

/**
 * What happens when a player finishes eating a Cursed Relic.
 * <p>
 * The rule sits here, away from the item class, so a unit test can check it
 * without starting the game ({@code RelicOutcomeTest}).
 */
public enum RelicOutcome {

    /** A Human's first relic: it is used up and the player is marked as "has eaten a relic". */
    ACCEPTED("message.epicfight_sorcery.relic.accepted"),
    /** A Sorcerer does not eat it but changes the fighting style with it, in the book: it is not used up. */
    REFUSED_SORCERER("message.epicfight_sorcery.relic.sorcerer"),
    /** A Human who already ate one: it is not used up. */
    REFUSED_ALREADY_EATEN("message.epicfight_sorcery.relic.already_eaten");

    private final String messageKey;

    RelicOutcome(String messageKey) {
        this.messageKey = messageKey;
    }

    /** The lang key of the line shown above the hotbar. */
    public String messageKey() {
        return this.messageKey;
    }

    /** The rule: a relic works once per player, and only for a Human. */
    public static RelicOutcome decide(boolean sorcerer, boolean relicEaten) {
        if (sorcerer) {
            return REFUSED_SORCERER;
        }
        if (relicEaten) {
            return REFUSED_ALREADY_EATEN;
        }
        return ACCEPTED;
    }
}
