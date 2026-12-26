package com.sorcery.epicfightsorcery.config;

import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * The balance profiles: sets of numbers that decide how hard cursed energy hits and how fast it
 * comes back. One profile is in use for the whole world ({@code balance.profile}).
 * <p>
 * The author's reason (Dec 21): the mod dealt too much damage, and one set of numbers cannot be
 * both close to the anime and fair. So there are moods to choose from:
 * <ul>
 *   <li><b>Balanced</b>, the default: the energy of a full Focus is worth about one and a half
 *       punches at the first step, and a hit gives back half a point of cursed energy per
 *       point of damage.</li>
 *   <li><b>Canon</b>, close to the anime: the energy hits much harder and comes back twice as
 *       fast.</li>
 * </ul>
 * A third profile, Hardcore (stamina and precise hits), is planned and is not in this list
 * until it is built, so that nobody can pick an unfinished one. It costs one line below: its six numbers of the energy, and
 * the damage numbers in which it differs from {@link DamageKey#usual}. The config, the menu and the rules follow by themselves.
 * <p>
 * This class has no Minecraft import: {@link #defaults()} holds the numbers a new config file
 * starts with, and {@code BalanceProfileTest} proves the relations between them without a game.
 * The numbers the game uses come from the config ({@code SorceryConfig.BALANCE.profileNumbers}), which
 * takes its defaults from here, so each number is written down once.
 */
public enum BalanceProfile {
    BALANCED("balanced", new Numbers(6.0F, 9.0F, 10.0F, 12.0F, 0.5F, 0.25F), Map.of()),
    CANON("canon", new Numbers(10.0F, 14.0F, 18.0F, 22.0F, 1.0F, 0.5F), Map.of());

    /**
     * The numbers of one profile.
     * <p>
     * The four energy values are the damage of the second impacts that one full Focus pays
     * for, added up, before armor. A step that splits the Focus over several impacts splits
     * this damage the same way. The steps are Lag, Echo, Rhythm and Mastery; until the step
     * ladder is built, the technique stage Spark uses Lag's number and Control uses Echo's.
     *
     * @param energyLag        energy damage per full Focus at the first step
     * @param energyEcho       at the second step
     * @param energyRhythm     at the third step
     * @param energyMastery    at the fourth step
     * @param ceGainOnHitDealt cursed energy gained per point of damage a melee hit deals
     * @param ceGainOnHitTaken cursed energy gained per point of damage taken; below the one above
     */
    public record Numbers(float energyLag, float energyEcho, float energyRhythm, float energyMastery,
                          float ceGainOnHitDealt, float ceGainOnHitTaken) {

        /** The energy damage per full Focus for a step counted from 1 (Lag) to 4 (Mastery); out of range gives the nearest. */
        public float energyOfStep(int step) {
            if (step <= 1) {
                return energyLag;
            }
            if (step == 2) {
                return energyEcho;
            }
            return step == 3 ? energyRhythm : energyMastery;
        }
    }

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
     * words a tester knows from the game. Spark and Control are named because they are the two
     * stages that fire the technique today; the other two numbers wait for the step ladder.
     *
     * @param numbers the numbers in use, which a server owner may have changed in the config
     */
    public static String describe(BalanceProfile profile, Numbers numbers) {
        return profile.id() + ": the second impacts of one full Focus deal " + plain(numbers.energyLag())
            + " damage at Lag, " + plain(numbers.energyEcho()) + " at Echo, "
            + plain(numbers.energyRhythm()) + " at Rhythm and " + plain(numbers.energyMastery())
            + " at Mastery. A hit gives back " + plain(numbers.ceGainOnHitDealt())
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
