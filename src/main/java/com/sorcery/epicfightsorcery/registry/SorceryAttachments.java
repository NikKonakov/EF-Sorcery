package com.sorcery.epicfightsorcery.registry;

import com.mojang.serialization.Codec;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.CooldownsPayload;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgeLimit;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.RunAim;
import com.sorcery.epicfightsorcery.combat.flash.FlashComing;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.flash.FlashImpact;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneState;
import com.sorcery.epicfightsorcery.combat.guard.GuardDebug;
import com.sorcery.epicfightsorcery.combat.guard.ParryTimer;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStop;
import com.sorcery.epicfightsorcery.combat.rules.AirborneState;
import com.sorcery.epicfightsorcery.combat.rules.CombatState;
import com.sorcery.epicfightsorcery.combat.rules.HoldRules;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlow;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.FollowUpChoice;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.TurnRound;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.dev.testui.Endless;
import com.sorcery.epicfightsorcery.dev.testui.EnemyWatch;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.EnergyKey;
import com.sorcery.epicfightsorcery.energy.focus.FocusSigns;
import com.sorcery.epicfightsorcery.energy.focus.HitReport;
import com.sorcery.epicfightsorcery.energy.focus.StanceWindup;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpState;
import com.sorcery.epicfightsorcery.energy.skills.CursedRunState;
import com.sorcery.epicfightsorcery.energy.skills.Debt;
import com.sorcery.epicfightsorcery.energy.skills.EnergyRules;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.HeavyGroundState;
import com.sorcery.epicfightsorcery.energy.skills.KeptShot;
import com.sorcery.epicfightsorcery.energy.skills.Rebound;
import com.sorcery.epicfightsorcery.energy.skills.ReboundRules.AtTheWall;
import com.sorcery.epicfightsorcery.energy.skills.Redirect;
import com.sorcery.epicfightsorcery.energy.skills.SentShot;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyState;
import com.sorcery.epicfightsorcery.energy.skills.StrideState;
import com.sorcery.epicfightsorcery.energy.skills.WallVaultState;
import com.sorcery.epicfightsorcery.energy.skills.WardingRing;
import com.sorcery.epicfightsorcery.energy.vow.OvertimeClock;
import com.sorcery.epicfightsorcery.progress.hint.LastWordsState;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * Data attachments: extra data that NeoForge keeps on an entity for a mod. First use of this
 * API in the repo (roadmap step 1.2).
 * <p>
 * An attachment type says what is stored, what a fresh value looks like and whether it is saved.
 * Read one with {@code player.getData(TYPE)}; for Sorcery state use
 * {@link com.sorcery.epicfightsorcery.core.data.SorceryPlayers} instead of these fields.
 */
public final class SorceryAttachments {
    private SorceryAttachments() {}

