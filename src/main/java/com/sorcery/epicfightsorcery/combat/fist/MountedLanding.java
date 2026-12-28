package com.sorcery.epicfightsorcery.combat.fist;

import com.sorcery.epicfightsorcery.registry.SorceryStandardMotions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.StunType;

/**
 * Keeps a rider in the saddle when the mount's fall hurts them.
 * <p>
 * After a fall that hurts, Epic Fight plays the clip of the motion "landing recovery", and only
 * when a player has none it asks for its own reaction, which for a rider is a flinch on the mount
 * ({@code VanillaEntityEventHooks.onCalculateDamagePre}). The fighting styles do have a landing,
 * made for a player on foot, so a rider would crouch on the horse's back. Epic Fight has no event
 * at that choice. It makes it before the damage is dealt, so right after the damage this class
 * replaces the landing with the reaction Epic Fight would have chosen, in the same tick.
 */
public final class MountedLanding {
    private MountedLanding() {}

    public static void register(IEventBus gameBus) {
        gameBus.addListener(MountedLanding::onDamaged);
    }

    private static void onDamaged(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.isPassenger() && event.getSource().is(DamageTypes.FALL)) {
            ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
            if (patch != null) {
                stayInTheSaddle(patch);
            }
        }
    }

    /** Swaps a style's landing for Epic Fight's reaction. Does nothing while anything else plays. */
    public static void stayInTheSaddle(ServerPlayerPatch patch) {
        // "null" asks for the player of the whole-body layer; a server has only that one.
        if (SorceryStandardMotions.isLanding(patch.getAnimator().getPlayerFor(null).getRealAnimation())) {
            patch.playAnimationSynchronized(patch.getHitAnimation(StunType.FALL), 0.0F);
        }
    }
}
