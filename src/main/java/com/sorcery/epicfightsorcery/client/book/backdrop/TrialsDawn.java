package com.sorcery.epicfightsorcery.client.book.backdrop;

/**
 * Lets the light of the Trials page grow slowly when the player has done something, instead of
 * jumping. It keeps the light the page showed last. So the new gold also spreads before the eyes of
 * a player who opens the book after the deed. The backdrop and the frame ask it for the light.
 * <p>
 * No Minecraft classes: it is told the time.
 */
public final class TrialsDawn {

    /** Tunes how long new gold takes to spread. */
    static final int GROWS_FOR = 1800;

    private TrialsLight from;
    private TrialsLight to = TrialsLight.NONE;
    private long since;

    /** The page is open and this is what the player has done. Call it whenever that may have changed. */
    public void show(TrialsLight light, long millis) {
        if (light.equals(this.to) && this.from != null) {
            return;
        }
        // The first look, or a progress that was taken back or belongs to another world: there is nothing that grew.
        TrialsLight now = this.at(millis);
        this.from = this.from != null && light.isAtLeast(this.to) ? now : light;
        this.to = light;
        this.since = millis;
    }

    /** The light at this moment. */
    public TrialsLight at(long millis) {
        if (this.from == null) {
            return this.to;
        }
        double way = Math.clamp((millis - this.since) / (double) GROWS_FOR, 0.0, 1.0);
        return this.from.towards(this.to, way * way * (3.0 - 2.0 * way));
    }
}
