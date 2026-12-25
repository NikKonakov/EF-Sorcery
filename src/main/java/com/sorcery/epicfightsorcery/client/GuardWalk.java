package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.defense.DefenseNumbers;
import com.sorcery.epicfightsorcery.defense.StyleDodgeSkill;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.control.MappedMovementInputUpdateEvent;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.PlayerInputState;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.guard.GuardSkill;

/**
 * How fast each fighting style walks behind its guard ({@link DefenseNumbers#guardWalk}): Step-in as fast as without
 * one, Braced not at all.
 * <p>
 * Epic Fight's guard cuts the movement keys in half on the player's own client, and has no number for it. This
 * listener comes after the guard and changes the half into the share of the style.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class GuardWalk {

    private static final int AFTER_THE_GUARD = -100;

    public GuardWalk() {
        EpicFightClientEventHooks.Control.MAPPED_MOVEMENT_INPUT_UPDATE.registerEvent(GuardWalk::onMovementKeys, AFTER_THE_GUARD);
    }

    private static void onMovementKeys(MappedMovementInputUpdateEvent event) {
        if (!(event.getEntityPatch() instanceof LocalPlayerPatch patch) || !(patch.getHoldingSkill() instanceof GuardSkill guard) || !patch.getSkill(guard).isActivated()) {
            return;
        }
        StyleDodgeSkill.styleOf(patch).ifPresent(style -> {
            float correction = SorceryConfig.defense(style).walkCorrection();
            // Not the event's own state: that one is from before the guard's change.
            PlayerInputState now = InputManager.getInputState(patch.getOriginal().input);
            InputManager.setInputState(now
                .withForwardImpulse(now.forwardImpulse() * correction)
                .withLeftImpulse(now.leftImpulse() * correction));
        });
    }
}
