package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Held;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules.Opening;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.List;
import java.util.Optional;

/**
 * What the special key gives after an ordinary hit that landed, for every fighting style: one table with the style, the hit,
 * the movement key held with the press, and the move. It is made from the cards ({@link SpecialCard#keys}), so a new follow-up is a key on a card; the
 * server, the player's client and the icon in the slot all ask this table ({@link FollowUpChoice}).
 * <p>
 * With a key that has no row the row of {@link Held#NONE} counts. Without that one too the key gives what it gives without a
 * hit ({@link SpecialRules#pick}), so a style changes only what it names. How many leaps the Trickster's chase has, and what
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

    /** One row for a style, a hit and a key, never two: {@code FollowUpsTest}. A move that is put aside keeps its keys on its card and has no row. */
    static final List<Row> TABLE = SpecialCard.all().stream().filter(card -> !PutAside.is(card.move()))
        .flatMap(card -> card.keys().stream().map(key -> new Row(card.style(), key.hit(), key.held(), card.move()))).toList();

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
     * not thrown, and the series goes on with the hit that its card names ({@link SpecialCard.Extender}). After the last hit there is nothing
     * left to go on with. How often: the cooldown of the move ({@link SpecialCooldown}).
     */
    public static boolean extendsTheSeries(SpecialMove move, Opening hit) {
        return SpecialCard.of(move).extendsAfter(hit, false);
    }

    /** Does the special key give anything new to this style after this hit, with whichever key? */
    public static boolean any(FightingStyle style, Opening hit) {
        return TABLE.stream().anyMatch(row -> row.style() == style && row.hit() == hit);
    }
}
