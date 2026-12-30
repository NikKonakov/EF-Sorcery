package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;

/**
 * Every damage number of the mod, once. The author: "all damage can be set in the config", for each
 * balance profile on its own and in the menu.
 * <p>
 * Each key here becomes one config value in every {@link BalanceProfile}: {@code profile.<profile>.damage.common.<name>}
 * for what all fighting styles share, and {@code profile.<profile>.damage.<style>.<name>} for the rest. Code asks
 * {@code SorceryConfig.BALANCE.damage(key)}, which reads the profile in use at that moment, so a change counts from the next hit.
 * <p>
 * How the numbers work together, before armor:
 * <pre>
 * plain punch   = (1 + fistDamageBonus) x fistDamageMultiplier x the step's share        3.75 damage at the last step; the 1 is what a Human's fist deals
 * a blow        = plain punch x everyBlow of the style x the blow's own number
 * second impact = the profile's energy damage x secondImpact of the style
 * </pre>
 * The share of a step and what the energy is worth stand beside "damage" in the same profile ({@link ProfileNumber}).
 * <p>
 * A new special needs no line here: {@link SpecialHit#style} and {@link SpecialHit#defaultDamage} are enough, and a name
 * for its key in {@code en_us.json}. Plain Java without a Minecraft import; {@code DamageKeyTest} proves the start values.
 */
public final class DamageKey {

    private static final List<DamageKey> ALL = new ArrayList<>();

    // ---- what all styles share ----
    public static final DamageKey FIST_BONUS = new DamageKey(null, "fistDamageBonus", 2.0, 0.0, 1000.0,
        "One plain punch of a Sorcerer, first part: this is added to a Human's fist, which deals 1. With the multiplier below: (1 + 2) x 1.25 = 3.75.");
    public static final DamageKey FIST_MULTIPLIER = new DamageKey(null, "fistDamageMultiplier", 1.25, 0.0, 100.0,
        "One plain punch, second part: the sum is multiplied by this. It makes every bare-hand blow and special of all four styles stronger or weaker at once.");
    public static final DamageKey WEAPON_ENERGY = new DamageKey(null, "chargedHitDamage", 6.0, 0.0, 1000.0,
        "What a full Focus adds to a hit with a weapon, before the weapon's share below: 6 x 0.6 = 3.6. A bare hand gets its energy in the second impact instead.");
    public static final DamageKey WEAPON_SHARE = new DamageKey(null, "efficiency", 0.6, 0.0, 1.0,
        "The share of the number above a weapon really adds. 1.0 = all of it.");
    public static final DamageKey RUBBLE_BLOCK = new DamageKey(null, "rubbleBlock", 11.0, 0.0, 1000.0,
        "The Rubble with one block: what the stone deals to each it meets, in points of health before armor (2 = one heart). First value, for the balance stage.");
    public static final DamageKey RUBBLE_CHUNK = new DamageKey(null, "rubbleChunk", 16.5, 0.0, 1000.0,
        "The same for its strengthened form, the big chunk.");
    public static final DamageKey OUTBURST_ENERGY = new DamageKey(null, "outburstEnergy", 3.0, 0.0, 1000.0,
        "The Outburst: what the cursed energy in the sweep deals on top of the blow of the Zone, to each it meets. First value, for the balance stage.");

    // ---- by style ----
    private static final Map<FightingStyle, DamageKey> EVERY_BLOW = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, DamageKey> SECOND_IMPACT = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, Map<OrdinaryHit, DamageKey>> ORDINARY = new EnumMap<>(FightingStyle.class);
    private static final Map<SpecialHit, DamageKey> SPECIAL = new EnumMap<>(SpecialHit.class);
    /** The splash of the Powerhouse's last ground hit, for whom the fist itself did not meet. */
    public static final DamageKey LAST_HIT_SPLASH;
    /** The Powerhouse's ram that meets somebody only when he has nearly lost his balance. */
    public static final DamageKey RAM_LATE;
    public static final DamageKey ELBOW_PER_BLOCK;
    public static final DamageKey ELBOW_MOST;
    public static final DamageKey WAVE_OTHERS_SHARE;
    /** The second heel of Base's Axe Kick with Focus, for whom the first one did not meet. */
    public static final DamageKey HEEL_OTHERS_SHARE;
    /** The burst out of the back of whom the Brawler's Final Blow with Focus has met, for those behind him. */
    public static final DamageKey BURST_OTHERS_SHARE;
    /** The Trickster's Kick Storm with Focus, for everybody beside the one it is meant for. */
    public static final DamageKey STORM_OTHERS_SHARE;