    public static final DeferredRegister<AttachmentType<?>> REGISTRY =
        DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, EpicFightSorcery.MOD_ID);

    /**
     * {@code epicfight_sorcery:player_data}: the server's store of all Sorcery state.
     * <ul>
     *   <li>{@code serialize(CODEC)} saves it inside the player's own save file.</li>
     *   <li>{@code copyOnDeath()} carries it over to the new player entity after a death.
     *       Without it NeoForge drops attachments on death, which is how a Sorcerer once stopped
     *       being one. The meters that death should clear are reset afterwards in
     *       {@code SorceryDataEvents}.</li>
     * </ul>
     * The lambda is written out instead of {@code SorceryData::new} because {@code builder} has
     * two overloads and the short form does not tell the compiler which one is meant.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SorceryData>> PLAYER_DATA =
        REGISTRY.register("player_data", () -> AttachmentType.builder(() -> new SorceryData())
            .serialize(SorceryData.CODEC)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:client_view}: on a client, the last copy of a player's state that
     * the server sent. It has no serializer, so it is never saved; the server sends it again
     * whenever the client gets a new player entity.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SorceryView>> CLIENT_VIEW =
        REGISTRY.register("client_view", () -> AttachmentType.builder(() -> SorceryView.DEFAULT).build());

    /**
     * {@code epicfight_sorcery:combat_state}: on the server, the fights a player is in right now
     * (roadmap step 2.2). Use {@link com.sorcery.epicfightsorcery.combat.rules.CombatTracker} to read it.
     * <p>
     * It has no serializer and no {@code copyOnDeath()} on purpose: a player who logs out or
     * dies comes back with no open fight.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CombatState>> COMBAT_STATE =
        REGISTRY.register("combat_state", () -> AttachmentType.builder(() -> new CombatState()).build());

    /**
     * {@code epicfight_sorcery:last_words}: on the server, when a dying Cursed mob last spoke to
     * this player ({@code progress/hint/LastWords}). Unsaved and not copied on death.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<LastWordsState>> LAST_WORDS =
        REGISTRY.register("last_words", () -> AttachmentType.builder(() -> new LastWordsState()).build());

    /**
     * {@code epicfight_sorcery:show_all_style_goals}: on the server, whether this player's book
     * is told to show the goal of every step of the style ladder ({@code /sorcery test goals},
     * a test tool). Unsaved and not copied on death: {@code dev/testui/KeptSwitches} presses the switch again after a relog or a respawn.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SHOW_ALL_STYLE_GOALS =
        REGISTRY.register("show_all_style_goals", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:energy_key}: on the server, a player's energy key: held or not, and whether a
     * short press is waiting for a blow. Use
     * {@link com.sorcery.epicfightsorcery.energy.focus.FocusCharge} to read and set it. Unsaved and not copied on death:
     * after a relog or a respawn the key counts as released, and nothing waits, until the client says otherwise.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EnergyKey>> ENERGY_KEY =
        REGISTRY.register("energy_key", () -> AttachmentType.builder(() -> new EnergyKey()).build());

    /**
     * {@code epicfight_sorcery:skill_key}: on the server, a player's skill key, the key of the skills of cursed energy: held or
     * not, and with the switch whether it is on. Use {@link com.sorcery.epicfightsorcery.energy.skills.SkillKey} to read and set it.
     * Unsaved and not copied on death, like the energy key above.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SkillKeyState>> SKILL_KEY =
        REGISTRY.register("skill_key", () -> AttachmentType.builder(() -> new SkillKeyState()).build());

    /** {@code epicfight_sorcery:cursed_run}: on the server, how long this player's cursed sprint goes on and when the next may begin ({@code energy/skills/CursedRun}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CursedRunState>> CURSED_RUN =
        REGISTRY.register("cursed_run", () -> AttachmentType.builder(() -> new CursedRunState()).build());

    /** {@code epicfight_sorcery:cursed_jump}: on the server, where this player is in his cursed jump ({@code energy/skills/CursedJump}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CursedJumpState>> CURSED_JUMP =
        REGISTRY.register("cursed_jump", () -> AttachmentType.builder(() -> new CursedJumpState()).build());

    /**
     * {@code epicfight_sorcery:skill_trials}: on the server, which skills of cursed energy this player tries though the server
     * has them switched off ({@code energy/skills/SkillTrials}, a test tool). Unsaved: {@code dev/testui/KeptSwitches} presses the switches
     * again after a relog; after a death it is carried over there.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<EnergySkill>>> SKILL_TRIALS =
        REGISTRY.register("skill_trials", () -> AttachmentType.<Set<EnergySkill>>builder(() -> EnumSet.noneOf(EnergySkill.class)).build());

    /** {@code epicfight_sorcery:rubble_in_his_hands}: on the server, the stone this player lifts now ({@code energy/skills/Rubble}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<RubbleStone>>> RUBBLE_IN_HIS_HANDS =
        REGISTRY.register("rubble_in_his_hands", () -> AttachmentType.<Optional<RubbleStone>>builder(() -> Optional.empty()).build());

    /**
     * {@code epicfight_sorcery:view_sent}: on the server, what this player's clients were last told
     * ({@code SorceryPlayers.syncIfChanged} compares it with the player every tick). Empty until
     * the first sync; unsaved, so a new player entity starts empty.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<SorceryView>>> VIEW_SENT =
        REGISTRY.register("view_sent", () -> AttachmentType.builder(() -> Optional.<SorceryView>empty()).build());

    /**
     * {@code epicfight_sorcery:stance_windup}: on the server, the wind-up of the stance a
     * Sorcerer takes on entering battle mode. Use
     * {@link com.sorcery.epicfightsorcery.energy.focus.FocusCharge} to read it. Unsaved and not copied on
     * death: a stance does not survive a relog or a respawn.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StanceWindup>> STANCE_WINDUP =
        REGISTRY.register("stance_windup", () -> AttachmentType.builder(() -> new StanceWindup()).build());

    /**
     * {@code epicfight_sorcery:last_hit}, {@code last_hit_taken} and {@code last_block}: on the
     * server, the last melee hit this player landed, the last hit they took and the last block
     * they paid for, remembered for the test panel. No rule reads them. Unsaved and kept on the
     * player entity, so each is empty again after a relog or a death.
     * <p>
     * They are attachments and not maps keyed by the player object: Minecraft gives a respawned
     * player the id of the dead one, and two entities with the same id count as equal, so a map
     * would hand the dead player's entry to the new one.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<HitReport.LastHit>>> LAST_HIT =
        REGISTRY.register("last_hit", () -> AttachmentType.builder(() -> Optional.<HitReport.LastHit>empty()).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<HitReport.LastHitTaken>>> LAST_HIT_TAKEN =
        REGISTRY.register("last_hit_taken", () -> AttachmentType.builder(() -> Optional.<HitReport.LastHitTaken>empty()).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<GuardDebug.LastBlock>>> LAST_BLOCK =
        REGISTRY.register("last_block", () -> AttachmentType.builder(() -> Optional.<GuardDebug.LastBlock>empty()).build());

    /**
     * {@code epicfight_sorcery:parry_timer}: on the server, when this player last raised the
     * guard and whether that opened a parry window. A rule reads it ({@code combat/guard/CeGuardSkill}).
     * Unsaved, so a relog or a death starts fresh.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ParryTimer>> PARRY_TIMER =
        REGISTRY.register("parry_timer", () -> AttachmentType.builder(() -> new ParryTimer()).build());

    /**
     * {@code epicfight_sorcery:defense_state}: on the server, until when the next punch of this player answers a blow
     * that was stopped or dodged ({@code combat/defense/StyleDefense}). Unsaved, so a relog or a death starts fresh.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DefenseState>> DEFENSE_STATE =
        REGISTRY.register("defense_state", () -> AttachmentType.builder(() -> new DefenseState()).build());

    /**
     * {@code epicfight_sorcery:perfect_dodge}: on the server, whether this player's next dodge in time may be a perfect one, or needs
     * a blow of his own first ({@code combat/defense/PerfectDodges}), and the test switch that does without it. Unsaved, so a relog starts fresh.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<PerfectDodgeLimit>> PERFECT_DODGE =
        REGISTRY.register("perfect_dodge", () -> AttachmentType.builder(() -> new PerfectDodgeLimit()).build());

    /**
     * {@code epicfight_sorcery:hold_rules}: on the server, on an enemy: how long a Sorcerer holds him and when
     * it is his turn ({@code combat/rules/HoldStun}). Unsaved: after a reload everybody is free.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HoldRules>> HOLD_RULES =
        REGISTRY.register("hold_rules", () -> AttachmentType.builder(() -> new HoldRules()).build());

    /** {@code epicfight_sorcery:stored_pulse}: on the server, what the player's guard has kept of the blows it stopped, in points of health ({@code energy/skills/StoredPulse}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> STORED_PULSE =
        REGISTRY.register("stored_pulse", () -> AttachmentType.builder(() -> 0.0F).build());

    /** {@code epicfight_sorcery:shot_in_orb}: on the server, the shot that waits at the player's shoulder ({@code energy/skills/KeptShot}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<KeptShot.InOrb>>> SHOT_IN_ORB =
        REGISTRY.register("shot_in_orb", () -> AttachmentType.<Optional<KeptShot.InOrb>>builder(() -> Optional.empty()).build());

    /** {@code epicfight_sorcery:sent_shot}: on the server, on a shot: how much of its damage it does since a player sent it off ({@code energy/skills/SentShot}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<SentShot.Strength>>> SENT_SHOT =
        REGISTRY.register("sent_shot", () -> AttachmentType.<Optional<SentShot.Strength>>builder(() -> Optional.empty()).build());

    /** {@code epicfight_sorcery:held_still}: on the server, on somebody Epic Fight does not animate: ticks he is still held ({@code combat/rules/HeldStill}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> HELD_STILL =
        REGISTRY.register("held_still", () -> AttachmentType.builder(() -> 0).build());

    /** {@code epicfight_sorcery:killing_blows}: on the server, on the player: whom his closing blows have just killed ({@code combat/rules/KillingBlow}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<KillingBlow.State>> KILLING_BLOWS =
        REGISTRY.register("killing_blows", () -> AttachmentType.builder(() -> new KillingBlow.State()).build());

    /** {@code epicfight_sorcery:last_hold}: the last enemy this player held, for the test panel. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<HoldStun.LastHold>>> LAST_HOLD =
        REGISTRY.register("last_hold", () -> AttachmentType.builder(() -> Optional.<HoldStun.LastHold>empty()).build());

    /** {@code epicfight_sorcery:last_parry_check}: how the last hit on the guard was judged, for the test panel and the fight log. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<GuardDebug.LastParryCheck>>> LAST_PARRY_CHECK =
        REGISTRY.register("last_parry_check", () -> AttachmentType.builder(() -> Optional.<GuardDebug.LastParryCheck>empty()).build());

    /**
     * {@code epicfight_sorcery:last_impact} and {@code last_finisher}: on the server, what the
     * last second impact of Divergent Fist came to and what the last hit of a ground combo did,
     * remembered for the test panel like the three above. No rule reads them. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<DivergentFist.LastImpact>>> LAST_IMPACT =
        REGISTRY.register("last_impact", () -> AttachmentType.builder(() -> Optional.<DivergentFist.LastImpact>empty()).build());
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<FightingStyleEffects.LastFinisher>>> LAST_FINISHER =
        REGISTRY.register("last_finisher", () -> AttachmentType.builder(() -> Optional.<FightingStyleEffects.LastFinisher>empty()).build());
    /** {@code epicfight_sorcery:last_hit_stop}: the last hit-stop of a player, for the test panel too. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<HitStop.LastHitStop>>> LAST_HIT_STOP =
        REGISTRY.register("last_hit_stop", () -> AttachmentType.builder(() -> Optional.<HitStop.LastHitStop>empty()).build());

    /**
     * {@code epicfight_sorcery:special_cast}: on the server, the special move a player is in, or
     * the last one ({@code combat/special/SpecialMoves}). Unsaved and not copied on death.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SpecialCast>> SPECIAL_CAST =
        REGISTRY.register("special_cast", () -> AttachmentType.builder(() -> SpecialCast.none()).build());

    /**
     * {@code epicfight_sorcery:flash_memory}: on the server, what the gauge of Black Flash remembers from one moment to the
     * next beside its saved value: the lock of a full one, his last blows ({@code combat/flash/FlashGauge}). Unsaved and not copied on death.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FlashGauge.Memory>> FLASH_MEMORY =
        REGISTRY.register("flash_memory", () -> AttachmentType.builder(() -> new FlashGauge.Memory()).build());

    /**
     * {@code epicfight_sorcery:flash_hold}: on both sides, somebody whom a Black Flash has just met, and until when its picture holds
     * him ({@code combat/flash/FlashHold}). Unsaved: it is over in a second.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FlashHold>> FLASH_HOLD =
        REGISTRY.register("flash_hold", () -> AttachmentType.builder(() -> FlashHold.NONE).build());

    /**
     * {@code epicfight_sorcery:flash_coming}: on the client, the Black Flash that is about to land by or on this player
     * ({@code combat/flash/FlashComing}). Unsaved: it is over in half a second.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FlashComing>> FLASH_COMING =
        REGISTRY.register("flash_coming", () -> AttachmentType.builder(() -> FlashComing.NONE).build());

    /**
     * {@code epicfight_sorcery:feet_held_until}: on the server, the game time up to which the feet of this mob stand, because somebody in
     * the Zone is about to land a Black Flash on it ({@code combat/special/FlashCheck}). Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FEET_HELD_UNTIL =
        REGISTRY.register("feet_held_until", () -> AttachmentType.builder(() -> 0L).build());

    /**
     * {@code epicfight_sorcery:special_flash_impact}: on both sides, for how many seconds a player's special waits because its blow was a
     * Black Flash. It comes with {@link #SPECIAL_OUTCOME} and is none for every other special. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FlashImpact>> SPECIAL_FLASH_IMPACT =
        REGISTRY.register("special_flash_impact", () -> AttachmentType.builder(() -> FlashImpact.NONE).build());

    /**
     * {@code epicfight_sorcery:zone_state}: on the server, the Zone a player is in after a Black Flash, and the sleep of his gauge after
     * it ({@code combat/flash/Zone}). Unsaved and not copied on death: both end it.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ZoneState>> ZONE_STATE =
        REGISTRY.register("zone_state", () -> AttachmentType.builder(() -> new ZoneState()).build());

    /**
     * {@code epicfight_sorcery:zone_look}: on the server, what this player wants his Zone to look like on his body
     * ({@code combat/flash/ZoneLookPayload}). Unsaved: his own computer keeps it, and says it again for a new body.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ZoneLook>> ZONE_LOOK =
        REGISTRY.register("zone_look", () -> AttachmentType.builder(() -> ZoneLook.SPIKES).build());

    /**
     * {@code epicfight_sorcery:flash_step_notice}: on the server, that the step of Black Flash is open and he has not been told yet: the game
     * time from which on he may be ({@code combat/flash/FlashStep}). Absent for everybody else. Saved, and kept after death: he is told in any case.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FLASH_STEP_NOTICE =
        REGISTRY.register("flash_step_notice", () -> AttachmentType.<Long>builder(() -> 0L)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:no_zone_for_test}: on the server, whether a Black Flash of this player opens no Zone
     * ({@code /sorcery test zone}, a test tool; {@code combat/flash/Zone}). Unsaved, and carried over a death there.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NO_ZONE_FOR_TEST =
        REGISTRY.register("no_zone_for_test", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:no_series_flash_for_test}: on the server, whether the end of a series is never a Black Flash for this player
     * ({@code /sorcery test seriesflash}, a test tool; {@code combat/special/BlackFlash}). Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NO_SERIES_FLASH_FOR_TEST =
        REGISTRY.register("no_series_flash_for_test", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:no_flash_check_for_test}: on the server, whether this player holds nobody's feet before a Black Flash in the Zone
     * ({@code /sorcery test flashcheck}, a test tool; {@code combat/special/FlashCheck}). Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NO_FLASH_CHECK_FOR_TEST =
        REGISTRY.register("no_flash_check_for_test", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:no_black_flash_for_test}: on the server, whether this player goes without Black Flash
     * ({@code /sorcery test flash}, a test tool; {@code combat/flash/FlashGauge}). Unsaved, and carried over a death there.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NO_BLACK_FLASH_FOR_TEST =
        REGISTRY.register("no_black_flash_for_test", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:focus_signs}: on the client, what the player's own game was told about his
     * Focus beyond its number: the key, the mix, a doubled gain, the ring at the crosshair ({@code energy/focus/FocusSigns}). Unsaved and not
     * copied on death; the server tells a new player entity again.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<FocusSigns>> FOCUS_SIGNS =
        REGISTRY.register("focus_signs", () -> AttachmentType.builder(() -> new FocusSigns()).build());

    /**
     * {@code epicfight_sorcery:special_outcome}: on both sides, what a player's special has come to so far:
     * how long he stands open after it depends on that ({@code combat/special/SpecialTiming}). Unsaved; the server
     * tells the clients.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BlowOutcome>> SPECIAL_OUTCOME =
        REGISTRY.register("special_outcome", () -> AttachmentType.builder(() -> BlowOutcome.MISSED).build());

    /**
     * {@code epicfight_sorcery:turn_round}: on both sides, whom somebody goes round in his special or his dodge, and how far his body has turned
     * ({@code combat/special/TurnRound}). Each side works it out by itself, so nothing is sent. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<TurnRound.Round>>> TURN_ROUND =
        REGISTRY.register("turn_round", () -> AttachmentType.builder(() -> Optional.<TurnRound.Round>empty()).build());

    /**
     * {@code epicfight_sorcery:sprint_left_out}: on both sides, how many seconds of its clip the player's hit out of a sprint
     * leaves out at the beginning, because somebody is near ({@code combat/fist/SprintStartPayload}). Unsaved; the server tells
     * the clients.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Float>> SPRINT_LEFT_OUT =
        REGISTRY.register("sprint_left_out", () -> AttachmentType.builder(() -> 0.0F).build());

    /**
     * {@code epicfight_sorcery:sprint_aims_at}: on both sides, the entity the player's hit out of a sprint goes at ({@code combat/fist/RunAim}), or
     * {@link RunAim#NOBODY}. Told together with the one above. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> SPRINT_AIMS_AT =
        REGISTRY.register("sprint_aims_at", () -> AttachmentType.builder(() -> RunAim.NOBODY).build());

    /**
     * {@code epicfight_sorcery:chase}: on the server, the Trickster's chase: how many leaps it has had and
     * which one may follow ({@code combat/special/Chasing}). Unsaved and not copied on death.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<ChaseState>> CHASE =
        REGISTRY.register("chase", () -> AttachmentType.builder(() -> new ChaseState()).build());

    /**
     * {@code epicfight_sorcery:special_cooldowns}: which of this player's specials have to wait and for how long, on the server and, told by it, on
     * his own client ({@code combat/special/SpecialCooldowns}). Unsaved and not copied on death.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<SpecialCooldown>>> SPECIAL_COOLDOWNS =
        REGISTRY.register("special_cooldowns", () -> AttachmentType.builder(() -> List.<SpecialCooldown>of()).build());

    /**
     * {@code epicfight_sorcery:no_cooldowns_for_test}: on the server, whether no special of this player has to wait
     * ({@code /sorcery test cooldowns}, a test tool; {@code combat/special/SpecialCooldowns}). Unsaved: {@code dev/testui/KeptSwitches} presses the switch again after a relog; after a death it is carried over there.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> NO_COOLDOWNS_FOR_TEST =
        REGISTRY.register("no_cooldowns_for_test", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:client_chase_next}: on a client, what the server last said the special key
     * gives after a hit or a leap that has landed. Unsaved; a new player entity starts with none.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<FollowUpChoice>>> CLIENT_CHASE_NEXT =
        REGISTRY.register("client_chase_next", () -> AttachmentType.builder(() -> Optional.<FollowUpChoice>empty()).build());

    /**
     * {@code epicfight_sorcery:client_sprint_ticks}: on a client, for how many ticks its own player
     * has been sprinting ({@code combat/special/SpecialMoves}). Epic Fight keeps this count on the server
     * only. Unsaved; a new player entity starts at 0.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> CLIENT_SPRINT_TICKS =
        REGISTRY.register("client_sprint_ticks", () -> AttachmentType.builder(() -> 0).build());

    /**
     * {@code epicfight_sorcery:airborne}: on the server and on a client for its own player, whether a blow has thrown him off the
     * floor or he has left it by himself ({@code combat/rules/Airborne}). Unsaved; a new player entity starts anew.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AirborneState>> AIRBORNE =
        REGISTRY.register("airborne", () -> AttachmentType.builder(() -> new AirborneState()).build());

    /**
     * {@code epicfight_sorcery:client_series_clip}: on a client, the special that has gone on with the running series of
     * ordinary hits ({@code combat/special/Chasing.isInASeries}). Unsaved; a new player entity starts with none.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<String>>> CLIENT_SERIES_CLIP =
        REGISTRY.register("client_series_clip", () -> AttachmentType.builder(() -> Optional.<String>empty()).build());

    /**
     * {@code epicfight_sorcery:debug_mode}: on the server, whether debug mode is on for this
     * player ({@code /sorcery test}). Use
     * {@link com.sorcery.epicfightsorcery.dev.testui.TestUi} to read and set it: a player who never
     * switched it has no value here, and the starting value depends on how the game was started.
     * Saved with the player and kept after death, so a choice is made once.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> DEBUG_MODE =
        REGISTRY.register("debug_mode", () -> AttachmentType.builder(() -> Boolean.FALSE)
            .serialize(Codec.BOOL)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:test_switches}: on the server, the words of the test switches that are not as usual for this
     * player, so that they are his again after he left the world or died ({@code dev/testui/KeptSwitches}). Saved with the player
     * and kept after death; a player who never switched one has no value here.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<List<String>>> TEST_SWITCHES =
        REGISTRY.register("test_switches", () -> AttachmentType.<List<String>>builder(() -> List.of())
            .serialize(Codec.STRING.listOf())
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:enemy_status}: on the server, whether this player switched the window
     * "Enemy" on ({@code dev/testui/TestSwitch}). Saved and kept after death like debug mode, so that it
     * does not go off in the middle of a test.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> ENEMY_STATUS =
        REGISTRY.register("enemy_status", () -> AttachmentType.builder(() -> Boolean.FALSE)
            .serialize(Codec.BOOL)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:energy_paid_at}: on the server, the game time at which this player last paid cursed
     * energy for a skill ({@code energy/focus/CursedEnergy.spend}); the pool does not refill by itself for a while after it.
     * Unsaved: after a relog or a death nothing was paid.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> ENERGY_PAID_AT =
        REGISTRY.register("energy_paid_at", () -> AttachmentType.<Long>builder(() -> CeModel.NEVER_PAID).build());

    /**
     * {@code epicfight_sorcery:burns_until}: on the server, the game time until which this player's skills are stronger because he paid one with
     * his blood ({@code energy/vow/AshAndBlood}). Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> BURNS_UNTIL =
        REGISTRY.register("burns_until", () -> AttachmentType.<Long>builder(() -> Long.MIN_VALUE).build());

    /** {@code epicfight_sorcery:overtime}: on the server, how long this player's fight has lasted, for the vow of Overtime ({@code energy/vow/Overtime}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<OvertimeClock>> OVERTIME =
        REGISTRY.register("overtime", () -> AttachmentType.builder(OvertimeClock::new).build());

    /**
     * {@code epicfight_sorcery:energy_ran_down_at}: on the server, the game time of the last tick in which this player's pool
     * ran down as a clock ({@code energy/focus/CursedEnergy.runDown}, for borrowed time). In that tick and the next nothing fills the
     * pool, neither a hit nor time. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> ENERGY_RAN_DOWN_AT =
        REGISTRY.register("energy_ran_down_at", () -> AttachmentType.<Long>builder(() -> CeModel.NEVER_PAID).build());

    /**
     * {@code epicfight_sorcery:debt}: on the server, on a player whom a blow should have killed: whom he owes his life to and
     * how many blows are owed ({@code energy/skills/BorrowedTime}); his bar of cursed energy is the clock. Unsaved, and not kept after
     * death: leaving the game lets it fall due.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Debt>> DEBT =
        REGISTRY.register("debt", () -> AttachmentType.builder(() -> Debt.NONE).build());

    /**
     * {@code epicfight_sorcery:borrowed_at}: on the server, the game time at which borrowed time last saved this player; the
     * skill rests after it. Saved, and kept after death: neither a relog nor a death ends the rest.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> BORROWED_AT =
        REGISTRY.register("borrowed_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /**
     * {@code epicfight_sorcery:thrown}: on the server, on somebody a blow of a player has just hurt: who it was, for how long a
     * wall still sends him back, and how fast he went in the last tick ({@code energy/skills/Rebound}). Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Rebound.Thrown>> THROWN =
        REGISTRY.register("thrown", () -> AttachmentType.builder(() -> Rebound.Thrown.NONE).build());

    /**
     * {@code epicfight_sorcery:at_the_wall}: on the server, on somebody a wall has sent back: where to, for how long he still hangs there, and for how long he has
     * stood since ({@code energy/skills/Rebound}). While it is there no wall sends him back again. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<AtTheWall>> AT_THE_WALL =
        REGISTRY.register("at_the_wall", () -> AttachmentType.builder(() -> AtTheWall.OVER).build());

    /**
     * {@code epicfight_sorcery:quarrel}: on the server, on a mob: whom he fights in place of the player after a Redirect, and
     * for how long still ({@code energy/skills/Redirect}). Unsaved: after a reload everybody remembers the player.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Redirect.Quarrel>> QUARREL =
        REGISTRY.register("quarrel", () -> AttachmentType.builder(() -> Redirect.Quarrel.NONE).build());

    /**
     * {@code epicfight_sorcery:cooldowns_told}: on a player's own client, which of his skills rest and from when until when, and which a
     * tester has switched for himself; on the server, what this client was told of it. Use {@link com.sorcery.epicfightsorcery.combat.cooldown.Cooldown} and
     * {@link EnergySkill#has} to ask. Unsaved.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<CooldownsPayload>> COOLDOWNS_TOLD =
        REGISTRY.register("cooldowns_told", () -> AttachmentType.builder(() -> CooldownsPayload.NOTHING).build());

    /**
     * {@code epicfight_sorcery:broke_free_at}: the game time at which this player last broke free of a stun
     * ({@code energy/skills/BreakFree}); the skill rests after it. On the server.
     * Saved, and kept after death: neither a relog nor a death ends the rest.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> BROKE_FREE_AT =
        REGISTRY.register("broke_free_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:warding_ring}: on the server, the ring this player has drawn on the ground ({@code energy/skills/WardingRing}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Optional<WardingRing.Drawn>>> WARDING_RING =
        REGISTRY.register("warding_ring", () -> AttachmentType.<Optional<WardingRing.Drawn>>builder(() -> Optional.empty()).build());

    /**
     * {@code epicfight_sorcery:ring_drawn_at}: the game time at which this player drew the last ring, from which it rests.
     * Saved, and kept after death: neither a relog nor a death ends the rest.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> RING_DRAWN_AT =
        REGISTRY.register("ring_drawn_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:surged_at}: the game time of the last Energy surge ({@code energy/skills/EnergySurge}), from which it rests. Saved, and kept after death: neither a relog nor a death ends the rest. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SURGED_AT =
        REGISTRY.register("surged_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:presence_at}: the game time of the last Cursed presence ({@code energy/skills/CursedPresence}), from which it rests. Saved, and kept after death: neither a relog nor a death ends the rest. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> PRESENCE_AT =
        REGISTRY.register("presence_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:hushed_until}: on the server, on a creeper: until this game time its fuse burns backwards. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> HUSHED_UNTIL =
        REGISTRY.register("hushed_until", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED).build());

    /** {@code epicfight_sorcery:shrouded_at}: the game time of the last Cursed shroud ({@code energy/skills/CursedShroud}), from which it rests. Saved, and kept after death: neither a relog nor a death ends the rest. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SHROUDED_AT =
        REGISTRY.register("shrouded_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:feinted_at}: the game time of the last Afterimage feint ({@code energy/skills/AfterimageFeint}), from which it rests. Saved, and kept after death, like that of the shroud. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> FEINTED_AT =
        REGISTRY.register("feinted_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED)
            .serialize(Codec.LONG)
            .copyOnDeath()
            .build());

    /** {@code epicfight_sorcery:shrouded_until}: on the server, the game time at which the shroud round this player ends. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SHROUDED_UNTIL =
        REGISTRY.register("shrouded_until", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED).build());

    /** {@code epicfight_sorcery:sneaked}: on the server, there while the sneak key was down in the tick before. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> SNEAKED =
        REGISTRY.register("sneaked", () -> AttachmentType.<Boolean>builder(() -> false).build());

    /** {@code epicfight_sorcery:skill_key_down_at}: on the server, the game time of the first of two taps of the skill key ({@code energy/skills/CursedSense}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> SKILL_KEY_DOWN_AT =
        REGISTRY.register("skill_key_down_at", () -> AttachmentType.<Long>builder(() -> EnergyRules.NEVER_USED).build());

    /** {@code epicfight_sorcery:strides}: on both sides, whether a fluid carries this player ({@code energy/skills/SurfaceStride}); there while he has the skill key on. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<StrideState>> STRIDES =
        REGISTRY.register("strides", () -> AttachmentType.builder(() -> new StrideState()).build());

    /** {@code epicfight_sorcery:wall_vault}: on the server, his kicks off walls until he lands ({@code energy/skills/WallVault}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<WallVaultState>> WALL_VAULT =
        REGISTRY.register("wall_vault", () -> AttachmentType.builder(() -> new WallVaultState()).build());

    /** {@code epicfight_sorcery:heavy_ground}: on the server, how high he was and the mire he has made ({@code energy/skills/HeavyGround}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<HeavyGroundState>> HEAVY_GROUND =
        REGISTRY.register("heavy_ground", () -> AttachmentType.builder(() -> new HeavyGroundState()).build());

    /** {@code epicfight_sorcery:sky_hangs}: on the server, how many blows have held him up since he left the ground ({@code energy/skills/SkyHang}). Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> SKY_HANGS =
        REGISTRY.register("sky_hangs", () -> AttachmentType.<Integer>builder(() -> 0).build());

    /**
     * {@code epicfight_sorcery:endless}: on the server, which meters of this player never run out
     * ({@code dev/testui/Endless}, a test tool). Unsaved: {@code dev/testui/KeptSwitches} presses the switches again after a relog; after a death it is carried over there.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Set<Endless.Meter>>> ENDLESS =
        REGISTRY.register("endless", () -> AttachmentType.<Set<Endless.Meter>>builder(() -> EnumSet.noneOf(Endless.Meter.class)).build());

    /** {@code epicfight_sorcery:enemy_watch}: on the server, the enemy that window is about and how long his last stun was. Unsaved. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<EnemyWatch>> ENEMY_WATCH =
        REGISTRY.register("enemy_watch", () -> AttachmentType.builder(() -> new EnemyWatch()).build());

    /**
     * {@code epicfight_sorcery:test_panel_sent}: on the server, whether the rows of the test
     * panel were sent to the client of this player entity. Unsaved and not copied on death: a
     * new player entity, after a relog or a respawn, gets the rows again at once.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> TEST_PANEL_SENT =
        REGISTRY.register("test_panel_sent", () -> AttachmentType.builder(() -> Boolean.FALSE).build());

    /**
     * {@code epicfight_sorcery:client_test_panel}: on a client, the rows of the test panel the
     * server sent last for the local player. Unsaved; a new player entity starts with "off".
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<TestPanel.Snapshot>> CLIENT_TEST_PANEL =
        REGISTRY.register("client_test_panel", () -> AttachmentType.builder(() -> TestPanel.Snapshot.OFF).build());
}
