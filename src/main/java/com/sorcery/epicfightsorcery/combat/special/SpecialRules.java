package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/**
 * The rules of the special moves as plain arithmetic, like {@code combat/fist/FightingStyleRules}: which
 * move comes, when it may start, how a fall adds to the elbow drop. No Minecraft import, so
 * {@code SpecialRulesTest} proves them without the game; {@link SpecialMoves} connects them to it.
 */
public final class SpecialRules {
    private SpecialRules() {}

    /** What the player is doing when the key is pressed. */
    public enum Situation {
        STANDING,
        /** Sprinting, long enough for the run to be more than a double tap. */
        RUNNING,
        AIR,
        /** The same after he has fallen {@link AirDropRules#LONG_FALL} blocks, about half a second. Only the Powerhouse does something else then. */
        LONG_FALL,
        /** Swimming, riding, gliding, flying: no special. */
        NONE;

        public boolean isInTheAir() {
            return this == AIR || this == LONG_FALL;
        }
    }

    /**
     * Ticks of sprinting before the running special comes. Epic Fight asks for the same before a
     * sprint attack ({@code ComboAttacks}).
     */
    public static final int SPRINT_TICKS = 8;

    /** A floor this close under the feet still counts as standing: a step down is not a jump. */
    public static final float AIR_FROM_BLOCKS = 0.3F;

    /** Whom a blow has thrown no higher than this over a floor, a step's height, starts his special at once; from higher up it waits for the landing. */
    public static final float SMALL_HOP_BLOCKS = 0.6F;

    /** Blocks from the middle of a blow on the floor to the edge of a body that still gets the full blow. Further out it is the splash. */
    public static final double FULL_BLOW_BLOCKS = 0.9;

    /** Under a blow that breaks nothing off the shoulders give for so many seconds, and at most by about half as many degrees. */
    private static final float SHOULDERS_GIVE = 0.35F;
    private static final float SHOULDERS_GIVE_DEGREES = 14.0F;

    /** What Base has at its first step: something out of a run, something out of the air, and the blow that goes on with a series. */
    private static final Set<SpecialMove> BASE_AT_LAG = EnumSet.of(SpecialMove.FLYING_KICK, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW);

    /**
     * Has he this special at this step of the style ladder? Base begins with three and gets the others with Echo, where the kills with each of them
     * begin to count. The other styles are chosen later than that and are complete from the start.
     */
    public static boolean isOpen(FightingStyle style, StyleStep step, SpecialMove move) {
        return style != FightingStyle.DIVERGENT || step.isAtLeast(StyleStep.ECHO) || BASE_AT_LAG.contains(move);
    }

    /** The movement key that counts at this step: as long as Base has no special for a key, a held key changes nothing, and the series still goes on. */
    static ChaseRules.Held keyAt(FightingStyle style, StyleStep step, ChaseRules.Held held) {
        return style != FightingStyle.DIVERGENT || step.isAtLeast(StyleStep.ECHO) ? held : ChaseRules.Held.NONE;
    }

    /**
     * The move of a style in a situation, or empty when it has none. Folding has three here, for a
     * moment in which no hit has landed; its core is the leap out of a hit that did ({@link ChaseRules}).
     */
    public static Optional<SpecialMove> pick(FightingStyle style, Situation situation) {
        return SpecialCard.all().stream().filter(card -> card.style() == style && card.openings().contains(situation)).map(SpecialCard::move)
            .filter(move -> !PutAside.is(move)).findFirst();
    }

    /** The same from neutral with a movement key held at the press, for whom nothing keeps from the move of that key. */
    public static Optional<SpecialMove> pick(FightingStyle style, Situation situation, ChaseRules.Held held) {
        return pick(style, situation, held, false, move -> true);
    }

    /** The special to the side: in a running series with a side key held, and out of a dodge to that side ({@link SideAfterDodge}). */
    public static Optional<SpecialMove> toTheSide(FightingStyle style) {
        return FollowUps.of(style, ChaseRules.Opening.COMBO, ChaseRules.Held.RIGHT);
    }

