package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.dev.testui.Testers;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;

/**
 * A part of a skill that the server's config switches on or off for everybody, and that one tester can have the other way round.
 * A whole skill has {@link SkillTrials} for that.
 */
final class TriedForm {
    private final BooleanSupplier onForEverybody;
    private final Testers turned = new Testers();

    TriedForm(BooleanSupplier onForEverybody) {
        this.onForEverybody = onForEverybody;
    }

    boolean isOn(ServerPlayer player) {
        return this.onForEverybody.getAsBoolean() != this.isTurned(player);
    }

    boolean isTurned(ServerPlayer player) {
        return this.turned.has(player);
    }

    void turn(ServerPlayer player) {
        this.turned.toggle(player);
    }
}
