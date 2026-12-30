package com.sorcery.epicfightsorcery.core.config;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Every number of a balance profile that is no damage of a blow ({@link DamageKey} has those): what the energy is worth, how it is
 * earned and spent, and what the rules of a fight are multiplied by.
 * <p>
 * It exists so that such a number is one line. The config file, the menu and the check of the names follow from the list, a profile
 * names only those in which it differs ({@link BalanceProfile}), and a rule asks {@code SorceryConfig.BALANCE.number(...)}.
 * <p>
 * No Minecraft import: {@code BalanceProfileTest} proves the start values without a game.
 */
public enum ProfileNumber {
    SECOND_IMPACT(Section.STEPS, "secondImpactPunchFactor", 1.0, 0.0, 20.0,
        "The second impact of one cell: 1.0 = as much as the punch itself, before armor and the fighting style."),
    TIMED_HIT(Section.STEPS, "timedHitEnergyFactor", 1.75, 0.0, 20.0,
        "The same cell in a timed hit, where the energy comes at once."),

    EXTRA_FOCUS_CELLS(Section.ECONOMY, "extraFocusCells", 0.0, -8.0, 8.0,
        "Cells the Focus has on top of steps.focusCells<Step>. The sum is kept between 1 and 8."),
    FOCUS_GAIN_FACTOR(Section.ECONOMY, "focusGainFactor", 1.0, 0.0, 20.0,
        "What every gain of the section focus.gain is multiplied by. 1.0 = as written there."),
    CE_CAPACITY(Section.ECONOMY, "ceCapacity", 100.0, 0.0, 100000.0,
        "The most cursed energy a Sorcerer can hold. The reserve (ce.reserveShare) and the part of a price that is a share go by it."),
    CE_REGEN_FACTOR(Section.ECONOMY, "ceRegenFactor", 1.0, 0.0, 100.0,
        "What the slow return of the energy above the reserve is multiplied by (ce.regenOutOfCombat). The fast part below the reserve goes by the size of the bar."),
    SKILL_PRICE_FACTOR(Section.ECONOMY, "skillPriceFactor", 1.0, 0.0, 20.0,
        "What the price of every skill of cursed energy is multiplied by, and what the guard with the skill key on takes."),
    ZONE_ENTRY_SHARE(Section.ECONOMY, "zoneEntryCeShare", 0.25, 0.0, 1.0,
        "The share of the full bar that comes back when the Zone of a Black Flash begins. 0 = nothing."),

    GUARD_BREAK_LOSS(Section.COMBAT, "guardBreakCeLossShare", 0.0, 0.0, 1.0,
        "The share of the full bar a Sorcerer loses when his guard is broken. 0 = nothing."),

    // These two stand beside the sections and not in "economy": players' files have them there.
    CE_GAIN_DEALT(Section.PROFILE, "ceGainOnHitDealt", 0.5, 0.0, 1000.0,
        "Cursed energy gained per point of damage a melee hit deals."),
    CE_GAIN_TAKEN(Section.PROFILE, "ceGainOnHitTaken", 0.25, 0.0, 1000.0,
        "Cursed energy gained per point of damage taken. Keep it below ceGainOnHitDealt.");

    /** The parts of a profile in the file. */
    public enum Section {
        STEPS("steps", null, "What the energy of one cell of the Focus is worth, counted in plain punches."),
        ECONOMY("economy", null, "How much energy there is, how fast it comes and what it buys."),
        COMBAT("combat", "profileCombat", "What the rules of a fight are in this profile."),
        /** Beside the sections, in the profile itself. */
        PROFILE("", null, "");

        private final String path;
        private final String menuName;
        private final String comment;

        /** @param menuName its name in the menu, when the last word of the path names another section already; null = that word */
        Section(String path, String menuName, String comment) {
            this.path = path;
            this.menuName = menuName;
            this.comment = comment;
        }

        public String path() {
            return this.path;
        }

        public Optional<String> menuName() {
            return Optional.ofNullable(this.menuName);
        }

        public String comment() {
            return this.comment;
        }

        public List<ProfileNumber> numbers() {
            return Arrays.stream(ProfileNumber.values()).filter(number -> number.section == this).toList();
        }
    }

    private final Section section;
    private final String key;
    private final double usual;
    private final double least;
    private final double most;
    private final String comment;

    /** @param usual the number of the profile Balanced, and of every other that names no number of its own */
    ProfileNumber(Section section, String key, double usual, double least, double most, String comment) {
        this.section = section;
        this.key = key;
        this.usual = usual;
        this.least = least;
        this.most = most;
        this.comment = comment;
    }

    /** Its place inside the section of a profile. It is in players' files and never changes. */
    public String path() {
        return this.section.path().isEmpty() ? this.key : this.section.path() + "." + this.key;
    }

    /** A number of things and not an amount: the menu shows it without a decimal point. */
    public boolean isWhole() {
        return this == EXTRA_FOCUS_CELLS;
    }

    public String key() {
        return this.key;
    }

    public double usual() {
        return this.usual;
    }

    public double least() {
        return this.least;
    }

    public double most() {
        return this.most;
    }

    public String comment() {
        return this.comment;
    }
}
