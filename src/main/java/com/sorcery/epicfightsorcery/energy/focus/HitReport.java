package com.sorcery.epicfightsorcery.energy.focus;

import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.core.text.NumberText.percent;
import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.AttackClip;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.progress.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Tells a tester what a melee hit of theirs came to, in words (added after the author's review
 * of milestone M2, where a charged hit could not be told from an ordinary one): for a player with
 * debug mode on, one line in the fight log ({@code dev/fightlog/FightLog}) for every melee hit dealt,
 * charged or not, and for every hit taken. Nothing goes to the chat,
 * and nothing over the hotbar any more: nobody reads numbers in the middle of a
 * fight. It all runs on the server.
 */
public final class HitReport {
    private HitReport() {}

    /** What a charge did, remembered from just before the hit until just after it. */
    private record Charged(float focusSpent, float taken, float extraDamage, CeModel.Carrier carrier, long gameTime) {}

    /**
     * One entry per player, between the "before" and the "after" event of the same hit. Both
     * run on the server thread within the same tick. A WeakHashMap forgets a player who left.
     */
    private static final Map<ServerPlayer, Charged> PENDING = new WeakHashMap<>();

    /**
     * The last melee hit of a player that landed, for whoever wants to show it. The test panel
     * reads it ({@code dev/testui/CoreTestPanelRows}); nothing in the rules does.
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
    static void charged(ServerPlayer player, float focusSpent, float taken, float extraDamage, CeModel.Carrier carrier) {
        PENDING.put(player, new Charged(focusSpent, taken, extraDamage, carrier, player.level().getGameTime()));
    }

    /**
     * Called by {@link CursedEnergy} after a melee hit of the player has landed.
     *
     * @param damage   the final damage of the hit
     * @param ceBefore the player's cursed energy before the hit's gain
     * @param ceAfter  and after it
     * @return true when the hit spent a charge
     */
    static boolean landed(ServerPlayer player, LivingEntity target, float damage, float ceBefore, float ceAfter) {
        Charged charged = PENDING.remove(player);
        // A charge whose hit never landed (it dealt no damage) must not be pinned on a later hit.
        if (charged != null && charged.gameTime() != player.level().getGameTime()) {
            charged = null;
        }

        // Remembered for the test panel; the rules are done with this hit.
        player.setData(SorceryAttachments.LAST_HIT, Optional.of(new LastHit(target.getName().getString(), damage, charged != null,
            charged != null ? charged.taken() : 0.0F, charged != null ? charged.extraDamage() : 0.0F,
            ceBefore, ceAfter, player.level().getGameTime())));

        // Asked first: the clip's name is read from Epic Fight, which nobody else needs to pay for.
        if (FightLog.reaches(player)) {
            String clip = AttackClip.shortNameOf(player);
            FightLog.add(player,
                FightLogText.hit(FightLogText.moveName(clip), damage, target.getName().getString(), charged != null,
                    charged != null ? charged.extraDamage() : 0.0F, charged != null ? charged.taken() : 0.0F),
                "clip=" + (clip.isEmpty() ? "none" : clip) + " " + detail(player, charged, ceBefore, ceAfter));
        }
        return charged != null;
    }

    /** What the fight log's file says about a hit beyond its short line: why the damage is what it is. */
    private static String detail(ServerPlayer player, Charged charged, float ceBefore, float ceAfter) {
        StringBuilder line = new StringBuilder();
        if (!SorceryPlayers.get(player).isSorcerer()) {
            return line.append("A Human: no cursed energy rules apply.").toString();
        }
        if (Reinforcement.appliesTo(player)) {
            // The numbers that make a Sorcerer's plain punch stronger than a Human's: the last one is the share of his step.
            line.append("Bare fist: +").append(oneDecimal(SorceryConfig.BALANCE.damage(DamageKey.FIST_BONUS)))
                .append(", then x").append(twoDecimals(SorceryConfig.BALANCE.damage(DamageKey.FIST_MULTIPLIER)))
                .append(" (Reinforcement), x").append(twoDecimals(SorceryConfig.BALANCE.punchFactor(SorceryPlayers.get(player).getStyleStep())))
                .append(" (his step). ");
        }
        if (charged != null && charged.carrier() == CeModel.Carrier.FIST) {
            line.append("Focus ").append(percent(charged.taken()))
                .append("% spent on Divergent Fist: the punch gets nothing from it, the second impact carries it. ");
        } else if (charged != null) {
            line.append("Charged: Focus ").append(percent(charged.taken())).append("% spent, +")
                .append(oneDecimal(charged.extraDamage())).append(" added before the move's own multiplier (")
                .append(carrierName(charged.carrier())).append("). ");
        } else {
            float focus = SorceryPlayers.get(player).getFocus();
            line.append(focus > 0.0F
                ? "Focus kept at " + percent(focus) + "%: this hit carried no second impact, and a fist spends Focus only on one. "
                : "Not charged: the Focus was empty. ");
        }
        line.append("Cursed energy ").append(oneDecimal(ceBefore)).append(" -> ").append(oneDecimal(ceAfter)).append(". ");
        // The combat icon and the regeneration rule follow this answer.
        return line.append(CombatTracker.isInCombat(player)
            ? "Real fight: yes."
            : "Real fight: no.").toString();
    }

    private static String carrierName(CeModel.Carrier carrier) {
        return switch (carrier) {
            case FIST -> "fist";
            case WEAPON -> "weapon";
            case UNBREAKABLE_WEAPON -> "unbreakable weapon";
        };
    }
}
