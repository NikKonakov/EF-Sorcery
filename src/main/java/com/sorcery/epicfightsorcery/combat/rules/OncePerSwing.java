package com.sorcery.epicfightsorcery.combat.rules;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The one answer to "once per swing": for a rule that counts a swing once although it meets several enemies. The energy of the Focus
 * ({@code combat/divergent/DivergentFist}), what a blow fills ({@code energy/focus/FocusGain}, {@code combat/flash/FlashGauge}) and what it spends ({@code energy/focus/FocusCharge}) ask here.
 * <p>
 * It has happened when it happened in this very tick, or in the swing that runs. A swing is over when its hit window closes. Outside
 * Epic Fight's battle mode there are no swings, and only the tick counts ({@link SwingMemory}).
 * <p>
 * Each rule keeps an object of its own. What it holds of a player is two small facts about a moment, so it does no harm that a respawned player is handed
 * the dead one's (the same id makes the two equal). Server thread only.
 */
public final class OncePerSwing {

    private static final List<OncePerSwing> ALL = new ArrayList<>();

    private final Map<ServerPlayer, SwingMemory> memories = new WeakHashMap<>();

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
        ALL.forEach(rule -> {
            SwingMemory memory = rule.memories.get(player);
            if (memory != null) {
                memory.fromTheNextTickOn();
            }
        });
    }

    /** For GameTests, within which the clock of the world stands still: in the game a tick would have gone by, and the swing runs on. */
    public static void aTickPasses(ServerPlayer player) {
        ALL.forEach(rule -> {
            SwingMemory memory = rule.memories.get(player);
            if (memory != null) {
                memory.aTickPasses();
            }
        });
    }

    /** It happens now, in the swing this player is in. */
    public void done(ServerPlayer player) {
        this.memories.computeIfAbsent(player, key -> new SwingMemory()).done(player.level().getGameTime(), isSwinging(player));
    }

    /** It is taken back: an enemy whom the same swing meets in a later tick may have it. */
    public void undo(ServerPlayer player) {
        SwingMemory memory = this.memories.get(player);
        if (memory != null) {
            memory.fromTheNextTickOn();
        }
    }

    /** As if it had never happened: the next hit is a new blow, also in the same tick. After a death, and for GameTests. */
    public void forget(ServerPlayer player) {
        this.memories.remove(player);
    }

    /** Has it happened in this swing, or in this very tick? */
    public boolean isDone(ServerPlayer player) {
        SwingMemory memory = this.memories.get(player);
        return memory != null && memory.isDone(player.level().getGameTime(), isSwinging(player));
    }

    /** The same without the tick, for a rule that hears only the blows of battle mode: there every blow belongs to a swing. */
    public boolean isDoneInSwing(ServerPlayer player) {
        SwingMemory memory = this.memories.get(player);
        return memory != null && memory.isDoneInSwing(isSwinging(player));
    }

    /** Did it last happen at this game time? */
    public boolean wasDoneAt(ServerPlayer player, long gameTime) {
        SwingMemory memory = this.memories.get(player);
        return memory != null && memory.wasDoneAt(gameTime);
    }

    /** Is a clip with a blow in it playing for this player: an ordinary hit or a special? False outside battle mode. */
    public static boolean isSwinging(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && patch.isEpicFightMode()
            && patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof AttackAnimation;
    }
}
