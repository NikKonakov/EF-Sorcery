package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.WeaponTuning;
import java.util.ArrayList;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Every tunable gameplay number of the mod in one place (roadmap step 1.5). Each subject has a class of its own beside
 * this one ({@link SpecialConfig}, {@link StyleConfig} and the others): there its values are defined, explained and
 * read. This class puts them one after the other into the one file, and holds what needs more than one subject. The keys and
 * defaults come from section 12 of the game design doc, so a balance change needs no rebuild.
 * Many keys came later and are not in the doc's list; {@code SorceryConfigTest} names them all.
 * <p>
 * This is a NeoForge <b>server</b> config: the file is {@code config/epicfight_sorcery-server.toml},
 * the server's copy is sent to every client that joins, and NeoForge re-reads it when the file
 * changes. A server config is only loaded while a world is running, so call {@code get()} on a
 * value from game code and not while the game is still starting.
 * <p>
 * Read a value like this: {@code SorceryConfig.ENERGY.reserveShare.get()}.
 * <p>
 * Values marked "Playtest" in the design doc have a first guess here, and their comment says so.
 * Step 8.1 replaces the guesses.
 */
public final class SorceryConfig {
    private SorceryConfig() {}

    /** The config file's name in the "config" folder of the game or the server. */
    public static final String FILE_NAME = "epicfight_sorcery-server.toml";

    /**
     * The last section of the file and of the menu: numbers no code asks for yet.
     * Whoever builds such a feature moves its lines out of it; {@code SorceryConfigTest} says so when he forgets.
     */
    static final String NOT_USED_YET = "notUsedYet";

    // One after the other in the order of the file and of the settings screen.
    private static final ConfigFile FILE = new ConfigFile();
    public static final BalanceConfig BALANCE = new BalanceConfig(FILE);
    public static final EnergyConfig ENERGY = new EnergyConfig(FILE);
    public static final EnergySkillsConfig ENERGY_SKILLS = new EnergySkillsConfig(FILE);
    public static final TreeConfig TREE = new TreeConfig(FILE);
    public static final VowsConfig VOWS = new VowsConfig(FILE);
    public static final GuardConfig GUARD = new GuardConfig(FILE);
    public static final DivergentConfig DIVERGENT = new DivergentConfig(FILE);
    public static final TimedHitConfig TIMED_HIT = new TimedHitConfig(FILE);
    public static final StyleConfig STYLE = new StyleConfig(FILE);
    public static final PerfectDodgeConfig PERFECT_DODGE = new PerfectDodgeConfig(FILE);
    public static final WeaponConfig WEAPON = new WeaponConfig(FILE);
    public static final HitStopConfig HIT_STOP = new HitStopConfig(FILE);
    public static final SpecialConfig SPECIAL = new SpecialConfig(FILE);
    public static final FlashConfig FLASH = new FlashConfig(FILE);
    public static final StrengthenedConfig STRENGTHENED = new StrengthenedConfig(FILE);
    public static final WorldConfig WORLD = new WorldConfig(FILE);
    public static final LaterConfig LATER = new LaterConfig(FILE);

    /** The finished description of the file. The mod constructor registers it with NeoForge. */
    public static final ModConfigSpec SPEC = FILE.builder().build();

    /**
     * The cursed energy numbers as plain values, for {@link com.sorcery.epicfightsorcery.energy.focus.CeModel}.
     * Like every {@code get()}, call it only while a world is running. It reads the values the
     * game holds right now, so an edit of the config file shows up on the next call.
     */
    public static CeTuning ceTuning() {
        BalanceProfile.Numbers inUse = BALANCE.numbers();
        return new CeTuning(
            ENERGY.armorFreePoints.get(),
            ENERGY.armorFullPenaltyPoints.get(),
            ENERGY.armorMaxPenalty.get().floatValue(),
            // Both come from the profile in use.
            inUse.ceGainOnHitDealt(),
            inUse.ceGainOnHitTaken(),
            ENERGY.regenOutOfCombat.get().floatValue() * BALANCE.number(ProfileNumber.CE_REGEN_FACTOR),
            ENERGY.regenToReserveShare.get().floatValue(),
            BALANCE.number(ProfileNumber.CE_CAPACITY),
            ENERGY.reserveShare.get().floatValue(),
            ENERGY.focusLeakCellsPerSecond.get().floatValue(),
            BALANCE.damage(DamageKey.WEAPON_ENERGY),
            BALANCE.number(ProfileNumber.SKILL_PRICE_FACTOR));
    }

