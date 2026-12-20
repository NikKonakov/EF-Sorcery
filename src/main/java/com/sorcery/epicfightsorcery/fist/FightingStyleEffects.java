package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.ModifyAttackSpeedEvent;
import yesman.epicfight.api.event.types.entity.ModifyBaseDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Connects the numbers of a fighting style to the game ({@link FightingStyleRules} has the
 * rules, the config section {@code style} the numbers).
 * <p>
 * Three places, one per multiplier:
 * <ol>
 *   <li><b>Attack speed.</b> Epic Fight asks for the attack speed of a weapon through its hook
 *       {@code MODIFY_ATTACK_SPEED} and names the weapon's capability. When that capability is
 *       a Sorcerer's fists, the speed is multiplied. The hook runs on the server and on
 *       clients, because both play the clip; the style and the config are known on both.</li>
 *   <li><b>Fist damage.</b> Epic Fight's base-damage hook, the one Reinforcement uses. Epic
 *       Fight works modifiers out as (base + everything added) x everything multiplied, so the
 *       style's multiplier comes after Reinforcement's bonus whatever order the two listeners
 *       run in.</li>
 *   <li><b>The second impact.</b> {@code technique/DivergentFist.strike} asks
 *       {@link #impactDamage} for its damage.</li>
 * </ol>
 * The default style changes nothing, so for a Sorcerer who never picked a style all three are
 * exactly what they were before styles existed.
 */
public final class FightingStyleEffects {
    private FightingStyleEffects() {}

    /** Called once from the mod constructor. */
    public static void init() {
        EpicFightEventHooks.Entity.MODIFY_ATTACK_SPEED.registerEvent(FightingStyleEffects::onModifyAttackSpeed);
        EpicFightEventHooks.Entity.MODIFY_ATTACK_DAMAGE.registerEvent(FightingStyleEffects::onModifyAttackDamage);
    }

    /** Both sides. Fires whenever Epic Fight works out how fast a weapon swings. */
    private static void onModifyAttackSpeed(ModifyAttackSpeedEvent event) {
        Optional<FightingStyle> style = SorcererFist.styleOf(event.getItemCapability());
        if (style.isEmpty()) {
            return;
        }
        FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style.get());
        if (!modifiers.isPlain()) {
            event.setAttackSpeed(FightingStyleRules.attackSpeed(event.getAttackSpeed(), modifiers));
        }
    }

    /**
     * Server. Epic Fight runs this for every damage a player causes, not only for punches
     * (a known trap, see AGENTS.md), so it first makes sure the damage is a bare-fist hit.
     */
    private static void onModifyAttackDamage(ModifyBaseDamageEvent event) {
        LivingEntityPatch<?> patch = event.getEntityPatch();
        if (!(patch.getOriginal() instanceof ServerPlayer) || DivergentFist.isStriking()) {
            // The technique's second impact gets its style number in impactDamage, not here.
            return;
        }
        if (patch.isMirrorMode()) {
            // Empty main hand, weapon in the off hand: Epic Fight swings the weapon, not the fist.
            return;
        }
        Optional<FightingStyle> style = SorcererFist.styleOf(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND));
        if (style.isEmpty()) {
            return;
        }
        FightingStyleRules.Modifiers modifiers = SorceryConfig.styleModifiers(style.get());
        if (modifiers.fistDamage() != 1.0F) {
            event.attachValueModifier(ValueModifier.multiplier(modifiers.fistDamage()));
        }
    }

    /**
     * The damage of the technique's second impact for this player: the base damage times the
     * multiplier of the style they fight in. A player with no style in use gets the base damage.
     */
    public static float impactDamage(Player player, float baseDamage) {
        Optional<FightingStyle> style = SorceryPlayers.fightingStyleInUse(player);
        if (style.isEmpty()) {
            return Math.max(0.0F, baseDamage);
        }
        return FightingStyleRules.impactDamage(baseDamage, SorceryConfig.styleModifiers(style.get()));
    }
}
