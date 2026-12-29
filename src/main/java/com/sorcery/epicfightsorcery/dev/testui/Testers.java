package com.sorcery.epicfightsorcery.dev.testui;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.entity.player.Player;

/**
 * The players for whom one switch of the test menu ({@link TestSwitch}) stands the other way than for everybody else. The class whose rule
 * the switch turns keeps one of these. Players are kept by their ids, so a death changes nothing; a new start of the game forgets them all,
 * and {@link KeptSwitches} presses the switches again.
 */
public final class Testers {
    private final Set<UUID> ids = new HashSet<>();

    public boolean has(Player player) {
        return this.ids.contains(player.getUUID());
    }

    /** One press of the switch. */
    public void toggle(Player player) {
        this.set(player, !this.has(player));
    }

    public void set(Player player, boolean isOne) {
        if (isOne) {
            this.ids.add(player.getUUID());
        } else {
            this.ids.remove(player.getUUID());
        }
    }
}
