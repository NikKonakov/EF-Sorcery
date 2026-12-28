package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * The blows that can be a Black Flash. Only some moves deliver it: with any attack the quickest poke would be the one best
 * choice, and with one dedicated move everybody would know what comes. Each style has one for each situation, and the harder
 * the situation, the longer the Zone it opens ({@link ZoneModel#openTicks}). That difference is what keeps the quick move
 * from being the best one.
 * <p>
 * Every one of them but {@link #ZONE_ROLLER} is a single blow into one body. Other blows for a crowd and ways out are not among them. Of a move with several
 * blows the last one is named here.
 * <p>
 * Each has a type as well, by what the move is for in a fight, and the Black Flash keeps to it ({@link FlashStrike}): a
 * Black Flash must not undo what its special is there to do. One that keeps the enemy near does not throw him away.
 * <p>
 * Plain Java without a Minecraft import.
 */
public enum FlashMove {
    /** Base: block, two jabs, then this straight. Series and defence in one, so the even style has two moves and not three everywhere outside the Zone. */
    RETURN_BLOW(SpecialHit.RETURN_STRAIGHT, Situation.DEFENCE, Type.EXTENDER),
    /** Base, out of a run. */
    FLYING_KICK(SpecialHit.FLYING_KICK, Situation.SIGNATURE, Type.STARTER),
    /**
     * Base, out of a run, only in the Zone (the author, Dec 28): he runs behind his forearms, which stop what comes from the front, and this fist throws the one he
     * comes to. His only one that ends a fight.
     */
    ZONE_BREACH(SpecialHit.ZONE_BREACH, Situation.SIGNATURE, Type.ENDER),
    /** Brawler, after a hit of his series with a side key. Its own push is the smallest, so the enemy lands nearest. */
    LIVER_BLOW(SpecialHit.LIVER_BLOW, Situation.SERIES, Type.EXTENDER),
    /** Brawler: he waits for a blow, slips it, and the last punch of the barrage is the one. */
    COUNTER_BARRAGE(SpecialHit.COUNTER_LAST, Situation.DEFENCE, Type.STARTER),
    /**
     * Brawler, the same stance with Focus against a shot: he comes out behind whoever shot, that one turns round, and a left hook meets his face (the
     * author, Dec 27). It throws, unlike the barrage. Its picture is another one than without the Black Flash, so it is known before the blow.
     */
    COUNTER_SHOT(SpecialHit.COUNTER_SHOT, Situation.DEFENCE, Type.ENDER),
    /** Brawler: two seconds of wind-up, all his weight in one fist. */
    FINAL_BLOW(SpecialHit.FINAL_BLOW, Situation.SIGNATURE, Type.ENDER),
    /**
     * Brawler, out of a run, only in the Zone (the author, Dec 27): a stance, a burst, a long glide and this fist. It closes the gap that the one before has
     * opened, so it keeps the enemy near. Everywhere else the key gives the slide, which is none.
     */
    ZONE_GLIDE(SpecialHit.ZONE_GLIDE, Situation.SIGNATURE, Type.EXTENDER),
    /** Powerhouse, the end of his slow series. */
    HAMMER(SpecialHit.HAMMER, Situation.SERIES, Type.ENDER),
    /** Powerhouse: he takes one blow without moving and answers. */
    BRACE_ANSWER(SpecialHit.BRACE_ANSWER, Situation.DEFENCE, Type.STARTER),
    /** Powerhouse, out of a run: both soles into one body. */
    DROPKICK(SpecialHit.DROPKICK, Situation.SIGNATURE, Type.STARTER),
    /**
     * Powerhouse, out of a run, only in the Zone (the author, Dec 28): he pushes everybody he meets ahead of him, and both fists throw the heap apart. The only one
     * whose blow meets a crowd; the Black Flash goes into the nearest of them.
     */
    ZONE_ROLLER(SpecialHit.ZONE_ROLLER, Situation.SIGNATURE, Type.ENDER),
    /** Trickster, the end of his series. */
    HEADBUTT(SpecialHit.CHASE_HEADBUTT, Situation.SERIES, Type.ENDER),
    /** Trickster, after a side dodge or a hit with a side key: round the enemy and into his back. */
    KICK_FROM_BEHIND(SpecialHit.CHASE_ROUND, Situation.DEFENCE, Type.EXTENDER),
    /** Trickster: Push Off, then the long rush back at the enemy, for a second share of his Focus. The farthest flight and the longest recovery of all. */
    LONG_RUSH(SpecialHit.CHASE_RUSH, Situation.SIGNATURE, Type.ENDER),
    /**
     * Trickster, out of a run, only in the Zone (the author, Dec 28): a long stance, then he is gone and there again in front of the one enemy he has picked. Without
     * all that the key gives the leap, which is none.
     */
    ZONE_SHADOW(SpecialHit.ZONE_SHADOW, Situation.SIGNATURE, Type.ENDER);

    /** Where a delivering move comes from. It decides how long the Zone is. */
    public enum Situation {
        /** Out of his own series: the easiest to reach, the short Zone. */
        SERIES,
        /**
         * Out of his defence, the middle Zone. Counter Barrage and Brace and Answer wait for the enemy's blow. Return Blow raises its
         * own short guard and Kick from Behind follows a dodge or a hit of his own, so those two need no blow of the enemy.
         */
        DEFENCE,
        /** His signature blow, from standing or out of a run: the hardest to land, the long Zone. */
        SIGNATURE
    }

    /** What a delivering move is for in a fight. It decides what the Black Flash does to the enemy. */
    public enum Type {
        /** Opens a fight: out of a run, or out of a stance that waits for the enemy's blow. */
        STARTER,
        /** Comes in the middle of his series and lets it go on. */
        EXTENDER,
        /** Ends a series, or is the one big blow: after it the enemy is gone. */
        ENDER
    }

    private final SpecialHit blow;
    private final Situation situation;
    private final Type type;

    FlashMove(SpecialHit blow, Situation situation, Type type) {
        this.blow = blow;
        this.situation = situation;
        this.type = type;
    }

    /** The blow that is the Black Flash. */
    public SpecialHit blow() {
        return blow;
    }

    public Situation situation() {
        return situation;
    }

    public Type type() {
        return type;
    }

    /** Whose move it is. */
    public FightingStyle style() {
        return blow.style();
    }

    /** True for the one move whose Black Flash throws farthest and holds longest. */
    public boolean isLongRush() {
        return this == LONG_RUSH;
    }

    /** The delivering move this blow belongs to, empty for every other blow. */
    public static Optional<FlashMove> of(SpecialHit blow) {
        return Arrays.stream(values()).filter(move -> move.blow == blow).findFirst();
    }

    /**
     * The specials whose rest is over the moment his gauge locks. Some delivering moves rest longer after use than a full gauge
     * is locked; without this, whoever filled the gauge with one of them could not deliver with it, and nothing on the screen
     * would tell him why. The price: for these moves the rest means less, once for every gauge he fills.
     *
     * @param frees the setting {@code blackFlash.gauge.lockFreesDeliveringMoves}
     */
    public static List<SpecialMove> readyAtLock(FightingStyle his, boolean frees) {
        if (!frees) {
            return List.of();
        }
        List<SpecialHit> delivering = of(his).stream().map(FlashMove::blow).toList();
        return SpecialCooldown.MOVES.stream().filter(move -> move.hits().stream().anyMatch(delivering::contains)).toList();
    }

    /** Can this special of his be a Black Flash? */
    public static boolean canDeliver(SpecialMove special, FightingStyle his) {
        return special.hits().stream().anyMatch(hit -> of(hit).filter(move -> move.style() == his).isPresent());
    }

    /** For the book and the screen: can it be one, or what it goes over into? Push Off gives the long rush, which has no key of its own. */
    public static boolean leadsToOne(SpecialMove special, FightingStyle his) {
        return canDeliver(special, his) || special == SpecialMove.CHASE_OFF && LONG_RUSH.style() == his;
    }

    /** The delivering moves of a style, the easiest situation first. */
    public static List<FlashMove> of(FightingStyle style) {
        return Arrays.stream(values()).filter(move -> move.style() == style)
            .sorted((one, other) -> one.situation.compareTo(other.situation)).toList();
    }
}