    /**
     * The same with a movement key held at the press. Out of a run and in the air no key changes anything. What a key gives after a hit
     * that landed is in {@link FollowUps}.
     *
     * @param inASeries his series still runs, though this hit of it has met nobody ({@link Chasing#isInASeries})
     * @param canBegin  may the move of the key begin now: its cooldown is over, its stamina is there, its enemy is near? If not, the key gives
     *                  the special without a key
     */
    static Optional<SpecialMove> pick(FightingStyle style, Situation situation, ChaseRules.Held held, boolean inASeries, Predicate<SpecialMove> canBegin) {
        Optional<SpecialMove> ofKey = situation == Situation.STANDING ? standingWithKey(style, held, inASeries).filter(canBegin) : Optional.empty();
        return ofKey.isPresent() ? ofKey : pick(style, situation);
    }

    /**
     * What a movement key makes of the special from standing. "Sneak" gives the three styles that wait for a blow their stance, from
     * neutral and while a series runs, and it is the only key that does. In a fight he walks round the enemy and away from him all the time, and then he
     * wants the special he always has: so "back" means nothing, and the side keys only while a series runs.
     */
    private static Optional<SpecialMove> standingWithKey(FightingStyle style, ChaseRules.Held held, boolean inASeries) {
        boolean toTheSide = inASeries && (held == ChaseRules.Held.LEFT || held == ChaseRules.Held.RIGHT);
        return toTheSide || asksForTheStance(style, held) ? FollowUps.of(style, ChaseRules.Opening.COMBO, held) : Optional.empty();
    }

    /** Is this the key with which this style stands and lets the enemy strike first? Every style but the Trickster has such a move. */
    static boolean asksForTheStance(FightingStyle style, ChaseRules.Held held) {
        return held == ChaseRules.Held.SNEAK && style != FightingStyle.FOLDING;
    }

    /**
     * Whoever has hyper armor and is struck: his chest is knocked back a little and swings in again, while his feet and the blow go on.
     *
     * @param since seconds since he was struck
     * @return degrees he leans on; below 0 back
     */
    static float shouldersGive(float since) {
        if (!(since > 0.0F) || since >= SHOULDERS_GIVE) {
            return 0.0F;
        }
        float left = 1.0F - since / SHOULDERS_GIVE;
        return -SHOULDERS_GIVE_DEGREES * left * left * (float) Math.sin(3.0 * Math.PI * since / SHOULDERS_GIVE);
    }

    /** The push with both hands, as cosines: up to 60 degrees to each side it is in front of him, and a little behind his shoulders it is still beside him. */
    private static final double PUSHED_IN_FRONT = 0.5;
    static final double PUSHED_BESIDE = -0.45;
    /** Beside him it reaches so much of the way it reaches in front. */
    private static final double PUSHED_SHARE_BESIDE = 0.8;

    /**
     * Does the push move somebody there? All in blocks, seen from the player's middle.
     *
     * @param ahead negative behind him
     * @param aside to either side
     * @param half  half the width of that body
     * @param reach in front of him, to the edge of a body
     */
    static boolean isPushed(double ahead, double aside, double half, double reach) {
        double away = Math.hypot(ahead, aside);
        double cosine = away < 1.0E-4 ? 1.0 : ahead / away;
        return cosine >= PUSHED_BESIDE && away - half <= (cosine >= PUSHED_IN_FRONT ? reach : reach * PUSHED_SHARE_BESIDE);
    }

    /**
     * A slow move begun in the middle of a series breaks the series. So this one comes from neutral only: he stands or
     * walks, and no series is running that could still go on ({@link Chasing#isInASeries}). Until then the key gives nothing.
     */
    public static boolean onlyFromNeutral(SpecialMove move) {
        return SpecialCard.of(move).onlyNeutral();
    }

    /**
     * Does the player's own client pass a press on to the server? In a series always. That the hit has landed, and so has opened a special,
     * the client hears from the server, one or more ticks after the blow; its own clip may be ready for the special before that. A style whose
     * key gives nothing else in a series (Brawler) lost such a press, and also one that was waiting (the author: "Brawler has no special
     * in the middle of the combo"). The clip on the server is never behind that of the client, so there the answer is known.
     *
     * @param knowsAMove the client knows of a move that the key gives now, with whichever movement key
     * @param inASeries  a series is running that can still go on
     */
    public static boolean isWorthAsking(boolean knowsAMove, boolean inASeries) {
        return knowsAMove || inASeries;
    }

