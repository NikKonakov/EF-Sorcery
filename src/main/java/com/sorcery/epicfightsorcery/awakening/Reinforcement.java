package com.sorcery.epicfightsorcery.awakening;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * Reinforcement, the first step of the cursed energy track: a Sorcerer's bare
 * fists hit harder. Every Sorcerer has it from the moment of awakening; the
 * player data stores it as the CE step {@link CeStep#REINFORCEMENT}.
 * <p>
 * "Harder" is two config numbers: {@code reinforcement.fistDamageBonus} is
 * added to the fist's damage, then {@code reinforcement.fistDamageMultiplier}
 * multiplies the sum ({@link CeModel#reinforcedFist}). With the defaults a fist
 * of 1 becomes (1 + 2) x 1.25 = 3.75. This needs no charge and costs no cursed
 * energy; the charged hit of {@code BufferCharge} comes on top.
 * <p>
 * It is applied to melee hits only, at the two places where the game says what
 * kind of damage it is dealing ({@link MeleeHits}). It used to hang on Epic
 * Fight's "base damage" hook, {@code MODIFY_ATTACK_DAMAGE}. That hook runs for
 * every damage a player causes and does not say which: thorns, an arrow from a
 * bow in the off hand and a thrown trident all got the fist bonus.
 */
public final class Reinforcement {

    private Reinforcement() {
    }

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // An attack made in Epic Fight's battle mode.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(Reinforcement::beforeHitDealt);
        // A plain vanilla punch, made outside battle mode. Default priority: BufferCharge
        // listens to the same event at LOWEST, so the charge is added after this.
        gameBus.addListener(Reinforcement::beforeVanillaHitDealt);
    }

    /** Epic Fight is about to work out the damage of an attack. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        // Null for an arrow or a thrown trident.
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player == null || !appliesTo(player)) {
            return;
        }
        // Epic Fight records the item the hit was made with. With an empty main hand it can
        // still swing a weapon held in the off hand; that hit is not a fist hit.
        if (!MeleeHits.isFist(event.getDamageSource().getUsedItem())) {
            return;
        }
        // In the "pre" event this is the attacker's base damage, before the move's own multiplier.
        float fistDamage = event.getModifiedDamage();
        float added = reinforced(fistDamage) - fistDamage;
        if (added > 0.0F) {
            // attachDamageModifier is the way to change damage here (AGENTS.md, known traps).
            // Epic Fight adds every "adder" to the base damage first and multiplies by the move
            // afterwards, so the whole of Reinforcement is handed over as one amount to add.
            event.getDamageSource().attachDamageModifier(ValueModifier.adder(added));
        }
    }

    /** NeoForge is about to apply a vanilla melee hit. */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player != null && appliesTo(player)) {
            event.setNewDamage(reinforced(event.getNewDamage()));
        }
    }

    /** True when the player's next hit is a reinforced bare fist: a Sorcerer with an empty main hand. */
    public static boolean appliesTo(ServerPlayer player) {
        if (!player.getMainHandItem().isEmpty()) {
            return false;
        }
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT);
    }

    /** What a fist hit of {@code fistDamage} deals with Reinforcement, by the numbers of the loaded config. */
    public static float reinforced(float fistDamage) {
        return CeModel.reinforcedFist(fistDamage,
            SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.get().floatValue(),
            SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.get().floatValue());
    }
}
