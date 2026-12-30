package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.energy.skills.BreakFree;
import com.sorcery.epicfightsorcery.energy.skills.BreakFreePayload;
import com.sorcery.epicfightsorcery.energy.skills.DodgePress;
import com.sorcery.epicfightsorcery.energy.skills.BreakFreeForm;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.client.input.InputManager;
import yesman.epicfight.api.client.input.action.EpicFightInputAction;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.player.SkillCastEvent;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.skill.Skill;
import yesman.epicfight.skill.SkillSlots;

/**
 * The dodge key in a stun: Epic Fight says no to it and repeats it for a moment; a Sorcerer whose skill has rested and
 * who has enough cursed energy asks the server to break free instead ({@link BreakFree}).
 * <p>
 * Epic Fight's own way up from the floor, which costs only stamina, goes first wherever it is open. While the skill
 * rests, or with too little energy, the key is left to Epic Fight: the dodge comes when the stun is over.
 * <p>
 * Client only: the key exists only here.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class BreakFreeKey {

    /** Lower than the usual 0: {@link DashOutOfGuard} has written the way of the dodge into the request before. */
    private static final int AFTER_THE_WAY = -10;

    private static final DodgePress PRESS = new DodgePress();

    public BreakFreeKey() {
        EpicFightEventHooks.Player.CAST_SKILL.registerEvent(BreakFreeKey::onCastSkill, AFTER_THE_WAY);
        NeoForge.EVENT_BUS.addListener(BreakFreeKey::onClientTick);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        PRESS.tick(InputManager.isActionActive(EpicFightInputAction.DODGE));
    }

    private static void onCastSkill(SkillCastEvent event) {
        // The same event also fires on the server when a request arrives.
        if (!(event.getPlayerPatch() instanceof LocalPlayerPatch patch) || event.isCanceled() || event.getArguments() == null
                || event.getSkillContainer().getSlot() != SkillSlots.DODGE && event.getSkillContainer().getSlot() != SkillSlots.KNOCKDOWN_WAKEUP) {
            return;
        }
        boolean asks = PRESS.asks(patch.getOriginal().tickCount, InputManager.isActionActive(EpicFightInputAction.DODGE), BreakFree.canBeBroken(patch));
        if (!asks || event.isExecutable() && hasTheStamina(patch, event.getSkillContainer().getSkill())) {
            return;
        }
        if (!BreakFree.hasRested(patch.getOriginal()) || !BreakFreeForm.of(patch.getOriginal()).skill().seemsPayable(patch.getOriginal())) {
            return;
        }
        // It ends Epic Fight's repetition of this press.
        event.cancel();
        PacketDistributor.sendToServer(new BreakFreePayload(event.getArguments().getInt("direction") == 1,
            event.getArguments().getFloat("yRot"), StyleDodgeSkill.wayOf(event.getArguments())));
    }

    private static boolean hasTheStamina(LocalPlayerPatch patch, Skill skill) {
        return patch.getOriginal().isCreative() || patch.getStamina() >= (skill instanceof StyleDodgeSkill ? StyleDodgeSkill.dodgePrice(patch) : skill.getDefaultConsumptionAmount(patch));
    }
}
