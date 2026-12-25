package com.sorcery.epicfightsorcery.combat;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Remembers that something has happened in the running swing of a player, for a rule that counts a swing
 * once although it meets several enemies: the energy of the Focus ({@code technique/DivergentFist}) and
 * the clean series ({@code fist/StyleLadder}). A swing meets the second enemy often a tick after the
 * first, so "in the same tick" is not enough.
 * <p>
 * Each rule keeps an object of its own. A swing is over when its hit window closes. Outside Epic Fight's
 * battle mode there are no swings: nothing is remembered there, and the answer is always "not yet".
 * Server thread only.
 */
public final class OncePerSwing {

    private static final List<OncePerSwing> ALL = new ArrayList<>();

    private final Set<ServerPlayer> done = Collections.newSetFromMap(new WeakHashMap<>());

    public OncePerSwing() {
        ALL.add(this);
    }

    /** Called once from the mod constructor. */
    public static void init() {
        // Also posted when something ends the clip in the middle of its hit window.
        EpicFightEventHooks.Animation.ATTACK_PHASE_END.registerEvent(event -> {
            if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player) {
                swingOver(player);
            }
        });
    }

    /** The hit window has closed. Public for the GameTests that deal hits without playing the clip to its end. */
    public static void swingOver(ServerPlayer player) {
        ALL.forEach(rule -> rule.done.remove(player));
    }

    /** It has happened in the swing this player is in. */
    public void done(ServerPlayer player) {
        if (isSwinging(player)) {
            this.done.add(player);
        }
    }

    /** It is taken back: a later enemy of the same swing may have it. */
    public void undo(ServerPlayer player) {
        this.done.remove(player);
    }

    public boolean isDone(ServerPlayer player) {
        return this.done.contains(player) && isSwinging(player);
    }

    /** Is a clip with a blow in it playing for this player: an ordinary hit or a special? False outside battle mode. */
    public static boolean isSwinging(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && patch.isEpicFightMode()
            && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof AttackAnimation;
    }
}
