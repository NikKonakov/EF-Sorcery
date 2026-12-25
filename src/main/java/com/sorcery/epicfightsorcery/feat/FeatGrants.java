package com.sorcery.epicfightsorcery.feat;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Gives feats to players (roadmap step 2.3). Server only.
 * <p>
 * Two ways in:
 * <ul>
 *   <li>{@link #earn}: for the code that notices a feat's moment in a fight. It applies the
 *       rules every feat shares before it grants.</li>
 *   <li>{@link #grant}: for {@code /sorcery feats grant}, which skips those rules on purpose.</li>
 * </ul>
 * Either way a feat is granted once per player, opens its step or stage, sets the book's "!"
 * and tells the player: a toast, a title in the middle of the screen and a line in the chat
 * ({@link ProgressNotice}).
 */
public final class FeatGrants {
    private FeatGrants() {}

    /**
     * A player did what a feat asks for. Grants it if the shared rules of design doc section 9
     * allow: the player is a Sorcerer, and not in creative, spectator or peaceful. Debug mode lifts
     * the last part ({@code combat/CombatTracker}).
     * <p>
     * The caller checks what is special about its own feat (how big the hit was, how many
     * enemies were near) and, for the mob involved, {@link #counts}.
     *
     * @return true when the feat was granted just now
     */
    public static boolean earn(ServerPlayer player, Feat feat) {
        return mayEarn(player) && grant(player, feat);
    }

    /**
     * Grants a feat with no questions asked.
     *
     * @return true when the player did not have the feat before; false changes nothing but still
     *         makes sure that what the feat opens is open
     */
    public static boolean grant(ServerPlayer player, Feat feat) {
        if (!Feats.award(SorceryPlayers.get(player), feat)) {
            return false;
        }
        // The player data reaches the client by itself on the next tick. This packet only says
        // "show the toast now", which the data cannot say: it has no idea what is new.
        PacketDistributor.sendToPlayer(player, new FeatEarnedPayload(feat.id()));
        // The toast is small and in a corner. The title and the chat line make sure the player
        // sees what they have just gained.
        ProgressNotice.featEarned(player, feat);
        return true;
    }

    /** Can this player earn feats right now? Only a Sorcerer, and never without danger. */
    public static boolean mayEarn(ServerPlayer player) {
        return SorceryPlayers.get(player).isSorcerer() && CombatTracker.canFight(player);
    }

    /**
     * Does this mob count for a feat of this player? Only a mob the player is in a real fight
     * with: one that attacked them, is not a player, not on the exclusion tag and not from a
     * spawner. In debug mode every mob counts. A feat about a hit, a kill or "enemies near" asks this for each mob.
     */
    public static boolean counts(ServerPlayer player, Entity opponent) {
        return CombatTracker.verdict(player, opponent).counts();
    }
}