    /**
     * Is a press of the special key gone, in place of being kept and tried again by Epic Fight?
     *
     * @param onTheClient it is the player's own client that asks. It may not know yet that the hit has landed, so there a press is never gone for that reason
     * @param waits       the move has to wait for its cooldown. Kept, the press would take the place of the click for the next hit
     * @param forNothing  a skill may start and the key gives none inside a running series. Kept, the move he did not get in the series could still come right after it
     */
    public static boolean isGone(boolean onTheClient, boolean waits, boolean forNothing) {
        return waits || forNothing && !onTheClient;
    }

    /**
     * Does a press of the special key tell him that the special is not ready? Only when its cooldown is what keeps it from beginning, so that
     * the sound means one thing: not in the middle of a special of his own, not while something else holds him, and not more often than
     * the pause, or a key that is hammered would rattle.
     *
     * @param waits      the special this key asks for waits for its cooldown, or will have to when the hit he is in has landed
     * @param inASpecial a special of his own still runs and lets nothing follow yet: the key gives nothing because he is busy
     * @param free       he could begin a move now: he is free, or in a blow of his own
     * @param ticksSince ticks since it was last heard; anything below 0 means never, or by a player object from before
     * @param pauseTicks the shortest time between two of them
     */
    public static boolean tellsItIsNotReady(boolean waits, boolean inASpecial, boolean free, long ticksSince, long pauseTicks) {
        return waits && !inASpecial && free && (ticksSince < 0 || ticksSince >= pauseTicks);
    }

    /**
     * Every ordinary special of a style, each once: what the key gives standing, out of a run and in the air, with any
     * movement key, then what it gives after a hit ({@link FollowUps}). A move that is put aside is not among them, nor is Base's
     * stance: its blows are those of Return Blow ({@link SpecialMove#strikesAs}). A leap
     * of the Trickster's chase that only follows another leap is not listed either.
     * The style ladder asks: Rhythm wants kills with each of these ({@code combat/fist/SpecialKills}).
     */
    public static List<SpecialMove> all(FightingStyle style) {
        Set<SpecialMove> moves = new LinkedHashSet<>();
        for (Situation situation : List.of(Situation.STANDING, Situation.RUNNING, Situation.AIR, Situation.LONG_FALL)) {
            for (ChaseRules.Held held : ChaseRules.Held.values()) {
                pick(style, situation, held).ifPresent(moves::add);
            }
        }
        FollowUps.TABLE.stream().filter(row -> row.style() == style).forEach(row -> moves.add(row.move()));
        moves.removeIf(move -> move.strikesAs() != move);
        return List.copyOf(moves);
    }

    /**
     * The move whose icon the slot shows: the one the key gives now. While it gives none (in water,
     * in the air for most styles) it is the one from standing, which the slot then draws gray, so
     * that a player still sees whose style he has. Base at its first step has none from standing: it is the one out of a run.
     *
     * @param now the move the key gives now, the Trickster's leap after a hit included
     */
    public static Optional<SpecialMove> shown(FightingStyle style, StyleStep step, Optional<SpecialMove> now) {
        return now.isPresent() ? now : pick(style, Situation.STANDING).filter(move -> isOpen(style, step, move)).or(() -> pick(style, Situation.RUNNING));
    }

    /** True for a style that has specials at all. */
    public static boolean hasSpecials(FightingStyle style) {
        return pick(style, Situation.STANDING).isPresent();
    }

    /** What the game takes off the speed of whoever falls, in blocks per tick, each tick. */
    private static final double GRAVITY = 0.08;

    /** Two amounts of Focus this close count as equal: two thirds of a full one minus one third leave a hair less than a third. */
    private static final float ROUNDING = 0.0005F;

    /**
     * Does a special that begins now carry energy? The author's rule: every special with cursed energy
     * belongs to one step of the style ladder, Mastery, without exception. Before it the energy key strengthens
     * ordinary blows only. The game asks through {@link SpecialCharge}.
     *
     * @param keyOn  the energy key is held or a press waits
     * @param from   the step from which specials may carry energy, from the config
     * @param focus  the Focus now, 0 to 1
     * @param needed what this special needs in it
     */
    public static boolean carriesEnergy(boolean keyOn, StyleStep step, StyleStep from, float focus, float needed) {
        return keyOn && step.isAtLeast(from) && holds(focus, needed);
    }

