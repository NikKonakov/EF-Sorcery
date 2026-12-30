package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Energy Surge: with the skill key a quick tap of the energy key melts cursed energy into a cell of Focus. Its variation goes the other way and
 * burns the whole Focus for cursed energy.
 * <p>
 * The energy key says "my next blow gets energy" with every other press, so only a tap that is over at once asks for this, and only one that did not
 * turn out a timed hit and was not made in the middle of a swing. Such a tap is used up. While the skill rests, a tap is the plain one again.
 */
public final class EnergySurge {
    private EnergySurge() {}

    /**
     * Server. The energy key came up.
     *
     * @param ticksDown how long it was down; below 0 when the press was used up already, as by a timed hit
     */
    public static void onTheKeyUp(ServerPlayer player, long ticksDown) {
        if (!comes(player, ticksDown)) {
            return;
        }
        boolean back = EnergySkill.SURGE_BACK.has(player);
        if (!(back ? EnergySkill.SURGE_BACK : EnergySkill.ENERGY_SURGE).pay(player)) {
            return;
        }
        player.setData(SorceryAttachments.SURGED_AT, player.level().getGameTime());
        FocusCharge.pressTurnedOutATimedHit(player);
        if (back) {
            burnsTheFocus(player);
        } else {
            fillsTheFocus(player);
        }
    }

    private static boolean comes(ServerPlayer player, long ticksDown) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (!EnergyRules.isQuickTap(ticksDown) || !EnergySkill.ENERGY_SURGE.has(player) || !SkillKey.isOn(player) || patch == null
                || SpecialPress.styleInHand(patch).isEmpty() || OncePerSwing.isSwinging(player) || rest(player) != Rest.OVER) {
            return false;
        }
        float focus = SorceryPlayers.get(player).getFocus();
        return EnergySkill.SURGE_BACK.has(player) ? focus > 0.0F : focus < 1.0F && EnergySkill.ENERGY_SURGE.canPay(player);
    }

    private static void fillsTheFocus(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        float share = FocusGain.fill(player, SorceryConfig.ENERGY_SKILLS.energySurgeCells.get().floatValue());
        SpecialFx.focusFilled(player, Optional.empty(), share);
        FightLog.add(player, "Energy surge: Focus " + FocusCharge.inCells(player, before) + " -> " + FocusCharge.inCells(player, data.getFocus()),
            "A quick tap of the energy key with the skill key.");
    }

    private static void burnsTheFocus(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        String burned = FocusCharge.inCells(player, data.getFocus());
        float cells = data.getFocus() / FocusCharge.shareOf(player, 1.0F);
        data.setFocus(0.0F);
        float came = CursedEnergy.give(player, cells * SorceryConfig.ENERGY_SKILLS.surgeBackPoints.get().floatValue());
        SpecialFx.energyGathered(player);
        FightLog.add(player, "Energy surge: Focus " + burned + " -> +" + NumberText.oneDecimal(came) + " CE", "The variation Surge back burns the whole Focus.");
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.SURGED_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.SURGED_AT),
            EnergyRules.ticks(SorceryConfig.BALANCE.rest(SorceryConfig.ENERGY_SKILLS.energySurgeRestSeconds.get()))) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.SURGED_AT);
    }
}
