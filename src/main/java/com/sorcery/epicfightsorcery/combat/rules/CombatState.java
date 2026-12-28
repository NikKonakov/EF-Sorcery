package com.sorcery.epicfightsorcery.combat.rules;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

/**
 * Which mobs one player is fighting right now (roadmap step 2.2). It is the memory behind the
 * question "is this a real fight?".
 * <p>
 * A fight with a mob starts when that mob attacks the player. It goes on while blows are
 * exchanged and the mob stays near, and it is over when the mob dies, falls behind or nothing
 * has happened between the two for a while. Hitting a mob that never attacked opens nothing
 * (outside debug mode, see {@link #opensInDebugMode}): that is what keeps a training dummy, a cow or an AFK spot next to a trapped zombie from
 * counting.
 * <p>
 * The player is "in combat" while at least one such fight is open, and a little longer (added
 * after the author's play-test of milestone M2, where combat dropped the moment a mob died):
 * <ul>
 *   <li>for a set time after a mob the player was fighting has died;</li>
 *   <li>and after the last fight is over, for as long as some mob that is after the player is
 *       still close by.</li>
 * </ul>
 * Neither of the two starts combat, and neither is an open fight: {@link #inOpenFight} stays
 * the strict answer, for the things that must not be farmed by standing near a trapped mob.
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

    /**
     * The open fights in which the player has lost health since that fight began. The style
     * ladder's step Mastery asks for a kill in a fight that is not in here ({@link #isCleanFight}).
     */
    private final Set<UUID> healthLostIn = new HashSet<>();

    /**
     * The open fights that were already going on when the goal that asks for a clean fight
     * became the next one ({@link #cleanFightsStartOver}). They are not clean either.
     */
    private final Set<UUID> beganBeforeGoal = new HashSet<>();

    /**
     * The open fights that would not be open in ordinary play: with a mob that never attacked, or
     * one that does not count there ({@link #opensInDebugMode}).
     */
    private final Set<UUID> onlyInDebugMode = new HashSet<>();

    /** Is the fight with one mob a clean one, and if not, why not. Shown to the tester, see {@link #cleanOf}. */
    public enum Clean {
        /** The fight is open, no health was lost in it and it began after the goal did. */
        CLEAN,
        /** There is no open fight with this mob: it never attacked, or the fight is over. */
        NO_FIGHT,
        /** The player lost health since the fight began. */
        HEALTH_LOST,
        /** The fight was already open when the goal became the next one. */
        BEGAN_BEFORE_GOAL
    }

    /** Ticks this state has lived through. Only differences between two values matter. */
    private long now;

    /**
     * How often, in ticks, the state asks whether a mob that is after the player is close by.
     * The game's answer is a search through the mobs around the player, so it is not asked every
     * tick. Combat can outlast the last such mob by up to this long: half a second.
     */
    public static final int THREAT_CHECK_TICKS = 10;

    /** With no open fight, combat lasts while {@link #now} is not past this. -1: not at all. */
    private long combatUntil = -1;

    /** The value of {@link #now} at which the next question about a mob close by is due. */
    private long nextThreatCheck;

    /** A mob's attack reached the player: opens the fight with it, or keeps it going. */
    public void opponentAttacked(UUID opponent) {
        lastBlow.put(opponent, now);
        if (onlyInDebugMode.remove(opponent)) {
            // In ordinary play the fight begins only now, so what came before is not held against it.
            healthLostIn.remove(opponent);
            beganBeforeGoal.remove(opponent);
        }
    }

    /**
     * A blow that is enough only in debug mode ({@link CombatTracker#debugLifts}), such as the
     * player's own hit on a mob that never attacked: opens the fight, or keeps it going.
     */
    public void opensInDebugMode(UUID opponent) {
        if (lastBlow.put(opponent, now) == null) {
            onlyInDebugMode.add(opponent);
        }
    }

    /** True while a fight is open that is one in ordinary play too: the mob began it. */
    public boolean isRealFight(UUID opponent) {
        return lastBlow.containsKey(opponent) && !onlyInDebugMode.contains(opponent);
    }

    /** Debug mode is off again: the fights it alone had opened are over. The others go on. */
    public void endFightsOfDebugMode() {
        lastBlow.keySet().removeAll(onlyInDebugMode);
        onlyInDebugMode.clear();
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
     * A mob died. If the player was fighting it, that fight is over, and combat lasts
     * {@code lingerTicks} longer, so that a kill in the middle of a group does not drop the
     * player out of combat. The death of any other mob changes nothing.
     */
    public void opponentDied(UUID opponent, int lingerTicks) {
        healthLostIn.remove(opponent);
        beganBeforeGoal.remove(opponent);
        onlyInDebugMode.remove(opponent);
        if (lastBlow.remove(opponent) != null) {
            combatUntil = Math.max(combatUntil, now + Math.max(0, lingerTicks));
        }
    }

    /**
     * One game tick. Ends every fight that has gone quiet for longer than {@code memoryTicks},
     * and every fight whose mob is no longer near. When no fight is left but combat is not over
     * yet, it asks now and then whether a mob that is after the player is close by, and stays
     * in combat while the answer is yes.
     *
     * @param memoryTicks how many ticks a fight stays open after its last blow
     * @param stillNear   asked for each mob in an open fight: is it alive and close enough?
     * @param threatened  is a mob that is after the player close by? Asked only when the answer
     *                    can change something: never at peace and never during an open fight
     * @return true when the player is in combat after this tick
     */
    public boolean tick(int memoryTicks, Predicate<UUID> stillNear, BooleanSupplier threatened) {
        now++;
        boolean hadFight = !lastBlow.isEmpty();
        lastBlow.entrySet().removeIf(fight -> now - fight.getValue() > memoryTicks || !stillNear.test(fight.getKey()));
        // A fight that is over takes its mark with it: if the same mob attacks again later, that is a new fight.
        healthLostIn.retainAll(lastBlow.keySet());
        beganBeforeGoal.retainAll(lastBlow.keySet());
        onlyInDebugMode.retainAll(lastBlow.keySet());
        if (lastBlow.isEmpty()) {
            // Either the last fight ended on this very tick, or combat is running on borrowed time.
            boolean dueNow = hadFight || (now <= combatUntil && now >= nextThreatCheck);
            if (dueNow) {
                nextThreatCheck = now + THREAT_CHECK_TICKS;
                if (threatened.getAsBoolean()) {
                    combatUntil = Math.max(combatUntil, now + THREAT_CHECK_TICKS);
                }
            }
        }
        return inCombat();
    }

    /**
     * True while the player is in combat: a fight is open, a mob they were fighting died a
     * moment ago, or a mob that is after them is still close by after the last fight.
     */
    public boolean inCombat() {
        return !lastBlow.isEmpty() || now <= combatUntil;
    }

    /**
     * How many ticks combat goes on by itself after the last open fight ended: the time left
     * after a kill, or until the next look for a mob that is after the player. 0 while a fight
     * is open and when the player is out of combat. Only shown; no rule asks for it.
     */
    public long lingerTicksLeft() {
        return lastBlow.isEmpty() ? Math.max(0L, combatUntil - now) : 0L;
    }

    /**
     * The strict answer: true only while at least one fight is open, which takes a mob that
     * attacked the player and blows that go on. Use it for what must not grow by waiting.
     */
    public boolean inOpenFight() {
        return !lastBlow.isEmpty();
    }

    /** True while the fight with this mob is open. */
    public boolean isFighting(UUID opponent) {
        return lastBlow.containsKey(opponent);
    }

    /**
     * The player lost health, to anything: a mob, a fall, fire. Every fight that is open right
     * now stops being a clean one. A blocked or dodged attack takes no health and is not
     * reported here.
     */
    public void playerLostHealth() {
        healthLostIn.addAll(lastBlow.keySet());
    }

    /**
     * None of the fights that are open right now counts as a clean one any more, although no
     * health was lost: the goal that asks for a clean fight has only just become the next one,
     * and a goal counts from zero when its turn comes. The fights themselves go on.
     */
    public void cleanFightsStartOver() {
        beganBeforeGoal.addAll(lastBlow.keySet());
    }

    /**
     * True while the fight with this mob is a clean one: it is open, the player has lost no
     * health since it began (which is since the mob's first attack reached them), and it began
     * after the last call of {@link #cleanFightsStartOver}. A mob that never attacked has no
     * fight, so the answer for it is false.
     */
    public boolean isCleanFight(UUID opponent) {
        return cleanOf(opponent) == Clean.CLEAN;
    }

    /**
     * The same question as {@link #isCleanFight}, with the reason when the answer is no. When
     * health was lost in a fight that also began before the goal, the lost health is the answer:
     * it is the one the player can do something about.
     */
    public Clean cleanOf(UUID opponent) {
        if (!lastBlow.containsKey(opponent)) {
            return Clean.NO_FIGHT;
        }
        if (healthLostIn.contains(opponent)) {
            return Clean.HEALTH_LOST;
        }
        return beganBeforeGoal.contains(opponent) ? Clean.BEGAN_BEFORE_GOAL : Clean.CLEAN;
    }

    /** How many of the open fights are clean ones right now. Only shown; no rule asks for it. */
    public int cleanFights() {
        int clean = 0;
        for (UUID opponent : lastBlow.keySet()) {
            if (cleanOf(opponent) == Clean.CLEAN) {
                clean++;
            }
        }
        return clean;
    }

    /** How many mobs the player is fighting. */
    public int opponents() {
        return lastBlow.size();
    }

    /** Ends every fight at once, for example when the player switches to creative mode. */
    public void clear() {
        lastBlow.clear();
        healthLostIn.clear();
        beganBeforeGoal.clear();
        onlyInDebugMode.clear();
        combatUntil = -1;
    }
}
