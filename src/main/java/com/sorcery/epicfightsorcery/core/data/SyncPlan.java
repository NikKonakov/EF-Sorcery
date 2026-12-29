package com.sorcery.epicfightsorcery.core.data;

import javax.annotation.Nullable;

/**
 * Who has to be sent a player's state this tick. Plain Java, so the rule has a unit test.
 * <p>
 * The server builds the view every tick and compares it with the one it sent last. Records
 * compare by their values, so "is it different" is one call, and a value that is worked out and
 * not stored, such as "in a stance", is noticed like any other.
 *
 * @param toOwner    the player's own client gets an update
 * @param toWatchers the clients of everyone who sees the player get an update
 */
public record SyncPlan(boolean toOwner, boolean toWatchers) {

    /**
     * @param sent            the view as it was last sent, without progress; null when nothing was sent yet
     * @param now             the view now, without progress
     * @param progressChanged the progress part (CE steps, feats, the book's flags) changed since the last sync
     */
    public static SyncPlan of(@Nullable SorceryView sent, SorceryView now, boolean progressChanged) {
        if (now.equals(sent)) {
            // The usual case: nothing a client draws has changed.
            return new SyncPlan(progressChanged, false);
        }
        return new SyncPlan(true, sent == null || !now.forWatchers().equals(sent.forWatchers()));
    }
}
