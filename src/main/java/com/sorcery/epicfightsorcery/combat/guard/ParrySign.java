package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * How everybody near hears and sees that a blow or a shot was really parried (a sound of its own, "so that it can be heard
 * clearly"). Once for each parry, at the moment it meets the arm or passes him, and never for the mere press of the key.
 * <p>
 * The sound is the server's: wood and iron, and a smaller one for a shot. It rings, a block never does, so the two are told apart at once.
 * What slips past him meets no arm and does not ring: it is heard as a dodge, though not as the perfect dodge is. What is seen each client
 * draws ({@code client/fx/ParriedBlow}, {@code client/fx/StoppedShot}).
 */
final class ParrySign {
    private ParrySign() {}

    /**
     * @param slipsPast he got out of its line and nothing met his arm ({@code StyleDefense.getsOutOfTheLine})
     * @param led       cursed energy has led it away, and that has a picture of its own
     */
    static void ofABlow(ServerPlayer player, Entity offender, boolean slipsPast, boolean led) {
        // A shot that a weapon parries comes here too.
        sound(player, slipsPast ? SorcerySounds.PARRY_SLIP : offender instanceof Projectile ? SorcerySounds.PARRY_SHOT : SorcerySounds.PARRY_HIT);
        if (!led) {
            SpecialFx.blowParried(player, offender, slipsPast);
        }
    }

    /** His arm meets it here and sends it this way. */
    static void ofAShot(ServerPlayer player, Entity shot, Vec3 arm, Vec3 goes) {
        rings(player);
        SpecialFx.shotStopped(player, shot, true, arm, goes);
    }

    /** He gets out of its way. @param slipsPast as for a blow: with no arm near it */
    static void ofAShotThatPasses(ServerPlayer player, Entity shot, boolean slipsPast) {
        sound(player, slipsPast ? SorcerySounds.PARRY_SLIP_SHOT : SorcerySounds.PARRY_SHOT);
        SpecialFx.shotStopped(player, shot, true, player.position(), Vec3.ZERO);
    }

    /** Only the sound of a shot that meets an arm, for one with a picture of its own. */
    static void rings(ServerPlayer player) {
        sound(player, SorcerySounds.PARRY_SHOT);
    }

    private static void sound(ServerPlayer player, DeferredHolder<SoundEvent, SoundEvent> heard) {
        player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), heard.get(), player.getSoundSource(), 1.0F, 1.0F);
    }
}
