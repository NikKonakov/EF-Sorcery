package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.core.data.StyleStep;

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
    PUNCH_LAG(Section.STEPS, "punchLag", 0.64, 0.0, 20.0,
        "What every blow of the bare hands deals at the step Lag: 1.0 = as much as the section 'damage' says. Specials, second impacts and a Black Flash go by it too."),
    PUNCH_ECHO(Section.STEPS, "punchEcho", 0.72, 0.0, 20.0, "The same at the step Echo."),
    PUNCH_RHYTHM(Section.STEPS, "punchRhythm", 0.80, 0.0, 20.0, "The same at the step Rhythm."),
    PUNCH_MASTERY(Section.STEPS, "punchMastery", 0.91, 0.0, 20.0, "The same at the step Mastery."),
    PUNCH_BLACK_FLASH(Section.STEPS, "punchBlackFlash", 1.0, 0.0, 20.0, "The same at the last step, Black Flash."),

    EXTRA_FOCUS_CELLS(Section.ECONOMY, "extraFocusCells", 0.0, -8.0, 8.0,
        "Cells the Focus has on top of steps.focusCells<Step>. The sum is kept between 1 and 8."),
    EXTRA_STAMINA(Section.ECONOMY, "extraStamina", 0.0, -14.0, 100.0,
        "Stamina a Sorcerer has on top of the 15 of Epic Fight and of steps.extraStamina<Step>."),
    SPECIAL_STAMINA_FACTOR(Section.ECONOMY, "specialStaminaFactor", 1.0, 0.0, 20.0,
        "What the stamina of every special is multiplied by. A block, a dash and a dodge keep theirs."),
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

    FIRST_FLASH_TRIES(Section.BLACK_FLASH, "firstFlashTriesFactor", 1.0, 0.01, 100.0,
        "How many tries the first Black Flash needs, as a multiple of blackFlash.step: 0.5 = it is certain after half as many, and the chance rises twice as fast."),
    GAUGE_PIECES(Section.BLACK_FLASH, "gaugePiecesToFull", 14.0, 1.0, 1000.0,
        "How many pieces make a full gauge. With 14, fourteen different ordinary attacks that land fill it."),
    GAUGE_LOSS_FACTOR(Section.BLACK_FLASH, "gaugeLossFactor", 1.1, 0.0, 100.0,
        "What the loss of the gauge by a blow he takes is multiplied by (blackFlash.gauge.lossPerHealthShare)."),
    STRIKE_EXTRA_HITS(Section.BLACK_FLASH, "strikeExtraHits", 4.0, 0.0, 1000.0,
        "The cursed energy that lands with the fist on top of the blow's own damage, in plain punches of the style."),
    ZONE_DAMAGE_FACTOR(Section.BLACK_FLASH, "zoneDamageFactor", 1.2, 0.0, 100.0,
        "In the Zone the damage of every bare-hand blow in battle mode is multiplied by this. The second impact is not: it is worth its Focus."),
    ZONE_DURATION_FACTOR(Section.BLACK_FLASH, "zoneDurationFactor", 1.0, 0.0, 100.0,
        "What the length of the Zone is multiplied by (the three numbers of seconds in blackFlash.zone)."),
    ZONE_NEXT_FLASH(Section.BLACK_FLASH, "zoneNextFlashSeconds", 3.0, 0.0, 60.0,
        "In the Zone the gauge fills by itself: so many seconds after a Black Flash the next one is ready, and stays so until the Zone ends. 0 = at once."),
    ZONE_MAX_FLASHES(Section.BLACK_FLASH, "zoneMaxFlashes", 3.0, 1.0, 100.0,
        "How many Black Flashes one Zone can hold, the one that opens it counted. After the last one the gauge takes nothing until the Zone is over."),

    DAMAGE_TAKEN(Section.COMBAT, "damageTakenFactor", 1.0, 0.0, 100.0,
        "What the damage somebody does to a Sorcerer is multiplied by, before armor: a blow, a shot, a blast. Fire, a fall and hunger stay as they are."),
    BLOCK_COST(Section.COMBAT, "blockCostFactor", 1.0, 0.0, 100.0,
        "What a blocked blow costs a Sorcerer is multiplied by this, in stamina and in cursed energy."),
    TIMING_WINDOW(Section.COMBAT, "timingWindowFactor", 1.0, 0.0, 20.0,
        "How long the moments are that have to be hit: the parry, the parry of a shot, the perfect dodge and the timed hit. 1.0 = as their own settings say."),
    COOLDOWN(Section.COMBAT, "cooldownFactor", 1.0, 0.0, 100.0,
        "What the rest of every special and of every skill of cursed energy is multiplied by. A dash and a dodge keep their own."),
    GUARD_BREAK_LOSS(Section.COMBAT, "guardBreakCeLossShare", 0.0, 0.0, 1.0,
        "The share of the full bar a Sorcerer loses when his guard is broken. 0 = nothing."),

    // These two stand beside the sections and not in "economy": players' files have them there.
    CE_GAIN_DEALT(Section.PROFILE, "ceGainOnHitDealt", 0.75, 0.0, 1000.0,
        "Cursed energy gained per point of damage a melee hit deals."),
    CE_GAIN_TAKEN(Section.PROFILE, "ceGainOnHitTaken", 0.35, 0.0, 1000.0,
        "Cursed energy gained per point of damage taken. Keep it below ceGainOnHitDealt.");

    /** The parts of a profile in the file. */
    public enum Section {
        STEPS("steps", null, "What a punch is worth at each step of the style ladder, and one cell of the Focus, counted in plain punches."),
        ECONOMY("economy", null, "How much energy there is, how fast it comes and what it buys."),
        BLACK_FLASH("blackFlash", "profileBlackFlash", "Black Flash in this profile. The rest of its numbers is the same in all of them, in the section blackFlash."),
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

    /** What a plain punch is multiplied by at this step of the style ladder. */
    public static ProfileNumber punchAt(StyleStep step) {
        return switch (step) {
            case LAG -> PUNCH_LAG;
            case ECHO -> PUNCH_ECHO;
            case RHYTHM -> PUNCH_RHYTHM;
            case MASTERY -> PUNCH_MASTERY;
            case BLACK_FLASH -> PUNCH_BLACK_FLASH;
        };
    }

    /** Its place inside the section of a profile. It is in players' files and never changes. */
    public String path() {
        return this.section.path().isEmpty() ? this.key : this.section.path() + "." + this.key;
    }

    /** A number of things and not an amount: the menu shows it without a decimal point. */
    public boolean isWhole() {
        return this == EXTRA_FOCUS_CELLS || this == ZONE_MAX_FLASHES;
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
