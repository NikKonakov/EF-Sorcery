package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.AttackClip;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tells a player what a melee hit of theirs came to, in words (added after the author's review
 * of milestone M2, where a charged hit could not be told from an ordinary one).
 * <p>
 * Two things, both server-side:
 * <ul>
 *   <li>Always: a short line above the hotbar when a charged hit lands, with the damage and how
 *       much of it the Focus added. It is a stand-in until a charged hit has its own
 *       flash, sound and particles.</li>
 *   <li>For a player with debug mode on: one line in the fight log ({@code fightlog/FightLog})
 *       for every melee hit dealt, charged or not, and for every hit taken. Nothing goes to the
 *       chat (the author's request of 2026-12-22).</li>
 * </ul>
 */
public final class HitReport {
    private HitReport() {}

    /** What a charge did, remembered from just before the hit until just after it. */
    private record Charged(float focusSpent, float extraDamage, CeModel.Carrier carrier, long gameTime) {}

    /**
     * One entry per player, between the "before" and the "after" event of the same hit. Both
     * run on the server thread within the same tick. A WeakHashMap forgets a player who left.
     */
    private static final Map<ServerPlayer, Charged> PENDING = new WeakHashMap<>();

    /**
     * The last melee hit of a player that landed, for whoever wants to show it. The test panel
     * reads it ({@code testui/CoreTestPanelRows}); nothing in the rules does.
     *
     * @param targetName  what was hit
     * @param damage      the final damage of the hit
     * @param charged     the hit spent a charge
     * @param focusSpent the share of the Focus it spent, 0 when not charged
     * @param extraDamage the damage the charge added to the hit itself: 0 when not charged, and 0
     *                    for a fist, whose charge arrives with the second impact
     * @param ceBefore    the player's cursed energy before the hit's gain
     * @param ceAfter     and after it
     * @param gameTime    the level's game time when it landed
     */
    public record LastHit(String targetName, float damage, boolean charged, float focusSpent, float extraDamage,
                          float ceBefore, float ceAfter, long gameTime) {}

    /** The last melee hit of this player that landed, or null when there was none since this player entity was made (joining, respawning). */
    @Nullable
    public static LastHit lastHit(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_HIT).orElse(null);
    }

    /**
     * The last hit a player took, for whoever wants to show it. The test panel reads it;
     * nothing in the rules does.
     *
     * @param attackerName who dealt it, or "something" for damage with no attacker
     * @param damage       the damage that reached the player
     * @param ceBefore     the player's cursed energy before the hit's gain
     * @param ceAfter      and after it; the same when the hit gave none
     * @param gameTime     the level's game time when it landed
     */
    public record LastHitTaken(String attackerName, float damage, float ceBefore, float ceAfter, long gameTime) {}

    /** The last hit this player took, or null when there was none since this player entity was made. */
    @Nullable
    public static LastHitTaken lastHitTaken(ServerPlayer player) {
        return player.getData(SorceryAttachments.LAST_HIT_TAKEN).orElse(null);
    }

    /** Called by {@link CursedEnergy} after a hit reached the player and its cursed energy gain, if any, was given. */
    static void taken(ServerPlayer player, @Nullable Entity attacker, float damage, float ceBefore, float ceAfter) {
        String attackerName = attacker == null ? "something" : attacker.getName().getString();
        player.setData(SorceryAttachments.LAST_HIT_TAKEN, Optional.of(new LastHitTaken(
            attackerName, damage, ceBefore, ceAfter, player.level().getGameTime())));
        if (FightLog.reaches(player)) {
            FightLog.add(player, FightLogText.taken(attackerName, damage),
                "Cursed energy " + oneDecimal(ceBefore) + " -> " + oneDecimal(ceAfter) + ".");
        }
    }

    /** Called by {@link FocusCharge} at the moment a hit spends the Focus. */
    static void charged(ServerPlayer player, float focusSpent, float extraDamage, CeModel.Carrier carrier) {
        PENDING.put(player, new Charged(focusSpent, extraDamage, carrier, player.level().getGameTime()));
    }

    /**
     * Called by {@link CursedEnergy} after a melee hit of the player has landed.
     *
     * @param damage   the final damage of the hit
     * @param ceBefore the player's cursed energy before the hit's gain
     * @param ceAfter  and after it
     */
    static void landed(ServerPlayer player, LivingEntity target, float damage, float ceBefore, float ceAfter) {
        Charged charged = PENDING.remove(player);
        // A charge whose hit never landed (it dealt no damage) must not be pinned on a later hit.
        if (charged != null && charged.gameTime() != player.level().getGameTime()) {
            charged = null;
        }

        // Remembered for the test panel; the rules are done with this hit.
        player.setData(SorceryAttachments.LAST_HIT, Optional.of(new LastHit(target.getName().getString(), damage, charged != null,
            charged != null ? charged.focusSpent() : 0.0F, charged != null ? charged.extraDamage() : 0.0F,
            ceBefore, ceAfter, player.level().getGameTime())));

        // What the players see of the hit: both fighters stand still for a moment.
        HitStop.playerHitLanded(player, target, damage, charged != null);

        if (charged != null) {
            // Temporary stand-in for the hit effect the mod does not have yet.
            ChargeEffects.chargedHit(target, charged.focusSpent());
            // "true" puts the line above the hotbar instead of into the chat. A fist spends
            // Focus only when Divergent Fist fires; that punch's line is written there
            // (technique/DivergentFist.landed), which knows whether an impact follows.
            if (charged.carrier() != CeModel.Carrier.FIST) {
                player.displayClientMessage(Component.translatable("message.epicfight_sorcery.charged_hit",
                    oneDecimal(damage), oneDecimal(charged.extraDamage()), percent(charged.focusSpent())), true);
            }
        }

        // Asked first: the clip's name is read from Epic Fight, which nobody else needs to pay for.
        if (FightLog.reaches(player)) {
            String clip = AttackClip.shortNameOf(player);
            FightLog.add(player,
                FightLogText.hit(FightLogText.moveName(clip), damage, target.getName().getString(), charged != null,
                    charged != null ? charged.extraDamage() : 0.0F, charged != null ? charged.focusSpent() : 0.0F),
                "clip=" + (clip.isEmpty() ? "none" : clip) + " " + detail(player, charged, ceBefore, ceAfter));
        }
    }

    /** What the fight log's file says about a hit beyond its short line: why the damage is what it is. */
    private static String detail(ServerPlayer player, Charged charged, float ceBefore, float ceAfter) {
        StringBuilder line = new StringBuilder();
        if (!SorceryPlayers.get(player).isSorcerer()) {
            return line.append("A Human: no cursed energy rules apply.").toString();
        }
        if (Reinforcement.appliesTo(player)) {
            // The two numbers that make a Sorcerer's plain punch stronger than a Human's.
            line.append("Bare fist: +").append(oneDecimal(SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.get().floatValue()))
                .append(", then x").append(twoDecimals(SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.get().floatValue()))
                .append(" (Reinforcement). ");
        }
        if (charged != null && charged.carrier() == CeModel.Carrier.FIST) {
            line.append("Focus ").append(percent(charged.focusSpent()))
                .append("% spent on Divergent Fist: the punch gets nothing from it, the second impact carries it. ");
        } else if (charged != null) {
            line.append("Charged: Focus ").append(percent(charged.focusSpent())).append("% spent, +")
                .append(oneDecimal(charged.extraDamage())).append(" added before the move's own multiplier (")
                .append(carrierName(charged.carrier())).append("). ");
        } else {
            float focus = SorceryPlayers.get(player).getFocus();
            line.append(focus > 0.0F
                ? "Focus kept at " + percent(focus) + "%: this hit carried no second impact, and a fist spends Focus only on one. "
                : "Not charged: the Focus was empty. ");
        }
        line.append("Cursed energy ").append(oneDecimal(ceBefore)).append(" -> ").append(oneDecimal(ceAfter)).append(". ");
        // The combat label and the regeneration rule follow this answer.
        return line.append(CombatTracker.isInCombat(player)
            ? "Real fight: yes."
            : "Real fight: no (it starts when a mob attacks you; never in creative mode).").toString();
    }

    private static String carrierName(CeModel.Carrier carrier) {
        return switch (carrier) {
            case FIST -> "fist";
            case WEAPON -> "weapon";
            case UNBREAKABLE_WEAPON -> "unbreakable weapon";
        };
    }

    private static String oneDecimal(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String twoDecimals(float value) {
        return String.format(Locale.ROOT, "%.2f", value);
    }

    private static int percent(float fraction) {
        return Math.round(Math.max(0.0F, Math.min(1.0F, fraction)) * 100.0F);
    }
}
