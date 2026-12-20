package com.sorcery.epicfightsorcery.data;

import javax.annotation.Nullable;

/**
 * Who has to be sent a player's state this tick. Plain Java, so the rule has a unit test.
 * <p>
 * The server builds the two small parts of the view every tick and compares them with the
 * copies it sent last. Records compare by their values, so "is it different" is one call. A
 * part that did not change is not sent, which is why a player at rest costs no packets.
 *
 * @param toOwner    the player's own client gets an update
 * @param toWatchers the clients of everyone who sees the player get an update
 */
public record SyncPlan(boolean toOwner, boolean toWatchers) {

    /**
     * @param shownSent       the shown part as it was last sent; null when nothing was sent yet
     * @param ownSent         the own part as it was last sent; null when nothing was sent yet
     * @param shown           the shown part now
     * @param own             the own part now
     * @param progressChanged the progress part (CE steps, feats, the book's flags) changed since the last sync
     */
    public static SyncPlan of(@Nullable SorceryView.Shown shownSent, @Nullable SorceryView.Own ownSent,
                              SorceryView.Shown shown, SorceryView.Own own, boolean progressChanged) {
        boolean shownChanged = !shown.equals(shownSent);
        boolean ownChanged = !own.equals(ownSent);
        // The owner's client draws all three parts. Watchers get only the shown part.
        return new SyncPlan(shownChanged || ownChanged || progressChanged, shownChanged);
    }

    /** True when at least one packet goes out. */
    public boolean sendsAnything() {
        return toOwner || toWatchers;
    }
}
