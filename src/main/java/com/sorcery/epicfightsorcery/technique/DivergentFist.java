package com.sorcery.epicfightsorcery.technique;

import static com.sorcery.epicfightsorcery.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.text.NumberText.percent;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusGain;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.FightVerdict;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.Stuns;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.fist.HitSplash;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.flash.FlashHold;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.hitstop.HitStop;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.sound.BlowSounds;
import com.sorcery.epicfightsorcery.special.SpecialBlows;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.DoubleSupplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;

/**
 * Divergent Fist in the running game (roadmap steps 3.2 and 3.3; build plan blocks 1 and 2):
 * a moment after a Sorcerer's fist lands, a second impact of cursed energy hits the same target
 * and stuns it. How many such impacts one full Focus holds is the Sorcerer's step on the style
 * ladder ({@code fist/StyleLadder}).
 * <p>
 * This class only connects, like {@code ce/FocusCharge}: every number and every yes or no
 * comes from {@link DivergentFistRules}. One hit goes through three moments here:
 * <ol>
 *   <li>{@link #planHit}: just before the hit, {@code FocusCharge} asks how much of the Focus
 *       the hit takes. If a second impact follows, that is remembered.</li>
 *   <li>{@link #landed}: the hit has dealt its damage. The second impact is put on the player's
 *       waiting list, one second ahead with the default config.</li>
 *   <li>{@link #strike}: the player tick finds the impact due and delivers it.</li>
 * </ol>
 * Everything runs on the server. What a player sees and hears are the sound and the hit-stop with the picture of
 * the blow ({@code client/fx/StyleHits}); the numbers are in the fight log.
 */
public final class DivergentFist {
    private DivergentFist() {}