    /** Is there enough in the Focus? An empty one is never enough. */
    public static boolean holds(float focus, float needed) {
        return focus > 0.0F && focus + ROUNDING >= needed;
    }

    /**
     * How fast a clip plays in which he waits: its still part, from {@code from} to {@code until}, lasts {@code wanted} seconds,
     * the way into it and out of it is as drawn.
     */
    public static float speedOfTheWait(float clipSeconds, float from, float until, float wanted) {
        return clipSeconds >= from && clipSeconds < until && wanted > 0.0F ? (until - from) / wanted : 1.0F;
    }

    /** Degrees from straight ahead, towards the side he strikes to: where the sweep has come when its window opens and when it closes. */
    private static final double SWEEP_BEGINS = 60.0;
    private static final double SWEEP_ENDS = 130.0;
    /** So far on the other side he still stands in it: the big step to the side leaves an enemy who was right in front of him there. */
    private static final double SWEEP_BEFORE = -50.0;

    /**
     * Has the arm that sweeps round to one side passed this place?
     *
     * @param ahead blocks in front of him, negative behind him
     * @param aside blocks to the side he strikes to, negative on the other
     * @param share how much of the hit window is over, 0 to 1
     */
    public static boolean hasSweptOver(double ahead, double aside, double share) {
        double angle = Math.toDegrees(Math.atan2(aside, ahead));
        return angle >= SWEEP_BEFORE && angle <= SWEEP_BEGINS + (SWEEP_ENDS - SWEEP_BEGINS) * Math.min(1.0, Math.max(0.0, share));
    }

    /** How far a wave has come after so many of its ticks: it is at its edge in the last one. */
    public static double frontOfWave(double reach, int ticks, int lasts) {
        return reach * Math.min(1.0, (ticks + 1.0) / Math.max(1, lasts));
    }

    /**
     * The part of a wave's energy that one more enemy gets, besides the one who stood under the blow.
     *
     * @param others how many of them are in its reach as it leaves
     * @param each   the part one of them gets at most; all of them together never get more than one whole
     */
    public static float shareOfOthers(int others, float each) {
        return others <= 0 ? 0.0F : Math.min(each, 1.0F / others);
    }

    /** @param fallen blocks he has fallen already */
    public static Situation situation(boolean canAct, boolean floorNear, int sprintTicks, float fallen) {
        if (!canAct) {
            return Situation.NONE;
        }
        if (!floorNear) {
            return fallen >= AirDropRules.LONG_FALL ? Situation.LONG_FALL : Situation.AIR;
        }
        return sprintTicks >= SPRINT_TICKS ? Situation.RUNNING : Situation.STANDING;
    }

    /**
     * May a special follow the clip the player is in? (Not asked for a leap of the Trickster's chase: there
     * a hit that has landed is enough, at every step.) Out of the pause after an ordinary hit it follows
     * at every step: the caller does not count that as an action any more.
     * What is left for Rhythm: from there on a special also breaks into a dodge, into the recoil of a
     * block, and into the end of a hit before its pause, as soon as Epic Fight lets a skill in. Before
     * Rhythm those have to be played out.
     * <p>
     * All of that with the guard let go. As long as it is up, and for a moment after a parry, the key belongs to the defence: the Zone,
     * or the counter of the style ({@code combat/defense/StyleDefense.takesTheSpecialKey}).
     *
     * @param inAction   the player's clip is a hit before its pause, a dodge, the recoil of a block or another action that still plays
     */
    public static boolean mayFollow(StyleStep step, boolean inAction) {
        return !inAction || step.isAtLeast(StyleStep.RHYTHM);
    }

    /**
     * The damage of the elbow drop, as a multiplier of a punch.
     *
     * @param base     the damage of a drop out of a hop
     * @param fallen   blocks he counts as fallen ({@link AirDropRules#countsAsFallen})
     * @param perBlock what each block adds
     * @param most     the damage never gets above this
     */
    public static float elbowDamage(float base, float fallen, float perBlock, float most) {
        float grown = base + Math.max(0.0F, fallen) * Math.max(0.0F, perBlock);
        return Math.max(base, Math.min(grown, most));
    }

