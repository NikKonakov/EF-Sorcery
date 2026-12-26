package com.sorcery.epicfightsorcery.config;

import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.FocusGainRules;
import com.sorcery.epicfightsorcery.ce.WeaponTuning;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.DefenseMove;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.defense.DefenseNumbers;
import com.sorcery.epicfightsorcery.fist.BlowPauseRules;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.hitstop.HitKind;
import com.sorcery.epicfightsorcery.hitstop.HitStopRules;
import com.sorcery.epicfightsorcery.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.special.ChaseRules;
import com.sorcery.epicfightsorcery.special.PutAside;
import com.sorcery.epicfightsorcery.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialPhases;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Every tunable gameplay number of the mod in one place (roadmap step 1.5). The keys and
 * defaults come from section 12 of the game design doc, so a balance change needs no rebuild.
 * The Cursed mob strength, awakening and Reinforcement keys were added by milestone M5, and the
 * cursed energy capacity, reserve, charge cost and out-of-combat charge speed by step 2.1, and
 * the two combat keys by step 2.2 and the charged hit's bonus by step 2.6, and
 * {@code staminaPerFullFocus} by step 6.1, and {@code guard.parry} and the section {@code special} on Dec 23,
 * and {@code guard.parry.chargesFocus} on Dec 24, and the damage of every blow in every profile
 * ({@link DamageKey}) on Dec 25. None of those is in the design doc's list yet; {@code SorceryConfigTest} names them.
 * <p>
 * This is a NeoForge <b>server</b> config: the file is {@code config/epicfight_sorcery-server.toml},
 * the server's copy is sent to every client that joins, and NeoForge re-reads it when the file
 * changes. A server config is only loaded while a world is running, so call {@code get()} on a
 * value from game code and not while the game is still starting.
 * <p>
 * Read a value like this: {@code SorceryConfig.CE_CAPACITY.get()}.
 * <p>
 * Values marked "Playtest" in the design doc have a first guess here, and their comment says so.
 * Step 8.1 replaces the guesses.
 */
public final class SorceryConfig {
    private SorceryConfig() {}

    /** The config file's name in the "config" folder of the game or the server. */
    public static final String FILE_NAME = "epicfight_sorcery-server.toml";

    /** Before the name of a section on the settings screen, where the last word of its key would not say enough. */
    private static final String MENU_NAME = "epicfight_sorcery.configuration.";

    /**
     * The last section of the file and of the menu: numbers no code asks for yet (the coordinator's order in the menu, Dec 25).
     * Whoever builds such a feature moves its lines out of it; {@code SorceryConfigTest} says so when he forgets.
     */
    static final String NOT_USED_YET = "notUsedYet";

    /** Every value in the order it was defined, for the tests. */
    private static final List<ModConfigSpec.ConfigValue<?>> ALL = new ArrayList<>();

    // ---- balance ----
    public static final ModConfigSpec.EnumValue<BalanceProfile> BALANCE_PROFILE;
    /**
     * The numbers of every profile, in the order of {@link BalanceProfile#values()}: one config
     * section each. Read them through {@link #profileNumbers}.
     */
    private static final Map<BalanceProfile, ProfileKeys> PROFILE_KEYS = new EnumMap<>(BalanceProfile.class);

    /** The six config values of one profile. */
    private record ProfileKeys(ModConfigSpec.DoubleValue energyLag, ModConfigSpec.DoubleValue energyEcho,
                               ModConfigSpec.DoubleValue energyRhythm, ModConfigSpec.DoubleValue energyMastery,
                               ModConfigSpec.DoubleValue ceGainOnHitDealt, ModConfigSpec.DoubleValue ceGainOnHitTaken) {}

    /**
     * The damage of every blow, for each profile on its own (the author, Dec 25). The list of them is {@link DamageKey};
     * read one through {@link #damage(DamageKey)}.
     */
    private static final Map<BalanceProfile, Map<DamageKey, ModConfigSpec.DoubleValue>> DAMAGE = new EnumMap<>(BalanceProfile.class);

    // ---- armor: the price of being a Sorcerer ----
    public static final ModConfigSpec.IntValue ARMOR_FREE_POINTS;
    public static final ModConfigSpec.IntValue ARMOR_FULL_PENALTY_POINTS;
    public static final ModConfigSpec.DoubleValue ARMOR_MAX_PENALTY;

    // ---- ce: where cursed energy comes from ----
    // ce.gainOnHitDealt and ce.gainOnHitTaken moved into the profiles (section "profile") on 2026-12-22.
    public static final ModConfigSpec.DoubleValue CE_REGEN_OUT_OF_COMBAT;
    public static final ModConfigSpec.DoubleValue CE_REGEN_TO_RESERVE;
    public static final ModConfigSpec.DoubleValue CE_CAPACITY;
    public static final ModConfigSpec.DoubleValue CE_RESERVE;

    // ---- focus ----
    public static final ModConfigSpec.DoubleValue FOCUS_LEAK_PER_SECOND;
    public static final ModConfigSpec.DoubleValue FOCUS_HOLD_SECONDS;
    public static final ModConfigSpec.DoubleValue FOCUS_BATTLE_MODE_CHARGE;
    public static final ModConfigSpec.DoubleValue FOCUS_BATTLE_MODE_WINDUP_SECONDS;
    public static final ModConfigSpec.DoubleValue FOCUS_BATTLE_MODE_SLOW;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_BLOW;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_PARRY;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_DODGE;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_BLOCK;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_WEAPON_SHARE;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_MIX_SECONDS;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_MIXED;
    public static final ModConfigSpec.DoubleValue FOCUS_GAIN_DEFENCE_ONLY;
    public static final ModConfigSpec.BooleanValue FOCUS_GAIN_SPAWNER_MOBS;
    public static final ModConfigSpec.DoubleValue ENERGY_KEY_PRESS_LASTS_SECONDS;
    public static final ModConfigSpec.BooleanValue ENERGY_KEY_TOGGLE;
    public static final ModConfigSpec.DoubleValue COMBAT_LINGER_AFTER_KILL_SECONDS;
    public static final ModConfigSpec.DoubleValue COMBAT_THREAT_RADIUS;

    // ---- combat: what counts as a real fight (step 2.2; not in the design doc's key list yet) ----
    public static final ModConfigSpec.DoubleValue COMBAT_NEAR_RADIUS;
    public static final ModConfigSpec.DoubleValue COMBAT_MEMORY_SECONDS;

    // ---- hold: an enemy is stunned while the answer to him runs (combat/HoldStun) ----
    public static final ModConfigSpec.DoubleValue HOLD_AFTER_BLOCK_SECONDS;
    public static final ModConfigSpec.DoubleValue HOLD_AFTER_HIT_SECONDS;
    public static final ModConfigSpec.DoubleValue HOLD_LONGEST_ATTACK_SECONDS;
    public static final ModConfigSpec.DoubleValue HOLD_MOST_IN_A_ROW_SECONDS;
    public static final ModConfigSpec.DoubleValue HOLD_TURN_SECONDS;

    // ---- weapon ----
    public static final ModConfigSpec.IntValue WEAPON_EXTRA_DURABILITY_LOSS;

    // ---- CE Guard (step 6.1; not in the design doc's key list yet) ----
    public static final ModConfigSpec.DoubleValue GUARD_STAMINA_PER_FULL_FOCUS;
    // The parry in the first moment of the block (the author's request of Dec 23).
    public static final ModConfigSpec.DoubleValue GUARD_PARRY_WINDOW_SECONDS;
    public static final ModConfigSpec.DoubleValue GUARD_PARRY_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue GUARD_PARRY_STUN_SECONDS;
    public static final ModConfigSpec.DoubleValue GUARD_PARRY_PUSH_BLOCKS;
    public static final ModConfigSpec.BooleanValue GUARD_PARRY_CHARGES_FOCUS;
    // Shots from far (the author's request of Dec 26).
    public static final ModConfigSpec.BooleanValue GUARD_SHOTS_WAVED_ASIDE;
    public static final ModConfigSpec.BooleanValue GUARD_SHOTS_PARRY_DODGES;

    // ---- What a Sorcerer may not use of Epic Fight's skills (the author's word of Dec 25) ----
    public static final ModConfigSpec.ConfigValue<List<? extends String>> SKILLS_FORBIDDEN;
    public static final ModConfigSpec.BooleanValue SKILLS_WEAPON_SKILLS;

    // ---- hotbar (the author's request of Dec 25; not in the design doc) ----
    public static final ModConfigSpec.BooleanValue HOTBAR_EMPTY_SLOT;
    public static final ModConfigSpec.BooleanValue HOTBAR_FISTS_IN_BATTLE;

    // ---- CE track feats ----
    public static final ModConfigSpec.DoubleValue GUARD_FEAT_HP_FRACTION;
    public static final ModConfigSpec.DoubleValue RUSH_FEAT_WINDOW_SECONDS;
    public static final ModConfigSpec.IntValue RUSH_FEAT_MIN_ENEMIES;

    // ---- flow ----
    public static final ModConfigSpec.DoubleValue FLOW_LOSS_PER_HP_FRACTION;
    public static final ModConfigSpec.DoubleValue FLOW_DODGE_GAIN;
    public static final ModConfigSpec.DoubleValue FLOW_GRACE_SECONDS;
    public static final ModConfigSpec.DoubleValue FLOW_DECAY_PER_SECOND;

    // ---- zone ----
    public static final ModConfigSpec.DoubleValue ZONE_BASE_SECONDS;
    public static final ModConfigSpec.DoubleValue ZONE_CHAIN_SECONDS;
    public static final ModConfigSpec.IntValue ZONE_MAX_CHAINS;
    public static final ModConfigSpec.DoubleValue ZONE_RING_WINDOW_SECONDS;

    // ---- divergent fist ----
    public static final ModConfigSpec.DoubleValue DIVERGENT_DELAY_SECONDS;
    // Not in the design doc's key list yet.
    // divergent.impactDamage moved into the profiles as energyDamage per step on 2026-12-22.
    // divergent.sparkMinFocus, sparkFocusCost and controlFocusCost are gone since the style ladder
    // of the same day: the price of a punch is 1 divided by steps.impacts<Step>, and
    // steps.lagMinFocus took the place of sparkMinFocus.
    public static final ModConfigSpec.DoubleValue DIVERGENT_STUN_SECONDS;

    // ---- the style ladder: Lag, Echo, Rhythm, Mastery (build plan block 2; not in the design doc) ----
    public static final ModConfigSpec.DoubleValue STEPS_LAG_MIN_FOCUS;
    public static final ModConfigSpec.IntValue STEPS_IMPACTS_LAG;
    public static final ModConfigSpec.IntValue STEPS_IMPACTS_ECHO;
    public static final ModConfigSpec.IntValue STEPS_IMPACTS_RHYTHM;
    public static final ModConfigSpec.IntValue STEPS_IMPACTS_MASTERY;
    public static final ModConfigSpec.IntValue STEPS_ECHO_KILLS;
    public static final ModConfigSpec.IntValue STEPS_RHYTHM_KILLS_PER_SPECIAL;
    public static final ModConfigSpec.DoubleValue STEPS_RHYTHM_KILL_SECONDS;
    public static final ModConfigSpec.IntValue STEPS_MASTERY_CLEAN_KILLS;
    public static final ModConfigSpec.IntValue STEPS_COMBAT_MINUTES;

    // ---- hit-stop (the author's request of Dec 23; not in the design doc) ----
    public static final ModConfigSpec.BooleanValue HIT_STOP_ENABLED;
    public static final ModConfigSpec.DoubleValue HIT_STOP_STRENGTH;
    public static final ModConfigSpec.DoubleValue HIT_STOP_CHARGED_EXTRA;
    /** The hold of every kind of hit, in seconds. Read them through {@link #hitStopTuning}. */
    private static final Map<HitKind, ModConfigSpec.DoubleValue> HIT_STOP_SECONDS = new EnumMap<>(HitKind.class);

    // ---- bare-hand fighting styles (the author's request of Dec 20; not in the design doc) ----
    private static final String FINISHER_STUN_COMMENT =
        "Seconds the target can do nothing after the last hit of this style's ground combo, at least hold.afterHitSeconds. 0 = the clip's own Epic Fight stun stays.";
    private static final String HIT_STOP_STYLE_COMMENT =
        "Multiplier on every hit-stop of this style's bare hands (section hitStop). Above 1 = heavier, below 1 = sharper.";
    private static final String FINISHER_KNOCKBACK_COMMENT =
        "Blocks the last hit of this style's ground combo pushes a zombie-weight target over flat ground. 0 = no push.";

    public static final ModConfigSpec.DoubleValue STYLE_HIT_PAUSE_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_HITS_DOWN_TO;
    public static final ModConfigSpec.DoubleValue STYLE_HIT_BOX_TIMES;
    public static final ModConfigSpec.DoubleValue STYLE_LIGHT_FLY_TIMES;
    public static final ModConfigSpec.DoubleValue STYLE_KILLING_BLOW_TIMES;
    public static final ModConfigSpec.DoubleValue STYLE_SERIES_ENDLAG_SECONDS;
    public static final ModConfigSpec.BooleanValue STYLE_SERIES_GESTURE;
    public static final ModConfigSpec.BooleanValue STYLE_IDLE_SCENES;
    public static final ModConfigSpec.IntValue STYLE_IDLE_VARIATION_ROUND;
    public static final ModConfigSpec.DoubleValue STYLE_IDLE_AFK_SECONDS;
    public static final ModConfigSpec.IntValue STYLE_IDLE_AFK_SCENE_ROUND;
    public static final ModConfigSpec.DoubleValue STYLE_IDLE_ENEMY_BLOCKS;
    public static final ModConfigSpec.DoubleValue STYLE_IDLE_LOOK_DEGREES;
    public static final ModConfigSpec.IntValue STYLE_CHANGE_RELICS;
    public static final ModConfigSpec.DoubleValue STYLE_DODGE_REST_TIMES;
    public static final ModConfigSpec.DoubleValue STYLE_ANSWER_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_BLOCK_ANSWER_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_PUNISH_REACH;
    public static final ModConfigSpec.DoubleValue STYLE_PUNISH_FLINCH_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_PUNISH_PARRY_STUN_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_PUNISH_STAMINA;
    public static final ModConfigSpec.BooleanValue STYLE_PUNISH_AFTER_PARRY;
    public static final ModConfigSpec.DoubleValue STYLE_ZONE_REACH;
    public static final ModConfigSpec.DoubleValue STYLE_ZONE_DEGREES;
    public static final ModConfigSpec.DoubleValue STYLE_ZONE_STUN_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_ZONE_PUSH_BLOCKS;
    public static final ModConfigSpec.DoubleValue STYLE_ZONE_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_SPRINT_NEXT_HIT_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_DIVERGENT_FINISHER_STUN;
    public static final ModConfigSpec.DoubleValue STYLE_DIVERGENT_FINISHER_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue STYLE_DIVERGENT_DODGE_WALKS_FROM;
    public static final ModConfigSpec.DoubleValue STYLE_ITADORI_ATTACK_SPEED;
    public static final ModConfigSpec.DoubleValue STYLE_ITADORI_FINISHER_STUN;
    public static final ModConfigSpec.DoubleValue STYLE_ITADORI_FINISHER_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue STYLE_ITADORI_HIT_STOP;
    public static final ModConfigSpec.IntValue STYLE_ITADORI_DASH_CRACK_BLOCKS;
    public static final ModConfigSpec.IntValue STYLE_ITADORI_SIDE_DODGES;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_ATTACK_SPEED;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_FINISHER_STUN;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_FINISHER_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_HIT_STOP;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_SERIES_HIT_STOP;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_LAST_HOLD;
    /** The splash of his last ground hit, and the cracks under his attack in the air ({@code fist/HitSplash}). */
    public static final ModConfigSpec.DoubleValue STYLE_TODO_SPLASH_RADIUS;
    // What only the block and the dash of this style do (defense/StyleDefense).
    public static final ModConfigSpec.DoubleValue STYLE_TODO_SHOVE_BLOCKS;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_SHOVE_REST_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_BARGE_BLOCKS;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_RAM_MISS_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_RAM_BLOCK_DAMAGE;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_RAM_LATE_BLOCK_DAMAGE;
    public static final ModConfigSpec.DoubleValue STYLE_TODO_RAM_LATE_PUSH_BLOCKS;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_ATTACK_SPEED;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_FINISHER_STUN;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_FINISHER_KNOCKBACK;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_HIT_STOP;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_GIVE_WAY_BLOCKS;
    /** The double dodge: how long the second one may follow, its price, and when it begins to protect. */
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_RUN_DOWN_SECONDS;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_SECOND_WINDOW;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_SECOND_STAMINA;
    public static final ModConfigSpec.DoubleValue STYLE_MAHITO_SECOND_OPEN;
    /** Read it through {@link #secondDodgeBlocks}. */
    private static final Map<DefenseMove, ModConfigSpec.DoubleValue> STYLE_MAHITO_SECOND_BLOCKS = new EnumMap<>(DefenseMove.class);

