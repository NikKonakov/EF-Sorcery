package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * The switch "No cooldowns" of the test menu holds for everything on the list {@link Cooldown} (the author, playing: the setting "does not
 * reach the dashes. This has to be repaired", and later: with it on, the cursed sprint has to come without a cooldown too). With it on, a
 * rest ends as soon as it has begun; that of a dash or dodge begins when the move itself is over.
 * <p>
 * Stamina and energy are not this switch's: a move costs what it costs, unless the row "Endless" has them on.
 */
public final class RestsOffForTest {
    private RestsOffForTest() {}

    /** Called by {@link TestUi#init}. */
    static void init() {
        // Late in the tick, after the skills and before the player's client is told of the rests.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, RestsOffForTest::afterPlayerTick);
    }

    private static void afterPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            givesBack(player);
        }
    }

    /**
     * Server: for a tester with "No cooldowns" on, ends every rest that has begun. Public for the server tests.
     *
     * @return whether anything came back
     */
    public static boolean givesBack(ServerPlayer player) {
        if (!SpecialCooldowns.isOffForTest(player)) {
            return false;
        }
        boolean any = false;
        for (Cooldown cooldown : Cooldown.values()) {
            if (!cooldown.isReady(player) && cooldown.of(player).from() <= player.level().getGameTime()) {
                cooldown.end(player);
                any |= cooldown.isReady(player);
            }
        }
        return any;
    }
}
