package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.fx.FocusFxPayload;
import com.sorcery.epicfightsorcery.fx.FocusFxState;
import com.sorcery.epicfightsorcery.fx.HitFxPayload;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;

/**
 * What draws the cursed energy effects on a client. This is the one place the presentation
 * side plugs into: write a class with these three methods and hand it to
 * {@link SorceryFxClient#setHandler}. The fight rules, the packets and the bookkeeping of who
 * is charging stay as they are.
 * <p>
 * All three methods run on the client's main thread. They may spawn particles, play sounds and
 * start animations; they must not change game state.
 */
public interface SorceryFxHandler {

    /**
     * A change arrived for a player the client can see: a charge started, became full or
     * ended, or the stance began or ended. Use it for one-off effects such as a burst or a
     * sound; what lasts is drawn in {@link #focusTick}.
     *
     * @param entity the player it is about
     * @param event  the packet, with the phase, its start tick, its length and the Focus
     * @param state  what is going on for that player after this change
     */
    void focusPhase(ClientLevel level, Entity entity, FocusFxPayload event, FocusFxState state);

    /**
     * Called every client tick for every visible player who is charging, holding a full Focus
     * or winding the stance up. Use it for effects that last: an aura, a glow, a loop.
     *
     * @param gameTime the level's game time, the same clock as the ticks in the packets
     */
    void focusTick(ClientLevel level, Entity entity, FocusFxState state, long gameTime);

    /** A Sorcerer's melee hit has landed. The packet says where, in which direction and how hard. */
    void hit(ClientLevel level, HitFxPayload event);
}
