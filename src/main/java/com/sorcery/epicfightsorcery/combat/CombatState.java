package com.sorcery.epicfightsorcery.combat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Which mobs one player is fighting right now (roadmap step 2.2). It is the memory behind the
 * question "is this a real fight?".
 * <p>
 * A fight with a mob starts when that mob attacks the player. It goes on while blows are
 * exchanged and the mob stays near, and it is over when the mob dies, falls behind or nothing
 * has happened between the two for a while. The player is "in combat" while at least one such
 * fight is open. Hitting a mob that never attacked opens nothing: that is what keeps a training
 * dummy, a cow or an AFK spot next to a trapped zombie from counting.
 * <p>
 * The class is plain Java: mobs are known only by their id, time is a counter that
 * {@link #tick} moves, and "near" is a question the caller answers. So {@code CombatStateTest}
 * can play a whole fight without starting the game. {@link CombatTracker} feeds it from the
 * game's events.
 * <p>
 * It is not saved. A player who logs out or dies starts with no open fight.
 */
public final class CombatState {

    /** For each mob in an open fight: the value of {@link #now} at the last blow in either direction. */
    private final Map<UUID, Long> lastBlow = new HashMap<>();

    /** Ticks this state has lived through. Only differences between two values matter. */
    private long now;

    /** A mob's attack reached the player: opens the fight with it, or keeps it going. */
    public void opponentAttacked(UUID opponent) {
        lastBlow.put(opponent, now);
    }

    /**
     * The player damaged a mob. Keeps an open fight with it going; opens nothing.
     *
     * @return true when the mob is one the player is fighting
     */
    public boolean playerHit(UUID opponent) {
        if (!lastBlow.containsKey(opponent)) {
            return false;
        }
        lastBlow.put(opponent, now);
        return true;
    }

    /**
     * One game tick. Ends every fight that has gone quiet for longer than {@code memoryTicks},
     * and every fight whose mob is no longer near.
     *
     * @param memoryTicks how many ticks a fight stays open after its last blow
     * @param stillNear   asked for each mob in an open fight: is it alive and close enough?
     * @return true when the player is in combat after this tick
     */
    public boolean tick(int memoryTicks, Predicate<UUID> stillNear) {
        now++;
        lastBlow.entrySet().removeIf(fight -> now - fight.getValue() > memoryTicks || !stillNear.test(fight.getKey()));
        return inCombat();
    }

    /** True while at least one fight is open. */
    public boolean inCombat() {
        return !lastBlow.isEmpty();
    }

    /** True while the fight with this mob is open. */
    public boolean isFighting(UUID opponent) {
        return lastBlow.containsKey(opponent);
    }

    /** How many mobs the player is fighting. */
    public int opponents() {
        return lastBlow.size();
    }

    /** Ends every fight at once, for example when the player switches to creative mode. */
    public void clear() {
        lastBlow.clear();
    }
}
