package com.sorcery.epicfightsorcery.core.config;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToDoubleFunction;

/**
 * The balance profiles: sets of numbers that decide how hard cursed energy hits and how fast it
 * comes back. One profile is in use for the whole world ({@code balance.profile}).
 * <p>
 * The author's reason: the mod dealt too much damage, and one set of numbers cannot be
 * both close to the anime and fair. So there are moods to choose from:
 * <ul>
 *   <li><b>Balanced</b>, the default: one cell of the Focus is worth exactly one more punch.</li>
 *   <li><b>Canon</b>, close to the anime: a cell is worth more than a punch, the Focus has two cells more and fills faster,
 *       the bar is bigger, comes back faster and its skills cost about half.</li>
 * </ul>
 * A third profile, Hardcore (stamina and precise hits), is planned and is not in this list
 * until it is built, so that nobody can pick an unfinished one. It costs one line below: the numbers in which it
 * differs from {@link ProfileNumber#usual} and {@link DamageKey#usual}. The config, the menu and the rules follow by themselves.
 * <p>
 * This class has no Minecraft import: {@link #defaults()} holds the numbers a new config file
 * starts with, and {@code BalanceProfileTest} proves the relations between them without a game.
 * The numbers the game uses come from the config ({@code SorceryConfig.BALANCE.profileNumbers}), which
 * takes its defaults from here, so each number is written down once.
 */
public enum BalanceProfile {
    BALANCED("balanced", Map.of(), Map.of()),
    CANON("canon", Map.ofEntries(
        Map.entry(ProfileNumber.SECOND_IMPACT, 1.25),
        Map.entry(ProfileNumber.TIMED_HIT, 2.0),
        Map.entry(ProfileNumber.EXTRA_FOCUS_CELLS, 2.0),
        Map.entry(ProfileNumber.FOCUS_GAIN_FACTOR, 1.65),
        Map.entry(ProfileNumber.CE_CAPACITY, 140.0),
        Map.entry(ProfileNumber.CE_REGEN_FACTOR, 2.0),
        Map.entry(ProfileNumber.SKILL_PRICE_FACTOR, 0.55),
        Map.entry(ProfileNumber.ZONE_ENTRY_SHARE, 0.5),
        Map.entry(ProfileNumber.CE_GAIN_DEALT, 1.0),
        Map.entry(ProfileNumber.CE_GAIN_TAKEN, 0.5)), Map.of());

    /**
     * The numbers of one profile that the plain-Java rules of the Focus and of the second impact need together. The others are
     * asked for one by one ({@link ProfileNumber}).
     *
     * @param secondImpactPunchFactor what the second impact of one cell is worth, in plain punches, before armor and style
     * @param timedHitEnergyFactor    what the same cell is worth when the player hit the moment for a timed hit
     * @param extraFocusCells         cells the Focus has on top of those of the step
     * @param focusGainFactor         how fast the Focus fills by fighting; 1 = as the section focus.gain says
     * @param ceGainOnHitDealt        cursed energy gained per point of damage a melee hit deals
     * @param ceGainOnHitTaken        cursed energy gained per point of damage taken; below the one above
     */
    public record Numbers(float secondImpactPunchFactor, float timedHitEnergyFactor, int extraFocusCells, float focusGainFactor,
                          float ceGainOnHitDealt, float ceGainOnHitTaken) {
        /** @param source where a number comes from: the start values, or the config */
        static Numbers of(ToDoubleFunction<ProfileNumber> source) {
            return new Numbers(
                (float) source.applyAsDouble(ProfileNumber.SECOND_IMPACT),
                (float) source.applyAsDouble(ProfileNumber.TIMED_HIT),
                (int) source.applyAsDouble(ProfileNumber.EXTRA_FOCUS_CELLS),
                (float) source.applyAsDouble(ProfileNumber.FOCUS_GAIN_FACTOR),
                (float) source.applyAsDouble(ProfileNumber.CE_GAIN_DEALT),
                (float) source.applyAsDouble(ProfileNumber.CE_GAIN_TAKEN));
        }
    }

    private final String id;
    private final Map<ProfileNumber, Double> numbers;
    private final Map<DamageKey, Double> damage;

    /**
     * @param numbers the numbers that differ from {@link ProfileNumber#usual}
     * @param damage  the damage numbers that differ from {@link DamageKey#usual}
     */
    BalanceProfile(String id, Map<ProfileNumber, Double> numbers, Map<DamageKey, Double> damage) {
        this.id = id;
        this.numbers = numbers;
        this.damage = damage;
    }

    /** The lower-case name used in commands and texts. */
    public String id() {
        return id;
    }

    /** The number a new config file starts with for this profile. The one in use comes from {@code SorceryConfig.BALANCE.number}. */
    public double number(ProfileNumber number) {
        return numbers.getOrDefault(number, number.usual());
    }

    /** The numbers a new config file starts with for this profile, as the rules of the Focus take them. */
    public Numbers defaults() {
        return Numbers.of(this::number);
    }

    /** The damage number a new config file starts with for this profile. The one in use comes from {@code SorceryConfig.BALANCE.damage}. */
    public double damage(DamageKey key) {
        return damage.getOrDefault(key, key.usual());
    }

    /**
     * One line for whoever switches or inspects the profile: its name and its numbers, in the
     * words a tester knows from the game.
     *
     * @param numbers the numbers in use, which a server owner may have changed in the config
     */
    public static String describe(BalanceProfile profile, Numbers numbers) {
        return profile.id() + ": a cell of the Focus is worth " + plain(numbers.secondImpactPunchFactor())
            + " times a punch, " + plain(numbers.timedHitEnergyFactor()) + " times in a timed hit. The Focus has "
            + (numbers.extraFocusCells() == 0 ? "the cells of the step" : numbers.extraFocusCells() + " cells more than the step gives")
            + " and fills at " + plain(numbers.focusGainFactor()) + " times the usual speed. A hit gives back " + plain(numbers.ceGainOnHitDealt())
            + " cursed energy per point of damage dealt and " + plain(numbers.ceGainOnHitTaken())
            + " per point taken.";
    }

    /** 6.0 becomes "6" and 0.25 stays "0.25": the numbers read as they are written in the plan. */
    private static String plain(float value) {
        if (value == Math.rint(value)) {
            return String.valueOf((long) value);
        }
        // Locale.ROOT keeps the decimal point a point on every computer.
        String text = String.format(Locale.ROOT, "%.2f", value);
        return text.endsWith("0") ? text.substring(0, text.length() - 1) : text;
    }

    /** The profile with this command name, whatever its case. */
    public static Optional<BalanceProfile> byId(String id) {
        if (id == null) {
            return Optional.empty();
        }
        String wanted = id.trim().toLowerCase(Locale.ROOT);
        for (BalanceProfile profile : values()) {
            if (profile.id.equals(wanted)) {
                return Optional.of(profile);
            }
        }
        return Optional.empty();
    }
}
