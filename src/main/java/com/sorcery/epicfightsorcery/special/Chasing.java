package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Mahito's chase in the running game: tells {@link ChaseState} which hits land and when a leap
 * begins, lands or misses, and tells the player's client which leap the key gives. The leaps
 * themselves are special moves like all others and run in {@link SpecialMoves}.
 */
public final class Chasing {
    private Chasing() {}

    /** Called by {@link SpecialMoves#init}. */
    static void init() {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_POST.registerEvent(Chasing::afterDamageTaken);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToClient(ChasePayload.TYPE, ChasePayload.STREAM_CODEC, Chasing::onPayload);
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onPayload(ChasePayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.CLIENT_CHASE_NEXT, payload.next());
    }

    /** Server. This player's chase, also when none is running. */
    public static ChaseState of(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHASE);
    }

    /**
     * Both sides. The leap that may follow the hit that has just landed; empty when none may. The
     * client knows only the one without a movement key: which leap comes is decided on the server.
     */
    static Optional<SpecialMove> next(PlayerPatch<?> patch) {
        if (SpecialMoves.styleInHand(patch).filter(ChaseRules::chases).isEmpty()) {
            return Optional.empty();
        }
        return patch.getOriginal() instanceof ServerPlayer player ? Optional.ofNullable(of(player).next())
            : patch.getOriginal().getData(SorceryAttachments.CLIENT_CHASE_NEXT);
    }

    /**
     * Server. The same with this movement key held. Where the way round the enemy is not free, or
     * the enemy is not the size it is drawn for, the leap without a key comes in its place.
     */
    static Optional<SpecialMove> next(ServerPlayerPatch patch, ChaseRules.Held held) {
        Optional<SpecialMove> fits = next(patch);
        if (fits.isEmpty() || !SorceryConfig.chaseSteered()) {
            return fits;
        }
        SpecialMove wanted = of(patch.getOriginal()).next(held);
        boolean blocked = wanted == SpecialMove.CHASE_ROUND
            && !SpecialPaths.mayGoRound(patch.getOriginal(), held == ChaseRules.Held.LEFT);
        return blocked ? fits : Optional.ofNullable(wanted);
    }

    // =====================================================================
    // Hits and leaps
    // =====================================================================

    /** Server. An attack that is no special move has dealt damage: was it a hit of this style? */
    static void afterOrdinaryHit(DealDamageEvent.Post event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch) || DivergentFist.isStriking()
                || !(event.getModifiedDamage() > 0.0F)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        // The player's own fist or foot: no arrow, no thorns.
        boolean ownBlow = event.getDamageSource().is(DamageTypes.PLAYER_ATTACK) && event.getDamageSource().getDirectEntity() == player;
        if (!ownBlow || SpecialMoves.styleInHand(patch).filter(ChaseRules::chases).isEmpty()) {
            return;
        }
        // Null for a hit without a clip: Epic Fight's "no animation" has no name.
        ResourceLocation clip = event.getDamageSource().getAnimation().registryName();
        ChaseRules.Opening opening = clip == null ? null : openingOf(patch, clip);
        if (opening == null) {
            return;
        }
        ChaseState chase = of(player);
        chase.hitLanded(opening, DivergentFist.sentEnergyNow(player), SorceryPlayers.get(player).getFocus(), now(player),
            SorceryConfig.chaseLimits());
        chase.openInClip = clip.toString();
        tellClient(player, chase);
    }

    /** Which kind of ordinary hit this clip is, by its place in the list of the bare hands; null when it is none. */
    private static ChaseRules.Opening openingOf(ServerPlayerPatch patch, ResourceLocation clip) {
        List<AnimationAccessor<? extends AttackAnimation>> hits =
            patch.getHoldingItemCapability(InteractionHand.MAIN_HAND).getAutoAttackMotion(patch);
        for (int index = 0; hits != null && index < hits.size(); index++) {
            if (hits.get(index).registryName().equals(clip)) {
                return switch (FightingStyleRules.slotOf(index, hits.size())) {
                    case GROUND -> ChaseRules.Opening.COMBO;
                    case DASH -> ChaseRules.Opening.SPRINT;
                    case AIR -> ChaseRules.Opening.AIR;
                };
            }
        }
        return null;
    }

    /** Server. A leap begins. True when it is the last one of its chase, which lays the enemy down. */
    static boolean leapBegins(ServerPlayer player, SpecialMove leap) {
        ChaseRules.Limits limits = SorceryConfig.chaseLimits();
        ChaseState chase = of(player);
        int number = chase.leapBegins(leap, SorceryPlayers.get(player).getFocus(), now(player), limits);
        tellClient(player, chase);
        FightLog.note(player, number == 0 ? "This leap belongs to no chase: the last one ended a moment ago."
            : "Chase: leap " + number + " of " + limits.leaps() + (chase.isCharged() ? ", Focus charged." : "."));
        return ChaseRules.laysDown(number, limits);
    }

    /** Server. The leap that is running has hit somebody. */
    static void leapLanded(ServerPlayer player, ResourceLocation clip) {
        ChaseState chase = of(player);
        chase.leapLanded(now(player), SorceryConfig.chaseLimits());
        chase.openInClip = clip.toString();
        tellClient(player, chase);
    }

    /** Server. A leap hit nobody. */
    static void leapMissed(ServerPlayer player) {
        end(player, "The chase is over: the leap hit nobody.");
    }

    private static void afterDamageTaken(TakeDamageEvent.Post event) {
        // Somebody's blow or shot. Hunger, fire and a fall do not stop him, and neither do thorns: they
        // answer his own hit in the same tick, so no leap could ever follow one.
        if (event.getEntityPatch() instanceof ServerPlayerPatch patch && event.getDamage() > 0.0F
                && event.getDamageSource().getEntity() != null && !event.getDamageSource().is(DamageTypes.THORNS)) {
            end(patch.getOriginal(), "The chase is over: " + event.getDamageSource().getEntity().getName().getString() + " hit you.");
        }
    }

    private static void end(ServerPlayer player, String why) {
        ChaseState chase = of(player);
        if (chase.leaps() > 0 && !chase.isOver()) {
            FightLog.note(player, why);
        }
        chase.end();
        tellClient(player, chase);
    }

    /** Server, every tick: once the clip in which the hit landed is over, the key gives no leap any more. */
    static void tick(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        ChaseState chase = of(player);
        if (chase.next() != null && !SpecialMoves.isPlaying(patch, chase.openInClip)) {
            chase.tooLate();
        }
        tellClient(player, chase);
    }

    private static void tellClient(ServerPlayer player, ChaseState chase) {
        if (chase.sentToClient != chase.next()) {
            chase.sentToClient = chase.next();
            PacketDistributor.sendToPlayer(player, new ChasePayload(Optional.ofNullable(chase.next())));
        }
    }

    private static long now(Player player) {
        return player.level().getGameTime();
    }

    /** For the test panel: "leap 2 of 3, Focus charged, the key gives: chase down". */
    static String words(ServerPlayer player) {
        ChaseState chase = of(player);
        if (chase.isForgotten(now(player), SorceryConfig.chaseLimits())) {
            return "none";
        }
        String leaps = "leap " + chase.leaps() + " of " + SorceryConfig.chaseLimits().leaps() + (chase.isCharged() ? ", Focus charged" : "");
        return chase.isOver() ? leaps + ", over" : chase.next() != null ? leaps + ", now: " + chase.next().words() : leaps;
    }
}
