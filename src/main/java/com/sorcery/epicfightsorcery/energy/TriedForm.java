package com.sorcery.epicfightsorcery.energy;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;

/**
 * A part of a skill that the server's config switches on or off for everybody, and that one tester can have the other way round.
 * A whole skill has {@link SkillTrials} for that. Testers are kept by their ids, so a death does not change it; a new start of the game does.
 */
final class TriedForm {
    private final BooleanSupplier onForEverybody;
    private final Set<UUID> turned = new HashSet<>();

    TriedForm(BooleanSupplier onForEverybody) {
        this.onForEverybody = onForEverybody;
    }

    boolean isOn(ServerPlayer player) {
        return this.onForEverybody.getAsBoolean() != this.isTurned(player);
    }

    boolean isTurned(ServerPlayer player) {
        return this.turned.contains(player.getUUID());
    }

    void turn(ServerPlayer player) {
        if (!this.turned.remove(player.getUUID())) {
            this.turned.add(player.getUUID());
        }
    }
}