    /** The other way round: how many blocks further up this speed carries him, in blocks per tick. */
    public static double stillRises(double speed) {
        return speed * speed / (2.0 * GRAVITY);
    }

    /**
     * How fast someone falls who has fallen this far, in blocks per tick. Without the air's drag,
     * which only matters on a long fall.
     */
    public static float fallSpeed(float fallenBlocks) {
        return (float) Math.sqrt(2.0 * GRAVITY * Math.max(0.0F, fallenBlocks));
    }

    /**
     * How far someone falls in this time who has fallen so far already, in blocks. As {@link #fallSpeed} without the air's drag.
     *
     * @param ticks may be a part of one
     */
    public static float fallsIn(float fallenBlocks, float ticks) {
        return fallSpeed(fallenBlocks) * ticks + 0.04F * ticks * ticks;
    }

    /** What the blows before the last one of a special leave their target at least ({@link SpecialHit#leavesHimAlive}). */
    static final float HALF_A_HEART = 1.0F;

    /**
     * What such a blow still takes from somebody at half a heart: nothing one can see. It is not 0, because a blow that takes nothing
     * counts as stopped everywhere, here and in Epic Fight: no stagger, no hit-stop, and the special would have missed.
     */
    private static final float NEXT_TO_NOTHING = 0.0001F;

    /**
     * The damage of a blow that must not kill.
     *
     * @param left the target's health, with absorption
     */
    public static float leavingHimAlive(float damage, float left) {
        return Math.min(damage, Math.max(left - HALF_A_HEART, Math.min(NEXT_TO_NOTHING, left / 2.0F)));
    }

    /** Health that is left when a move costs its own player some of it: it never takes the last half heart, and never gives any back. */
    public static float healthAfterAMiss(float health, float hurts) {
        return Math.min(health, Math.max(1.0F, health - Math.max(0.0F, hurts)));
    }

    /**
     * How much of the way to the hit is really walked, 0 to 1, so that a move made for a far enemy
     * stops in front of a near one.
     *
     * @param distance blocks from where the move began to the enemy, straight ahead
     * @param way      blocks the clip travels up to its hit
     * @param standOff blocks between the player and the enemy's middle when the limb reaches him
     */
    public static float shareOfTheWay(float distance, float way, float standOff) {
        if (!(way > 0.0F)) {
            return 1.0F;
        }
        return Math.max(0.0F, Math.min(1.0F, (distance - standOff) / way));
    }

    /**
     * Blocks somebody still goes who staggers over the floor after a push and is not braked by it: in every tick he keeps
     * 0.91 of his speed, a vanilla number.
     *
     * @param step  blocks he went in the last tick
     * @param ticks how many ticks from now
     */
    public static double staggersOn(double step, int ticks) {
        return step * AIR_KEEPS * (1.0 - Math.pow(AIR_KEEPS, ticks)) / (1.0 - AIR_KEEPS);
    }

    private static final double AIR_KEEPS = 0.91;

    /**
     * Where he is in a series of blows that goes after an enemy: before its first blow he makes up what is missing, and what is
     * left of his way after it ends in front of the enemy.
     *
     * @param drawn    blocks he has gone at this moment of the clip, as drawn
     * @param first    the same when the first blow arrives
     * @param last     the same when he stands
     * @param further  blocks he goes further up to the first blow
     * @param made     how much of that he has gone by now, 0 to 1
     * @param distance blocks from where the move began to the enemy
     * @param standOff blocks between the two at the end
     */
    public static float wayOfASeries(float drawn, float first, float last, float further, float made, float distance, float standOff) {
        if (drawn <= first || !(last > first)) {
            return drawn + further * made;
        }
        float left = Math.max(0.0F, Math.min(last - first, distance - standOff - first - further));
        return first + further + (drawn - first) * left / (last - first);
    }

    /**
     * Blocks he has to travel further than the clip does, so that the limb reaches an enemy who has
     * been pushed away: 0 for a near one and when nobody is there ({@code distance} infinite), never
     * more than {@code most}.
     */
    public static float extraWay(float distance, float way, float standOff, float most) {
        float missing = distance - standOff - way;
        return missing > 0.0F && !Float.isInfinite(missing) ? Math.min(missing, Math.max(0.0F, most)) : 0.0F;
    }
}
