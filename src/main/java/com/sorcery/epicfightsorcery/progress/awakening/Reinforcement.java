package com.sorcery.epicfightsorcery.progress.awakening;

import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;

/**
 * Reinforcement, the first step of the cursed energy track: a Sorcerer's bare
 * fists hit harder. Every Sorcerer has it from the moment of awakening; the
 * player data stores it as the CE step {@link CeStep#REINFORCEMENT}.
 * <p>
 * "Harder" is two numbers of the balance profile: {@link DamageKey#FIST_BONUS} is
 * added to the fist's damage, then {@link DamageKey#FIST_MULTIPLIER}
 * multiplies the sum: with the defaults a fist of 1 becomes (1 + 2) x 1.25 = 3.75. A third one is the share of that
 * his step of the style ladder gives ({@code ProfileNumber.punchAt}), so the fist grows until the last step.
 * This needs no charge and costs no cursed energy; the charged hit of
 * {@code FocusCharge} comes on top.
 * <p>
 * A fist is what every other rule of cursed energy calls one ({@link FocusCharge#carrierOf}, roadmap questions 18
 * and 35): an empty hand, and a hand with something Epic Fight swings as a fist, such as a block, food or a
 * torch. Loot that is picked up goes into the first free slot, and for a bare-handed fighter that is often the
 * hand: it used to switch the bonus off in the middle of a fight, while the moves, the style's number and the
 * Focus went on as for a fist. A weapon in the hand is no fist, and neither is a tool Epic Fight gives moves of
 * its own: an axe, a pickaxe, a shovel, a hoe. That one method is the place to ask "fist or weapon?".
 * <p>
 * It belongs to the player's own blow and to nothing else, so it asks {@link MeleeHits} whose blow
 * it was. It used to hang on Epic Fight's base-damage hook, {@code MODIFY_ATTACK_DAMAGE}, which
 * runs for every damage a player causes and does not say which: thorns, a thrown trident and lit
 * TNT got the fist's bonus too.
 */
public final class Reinforcement {

    private Reinforcement() {
    }

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // One listener for both roads: a battle mode attack passes NeoForge's event too, and Epic Fight
        // works its damage out inside its own listener for it. HIGH = before that listener, so whatever
        // multiplies there (its Berserker skill, the style, a heavy move) multiplies the reinforced fist.
        gameBus.addListener(EventPriority.HIGH, Reinforcement::beforeDamage);
    }

    private static void beforeDamage(LivingDamageEvent.Pre event) {
        // No blow of the player: an arrow, a thrown trident, thorns, the second impact of Divergent Fist.
        if (!(event.getSource().getEntity() instanceof ServerPlayer player) || !MeleeHits.isBlowOf(event.getSource(), player)) {
            return;
        }
        // A raised shield has stopped the blow: the game asks all the same, with 0, and what is added now would go through it.
        ValueModifier modifier = event.getNewDamage() > 0.0F ? fistModifier(player) : null;
        if (modifier != null) {
            event.setNewDamage(ValueModifier.calculator().attach(modifier).getResult(event.getNewDamage()));
        }
    }

    /** True when the player's next hit is a reinforced fist: a Sorcerer whose main hand holds nothing or no weapon. */
    public static boolean appliesTo(ServerPlayer player) {
        if (FocusCharge.carrierOf(player.getMainHandItem()) != CeModel.Carrier.FIST) {
            return false;
        }
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && data.hasCeStep(CeStep.REINFORCEMENT);
    }

    /**
     * What Reinforcement does to the player's base damage right now, or null when it does
     * nothing (a Human, or a weapon in the main hand).
     * <p>
     * Epic Fight works a set of modifiers out as (base + everything added) x everything
     * multiplied, in that order, whatever order they were attached in.
     */
    @Nullable
    public static ValueModifier fistModifier(ServerPlayer player) {
        if (!appliesTo(player)) {
            return null;
        }
        float bonus = SorceryConfig.BALANCE.damage(DamageKey.FIST_BONUS);
        float multiplier = SorceryConfig.BALANCE.damage(DamageKey.FIST_MULTIPLIER);
        return ValueModifier.calculator()
            .attach(ValueModifier.adder(bonus))
            .attach(ValueModifier.multiplier(multiplier))
            .attach(ValueModifier.multiplier(SorceryConfig.BALANCE.punchFactor(SorceryPlayers.get(player).getStyleStep())));
    }
}
