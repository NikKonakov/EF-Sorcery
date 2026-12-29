package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDefense;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.SkillSlot;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.guard.GuardSkill;

/**
 * Tells the server with a press in the block, how long ago the key went down.
 * <p>
 * A blocked blow can be answered for a moment only ({@code combat/defense/StyleDefense}). As Epic Fight comes, the special key is the
 * attack key held a little longer: it sends a click when the key comes up again and the special a few ticks after it went down. That
 * would be most of the time he has, and it would count a key as an answer that was down before the blow.
 * <p>
 * Client only: the keys exist only here. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class KeyDownTime {

    private static final PressedKey ATTACK = new PressedKey();
    private static final PressedKey SPECIAL = new PressedKey();

    public KeyDownTime() {
        // The same event also fires on the server when the request arrives; onCastSkill ignores that one.
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(KeyDownTime::onCastSkill);
        NeoForge.EVENT_BUS.addListener(KeyDownTime::onLeave);
    }

    /** What the keys have left behind belongs to the world that is left. */
    private static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        EarlyPunch.forget();
        EarlyDodge.forget();
        HeldGuard.forget();
    }

    /** Before Epic Fight looks at its keys, once a tick ({@code mixin/client/ControlEngineMixin}). */
    public static void beforeTheKeys() {
        ATTACK.tick(InputManager.isActionActive(EpicFightInputAction.ATTACK));
        SPECIAL.tick(InputManager.isActionActive(EpicFightInputAction.WEAPON_INNATE_SKILL));
    }

    private static void onCastSkill(SkillCastEvent event) {
        SkillSlot slot = event.getSkillContainer().getSlot();
        if (!(event.getPlayerPatch() instanceof LocalPlayerPatch patch) || event.getArguments() == null
                || slot != SkillSlots.COMBO_ATTACKS && slot != SkillSlots.WEAPON_INNATE
                || !(patch.getHoldingSkill() instanceof GuardSkill) || StyleDodgeSkill.styleOf(patch).isEmpty()) {
            return;
        }
        event.getArguments().putInt(StyleDefense.TICKS_AGO, (slot == SkillSlots.COMBO_ATTACKS ? ATTACK : SPECIAL).ticksAgo());
        if (slot == SkillSlots.COMBO_ATTACKS) {
            StyleDefense.clicksInTheBlock(patch.getOriginal());
        }
    }
}
