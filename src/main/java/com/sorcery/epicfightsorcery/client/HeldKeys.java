package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;

/**
 * Which movement key the player holds right now. The keys themselves are asked and not the player's
 * movement: while a hit plays, Epic Fight sets that to "stands still".
 * <p>
 * Client only: the keys exist only here.
 */
public final class HeldKeys {
    private HeldKeys() {}

    /** Through Epic Fight's own reading, so the stick of a controller counts too. */
    public static ChaseRules.Held now() {
        return ChaseRules.Held.of(
            InputManager.isActionActive(MinecraftInputAction.MOVE_FORWARD),
            InputManager.isActionActive(MinecraftInputAction.MOVE_BACKWARD),
            InputManager.isActionActive(MinecraftInputAction.MOVE_LEFT),
            InputManager.isActionActive(MinecraftInputAction.MOVE_RIGHT),
            InputManager.isActionActive(MinecraftInputAction.SNEAK));
    }
}