    /**
     * The damage type of the second impact, {@code epicfight_sorcery:divergent_fist}. It is a
     * data file ({@code data/epicfight_sorcery/damage_type/divergent_fist.json}), which is how
     * Minecraft has defined damage types since 1.19.4.
     * <p>
     * The mod has its own type so that the second impact is not mistaken for a punch. Vanilla's
     * "player attack" type would make {@code FocusCharge} spend the Focus on it and
     * {@code CursedEnergy} pay cursed energy for it, as if it were a second fist hit.
     */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "divergent_fist"));

    /**
     * A hit that a second impact follows, remembered from just before the hit until it has landed.
     *
     * @param focusSpent the share of the Focus the impact is worth
     * @param paid       what the hit took from the Focus: the same, or nothing in the Zone
     */
    private record Armed(LivingEntity target, long gameTime, StyleStep step, float focusSpent, float focusLeft, float paid) {}

    /** A second impact that is waiting for its tick. */
    private record Pending(LivingEntity target, StyleStep step, float focusSpent, float paid, long punchedAt) {}

    /**
     * What a second impact came to.
     *
     * @param landed  false when it never reached the target (the target was gone, or blocked it)
     * @param damage  the health the target lost
     * @param stunned true when the target was stunned
     * @param killed  true when the impact killed the target
     */
    public record Impact(boolean landed, float damage, boolean stunned, boolean killed) {
        static final Impact MISSED = new Impact(false, 0.0F, false, false);
    }

    /**
     * The last second impact of a player, for the test panel. Nothing in the rules reads it.
     * Kept in {@code SorceryAttachments.LAST_IMPACT}.
     *
     * @param targetName  what it was aimed at
     * @param impact      what it came to
     * @param stunSeconds how long it stunned, 0 when it did not
     * @param gameTime    the level's game time when it was delivered
     */
    public record LastImpact(String targetName, Impact impact, float stunSeconds, long gameTime) {}

    // One entry per player in each map. All three are used from the server thread only. A
    // WeakHashMap forgets a player by itself once the player object is gone, for example after
    // a logout. A death is different: the respawned player is a new object with the dead one's
    // id, two entities with the same id are equal, and so the new player would be handed the
    // dead one's entries (the trap in AGENTS.md). forgetAfterDeath removes them at the respawn.

    /** Between "just before the hit" and "the hit has landed", both in the same tick. */
    private static final Map<ServerPlayer, Armed> ARMED = new WeakHashMap<>();

    /** The game time a second impact was last started at, for the "once per swing" rule. */
    private static final Map<ServerPlayer, Long> FIRED_AT = new WeakHashMap<>();

    /** The same rule for a swing that meets its enemies one after the other. */
    private static final OncePerSwing FIRED_IN_SWING = new OncePerSwing();

    /** The second impacts that are on their way. */
    private static final Map<ServerPlayer, DelayedQueue<Pending>> WAITING = new WeakHashMap<>();

    private static final DoubleSupplier NOTHING_MORE = () -> 0.0;

    /** True only while {@link #strike} is dealing the second impact's damage. */
    private static boolean striking;

    /** While {@link #striking}: the entity the second impact is aimed at. */
    private static LivingEntity strikingTarget;

    /** The damage the game says the second impact of this {@link #strike} did to its target's health. */
    private static float strikingDamageApplied;

    /**
     * True while the damage being worked out right now is a second impact and not a punch.
     * <p>
     * The rules about a player's punch ask this, so that none of them takes the impact for one. By
     * its damage type it is none either ({@code combat/MeleeHits}).
     */
    public static boolean isStriking() {
        return striking;
    }

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(DivergentFist::afterHitDealt);
        // A plain vanilla punch, made outside battle mode, never reaches that hook.
        gameBus.addListener(DivergentFist::afterVanillaHitDealt);
        gameBus.addListener(DivergentFist::onPlayerTick);
        gameBus.addListener(DivergentFist::onClone);
        // The second impact's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(DivergentFist::panelRows);
    }

    /** The second impact's rows on the test panel ({@code testui/TestPanelSources}), for a Sorcerer. */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        long now = player.level().getGameTime();
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        DelayedQueue<Pending> queue = WAITING.get(player);
        String onTheirWay = "none";
        if (queue != null && !queue.isEmpty()) {
            onTheirWay = queue.size() + ", next in " + seconds(Math.max(0L, queue.nextDue() - now));
        }
        String last = "none yet";
        LastImpact lastImpact = player.getData(SorceryAttachments.LAST_IMPACT).orElse(null);
        if (lastImpact != null) {
            Impact impact = lastImpact.impact();
            String outcome;
            if (!impact.landed()) {
                outcome = "stopped, no damage";
            } else if (impact.killed()) {
                outcome = oneDecimal(impact.damage()) + " damage, killed";
            } else if (impact.stunned()) {
                outcome = oneDecimal(impact.damage()) + " damage, stun " + oneDecimal(lastImpact.stunSeconds()) + " s";
            } else {
                outcome = oneDecimal(impact.damage()) + " damage, no stun";
            }
            last = outcome + ", " + lastImpact.targetName() + ", " + seconds(Math.max(0L, now - lastImpact.gameTime())) + " ago";
        }
        // The step and how far the next one is are in the group "Style ladder" (fist/StyleLadder).
        StyleStep step = data.getStyleStep();
        panel.section("Divergent Fist")
            // What the second impacts of one full Focus deal together at this step, before armor
            // and the fighting style; it changes with the balance profile.
            .row("Energy of a full Focus", oneDecimal(DivergentFistRules.energyDamage(step, tuning))
                + " damage (" + SorceryConfig.BALANCE.profile().id() + ")")
            .row("Price of a punch", percent(StyleLadderRules.share(step, tuning.ladder())) + "% of the Focus")
            .fightRow("Impacts on their way", onTheirWay)
            .fightRow("Last impact", last);
    }

    private static String seconds(long ticks) {
        return oneDecimal(inSeconds(ticks)) + " s";
    }

    // =====================================================================
    // 1. Just before the hit: how much of the Focus does it take?
    // =====================================================================

    /**
     * Called by {@code FocusCharge} when a Sorcerer's melee hit is about to spend the Focus: with the energy
     * key, or in a special that began with it.
     * The answer says how much of the Focus the hit takes and whether a second impact follows.
     *
     * @param target the entity being hit, or null when the caller has none (a test of the plain
     *               charged hit). Without a target nothing can fire.
     * @param fist   true when the hit is made with a fist, false for a weapon
     */
    public static DivergentFistRules.Plan planHit(ServerPlayer player, LivingEntity target, boolean fist) {
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        float focus = data.getFocus();
        // v0.1 is a fight against mobs: no second impact follows a hit on another player. A weapon
        // hit stays the plain charged hit of milestone M2; a fist hit keeps the Focus.
        boolean hasTarget = target != null && !(target instanceof Player);

        long now = player.level().getGameTime();
        Long firedAt = FIRED_AT.get(player);
        // Once per swing: not again in the same tick, and not for the second enemy a swing meets a tick later.
        boolean firedThisSwing = firedAt != null && firedAt == now || fist && (HitSplash.isStriking() || FIRED_IN_SWING.isDone(player));

        // Every Sorcerer has the first step, so every charged punch on a mob carries energy.
        StyleStep step = data.getStyleStep();
        // A special move that carries energy takes its Focus once, whatever it hits, and all of it. A leap
        // of the Trickster's chase takes a part of its own.
        boolean special = fist && SpecialBlows.isStriking(player);
        float part = special ? SpecialBlows.focusPart(player) : 0.0F;
        DivergentFistRules.Plan plan;
        if (part > 0.0F) {
            plan = DivergentFistRules.planPart(part, focus, hasTarget, SpecialBlows.mayCarryFocus(player, target));
        } else if (special) {
            plan = DivergentFistRules.planSpecial(step, focus, hasTarget, SpecialBlows.mayCarryFocus(player, target), tuning);
        } else if (fist) {
            plan = planFist(player, step, focus, hasTarget, firedThisSwing, tuning);
        } else {
            // The whole bar, and only from an almost full one (the new rules of the Focus).
            plan = DivergentFistRules.planWeaponHit(focus, firedThisSwing, tuning);
        }
        if (plan.fires()) {
            if (special) {
                SpecialBlows.focusSpent(player);
            }
            ARMED.put(player, new Armed(target, now, step, plan.focusSpent() / SpecialBlows.timesTheUsualPrice(player), plan.focusLeft(), Math.max(0.0F, focus - plan.focusLeft())));
            FIRED_AT.put(player, now);
            FIRED_IN_SWING.done(player);
        } else {
            String why = DivergentFistText.notFired(plan, step, focus);
            if (!fist && plan.verdict() == DivergentFistRules.Verdict.FOCUS_TOO_LOW) {
                FightLog.note(player, "The weapon took nothing from the Focus: it holds " + percent(focus) + "%, a weapon needs "
                    + percent(plan.focusNeeded()) + "%.");
            } else if (plan.verdict() == DivergentFistRules.Verdict.FOCUS_TOO_LOW) {
                // The one "did not fire" a tester wonders about: the hit was charged, and still nothing came.
                FightLog.add(player, FightLogText.techniqueFocusTooLow(focus, plan.focusNeeded()), why);
            } else {
                // The others are true of nearly every hit (an empty Focus, a sword): the file is enough.
                FightLog.note(player, why);
            }
        }
        return plan;
    }

    /** An ordinary attack of the bare hands with energy: what it takes from this Focus. In the Zone it takes nothing. */
    public static DivergentFistRules.Plan planFist(ServerPlayer player, StyleStep step, float focus, boolean hasTarget, boolean firedThisSwing,
                                                   DivergentFistRules.Tuning tuning) {
        return Zone.strengthenedIsFree(player) ? DivergentFistRules.planFreeHit(step, focus, hasTarget, firedThisSwing, tuning)
            : DivergentFistRules.planHit(step, focus, true, hasTarget, firedThisSwing, tuning);
    }

    // =====================================================================
    // 2. The hit has landed: put the second impact on the waiting list
    // =====================================================================

    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player != null) {
            // In the "post" event this is the final damage, after the target's armor.
            landed(player, event.getTarget(), event.getModifiedDamage());
        }
    }

    private static void afterVanillaHitDealt(LivingDamageEvent.Post event) {
        if (striking && event.getEntity() == strikingTarget && event.getSource().is(DAMAGE_TYPE)) {
            // The second impact itself: remember what the game says it did, for strike().
            strikingDamageApplied = event.getNewDamage();
            return;
        }
        // Null for everything but a vanilla punch or swing, also for the second impact itself:
        // it has its own damage type, so it can never start a third impact.
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player != null) {
            landed(player, event.getEntity(), event.getNewDamage());
        }
    }

    /**
     * A melee hit of the player has dealt its damage. If the punch carried energy, its
     * second impact is scheduled. Public so that a GameTest can call it with a stand-in player.
     *
     * @param damage the final damage of the fist hit
     */
    public static void landed(ServerPlayer player, LivingEntity target, float damage) {
        Armed armed = ARMED.get(player);
        if (armed == null) {
            return;
        }
        long now = player.level().getGameTime();
        if (armed.gameTime() != now) {
            // Left over from a hit that never landed. It must not be pinned on a later hit.
            // The player's tick normally clears it first, see onPlayerTick.
            ARMED.remove(player);
            giveFocusBack(player, armed.paid());
            return;
        }
        if (armed.target() != target) {
            return;
        }
        ARMED.remove(player);

        if (!DivergentFistRules.impactCanFollow(damage, target.isAlive())) {
            // No second impact can follow: the punch took nothing, or it finished the target by
            // itself. The Focus it took would be burnt for nothing, so it goes back (the same
            // reason as for a punch that does not fire; roadmap question 83).
            boolean punchKilled = damage > 0.0F;
            float back = giveFocusBack(player, armed.paid());
            FIRED_IN_SWING.undo(player);
            if (SpecialBlows.isStriking(player)) {
                SpecialBlows.focusGivenBack(player);
            }
            FightLog.add(player, FightLogText.techniqueNoImpact(punchKilled),
                "Focus given back: " + percent(back) + "%.");
            return;
        }
        int delay = DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());
        WAITING.computeIfAbsent(player, key -> new DelayedQueue<>())
            .add(new Pending(target, armed.step(), armed.focusSpent(), armed.paid(), now), now + delay);
        FightLog.add(player, FightLogText.techniqueFires(armed.paid(), delay),
            DivergentFistText.armed(armed.step(), armed.paid(), armed.focusLeft(), delay));
    }

    /**
     * A second impact without a hit of its own before it: a strengthened special repeats a blow, or sends its energy after a press that came late. The
     * Focus is taken already, and comes back like that of a punch when he dies before it.
     *
     * @param energy the part of a full Focus in it, 0 to 1
     * @param ticks  until it lands
     */
    public static void follows(ServerPlayer player, LivingEntity target, float energy, int ticks) {
        long now = player.level().getGameTime();
        WAITING.computeIfAbsent(player, key -> new DelayedQueue<>())
            .add(new Pending(target, SorceryPlayers.get(player).getStyleStep(), energy, energy, now), now + ticks);
        FightLog.add(player, FightLogText.techniqueFires(energy, ticks), "A strengthened special sends it at " + target.getName().getString() + ".");
    }

    // =====================================================================
    // 3. A second later: the second impact
    // =====================================================================

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        // Nearly always nothing is armed and nothing is waiting, and the tick ends here.
        if ((ARMED.isEmpty() && WAITING.isEmpty()) || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        long now = player.level().getGameTime();
        Armed armed = ARMED.get(player);
        if (armed != null && armed.gameTime() < now) {
            // The punch that carried the energy never landed. A defence only: as Epic Fight and
            // NeoForge order their events today, a hit that is blocked or cancelled never gets as
            // far as taking the Focus, so nothing should be left here. If something is, no
            // impact follows and the Focus goes back.
            ARMED.remove(player);
            float back = giveFocusBack(player, armed.paid());
            FightLog.add(player, FightLogText.techniqueNoImpact(false),
                "The punch never landed. Focus given back: " + percent(back) + "%.");
        }
        if (!WAITING.isEmpty()) {
            tickWaiting(player, now);
        }
    }

    /**
     * One tick for the second impacts of this player. The clock of one stands as long as the picture of a Black Flash holds the enemy it is
     * for: it is the energy of an earlier blow, and in the dark picture nobody would see or feel it. It comes afterwards, where he is then,
     * and several keep the time between them. Public so that a GameTest can let the ticks pass for a stand-in player.
     *
     * @return how many impacts were due
     */
    public static int tickWaiting(ServerPlayer player, long now) {
        DelayedQueue<Pending> queue = WAITING.get(player);
        if (queue != null) {
            queue.postpone(pending -> FlashHold.isHeld(pending.target()), 1L);
        }
        return runDue(player, now);
    }

    /**
     * The game makes a new player object when a player respawns after a death, and also when
     * one comes back from the End. Only the first is a death.
     */
    private static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) {
            return;
        }
        // The dead player is the very object the maps were filled with, so removing by it always
        // finds the entry. The new player is asked too: whether it already carries the dead
        // one's id when this event fires is the game's business, and may change.
        if (event.getOriginal() instanceof ServerPlayer dead) {
            forgetAfterDeath(dead);
        }
        if (event.getEntity() instanceof ServerPlayer respawned) {
            forgetAfterDeath(respawned);
        }
    }

    /**
     * Drops what the dead player left behind: a second impact on its way, and a punch that was
     * armed. Without this the respawned player would inherit them, strike from the respawn
     * point or get Focus back that death had just emptied (roadmap question 85: when the player
     * died during the wait, nothing comes back). Public for a GameTest.
     */
    public static void forgetAfterDeath(ServerPlayer player) {
        TimedHit.forgetAfterDeath(player);
        WAITING.remove(player);
        ARMED.remove(player);
        FIRED_AT.remove(player);
    }

    /**
     * Handles every second impact of this player that is due at {@code gameTime}: it is
     * delivered, or its Focus goes back, or it is lost ({@link DivergentFistRules#whenDue}).
     * Public so that a GameTest can let the delay "pass" without waiting.
     *
     * @return how many impacts were due
     */
    public static int runDue(ServerPlayer player, long gameTime) {
        DelayedQueue<Pending> queue = WAITING.get(player);
        if (queue == null) {
            return 0;
        }
        List<Pending> due = queue.takeDue(gameTime);
        if (queue.isEmpty()) {
            WAITING.remove(player);
        }
        for (Pending pending : due) {
            LivingEntity target = pending.target();
            boolean targetInReach = target.isAlive() && target.level() == player.level();
            switch (DivergentFistRules.whenDue(player.isAlive(), targetInReach)) {
                case STRIKE -> strike(player, target, pending.step(), pending.focusSpent(), gameTime - pending.punchedAt(), true, false, false, true, NOTHING_MORE);
                case FOCUS_BACK -> {
                    // Another punch of the combo, or anything else, finished the target during
                    // the wait. The Focus was not used, so it goes back (roadmap question 85).
                    float back = giveFocusBack(player, pending.paid());
                    FightLog.add(player, FightLogText.secondImpactLost(true),
                        "The target died or left before the impact. Focus given back: "
                            + percent(back) + "% of the "
                            + percent(pending.paid()) + "% the punch took.");
                }
                case LOST -> FightLog.add(player, FightLogText.secondImpactLost(false),
                    "The player died before the impact.");
            }
        }
        return due.size();
    }

    /** How many second impacts of this player are on their way. For tests, and for {@code hint/LastWords}, which waits for them. */
    public static int waiting(ServerPlayer player) {
        DelayedQueue<Pending> queue = WAITING.get(player);
        return queue == null ? 0 : queue.size();
    }

    /**
     * The second impact: damage of the mod's own type, then an Epic Fight stun.
     *
     * @param step        the step the punch was thrown at: it sets the impact's damage and names the line the player reads
     * @param focusSpent the share of the Focus the fist hit took, for the same line
     */
    public static Impact strike(ServerPlayer player, LivingEntity target, StyleStep step, float focusSpent) {
        return strike(player, target, step, focusSpent, -1L, true, false, false, true, NOTHING_MORE);
    }

    /**
     * The same, for one of the enemies a wave runs over ({@code special/GroundWave}).
     *
     * @param energy        the part of a full Focus in it, 0 to 1
     * @param countsAsAKill false when this wave has killed somebody already: it is one kill for the style ladder
     */
    public static Impact strikeInAWave(ServerPlayer player, LivingEntity target, StyleStep step, float energy, boolean countsAsAKill) {
        return strike(player, target, step, energy, -1L, countsAsAKill, false, false, false, NOTHING_MORE);
    }

    /**
     * Cursed energy hurts him, with the mod's own damage type: the second impact, the timed hit and a Black Flash.
     *
     * @return the game's own answer: did he take the hit
     */
    private static boolean hurtWithEnergy(ServerPlayer player, LivingEntity target, float damage) {
        // The player is both the "direct" and the "causing" entity: the kill is theirs.
        DamageSource source = new DamageSource(
            player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE),
            player, player);
        // After any hit a mob ignores weaker damage for half a second (vanilla's
        // "invulnerable time"), and a later punch of the same combo can have landed a moment
        // ago, or the configured delay can be shorter than that half second. Epic Fight's own
        // attacks clear that timer around their damage and put it back
        // (AttackAnimation.java:241-245); the energy does the same.
        int invulnerableBefore = target.invulnerableTime;
        target.invulnerableTime = 0;
        striking = true;
        strikingTarget = target;
        strikingDamageApplied = 0.0F;
        try {
            return target.hurt(source, damage);
        } finally {
            // "finally" runs even if hurt() throws, so the flag can never stay switched on.
            striking = false;
            strikingTarget = null;
            target.invulnerableTime = invulnerableBefore;
        }
    }

    /**
     * Server. The energy of a Black Flash goes in with the fist ({@code special/BlackFlash}). Damage and nothing else: it stuns
     * nobody and pushes nobody, because the blow itself does that.
     */
    public static void energyLands(ServerPlayer player, LivingEntity target, float damage) {
        if (damage > 0.0F) {
            Vec3 motionBefore = target.getDeltaMovement();
            hurtWithEnergy(player, target, damage);
            strikingDamageApplied = 0.0F;
            target.setDeltaMovement(motionBefore);
        }
    }

    /**
     * Server. The blow of a special that lands in this tick is a Black Flash, and that is its energy: when a second impact would follow it, none
     * does, and the Focus it took comes back.
     */
    public static void noImpactFollows(ServerPlayer player, LivingEntity target) {
        long now = player.level().getGameTime();
        // The blow is heard of here before or after this class has put the impact on its list.
        Armed armed = ARMED.get(player);
        DelayedQueue<Pending> queue = WAITING.get(player);
        float paid;
        if (armed != null && armed.target() == target && armed.gameTime() == now) {
            ARMED.remove(player);
            paid = armed.paid();
        } else {
            Optional<Pending> waiting = queue == null ? Optional.empty()
                : queue.takeFirst(pending -> pending.target() == target && pending.punchedAt() == now);
            if (waiting.isEmpty()) {
                return;
            }
            if (queue.isEmpty()) {
                WAITING.remove(player);
            }
            paid = waiting.get().paid();
        }
        SpecialBlows.focusGivenBack(player);
        FightLog.note(player, "The Black Flash is the energy of this blow. Focus given back: " + percent(giveFocusBack(player, paid)) + "%.");
    }

    // =====================================================================
    // 4. The timed hit: the energy lands with the fist
    // =====================================================================

    /**
     * The timed hit of Mastery ({@link TimedHit}): the energy of the punch that touched {@code target} at
     * {@code punchedAt} lands now. If that punch carried energy, its second impact is taken off the waiting list
     * and comes at once. If it was a plain punch, it takes its share of the Focus now.
     * <p>
     * Whoever calls this has checked that both are alive: an impact that finds nobody is lost with its Focus.
     *
     * @param now            the game time of the tap, for the line a tester reads
     * @param stillInTheBlow he is still in the clip of that punch: then he is held with the enemy for a moment
     * @param more           damage that lands together with this energy. Asked only when it is certain that the energy goes in
     * @return the impact; empty when the Focus holds less than a share, and then nothing was taken
     */
    static Optional<Impact> strikeWithTheFist(ServerPlayer player, LivingEntity target, long punchedAt, long now,
                                              boolean stillInTheBlow, DoubleSupplier more) {
        DelayedQueue<Pending> queue = WAITING.get(player);
        Optional<Pending> waiting = queue == null ? Optional.empty()
            : queue.takeFirst(pending -> pending.target() == target && pending.punchedAt() == punchedAt);
        if (queue != null && queue.isEmpty()) {
            WAITING.remove(player);
        }
        if (waiting.isPresent()) {
            return Optional.of(strike(player, target, waiting.get().step(), waiting.get().focusSpent(), now - punchedAt,
                true, true, stillInTheBlow, true, more));
        }
        SorceryData data = SorceryPlayers.get(player);
        StyleStep step = data.getStyleStep();
        // A plain punch has just filled the Focus, and a blow with energy fills nothing (ce/FocusGain). The tap makes
        // this punch a blow with energy after the fact, so its share is taken from the Focus as it stood before the
        // punch. Otherwise "never press first, always tap" would be the cheapest way to send energy.
        float focusBeforeThePunch = Math.max(0.0F, data.getFocus() - FocusGain.gainOfBlowAt(player, punchedAt));
        DivergentFistRules.Plan plan = planFist(player, step, focusBeforeThePunch, true, false, SorceryConfig.divergentTuning());
        if (!plan.fires()) {
            return Optional.empty();
        }
        data.setFocus(plan.focusLeft());
        // He has found the key: the line that shows it is not needed any more.
        data.setKnowsEnergyKey(true);
        return Optional.of(strike(player, target, step, plan.focusSpent(), now - punchedAt, true, true, stillInTheBlow, true, more));
    }

    /**
     * The same, for an impact that a punch scheduled.
     *
     * @param ticksSincePunch ticks since that punch landed, for whoever watches the impact; -1 when not known
     * @param countsAsAKill   does a kill by it count on the way to Echo?
     * @param timed           the timed hit of Mastery ({@link TimedHitRules}): the energy lands with the fist. It is
     *                        worth more, does not stun, pushes nobody away, and holds the enemy for a moment
     * @param stillInTheBlow  only for a timed hit: he is still in the clip of the punch, and is held with the enemy
     * @param afterAFist      it follows one punch of his, and is not one of the many of a wave: only then the bowl of the
     *                        Focus is heard with a short one
     * @param more            damage that lands together with this energy ({@link #strikeWithTheFist})
     */
    private static Impact strike(ServerPlayer player, LivingEntity target, StyleStep step, float focusSpent,
                                 long ticksSincePunch, boolean countsAsAKill, boolean timed, boolean stillInTheBlow, boolean afterAFist,
                                 DoubleSupplier more) {
        if (!player.isAlive() || !target.isAlive() || target.level() != player.level()) {
            FightLog.add(player, FightLogText.secondImpactLost(false), "The target is gone, or the player died.");
            return Impact.MISSED;
        }
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        float strength = CeModel.armorStrength(player.getArmorValue(), SorceryConfig.ceTuning());
        // The fighting style of the bare hands scales the impact (config section "style"); the default style does not.
        float damage = FightingStyleEffects.impactDamage(player,
            DivergentFistRules.impactDamage(step, focusSpent, strength, tuning));
        if (timed) {
            damage = TimedHitRules.damage(damage, SorceryConfig.TIMED_HIT.tuning());
        }
        damage += (float) more.getAsDouble();
        // Asked before the damage: a mob that is dead a moment later is no longer "being fought".
        FightVerdict fight = CombatTracker.verdict(player, target);
        // Absorption hearts (the yellow ones) are counted with the health: damage they soak up is damage dealt.
        float healthBefore = target.getHealth() + target.getAbsorptionAmount();

        // A charged dash punch knocks its target down for longer than the impact waits. The impact
        // still deals its damage to a target that lies on the ground (the mixin lets it through),
        // but it neither stuns nor pushes it: either would get the target up early.
        boolean targetDown = Stuns.isKnockedDown(target);
        // The picture of a Black Flash stands: what becomes of him then is its own, so energy that lands all the same only hurts him.
        boolean targetHeld = FlashHold.isHeld(target);
        Vec3 motionBefore = target.getDeltaMovement();

        boolean hurtAccepted = true;
        if (damage > 0.0F) {
            hurtAccepted = hurtWithEnergy(player, target, damage);
            if ((timed || targetDown || targetHeld || HoldStun.mustGetHisTurn(target)) && target.isAlive()) {
                // Vanilla pushes whoever a fighter hurts; a stun stops that push, and here there is no stun.
                target.setDeltaMovement(motionBefore);
            }
        }
        // Two measures, and the larger one counts. The health the target lost is the plain one.
        // The other is what the game reports for this very hit after armor and resistance
        // (NeoForge's "damage post" event, see afterVanillaHitDealt): a target that shows the
        // damage it takes without losing health, such as the target dummy of the dev-only mod
        // MmmMmmMmmMmm, loses nothing and was still hit. With full resistance both are 0.
        float dealt = Math.max(Math.max(0.0F, healthBefore - (target.getHealth() + target.getAbsorptionAmount())),
            strikingDamageApplied);
        strikingDamageApplied = 0.0F;
        boolean killed = !target.isAlive();
        // hurt() also answers "yes" when the target took the hit and lost nothing: full resistance,
        // or another mod that sets the damage to 0. Such an impact did not land and must not stun.
        boolean landed = DivergentFistRules.impactLanded(damage, hurtAccepted, dealt, killed);
        // The timed hit gives the stun up for its damage: he hurts the enemy more and lets him strike back.
        boolean stunned = !timed && !targetHeld && DivergentFistRules.impactStuns(landed, killed, targetDown) && stun(target, tuning.stunSeconds());
        if (landed) {
            // Through the level and not target.playSound: that one leaves out a player who is the target himself.
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), BlowSounds.secondImpact(focusSpent),
                target.getSoundSource(), 1.0F, 1.0F);
            if (afterAFist && !timed && BlowSounds.isTheShortSecondImpact(focusSpent)) {
                // A second later nobody remembers the key: the bowl says that this crack is the Focus. A timed hit is known by its freeze.
                target.level().playSound(null, target.getX(), target.getY(), target.getZ(), BlowSounds.focusArrives(), target.getSoundSource(), 1.0F, 1.0F);
            }
            if (timed) {
                // Both stand once more, and longer than for the punch alone: that is how the hand feels it was in time.
                HitStop.timedHitLanded(player, target, stillInTheBlow);
            } else {
                HitStop.secondImpactLanded(player, target);
            }
        }

        if (FightLog.reaches(player)) {
            String targetName = target.getName().getString();
            String numbers = " step=" + step.id() + " focusSpent=" + percent(focusSpent) + "% ticksSincePunch="
                + ticksSincePunch;
            if (targetDown) {
                numbers += " targetKnockedDown=true (no stun: it already lies on the ground)";
            }
            if (landed && timed) {
                FightLog.add(player, FightLogText.timedHit(targetName, dealt, killed, ticksSincePunch),
                    DivergentFistText.timedHit(targetName, dealt, damage, killed) + numbers);
            } else if (landed) {
                FightLog.add(player,
                    FightLogText.secondImpact(targetName, dealt, stunned, tuning.stunSeconds(), killed, ticksSincePunch),
                    DivergentFistText.impact(targetName, dealt, damage, stunned, killed) + numbers);
            } else {
                FightLog.add(player, FightLogText.secondImpactStopped(targetName, damage),
                    DivergentFistText.stopped(targetName, damage) + numbers);
            }
        }

        if (killed) {
            // The way to Echo: kills by the second impact, in a real fight.
            StyleLadder.impactKilled(player, fight, countsAsAKill);
        }
        Impact impact = new Impact(landed, dealt, stunned, killed);
        // Remembered for the test panel; the rules are done with this impact.
        player.setData(SorceryAttachments.LAST_IMPACT, Optional.of(new LastImpact(
            target.getName().getString(), impact, stunned ? tuning.stunSeconds() : 0.0F, player.level().getGameTime())));
        return impact;
    }

    /**
     * Puts back the Focus a punch took for a second impact that cannot come. The Focus holds
     * its level from now, like one that was just charged: the player did nothing to lose it.
     *
     * @return the share that really came back: less than {@code share} when the player charged
     *         again in the meantime and the Focus is full before all of it fits
     */
    public static float giveFocusBack(ServerPlayer player, float share) {
        if (!(share > 0.0F)) {
            return 0.0F;
        }
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        data.setFocus(DivergentFistRules.focusGivenBack(before, share));
        FocusCharge.heldFromNow(player);
        return Math.max(0.0F, data.getFocus() - before);
    }

    /**
     * Stuns a mob the way an Epic Fight hit does, for the seconds the config gives ({@link Stuns}). Not one who was
     * held up to the limit and has his turn: an impact with every punch would otherwise never let him act.
     */
    private static boolean stun(LivingEntity target, float seconds) {
        return Stuns.apply(target, seconds);
    }
}
