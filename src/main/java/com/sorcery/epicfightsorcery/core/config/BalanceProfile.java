package com.sorcery.epicfightsorcery.core.config;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The balance profiles: sets of numbers that decide how hard cursed energy hits and how fast it
 * comes back. One profile is in use for the whole world ({@code balance.profile}).
 * <p>
 * The author's reason: the mod dealt too much damage, and one set of numbers cannot be
 * both close to the anime and fair. So there are moods to choose from:
 * <ul>
 *   <li><b>Balanced</b>, the default: one cell of the Focus is worth exactly one more punch, and a hit gives back half a
 *       point of cursed energy per point of damage.</li>
 *   <li><b>Canon</b>, close to the anime: a cell is worth more than a punch, the Focus has two cells more and fills faster,
 *       and the energy comes back twice as fast.</li>
 * </ul>
 * A third profile, Hardcore (stamina and precise hits), is planned and is not in this list
 * until it is built, so that nobody can pick an unfinished one. It costs one line below: its numbers of the energy, and
 * the damage numbers in which it differs from {@link DamageKey#usual}. The config, the menu and the rules follow by themselves.
 * <p>
 * This class has no Minecraft import: {@link #defaults()} holds the numbers a new config file
 * starts with, and {@code BalanceProfileTest} proves the relations between them without a game.
 * The numbers the game uses come from the config ({@code SorceryConfig.BALANCE.profileNumbers}), which
 * takes its defaults from here, so each number is written down once.
 */
public enum BalanceProfile {
    BALANCED("balanced", new Numbers(1.0F, 1.75F, 0, 1.0F, 0.5F, 0.25F), Map.of()),
    CANON("canon", new Numbers(1.25F, 2.0F, 2, 1.65F, 1.0F, 0.5F), Map.of());

    /**
     * The numbers of one profile.
     *
     * @param secondImpactPunchFactor what the second impact of one cell is worth, in plain punches, before armor and style
     * @param timedHitEnergyFactor    what the same cell is worth when the player hit the moment for a timed hit
     * @param extraFocusCells         cells the Focus has on top of those of the step
     * @param focusGainFactor         how fast the Focus fills by fighting; 1 = as the section focus.gain says
     * @param ceGainOnHitDealt        cursed energy gained per point of damage a melee hit deals
     * @param ceGainOnHitTaken        cursed energy gained per point of damage taken; below the one above
     */
    public record Numbers(float secondImpactPunchFactor, float timedHitEnergyFactor, int extraFocusCells, float focusGainFactor,
                          float ceGainOnHitDealt, float ceGainOnHitTaken) {}

    private final String id;
    private final Numbers defaults;
    private final Map<DamageKey, Double> damage;

    /** @param damage the damage numbers that differ from the usual ones */
    BalanceProfile(String id, Numbers defaults, Map<DamageKey, Double> damage) {
        this.id = id;
        this.defaults = defaults;
        this.damage = damage;
    }

    /** The lower-case name used in commands and texts. */
    public String id() {
        return id;
    }

    /** The numbers a new config file starts with for this profile. */
    public Numbers defaults() {
        return defaults;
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
