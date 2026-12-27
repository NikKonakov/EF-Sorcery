package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.EnergyShown;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.Chasing;
import com.sorcery.epicfightsorcery.special.SpecialBlows;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.Util;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Tells a Sorcerer what his Focus is doing, so that he understands it without reading (step 4 of the new
 * rules of the Focus): his own game is told about the key, the mix and each gain ({@link FocusSignsPayload}),
 * a sound tells him that the key went on, his fists burn while the next blow really carries energy, and
 * until his first blow with energy a line shows him the key. A press during an ordinary special is shown and
 * heard only when that special is over, because it is the blow after it that gets the energy
 * ({@link FocusSigns#showsKeyOn}).
 * <p>
 * Like {@link FocusCharge}, this class only connects. The server's part runs from the player tick.
 */
public final class FocusSignals {
    private FocusSignals() {}

    /** Tunes how often the line about the key comes back while it still applies. The game shows it for about three seconds. */
    private static final int LINE_INTERVAL_TICKS = 200;

    /** The game time at which each player was last shown the line about the key. Server thread only; forgets a player who left. */
    private static final Map<ServerPlayer, Long> LINE_SHOWN_AT = new WeakHashMap<>();

    /** What each player was last told the Focus was too low for. Only tests read it. */
    private static final Map<ServerPlayer, Float> TOO_LITTLE = new WeakHashMap<>();

    /** How often each player's press came too late. Only tests read it. */
    private static final Map<ServerPlayer, Integer> TOO_LATE = new WeakHashMap<>();

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(FocusSignsPayload.TYPE, FocusSignsPayload.STREAM_CODEC, FocusSignals::onSigns);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onSigns(FocusSignsPayload payload, IPayloadContext context) {
        context.player().getData(SorceryAttachments.FOCUS_SIGNS)
            .told(payload.keyOn(), payload.mixTicksLeft(), payload.gain(), payload.doubled(), Util.getMillis());
        if (payload.needed() > 0.0F) {
            context.player().getData(SorceryAttachments.FOCUS_SIGNS).toldShort(payload.needed(), payload.held(), Util.getMillis());
        }
    }

    /** Server, every tick of a player: the key went on or off for what he does now or next, its sound, the line. */
    static void tick(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        boolean keyOn = FocusCharge.asksEnergy(player);
        boolean shown = showsKeyOn(player);
        // The key object is new after a respawn, so a new player entity is told first of all.
        boolean changed = player.getData(SorceryAttachments.ENERGY_KEY).tell(shown);
        if (changed) {
            send(player, shown, 0.0F, false, 0.0F, 0.0F);
        }
        boolean carries = FocusCharge.nextBlowTakes(player);
        // Heard once, when the key goes on for what comes now, and only when the next blow will really carry energy, like the fire on his
        // fists: with too little Focus a dull knock says so, to him alone. A press during an ordinary special is heard when that special is over.
        if (changed && shown && carries) {
            ChargeEffects.energyOn(player);
        } else if (changed && shown && FocusCharge.ticksSinceKeyDown(player) >= 0) {
            // Not for a press that was a timed hit: its Focus has just gone into that hit, and what is left may be too little.
            ChargeEffects.keyRefused(player);
        }
        if (!keyOn && carries && !data.knowsEnergyKey() && CombatTracker.isInCombat(player)) {
            showTheKey(player);
        }
    }

    /** A special of this player is running that has no energy, and none is on its way: nothing of the key reaches it any more. */
    private static boolean isInOrdinarySpecial(ServerPlayer player) {
        return SpecialMoves.moveRunning(player).isPresent() && !SpecialBlows.beganWithEnergy(player) && !SpecialBlows.isTheFocusComing(player);
    }

    /** What his own game is told about the key ({@link FocusSigns#showsKeyOn}). */
    private static boolean showsKeyOn(ServerPlayer player) {
        return FocusSigns.showsKeyOn(FocusCharge.asksEnergy(player), isInOrdinarySpecial(player), Chasing.keyCountsInTheSpecial(player),
            player.getData(SorceryAttachments.ENERGY_KEY).wasToldOn());
    }

    /**
     * Server. What everybody sees of the Focus this player is about to spend. It is asked in every tick of every player, so it
     * asks the cheap questions first.
     */
    public static EnergyShown shown(ServerPlayer player) {
        if (!SorceryPlayers.get(player).isSorcerer() || ChargeEffects.hidden(player)) {
            return EnergyShown.NONE;
        }
        if (SpecialMoves.moveRunning(player).isPresent()) {
            // An ordinary special shows none, although the blow after it may have some. While the Focus is on its way to it, or a press counts already for what
            // follows it, it is the Focus that is seen.
            return SpecialBlows.isTheFocusComing(player) || isInOrdinarySpecial(player) && Chasing.keyCountsInTheSpecial(player) ? EnergyShown.NEXT_BLOW
                : isInOrdinarySpecial(player) ? EnergyShown.NONE : EnergyShown.SPECIAL;
        }
        return FocusCharge.asksEnergy(player) && FocusCharge.nextBlowTakes(player) ? EnergyShown.NEXT_BLOW : EnergyShown.NONE;
    }

    /** Server. The Focus of this player has just grown by good fighting. */
    static void gained(ServerPlayer player, float gain, boolean doubled) {
        // About the key it repeats what the tick has told: only the tick changes that, so no change is ever sent without its sound.
        send(player, player.getData(SorceryAttachments.ENERGY_KEY).wasToldOn(), gain, doubled, 0.0F, 0.0F);
    }

    /**
     * Server. The energy key was on, and a part of his special does not come because the Focus holds too little for it. He sees how much was missing, on the
     * Focus and round the crosshair, and hears the knock of a refused key (the author: "show him that he had not enough Focus").
     *
     * @param needed what the Focus would have had to hold, 0 to 1
     * @param held   what it holds for that, 0 to 1
     */
    public static void tooLittle(ServerPlayer player, float needed, float held) {
        if (!(needed > 0.0F) || needed > 1.0F) {
            return;
        }
        TOO_LITTLE.put(player, needed);
        ChargeEffects.keyRefused(player);
        send(player, player.getData(SorceryAttachments.ENERGY_KEY).wasToldOn(), 0.0F, false, needed, held);
    }

    /** Server. The energy key went down in a special that takes the Focus only at its start ({@code special/WhenFocusCounts}): the knock of a refused key. */
    public static void tooLate(ServerPlayer player) {
        TOO_LATE.merge(player, 1, Integer::sum);
        ChargeEffects.keyRefused(player);
    }

    /** For a GameTest: how often he was told that. */
    public static int timesTooLate(ServerPlayer player) {
        return TOO_LATE.getOrDefault(player, 0);
    }

    /** For a GameTest: what the Focus would have had to hold when this player was last told so; 0 = he never was. */
    public static float lastTooLittle(ServerPlayer player) {
        return TOO_LITTLE.getOrDefault(player, 0.0F);
    }

    private static void send(ServerPlayer player, boolean keyOn, float gain, boolean doubled, float needed, float held) {
        PacketDistributor.sendToPlayer(player, new FocusSignsPayload(keyOn, FocusGain.mixTicksLeft(player), gain, doubled, needed, held));
    }

    /**
     * The line over the hotbar: "[key]: energy for your next hit". The key's name is filled in by the
     * player's own game, which knows what he bound it to.
     */
    private static void showTheKey(ServerPlayer player) {
        long now = player.level().getGameTime();
        Long shownAt = LINE_SHOWN_AT.get(player);
        if (shownAt != null && now >= shownAt && now - shownAt < LINE_INTERVAL_TICKS) {
            return;
        }
        LINE_SHOWN_AT.put(player, now);
        player.displayClientMessage(
            Component.translatable("hud.epicfight_sorcery.energy_key_line", Component.keybind("key.epicfight_sorcery.charge")), true);
    }

    /** For a GameTest: was this player shown the line about the key, and not longer ago than it comes back? */
    public static boolean wasShownTheKey(ServerPlayer player) {
        return LINE_SHOWN_AT.containsKey(player);
    }

    /** For a GameTest: the game keeps a stand-in player between tests. */
    public static void forget(ServerPlayer player) {
        LINE_SHOWN_AT.remove(player);
        TOO_LITTLE.remove(player);
        TOO_LATE.remove(player);
    }
}