    // ---- block, dash and dodge of the fighting styles (the author's pick of Dec 24; not in the design doc) ----
    /** Read them through {@link #defense}. */
    private static final Map<FightingStyle, DefenseKeys> STYLE_DEFENSE = new EnumMap<>(FightingStyle.class);
    private static final Map<FightingStyle, SprintKeys> STYLE_SPRINT = new EnumMap<>(FightingStyle.class);

    /**
     * The hit out of a sprint of one style. The start values are those the clip was drawn with, so with them it plays as drawn.
     *
     * @param windUp seconds from the click until the hit can land
     * @param blocks how far he goes until the end of the blow with nobody in the way
     * @param stun   seconds the enemy it lands on is stunned where he stands
     */
    public record SprintKeys(ModConfigSpec.DoubleValue windUp, ModConfigSpec.DoubleValue blocks, ModConfigSpec.DoubleValue stun) {
        /** 1 = he goes as far as drawn, 2 = twice as far. */
        public float longer() {
            return (float) (blocks.get() / blocks.getDefault());
        }
    }

    /** The config values of one style's {@link DefenseNumbers}, in the same order. */
    private record DefenseKeys(ModConfigSpec.DoubleValue blockCost, ModConfigSpec.DoubleValue guardWalk,
                               ModConfigSpec.DoubleValue dashStamina, ModConfigSpec.DoubleValue dodgeStamina,
                               ModConfigSpec.DoubleValue dashProtected, ModConfigSpec.DoubleValue dodgeProtected,
                               ModConfigSpec.DoubleValue dodgeRest, ModConfigSpec.DoubleValue dashRest,
                               ModConfigSpec.DoubleValue dashBlocks, ModConfigSpec.DoubleValue slantBlocks, ModConfigSpec.DoubleValue asideBlocks, ModConfigSpec.DoubleValue backBlocks,
                               ModConfigSpec.DoubleValue answerStun, ModConfigSpec.DoubleValue answerPush) {}

    // ---- special moves of the fighting styles (build plan block 3; not in the design doc) ----
    /** Push and what it does to a block, for every blow; a move that is put aside ({@link PutAside}) has its start values and no line here. Read them through {@link #specialPush} and the methods beside it. The damage is in {@link #DAMAGE}. */
    private static final Map<SpecialHit, ModConfigSpec.DoubleValue> SPECIAL_PUSH = new EnumMap<>(SpecialHit.class);
    /** Only for a blow that throws its target up. */
    private static final Map<SpecialHit, ModConfigSpec.DoubleValue> SPECIAL_LIFT = new EnumMap<>(SpecialHit.class);
    private static final Map<SpecialHit, ModConfigSpec.DoubleValue> SPECIAL_BLOCK_DAMAGE = new EnumMap<>(SpecialHit.class);
    private static final Map<SpecialHit, ModConfigSpec.BooleanValue> SPECIAL_BREAKS_BLOCK = new EnumMap<>(SpecialHit.class);
    /** How long the phases of every special last. Read them through {@link #specialLengths} and {@link #specialAttackBlocks}. */
    private static final Map<SpecialPhases, PhaseKeys> SPECIAL_PHASES = new EnumMap<>(SpecialPhases.class);

    /** The config values of one special's phases. Null: the endlags of a movement that cannot fail, attackBlocks for a move that is no dash, and goesOn for one after which all comes at once. */
    private record PhaseKeys(ModConfigSpec.DoubleValue windUp, ModConfigSpec.DoubleValue attack,
                             ModConfigSpec.DoubleValue afterHit, @Nullable ModConfigSpec.DoubleValue afterBlock,
                             @Nullable ModConfigSpec.DoubleValue afterMiss, @Nullable ModConfigSpec.DoubleValue attackBlocks,
                             @Nullable ModConfigSpec.DoubleValue goesOn) {}
    /** Seconds before a special that prolongs a combo or waits for a blow may be used again. Read them through {@link #specialCooldownSeconds}. */
    public static final Map<SpecialMove, ModConfigSpec.DoubleValue> SPECIAL_COOLDOWNS = new EnumMap<>(SpecialMove.class);
    /** Read it through {@link #specialEnergyFrom}. */
    private static final ModConfigSpec.EnumValue<StyleStep> SPECIAL_ENERGY_FROM;
    private static final ModConfigSpec.DoubleValue SPECIAL_RUN_UP_SPEED;
    public static final ModConfigSpec.DoubleValue SPECIAL_WAVE_RADIUS;
    public static final ModConfigSpec.DoubleValue SPECIAL_ELBOW_SAFE_FALL;
    private static final ModConfigSpec.DoubleValue SPECIAL_BROKEN_BLOCK_SECONDS;
    private static final ModConfigSpec.DoubleValue SPECIAL_DROPKICK_BROKEN_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_DROPKICK_BROKEN_PUSH;
    public static final ModConfigSpec.DoubleValue SPECIAL_DROPKICK_CHASE_BLOCKS;
    public static final ModConfigSpec.DoubleValue SPECIAL_HAMMER_RADIUS;
    private static final ModConfigSpec.DoubleValue SPECIAL_HAMMER_CATCH_UP;
    public static final ModConfigSpec.DoubleValue SPECIAL_RARE_STANCE_CHANCE;
    public static final ModConfigSpec.DoubleValue SPECIAL_UPPERCUT_HEIGHT;
    public static final ModConfigSpec.DoubleValue SPECIAL_STOMP_RADIUS;
    public static final ModConfigSpec.DoubleValue SPECIAL_CROWD_SHARE;
    public static final ModConfigSpec.DoubleValue SPECIAL_STOMP_HOP;
    public static final ModConfigSpec.DoubleValue SPECIAL_TOP_RADIUS;
    public static final ModConfigSpec.DoubleValue SPECIAL_LAST_BLOW_REACH;
    public static final ModConfigSpec.DoubleValue SPECIAL_CLOSE_REACH;
    public static final ModConfigSpec.DoubleValue SPECIAL_PUSH_REACH;
    public static final ModConfigSpec.DoubleValue SPECIAL_AXE_RADIUS;
    public static final ModConfigSpec.DoubleValue SPECIAL_AXE_MISS_HURTS;
    public static final ModConfigSpec.DoubleValue SPECIAL_BACK_KICK_STAMINA;
    public static final ModConfigSpec.DoubleValue SPECIAL_FINAL_BLOW_BREAK_OFF_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_FINAL_BLOW_FEINT_SECONDS;
    private static final ModConfigSpec.DoubleValue SPECIAL_RETURN_CATCH_UP;
    public static final ModConfigSpec.DoubleValue SPECIAL_HEADBUTT_CRACK;
    public static final ModConfigSpec.DoubleValue SPECIAL_HEADBUTT_BROKEN_CRACK;
    // What follows a hit of Todo's series (special/FollowUps).
    public static final ModConfigSpec.DoubleValue SPECIAL_FOLLOW_UP_CATCH_UP;
    public static final ModConfigSpec.DoubleValue SPECIAL_POWERHOUSE_STUN_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_SHOVE_WALL_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_SWEEP_REACH;
    public static final ModConfigSpec.DoubleValue SPECIAL_SWEEP_OTHERS_PUSH;
    public static final ModConfigSpec.DoubleValue SPECIAL_BRACE_WAIT_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_BRACE_OPEN_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_ROUND_REACH;
    public static final ModConfigSpec.DoubleValue SPECIAL_AFTER_DODGE_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_AFTER_DODGE_STEP;
    public static final ModConfigSpec.DoubleValue SPECIAL_SHOVE_WALL_WITHIN_SECONDS;
    // A charged blow of Todo on the floor (special/SpecialCharge, special/GroundWave).
    public static final ModConfigSpec.DoubleValue SPECIAL_CHARGED_SPLASH_BLOCKS;
    public static final ModConfigSpec.DoubleValue SPECIAL_CHARGED_WAVE_BLOCKS;
    public static final ModConfigSpec.DoubleValue SPECIAL_CHARGED_WAVE_SECONDS;
    public static final ModConfigSpec.DoubleValue SPECIAL_CHARGED_PUSH_BLOCKS;
    // Mahito's chase. Read them through chaseLimits and chaseCatchUp.
    private static final ModConfigSpec.IntValue SPECIAL_CHASE_LEAPS;
    private static final ModConfigSpec.IntValue SPECIAL_CHASE_LEAPS_UNCHARGED;
    private static final ModConfigSpec.DoubleValue SPECIAL_CHASE_FOCUS_SHARE;
    private static final ModConfigSpec.DoubleValue SPECIAL_CHASE_PAUSE_SECONDS;
    private static final ModConfigSpec.DoubleValue SPECIAL_CHASE_CATCH_UP;
    private static final ModConfigSpec.BooleanValue SPECIAL_CHASE_STEERED;

    // ---- technique ladder gates ----
    public static final ModConfigSpec.IntValue LADDER_CONTROL_SPARK_KILLS;
    public static final ModConfigSpec.IntValue LADDER_CONTROL_COMBAT_MINUTES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LADDER_MASTERY_ADVANCEMENTS;
    public static final ModConfigSpec.BooleanValue LADDER_MASTERY_CURSED_MOB_KILL;
    public static final ModConfigSpec.IntValue LADDER_MASTERY_COMBAT_MINUTES;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> LADDER_MAXIMUM_ADVANCEMENTS;
    public static final ModConfigSpec.IntValue LADDER_MAXIMUM_COMBAT_MINUTES;

    // ---- technique system ----
    public static final ModConfigSpec.IntValue TECHNIQUE_POINT_BUDGET;

    // ---- cursed mobs ----
    public static final ModConfigSpec.DoubleValue CURSED_MOB_CHANCE_WORLD;
    public static final ModConfigSpec.DoubleValue CURSED_MOB_CHANCE_STRUCTURES;
    public static final ModConfigSpec.DoubleValue CURSED_MOB_HEALTH_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue CURSED_MOB_DAMAGE_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue CURSED_MOB_SPEED_MULTIPLIER;
    /** Id of the status effect every Cursed mob carries, or an empty text for none. */
    public static final ModConfigSpec.ConfigValue<String> CURSED_MOB_BUFF_EFFECT;
    /** Level of that effect, counted from 0: 0 = level I, 1 = level II. */
    public static final ModConfigSpec.IntValue CURSED_MOB_BUFF_AMPLIFIER;

    // ---- hints at the future (the author's request of Dec 23; not in the design doc) ----
    public static final ModConfigSpec.BooleanValue HINTS_ENABLED;
    public static final ModConfigSpec.DoubleValue HINTS_LAST_WORDS_CHANCE;

    // ---- awakening (milestone M5; not in the design doc's key list yet) ----
    // reinforcement.fistDamageBonus and reinforcement.fistDamageMultiplier moved into the profiles on 2026-12-25 (DamageKey).
    public static final ModConfigSpec.DoubleValue AWAKENING_HP_FRACTION;

    /** The finished description of the file. The mod constructor registers it with NeoForge. */
    public static final ModConfigSpec SPEC;

