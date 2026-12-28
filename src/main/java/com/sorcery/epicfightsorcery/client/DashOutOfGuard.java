package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.guard.DashRules;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import yesman.epicfight.api.animation.types.GuardAnimation;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.MovementDirection;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.skill.guard.GuardSkill;

/**
 * Sends a Sorcerer's dash backward when it is pressed out of a block with no movement key held.
 * <p>
 * Epic Fight works out where a dodge goes from the movement keys, also while the recoil of a
 * blocked hit locks walking ({@code DodgeSkill.gatherArguments} reads the keys again just before).
 * With no key held it goes forward. Out of a block that is into the mob being blocked, so this
 * class changes that one case: backward, away from the mob ({@link DashRules#goesBackwardWithNoKey}).
 * <p>
 * It listens to "a skill is about to be cast" on the client and writes "direction", the value
 * Epic Fight sends to the server with the dodge (0 = the forward clip, 1 = the backward clip).
 * With a key held, and outside a block, it does nothing.
 * <p>
 * The bare hands of a fighting style have a clip for each way ({@link StyleDodgeSkill}), and no key
 * is always the dodge back. There this class tells the server which way was asked for.
 * <p>
 * Client only: the keys exist only here. {@code dist = Dist.CLIENT} makes NeoForge load this
 * class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class DashOutOfGuard {

    public DashOutOfGuard() {
        // The same event also fires on the server when the request arrives; onCastSkill ignores that one.
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(DashOutOfGuard::onCastSkill);
    }

    private static void onCastSkill(SkillCastEvent event) {
        // Only the local player's own request, and only the dodge in the dodge slot.
        if (!(event.getPlayerPatch() instanceof LocalPlayerPatch patch)
                || event.getSkillContainer().getSlot() != SkillSlots.DODGE
                || !(event.getSkillContainer().getSkill() instanceof DodgeSkill) || event.getArguments() == null) {
            return;
        }
        // Epic Fight's own reading of the keys, or of the stick of a controller; the dodge has just refreshed it.
        MovementDirection keys = MovementDirection.fromInputState(InputManager.getInputState(patch.getOriginal().input));
        boolean anyMovementKey = keys.vertical() != 0 || keys.horizontal() != 0;
        if (event.getSkillContainer().getSkill() instanceof StyleDodgeSkill && StyleDodgeSkill.styleOf(patch).isPresent()) {
            StyleDodgeSkill.tellTheWay(event.getArguments(), anyMovementKey, EpicFightCameraAPI.getInstance().getForwardYRot());
            StyleDodgeSkill.tellTheSkillKey(event.getArguments(), EarlyDodge.hadTheSkillKey(patch.getOriginal()));
            return;
        }
        // The guard key is down, or the recoil of a blocked hit is playing.
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        boolean guarding = patch.getHoldingSkill() instanceof GuardSkill
            || patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof GuardAnimation;
        if (DashRules.goesBackwardWithNoKey(SorceryPlayers.isSorcerer(patch.getOriginal()), guarding, anyMovementKey)) {
            event.getArguments().putInt("direction", 1);
        }
    }
}