    /** The weapon numbers as plain values, for the charged hit in {@link com.sorcery.epicfightsorcery.energy.focus.CeModel}. */
    public static WeaponTuning weaponTuning() {
        return new WeaponTuning(
            BALANCE.damage(DamageKey.WEAPON_SHARE),
            ENERGY.weaponExtraDurabilityLoss.get());
    }

    /**
     * The numbers of Divergent Fist as plain values, for
     * {@link com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules}. Like {@link #ceTuning()},
     * call it only while a world is running.
     */
    public static DivergentFistRules.Tuning divergentTuning() {
        return new DivergentFistRules.Tuning(
            BALANCE.numbers(),
            BALANCE.plainPunches(),
            DIVERGENT.delaySeconds.get().floatValue(),
            DIVERGENT.stunSeconds.get().floatValue(),
            DIVERGENT.styleLadderTuning());
    }

    /** How far every blow of the bare hands and every special throws or pushes. */
    public static List<ModConfigSpec.DoubleValue> throwDistances() {
        List<ModConfigSpec.DoubleValue> blocks = new ArrayList<>(SPECIAL.push.values());
        blocks.addAll(List.of(STYLE.divergentFinisherKnockback, STYLE.stepInFinisherKnockback, STYLE.bracedFinisherKnockback,
            STYLE.foldingFinisherKnockback, STYLE.zonePushBlocks, SPECIAL.sweepOthersPush));
        return blocks;
    }

    /**
     * The three multipliers of a fighting style: the attack speed from the section {@code style}, the two for damage
     * from the balance profile in use. The default style has no attack speed of its own. Like {@link #ceTuning()}, call
     * it only while a world is running.
     */
    public static FightingStyleRules.Modifiers styleModifiers(FightingStyle style) {
        float attackSpeed = switch (style) {
            case DIVERGENT -> 1.0F;
            case STEP_IN -> STYLE.stepInAttackSpeed.get().floatValue();
            case BRACED -> STYLE.bracedAttackSpeed.get().floatValue();
            case FOLDING -> STYLE.foldingAttackSpeed.get().floatValue();
        };
        return new FightingStyleRules.Modifiers(attackSpeed, BALANCE.damage(DamageKey.everyBlow(style)), BALANCE.damage(DamageKey.secondImpact(style)));
    }

    /** Like {@link StyleConfig#hitStopStrength}, for the four hits of a style's ground combo. */
    public static float seriesHitStopStrength(FightingStyle style, HitKind kind) {
        if (style != FightingStyle.BRACED) {
            return STYLE.hitStopStrength(style);
        }
        if (kind != HitKind.LAST) {
            return STYLE.bracedSeriesHitStop.get().floatValue();
        }
        // His last hit has seconds of its own in every set, but it is never lighter than his hit out of a run.
        float usual = HIT_STOP.held.get(kind).get().floatValue();
        return usual > 0.0F ? Math.max(STYLE.bracedLastHold.get().floatValue() / usual, STYLE.hitStopStrength(style)) : 0.0F;
    }

    /** Writes a ladder into the settings and into their file. The next hit has it. */
    public static void useHitStopSet(HitStopSet set) {
        set.seconds().forEach((kind, seconds) -> HIT_STOP.held.get(kind).set(seconds));
        SPEC.save();
    }

    /** Every config value, in file order. */
    public static List<ModConfigSpec.ConfigValue<?>> all() {
        return FILE.all();
    }

    /** The full dotted name of a value, for example {@code hitStop.comboSeconds}. */
    public static String keyOf(ModConfigSpec.ConfigValue<?> value) {
        return String.join(".", value.getPath());
    }
}
