package com.sorcery.epicfightsorcery.fx;

import com.sorcery.epicfightsorcery.ce.CeModel;
import java.util.ArrayList;
import java.util.List;

/**
 * The server's memory of what it last told clients about one player's Focus effects, so that a
 * packet goes out only when something changes and not twenty times a second.
 * <p>
 * It also numbers the packets ({@link Event#sequence}) and counts the hits of one attack
 * ({@link #hitOrdinal}). One instance belongs to one player entity; it is not saved.
 * <p>
 * No Minecraft types, so it is unit tested without the game.
 */
public final class FocusFxTracker {

    /** What the Charge key is doing, as clients were last told. */
    public enum Charge { IDLE, CHARGING, FULL }

    /**
     * One thing to tell clients.
     *
     * @param phase         what changed
     * @param sequence      this player's packet number: 1 for the first, then one more each time
     * @param tick          the game time at which the phase began
     * @param durationTicks how long the phase is expected to last, 0 when that is not known
     */
    public record Event(FocusFxPhase phase, int sequence, long tick, int durationTicks) {}

    /** Tunes how long after a hit another hit of the same action still counts as the same attack. */
    public static final int SAME_ATTACK_TICKS = 10;

    private int sequence;

    private Charge charge = Charge.IDLE;
    private Event chargeEvent;

    private Event stanceEvent;

    private String lastAction;
    private long lastHitTick;
    private int hitOrdinal;

    // =====================================================================
    // Charging with the key
    // =====================================================================

    /**
     * Called every tick with what the Charge key did to the Focus in that tick.
     *
     * @param look        the tick's result; {@code NONE} when the key is up or nothing can be charged
     * @param gameTime    the current game time
     * @param ticksToFull how long a full charge would take from here, 0 when not known
     * @return what to tell clients, or null when nothing changed
     */
    public Event charge(CeModel.ChargeLook look, long gameTime, int ticksToFull) {
        Charge now = switch (look) {
            case CHARGING -> Charge.CHARGING;
            case JUST_FULL, FULL -> Charge.FULL;
            default -> Charge.IDLE;
        };
        if (now == charge) {
            return null;
        }
        FocusFxPhase phase;
        int duration = 0;
        if (now == Charge.CHARGING) {
            phase = FocusFxPhase.CHARGE_START;
            duration = Math.max(0, ticksToFull);
        } else if (now == Charge.FULL) {
            // "It became full just now" is worth a burst; "it was full all along" is not.
            phase = look == CeModel.ChargeLook.JUST_FULL || charge == Charge.CHARGING
                ? FocusFxPhase.CHARGE_FULL
                : FocusFxPhase.CHARGE_HOLD;
        } else {
            phase = FocusFxPhase.CHARGE_END;
        }
        charge = now;
        chargeEvent = next(phase, gameTime, duration);
        return chargeEvent;
    }

    public Charge charge() {
        return charge;
    }

    // =====================================================================
    // The stance
    // =====================================================================

    /** The wind-up began; a stance taken again while one is running simply starts over. */
    public Event stanceStarted(long gameTime, int windupTicks) {
        stanceEvent = next(FocusFxPhase.STANCE_START, gameTime, Math.max(0, windupTicks));
        return stanceEvent;
    }

    /**
     * The wind-up is over.
     *
     * @param done true when it ran to its end, false when it was cancelled
     * @return what to tell clients, or null when clients were never told that a stance began
     */
    public Event stanceEnded(boolean done, long gameTime) {
        if (!stanceActive()) {
            return null;
        }
        stanceEvent = next(done ? FocusFxPhase.STANCE_DONE : FocusFxPhase.STANCE_CANCELLED, gameTime, 0);
        return stanceEvent;
    }

    public boolean stanceActive() {
        return stanceEvent != null && stanceEvent.phase() == FocusFxPhase.STANCE_START;
    }

    // =====================================================================
    // For a client that starts watching in the middle
    // =====================================================================

    /**
     * What is going on right now, as the packets that first said so: empty when the player is
     * neither charging nor in the stance. A player who comes into view gets these, in the
     * order they were first sent.
     */
    public List<Event> current() {
        List<Event> events = new ArrayList<>(2);
        if (charge != Charge.IDLE && chargeEvent != null) {
            events.add(chargeEvent);
        }
        if (stanceActive()) {
            events.add(stanceEvent);
        }
        events.sort((a, b) -> Integer.compare(a.sequence(), b.sequence()));
        return events;
    }

    // =====================================================================
    // Hits
    // =====================================================================

    /**
     * Which hit of one attack this is: 1 for the first hit an action lands, 2 for the next hit
     * of the same action that follows within {@link #SAME_ATTACK_TICKS}, and so on.
     * <p>
     * This is the server's best count, not Epic Fight's own: Epic Fight does not say which part
     * of a move a hit belongs to. A move that hits three mobs in one tick counts 1, 2, 3.
     */
    public int hitOrdinal(String actionId, long gameTime) {
        boolean sameAttack = actionId.equals(lastAction)
            && gameTime >= lastHitTick && gameTime - lastHitTick <= SAME_ATTACK_TICKS;
        hitOrdinal = sameAttack ? hitOrdinal + 1 : 1;
        lastAction = actionId;
        lastHitTick = gameTime;
        return hitOrdinal;
    }

    private Event next(FocusFxPhase phase, long gameTime, int durationTicks) {
        sequence++;
        return new Event(phase, sequence, gameTime, durationTicks);
    }
}
