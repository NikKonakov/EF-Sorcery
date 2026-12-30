package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.GuardPunish;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.skill.guard.GuardSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Stored pulse, a variation of the {@link Thorns}: the guard hurts nobody while it stands and keeps a part of every blow it stops. As it comes down
 * all of it bursts out ahead at once, and with a Punish it does so as the fist lands. Whoever is stunned in the guard has lost it: that is the risk
 * of holding on for more.
 * <p>
 * Server only. The burst is no blow of the player: no Focus, no energy, no progress ({@link Prick}).
 */
public final class StoredPulse {
    private StoredPulse() {}

    /** {@code epicfight_sorcery:stored_pulse}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "stored_pulse"));

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
    }

    /** What his guard holds now, in points of health. */
    public static float held(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.STORED_PULSE).orElse(0.0F);
    }

    /** Server. The guard of this player has stopped a blow: keeps a part of it and takes the price. A guard that holds the most takes neither. */
    static void keeps(ServerPlayer player, LivingEntity attacker, float blow, boolean parried) {
        float before = held(player);
        float now = EnergyRules.stored(before, blow, SorceryConfig.ENERGY_SKILLS.storedPulseShare.get().floatValue(), parried,
            SorceryConfig.ENERGY_SKILLS.thornsParryFactor.get().floatValue(), SorceryConfig.ENERGY_SKILLS.storedPulseMost.get().floatValue());
        if (now <= before || !EnergySkill.STORED_PULSE.pay(player)) {
            return;
        }
        player.setData(SorceryAttachments.STORED_PULSE, now);
        SpecialFx.blowKept(player, attacker);
        EnergyVoice.atAGuard(player);
        FightLog.note(player, "Stored pulse holds " + NumberText.oneDecimal(now) + ".");
    }

    /** Server, once a tick: is it time? Public for the GameTests. */
    public static void look(ServerPlayer player) {
        if (held(player) <= 0.0F) {
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !player.isAlive() || patch.getEntityState().hurt() || !EnergySkill.STORED_PULSE.has(player)) {
            player.removeData(SorceryAttachments.STORED_PULSE);
        } else if (!(patch.getHoldingSkill() instanceof GuardSkill) && !GuardPunish.isOnItsWay(patch)) {
            bursts(patch);
        }
    }

    /** Server. The guard is down, or the fist of his Punish lands: what it held bursts out ahead. Nothing happens when it held nothing. */
    public static void bursts(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        float damage = held(player);
        if (damage <= 0.0F) {
            return;
        }
        player.removeData(SorceryAttachments.STORED_PULSE);
        double reach = SorceryConfig.ENERGY_SKILLS.storedPulseReach.get();
        double degrees = SorceryConfig.ENERGY_SKILLS.storedPulseDegrees.get();
        List<LivingEntity> met = FloorWave.inFrontOf(player, player.position(), patch.getYRot(), reach, Math.cos(Math.toRadians(degrees / 2.0))).stream()
            .filter(other -> BlowTargets.isMeant(player, other) && Prick.hurts(player, other, DAMAGE_TYPE, damage)).toList();
        float stun = SorceryConfig.ENERGY_SKILLS.storedPulseStunSeconds.get().floatValue();
        if (stun > 0.0F) {
            met.stream().filter(LivingEntity::isAlive).forEach(other -> Stuns.bendOver(other, stun));
        }
        SpecialFx.pulseBursts(player, patch.getYRot(), reach, 2.0 * reach * Math.sin(Math.toRadians(Math.min(degrees, 180.0) / 2.0)));
        EnergyVoice.burstsOut(player);
        FightLog.note(player, "Stored pulse: " + NumberText.oneDecimal(damage) + " to each of " + met.size() + ".");
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return "the guard holds " + NumberText.oneDecimal(held(player));
    }
}
