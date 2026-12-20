package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.cemoves.CeGuardRules;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ShieldItem;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.client.input.action.MinecraftInputAction;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * While a Sorcerer can raise Epic Fight's guard, the right mouse button only guards: the held
 * item is not used. Without this, guarding with bread in the hand started eating at the same
 * time, and the food shook in the hand (the author's report of Dec 20).
 * <p>
 * Guard and "use item" are both on the right mouse button. Epic Fight has a client setting for
 * that conflict ("key conflict resolve scope"), and its default lets the item be used next to
 * the guard. That is harmless for a sword, which has no use. It matters since
 * {@code cemoves/BareHandGuard} lets a Sorcerer guard with any plain item in the hand. This
 * class makes the choice for Sorcerers, so nobody has to change an Epic Fight setting.
 * <p>
 * The price: in battle mode a Sorcerer with the Guard skill cannot eat, place blocks or open
 * chests with the right mouse button. Pressing R (vanilla mode) gives all of that back.
 * <p>
 * The game asks before every use of an item or a block ({@code InteractionKeyMappingTriggered});
 * cancelling the question cancels the use. It runs on the client only, like the key itself.
 * {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class GuardUseBlocker {

    public GuardUseBlocker() {
        NeoForge.EVENT_BUS.addListener(GuardUseBlocker::onInteractionKey);
    }

    private static void onInteractionKey(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        LocalPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, LocalPlayerPatch.class);
        if (patch == null) {
            return;
        }

        // The same question Epic Fight asks before it lets the guard win over an item.
        SkillContainer guard = patch.getSkill(SkillSlots.GUARD);
        boolean canGuard = guard != null && guard.getSkill() != null && guard.getSkill().canExecute(guard);
        // Epic Fight does not start its guard while a shield is held; the shield must keep working.
        boolean holdsShield = player.getMainHandItem().getItem() instanceof ShieldItem
            || player.getOffhandItem().getItem() instanceof ShieldItem;
        // If the player moved the guard to another key there is no conflict to solve.
        boolean sameKey = InputManager.isBoundToSamePhysicalInput(MinecraftInputAction.USE, EpicFightInputAction.GUARD);

        if (CeGuardRules.guardWinsOverItemUse(
                SorceryPlayers.isSorcerer(player), patch.isEpicFightMode(), canGuard, holdsShield, sameKey)) {
            event.setSwingHand(false);
            event.setCanceled(true);
        }
    }
}
