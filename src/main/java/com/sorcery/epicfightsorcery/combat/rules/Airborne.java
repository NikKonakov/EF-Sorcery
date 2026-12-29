package com.sorcery.epicfightsorcery.combat.rules;

import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Has a blow thrown this player off the floor? Whoever is struck and thrown back has not jumped, so his next
 * attack is not the one out of a jump. Until he lands he strikes as if he stood: the next hit of the series and the special from
 * standing or after a hit. Whoever jumped, walked over an edge or was lifted by a special of his own keeps the attacks of the air.
 * <p>
 * The one place for this question. Epic Fight's choice of the ordinary hit asks it ({@code mixin/ComboAttacksMixin}), the choice of
 * the special does ({@code combat/special/SpecialMoves}), and so does the pause after a hit ({@code combat/fist/BlowPause}). Both sides work it
 * out for themselves from what both know: how long he has been red, from what, and when his feet left the floor.
 */
public final class Airborne {
    private Airborne() {}

    private static final int MILLISECONDS_PER_TICK = 50;
    /** Ticks the game shows somebody red after a blow. */
    private static final int RED_FOR = 10;

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(Airborne::beforePlayerTick);
        // After everybody else has asked in this tick.
        gameBus.addListener(EventPriority.LOWEST, Airborne::afterPlayerTick);
        gameBus.addListener(Airborne::onDamaged);
    }

    /** Both sides, for a client only about its own player. */
    public static boolean isThrown(Player player) {
        return look(player).isThrown();
    }

    /** Server. Here he stands where his client says; from here to the end of his tick the server moves him by a reckoning of its own. */
    private static void beforePlayerTick(PlayerTickEvent.Pre event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            look(player).close(true);
        }
    }

    private static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            player.getData(SorceryAttachments.AIRBORNE).close(false);
        } else if (event.getEntity().isLocalPlayer()) {
            look(event.getEntity());
        }
    }

    /** Server. A second blow while he is red from the first does not make him red anew, but it may throw him, as a creeper does. */
    private static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && throwsHim(event.getSource())) {
            player.getData(SorceryAttachments.AIRBORNE).isStruck(player.tickCount);
        }
    }

    /** Looks again: between two ticks the server may have heard that he has left the floor, and then that he strikes. */
    private static AirborneState look(Player player) {
        AirborneState state = player.getData(SorceryAttachments.AIRBORNE);
        state.see(player.onGround(), player.getY(), player.tickCount, ticksSinceTheBlow(player, state), late(player), playsASpecial(player));
        return state;
    }

    /** While he is red, the game itself counts: {@code hurtTime} runs down from {@code hurtDuration} on both sides. */
    private static int ticksSinceTheBlow(Player player, AirborneState state) {
        long since = (long) player.tickCount - state.struckAt();
        if (since >= 0 && since < RED_FOR) {
            return (int) since;
        }
        DamageSource source = player.getLastDamageSource();
        return player.hurtTime > 0 && source != null && throwsHim(source) ? player.hurtDuration - player.hurtTime : -1;
    }

    /** Fire, hunger, poison and a fall hurt, but they push nobody. An explosion pushes in a way of its own. */
    private static boolean throwsHim(DamageSource source) {
        return source.is(DamageTypeTags.IS_EXPLOSION)
            || (source.getEntity() != null || source.getDirectEntity() != null) && !source.is(DamageTypeTags.NO_KNOCKBACK);
    }

    private static int late(Player player) {
        return player instanceof ServerPlayer server && server.connection != null ? server.connection.latency() / MILLISECONDS_PER_TICK : 0;
    }

    private static boolean playsASpecial(Player player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation;
    }
}
