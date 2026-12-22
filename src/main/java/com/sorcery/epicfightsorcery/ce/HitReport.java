package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.awakening.Reinforcement;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Locale;
import java.util.Map;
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
 *       much of it the Buffer added. It is a stand-in until the presentation side gives a
 *       charged hit its own flash, sound and particles.</li>
 *   <li>With {@code /sorcery debug hits} switched on: one chat line for every melee hit, charged
 *       or not, with the damage, the Buffer and the cursed energy before and after.</li>
 * </ul>
 */
public final class HitReport {
    private HitReport() {}

    /** What a charge did, remembered from just before the hit until just after it. */
    private record Charged(float bufferSpent, float extraDamage, CeModel.Carrier carrier, long gameTime) {}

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
     * @param bufferSpent the share of the Buffer it spent, 0 when not charged
     * @param extraDamage the damage the charge added, 0 when not charged
     * @param ceBefore    the player's cursed energy before the hit's gain
     * @param ceAfter     and after it
     * @param gameTime    the level's game time when it landed
     */
    public record LastHit(String targetName, float damage, boolean charged, float bufferSpent, float extraDamage,
                          float ceBefore, float ceAfter, long gameTime) {}

    /** One entry per player; a WeakHashMap forgets a player who left. Server thread only. */
    private static final Map<ServerPlayer, LastHit> LAST_HITS = new WeakHashMap<>();

    /** The last melee hit of this player that landed, or null when there was none since this player entity was made (joining, respawning). */
    @Nullable
    public static LastHit lastHit(ServerPlayer player) {
        return LAST_HITS.get(player);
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

    /** One entry per player; a WeakHashMap forgets a player who left. Server thread only. */
    private static final Map<ServerPlayer, LastHitTaken> LAST_HITS_TAKEN = new WeakHashMap<>();

    /** The last hit this player took, or null when there was none since this player entity was made. */
    @Nullable
    public static LastHitTaken lastHitTaken(ServerPlayer player) {
        return LAST_HITS_TAKEN.get(player);
    }

    /** Called by {@link CursedEnergy} after a hit reached the player and its cursed energy gain, if any, was given. */
    static void taken(ServerPlayer player, @Nullable Entity attacker, float damage, float ceBefore, float ceAfter) {
        LAST_HITS_TAKEN.put(player, new LastHitTaken(attacker == null ? "something" : attacker.getName().getString(),
            damage, ceBefore, ceAfter, player.level().getGameTime()));
    }

    /** Called by {@link BufferCharge} at the moment a hit spends the Buffer. */
    static void charged(ServerPlayer player, float bufferSpent, float extraDamage, CeModel.Carrier carrier) {
        PENDING.put(player, new Charged(bufferSpent, extraDamage, carrier, player.level().getGameTime()));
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

        LAST_HITS.put(player, new LastHit(target.getName().getString(), damage, charged != null,
            charged != null ? charged.bufferSpent() : 0.0F, charged != null ? charged.extraDamage() : 0.0F,
            ceBefore, ceAfter, player.level().getGameTime()));

        if (charged != null) {
            // Temporary stand-in for the presentation side's hit effect.
            ChargeEffects.chargedHit(target, charged.bufferSpent());
            // "true" puts the line above the hotbar instead of into the chat.
            player.displayClientMessage(Component.translatable("message.epicfight_sorcery.charged_hit",
                oneDecimal(damage), oneDecimal(charged.extraDamage()), percent(charged.bufferSpent())), true);
        }

        if (player.getData(SorceryAttachments.DEBUG_HITS)) {
            player.sendSystemMessage(Component.literal(debugLine(player, target, damage, charged, ceBefore, ceAfter)));
        }
    }

    /** Switches the chat line for every hit on or off for this player. Returns the new state. */
    public static boolean toggleDebug(ServerPlayer player) {
        boolean on = !player.getData(SorceryAttachments.DEBUG_HITS);
        player.setData(SorceryAttachments.DEBUG_HITS, on);
        return on;
    }

    private static String debugLine(ServerPlayer player, LivingEntity target, float damage, Charged charged,
                                    float ceBefore, float ceAfter) {
        StringBuilder line = new StringBuilder("[hits] ")
            .append(oneDecimal(damage)).append(" damage to ").append(target.getName().getString()).append(". ");
        if (!SorceryPlayers.get(player).isSorcerer()) {
            return line.append("You are Human: no cursed energy rules apply.").toString();
        }
        if (Reinforcement.appliesTo(player)) {
            // The two numbers that make a Sorcerer's plain punch stronger than a Human's.
            line.append("Bare fist: +").append(oneDecimal(SorceryConfig.REINFORCEMENT_FIST_DAMAGE_BONUS.get().floatValue()))
                .append(", then x").append(twoDecimals(SorceryConfig.REINFORCEMENT_FIST_DAMAGE_MULTIPLIER.get().floatValue()))
                .append(" (Reinforcement). ");
        }
        if (charged != null) {
            line.append("Charged: Buffer ").append(percent(charged.bufferSpent())).append("% spent, +")
                .append(oneDecimal(charged.extraDamage())).append(" added before the move's own multiplier (")
                .append(carrierName(charged.carrier())).append("). ");
        } else {
            line.append("Not charged: the Buffer was empty. ");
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
