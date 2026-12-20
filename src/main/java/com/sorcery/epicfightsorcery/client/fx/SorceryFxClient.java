package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.fx.FocusFxPayload;
import com.sorcery.epicfightsorcery.fx.FocusFxState;
import com.sorcery.epicfightsorcery.fx.HitFxPayload;
import com.sorcery.epicfightsorcery.fx.SorceryFx;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Client-only entry point for cursed energy effects. It takes the two effect packets in,
 * remembers per player what is going on, and calls the {@link SorceryFxHandler} that draws it.
 * <p>
 * The handler in use is {@link VanillaSorceryFx}, the temporary look made of vanilla particles,
 * until the presentation side sets its own with {@link #setHandler}.
 * <p>
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SorceryFxClient {

    /** Tunes how long after its expected end a stance with no "ended" packet is still drawn. */
    private static final int STANCE_GRACE_TICKS = 40;

    /**
     * What is going on, by the network id of the player it is about. Only players who are
     * charging or in the stance are in here. Everything that touches it runs on the client's
     * main thread, so a plain map is enough.
     */
    private static final Map<Integer, FocusFxState> STATES = new HashMap<>();

    private static SorceryFxHandler handler = new VanillaSorceryFx();

    public SorceryFxClient() {
        SorceryFx.setClientHandlers(SorceryFxClient::onFocusFx, SorceryFxClient::onHitFx);
        NeoForge.EVENT_BUS.addListener(SorceryFxClient::onClientTick);
    }

    /** Replaces what draws the effects. Call it from a client-only set-up class. */
    public static void setHandler(SorceryFxHandler newHandler) {
        handler = Objects.requireNonNull(newHandler, "newHandler");
    }

    private static void onFocusFx(FocusFxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        FocusFxState state = STATES.computeIfAbsent(payload.entityId(), id -> new FocusFxState());
        boolean isNew = state.accept(payload.phase(), payload.sequence(), payload.tick(), payload.durationTicks(), payload.focus());
        Entity entity = level.getEntity(payload.entityId());
        if (isNew && entity != null) {
            handler.focusPhase(level, entity, payload, state);
        }
        if (state.isIdle()) {
            STATES.remove(payload.entityId());
        }
    }

    private static void onHitFx(HitFxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            handler.hit(level, payload);
        }
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            // Not in a world. Network ids start over in the next one.
            STATES.clear();
            return;
        }
        if (STATES.isEmpty() || minecraft.isPaused()) {
            return;
        }
        long gameTime = level.getGameTime();
        Iterator<Map.Entry<Integer, FocusFxState>> entries = STATES.entrySet().iterator();
        while (entries.hasNext()) {
            Map.Entry<Integer, FocusFxState> entry = entries.next();
            FocusFxState state = entry.getValue();
            Entity entity = level.getEntity(entry.getKey());
            if (entity == null || entity.isRemoved()) {
                // The player left, died or went out of view; if they come back, the server says again what they do.
                entries.remove();
                continue;
            }
            if (state.stanceOverdue(gameTime, STANCE_GRACE_TICKS)) {
                state.dropStance();
            }
            if (state.isIdle()) {
                entries.remove();
                continue;
            }
            handler.focusTick(level, entity, state, gameTime);
        }
    }
}
