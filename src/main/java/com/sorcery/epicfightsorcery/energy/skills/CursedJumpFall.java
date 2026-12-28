package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/**
 * The fall after a {@link CursedJump} (the author: no damage from the height of his own charged jump). Only that height is free: whoever jumps off a ledge pays
 * for the blocks he lands below it, by the game's own rule, and whoever is thrown higher in the air pays for that part. It counts until he is down, also when he
 * strikes in the air. What a push off the air lifts him is free in the same way, but it does not take away the fall before it (the author, Dec 27).
 */
public final class CursedJumpFall {
    private CursedJumpFall() {}

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.cursedJumpSoftLanding.get());

    private static final TriedForm BY_A_PUSH = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.airPushStopsFall.get());

    /** Called by {@link CursedJump#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener(CursedJumpFall::onFall);
    }

    /** Server. Is it switched on for him? */
    public static boolean isOn(ServerPlayer player) {
        return FORM.isOn(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    /** Server. Does a push off the air end the fall before it for him ({@link AirPushes})? The author wants it not to; a tester can have it the other way. */
    public static boolean isStoppedByAPush(ServerPlayer player) {
        return BY_A_PUSH.isOn(player);
    }

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isPushTurnedForTest(ServerPlayer player) {
        return BY_A_PUSH.isTurned(player);
    }

    public static void turnPushForTest(ServerPlayer player) {
        BY_A_PUSH.turn(player);
    }

    static void tick(ServerPlayer player, CursedJumpState state, boolean caught) {
        if (state.hasItsFallToCome()) {
            state.watchesTheFall(player.onGround(), caught, player.fallDistance);
        }
    }

    private static void onFall(LivingFallEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(SorceryAttachments.CURSED_JUMP)) {
            double counts = player.getData(SorceryAttachments.CURSED_JUMP).fallThatCounts(event.getDistance(), player.getY());
            // Switched off, the height hurts as in any fall. What he fell before a push still counts.
            event.setDistance((float) (isOn(player) ? counts : Math.max(counts, event.getDistance())));
        }
    }
}
