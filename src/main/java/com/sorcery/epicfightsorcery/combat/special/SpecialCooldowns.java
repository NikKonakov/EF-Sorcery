package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The cooldowns of the specials that prolong a combo ({@link SpecialCooldown}), in the running game. The server decides: it starts
 * one when the move begins and refuses the move until it is over. The player's own client gets the list, so that it asks itself the same
 * before it sends a press, and the slot can show what waits and for how long ({@link #of(Player)}).
 * <p>
 * A death, another style, the way back to Human and {@link #clear} end them. They are not saved. {@code /sorcery test cooldowns}
 * ({@link #toggleForTest}) does without them: a tester asks for the same special again and again.
 */
public final class SpecialCooldowns {
    private SpecialCooldowns() {}

    /** Called by {@link SpecialMoves#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(SpecialCooldowns::onChangedDimension);
        NeoForge.EVENT_BUS.addListener(SpecialCooldowns::onClone);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(SpecialCooldownsPayload.TYPE, SpecialCooldownsPayload.STREAM_CODEC, SpecialCooldowns::onPayload);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onPayload(SpecialCooldownsPayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.SPECIAL_COOLDOWNS, payload.waiting());
    }

    /** The server's player stays the same one, the client makes a new one that knows of nothing. */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !kept(player).isEmpty()) {
            PacketDistributor.sendToPlayer(player, new SpecialCooldownsPayload(kept(player)));
        }
    }

    /** A new player object, after a death or on the way out of the End, keeps the test switch. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && isOffForTest(before)) {
            player.setData(SorceryAttachments.NO_COOLDOWNS_FOR_TEST, true);
        }
    }

    /** Both sides. Every special of this player that has to wait now, the one that was used first at the front. */
    public static List<SpecialCooldown> of(Player player) {
        return kept(player).stream().filter(one -> !one.isOver(now(player))).toList();
    }

    /** Both sides, for {@code combat/cooldown/Cooldown}: of all that wait, the one that waits longest. */
    public static Rest longest(Player player) {
        return of(player).stream().map(one -> new Rest(one.begunAt(), one.begunAt() + one.ticks())).max(Comparator.comparingLong(Rest::until)).orElse(Rest.OVER);
    }

    /** Both sides. The cooldown of this special; empty when it does not have to wait. */
    public static Optional<SpecialCooldown> of(Player player, SpecialMove move) {
        return of(player).stream().filter(one -> one.move() == move.strikesAs()).findFirst();
    }

    /** Both sides. May this special be used again? */
    public static boolean isReady(Player player, SpecialMove move) {
        return of(player, move).isEmpty();
    }

    /** Server. This special begins now. Nothing happens for one that has no cooldown, and for a tester who does without. */
    public static void begins(ServerPlayer player, SpecialMove begun) {
        SpecialMove move = begun.strikesAs();
        int ticks = ticksOf(move);
        if (ticks > 0 && !isOffForTest(player)) {
            keep(player, Stream.concat(of(player).stream().filter(one -> one.move() != move), Stream.of(new SpecialCooldown(move, now(player), ticks))).toList());
        }
    }

    /** Server. All of this player's specials may be used at once. Public for the GameTests. */
    public static void clear(ServerPlayer player) {
        keep(player, List.of());
    }

    /** Server. These specials of his may be used at once; the others go on waiting. */
    public static void end(ServerPlayer player, List<SpecialMove> moves) {
        keep(player, kept(player).stream().filter(one -> !moves.contains(one.move())).toList());
    }

    /** Server. This one goes on waiting where it was. Nothing happens when it is over by now, or another has begun. */
    static void putBack(ServerPlayer player, SpecialCooldown cooldown) {
        if (!cooldown.isOver(now(player)) && isReady(player, cooldown.move()) && !isOffForTest(player)) {
            keep(player, Stream.concat(of(player).stream(), Stream.of(cooldown)).toList());
        }
    }

    /** Server. Does this player do without cooldowns, to test? */
    public static boolean isOffForTest(ServerPlayer player) {
        // Asked with hasData first, so that nothing is made for a player who never used it.
        return player.hasData(SorceryAttachments.NO_COOLDOWNS_FOR_TEST) && player.getData(SorceryAttachments.NO_COOLDOWNS_FOR_TEST);
    }

    /** {@code /sorcery test cooldowns}: no special of this player has to wait, and what waits now is ready at once. Everything else that rests: {@code dev/testui/RestsOffForTest}. */
    public static void toggleForTest(ServerPlayer player) {
        boolean off = !isOffForTest(player);
        player.setData(SorceryAttachments.NO_COOLDOWNS_FOR_TEST, off);
        if (off) {
            clear(player);
        }
        FightLog.add(player, off ? "No cooldowns: on" : "No cooldowns: off", "");
    }

    /** Server, every tick: what is over goes, what belongs to another style too, and a changed setting counts at once. Public for the GameTests. */
    public static void tick(ServerPlayer player) {
        if (kept(player).isEmpty()) {
            return;
        }
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        keep(player, kept(player).stream().map(one -> one.lasting(ticksOf(one.move())))
            .filter(one -> !one.isOver(now(player)) && style.filter(own -> SpecialCooldown.belongsTo(one.move(), own)).isPresent()).toList());
    }

    private static int ticksOf(SpecialMove move) {
        return SpecialCooldown.ticksOf(SorceryConfig.BALANCE.rest(SorceryConfig.SPECIAL.cooldownSeconds(move)));
    }

    private static void keep(ServerPlayer player, List<SpecialCooldown> waiting) {
        if (!waiting.equals(kept(player))) {
            player.setData(SorceryAttachments.SPECIAL_COOLDOWNS, waiting);
            PacketDistributor.sendToPlayer(player, new SpecialCooldownsPayload(waiting));
        }
    }

    private static List<SpecialCooldown> kept(Player player) {
        return player.getData(SorceryAttachments.SPECIAL_COOLDOWNS);
    }

    private static long now(Player player) {
        return player.level().getGameTime();
    }
}
