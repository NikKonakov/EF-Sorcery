package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * The fall after a {@link CursedJump} (the author: no damage from the height of his own charged jump). Only that height is free: whoever jumps off a ledge pays
 * for the blocks he lands below it, by the game's own rule, and whoever is thrown higher in the air pays for that part. It counts until he is down, also when he
 * strikes in the air.
 */
public final class CursedJumpFall {
    private CursedJumpFall() {}

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.cursedJumpSoftLanding.get());

    /** Called by {@link CursedJump#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener(CursedJumpFall::onFall);
    }

    /** Server. Is it switched on for him? */
    public static boolean isOn(ServerPlayer player) {
        return FORM.isOn(player);
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    static void tick(ServerPlayer player, CursedJumpState state) {
        if (state.hasItsFallToCome()) {
            state.watchesTheFall(player.onGround(), player.isInWater() || player.onClimbable() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying);
        }
    }

    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(SorceryAttachments.CURSED_JUMP) && isOn(player)) {
            event.setDistance((float) player.getData(SorceryAttachments.CURSED_JUMP).fallThatCounts(event.getDistance(), player.getY()));
        }
    }
}
