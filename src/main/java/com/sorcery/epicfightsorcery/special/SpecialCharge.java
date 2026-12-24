package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;

/**
 * "This special is charged": the one place that answers it, and the one place that says what it costs. A charged
 * special has a shape of its own; Todo's blow on the ground is wider then and he tears a wave out of it
 * ({@link GroundWave}).
 * <p>
 * The rules of what charges a special and who pays for it are not decided yet (roadmap question 148). Until they
 * are, only the test command {@code /sorcery debug charged} charges one, and it costs nothing. Whoever builds the
 * rules changes the two methods here and nothing else.
 * <p>
 * Server only.
 */
public final class SpecialCharge {
    private SpecialCharge() {}

    /** Is a special of this player that lands now charged? */
    public static boolean isCharged(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHARGED_FOR_TEST);
    }

    /**
     * Takes the price, once for the whole special.
     *
     * @return the energy in it, 0 to 1; the armor has not weakened it yet
     */
    static float pay(ServerPlayer player) {
        return 1.0F;
    }

    /** {@code /sorcery debug charged}: every special of this player counts as charged. @return whether it is on now */
    public static boolean toggleForTest(ServerPlayer player) {
        boolean on = !isCharged(player);
        player.setData(SorceryAttachments.CHARGED_FOR_TEST, on);
        return on;
    }
}