    static {
        for (FightingStyle style : FightingStyle.values()) {
            // Not down to 0: FightingStyleRules reads a multiplier of 0 as "broken" and takes 1.
            EVERY_BLOW.put(style, new DamageKey(style, "everyBlow", everyBlowOf(style), 0.1, 10.0,
                "All bare-hand blows of this style at once, specials included. 1.0 = one plain punch is worth 3.75, 0.9 = a tenth less."));
            Map<OrdinaryHit, DamageKey> hits = new EnumMap<>(OrdinaryHit.class);
            for (OrdinaryHit hit : OrdinaryHit.values()) {
                hits.put(hit, new DamageKey(style, hit.key(), startOf(style, hit), 0.0, 100.0, wordsOf(hit)));
            }
            ORDINARY.put(style, hits);
            for (SpecialHit hit : SpecialHit.values()) {
                if (hit.style() == style && !PutAside.is(hit)) {
                    SPECIAL.put(hit, new DamageKey(style, hit.key(), hit.defaultDamage(), 0.0, 100.0, "Special move."));
                }
            }
            SECOND_IMPACT.put(style, new DamageKey(style, "secondImpact", style == FightingStyle.FOLDING ? 1.25 : 1.0, 0.1, 10.0,
                "The second impact of this style: a multiplier on the energy damage of the profile. 1.0 = unchanged."));
        }
        LAST_HIT_SPLASH = new DamageKey(FightingStyle.BRACED, "lastHitSplash", 0.4, 0.0, 10.0,
            "The small splash of hit 4, for enemies the fist itself did not meet.");
        RAM_LATE = new DamageKey(FightingStyle.BRACED, "sprintHitLate", 0.55, 0.0, 100.0,
            "The ordinary hit out of a sprint that meets the enemy late, while he drags himself on.");
        ELBOW_PER_BLOCK = new DamageKey(FightingStyle.BRACED, "elbowDamagePerBlock", 0.25, 0.0, 100.0,
            "What each block of the fall adds to the elbow drop, in plain punches.");
        ELBOW_MOST = new DamageKey(FightingStyle.BRACED, "elbowMostDamage", 4.0, 0.0, 100.0,
            "The elbow drop never gets stronger than this, however far the fall was. In plain punches.");
        WAVE_OTHERS_SHARE = new DamageKey(FightingStyle.BRACED, "othersShare", 0.5, 0.0, 1.0,
            "The Powerhouse's specials with Focus that meet many: the part of the energy damage each enemy gets for whom the blow was not meant first.",
            "All of them together get one whole at most.");
        HEEL_OTHERS_SHARE = new DamageKey(FightingStyle.DIVERGENT, "heelOthersShare", 0.5, 0.0, 1.0,
            "The Axe Kick with Focus: the part of the energy damage of the second heel each enemy gets who did not stand under the first one.",
            "All of them together get one whole at most. With nobody left there the nearest one gets the whole, and the others this part.");
        BURST_OTHERS_SHARE = new DamageKey(FightingStyle.STEP_IN, "burstOthersShare", 0.5, 0.0, 1.0,
            "The Final Blow with Focus: the part of the energy damage of the burst each enemy gets who stands behind the one the fist has met.",
            "All of them together get one whole at most. When that one is gone by then the nearest one gets the whole, and the others this part.");
        STORM_OTHERS_SHARE = new DamageKey(FightingStyle.FOLDING, "stormOthersShare", 0.25, 0.0, 1.0,
            "The Kick Storm with Focus: the part of each kick, of the heel and of the energy damage that everybody else in front of him gets.",
            "Of the energy all of them together get one whole at most.");
    }

    @Nullable
    private final FightingStyle style;
    private final String name;
    private final double usual;
    private final double least;
    private final double most;
    private final List<String> words;

    private DamageKey(@Nullable FightingStyle style, String name, double usual, double least, double most, String... words) {
        this.style = style;
        this.name = name;
        this.usual = usual;
        this.least = least;
        this.most = most;
        this.words = List.of(words);
        ALL.add(this);
    }

    /** The author's numbers: until Dec 25 {@code style.<name>.fistDamage}. */
    private static double everyBlowOf(FightingStyle style) {
        return switch (style) {
            // In the middle of the other three, with the series below.
            case DIVERGENT -> 0.97;
            case STEP_IN -> 0.9;
            case BRACED -> 1.25;
            case FOLDING -> 0.85;
        };
    }

