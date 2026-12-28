package com.sorcery.epicfightsorcery.combat.divergent;

import static com.sorcery.epicfightsorcery.core.text.NumberText.inSeconds;
import static com.sorcery.epicfightsorcery.core.text.NumberText.twoDecimals;

import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashStep;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.BlackFlash;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.asset.AssetAccessor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The timed hit of the step Mastery in the running game:
 * a tap of the energy key as the fist touches the enemy puts the energy into him together with the fist. The
 * rules are in {@link TimedHitRules}; the energy itself is the second impact of {@link DivergentFist}, sent now
 * in place of a second later.
 * <p>
 * Two things are watched. A blow of the bare hands that took health is remembered as a touch for as long as its
 * window is open ({@link #touched}). And the energy key tells when it goes down ({@link #tapped}, called by
 * {@code energy/focus/FocusCharge}): inside the window that press is the timed hit and is used up; outside it, it is a
 * press like any other.
 * <p>
 * The client sends only "key down" and "key up", as before, and the server measures. The window is longer by the
 * way there and back of the player's connection, up to {@code timedHit.lagSeconds}; a client that answers the
 * server's connection check late on purpose can gain that much and no more.
 * <p>
 * In the first moments after a plain punch the key means two things, "time this punch" and "energy for the leap or
 * special I do next". The author's rule ("press and hold"): a short tap inside the window is the
 * timed hit and gives nothing to what follows; a tap that is held is the timed hit, and the key that stays down
 * gives energy to the leap or special that begins ({@code energy/focus/EnergyKey.downForATimedHit}).
 * <p>
 * There is no sign of the window, neither on the screen nor as a sound or a particle (the author: the timed
 * hit and an ordinary blow of Divergent Fist do not differ at the start, "we see only the result"). The blow begins
 * like any other; what shows is what the tap did, in {@link #landed}. The fight log and the test panel of F7 are a
 * tester's tools and speak only after a tap.
 * <p>
 * A miss costs one thing: for {@code timedHit.missSeconds} after a press that timed nothing no
 * tap is a timed hit, so mashing the key times nothing ({@link TimedHitRules#isHeldOff}).
 */
public final class TimedHit {
    private TimedHit() {}

    /**
     * A blow that can still be timed.
     *
     * @param target   whom the fist touched
     * @param at       the game time of the touch
     * @param closesAt the last game time at which a tap counts
     * @param clip     the name of the blow's clip, or null when no blow plays: a tap during a later clip finds
     *                 him in another blow
     * @param mayFlash the last hit of his series, and his gauge of Black Flash was full before it: timed, it is one
     */
    private record Touch(LivingEntity target, long at, long closesAt, @Nullable ResourceLocation clip, boolean mayFlash) {}

    /** The last touch of each player that has not been timed. Server thread only. */
    private static final Map<ServerPlayer, Touch> TOUCHES = new WeakHashMap<>();

    /** Players whose tap came a moment before the touch: the energy lands when the tick of the touch is over. */
    private static final Set<ServerPlayer> DUE = Collections.newSetFromMap(new WeakHashMap<>());

    /** A swing that meets several enemies is one blow: the first enemy it touches is the one that can be timed. */
    private static final OncePerSwing TOUCHED_IN_SWING = new OncePerSwing();

    /** Testers who play without the timed hit. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** What the last tap came to, for the test panel. Nothing in the rules reads it. */
    private static final Map<ServerPlayer, String> LAST = new WeakHashMap<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(TimedHit::afterHitDealt);
        gameBus.addListener(TimedHit::onPlayerTick);
        TestPanelSources.register(TimedHit::panelRows);
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !data.getStyleStep().isAtLeast(StyleStep.MASTERY)) {
            return;
        }
        TimedHitRules.Tuning tuning = SorceryConfig.TIMED_HIT.tuning();
        long window = TimedHitRules.closesAt(0L, latency(player), tuning);
        long lag = TimedHitRules.lagTicks(latency(player), tuning);
        panel.section("Timed hit")
            .row("Window on the server", tuning.enabled() && !isOffForTest(player)
                ? twoDecimals(inSeconds(window)) + " s after the touch (" + twoDecimals(inSeconds(lag)) + " s of it for lag), "
                    + twoDecimals(inSeconds(TimedHitRules.earlyTicks(tuning))) + " s before it"
                : "switched off")
            .row("After a press that timed nothing", TimedHitRules.missTicks(tuning) > 0
                ? "no timed hit for " + twoDecimals(inSeconds(TimedHitRules.missTicks(tuning))) + " s"
                : "no pause")
            .fightRow("Last tap", LAST.getOrDefault(player, "none yet"));
    }

    /** For {@code dev/testui/TestSwitch}: no blow of this tester can be timed, and the energy key works as before Mastery. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
        if (OFF_FOR_TEST.has(player)) {
            TOUCHES.remove(player);
        }
        FightLog.add(player, isOffForTest(player) ? "Timed hit: off" : "Timed hit: on", "");
    }

    // =====================================================================
    // 1. The fist touches
    // =====================================================================

    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player == null) {
            return;
        }
        boolean fist = FocusCharge.carrierOf(event.getDamageSource().getUsedItem()) == CeModel.Carrier.FIST;
        // Left out: the Zone out of the block (a way out, no attack) and the Punish (too light to carry energy).
        // The counter is in. The hits of the series, out of a run and in the air stand in no list here and are in.
        ResourceLocation clip = event.getDamageSource().getAnimation() == null ? null
            : event.getDamageSource().getAnimation().registryName();
        boolean leftOut = SorceryDefense.blowOf(clip).filter(blow -> !TimedHitRules.canBeTimed(blow)).isPresent();
        // The splash of a heavy hit is not the fist itself.
        boolean special = SpecialBlows.isStriking(player) || leftOut || HitSplash.isStriking();
        touched(player, event.getTarget(), event.getModifiedDamage(), fist, special);
    }

    /**
     * A melee hit of the player has dealt its damage. If it can be timed ({@link TimedHitRules#canBeTimed}), its
     * window opens. Public so that a GameTest can call it with a stand-in player.
     *
     * @param damage  the final damage of the hit
     * @param fist    made with the bare hands
     * @param special a blow of a special move, the Zone, a Punish or a splash: none of them can be timed
     */
    public static void touched(ServerPlayer player, LivingEntity target, float damage, boolean fist, boolean special) {
        TimedHitRules.Tuning tuning = SorceryConfig.TIMED_HIT.tuning();
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || isOffForTest(player) || TOUCHED_IN_SWING.isDoneInSwing(player)
            || !TimedHitRules.canBeTimed(tuning, data.getStyleStep(), fist, special, !(target instanceof Player), damage, target.isAlive())) {
            return;
        }
        TOUCHED_IN_SWING.done(player);
        long now = player.level().getGameTime();
        Touch touch = new Touch(target, now, TimedHitRules.closesAt(now, latency(player), tuning), clipOfBlow(player),
            BlackFlash.mayEndTheSeries(player));
        TOUCHES.put(player, touch);

        // The key may have gone down a moment before the fist arrived.
        long sinceDown = FocusCharge.ticksSinceKeyDown(player);
        TimedHitRules.Tap tap = sinceDown < 0L ? TimedHitRules.Tap.NOT_MEANT
            : TimedHitRules.judge(now - sinceDown, now, touch.closesAt(), tuning);
        if (tap == TimedHitRules.Tap.TIMED) {
            long sinceAMiss = FocusCharge.ticksFromThePressBefore(player);
            if (!TimedHitRules.isHeldOff(sinceAMiss, tuning)) {
                // Not from inside the punch's own damage: the energy lands when this tick is over (onPlayerTick).
                DUE.add(player);
                return;
            }
            heldOff(player, sinceAMiss, tuning);
        }
        if (tap == TimedHitRules.Tap.EARLY) {
            missed(player, true, TimedHitRules.ticksOff(now - sinceDown, now, touch.closesAt(), tuning),
                "The key went down a moment too soon. The blow is an ordinary one with energy, if the Focus was enough.");
        }
        // Nothing shows that the window is open (the author: a timed hit begins like any other blow, "we see
        // only the result"). What he sees comes after a tap that was in time: landed().
    }

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        // The server's players only: in a single-player game the client's player ticks on another thread.
        // Nearly always nobody is due, and the tick ends here.
        if (!(event.getEntity() instanceof ServerPlayer player) || DUE.isEmpty()) {
            return;
        }
        runDue(player);
    }

    /**
     * Lands the energy of a touch whose tap came just before it. Public so that a GameTest can let the tick "end".
     *
     * @return true when a timed hit landed
     */
    public static boolean runDue(ServerPlayer player) {
        if (!DUE.remove(player)) {
            return false;
        }
        Touch touch = TOUCHES.get(player);
        if (touch == null || !land(player, touch, touch.at())) {
            return false;
        }
        // The key took that press for one like any other when it went down. It was the timed hit: one tap, one blow.
        FocusCharge.pressTurnedOutATimedHit(player);
        return true;
    }

    /**
     * The window of the player's last blow is over. For a GameTest whose press comes "a moment later": inside a
     * test the clock of the world stands still, so without this every press after a punch would be a tap at the touch.
     */
    public static void letTheWindowPass(ServerPlayer player) {
        TOUCHES.remove(player);
        DUE.remove(player);
    }

    /** Drops what a dead player left behind; the respawned one equals him (the trap in AGENTS.md). Called by {@link DivergentFist#forgetAfterDeath}. */
    static void forgetAfterDeath(ServerPlayer player) {
        letTheWindowPass(player);
        LAST.remove(player);
    }

    // =====================================================================
    // 2. The key goes down
    // =====================================================================

    /**
     * The energy key of the player went down. Called by {@code energy/focus/FocusCharge} before the press means anything else.
     *
     * @return true when this press was a timed hit. It is used up then: it waits for no further blow
     */
    public static boolean tapped(ServerPlayer player) {
        return tapped(player, player.level().getGameTime());
    }

    /** The same at a game time the caller names. Public so that a GameTest can tap later than the touch: its clock stands still. */
    public static boolean tapped(ServerPlayer player, long now) {
        Touch touch = TOUCHES.get(player);
        if (touch == null) {
            return false;
        }
        TimedHitRules.Tuning tuning = SorceryConfig.TIMED_HIT.tuning();
        TimedHitRules.Tap tap = TimedHitRules.judge(now, touch.at(), touch.closesAt(), tuning);
        // A special has begun since the punch, and its clip runs: the key is the special's now.
        boolean specialUnderWay = SpecialMoves.moveRunning(player).isPresent();
        if (specialUnderWay) {
            TOUCHES.remove(player);
            return false;
        }
        if (TimedHitRules.goesToTheBlow(tap, specialUnderWay)) {
            // The key as it was before this press: -1 when its last press was a timed hit, or when it never went down.
            long sinceAMiss = FocusCharge.ticksSinceKeyDown(player, now);
            if (TimedHitRules.isHeldOff(sinceAMiss, tuning)) {
                // A press like any other, and it starts the pause again: whoever mashes the key times nothing.
                heldOff(player, sinceAMiss, tuning);
                return false;
            }
            return land(player, touch, now);
        }
        TOUCHES.remove(player);
        // In a series the next blow may be under way already: then this press belongs to that one, and its touch judges it.
        ResourceLocation clip = clipOfBlow(player);
        boolean nextBlowUnderWay = clip != null && !clip.equals(touch.clip());
        if (tap == TimedHitRules.Tap.LATE && !nextBlowUnderWay) {
            missed(player, false, TimedHitRules.ticksOff(now, touch.at(), touch.closesAt(), tuning),
                "The window had closed. The press counts for the next blow.");
        }
        return false;
    }

    // =====================================================================
    // 3. The energy lands with the fist
    // =====================================================================

    private static boolean land(ServerPlayer player, Touch touch, long now) {
        LivingEntity target = touch.target();
        if (!player.isAlive() || !target.isAlive() || target.level() != player.level()) {
            // Somebody else finished him in between. Nothing is taken; the press is one like any other.
            TOUCHES.remove(player);
            return false;
        }
        // With lag the tap can arrive when he is in his next blow already: then only the enemy is held.
        boolean stillInTheBlow = Objects.equals(clipOfBlow(player), touch.clip());
        // Asked before the energy lands: whoever is dead is in no fight any more.
        boolean realEnemy = CombatTracker.verdict(player, target).counts();
        // Whether it is a Black Flash, and whether it is the very first one.
        boolean[] flash = {false, false};
        Optional<DivergentFist.Impact> impact = DivergentFist.strikeWithTheFist(player, target, touch.at(), now, stillInTheBlow, () -> {
            flash[1] = FlashStep.comesWithTheFist(player, realEnemy);
            flash[0] = flash[1] || touch.mayFlash();
            return flash[0] ? BlackFlash.energyWithTheFist(player) : 0.0;
        });
        if (impact.isEmpty()) {
            // Less than a share in the Focus: the touch stays, in case the Focus grows within the window.
            LAST.put(player, "in time, but the Focus holds less than a share");
            FightLog.note(player, "Timed hit: the tap was in time, but the Focus holds less than the share of a punch. Nothing was taken.");
            return false;
        }
        TOUCHES.remove(player);
        landed(player, target, impact.get(), Math.max(0L, now - touch.at()));
        if (impact.get().landed() && flash[0]) {
            BlackFlash.landsWithTheFist(player, target, stillInTheBlow, flash[1]);
        }
        return true;
    }

    /**
     * A tap was in time and the energy went out with the fist. The one place that hears it: whatever else has to
     * know hooks in here. That is the effect of the timed hit, which is its result and the only thing he sees of it
     * (it needs a packet of its own: the client is told nothing else that tells a timed hit from a second impact),
     * and the gauge of Black Flash, which timed hits fill.
     *
     * @param impact         what the energy did; {@code impact.landed()} is false when the target took nothing of it
     * @param ticksFromTouch how long after the touch the tap came; 0 for a tap at or just before it
     */
    private static void landed(ServerPlayer player, LivingEntity target, DivergentFist.Impact impact, long ticksFromTouch) {
        LAST.put(player, "in time, " + twoDecimals(inSeconds(ticksFromTouch)) + " s after the touch"
            + (impact.landed() ? "" : ", but the target took nothing of it"));
        if (impact.landed()) {
            FlashGauge.timedHit(player, target, player.level().getGameTime() - ticksFromTouch);
        }
    }

    /** A tap inside the window that does not count, because the key went down a moment ago and timed nothing. */
    private static void heldOff(ServerPlayer player, long sinceAMiss, TimedHitRules.Tuning tuning) {
        LAST.put(player, "held off: the key went down " + twoDecimals(inSeconds(sinceAMiss)) + " s before and timed nothing");
        FightLog.add(player, FightLogText.timedHitHeldOff(sinceAMiss, TimedHitRules.missTicks(tuning)),
            "The pause after a miss (timedHit.missSeconds). This tap is a press like any other.");
    }

    /** A tap that was meant for a blow and came outside its window. Told to a tester in F7 only: a miss shows nothing. */
    private static void missed(ServerPlayer player, boolean early, long ticksOff, String detail) {
        LAST.put(player, twoDecimals(inSeconds(ticksOff)) + " s too " + (early ? "early" : "late"));
        FightLog.add(player, FightLogText.timedHitMissed(early, ticksOff), detail);
    }

    /**
     * The name of the clip of the blow the player is in, or null: outside battle mode, and while no blow plays. By
     * name, because Epic Fight may hand out more than one accessor for one clip ({@code combat/rules/MeleeHits}).
     */
    @Nullable
    private static ResourceLocation clipOfBlow(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !patch.isEpicFightMode()) {
            return null;
        }
        // "Real animation": while Epic Fight blends into a clip, this is the clip it blends into.
        AssetAccessor<?> clip = patch.getAnimator().getPlayerFor(null).getRealAnimation();
        return clip.get() instanceof AttackAnimation ? clip.registryName() : null;
    }

    /** The way there and back of the player's connection in milliseconds; 0 for a player with no client behind him. */
    private static int latency(ServerPlayer player) {
        return player.connection != null ? player.connection.latency() : 0;
    }
}
