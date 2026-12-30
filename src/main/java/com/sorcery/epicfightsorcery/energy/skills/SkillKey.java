package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.EnumSet;
import java.util.Set;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The skill key in the running game: the one place every skill asks whether its key is on ({@link #isOn}). What a press
 * means is in {@link SkillKeyState}. The client's part is one packet, "key down" or "key up"
 * ({@code client/SkillKeyClient}); everything else runs on the server.
 * <p>
 * It is not the energy key ({@code energy/focus/FocusCharge}): that one puts the Focus into a blow and knows nothing of the skills,
 * and this one never touches the Focus. Both may be held at once.
 */
public final class SkillKey {
    private SkillKey() {}

    /** The skills this key brings. */
    private static final Set<EnergySkill> WITH_THE_KEY = EnumSet.of(EnergySkill.OUTBURST, EnergySkill.THORNS, EnergySkill.CURSED_SPRINT, EnergySkill.CURSED_DASH_FORWARD,
        EnergySkill.CURSED_SIDE_DODGES, EnergySkill.REDIRECT);

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(SkillKeyPayload.TYPE, SkillKeyPayload.STREAM_CODEC, SkillKey::onKey);
    }

    /** A client says its skill key went down or came up. Runs on the server's main thread. */
    private static void onKey(SkillKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            setHeld(player, payload.held());
        }
    }

    /**
     * The player's skill key goes down or comes up. A client tells a new player entity again what it said before, so "down"
     * for a key that is down already changes nothing: with the switch it must not count as the second press.
     */
    public static void setHeld(ServerPlayer player, boolean held) {
        SkillKeyState key = key(player);
        if (held == key.isHeld()) {
            return;
        }
        if (!held) {
            key.up();
            return;
        }
        boolean on = key.down(SorceryConfig.ENERGY.keyToggle.get());
        // A tap may be over before the tick is.
        StartedSkills.look(player);
        CursedSense.onTheKeyDown(player);
        FightLog.note(player, on ? "Skill key: on. The next Zone, dash, dodge aside, block, parry, attack, held jump or special from standing is a skill." : "Skill key: off. Every move is plain.");
    }

    /** Does a move of this player that begins now ask for its skill? */
    public static boolean isOn(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && key(player).isOn(SorceryConfig.ENERGY.keyToggle.get());
    }

    /**
     * Server. Does everybody see on his forearms that his next move is a skill, or that he feeds his guard? Only if his bar holds the price of one. It is asked in
     * every tick of every player, so the key comes first.
     */
    public static boolean isShown(ServerPlayer player) {
        return StartedSkills.feedsHisGuard(player) && !ChargeEffects.hidden(player) && WITH_THE_KEY.stream().anyMatch(skill -> skill.has(player) && skill.canPay(player));
    }

    /** For the test panel: "on" or "up". */
    public static String words(ServerPlayer player) {
        return isOn(player) ? "on" : "up";
    }

    private static SkillKeyState key(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.SKILL_KEY);
    }
}
