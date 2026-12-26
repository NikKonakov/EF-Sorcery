package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * A skill that is switched off in the game, tried by one tester: the switches "Rebound" and "Borrowed time" of the test
 * menu ({@code testui/TestSwitch}). The author, Dec 26: the two skills that pay by themselves stay off until a player can
 * choose his skills, "energy must not leave without his decision", and a switch lets him try them.
 * <p>
 * Only {@link EnergySkill#has} asks here. Unsaved, so it is off after a relog; after a death it is carried over, or a
 * debt that fell due would end the trial of borrowed time. It goes off with test mode, like every switch.
 */
public final class SkillTrials {
    private SkillTrials() {}

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkillTrials::onClone);
    }

    public static boolean isOn(ServerPlayer player, EnergySkill skill) {
        // Asked with hasData first, so that nothing is made for a player who never used it.
        return player.hasData(SorceryAttachments.SKILL_TRIALS) && player.getData(SorceryAttachments.SKILL_TRIALS).contains(skill);
    }

    public static void toggle(ServerPlayer player, EnergySkill skill) {
        Set<EnergySkill> tried = player.getData(SorceryAttachments.SKILL_TRIALS);
        boolean now = !tried.remove(skill) && tried.add(skill);
        FightLog.add(player, skill.shownName() + (now ? ": yours for this test" : ": as the server has it again"), "");
    }

    /** A new player object, after a death or on the way out of the End, keeps the trials. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player
                && before.hasData(SorceryAttachments.SKILL_TRIALS)) {
            player.setData(SorceryAttachments.SKILL_TRIALS, before.getData(SorceryAttachments.SKILL_TRIALS));
        }
    }
}
