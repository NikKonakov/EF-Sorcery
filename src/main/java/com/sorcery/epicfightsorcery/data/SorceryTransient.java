package com.sorcery.epicfightsorcery.data;

import com.sorcery.epicfightsorcery.ce.StanceWindup;
import com.sorcery.epicfightsorcery.combat.CombatState;
import javax.annotation.Nullable;

/**
 * Everything the server keeps about one player that is not saved: the fights they are in, a
 * held Charge key, the stance wind-up, the debug switches and what their clients were last told.
 * <p>
 * {@link SorceryData} is the saved half of a player's state; this is the unsaved half. It is
 * one object on the player entity (the attachment {@code epicfight_sorcery:transient}), so it
 * disappears with that entity: a player who logs out, dies or leaves the End comes back with a
 * fresh one, and no clean-up code is needed for any of it. Reach it through
 * {@link SorceryPlayers#transientState}.
 * <p>
 * It replaces five separate attachments and two static lists keyed by player. A new piece of
 * unsaved per-player state goes in here as one more field, not into a static map.
 * <p>
 * Server only. The class itself has no game logic; each field belongs to the feature named in
 * its comment.
 */
public final class SorceryTransient {

    /** The fights the player is in right now (roadmap step 2.2). {@code combat/CombatTracker} feeds and reads it. */
    private final CombatState combat = new CombatState();

    /** The wind-up of the stance taken on entering battle mode. {@code ce/BufferCharge} runs it. */
    private final StanceWindup stance = new StanceWindup();

    /** Whether the player holds the Charge key (roadmap step 2.6). Released until the client says otherwise. */
    private boolean chargeKeyHeld;

    /** {@code /sorcery debug hits}: a chat line for every melee hit. */
    private boolean debugHits;

    /** {@code /sorcery debug guard}: chat lines for guards, blocks and payments. */
    private boolean debugGuard;

    /** The shown part of the view as it was last sent to clients; null until the first sync. */
    @Nullable
    private SorceryView.Shown shownSent;

    /** The own part of the view as it was last sent to the player's client; null until the first sync. */
    @Nullable
    private SorceryView.Own ownSent;

    public CombatState combat() {
        return combat;
    }

    public StanceWindup stance() {
        return stance;
    }

    public boolean isChargeKeyHeld() {
        return chargeKeyHeld;
    }

    public void setChargeKeyHeld(boolean held) {
        chargeKeyHeld = held;
    }

    public boolean isDebugHits() {
        return debugHits;
    }

    public void setDebugHits(boolean on) {
        debugHits = on;
    }

    public boolean isDebugGuard() {
        return debugGuard;
    }

    public void setDebugGuard(boolean on) {
        debugGuard = on;
    }

    @Nullable
    public SorceryView.Shown shownSent() {
        return shownSent;
    }

    @Nullable
    public SorceryView.Own ownSent() {
        return ownSent;
    }

    /** Called by {@link SorceryPlayers} right after it sent these two parts. */
    void rememberSent(SorceryView.Shown shown, SorceryView.Own own) {
        shownSent = shown;
        ownSent = own;
    }
}