    static {
        // push("armor") opens a section, so the next key is written as armor.freePoints; pop()
        // closes it. In the file a section looks like [armor].
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

        builder.push("balance");
        BALANCE_PROFILE = track(builder
            .comment("Which set of balance values the whole world uses: BALANCED (the default) or CANON (close to the anime:",
                "the energy hits harder and comes back faster). The numbers of each, all damage too, are in the section 'profile' below.",
                "Change it in game with /sorcery config. A value from an older file, such as PVE,",
                "is replaced by BALANCED when the file is read.")
            .defineEnum("profile", BalanceProfile.BALANCED));
        builder.pop();

        builder.comment("The numbers of each balance profile. Only the profile named by balance.profile is used.",
            "energyDamage: the damage of the second impacts that one full Focus pays for, added up, before armor.",
            "A step that splits a full Focus over several impacts splits this damage the same way.",
            "The step is the Sorcerer's place on the style ladder (section steps).",
            "damage: the damage of every blow, for each fighting style. A change counts from the next hit.",
            "All of these are calculated first guesses; nobody has measured them in game.").translation(MENU_NAME + "profiles").push("profile");
        for (BalanceProfile profile : BalanceProfile.values()) {
            BalanceProfile.Numbers defaults = profile.defaults();
            builder.push(profile.id());
            PROFILE_KEYS.put(profile, new ProfileKeys(
                track(builder.comment("Energy damage per full Focus at the step Lag (one impact).")
                    .defineInRange("energyDamageLag", defaults.energyLag(), 0.0, 1000.0)),
                track(builder.comment("Energy damage per full Focus at the step Echo (two impacts).")
                    .defineInRange("energyDamageEcho", defaults.energyEcho(), 0.0, 1000.0)),
                track(builder.comment("Energy damage per full Focus at the step Rhythm (three impacts).")
                    .defineInRange("energyDamageRhythm", defaults.energyRhythm(), 0.0, 1000.0)),
                track(builder.comment("Energy damage per full Focus at the step Mastery (four impacts).")
                    .defineInRange("energyDamageMastery", defaults.energyMastery(), 0.0, 1000.0)),
                track(builder.comment("Cursed energy gained per point of damage a melee hit deals.")
                    .defineInRange("ceGainOnHitDealt", defaults.ceGainOnHitDealt(), 0.0, 1000.0)),
                track(builder.comment("Cursed energy gained per point of damage taken. Keep it below ceGainOnHitDealt.")
                    .defineInRange("ceGainOnHitTaken", defaults.ceGainOnHitTaken(), 0.0, 1000.0))));
            damage(builder, profile);
            builder.pop();
        }
        builder.pop();

        builder.comment("Cursed energy weakens in armor heavier than leather.").push("armor");
        ARMOR_FREE_POINTS = track(builder
            .comment("Armor points up to which cursed energy keeps full strength (a full leather set has 7).")
            .defineInRange("freePoints", 7, 0, 30));
        ARMOR_FULL_PENALTY_POINTS = track(builder
            .comment("Armor points at which the penalty is at its maximum (a full diamond set has 20).")
            .defineInRange("fullPenaltyPoints", 20, 1, 30));
        ARMOR_MAX_PENALTY = track(builder
            .comment("Share of cursed energy strength lost at fullPenaltyPoints. 0.70 leaves 30%.")
            .defineInRange("maxPenalty", 0.70, 0.0, 1.0));
        builder.pop();

        builder.comment("Where cursed energy comes from.").push("ce");
        CE_REGEN_OUT_OF_COMBAT = track(builder
            .comment("Cursed energy regenerated per second out of combat, from ce.reserve up to ce.capacity: the slow part.",
                "Slow on purpose, so that leaving a fight or waiting before one to fill the pool is not worth the time.",
                "0.1 = almost 12 minutes from 30 to 100. In a fight nothing regenerates. Playtest value: first guess.")
            .defineInRange("regenOutOfCombat", 0.1, 0.0, 1000.0));
        CE_REGEN_TO_RESERVE = track(builder
            .comment("Cursed energy regenerated per second out of combat while it is below ce.reserve: the fast part.",
                "1.5 = 20 seconds from empty to a reserve of 30. Never slower than ce.regenOutOfCombat.",
                "Not in the design doc; the author's decision of Dec 20. Playtest value: first guess.")
            .defineInRange("regenToReserve", 1.5, 0.0, 1000.0));
        CE_CAPACITY = track(builder
            .comment("The most cursed energy a Sorcerer can hold. 100 is five full Focus charges at the default cost.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("capacity", 100.0, 0.0, 100000.0));
        CE_RESERVE = track(builder
            .comment("The reserve a Cursed Relic gives for good, and every Sorcerer has: out of combat, cursed energy",
                "below this amount comes back fast (ce.regenToReserve); above it only slowly (ce.regenOutOfCombat).",
                "Eating a relic or awakening fills the pool to it once.")
            .defineInRange("reserve", 30.0, 0.0, 100000.0));
        builder.pop();

        builder.comment("The Focus holds energy for a blow. It is measured from 0 (empty) to 1 (full). Since Dec 25 it is earned",
            "in the fight (focus.gain) and no longer charged with a key: chargeSpeedInCombat, chargeSpeedOutOfCombat and",
            "ceCostFull are gone.",
            "Until December 2026 it was called the Buffer and this section was named 'buffer'. An old 'buffer' section",
            "is not read: the game removes it from this file and the numbers here start from the defaults.").push("focus");
        FOCUS_LEAK_PER_SECOND = track(builder
            .comment("Share of a full Focus that leaks away per second. Slow by design. Playtest value: first guess.")
            .defineInRange("leakPerSecond", 0.02, 0.0, 1.0));
        FOCUS_HOLD_SECONDS = track(builder
            .comment("Seconds the Focus keeps its level before it starts to leak (leakPerSecond). Counted from the last gain:",
                "a blow, parry, dodge or block that filled it (focus.gain), the battle-mode stance's charge or a command.",
                "Spending a part of it does not start the time again. 0 = the leak starts at once, as it did until Dec 21.",
                "The author's word of Dec 21: 'I charged it, and I have 20 seconds of grace'. It is the same for every",
                "Sorcerer; whether it should belong to a technique stage instead is open (roadmap question 70).")
            .defineInRange("holdSeconds", 20.0, 0.0, 3600.0));
        FOCUS_BATTLE_MODE_CHARGE = track(builder
            .comment("How full the Focus is made by the stance a Sorcerer takes on entering Epic Fight's battle mode, from 0 to 1.",
                "0.25 = a quarter. It is given at the end of the stance's wind-up (battleModeWindupSeconds) and takes no",
                "cursed energy. With a Focus that holds this much already the stance is only shown, outside a fight: half as",
                "long, half as slow, and the next move ends it. It can be taken again and again by leaving and entering",
                "battle mode. 0 switches the stance off.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: first guess.")
            .defineInRange("battleModeCharge", 0.25, 0.0, 1.0));
        FOCUS_BATTLE_MODE_WINDUP_SECONDS = track(builder
            .comment("Seconds the stance's wind-up lasts after a Sorcerer enters battle mode, before it charges the Focus.",
                "For this time the Sorcerer is slowed by battleModeSlow. Losing health before the end cancels the stance,",
                "with no charge. With bare hands it lasts at least as long as the style's own way into the stance is shown",
                "(the Brawler: 2 seconds, the others about 1.6). 0 = at once, with nothing to see.",
                "Not in the design doc; asked for by the author after the first play-test.",
                "Playtest value: first guess.")
            .defineInRange("battleModeWindupSeconds", 1.5, 0.0, 60.0));
        FOCUS_BATTLE_MODE_SLOW = track(builder
            .comment("Share of the movement speed a Sorcerer loses during the stance's wind-up. 0.8 leaves a fifth of the speed,",
                "1.0 holds the Sorcerer in place, 0 does not slow at all.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: first guess.")
            .defineInRange("battleModeSlow", 0.8, 0.0, 1.0));
        builder.comment("Good fighting fills the Focus (the author's idea of Dec 24 and 25): every good action gives a piece of the bar.",
            "All pieces are shares of a full Focus, 0 to 1. First guesses, not played yet.").push("gain");
        FOCUS_GAIN_BLOW = track(builder
            .comment("A blow of his own that lands and takes health. Once for a swing, however many enemies it meets, and once",
                "for a special. A blow that carried energy itself gives nothing. 0.06 = 6% of the bar.")
            .defineInRange("blow", 0.06, 0.0, 1.0));
        FOCUS_GAIN_PARRY = track(builder
            .comment("A parry of a real opponent's blow, an arrow too. The switch for it is guard.parry.chargesFocus.")
            .defineInRange("parry", 0.15, 0.0, 1.0));
        FOCUS_GAIN_DODGE = track(builder
            .comment("A blow he slipped with a dash or a dodge: it would have hit the place he left. Once for each dodge.")
            .defineInRange("dodge", 0.12, 0.0, 1.0));
        FOCUS_GAIN_BLOCK = track(builder
            .comment("A blow stopped by the raised guard. Only the first blow after the guard went up counts.")
            .defineInRange("block", 0.04, 0.0, 1.0));
        FOCUS_GAIN_WEAPON_SHARE = track(builder
            .comment("The part of 'blow' a blow with a weapon gives. 0.5 = half: the bare hand stays the best carrier.")
            .defineInRange("weaponShare", 0.5, 0.0, 1.0));
        FOCUS_GAIN_MIX_SECONDS = track(builder
            .comment("Seconds for which a blow remembers the last defence, and a defence the last blow. Whoever did both within",
                "this time attacks and defends in turn, and gets more ('mixed').")
            .defineInRange("mixSeconds", 6.0, 0.0, 600.0));
        FOCUS_GAIN_MIXED = track(builder
            .comment("The factor for every piece while he attacks and defends in turn. 2.0 = doubled.")
            .defineInRange("mixed", 2.0, 0.0, 100.0));
        FOCUS_GAIN_DEFENCE_ONLY = track(builder
            .comment("The factor for a parry, dodge or block with no blow of his own before it. 0.25 = a quarter.")
            .defineInRange("defenceOnly", 0.25, 0.0, 100.0));
        FOCUS_GAIN_SPAWNER_MOBS = track(builder
            .comment("true = mobs out of a spawner fill the Focus too. It holds one bar at most and drains, so nobody can store it.",
                "Cursed energy and the steps of the style still get nothing from them.")
            .define("spawnerMobs", true));
        builder.pop();
        builder.pop();

        builder.comment("The energy key (until Dec 25 the Charge key; mouse button 4 by default): it puts the energy of the Focus",
            "into the next blow. Held, every blow gets energy. Specials only from the step special.energyFrom on. Left alone, everything is plain and the Focus stays.").push("energyKey");
        ENERGY_KEY_PRESS_LASTS_SECONDS = track(builder
            .comment("Seconds a short press waits for a blow or special before it goes out. A second press in that time takes it back.",
                "First guess, not played yet.")
            .defineInRange("pressLastsSeconds", 3.0, 0.0, 600.0));
        ENERGY_KEY_TOGGLE = track(builder
            .comment("true = a press turns the energy on and the next press turns it off, with no time limit and no holding:",
                "for a laptop, or for whoever cannot hold a key and click at the same time.")
            .define("toggle", false));
        builder.pop();

        builder.comment("What counts as a real fight. A fight with a mob starts when that mob attacks the player.").push("combat");
        COMBAT_NEAR_RADIUS = track(builder
            .comment("How close, in blocks, a mob the player is fighting must stay. Farther away, the fight with it is over.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("nearRadius", 16.0, 1.0, 128.0));
        COMBAT_MEMORY_SECONDS = track(builder
            .comment("Seconds a fight stays open after the last blow between the player and the mob, in either direction.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("memorySeconds", 10.0, 0.05, 600.0));
        COMBAT_LINGER_AFTER_KILL_SECONDS = track(builder
            .comment("Seconds the player stays in combat after a mob they were fighting has died, so that a kill in the middle",
                "of a group does not end combat at once. Until then combat ended on the very tick of the kill.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: his number.")
            .defineInRange("lingerAfterKillSeconds", 10.0, 0.0, 600.0));
        COMBAT_THREAT_RADIUS = track(builder
            .comment("After the last fight is over, the player stays in combat for as long as a mob that is after them (it has",
                "the player as its target) is within this many blocks. Such a mob does not start combat, and this time",
                "does not count as combat time for the style ladder. 0 switches it off.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: his number.")
            .defineInRange("threatRadius", 15.0, 0.0, 128.0));
        builder.pop();

        builder.comment("A weapon infused with cursed energy, compared with fists.").push("weapon");
        WEAPON_EXTRA_DURABILITY_LOSS = track(builder
            .comment("Extra durability a weapon loses on a charged hit. Playtest value: first guess.")
            .defineInRange("extraDurabilityLoss", 2, 0, 1000));
        builder.pop();

        builder.comment("CE Guard: when a Sorcerer blocks with Epic Fight's guard, the Focus pays the stamina the block costs.").push("guard");
        builder.comment("A hit in the first moment of a Sorcerer's block is parried: it costs nothing and the attacker staggers.").push("parry");
        GUARD_PARRY_WINDOW_SECONDS = track(builder
            .comment("Seconds after the guard goes up in which a hit is parried. 0.4 is the window of Epic Fight's Parrying skill.",
                "0 switches the parry off. Playtest value.")
            .defineInRange("windowSeconds", 0.4, 0.0, 5.0));
        GUARD_PARRY_REST_SECONDS = track(builder
            .comment("Seconds that must pass since the guard button was last pressed before pressing it parries again.",
                "A parry ends the wait. This is what stops tapping the button over and over. Playtest value.")
            .defineInRange("restSeconds", 0.8, 0.0, 60.0));
        GUARD_PARRY_STUN_SECONDS = track(builder
            .comment("Seconds a parried melee attacker staggers. 0 = no stagger. Playtest value: first guess.",
                "With the hits of Dec 23 a first punch after a parry lands about 0.45 to 0.65 s after it in three styles,",
                "and 0.75 to 0.85 s after it in the style Powerhouse: there only a well-timed punch still finds the attacker staggering.")
            .defineInRange("stunSeconds", 0.8, 0.0, 60.0));
        GUARD_PARRY_PUSH_BLOCKS = track(builder
            .comment("Blocks a parried melee attacker is pushed back, a heavier one than a zombie less far. 0 = no push.",
                "Not when the Punish of bare hands follows by itself (style.punish): that attacker stays in reach. Playtest value: first guess.")
            .defineInRange("pushBlocks", 0.5, 0.0, 20.0));
        GUARD_PARRY_CHARGES_FOCUS = track(builder
            .comment("A parry of a real opponent's hit fills the Focus by the piece focus.gain.parry. It takes no cursed energy",
                "and gives none. Until Dec 25 it moved cursed energy from the pool into the Focus. false = it fills nothing.")
            .define("chargesFocus", true));
        builder.pop();
        builder.push("shots");
        GUARD_SHOTS_WAVED_ASIDE = track(builder
            .comment("With bare hands a block stops arrows, tridents, fireballs and the like too, for stamina like a blow. They fly off to the side.",
                "false = only a parry stops them, and they bounce back or break as in Epic Fight.")
            .define("wavedAside", true));
        GUARD_SHOTS_PARRY_DODGES = track(builder
            .comment("Base and Brawler parry such a shot with a dodge aside of their own, for no stamina and without a rest.",
                "false = they stay where they are and wave it aside.")
            .define("parryDodges", true));
        builder.pop();
        builder.push("feat");
        GUARD_FEAT_HP_FRACTION = track(builder
            .comment("CE Guard feat: survive, while blocking, a hit worth more than this share of your max health.")
            .defineInRange("hpFraction", 0.5, 0.0, 1.0));
        builder.pop();
        builder.pop();

        builder.comment("Epic Fight skills a Sorcerer cannot use. A Human has them all, and gets back what was equipped before.").push("skills");
        SKILLS_FORBIDDEN = track(builder
            .comment("Skills a Sorcerer cannot equip, by their ids. The three get around stamina, which is what limits a Sorcerer's defence.",
                "One that was equipped before the Sorcerer path comes back with the Human path. An empty list forbids none.")
            .defineListAllowEmpty("forbidden", List.of("epicfight:forbidden_strength", "epicfight:stamina_pillager", "epicfight:adrenaline_fiend"),
                () -> "epicfight:forbidden_strength", SorceryConfig::isResourceLocation));
        SKILLS_WEAPON_SKILLS = track(builder
            .comment("May a Sorcerer use the special skill of the weapon in the hand? false = no. The weapon's ordinary hits work either way.",
                "Switched on, a weapon that is in the hand already has to be taken into the hand anew.")
            .define("weaponSkills", false));
        builder.pop();

        builder.comment("The hotbar of a Sorcerer.").push("hotbar");
        HOTBAR_EMPTY_SLOT = track(builder
            .comment("true = a Sorcerer has an empty slot right of the ninth. It never holds an item, so the hands stay bare whatever he picks up.",
                "Reached with the mouse wheel or the key 0. Switch it off if another mod changes the hotbar and the two do not get along.")
            .define("emptySlot", true));
        HOTBAR_FISTS_IN_BATTLE = track(builder
            .comment("true = when a Sorcerer enters battle mode, the hand goes to the empty slot by itself, and back when battle mode ends.",
                "Before the step Rhythm it leaves a weapon too. From Rhythm on a weapon stays in the hand, an axe as well; a pickaxe, a shovel and a hoe are tools,",
                "unless Epic Fight's settings list them as combat items.",
                "Needs emptySlot.")
            .define("fistsInBattle", true));
        builder.pop();

        builder.comment("Divergent Fist, the bare-hand style of a Sorcerer: a second impact of cursed energy a moment after the fist lands.").push("divergent");
        DIVERGENT_DELAY_SECONDS = track(builder
            .comment("Divergent Fist: seconds between the fist landing and the second impact. 1.0 s is 20 game ticks.",
                "The author's word of Dec 21: 'a second or some short time after the hit'. The design doc's 0.3 s fell",
                "together with the punch in play, because a punch stuns for about that long by itself.",
                "The key was delaySeconds until then; the new name makes an old config file take the new default.")
            .defineInRange("impactDelaySeconds", 1.0, 0.05, 10.0));
        DIVERGENT_STUN_SECONDS = track(builder
            .comment("Seconds the second impact stuns its target (an Epic Fight short stun). 0 = no stun.",
                "The stun is what the second impact is for (the author, Dec 21). 0.8 s is about as long as Epic Fight's own",
                "long stun, so it can be told from a punch's flinch. Not in the design doc. Playtest value: second guess.",
                "The key was stunSeconds (0.6) until Dec 21; the new name makes an old config file take the new default.")
            .defineInRange("impactStunSeconds", 0.8, 0.0, 5.0));
        builder.pop();

        builder.comment("The style ladder: how well a Sorcerer knows the bare-hand style. Four steps: Lag, Echo, Rhythm, Mastery.",
            "Every Sorcerer starts at Lag and every move works from Lag. A higher step splits one full Focus into more",
            "second impacts, and the energy of the whole Focus grows with the step (profile.<name>.energy<Step>).",
            "The price of one punch is 1 divided by the impacts of the step. With less in the Focus, the punch takes nothing.",
            "A punch sends its energy only with the energy key (section energyKey); without it the punch is plain.",
            "The progress is one for all fighting styles, and only a real fight counts (section combat).",
            "All of these are first guesses of the plan of 2026-12-21; nobody has measured them in game.").push("steps");
        STEPS_LAG_MIN_FOCUS = track(builder
            .comment("Lag: how full the Focus must be for a punch to carry energy (1.0 = completely full). The punch then takes",
                "all that is there. 0.9 leaves a few seconds of the Focus's leak once its hold (focus.holdSeconds) is over.",
                "It only matters while Lag holds one impact per Focus. This was divergent.sparkMinFocus until 2026-12-22.")
            .defineInRange("lagMinFocus", 0.9, 0.01, 1.0));
        STEPS_IMPACTS_LAG = track(builder
            .comment("Lag: second impacts one full Focus holds. 1 = a punch takes the whole Focus.")
            .defineInRange("impactsLag", 1, 1, 10));
        STEPS_IMPACTS_ECHO = track(builder
            .comment("Echo: second impacts one full Focus holds. 2 = a punch takes half of it, and two stuns can overlap.")
            .defineInRange("impactsEcho", 2, 1, 10));
        STEPS_IMPACTS_RHYTHM = track(builder
            .comment("Rhythm: second impacts one full Focus holds.")
            .defineInRange("impactsRhythm", 3, 1, 10));
        STEPS_IMPACTS_MASTERY = track(builder
            .comment("Mastery: second impacts one full Focus holds.")
            .defineInRange("impactsMastery", 4, 1, 10));
        STEPS_ECHO_KILLS = track(builder
            .comment("Echo opens after this many kills by the second impact, counted at Lag.")
            .defineInRange("echoKills", 10, 1, 10000));
        STEPS_RHYTHM_KILLS_PER_SPECIAL = track(builder
            .comment("Rhythm opens at Echo after this many kills with each special of the style: with five specials and 3,",
                "that is 15 kills. Each special has its own count; more kills with one do not help another, and no count",
                "goes back.")
            .defineInRange("rhythmKillsPerSpecial", 3, 1, 1000));
        STEPS_RHYTHM_KILL_SECONDS = track(builder
            .comment("An enemy who dies within this many seconds after a special hit him counts as killed by it, whatever he",
                "died of: a fall after a push is that push's kill. The newest special that hit him gets it. 0 = only who",
                "dies of the blow itself.")
            .defineInRange("rhythmKillSeconds", 5.0, 0.0, 60.0));
        STEPS_MASTERY_CLEAN_KILLS = track(builder
            .comment("Mastery opens after this many clean kills of a Cursed mob at Rhythm: the Sorcerer kills it with the bare",
                "hands or their second impact and loses no health to anything from the mob's first attack to the kill.")
            .defineInRange("masteryCleanKills", 1, 1, 1000));
        STEPS_COMBAT_MINUTES = track(builder
            .comment("The second way to each step: this many minutes of real combat at the step before it. 0 = this way is off.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();

        builder.comment("An enemy is held in a stun while the answer to him runs: after his blow was blocked or parried, and between",
            "the punches of a series. It always ends by itself, also when the answer is broken off or never comes.",
            "How long a parry holds is guard.parry.stunSeconds, the last hit of a series style.<name>.finisherStunSeconds.",
            "All numbers are first guesses for the playtest.").push("hold");
        HOLD_AFTER_BLOCK_SECONDS = track(builder
            .comment("Seconds a mob is held after a plain block, the time to begin an answer. Keep it below the parry's. 0 = off.")
            .defineInRange("afterBlockSeconds", 0.6, 0.0, 5.0));
        HOLD_AFTER_HIT_SECONDS = track(builder
            .comment("Seconds a bare-hand punch holds a mob; the last hit of a series at least as long. It covers the pause in which",
                "the player chooses the next punch or a special (style.hitPauseSeconds): keep it 0.3 above that number.",
                "An attack in the air holds 0.2 longer, because its pause begins with the landing.",
                "0 = Epic Fight's own flinch, about 0.15.")
            .defineInRange("afterHitSeconds", 0.8, 0.0, 5.0));
        HOLD_LONGEST_ATTACK_SECONDS = track(builder
            .comment("An attack begun while he is held holds him until it lands, but no longer than this many seconds. 0 = attacks do not prolong.",
                "A hold by a block, a parry or the blow that answers one goes on only for the next hit of the series and for a counter.",
                "Final Blow, the slowest special, lands 2.2 after the press.")
            .defineInRange("longestAnswerSeconds", 2.3, 0.0, 5.0));
        HOLD_MOST_IN_A_ROW_SECONDS = track(builder
            .comment("After this many seconds of being held he gets his turn, whatever the player does: in that turn no second impact and",
                "no other stun of the mod reaches him, but he can be thrown down. Three slow punches of the Powerhouse",
                "with the whole pause after each, and then a special, take about 4.4.")
            .defineInRange("mostInARowSeconds", 6.0, 0.5, 30.0));
        HOLD_TURN_SECONDS = track(builder
            .comment("His turn: for so many seconds nothing in this section holds the mob, after the last hit of a series, a special or the limit above.",
                "Bare-hand punches still hurt him then but do not hold him. It ends early when his own blow arrives.")
            .defineInRange("turnSeconds", 1.2, 0.3, 30.0));
        builder.pop();

        builder.comment("Bare-hand fighting styles of a Sorcerer: /sorcery style <base|brawler|powerhouse|trickster>.",
            "All damage of the styles is in the balance profile: profile.<name>.damage.",
            "attackSpeed: how fast the bare hands swing (only clips that follow attack speed change); 1.0 changes nothing.",
            "  The style 'divergent' is the baseline and has none.",
            "Every style, 'divergent' too, also sets what the LAST hit of its ground combo does to the target:",
            "finisherStunSeconds: how long the target can do nothing after that hit, at least hold.afterHitSeconds. 0 = the style sets no stun and the",
            "  clip's own Epic Fight stun stays (for a punch that is hold.afterHitSeconds).",
            "finisherKnockbackBlocks: how far that hit pushes the target away, in blocks, on flat ordinary ground and for a",
            "  target as heavy as a zombie. Lighter targets go further, heavier ones less far, and knockback resistance",
            "  shortens it, as with every Epic Fight push. Epic Fight has no push distance of its own, only a push strength;",
            "  the mod works the strength out from this distance (calculated from vanilla's ground friction, not measured).",
            "  The push comes with the stun: a target that cannot be stunned is not pushed either. 0 = no push.",
            "All numbers are first guesses for the playtest, and what each style means is the author's to change.",
            "The finisher numbers were proposed to the author on 2026-12-21 and are not confirmed by him.").push("style");
        STYLE_HIT_PAUSE_SECONDS = track(builder.comment("The pause after every ordinary hit and after a special that hit, in seconds: the fighter stands in the struck pose while the player decides.",
            "In it the next hit, a special, a dodge, a block, a jump and crouching start at once; walking waits until it is over. After the last hit of a series seriesEndlagSeconds comes first.",
            "It is not an endlag, the punishment for a special that missed. 0 = the arm comes back as soon as the next hit may start; a special and a sprint hit still stand for half a second.")
            .defineInRange("hitPauseSeconds", 0.5, 0.0, BlowPauseRules.LONGEST));
        STYLE_HITS_DOWN_TO = track(builder.comment("Every hit and special of the bare hands reaches down to so many blocks above the floor, as wide and as far as drawn: a slime or a silverfish",
            "in front of the fighter is met without a look down. 2 = as drawn, and most blows go over whoever is lower than a block.")
            .defineInRange("hitsReachDownToBlocks", 0.1, 0.0, 2.0));
        STYLE_HIT_BOX_TIMES = track(builder.comment("Size of the hit boxes of the ordinary hits of all four styles, on the ground, out of a run and in the air, and of the blows after a block, a parry or a dodge.",
            "1.0 = as drawn. Larger, a hit also meets who stands a little beside the fist; behind the fighter it never meets more than at 1.0. Of the specials only the Powerhouse's Lariat follows it.",
            "The Zone and all others have areas of their own.")
            .defineInRange("hitBoxTimes", 1.0, 0.75, 1.5));
        STYLE_LIGHT_FLY_TIMES = track(builder.comment("Nobody whom a blow throws flies more than so many times as far as a zombie, however light he is: slimes, silverfish, chickens.",
            "Epic Fight alone sends the smallest slime twenty times as far. A blow after which the attack goes on throws nobody further than a zombie.")
            .defineInRange("lightFliesAtMostTimes", 1.5, 1.0, 20.0));
        STYLE_KILLING_BLOW_TIMES = track(builder.comment("An enemy who dies of the closing blow of a special, or of the last hit of a series, flies so many times as far as that blow",
            "throws a living one, and falls: one to two blocks at least, eight at most. Nothing changes for a living enemy. 0 = he falls where he stands.")
            .defineInRange("killingBlowThrowsTimes", 1.5, 0.0, 5.0));
        STYLE_SERIES_ENDLAG_SECONDS = track(builder.comment("What the last hit of a series costs, in seconds: so long the fighter stands in the struck pose and can do nothing, whether it landed or not.",
            "Only the special that follows a last hit that landed may come sooner. It is the first part of the pause above and is not added to it. 0 = none.",
            "An enemy who was hit is held for at least hold.afterHitSeconds. Up to about 0.45 the fighter is free again before that is over.")
            .defineInRange("seriesEndlagSeconds", 0.4, 0.0, BlowPauseRules.LONGEST));
        STYLE_SERIES_GESTURE = track(builder.comment("After the last hit of a series, when the player presses nothing: a short gesture of the fighting style (the Brawler hops twice, the Powerhouse rolls his shoulders).",
            "Every key and every blow breaks it off at once. It is only drawn. false = he goes straight back to his stance.")
            .define("seriesGesture", true));
        builder.comment("What a fighter with bare hands does when the player lets him stand. It is only drawn; a step, a blow or a key breaks it off at once.").push("idle");
        STYLE_IDLE_SCENES = track(builder.comment("A habit of the style now and then, and another way of standing for a player who is away: arms folded, hands on the belt.",
            "false = he stays in his stance for as long as he stands.")
            .define("scenes", true));
        STYLE_IDLE_VARIATION_ROUND = track(builder.comment("Which round of the stance is a habit of the style; it is this one or the next. A round lasts five to six seconds.")
            .defineInRange("variationRound", 4, 1, 100));
        STYLE_IDLE_AFK_SECONDS = track(builder.comment("How long a fighter stands before he puts his guard away, in seconds. He finishes the round of his stance first.",
            "Looking round counts as being there and begins the wait anew.")
            .defineInRange("afkSeconds", 30.0, 1.0, 3600.0));
        STYLE_IDLE_AFK_SCENE_ROUND = track(builder.comment("While he is away: which round of that stance is a small scene, like kicking the ground; it is this one or the next. A round lasts six to eight seconds.")
            .defineInRange("afkSceneRound", 3, 1, 100));
        STYLE_IDLE_ENEMY_BLOCKS = track(builder.comment("With an enemy this near, in blocks, he stays in his guard. One who is after somebody counts from twice as far.")
            .defineInRange("enemyBlocks", 12.0, 0.0, 64.0));
        STYLE_IDLE_LOOK_DEGREES = track(builder.comment("How far the player has to turn his view before it counts as looking round, in degrees.")
            .defineInRange("lookDegrees", 30.0, 1.0, 180.0));
        builder.pop();
        STYLE_CHANGE_RELICS = track(builder.comment("Cursed Relics that a change of the fighting style in the book uses up. The first choice, at the step Rhythm, is free.",
            "0 = a change costs nothing and is always open.")
            .defineInRange("changeRelics", 1, 0, 64));
        STYLE_DODGE_REST_TIMES = track(builder.comment("Multiplier on the rest of every dash and every dodge of every style, 'dashBackAfterSeconds' and 'dodgeBackAfterSeconds' there. 1.0 = as written there.",
            "The next dash or dodge has it. The test menu on F7 sets it, 'Dodge rest' on the tab Config.")
            .defineInRange("dodgeRestTimes", 1.0, 0.0, 10.0));
        STYLE_ANSWER_SECONDS = track(builder.comment("How long the style's counter is open, in seconds: after a parry on the special key, after a blow that was dodged on the attack key. 0 = no counter.",
            "Every style has a section 'defense': its block, its dash and its dodge on Epic Fight's dodge key, and what the counter does.")
            .defineInRange("answerSeconds", 1.0, 0.0, 5.0));
        STYLE_BLOCK_ANSWER_SECONDS = track(builder.comment("How long after a blocked blow a key counts with the block key still held, in seconds: the attack key is the Punish, the special key the Zone.",
            "It counts from when the player hears the blow. A key pressed before it is worth nothing. 0 = neither of the two.")
            .defineInRange("answerAfterBlockSeconds", 0.4, 0.0, 1.0));
        builder.comment("The Punish: the attack key with the block key still held, after a blocked blow. A quick light blow, and the guard stays up.",
            "The same for every style. Its damage stands with the other blows, 'punish'.").push("punish");
        STYLE_PUNISH_REACH = track(builder.comment("Blocks from him to the edge of the enemy's body. It meets one enemy, the nearest in front of him.")
            .defineInRange("punishReach", 2.0, 0.0, 10.0));
        STYLE_PUNISH_FLINCH_SECONDS = track(builder.comment("Seconds the enemy flinches. A longer stun he is in already stays.")
            .defineInRange("punishFlinchSeconds", 0.4, 0.0, 5.0));
        STYLE_PUNISH_PARRY_STUN_SECONDS = track(builder.comment("Seconds the enemy is stunned by the Punish that follows a parry by itself. It ends the longer stagger of the parry.",
            "Only the next hit of the series and the counter hold him until they land. Every special finds him free again.")
            .defineInRange("punishStunAfterParrySeconds", 0.3, 0.0, 5.0));
        STYLE_PUNISH_STAMINA = track(builder.comment("Stamina it costs, besides what the blocked blow has cost. A full bar is 15. Not for the one that follows a parry.")
            .defineInRange("punishStamina", 0.0, 0.0, 100.0));
        STYLE_PUNISH_AFTER_PARRY = track(builder.comment("Does a parry with bare hands play the Punish by itself, at whoever struck, if he is that near? Also after a mere tap of the block key. Anything else he does comes in its place.")
            .define("punishAfterParry", true));
        builder.pop();
        builder.comment("The Zone: the special key after a blocked blow, with the block key still held. A small sweep for everybody close around him, and room to get away.",
            "The same for every style. Until it lands, blows hurt him but do not break it off. Its damage stands with the other blows, 'zone'. Not the Zone after a Black Flash.").push("guardZone");
        STYLE_ZONE_REACH = track(builder.comment("Blocks from him to the edge of an enemy's body.")
            .defineInRange("zoneReach", 2.0, 0.0, 10.0));
        STYLE_ZONE_DEGREES = track(builder.comment("How far round it goes, in degrees: 180 = the half in front of him, 360 = all round.")
            .defineInRange("zoneDegrees", 360.0, 0.0, 360.0));
        STYLE_ZONE_STUN_SECONDS = track(builder.comment("Seconds everybody it meets is stunned; slimes stand still for as long.")
            .defineInRange("zoneStunSeconds", 0.5, 0.0, 5.0));
        STYLE_ZONE_PUSH_BLOCKS = track(builder.comment("How far it pushes them away from him, in blocks. Slimes stay where they are.")
            .defineInRange("zonePushBlocks", 1.0, 0.0, 10.0));
        STYLE_ZONE_REST_SECONDS = track(builder.comment("Seconds from one Zone to the next. In between the special key does nothing in the block, and the guard stays up. The Punish never rests.")
            .defineInRange("zoneRestSeconds", 3.0, 0.0, 60.0));
        builder.pop();
        builder.comment("The hit out of a sprint, the same for every style: it closes the distance and opens no series at once.",
            "Its wind-up and its distance belong to each style, section 'sprint' there.").push("sprint");
        STYLE_SPRINT_NEXT_HIT_SECONDS = track(builder.comment("Seconds after the contact until the next hit, a special or a step. A dodge, a block and the leap after a knee of the Trickster that landed may come sooner.")
            .defineInRange("nextHitSeconds", 0.45, 0.0, BlowPauseRules.LONGEST));
        builder.pop();
        builder.comment("Base, the default style: holds its ground. A middling stun, and a side kick that pushes the enemy out of reach.").push("divergent");
        STYLE_DIVERGENT_FINISHER_STUN = track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.6, 0.0, 5.0));
        STYLE_DIVERGENT_FINISHER_KNOCKBACK = track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 2.5, 0.0, 10.0));
        STYLE_DIVERGENT_DODGE_WALKS_FROM = track(builder.comment("Seconds from the start of a dodge until a held movement key moves him again: until then he gathers himself, and that is seen.",
                "A hit, a special, a block, a jump and another dodge do not wait for it. 0 = he walks on as soon as he is free, after about 0.36.")
            .defineInRange("dodgeWalksFromSeconds", 0.56, 0.0, 1.0));
        sprint(builder, FightingStyle.DIVERGENT, 0.65, 4.05);
        defense(builder, FightingStyle.DIVERGENT);
        builder.pop();
        builder.comment("Brawler: close-range pressure. Faster hits, each a little weaker. The last hit barely moves the target, so the next combo can start at once.").push("itadori");
        STYLE_ITADORI_ATTACK_SPEED = track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 1.15, 0.1, 10.0));
        STYLE_ITADORI_FINISHER_STUN = track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.5, 0.0, 5.0));
        STYLE_ITADORI_FINISHER_KNOCKBACK = track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 0.2, 0.0, 10.0));
        STYLE_ITADORI_HIT_STOP = track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 0.8, 0.0, 5.0));
        STYLE_ITADORI_SIDE_DODGES = track(builder.comment("How many dodges he has. The one back counts too. Each one that he uses comes back after defense.dodgeBackAfterSeconds, one after the other.")
            .defineInRange("sideDodges", 2, 1, 5));
        STYLE_ITADORI_DASH_CRACK_BLOCKS = track(builder.comment("The dash breaks the floor under the foot that pushes him off: how many blocks, the more the deeper. They close again. 0 = none.",
                "Only a picture: it hurts nobody and breaks no block.")
            .defineInRange("dashCrackBlocks", 6, 0, 9));
        sprint(builder, FightingStyle.STEP_IN, 0.65, 4.05);
        defense(builder, FightingStyle.STEP_IN);
        builder.pop();
        builder.comment("Powerhouse: heavy hits. Slower, each one stronger. The last hit stuns longest and sends the target flying.").push("todo");
        STYLE_TODO_ATTACK_SPEED = track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 0.85, 0.1, 10.0));
        STYLE_TODO_FINISHER_STUN = track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 1.0, 0.0, 5.0));
        STYLE_TODO_FINISHER_KNOCKBACK = track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 3.0, 0.0, 10.0));
        STYLE_TODO_HIT_STOP = track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 1.3, 0.0, 5.0));
        STYLE_TODO_SERIES_HIT_STOP = track(builder.comment("The same for the first three hits of his series, in place of the number above: his fist goes through the enemy, and the picture stops while it is in him.",
                "2.6 = 0.13 seconds.")
            .defineInRange("seriesHitStop", 2.6, 0.0, 10.0));
        STYLE_TODO_LAST_HOLD = track(builder.comment("And how many seconds the picture is held at the last one at least. Never longer than at a special.")
            .defineInRange("lastHoldSeconds", 0.23, 0.0, 1.0));
        STYLE_TODO_SPLASH_RADIUS = track(builder.comment("The last hit of the ground combo and the attack in the air crack the floor: how many blocks around the fist.",
                "From 1.5 on it is loud and dusty. 0 = no splash and no cracks.")
            .defineInRange("splashRadius", 1.4, 0.0, 8.0));
        STYLE_TODO_SHOVE_BLOCKS = track(builder.comment("After a blocked blow he shoves away whoever stands close in front: how many blocks. 0 = no shove.")
            .defineInRange("shoveBlocks", 1.2, 0.0, 10.0));
        STYLE_TODO_SHOVE_REST_SECONDS = track(builder.comment("Seconds in which the same enemy is not shoved again, by the block or by the dash.")
            .defineInRange("shoveRestSeconds", 2.0, 0.0, 60.0));
        STYLE_TODO_BARGE_BLOCKS = track(builder.comment("His dash pushes whoever stands in its way aside: how many blocks. 0 = no push.")
            .defineInRange("bargeBlocks", 1.5, 0.0, 10.0));
        builder.comment("His hit out of a sprint has three stages: the ram, which throws; if that meets nobody he drags himself on for half a second and",
            "can still meet somebody, late and weakly; and if that meets nobody either he rolls over his shoulder and lies open.").push("ram");
        STYLE_TODO_RAM_BLOCK_DAMAGE = track(builder.comment("What the ram costs whoever blocks it: as many times what blocking an ordinary punch costs.")
            .defineInRange("blockDamage", 3.0, 0.0, 20.0));
        STYLE_TODO_RAM_LATE_BLOCK_DAMAGE = track(builder.comment("The same when it meets him late.")
            .defineInRange("lateBlockDamage", 1.2, 0.0, 20.0));
        STYLE_TODO_RAM_LATE_PUSH_BLOCKS = track(builder.comment("How many blocks a late one pushes him away. He keeps his feet, and is stunned until the Powerhouse can move again himself.")
            .defineInRange("latePushBlocks", 1.3, 0.0, 10.0));
        builder.pop();
        STYLE_TODO_RAM_MISS_SECONDS = track(builder.comment("His hit out of a sprint met nobody, not even late: he rolls over his shoulder and can do nothing for so many seconds.",
                "0 = no roll, and no second try before it: he stops in the pose of the blow as after a hit.")
            .defineInRange("ramMissSeconds", 1.02, 0.0, BlowPauseRules.LONGEST));
        sprint(builder, FightingStyle.BRACED, 0.45, 3.0);
        defense(builder, FightingStyle.BRACED);
        builder.pop();
        builder.comment("Trickster: the second impact first. Weaker fists, a stronger second impact. The last hit sends the target back two blocks",
            "and leaves it standing, so that a leap can follow (special.chase).").push("mahito");
        STYLE_MAHITO_ATTACK_SPEED = track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 1.0, 0.1, 10.0));
        STYLE_MAHITO_FINISHER_STUN = track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.8, 0.0, 5.0));
        STYLE_MAHITO_FINISHER_KNOCKBACK = track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 2.0, 0.0, 10.0));
        STYLE_MAHITO_HIT_STOP = track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 1.0, 0.0, 5.0));
        STYLE_MAHITO_GIVE_WAY_BLOCKS = track(builder.comment("How many blocks a blocked blow takes him back. 0 = he stands.")
            .defineInRange("giveWayBlocks", 0.9, 0.0, 10.0));
        STYLE_MAHITO_RUN_DOWN_SECONDS = track(builder.comment("His dash forward runs through enemies no higher than the belt, like slimes that are not big: for so many seconds they can do nothing.",
                "No damage. 0 = they stop him like anybody else.")
            .defineInRange("runDownSeconds", 0.8, 0.0, 5.0));
        builder.comment("The dodge key again, with a direction held, right after a dash or dodge: a second dash, a cartwheel aside,",
            "or back over the hands.").push("secondDodge");
        STYLE_MAHITO_SECOND_WINDOW = track(builder.comment("Seconds after he is free again in which the next dash or dodge is the second of a pair. 0 = there is none.")
            .defineInRange("secondWindowSeconds", 0.35, 0.0, 3.0));
        STYLE_MAHITO_SECOND_STAMINA = track(builder.comment("Multiplier on the stamina of the second one. With less stamina than that it does not begin.")
            .defineInRange("secondStamina", 1.5, 0.0, 10.0));
        STYLE_MAHITO_SECOND_OPEN = track(builder.comment("Seconds at the start of the second one in which he can still be hit. After that he is protected until defense.dodgeProtectedSeconds, or dashProtectedSeconds, are over.")
            .defineInRange("secondOpenSeconds", 0.10, 0.0, 2.0));
        STYLE_MAHITO_SECOND_BLOCKS.put(DefenseMove.DASH, track(builder.comment("How many blocks the second dash goes. The start value of these three is what the move was drawn with.")
            .defineInRange("secondDashBlocks", 3.6, 0.5, 8.0)));
        ModConfigSpec.DoubleValue aside = track(builder.comment("How many blocks the cartwheel goes.").defineInRange("secondAsideBlocks", 2.3, 0.2, 6.0));
        STYLE_MAHITO_SECOND_BLOCKS.put(DefenseMove.LEFT, aside);
        STYLE_MAHITO_SECOND_BLOCKS.put(DefenseMove.RIGHT, aside);
        STYLE_MAHITO_SECOND_BLOCKS.put(DefenseMove.BACK, track(builder.comment("How many blocks he goes back over the hands.")
            .defineInRange("secondBackBlocks", 2.8, 0.2, 6.0)));
        builder.pop();
        sprint(builder, FightingStyle.FOLDING, 0.65, 4.05);
        defense(builder, FightingStyle.FOLDING);
        builder.pop();
        builder.pop();

        builder.comment("Hit-stop: when a hit lands, the picture of both fighters stands still for a moment and then catches up.",
            "The heavier the hit, the longer it stands. Only the picture stops: damage, stuns, the second impact's delay",
            "and the moment the next punch can start stay as they are. 0 seconds switches one kind of hit off.",
            "One picture at 60 pictures a second is 0.017 seconds. All numbers are first guesses for the playtest.").push("hitStop");
        HIT_STOP_ENABLED = track(builder.comment("Hit-stop on or off.").define("enabled", true));
        HIT_STOP_STRENGTH = track(builder
            .comment("Multiplier on every hit-stop at once: 0.5 = half as long, 2.0 = twice as long. No hold is longer than 1 second.")
            .defineInRange("strength", 1.0, 0.0, 5.0));
        hitStopSeconds(builder, HitKind.TAKEN, "takenSeconds", 0.05, "A mob's blow reaches the player.");
        hitStopSeconds(builder, HitKind.COMBO, "comboSeconds", 0.05, "A hit of the ground combo before its last one: a tick you hardly notice.");
        // The keys of a set are not called "...HoldSeconds": the file of a player who has started the build of Dec 26 with the long set would keep that one.
        hitStopSeconds(builder, HitKind.SPRINT, "sprintFreezeSeconds", HitStopSet.START.seconds(HitKind.SPRINT), "The attack out of a sprint.");
        hitStopSeconds(builder, HitKind.AIR, "airFreezeSeconds", HitStopSet.START.seconds(HitKind.AIR), "The attack in the air.");
        hitStopSeconds(builder, HitKind.LAST, "lastHitFreezeSeconds", HitStopSet.START.seconds(HitKind.LAST), "The last hit of the ground combo, and the skill of an Epic Fight weapon.");
        HIT_STOP_CHARGED_EXTRA = track(builder
            .comment("Seconds added to a hit that spends Focus: a punch that sends a second impact, or a charged weapon hit.")
            .defineInRange("chargedExtraSeconds", 0.04, 0.0, 1.0));
        hitStopSeconds(builder, HitKind.SECOND_IMPACT, "secondImpactSeconds", 0.15, "The second impact of Divergent Fist. Only the target is held.");
        hitStopSeconds(builder, HitKind.SPECIAL, "specialFreezeSeconds", HitStopSet.START.seconds(HitKind.SPECIAL), "The last blow of a special move. The style's hitStopStrength does not count for any special.",
            "The Trickster's leaps and Side Sweep, which meet one enemy after the other, count as an attack out of a sprint.");
        hitStopSeconds(builder, HitKind.HEAVY, "heavyFreezeSeconds", HitStopSet.START.seconds(HitKind.HEAVY), "A special that puts all its weight into one blow: the kick of the slide, the Air Kick, the last blow of Counter Barrage and many more.",
            "Here not only the picture waits: the attacker goes on, and the enemy flies away, when it is over.");
        hitStopSeconds(builder, HitKind.HEAVIEST, "heaviestFreezeSeconds", HitStopSet.START.seconds(HitKind.HEAVIEST), "The same for the strongest blow of all, Final Blow.");
        builder.pop();

        builder.comment("The special moves of the bare-hand fighting styles, one part for each blow.",
            "Their damage is in the balance profile: profile.<name>.damage.",
            "pushBlocks: how far a zombie-weight target slides over flat ground.",
            "All of these are calculated first guesses; nobody has measured them in game.").push("special");
        SPECIAL_ENERGY_FROM = track(builder
            .comment("The step of the style ladder from which specials can carry cursed energy, in every style: LAG, ECHO, RHYTHM or MASTERY.",
                "Before it the energy key strengthens ordinary blows only: a special is plain, takes nothing from the Focus and sends no second",
                "impact, and the Trickster has only his plain leaps (chase.leapsUncharged) and no long rush. The author's rule: MASTERY.")
            .defineEnum("energyFrom", StyleStep.MASTERY));
        for (SpecialHit hit : SpecialHit.values()) {
            if (PutAside.is(hit)) {
                continue;
            }
            builder.push(hit.key());
            SPECIAL_PUSH.put(hit, track(builder.comment("Blocks this blow pushes its target. 0 = no push.")
                .defineInRange("pushBlocks", hit.defaultPush(), 0.0, 20.0)));
            if (hit.defaultLift() > 0.0) {
                SPECIAL_LIFT.put(hit, track(builder.comment("Blocks this blow throws its target up, a heavier one than a zombie less high. 0 = not at all.",
                    "While it flies, the push carries it further than over the floor: nearly twice as far at 0.3 blocks, three to four times at 1.5.",
                    "A fall of more than 3 blocks hurts.")
                    .defineInRange("liftBlocks", hit.defaultLift(), 0.0, 10.0)));
            }
            // Called "blockDamage" and "breaksBlock" until Dec 26, as "twoHandPushReach" was "pushReach": a file from before would keep the numbers of then.
            SPECIAL_BLOCK_DAMAGE.put(hit, track(builder.comment("What a block of this blow costs the blocker, as a multiplier. 1.0 = like a punch.")
                .defineInRange("blockCostsTimes", hit.defaultBlockDamage(), 0.0, 20.0)));
            SPECIAL_BREAKS_BLOCK.put(hit, track(builder.comment("true = this blow goes through a raised guard as if it were not there, a parry included.")
                .define("goesThroughAGuard", hit.breaksBlockByDefault())));
            builder.pop();
        }
        builder.comment("How long the phases of every special last, in real seconds. The clip is played slower or faster to fit.",
            "windUpSeconds: from the press until the attack begins. The enemy can see it coming.",
            "attackSeconds: from there until the blow can hit nobody any more.",
            "endlagHitSeconds, endlagBlockSeconds, endlagMissSeconds: how long he stands open after that. No hit, no dodge, no",
            "  block until it is over. Block and miss are the punishment; it is never shorter than half a second in the struck",
            "  pose and the way back out of it, or than the clip in which he loses his balance. After a hit he has to be on his feet, and then comes the pause",
            "  (style.hitPauseSeconds), in which he is free. He is never free before the held picture of the hit moves again (section hitStop).",
            "goesOnSeconds: only for two moves: after a hit what goes on with the fight comes so soon after the attack, everything else when endlagHitSeconds",
            "  is over. After the Trickster's leap out of a run it is the next leap; after the kick of the Brawler's slide the next hit, a dodge or a block.",
            "attackBlocks: only for the moves out of a sprint: blocks from the take-off to the end of the attack, with nobody in",
            "  the way. In the wind-up before it he runs on at about runUpSpeed, and that comes on top.",
            "First guesses, to be tuned in the game.").push("phases");
        SPECIAL_RUN_UP_SPEED = track(builder.comment("How fast he runs on in the wind-up of a special out of a sprint, in blocks per second. A sprint is 5.6.")
            .defineInRange("runUpSpeed", 5.6, 0.0, 20.0));
        for (SpecialPhases phases : SpecialPhases.values()) {
            if (PutAside.is(phases)) {
                continue;
            }
            builder.push(phases.key());
            Lengths lengths = phases.defaults();
            SPECIAL_PHASES.put(phases, new PhaseKeys(
                seconds(builder, "windUpSeconds", lengths.windUp()),
                seconds(builder, "attackSeconds", lengths.attack()),
                seconds(builder, "endlagHitSeconds", lengths.endlagHit()),
                phases.canFail() ? seconds(builder, "endlagBlockSeconds", lengths.endlagBlock()) : null,
                phases.canFail() ? seconds(builder, "endlagMissSeconds", lengths.endlagMiss()) : null,
                phases.isDash() ? track(builder.defineInRange("attackBlocks", asWritten(phases.defaultAttackBlocks()), 0.5, 20.0)) : null,
                phases.goesOnSeconds() > 0.0F ? seconds(builder, "goesOnSeconds", phases.goesOnSeconds()) : null));
            builder.pop();
        }
        builder.pop();
        builder.comment("Seconds before a special that prolongs a combo or waits for a blow may be used again, for each of these moves its own. It starts",
            "when the move begins, also when the move meets nobody, is blocked or is broken off. Until then the key gives nothing for a move that",
            "prolongs a combo; from standing, and for one that waits for a blow, it gives the special without a direction.",
            "0 = no cooldown. A change counts at once, for a cooldown that is running too.").push("cooldown");
        for (SpecialMove move : SpecialCooldown.MOVES) {
            SPECIAL_COOLDOWNS.put(move, track(builder.defineInRange(cooldownKey(move), SpecialCooldown.DEFAULT_SECONDS, 0.0, 60.0)));
        }
        builder.pop();
        SPECIAL_WAVE_RADIUS = track(builder
            .comment("Blocks from the middle of the Powerhouse's blows on the floor (standing, and the elbow drop) within which their splash reaches enemies.")
            .defineInRange("waveRadius", 3.0, 0.0, 16.0));
        SPECIAL_ELBOW_SAFE_FALL = track(builder
            .comment("Blocks of a fall that do not hurt whoever lands on an enemy with his elbow. What is above that hurts as always,",
                "and with nobody hit all of it does.")
            .defineInRange("elbowSafeFall", 12.0, 0.0, 1000.0));
        SPECIAL_STOMP_RADIUS = track(builder
            .comment("Blocks from the middle of the Trickster's stomp on the floor within which its splash reaches enemies.")
            .defineInRange("stompRadius", 2.5, 0.0, 16.0));
        SPECIAL_STOMP_HOP = track(builder
            .comment("Blocks the Trickster hops up in the air before he drops onto the floor with feet and fists, less under a low ceiling.",
                "That much of the fall does not hurt him, the rest does as always.")
            .defineInRange("stompHopBlocks", 1.5, 0.5, 6.0));
        SPECIAL_TOP_RADIUS = track(builder
            .comment("Blocks from the Trickster to the edge of an enemy's body within which his spinning top reaches. Drawn, his feet go round at 1.0 to 1.2.")
            .defineInRange("topRadius", 1.4, 0.5, 8.0));
        SPECIAL_LAST_BLOW_REACH = track(builder
            .comment("In a special of several blows only the last one kills; the others leave half a heart. When it lands on somebody, everybody else they have left with that",
                "dies of it too, up to so many blocks from the player, if he sees them and they do not block. 0 = only whom the blow itself meets.")
            .defineInRange("lastBlowTakesOthersBlocks", 3.5, 0.0, 16.0));
        SPECIAL_CLOSE_REACH = track(builder
            .comment("Blocks from where the Brawler begins his Liver Blow or his Rising Knee to the edge of an enemy's body in front of him within which it reaches.",
                "With nobody there the key gives no Liver Blow. Both go up to 0.7 further than drawn to be there.")
            .defineInRange("closeReach", 1.5, 0.5, 6.0));
        SPECIAL_PUSH_REACH = track(builder
            .comment("Blocks from Base, when his push with both hands arrives, to the edge of a body in front of him that it still moves. Everybody there is pushed,",
                "and whoever stands right beside him up to four fifths of that away. Drawn, the palms come 0.9 blocks ahead of him.")
            .defineInRange("twoHandPushReach", 1.8, 0.5, 6.0));
        SPECIAL_AXE_RADIUS = track(builder
            .comment("Blocks round the place where the heel of Base's kick in the air comes down within which the floor hurts other enemies.")
            .defineInRange("axeKickRadius", 2.0, 0.0, 16.0));
        SPECIAL_AXE_MISS_HURTS = track(builder
            .comment("Health this kick costs Base when it meets nobody but the floor; 1 is half a heart. It never takes the last half heart.")
            .defineInRange("axeKickMissHurts", 1.0, 0.0, 20.0));
        SPECIAL_BACK_KICK_STAMINA = track(builder
            .comment("Stamina Base's kick to the side costs, as much as his dodge: no blow finds him while he rolls. With less he does not begin it. 0 = free.")
            .defineInRange("backKickStamina", 2.0, 0.0, 100.0));
        SPECIAL_FINAL_BLOW_BREAK_OFF_SECONDS = track(builder
            .comment("The block key breaks the wind-up of the Brawler's Final Blow off until so many seconds before the fist goes.",
                "0 = until it goes. As much as the wind-up lasts (phases.finalBlowWeight.windUpSeconds) = never.")
            .defineInRange("finalBlowBreakOffSeconds", 0.2, 0.0, 10.0));
        SPECIAL_FINAL_BLOW_FEINT_SECONDS = track(builder
            .comment("Seconds in which the Brawler is open after he has broken Final Blow off: he can't block, dodge or strike, and any blow staggers him.",
                "A block key that is still down raises the guard after it. 0 = he blocks at once.")
            .defineInRange("finalBlowFeintSeconds", 0.4, 0.0, 3.0));
        SPECIAL_RETURN_CATCH_UP = track(builder
            .comment("Blocks the first step of Base's Return Blow goes further than drawn, to reach an enemy whom the hit before has pushed away.",
                "After the last hit of the series, which pushes 2.5 blocks, it takes about 2.")
            .defineInRange("returnCatchUpBlocks", 2.0, 0.0, 5.0));
        SPECIAL_CROWD_SHARE = track(builder
            .comment("What every enemy after the first one gets of the Trickster's stomp and spinning top: this part of the damage,",
                "the stagger and the push, and he is not thrown. 1.0 = as much as the first one, the throw too. A crowd is the Powerhouse's work.",
                "The same part of the damage gets whoever stands beside the enemy the Brawler's Counter Barrage answers; its last blow throws him all the same.")
            .defineInRange("crowdShare", 0.4, 0.0, 1.0));
        SPECIAL_UPPERCUT_HEIGHT = track(builder
            .comment("Blocks the Brawler leaps up in his Rising Uppercut, less under a ceiling. How high the enemy flies is uppercutFromBelow.liftBlocks.")
            .defineInRange("uppercutHeight", 2.2, 0.5, 8.0));
        SPECIAL_RARE_STANCE_CHANCE = track(builder
            .comment("How often the Brawler takes a rare stance when he waits for a blow (Counter Barrage), 0 to 1. All rare ones share",
                "this number evenly. Only the picture differs.")
            .defineInRange("rareStanceChance", 0.15, 0.0, 1.0));
        SPECIAL_BROKEN_BLOCK_SECONDS = track(builder
            .comment("Seconds whoever blocked staggers on the spot when the Trickster's stomp or spinning top breaks his block. Without a block it throws him.",
                "Long enough for a leap or a hit that follows at once.")
            .defineInRange("brokenBlockSeconds", 1.3, 0.1, 5.0));
        SPECIAL_DROPKICK_BROKEN_SECONDS = track(builder
            .comment("Seconds whoever blocked staggers back when the Powerhouse's dropkick breaks his block. In this time he cannot block, and the",
                "Powerhouse runs after him: the second blow lands about 1.9 seconds after the kick.")
            .defineInRange("dropkickBrokenBlockSeconds", 2.0, 0.1, 5.0));
        SPECIAL_DROPKICK_BROKEN_PUSH = track(builder
            .comment("Blocks he staggers back in that time, a heavier one than a zombie less far.")
            .defineInRange("dropkickBrokenPushBlocks", 8.5, 0.0, 20.0));
        SPECIAL_DROPKICK_CHASE_BLOCKS = track(builder
            .comment("The Powerhouse runs after him by himself when he will be no further away than this. 0 = he never does.")
            .defineInRange("dropkickChaseBlocks", 7.0, 0.0, 10.0));
        SPECIAL_HAMMER_RADIUS = track(builder
            .comment("Blocks round the place where the Powerhouse's two hands come down from above within which the splash reaches enemies.")
            .defineInRange("hammerRadius", 2.0, 0.0, 16.0));
        SPECIAL_HAMMER_CATCH_UP = track(builder
            .comment("The last hit of the Powerhouse's series throws the enemy back. The special after it, both hands from above, goes at most so",
                "many blocks further than drawn to reach the enemy.")
            .defineInRange("hammerCatchUpBlocks", 2.5, 0.0, 10.0));
        SPECIAL_HEADBUTT_CRACK = track(builder
            .comment("Blocks round the Trickster's foot in which the floor breaks under his headbutt. Only a picture, no block changes. 0 = none.")
            .defineInRange("headbuttCrackBlocks", 1.0, 0.0, 8.0));
        SPECIAL_HEADBUTT_BROKEN_CRACK = track(builder
            .comment("The same round an enemy whose block the headbutt has broken. He falls over there.")
            .defineInRange("headbuttBrokenCrackBlocks", 3.0, 0.0, 8.0));
        SPECIAL_FOLLOW_UP_CATCH_UP = track(builder
            .comment("Blocks the Powerhouse's special after a hit goes further than drawn, to reach an enemy whom the hit has pushed away.")
            .defineInRange("followUpCatchUpBlocks", 1.0, 0.0, 5.0));
        SPECIAL_POWERHOUSE_STUN_SECONDS = track(builder
            .comment("Seconds an enemy is stunned by the two specials of the Powerhouse that leave him on his feet in the middle of a series,",
                "the shoulder shove and the side sweep. The other specials stagger for 0.83. The limit hold.mostInARowSeconds still counts.")
            .defineInRange("powerhouseStunSeconds", 1.2, 0.1, 5.0));
        SPECIAL_SHOVE_WALL_SECONDS = track(builder
            .comment("Seconds an enemy is stunned when the Powerhouse's shoulder shove or the Trickster's kick from behind sends him into a wall. Once for each blow.",
                "The limit hold.mostInARowSeconds still counts, so late in a long series it is shorter.")
            .defineInRange("shoveWallSeconds", 2.0, 0.1, 10.0));
        SPECIAL_SWEEP_REACH = track(builder
            .comment("Blocks from the middle of the Powerhouse to the edge of a body that his side sweep still reaches.",
                "Everybody there is hit, from straight ahead round one side to a little behind him.")
            .defineInRange("sweepReachBlocks", 2.1, 0.5, 8.0));
        SPECIAL_SWEEP_OTHERS_PUSH = track(builder
            .comment("Blocks the side sweep in the middle of a series sends everybody to the side whom it does not leave near the Powerhouse.",
                "Whoever his last hit was about stays near. After a dodge nobody stays, and all of them go as far as pushBlocks of the side sweep says.")
            .defineInRange("sweepOthersPushBlocks", 5.0, 0.0, 12.0));
        SPECIAL_BRACE_WAIT_SECONDS = track(builder
            .comment("Seconds the Powerhouse stands braced and waits for a blow, after a quarter of a second in which he sets himself.",
                "The first blow from the front that a guard could stop starts his answer. When none comes he is free again.")
            .defineInRange("braceWaitSeconds", 0.94, 0.1, 5.0));
        SPECIAL_BRACE_OPEN_SECONDS = track(builder
            .comment("Seconds he stands open after that wait when nobody struck and he had not hit anybody before it. Right after a hit it is a quarter of a second.")
            .defineInRange("braceOpenSeconds", 0.5, 0.1, 5.0));
        SPECIAL_ROUND_REACH = track(builder
            .comment("Blocks within which an enemy has to stand in front of the Trickster, so that he can go round him: for the kick from behind and for his dash.",
                "With nobody so near the key gives the special without a direction.")
            .defineInRange("roundReachBlocks", 3.0, 1.0, 5.0));
        SPECIAL_AFTER_DODGE_SECONDS = track(builder
            .comment("The special key after a dodge to the left or right gives the special to that side, at once with its blow and at the enemy: until so many seconds",
                "after the end of the dodge. A press in the dodge counts too, and no direction has to be held. 0 = only that press.")
            .defineInRange("afterDodgeSeconds", 0.4, 0.0, 2.0));
        SPECIAL_AFTER_DODGE_STEP = track(builder
            .comment("Blocks he steps up to the enemy at most in that special. The dodge has taken him away from him.")
            .defineInRange("afterDodgeStepBlocks", 1.5, 0.0, 4.0));
        SPECIAL_SHOVE_WALL_WITHIN_SECONDS = track(builder
            .comment("For so many seconds after that blow a wall counts. 0 = never.")
            .defineInRange("shoveWallWithinSeconds", 0.6, 0.0, 5.0));
        builder.comment("What a charged blow of the Powerhouse on the floor adds. NOT SWITCHED ON YET, and then only from the step special.energyFrom on.",
            "Until then only /sorcery test charged (development run) charges one. All of these are first guesses.").push("charged");
        SPECIAL_CHARGED_SPLASH_BLOCKS = track(builder
            .comment("Blocks the splash reaches further (waveRadius) with a full charge.").defineInRange("splashBlocks", 2.0, 0.0, 16.0));
        SPECIAL_CHARGED_WAVE_BLOCKS = track(builder
            .comment("Blocks the wave runs further than a plain splash with a full charge.").defineInRange("waveBlocks", 4.0, 0.0, 16.0));
        SPECIAL_CHARGED_WAVE_SECONDS = track(builder
            .comment("Seconds the wave needs to its edge.").defineInRange("waveSeconds", 0.4, 0.05, 5.0));
        SPECIAL_CHARGED_PUSH_BLOCKS = track(builder
            .comment("Blocks the wave pushes an enemy.").defineInRange("pushBlocks", 2.0, 0.0, 20.0));
        builder.pop();
        builder.comment("The Trickster's chase: a hit has landed, the key is pressed, he leaps after the enemy; when the leap lands he may",
            "leap again. After a combo hit it goes forward, after the knee out of a sprint up, after the kick in the air",
            "down, and never the same way twice in a row. How soon the same leap may come again: special.cooldown.").push("chase");
        SPECIAL_CHASE_LEAPS = track(builder
            .comment("Leaps in one chase when each of them is paid: special.energyFrom is reached, the energy key is on and the Focus holds",
                "focusShare when the leap begins.",
                "The last of them lays the enemy down, the others leave him standing.")
            .defineInRange("leaps", 3, 1, 10));
        SPECIAL_CHASE_LEAPS_UNCHARGED = track(builder
            .comment("How many of them are plain: they need neither the energy key nor the Focus, and take nothing.",
                "Before the step special.energyFrom these are all he has. An ordinary hit that lands opens them anew.")
            .defineInRange("leapsUncharged", 1, 0, 10));
        SPECIAL_CHASE_FOCUS_SHARE = track(builder
            .comment("The part of a full Focus a paid leap takes when it lands. A leap that began with less than this in the Focus, without the",
                "energy key or before the step special.energyFrom is plain.")
            .defineInRange("focusShare", 1.0 / 3.0, 0.01, 1.0));
        SPECIAL_CHASE_PAUSE_SECONDS = track(builder
            .comment("A chase is forgotten after this many seconds without a landed hit. When it is over (its last leap, a miss,",
                "a blow you take), the next ordinary hit that lands begins a new one. A leap without a hit before it (out of a run)",
                "begins one only this many seconds after the last leap began.")
            .defineInRange("pauseSeconds", 2.0, 0.0, 60.0));
        SPECIAL_CHASE_CATCH_UP = track(builder
            .comment("Blocks a leap travels at most further than drawn to reach an enemy who has been pushed away.")
            .defineInRange("catchUpBlocks", 2.5, 0.0, 10.0));
        SPECIAL_CHASE_STEERED = track(builder
            .comment("After a combo hit the movement key held with the special picks the leap: left or right goes round the enemy,",
                "back pushes off him. false = always the leap forward.")
            .define("movementKeys", true));
        builder.pop();
        builder.pop();

        builder.comment("Cursed mobs: rare cursed versions of vanilla hostile mobs.").push("cursedMob");
        CURSED_MOB_CHANCE_WORLD = track(builder
            .comment("Chance (0 to 1) that a zombie, husk, skeleton or spider spawning naturally in the open world is its cursed variant.",
                "0.005 = 1 in 200. Target: the first one after 1 to 2 hours. Playtest value: first guess.")
            .defineInRange("chanceWorld", 0.005, 0.0, 1.0));
        CURSED_MOB_CHANCE_STRUCTURES = track(builder
            .comment("The same chance for mobs from a monster spawner and for natural spawns inside the structures of the tag",
                "epicfight_sorcery:cursed_grounds (mineshafts by default). The chance is rolled for every single mob, and every",
                "Cursed mob drops a relic: 0.2 already puts a Cursed mob into more than half of all spawner bursts of four.",
                "The design doc wants Cursed mobs 'close to guaranteed' in such places; step 8.1 tunes this in the playtest.",
                "Playtest value: first guess.")
            .defineInRange("chanceStructures", 0.2, 0.0, 1.0));
        CURSED_MOB_HEALTH_MULTIPLIER = track(builder
            .comment("Max health of a Cursed mob compared with the vanilla mob. 2.0 = double health. Playtest value: first guess.")
            .defineInRange("healthMultiplier", 2.0, 1.0, 100.0));
        CURSED_MOB_DAMAGE_MULTIPLIER = track(builder
            .comment("Attack damage of a Cursed mob compared with the vanilla mob. Playtest value: first guess.")
            .defineInRange("damageMultiplier", 1.5, 1.0, 100.0));
        CURSED_MOB_SPEED_MULTIPLIER = track(builder
            .comment("Movement speed of a Cursed mob compared with the vanilla mob. Playtest value: first guess.")
            .defineInRange("speedMultiplier", 1.1, 1.0, 3.0));
        CURSED_MOB_BUFF_EFFECT = track(builder
            .comment("Status effect every Cursed mob carries for its whole life, as an id like minecraft:resistance. Leave empty for no effect.")
            .define("buffEffect", "minecraft:resistance"));
        CURSED_MOB_BUFF_AMPLIFIER = track(builder
            .comment("Level of that effect, counted from 0: 0 = level I, 1 = level II.")
            .defineInRange("buffAmplifier", 0, 0, 255));
        builder.pop();

        // The player reads these texts, so they do not say what the two are for: that would give the hint away.
        builder.comment("Small mysteries: a line a dying Cursed mob says, and a black lightning on the book's Style page.",
            "They change nothing in the game.").push("hints");
        HINTS_ENABLED = track(builder.comment("Both on or off.").define("enabled", true));
        HINTS_LAST_WORDS_CHANCE = track(builder
            .comment("Chance (0 to 1) that a Cursed mob you kill says a line. 0.5 = every second one. After one has spoken none does for ten minutes.",
                "Playtest value: first guess.")
            .defineInRange("lastWordsChance", 0.5, 0.0, 1.0));
        builder.pop();

        builder.comment("Awakening: how a Human becomes a Sorcerer.").push("awakening");
        AWAKENING_HP_FRACTION = track(builder
            .comment("After eating a relic, the awakening kill must happen at or below this share of max health. 0.5 = half.")
            .defineInRange("hpFraction", 0.5, 0.0, 1.0));
        builder.pop();

        builder.comment("Numbers of things that are planned and not built. Nothing here changes the game yet.",
            "Each part keeps the name it will have when its feature is there.").push(NOT_USED_YET);
        builder.comment("CE Guard: the Focus pays the stamina a block costs. Every style has a price of its own for a block since Dec 25.").push("guard");
        GUARD_STAMINA_PER_FULL_FOCUS = track(builder
            .comment("Stamina a full Focus can pay for. A player has 15 stamina by default, so 3.0 is a fifth of the bar.",
                "0 switches CE Guard's payment off. Playtest value: first guess.")
            .defineInRange("staminaPerFullFocus", 3.0, 0.0, 1000.0));
        builder.pop();
        builder.push("rush");
        builder.push("feat");
        RUSH_FEAT_WINDOW_SECONDS = track(builder
            .comment("CE Rush feat: seconds after a dodge in which the hit must land.")
            .defineInRange("windowSeconds", 1.0, 0.05, 60.0));
        RUSH_FEAT_MIN_ENEMIES = track(builder
            .comment("CE Rush feat: how many enemies must be near.")
            .defineInRange("minEnemies", 3, 1, 100));
        builder.pop();
        builder.pop();

        builder.comment("The hidden Flow meter, from 0 to 1. A full meter allows a Black Flash.").push("flow");
        FLOW_LOSS_PER_HP_FRACTION = track(builder
            .comment("Flow lost per share of max health taken in one hit. 1.8 means a hit worth a third of your health costs 60%.")
            .defineInRange("lossPerHpFraction", 1.8, 0.0, 100.0));
        FLOW_DODGE_GAIN = track(builder
            .comment("Flow gained by an Epic Fight dodge.")
            .defineInRange("dodgeGain", 0.05, 0.0, 1.0));
        FLOW_GRACE_SECONDS = track(builder
            .comment("Seconds without a hit before Flow starts to drain.")
            .defineInRange("graceSeconds", 3.0, 0.0, 600.0));
        FLOW_DECAY_PER_SECOND = track(builder
            .comment("Flow drained per second after the grace time.")
            .defineInRange("decayPerSecond", 0.05, 0.0, 1.0));
        builder.pop();

        builder.comment("The Zone after a Black Flash. 7.2 s is 3 bars at 100 BPM, 2.4 s is 1 bar.").push("zone");
        ZONE_BASE_SECONDS = track(builder
            .comment("Length of the Zone in seconds.")
            .defineInRange("baseSeconds", 7.2, 0.05, 600.0));
        ZONE_CHAIN_SECONDS = track(builder
            .comment("Seconds each chained Black Flash adds.")
            .defineInRange("chainSeconds", 2.4, 0.0, 600.0));
        ZONE_MAX_CHAINS = track(builder
            .comment("How many Black Flashes can be chained in one Zone.")
            .defineInRange("maxChains", 4, 0, 100));
        ZONE_RING_WINDOW_SECONDS = track(builder
            .comment("How close to the mark a hit must land to chain, in seconds. 0.15 s is 3 game ticks.")
            .defineInRange("ringWindowSeconds", 0.15, 0.05, 5.0));
        builder.pop();
        builder.comment("Gates of the technique ladder (Spark, Control, Mastery, Maximum). The bare hands use the",
            "style ladder, section steps; these are kept for the innate techniques of later releases.").push("ladder");
        builder.push("control");
        LADDER_CONTROL_SPARK_KILLS = track(builder
            .comment("Control stage of the technique ladder: kills needed, counted at the Spark stage (or the combat minutes below).")
            .defineInRange("sparkKills", 5, 0, 10000));
        LADDER_CONTROL_COMBAT_MINUTES = track(builder
            .comment("Control stage: minutes of real combat at the Spark stage that also open it.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();
        builder.push("mastery");
        LADDER_MASTERY_ADVANCEMENTS = track(builder
            .comment("Mastery stage: advancements the player must have. The default is \"Into Fire\".")
            .defineListAllowEmpty("advancements", List.of("minecraft:nether/obtain_blaze_rod"), () -> "minecraft:story/root", SorceryConfig::isResourceLocation));
        LADDER_MASTERY_CURSED_MOB_KILL = track(builder
            .comment("Mastery stage: also require that the player has killed any Cursed mob.")
            .define("cursedMobKill", true));
        LADDER_MASTERY_COMBAT_MINUTES = track(builder
            .comment("Mastery stage: minutes of real combat in the Control stage that also open it.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();
        builder.push("maximum");
        LADDER_MAXIMUM_ADVANCEMENTS = track(builder
            .comment("Maximum stage: advancements the player must have. The default is \"The End?\".")
            .defineListAllowEmpty("advancements", List.of("minecraft:end/root"), () -> "minecraft:story/root", SorceryConfig::isResourceLocation));
        LADDER_MAXIMUM_COMBAT_MINUTES = track(builder
            .comment("Maximum stage: minutes of real combat in the Mastery stage that also open it.")
            .defineInRange("combatMinutes", 120, 0, 100000));
        builder.pop();
        builder.pop();

        builder.push("technique");
        TECHNIQUE_POINT_BUDGET = track(builder
            .comment("Total of the seven stat letters of a technique (E = 1 up to S = 6).")
            .defineInRange("pointBudget", 21, 7, 42));
        builder.pop();
        builder.comment("Hit-stop for hits that do not exist yet.").push("hitStop");
        hitStopSeconds(builder, HitKind.TIMED, "timedSeconds", 0.18, "A hit with the right timing.");
        hitStopSeconds(builder, HitKind.BLACK_FLASH, "blackFlashSeconds", 0.5, "Black Flash.");
        builder.pop();
        builder.pop();

        SPEC = builder.build();
    }

    /** The balance profile the world uses right now ({@code balance.profile}). Call it only while a world is running. */
    public static BalanceProfile profile() {
        return BALANCE_PROFILE.get();
    }

    /**
     * The numbers of one profile as the config has them right now. Call it only while a world
     * is running.
     */
    public static BalanceProfile.Numbers profileNumbers(BalanceProfile profile) {
        ProfileKeys keys = PROFILE_KEYS.get(profile);
        return new BalanceProfile.Numbers(
            keys.energyLag().get().floatValue(),
            keys.energyEcho().get().floatValue(),
            keys.energyRhythm().get().floatValue(),
            keys.energyMastery().get().floatValue(),
            keys.ceGainOnHitDealt().get().floatValue(),
            keys.ceGainOnHitTaken().get().floatValue());
    }

    /**
     * One damage number of the profile in use, as the config has it right now: a change in the menu or another profile
     * counts from the next hit. Call it only while a world is running.
     */
    public static float damage(DamageKey key) {
        return DAMAGE.get(profile()).get(key).get().floatValue();
    }

    /**
     * Makes another profile the one in use, at once and for everyone: the next hit already
     * uses its numbers. The choice is not written to the config file; {@link #saveProfile} does that.
     */
    public static void useProfile(BalanceProfile profile) {
        BALANCE_PROFILE.set(profile);
    }

    /** Writes the profile in use to the config file, so it is still in use after a restart. */
    public static void saveProfile() {
        BALANCE_PROFILE.save();
    }

    /**
     * The cursed energy numbers as plain values, for {@link com.sorcery.epicfightsorcery.ce.CeModel}.
     * Like every {@code get()}, call it only while a world is running. It reads the values the
     * game holds right now, so an edit of the config file shows up on the next call.
     */
    public static CeTuning ceTuning() {
        BalanceProfile.Numbers inUse = profileNumbers(profile());
        return new CeTuning(
            ARMOR_FREE_POINTS.get(),
            ARMOR_FULL_PENALTY_POINTS.get(),
            ARMOR_MAX_PENALTY.get().floatValue(),
            // Both come from the profile in use.
            inUse.ceGainOnHitDealt(),
            inUse.ceGainOnHitTaken(),
            CE_REGEN_OUT_OF_COMBAT.get().floatValue(),
            CE_REGEN_TO_RESERVE.get().floatValue(),
            CE_CAPACITY.get().floatValue(),
            CE_RESERVE.get().floatValue(),
            FOCUS_LEAK_PER_SECOND.get().floatValue(),
            damage(DamageKey.WEAPON_ENERGY));
    }

    /** The weapon numbers as plain values, for the charged hit in {@link com.sorcery.epicfightsorcery.ce.CeModel}. */
    public static WeaponTuning weaponTuning() {
        return new WeaponTuning(
            damage(DamageKey.WEAPON_SHARE),
            WEAPON_EXTRA_DURABILITY_LOSS.get());
    }

    /** {@code energyKey.pressLastsSeconds} in game ticks. Like {@link #ceTuning()}, call it only while a world is running. */
    public static int energyKeyPressTicks() {
        return (int) Math.round(ENERGY_KEY_PRESS_LASTS_SECONDS.get() * CeTuning.TICKS_PER_SECOND);
    }

    /**
     * What good fighting gives the Focus, as plain values for {@link FocusGainRules}. Like {@link #ceTuning()},
     * call it only while a world is running.
     */
    public static FocusGainRules.Tuning focusGainTuning() {
        return new FocusGainRules.Tuning(
            FOCUS_GAIN_BLOW.get().floatValue(),
            FOCUS_GAIN_PARRY.get().floatValue(),
            FOCUS_GAIN_DODGE.get().floatValue(),
            FOCUS_GAIN_BLOCK.get().floatValue(),
            FOCUS_GAIN_WEAPON_SHARE.get().floatValue(),
            (int) Math.round(FOCUS_GAIN_MIX_SECONDS.get() * CeTuning.TICKS_PER_SECOND),
            FOCUS_GAIN_MIXED.get().floatValue(),
            FOCUS_GAIN_DEFENCE_ONLY.get().floatValue());
    }

    /**
     * The numbers of Divergent Fist as plain values, for
     * {@link com.sorcery.epicfightsorcery.technique.DivergentFistRules}. Like {@link #ceTuning()},
     * call it only while a world is running.
     */
    public static DivergentFistRules.Tuning divergentTuning() {
        return new DivergentFistRules.Tuning(
            profileNumbers(profile()),
            DIVERGENT_DELAY_SECONDS.get().floatValue(),
            DIVERGENT_STUN_SECONDS.get().floatValue(),
            styleLadderTuning());
    }

    /**
     * The numbers of the style ladder as plain values, for
     * {@link com.sorcery.epicfightsorcery.fist.StyleLadderRules}. Like {@link #ceTuning()}, call
     * it only while a world is running.
     */
    public static StyleLadderRules.Tuning styleLadderTuning() {
        return new StyleLadderRules.Tuning(
            STEPS_IMPACTS_LAG.get(),
            STEPS_IMPACTS_ECHO.get(),
            STEPS_IMPACTS_RHYTHM.get(),
            STEPS_IMPACTS_MASTERY.get(),
            STEPS_LAG_MIN_FOCUS.get().floatValue(),
            STEPS_ECHO_KILLS.get(),
            STEPS_RHYTHM_KILLS_PER_SPECIAL.get(),
            STEPS_RHYTHM_KILL_SECONDS.get().floatValue(),
            STEPS_MASTERY_CLEAN_KILLS.get(),
            STEPS_COMBAT_MINUTES.get());
    }

    /** The hit out of a sprint of this style. The numbers are asked while the clip plays. */
    public static SprintKeys sprintOf(FightingStyle style) {
        return STYLE_SPRINT.get(style);
    }

    /** How far every blow of the bare hands and every special throws or pushes. */
    public static List<ModConfigSpec.DoubleValue> throwDistances() {
        List<ModConfigSpec.DoubleValue> blocks = new ArrayList<>(SPECIAL_PUSH.values());
        blocks.addAll(List.of(STYLE_DIVERGENT_FINISHER_KNOCKBACK, STYLE_ITADORI_FINISHER_KNOCKBACK, STYLE_TODO_FINISHER_KNOCKBACK,
            STYLE_MAHITO_FINISHER_KNOCKBACK, STYLE_ZONE_PUSH_BLOCKS, SPECIAL_SWEEP_OTHERS_PUSH));
        return blocks;
    }

    /** How a style blocks, dashes, dodges and answers. */
    public static DefenseNumbers defense(FightingStyle style) {
        DefenseKeys keys = STYLE_DEFENSE.get(style);
        return new DefenseNumbers(keys.blockCost.get().floatValue(), keys.guardWalk.get().floatValue(),
            keys.dashStamina.get().floatValue(), keys.dodgeStamina.get().floatValue(),
            keys.dashProtected.get().floatValue(), keys.dodgeProtected.get().floatValue(),
            keys.dodgeRest.get().floatValue(), keys.dashRest.get().floatValue(),
            keys.dashBlocks.get().floatValue(), keys.slantBlocks.get().floatValue(), keys.asideBlocks.get().floatValue(), keys.backBlocks.get().floatValue(),
            keys.answerStun.get().floatValue(), keys.answerPush.get().floatValue());
    }

    /** How long this dash or dodge needs to come back, with the multiplier for all of them. */
    public static float restSeconds(FightingStyle style, DefenseMove move) {
        DefenseKeys keys = STYLE_DEFENSE.get(style);
        return (float) ((move.isDodge() ? keys.dodgeRest : keys.dashRest).get() * STYLE_DODGE_REST_TIMES.get());
    }

    /** How many blocks this dash or dodge goes; {@link DefenseNumbers#blocks} has it with the rest. */
    public static ModConfigSpec.DoubleValue defenseBlocks(FightingStyle style, DefenseMove move) {
        DefenseKeys keys = STYLE_DEFENSE.get(style);
        return switch (move) {
            case DASH -> keys.dashBlocks;
            case SLANT_LEFT, SLANT_RIGHT -> keys.slantBlocks;
            case LEFT, RIGHT -> keys.asideBlocks;
            case BACK -> keys.backBlocks;
        };
    }

    /** How many blocks the second dash or dodge of Folding goes. */
    public static ModConfigSpec.DoubleValue secondDodgeBlocks(DefenseMove move) {
        return STYLE_MAHITO_SECOND_BLOCKS.get(move.withoutSlant());
    }

    /**
     * The three multipliers of a fighting style: the attack speed from the section {@code style}, the two for damage
     * from the balance profile in use. The default style has no attack speed of its own. Like {@link #ceTuning()}, call
     * it only while a world is running.
     */
    public static FightingStyleRules.Modifiers styleModifiers(FightingStyle style) {
        float attackSpeed = switch (style) {
            case DIVERGENT -> 1.0F;
            case STEP_IN -> STYLE_ITADORI_ATTACK_SPEED.get().floatValue();
            case BRACED -> STYLE_TODO_ATTACK_SPEED.get().floatValue();
            case FOLDING -> STYLE_MAHITO_ATTACK_SPEED.get().floatValue();
        };
        return new FightingStyleRules.Modifiers(attackSpeed, damage(DamageKey.everyBlow(style)), damage(DamageKey.secondImpact(style)));
    }

    /**
     * What the last hit of a style's ground combo does, read from the config.
     */
    public static FightingStyleRules.Finisher styleFinisher(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> new FightingStyleRules.Finisher(
                STYLE_DIVERGENT_FINISHER_STUN.get().floatValue(),
                STYLE_DIVERGENT_FINISHER_KNOCKBACK.get().floatValue());
            case STEP_IN -> new FightingStyleRules.Finisher(
                STYLE_ITADORI_FINISHER_STUN.get().floatValue(),
                STYLE_ITADORI_FINISHER_KNOCKBACK.get().floatValue());
            case BRACED -> new FightingStyleRules.Finisher(
                STYLE_TODO_FINISHER_STUN.get().floatValue(),
                STYLE_TODO_FINISHER_KNOCKBACK.get().floatValue());
            case FOLDING -> new FightingStyleRules.Finisher(
                STYLE_MAHITO_FINISHER_STUN.get().floatValue(),
                STYLE_MAHITO_FINISHER_KNOCKBACK.get().floatValue());
        };
    }

    /**
     * The hit-stop numbers as plain values, for {@link HitStopRules}. Like {@link #ceTuning()},
     * call it only while a world is running.
     */
    public static HitStopRules.Tuning hitStopTuning() {
        Map<HitKind, Float> seconds = new EnumMap<>(HitKind.class);
        HIT_STOP_SECONDS.forEach((kind, value) -> seconds.put(kind, value.get().floatValue()));
        return new HitStopRules.Tuning(HIT_STOP_ENABLED.get(), HIT_STOP_STRENGTH.get().floatValue(), seconds,
            HIT_STOP_CHARGED_EXTRA.get().floatValue());
    }

    /** A style's multiplier on every hit-stop of its bare hands. The default style has none: 1. */
    public static float styleHitStopStrength(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> 1.0F;
            case STEP_IN -> STYLE_ITADORI_HIT_STOP.get().floatValue();
            case BRACED -> STYLE_TODO_HIT_STOP.get().floatValue();
            case FOLDING -> STYLE_MAHITO_HIT_STOP.get().floatValue();
        };
    }

    /** The same for the four hits of a style's ground combo. */
    public static float seriesHitStopStrength(FightingStyle style, HitKind kind) {
        if (style != FightingStyle.BRACED) {
            return styleHitStopStrength(style);
        }
        if (kind != HitKind.LAST) {
            return STYLE_TODO_SERIES_HIT_STOP.get().floatValue();
        }
        // His last hit has seconds of its own in every set, but it is never lighter than his hit out of a run.
        float usual = HIT_STOP_SECONDS.get(kind).get().floatValue();
        return usual > 0.0F ? Math.max(STYLE_TODO_LAST_HOLD.get().floatValue() / usual, styleHitStopStrength(style)) : 0.0F;
    }

    /** How long the clips of both fighters wait after a blow with weight: as long as the picture is held. 0 for any other blow, and with the hit-stop switched off. */
    public static float impactSeconds(SpecialHit hit) {
        return impactSeconds(hit.impact());
    }

    /** The same for a fall that waits as long as blows of this kind do. */
    public static float impactSeconds(@Nullable HitKind kind) {
        return hitStopSeconds(kind, 1.0F);
    }

    /** Seconds the picture is held after a hit of this kind without energy. @param styleStrength {@link #styleHitStopStrength} */
    public static float hitStopSeconds(@Nullable HitKind kind, float styleStrength) {
        return HitStopRules.seconds(kind, false, styleStrength, hitStopTuning());
    }

    /** Which of the three ladders to compare the settings hold now; empty when a number was changed by hand. */
    public static Optional<HitStopSet> hitStopSet() {
        return Arrays.stream(HitStopSet.values()).filter(set -> set.seconds().entrySet().stream()
            .allMatch(each -> HIT_STOP_SECONDS.get(each.getKey()).get().equals(each.getValue()))).findFirst();
    }

    /** Writes a ladder into the settings and into their file. The next hit has it. */
    public static void useHitStopSet(HitStopSet set) {
        set.seconds().forEach((kind, seconds) -> HIT_STOP_SECONDS.get(kind).set(seconds));
        SPEC.save();
    }

    /** The damage of a special move's blow, as a multiplier of a plain punch. */
    public static float specialDamage(SpecialHit hit) {
        DamageKey key = DamageKey.of(hit);
        return key == null ? (float) hit.defaultDamage() : damage(key);
    }

    /** The part of a blow that weakens in a crowd which everybody after the first enemy gets ({@link SpecialHit#weakensInACrowd}, {@code SpecialAims.answerEverybodyInFront}). */
    public static float crowdShare() {
        return SPECIAL_CROWD_SHARE.get().floatValue();
    }

    /** The blocks a special move's blow pushes a zombie-weight target. */
    public static float specialPush(SpecialHit hit) {
        return number(SPECIAL_PUSH.get(hit), (float) hit.defaultPush());
    }

    /** The blocks a special move's blow throws a zombie-weight target up; 0 for most of them. */
    public static float specialLift(SpecialHit hit) {
        return number(SPECIAL_LIFT.get(hit), (float) hit.defaultLift());
    }

    /** Blocks a special after a hit of the Powerhouse goes further than drawn. */
    public static float followUpCatchUp() {
        return SPECIAL_FOLLOW_UP_CATCH_UP.get().floatValue();
    }

    /** Blocks Base's Return Blow goes further than drawn after an enemy. */
    public static float returnCatchUp() {
        return SPECIAL_RETURN_CATCH_UP.get().floatValue();
    }

    /** What a block of this blow costs the blocker, as a multiplier of what a punch costs him. */
    public static float specialBlockDamage(SpecialHit hit) {
        return number(SPECIAL_BLOCK_DAMAGE.get(hit), (float) hit.defaultBlockDamage());
    }

    /** Does this blow go through a raised guard? */
    public static boolean specialBreaksBlock(SpecialHit hit) {
        ModConfigSpec.BooleanValue breaks = SPECIAL_BREAKS_BLOCK.get(hit);
        return breaks == null ? hit.breaksBlockByDefault() : breaks.get();
    }

    /** How long whoever keeps his feet staggers when this blow has broken his block ({@link SpecialHit#staggersWhoeverBlocks}). */
    public static float brokenBlockSeconds(SpecialHit hit) {
        return (hit == SpecialHit.DROPKICK ? SPECIAL_DROPKICK_BROKEN_SECONDS : SPECIAL_BROKEN_BLOCK_SECONDS).get().floatValue();
    }

    /** How long the phases of a special last. */
    public static Lengths specialLengths(SpecialPhases phases) {
        PhaseKeys keys = SPECIAL_PHASES.get(phases);
        if (keys == null) {
            return phases.defaults();
        }
        float afterHit = number(keys.afterHit(), 0.0F);
        return new Lengths(number(keys.windUp(), 0.0F), number(keys.attack(), 0.0F), afterHit,
            number(keys.afterBlock(), afterHit), number(keys.afterMiss(), afterHit));
    }

    /** Seconds after a hit of this special from which what goes on with the fight may follow already ({@link SpecialPhases#goesOnSeconds}). */
    public static float specialGoesOnSeconds(SpecialPhases phases) {
        PhaseKeys keys = SPECIAL_PHASES.get(phases);
        return keys == null ? phases.goesOnSeconds() : number(keys.goesOn(), 0.0F);
    }

    /** Blocks a special out of a sprint covers from its take-off to the end of its attack when nobody is in the way. */
    public static float specialAttackBlocks(SpecialPhases phases) {
        PhaseKeys keys = SPECIAL_PHASES.get(phases);
        return keys == null ? phases.defaultAttackBlocks() : number(keys.attackBlocks(), 0.0F);
    }

    /** "return_blow" becomes "returnBlowSeconds". */
    private static String cooldownKey(SpecialMove move) {
        String[] words = move.id().split("_");
        StringBuilder key = new StringBuilder(words[0]);
        for (int word = 1; word < words.length; word++) {
            key.append(Character.toUpperCase(words[word].charAt(0))).append(words[word].substring(1));
        }
        return key.append("Seconds").toString();
    }

    /** Seconds before this special may be used again; 0 for every one that has no cooldown ({@link SpecialCooldown#MOVES}). */
    public static double specialCooldownSeconds(SpecialMove move) {
        ModConfigSpec.DoubleValue seconds = SPECIAL_COOLDOWNS.get(move);
        return seconds == null ? 0.0 : seconds.get();
    }

    /** From this step of the style ladder on a special may carry energy, whatever the style. */
    public static StyleStep specialEnergyFrom() {
        return SPECIAL_ENERGY_FROM.get();
    }

    /** Blocks per second in the wind-up of a special out of a sprint. */
    public static float specialRunUpSpeed() {
        return SPECIAL_RUN_UP_SPEED.get().floatValue();
    }

    private static float number(@Nullable ModConfigSpec.DoubleValue value, float withoutOne) {
        return value == null ? withoutOne : value.get().floatValue();
    }

    /** The numbers of Mahito's chase, for {@link ChaseRules}. */
    public static ChaseRules.Limits chaseLimits() {
        return new ChaseRules.Limits(SPECIAL_CHASE_LEAPS.get(), SPECIAL_CHASE_LEAPS_UNCHARGED.get(),
            SPECIAL_CHASE_FOCUS_SHARE.get().floatValue(), (int) Math.round(SPECIAL_CHASE_PAUSE_SECONDS.get() * 20.0),
            SPECIAL_CHASE_STEERED.get());
    }

    /** How many blocks further than drawn a leap of the chase goes after the enemy. Asked on the player's client too. */
    public static float chaseCatchUp() {
        return SPECIAL_CHASE_CATCH_UP.get().floatValue();
    }

    /** The same for the blow with both hands after the last hit of Todo's series. */
    public static float hammerCatchUp() {
        return SPECIAL_HAMMER_CATCH_UP.get().floatValue();
    }

    /**
     * Defines the section "damage" of one profile: what all styles share, then a part for each style. Only the static
     * block above calls it. The start values come from {@link BalanceProfile#damage}.
     */
    private static void damage(ModConfigSpec.Builder builder, BalanceProfile profile) {
        Map<DamageKey, ModConfigSpec.DoubleValue> values = new LinkedHashMap<>();
        builder.comment("The damage of every blow in this profile. First what all styles share, then a part for each fighting style.",
            "The hits and specials count in plain punches: 1.0 = one plain punch. What one is worth is in the part for all styles.").push("damage");
        damage(builder, profile, Optional.empty(), values);
        for (FightingStyle style : FightingStyle.values()) {
            damage(builder, profile, Optional.of(style), values);
        }
        builder.pop();
        DAMAGE.put(profile, values);
    }

    private static void damage(ModConfigSpec.Builder builder, BalanceProfile profile, Optional<FightingStyle> style,
                               Map<DamageKey, ModConfigSpec.DoubleValue> values) {
        builder.comment(style.isPresent() ? "The damage of every hit and every special of this style, and of its second impact."
            : "What all styles share: one plain punch, and the energy in a weapon.");
        if (style.filter(FightingStyle.DIVERGENT::equals).isPresent()) {
            // The section's own word is the name of the technique as well, and the menu would show that.
            builder.translation(MENU_NAME + "baseStyle");
        }
        builder.push(DamageKey.sectionOf(style));
        for (DamageKey key : DamageKey.inSection(style)) {
            values.put(key, track(builder.comment(key.comment(profile)).defineInRange(key.name(), profile.damage(key), key.least(), key.most())));
        }
        builder.pop();
    }

    /** Defines the section "defense" of one style; only the static block above calls it. */
    private static void sprint(ModConfigSpec.Builder builder, FightingStyle style, double windUp, double blocks) {
        builder.comment("The hit out of a sprint of this style. With the start values it plays as it was drawn.").push("sprint");
        STYLE_SPRINT.put(style, new SprintKeys(
            track(builder.comment("Seconds from the click until the hit can land. With somebody near it is shorter by up to two fifths, for the Powerhouse by up to 60%.")
                .defineInRange("windUpSeconds", windUp, 0.05, BlowPauseRules.LONGEST)),
            track(builder.comment("Blocks he covers by the end of the blow when nobody is in the way; he brakes a little further. He stops at the first one who is.",
                "The specials out of a sprint have a distance of their own (special.phases, attackBlocks and runUpSpeed).")
                // Not "sprintBlocks": a file with the way of the older clips would shorten the new strides.
                .defineInRange("chargeBlocks", blocks, 0.5, 10.0)),
            track(builder.comment("Seconds the enemy it lands on is stunned: he stays on his feet where he stands, so the series can go on (the author, Dec 26;",
                "it threw him on his back before, where no ordinary hit lands). Long enough for the next hit after style.sprint.nextHitSeconds.",
                "It is a hold like that of every punch: the next attack keeps him until it lands, hold.mostInARowSeconds ends it and then it is",
                "his turn, so a run, a hit and a run again do not keep him for ever. 0 = no stun.")
                .defineInRange("sprintStunSeconds", 1.0, 0.0, 5.0))));
        builder.pop();
    }

    private static void defense(ModConfigSpec.Builder builder, FightingStyle style) {
        DefenseNumbers first = DefenseNumbers.defaultsOf(style);
        builder.comment("Block, dash and dodge of this style with bare hands, and its counter. First guesses, to be tuned in the game.").push("defense");
        STYLE_DEFENSE.put(style, new DefenseKeys(
            track(builder.comment("Multiplier on the stamina a blocked blow costs. 1.0 = Epic Fight's price.")
                .defineInRange("blockCost", asWritten(first.blockCost()), 0.0, 10.0)),
            track(builder.comment("How fast he walks behind his guard, as a share of his walk. Epic Fight's own is 0.5.")
                .defineInRange("guardWalk", asWritten(first.guardWalk()), 0.0, 1.0)),
            track(builder.comment("Stamina of the dash: the dodge key with forward held. A full bar is 15.")
                .defineInRange("dashStamina", asWritten(first.dashStamina()), 0.0, 100.0)),
            track(builder.comment("Stamina of a dodge: the dodge key with left, right, back or nothing held.")
                .defineInRange("dodgeStamina", asWritten(first.dodgeStamina()), 0.0, 100.0)),
            track(builder.comment("Seconds from the start of the dash in which no blow can hurt him.")
                .defineInRange("dashProtectedSeconds", asWritten(first.dashProtectedSeconds()), 0.0, 2.0)),
            track(builder.comment("Seconds from the start of a dodge in which no blow can hurt him.")
                .defineInRange("dodgeProtectedSeconds", asWritten(first.dodgeProtectedSeconds()), 0.0, 2.0)),
            track(builder.comment("Seconds until a dodge is back, from its end on. 0 = at once.")
                .defineInRange("dodgeBackAfterSeconds", asWritten(first.dodgeRestSeconds()), 0.0, 30.0)),
            track(builder.comment("Seconds until the dash is back, from its end on. 0 = at once. The Trickster can't dodge in that time either, but for the second one right after it.")
                .defineInRange("dashBackAfterSeconds", asWritten(first.dashRestSeconds()), 0.0, 30.0)),
            track(builder.comment("How many blocks the dash goes. With an enemy in the way it ends in front of him, whatever this says; only Braced goes on through.",
                    "The start value of these four is what the move was drawn with; far from it the feet slide.")
                .defineInRange("dashBlocks", asWritten(first.dashBlocks()), 0.5, 8.0)),
            track(builder.comment("How many blocks the dodge forward and aside goes forward; it goes as far aside. Price, rest and protection are those of a dodge aside.")
                .defineInRange("dodgeSlantBlocks", asWritten(first.slantBlocks()), 0.2, 6.0)),
            track(builder.comment("How many blocks a dodge to the left or right goes.")
                .defineInRange("dodgeAsideBlocks", asWritten(first.asideBlocks()), 0.2, 6.0)),
            track(builder.comment("How many blocks the dodge back goes: the dodge key with back or nothing held.")
                .defineInRange("dodgeBackBlocks", asWritten(first.backBlocks()), 0.2, 6.0)),
            track(builder.comment("Seconds the counter holds its target. 0 = like any punch.")
                .defineInRange("answerStunSeconds", asWritten(first.answerStunSeconds()), 0.0, 5.0)),
            track(builder.comment("Blocks the counter pushes its target. 0 = no push.")
                .defineInRange("answerPushBlocks", asWritten(first.answerPushBlocks()), 0.0, 10.0))));
        builder.pop();
    }

    /** Defines the length of one phase; only the static block above calls it. */
    private static ModConfigSpec.DoubleValue seconds(ModConfigSpec.Builder builder, String key, float seconds) {
        return track(builder.defineInRange(key, asWritten(seconds), 0.0, BlowPauseRules.LONGEST));
    }

    /** 0.6F as 0.6 and not as 0.6000000238418579, which the file and the settings screen would show. */
    private static double asWritten(float number) {
        return Double.parseDouble(Float.toString(number));
    }

    /** Defines the hold of one kind of hit; only the static block above calls it. */
    private static void hitStopSeconds(ModConfigSpec.Builder builder, HitKind kind, String key, double seconds, String... comment) {
        HIT_STOP_SECONDS.put(kind, track(builder.comment(comment).defineInRange(key, seconds, 0.0, 1.0)));
    }

    /** Every config value, in file order. */
    public static List<ModConfigSpec.ConfigValue<?>> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** The full dotted name of a value, for example {@code zone.baseSeconds}. */
    public static String keyOf(ModConfigSpec.ConfigValue<?> value) {
        return String.join(".", value.getPath());
    }

    /** Remembers a value in {@link #ALL} and hands it back, so a field can be defined in one statement. */
    private static <V extends ModConfigSpec.ConfigValue<?>> V track(V value) {
        ALL.add(value);
        return value;
    }

    /** Checks one entry of an advancement list: it must be text that is a valid id like {@code minecraft:end/root}. */
    private static boolean isResourceLocation(Object element) {
        return element instanceof String text && ResourceLocation.tryParse(text) != null;
    }
}
