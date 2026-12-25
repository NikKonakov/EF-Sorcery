package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.special.CrouchJump;
import com.sorcery.epicfightsorcery.special.CrouchJumpPayload;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.client.event.EpicFightClientEventHooks;
import yesman.epicfight.api.client.event.types.control.MappedMovementInputUpdateEvent;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.PlayerInputState;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlots;

/**
 * Reads the jump key out of the crouch for Mahito's stomp. {@link CrouchJump} has the rules.
 * <p>
 * Epic Fight's movers, Demolition Leap for example, sit on the same key and wait for it to be held too. While the key is
 * this move's, none of them starts: the way they ask for it is refused here.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class CrouchJumpKey {

    /** After Epic Fight's own listeners and {@link GuardWalk}, which may write a jump into the keys. */
    private static final int AFTER_THE_MOVERS = -200;
    /** Slower than this, in blocks a tick, he stands. */
    private static final double STILL = 0.04;

    private static CrouchJump key = new CrouchJump();
    /** The player whose key that is. After dying or changing the dimension it is another one. */
    private static LocalPlayer keptFor;

    public CrouchJumpKey() {
        EpicFightClientEventHooks.Control.MAPPED_MOVEMENT_INPUT_UPDATE.registerEvent(CrouchJumpKey::onMovementKeys, AFTER_THE_MOVERS);
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(CrouchJumpKey::onCastSkill);
    }

    private static void onMovementKeys(MappedMovementInputUpdateEvent event) {
        if (!(event.getEntityPatch() instanceof LocalPlayerPatch patch)) {
            return;
        }
        LocalPlayer player = patch.getOriginal();
        if (player != keptFor) {
            keptFor = player;
            key = new CrouchJump();
        }
        PlayerInputState keys = InputManager.getInputState(player.input);
        boolean waits = player.isCrouching() && keys.forwardImpulse() == 0.0F && keys.leftImpulse() == 0.0F
            && player.getDeltaMovement().horizontalDistance() < STILL;
        boolean wasOurs = key.isOurs();
        CrouchJump.Tell tell = key.tick(InputManager.isActionActive(MinecraftInputAction.JUMP),
            waits && SpecialMoves.mayGatherToJump(patch), SpecialMoves.mayFollow(patch));
        if (tell != CrouchJump.Tell.NOTHING) {
            PacketDistributor.sendToServer(new CrouchJumpPayload(tell == CrouchJump.Tell.PRESSED));
        }
        if (wasOurs || key.isOurs()) {
            InputManager.setInputState(keys.withJumping(false));
        }
    }

    private static void onCastSkill(SkillCastEvent event) {
        if (event.getPlayerPatch() instanceof LocalPlayerPatch && event.getSkillContainer().getSlot() == SkillSlots.MOVER && key.isOurs()) {
            event.cancel();
        }
    }
}
