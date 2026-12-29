package com.sorcery.epicfightsorcery.combat.cooldown;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.skills.CursedRun;
import com.sorcery.epicfightsorcery.energy.skills.SkillTrials;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.EnumMap;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * Tells a player's own client the rests of {@link Cooldown} that only the server counts: when one begins, when one ends before its time, and all of
 * them again for a new player on the client, which knows of nothing (after joining, a death or another world). One that runs out by itself is
 * no news: both sides have the same clock. With them goes which skills a tester has switched for himself, so that the icons and the keys on his client
 * know what the server knows.
 */
public final class Cooldowns {
    private Cooldowns() {}

    /** Call once from the mod's set-up. */
    public static void register(IEventBus events) {
        // Last in the tick, when the skills have counted theirs and the test switch has ended what it ends.
        events.addListener(EventPriority.LOWEST, (PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tell(player);
            }
        });
        events.addListener((PlayerEvent.PlayerLoggedInEvent event) -> forget(event.getEntity()));
        events.addListener((PlayerEvent.PlayerRespawnEvent event) -> forget(event.getEntity()));
        events.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> forget(event.getEntity()));
        TestPanelSources.register(Cooldowns::rows);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(CooldownsPayload.TYPE, CooldownsPayload.STREAM_CODEC, Cooldowns::onPayload);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onPayload(CooldownsPayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.COOLDOWNS_TOLD, payload);
    }

    /** On the client: what the server said last. On the server: what it has said to the player entity that this client has now. */
    public static CooldownsPayload told(Player player) {
        return player.hasData(SorceryAttachments.COOLDOWNS_TOLD) ? player.getData(SorceryAttachments.COOLDOWNS_TOLD) : CooldownsPayload.NOTHING;
    }

    /** Server. What was said has gone with the old player entity of the client. Public for the GameTests. */
    public static void forget(Player player) {
        player.removeData(SorceryAttachments.COOLDOWNS_TOLD);
    }

    /** Server, every tick. Public for the GameTests, whose stand-ins do not tick. @return whether there was news */
    public static boolean tell(ServerPlayer player) {
        long now = player.level().getGameTime();
        Map<Cooldown, Rest> rests = new EnumMap<>(Cooldown.class);
        for (Cooldown cooldown : Cooldown.values()) {
            Rest rest = cooldown.isTold() ? cooldown.of(player) : Rest.OVER;
            if (!rest.isOver(now)) {
                rests.put(cooldown, rest);
            }
        }
        CooldownsPayload news = new CooldownsPayload(rests, SkillTrials.of(player), CursedRun.isTurnedForTest(player));
        CooldownsPayload known = told(player);
        if (news.equals(new CooldownsPayload(stillGoOn(known.rests(), now), known.turned(), known.isRunTurned()))) {
            return false;
        }
        player.setData(SorceryAttachments.COOLDOWNS_TOLD, news);
        PacketDistributor.sendToPlayer(player, news);
        return true;
    }

    /** What has run out by itself is over on the client too. */
    static Map<Cooldown, Rest> stillGoOn(Map<Cooldown, Rest> rests, long now) {
        return rests.entrySet().stream().filter(one -> !one.getValue().isOver(now)).collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
    }

    /** For the test panel: all of them in one group. */
    private static void rows(ServerPlayer player, TestPanel.Builder panel) {
        panel.section("Cooldowns");
        long now = player.level().getGameTime();
        for (Cooldown cooldown : Cooldown.values()) {
            Rest rest = cooldown.of(player);
            panel.row(cooldown.shownName(), rest.isOver(now) ? "ready" : NumberText.oneDecimal(rest.secondsLeft(now, 0.0F)) + " s");
        }
    }
}
