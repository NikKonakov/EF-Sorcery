package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.special.ChaseRules.Opening;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * What the special key gives after an ordinary hit that landed, for every fighting style: one table with the style, the hit,
 * the movement key held with the press, and the move. A new follow-up is one row here; the server, the player's client
 * and the icon in the slot all ask this table ({@link FollowUpChoice}).
 * <p>
 * With a key that has no row the row of {@link Held#NONE} counts. Without that one too the key gives what it gives without a
 * hit ({@link SpecialRules#pick}), so a style changes only what it names. How many leaps Mahito's chase has, and what
 * follows one of them, is not decided here ({@link ChaseRules}, {@link ChaseState}).
 * <p>
 * Plain Java without a Minecraft import.
 */
public final class FollowUps {
    private FollowUps() {}

    /**
     * @param style whose hit it was
     * @param hit   which ordinary hit landed: one before the last of the series, the last one, the one out of a run, the one in the air
     * @param held  the movement key held at the press; left and right are two rows
     * @param move  what the special key gives then
     */
    public record Row(FightingStyle style, Opening hit, Held held, SpecialMove move) {}

    /** One row for a style, a hit and a key, never two: {@code FollowUpsTest}. A move that is put aside keeps its row here and counts for nothing. */
    static final List<Row> TABLE = Stream.of(
        // Base answers behind his forearms. The last hit has kicked the enemy away, and the first step goes after him.
        new Row(FightingStyle.DIVERGENT, Opening.COMBO, Held.NONE, SpecialMove.RETURN_BLOW),
        new Row(FightingStyle.DIVERGENT, Opening.LAST, Held.NONE, SpecialMove.RETURN_BLOW),
        // Rolls to that side and kicks backwards. Not after the last hit: whoever that one has kicked away is out of reach.
        new Row(FightingStyle.DIVERGENT, Opening.COMBO, Held.LEFT, SpecialMove.BACK_KICK),
        new Row(FightingStyle.DIVERGENT, Opening.COMBO, Held.RIGHT, SpecialMove.BACK_KICK),
        // Both hands from above, on whom the last hit has driven back.
        new Row(FightingStyle.BRACED, Opening.LAST, Held.NONE, SpecialMove.HAMMER),
        // Between two hits of the series: the shoulder, which sends one enemy away, the arm for everybody at one side, and
        // the stand against whoever is about to strike back.
        new Row(FightingStyle.BRACED, Opening.COMBO, Held.NONE, SpecialMove.SHOULDER_SHOVE),
        // The one in front of him stays within reach, and the series goes on (extendsTheSeries).
        new Row(FightingStyle.BRACED, Opening.COMBO, Held.LEFT, SpecialMove.SIDE_SWEEP),
        new Row(FightingStyle.BRACED, Opening.COMBO, Held.RIGHT, SpecialMove.SIDE_SWEEP),
        new Row(FightingStyle.BRACED, Opening.COMBO, Held.BACK, SpecialMove.BRACE_ANSWER),
        // Itadori waits for the enemy's blow, and after the last hit he leaps up with his fist. Final Blow is for neutral only
        // (SpecialRules.onlyFromNeutral), so inside the series it has no row.
        new Row(FightingStyle.STEP_IN, Opening.COMBO, Held.BACK, SpecialMove.COUNTER_BARRAGE),
        new Row(FightingStyle.STEP_IN, Opening.LAST, Held.NONE, SpecialMove.RISING_UPPERCUT),
        // The chase: after the enemy, round him, off him, low round himself.
        new Row(FightingStyle.FOLDING, Opening.COMBO, Held.NONE, SpecialMove.CHASE_FORWARD),
        new Row(FightingStyle.FOLDING, Opening.COMBO, Held.LEFT, SpecialMove.CHASE_ROUND),
        new Row(FightingStyle.FOLDING, Opening.COMBO, Held.RIGHT, SpecialMove.CHASE_ROUND),
        new Row(FightingStyle.FOLDING, Opening.COMBO, Held.BACK, SpecialMove.CHASE_OFF),
        new Row(FightingStyle.FOLDING, Opening.COMBO, Held.SNEAK, SpecialMove.CHASE_LOW),
        // The blow that ends the series; the keys keep their leaps.
        new Row(FightingStyle.FOLDING, Opening.LAST, Held.NONE, SpecialMove.CHASE_HEADBUTT),
        new Row(FightingStyle.FOLDING, Opening.LAST, Held.LEFT, SpecialMove.CHASE_ROUND),
        new Row(FightingStyle.FOLDING, Opening.LAST, Held.RIGHT, SpecialMove.CHASE_ROUND),
        new Row(FightingStyle.FOLDING, Opening.LAST, Held.BACK, SpecialMove.CHASE_OFF),
        new Row(FightingStyle.FOLDING, Opening.LAST, Held.SNEAK, SpecialMove.CHASE_LOW),
        // Whoever hides behind his shield is kicked in the back (the author, Dec 25). Nothing else follows a hit that was stopped.
        new Row(FightingStyle.FOLDING, Opening.BLOCKED, Held.LEFT, SpecialMove.CHASE_ROUND),
        new Row(FightingStyle.FOLDING, Opening.BLOCKED, Held.RIGHT, SpecialMove.CHASE_ROUND),
        // Out of a run and out of the air it is the same storm of kicks (the author, Dec 25).
        new Row(FightingStyle.FOLDING, Opening.SPRINT, Held.NONE, SpecialMove.CHASE_STORM),
        new Row(FightingStyle.FOLDING, Opening.AIR, Held.NONE, SpecialMove.CHASE_STORM),
        // Itadori slips to that side and kicks. After a hit before the last the enemy only staggers, and the series goes on
        // (extendsTheSeries); after the last one he is kicked over, as out of standing. Without a key he takes the freer side
        // (the author, Dec 26: SpecialPaths.wheelsToTheLeft).
        new Row(FightingStyle.STEP_IN, Opening.COMBO, Held.NONE, SpecialMove.CARTWHEEL_KICK),
        new Row(FightingStyle.STEP_IN, Opening.COMBO, Held.LEFT, SpecialMove.CARTWHEEL_KICK),
        new Row(FightingStyle.STEP_IN, Opening.COMBO, Held.RIGHT, SpecialMove.CARTWHEEL_KICK),
        new Row(FightingStyle.STEP_IN, Opening.LAST, Held.LEFT, SpecialMove.CARTWHEEL_KICK),
        new Row(FightingStyle.STEP_IN, Opening.LAST, Held.RIGHT, SpecialMove.CARTWHEEL_KICK)).filter(row -> !PutAside.is(row.move())).toList();

    /** The row for exactly this key. Empty when the style has none for it. */
    public static Optional<SpecialMove> of(FightingStyle style, Opening hit, Held held) {
        return TABLE.stream().filter(row -> row.style() == style && row.hit() == hit && row.held() == held).map(Row::move).findFirst();
    }

    /** Is this move among what the special key gives this style after any of its hits, with any key? */
    public static boolean gives(FightingStyle style, SpecialMove move) {
        return TABLE.stream().anyMatch(row -> row.style() == style && row.move() == move);
    }

    /**
     * Does this move, after this hit, go on with the series in place of ending it? Then the enemy staggers beside the player and is
     * not thrown, and the next ordinary hit is the one that would have come without the move. After the last hit there is nothing
     * left to go on with. How often: the cooldown of the move ({@link SpecialCooldown}).
     */
    static boolean extendsTheSeries(SpecialMove move, Opening hit) {
        return (move == SpecialMove.CARTWHEEL_KICK || move == SpecialMove.SIDE_SWEEP) && hit == Opening.COMBO;
    }

    /** Does the special key give anything new to this style after this hit, with whichever key? */
    public static boolean any(FightingStyle style, Opening hit) {
        return TABLE.stream().anyMatch(row -> row.style() == style && row.hit() == hit);
    }
}