    /** The start value of an ordinary hit, in plain punches. Only Base has blows of different weight in its series. */
    private static double startOf(FightingStyle style, OrdinaryHit hit) {
        if (style != FightingStyle.DIVERGENT) {
            return hit.defaultDamage();
        }
        return switch (hit) {
            case HIT_1, HIT_2 -> 0.95;
            // The swing hurts up to three.
            case HIT_3 -> 0.8;
            case HIT_4 -> 1.3;
            default -> hit.defaultDamage();
        };
    }

    private static String wordsOf(OrdinaryHit hit) {
        return switch (hit) {
            case HIT_1, HIT_2, HIT_3 -> "A hit of the series.";
            case HIT_4 -> "The last hit of the series.";
            case SPRINT -> "The ordinary hit out of a sprint.";
            case AIR -> "The ordinary hit in the air.";
            case COUNTER -> "The answer to a blow that was parried (special key) or dodged (attack key).";
            case PUNISH -> "The quick blow out of the raised guard, after a blow that was blocked or parried.";
            case ZONE -> "The sweep out of the block, after a blow that was blocked: for each enemy it meets.";
        };
    }

    // =====================================================================
    // Which number is it
    // =====================================================================

    /** The multiplier on everything the bare hands of this style do. */
    public static DamageKey everyBlow(FightingStyle style) {
        return EVERY_BLOW.get(style);
    }

    /** The multiplier on this style's second impact. */
    public static DamageKey secondImpact(FightingStyle style) {
        return SECOND_IMPACT.get(style);
    }

    public static DamageKey of(FightingStyle style, OrdinaryHit hit) {
        return ORDINARY.get(style).get(hit);
    }

    /** Null for a blow of a move that is put aside: nobody can set its number ({@link PutAside}). */
    @Nullable
    public static DamageKey of(SpecialHit hit) {
        return SPECIAL.get(hit);
    }

    /** Every key, in no order that matters. */
    public static List<DamageKey> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** The keys of one section, in the order in which the menu shows them; empty = what all styles share. */
    static List<DamageKey> inSection(Optional<FightingStyle> style) {
        return ALL.stream().filter(key -> key.style == style.orElse(null)).toList();
    }

    // =====================================================================
    // One number
    // =====================================================================

    /** Whose it is; empty = shared by all styles. */
    public Optional<FightingStyle> style() {
        return Optional.ofNullable(style);
    }

    /** The last word of its place in the config. */
    public String name() {
        return name;
    }

    /** Its place inside a profile, for example {@code damage.itadori.hit1}. */
    public String path() {
        return "damage." + sectionOf(style()) + "." + name;
    }

    /** The section of a style, or of what all styles share. */
    static String sectionOf(Optional<FightingStyle> style) {
        return style.map(FightingStyle::id).orElse("common");
    }

    /** The start value of a profile that says nothing else ({@link BalanceProfile#damage}). */
    public double usual() {
        return usual;
    }

    public double least() {
        return least;
    }

    public double most() {
        return most;
    }

    /** True for a blow of the bare hands, whose number counts plain punches. */
    private boolean isBlow() {
        return ORDINARY.values().stream().anyMatch(hits -> hits.containsValue(this)) || SPECIAL.containsValue(this) || this == LAST_HIT_SPLASH || this == RAM_LATE;
    }

    /**
     * What the menu shows when the mouse rests on it. For a blow with an example in real damage, because "1.5 punches"
     * alone tells little.
     */
    String[] comment(BalanceProfile profile) {
        List<String> lines = new ArrayList<>(words);
        if (isBlow()) {
            double punch = (1.0 + profile.damage(FIST_BONUS)) * profile.damage(FIST_MULTIPLIER) * profile.damage(everyBlow(style))
                * profile.number(ProfileNumber.PUNCH_BLACK_FLASH);
            double start = profile.damage(this);
            lines.add("Counted in plain punches: 1.0 = one plain punch of this style, 2.0 = twice as much.");
            lines.add(String.format(Locale.ROOT, "With the start values %s = %.1f damage before armor at the last step, Black Flash; less before it (steps.punch...).", start, punch * start));
        }
        return lines.toArray(String[]::new);
    }

    @Override
    public String toString() {
        return path();
    }
}
