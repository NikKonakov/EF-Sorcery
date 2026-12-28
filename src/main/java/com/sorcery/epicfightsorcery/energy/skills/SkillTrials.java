package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.cooldown.Cooldowns;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * The skills one tester has the other way round from the server's config: one that is on there taken away, one that is off there
 * tried. They are the switches of the row "Skills" in the test menu ({@code dev/testui/TestSwitch}). The author: the two skills that
 * pay by themselves stay off until a player can choose his skills, "energy must not leave without his decision", and a switch
 * lets him try them; and whatever is new has to go on and off there. The Redirect is tried the same way: it is kept as an idea.
 * <p>
 * Only {@link EnergySkill} asks here. Unsaved: after a relog {@code dev/testui/KeptSwitches} presses the switch again; after a death it is carried over, or a
 * debt that fell due would end the trial of borrowed time. It goes off with test mode, like every switch.
 */
public final class SkillTrials {
    private SkillTrials() {}

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(SkillTrials::onClone);
    }

    /** Whether this skill is the other way round for him. On a client only for its own player, who has it from the server. */
    public static boolean isTurned(Player player, EnergySkill skill) {
        if (!(player instanceof ServerPlayer)) {
            return Cooldowns.told(player).turned().contains(skill);
        }
        // Asked with hasData first, so that nothing is made for a player who never used it.
        return player.hasData(SorceryAttachments.SKILL_TRIALS) && player.getData(SorceryAttachments.SKILL_TRIALS).contains(skill);
    }

    /** Server. All of them, as they are now. */
    public static Set<EnergySkill> of(ServerPlayer player) {
        return player.hasData(SorceryAttachments.SKILL_TRIALS) ? Set.copyOf(player.getData(SorceryAttachments.SKILL_TRIALS)) : Set.of();
    }

    public static void turn(ServerPlayer player, EnergySkill skill) {
        Set<EnergySkill> turned = player.getData(SorceryAttachments.SKILL_TRIALS);
        if (!turned.remove(skill)) {
            turned.add(skill);
        }
        FightLog.add(player, skill.shownName() + (skill.isOnFor(player) ? ": on" : ": off"), "");
    }

    /** A new player object, after a death or on the way out of the End, keeps the trials. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player
                && before.hasData(SorceryAttachments.SKILL_TRIALS)) {
            player.setData(SorceryAttachments.SKILL_TRIALS, before.getData(SorceryAttachments.SKILL_TRIALS));
        }
    }
}
