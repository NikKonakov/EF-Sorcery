package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * The Buffer in the running game (roadmap step 2.6): holding the Charge key moves cursed energy
 * into the Buffer, a Buffer that is left alone leaks slowly, and the next melee hit spends all
 * of it for extra damage.
 * <p>
 * Like {@link CursedEnergy}, this class only connects the game to {@link CeModel}. Everything
 * runs on the server. The client's part is one packet, "key down" or "key up".
 */
public final class BufferCharge {
    private BufferCharge() {}

    /** The leak runs once a second, not every tick, so clients get one update a second. */
    private static final int LEAK_INTERVAL_TICKS = 20;

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(BufferCharge::onPlayerTick);
        // Epic Fight posts this on the server just before it works out an attack's damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(BufferCharge::beforeHitDealt);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        // playToServer: this packet only ever travels from a client to the server.
        registrar.playToServer(ChargeKeyPayload.TYPE, ChargeKeyPayload.STREAM_CODEC, BufferCharge::onChargeKey);
    }

    // =====================================================================
    // The Charge key
    // =====================================================================

    /** A client says its Charge key went down or came up. Runs on the server's main thread. */
    private static void onChargeKey(ChargeKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            setKeyHeld(player, payload.held());
        }
    }

    /**
     * Remembers whether the player holds the Charge key. It is kept in an unsaved attachment on
     * the player entity, so it is gone after death or a relog, where the key counts as released
     * until the client says otherwise.
     */
    public static void setKeyHeld(ServerPlayer player, boolean held) {
        player.setData(SorceryAttachments.CHARGE_KEY_HELD, held);
    }

    /** True while the player is charging: the key is held and the player can act. */
    public static boolean isCharging(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHARGE_KEY_HELD) && player.isAlive() && !player.isSpectator();
    }

    // =====================================================================
    // Charging and leaking
    // =====================================================================

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (isCharging(player)) {
            charge(player);
        } else if (player.tickCount % LEAK_INTERVAL_TICKS == 0) {
            leak(player, LEAK_INTERVAL_TICKS);
        }
    }

    /**
     * One tick of charging for a Sorcerer: faster in a real fight than outside one, paid from
     * the cursed energy pool, and with no effect on movement. A full Buffer just holds.
     */
    public static void charge(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        CeModel.Charge charged = CeModel.chargeTick(
            data.getBuffer(), data.getCursedEnergy(), CombatTracker.isInCombat(player), SorceryConfig.ceTuning());
        // Both setters do nothing when the value did not change, so a full Buffer sends no updates.
        data.setBuffer(charged.buffer());
        data.setCursedEnergy(charged.cursedEnergy());
    }

    /** A Buffer that is not being charged leaks away slowly. */
    public static void leak(ServerPlayer player, int ticks) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getBuffer() > 0.0F) {
            data.setBuffer(CeModel.leak(data.getBuffer(), ticks, SorceryConfig.ceTuning()));
        }
    }

    // =====================================================================
    // The charged hit
    // =====================================================================

    /** A Sorcerer's own melee attack is about to deal damage: spend the Buffer on it. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        // For a melee hit the player is also the "direct" cause. For an arrow or a thrown
        // trident the direct cause is the projectile, and the Buffer stays for the next fist.
        if (event.getDamageSource().getDirectEntity() != player) {
            return;
        }
        float multiplier = spendOnHit(player);
        if (multiplier > 1.0F) {
            // attachDamageModifier is the way to change damage here; Epic Fight multiplies all
            // attached modifiers into the final number (AGENTS.md, known traps).
            event.getDamageSource().attachDamageModifier(ValueModifier.multiplier(multiplier));
        }
    }

    /**
     * Spends the whole Buffer on one hit and says how much stronger that makes it.
     *
     * @return the number to multiply the hit's damage by; 1 when there was nothing to spend
     */
    public static float spendOnHit(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !(data.getBuffer() > 0.0F)) {
            return 1.0F;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float strength = CeModel.armorStrength(player.getArmorValue(), tuning);
        float multiplier = CeModel.chargedHitMultiplier(data.getBuffer(), strength, tuning);
        data.setBuffer(0.0F);
        return multiplier;
    }
}
