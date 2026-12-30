package com.sorcery.epicfightsorcery.energy.vow;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;

/**
 * The Ancient Vow of Weightlessness. No fall harms him, two pushes off the air cost nothing and what he strikes from the air is hit harder. Whoever weighs nothing
 * has no hold on the ground: there every push carries him farther, and a block costs him more.
 */
public final class Weightlessness {
    private Weightlessness() {}

    /** Called by {@link VowDamage#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingFallEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && isKept(player)) {
                event.setDamageMultiplier(0.0F);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingKnockBackEvent event) -> event.setStrength(event.getStrength() * pushedFarther(event.getEntity())));
    }

    private static boolean isKept(Player player) {
        return AncientVows.keeps(player, AncientVow.WEIGHTLESSNESS);
    }

    /** Both sides, on a client for its own player. How many pushes off the air cost him nothing after each jump. */
    public static int freePushes(Player player) {
        return isKept(player) ? SorceryConfig.VOWS.weightlessPushes.get() : 0;
    }

    /** Server. How many times as hard his blows hit now. */
    static float blowPower(ServerPlayer player) {
        return isKept(player) && isInTheAir(player) ? SorceryConfig.VOWS.weightlessAirDamage.get().floatValue() : 1.0F;
    }

    /** Swimming and climbing are no flight. */
    private static boolean isInTheAir(ServerPlayer player) {
        return !player.onGround() && !player.isInWater() && !player.isInLava() && !player.onClimbable() && !player.isPassenger();
    }

    /** Server. How many times as far a push carries this one. {@code mixin/HurtableEntityPatchMixin} asks for the pushes of Epic Fight, which have no event. */
    public static float pushedFarther(Entity pushed) {
        return pushed instanceof ServerPlayer player && player.onGround() && isKept(player) ? SorceryConfig.VOWS.weightlessPushedFarther.get().floatValue() : 1.0F;
    }

    /** Server. How many times as much a block costs him. */
    public static float guardCost(ServerPlayer player) {
        return isKept(player) ? SorceryConfig.VOWS.weightlessGuardCost.get().floatValue() : 1.0F;
    }
}
