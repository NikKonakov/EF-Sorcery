package com.sorcery.epicfightsorcery.energy.focus;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.divergent.TimedHit;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.skills.EnergySurge;
import com.sorcery.epicfightsorcery.energy.vow.StillCore;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryDefense;
import com.sorcery.epicfightsorcery.registry.SorceryEntries;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.event.types.player.TogglePlayerModeEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/**
 * The Focus in the running game. It is earned in the fight
 * ({@link FocusGain}) and no longer charged with a key. The key that used to charge puts the energy into the
 * next blow instead, from Mastery on into a special too ({@link EnergyKey}, {@code combat/special/SpecialCharge}): without it everything is plain and the Focus stays.
 * <p>
 * What is here: the key ({@link #setKeyHeld}, {@link #asksEnergy}), the blow that takes from the Focus
 * ({@link #spendOnHit}), the hold and the slow leak of a Focus that is not used, and the stance a Sorcerer
 * takes on entering battle mode: slowed for a moment, and then the Focus gets a small charge for free
 * ({@link #beginStance}, {@link #tickStance}), in a fight once.
 * <p>
 * Like {@link CursedEnergy}, this class only connects the game to the plain rules. Everything
 * runs on the server. The client's part is one packet, "key down" or "key up".
 */
public final class FocusCharge {
    private FocusCharge() {}

    /** The leak runs once a second, not every tick, so clients get one update a second. */
    private static final int LEAK_INTERVAL_TICKS = 20;

    /**
     * When each player's Focus last grew, for the hold before the leak ({@code focus.holdSeconds}).
     * Used from the server thread only. A WeakHashMap forgets a player by itself once the player
     * object is gone, for example after a logout; the hold then starts again, see
     * {@link FocusHold}. After a death the respawned player is handed the dead one's hold (the
     * same id makes the two equal); that is harmless, because death empties the Focus and every
     * way to fill it again starts a new hold.
     */
    private static final Map<ServerPlayer, FocusHold> HOLDS = new WeakHashMap<>();

    /** A swing of which one blow took from the Focus; see {@link #spentInThisSwing}. */
    private static final OncePerSwing SPENT = new OncePerSwing();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(FocusCharge::onPlayerTick);
        // Epic Fight posts this on the server just before it works out an attack's damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(FocusCharge::beforeHitDealt);
        // A plain vanilla punch or swing, made outside battle mode, never reaches that hook.
        // LOWEST makes this listener run after Reinforcement and the style's multiplier, which
        // change the damage of the same event, so the charge is always added last.
        gameBus.addListener(EventPriority.LOWEST, FocusCharge::beforeVanillaHitDealt);
        // Epic Fight posts this when a player switches between vanilla mode and battle mode,
        // on the client and on the server.
        EpicFightEventHooks.Player.TOGGLE_MODE.registerEvent(FocusCharge::onModeToggled);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        // playToServer: this packet only ever travels from a client to the server.
        registrar.playToServer(ChargeKeyPayload.TYPE, ChargeKeyPayload.STREAM_CODEC, FocusCharge::onChargeKey);
    }

    // =====================================================================
    // The energy key
    // =====================================================================

    /** A client says its energy key went down or came up. Runs on the server's main thread. */
    private static void onChargeKey(ChargeKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            setKeyHeld(player, payload.held());
        }
    }

    /**
     * The player's energy key goes down or comes up. What a press means is in {@link EnergyKey}: the next blow
     * gets energy, a second press takes that back, a held key gives energy to every blow. Whether a special
     * may have some too is asked in {@code combat/special/SpecialCharge}.
     * <p>
     * A client tells a new player entity again what it said before, so "down" for a key that is down
     * already changes nothing: it must not count as the second press.
     */
    public static void setKeyHeld(ServerPlayer player, boolean held) {
        EnergyKey key = key(player);
        if (held == key.isHeld()) {
            return;
        }
        if (!held) {
            long ticksDown = key.ticksSinceDown(player.level().getGameTime());
            key.up();
            EnergySurge.onTheKeyUp(player, ticksDown);
            return;
        }
        if (TimedHit.tapped(player)) {
            // The timed hit of Mastery: the key went down as the fist touched, and the energy has landed with it.
            // As a press it is used up: it neither waits for the next blow nor takes a waiting press back. A finger
            // that stays down is holding the key, and what begins while it is down gets energy.
            key.downForATimedHit(player.level().getGameTime());
            return;
        }
        EnergyKey.Press press = key.down(player.level().getGameTime(), SorceryConfig.ENERGY.energyKeyPressTicks(),
            OncePerSwing.isSwinging(player), SorceryConfig.ENERGY.keyToggle.get());
        FightLog.note(player, press == EnergyKey.Press.ON
            ? "Energy key: on. The next blow gets energy."
            : "Energy key: taken back. The next blow is plain.");
    }

    /** True while the player holds the energy key and can act. */
    public static boolean isKeyHeld(ServerPlayer player) {
        return key(player).isHeld() && player.isAlive() && !player.isSpectator();
    }

    /**
     * Does a blow of this player that lands now ask for energy? Yes while the key is held, and while a short press
     * is waiting. A special asks {@code combat/special/SpecialCharge}, which asks here.
     */
    public static boolean asksEnergy(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && key(player).isOn(player.level().getGameTime(),
            SorceryConfig.ENERGY.energyKeyPressTicks(), SorceryConfig.ENERGY.keyToggle.get());
    }

    /** Ticks until the Focus that his key has called is there for a special, 0 = now: {@code strengthened.focusWindUpSeconds} after the press. */
    public static int ticksUntilTheFocusComes(ServerPlayer player) {
        return key(player).ticksUntilItIsThere(player.level().getGameTime(), SorceryConfig.STRENGTHENED.focusComesTicks());
    }

    /** Those ticks have gone by. The clock of the level can say something else: a special counts its own. */
    public static void theFocusHasCome(ServerPlayer player) {
        key(player).itIsThere();
    }

    /** What he does now refuses the press: a tap is gone, a key that stays down and the switch are as they were. */
    public static void dropsThePress(ServerPlayer player) {
        key(player).used();
    }

    /** The press that has just been used counts for what follows too. */
    public static void keepsThePress(ServerPlayer player) {
        key(player).waitsAgain(player.level().getGameTime());
    }

    /**
     * Game ticks since the player's energy key last went down, whether it is still down or not; -1 for a key
     * nobody has pressed yet. For the timed hit, which asks whether a tap came a moment before the fist touched.
     */
    public static long ticksSinceKeyDown(ServerPlayer player) {
        return ticksSinceKeyDown(player, player.level().getGameTime());
    }

    /** The same at a game time the caller names, for a tap that is judged at its own time. */
    public static long ticksSinceKeyDown(ServerPlayer player, long now) {
        return key(player).ticksSinceDown(now);
    }

    /**
     * Game ticks between the player's last press of the energy key and the one before it, when that one timed no
     * blow; -1 otherwise ({@link EnergyKey#ticksFromThePressBefore}).
     */
    public static long ticksFromThePressBefore(ServerPlayer player) {
        return key(player).ticksFromThePressBefore();
    }

    /**
     * The press that went down a moment before the fist touched was a timed hit ({@code combat/divergent/TimedHit}): it is
     * used up, times no second blow, and leaves the switch as it was before it.
     */
    public static void pressTurnedOutATimedHit(ServerPlayer player) {
        key(player).turnedOutATimedHit();
    }

    /** For the test panel: "held", "a press waits", "switch on" or "up". */
    public static String keyWords(ServerPlayer player) {
        EnergyKey key = key(player);
        if (key.isLatched()) {
            return "switch on";
        }
        if (key.isHeld()) {
            return "held";
        }
        return key.isWaiting(player.level().getGameTime(), SorceryConfig.ENERGY.energyKeyPressTicks()) ? "a press waits" : "up";
    }

    private static EnergyKey key(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.ENERGY_KEY);
    }

    // =====================================================================
    // The cells
    // =====================================================================

    /** How many cells a full Focus of this player has: by the step of the style ladder and the balance profile. */
    public static int cells(ServerPlayer player) {
        return StyleLadderRules.cells(SorceryPlayers.get(player).getStyleStep(), SorceryConfig.DIVERGENT.styleLadderTuning());
    }

    /** How much of this player's bar so many cells are, 0 to 1. */
    public static float shareOf(ServerPlayer player, float cells) {
        return StyleLadderRules.share(SorceryPlayers.get(player).getStyleStep(), cells, SorceryConfig.DIVERGENT.styleLadderTuning());
    }

    /** A share of this player's bar in the words of the fight log and the test panel: "1.5 of 4 cells". */
    public static String inCells(ServerPlayer player, float share) {
        int cells = cells(player);
        return NumberText.oneDecimal(Math.clamp(share, 0.0F, 1.0F) * cells) + " of " + cells + " cells";
    }

    // =====================================================================
    // Holding and leaking
    // =====================================================================

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % LEAK_INTERVAL_TICKS == 0) {
            leakAfterHold(player, LEAK_INTERVAL_TICKS, player.level().getGameTime());
            // Once the fight is over, the next one may have the stance's charge again.
            stance(player).fightIs(CombatTracker.isInCombat(player));
        }
        tickStance(player);
        FocusSignals.tick(player);
    }

    // =====================================================================
    // The stance on entering battle mode
    // =====================================================================

    /** The name of the slow-down a player carries during the wind-up; removing it by this name ends it. */
    public static final ResourceLocation STANCE_SLOW_ID =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "stance_windup");

    /** Testers who see the way into the stance in a fight only when it gives something. */
    private static final Testers NOT_SHOWN_IN_A_FIGHT_FOR_TEST = new Testers();

    /** For {@code dev/testui/TestSwitch}. */
    public static boolean isStanceHiddenInAFightForTest(ServerPlayer player) {
        return NOT_SHOWN_IN_A_FIGHT_FOR_TEST.has(player);
    }

    public static void toggleStanceInAFightForTest(ServerPlayer player) {
        NOT_SHOWN_IN_A_FIGHT_FOR_TEST.toggle(player);
    }

    /** A player switched mode, on the client or on the server. Only the server's player matters here. */
    private static void onModeToggled(TogglePlayerModeEvent event) {
        if (!(event.getPlayerPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getPlayerMode() == PlayerPatch.PlayerMode.EPICFIGHT) {
            beginStance(player);
        } else {
            // Leaving battle mode gives the stance up.
            cancelStance(player);
        }
    }

    /**
     * A Sorcerer who enters battle mode takes a stance to charge the fists: for
     * {@code focus.battleModeWindupSeconds}, and at least until the style's way into the stance has been
     * shown ({@code registry/SorceryEntries}), the game slows them by {@code focus.battleModeSlow},
     * and then the Focus is charged a little ({@link #tickStance}). The stance may be
     * taken again as often as the player likes; in a fight its charge comes once
     * ({@link StanceWindup#mayGive}).
     * <p>
     * With nothing to give, because the Focus already holds {@code focus.battleModeCharge} or more or this fight has had its
     * charge, it is only shown: half as long, half as slow, and whatever he does ends it. In a fight it does not slow him at all then
     * (the author, playing: after leaving battle mode in a fight and coming back "the stance is not activated again, there is no animation").
     *
     * @return true when the wind-up started; false for a Human, a dead player or a spectator, and when the config
     *         switched it off
     */
    public static boolean beginStance(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        float level = shareOf(player, SorceryConfig.ENERGY.focusBattleModeCells.get().floatValue());
        boolean inCombat = CombatTracker.isInCombat(player);
        if (!(level > 0.0F)) {
            return false;
        }
        boolean gives = stance(player).mayGive(inCombat) && CeModel.raiseTo(data.getFocus(), level) > data.getFocus();
        if (!gives && inCombat) {
            if (NOT_SHOWN_IN_A_FIGHT_FOR_TEST.has(player)) {
                return false;
            }
            FightLog.note(player, "The stance is only shown: in this fight it has no charge for the Focus.");
        }
        // The server draws, so that everybody sees the same way into the stance. A weapon in the hand has none of its own.
        FightingStyle style = styleInHand(player).orElse(null);
        int entry = style == null ? 1 : 1 + player.getRandom().nextInt(SorceryEntries.of(style).size());
        stance(player).begin(player.getHealth(), gives, entry, style == null ? 0 : SorceryEntries.ticks(style, entry));
        setSlowed(player, gives || !inCombat);
        ChargeEffects.stanceBegun(player);
        return true;
    }

    /**
     * True while the player is winding the stance up: battle mode was entered, the time has not
     * run out and the player has not been hit. This is the state a stance pose follows;
     * {@link #stanceProgress} says how far it has come.
     */
    public static boolean isInStanceWindup(ServerPlayer player) {
        return stance(player).isActive();
    }

    /** Which of his style's ways into the stance the player is taking ({@code registry/SorceryEntries}), counted from 1; 0 for no stance. */
    public static int stanceEntry(ServerPlayer player) {
        return stance(player).entry();
    }

    /** How far the wind-up has come, from 0 to 1; 0 when no stance is being taken. */
    public static float stanceProgress(ServerPlayer player) {
        return stance(player).progress(stanceWindupTicks(stance(player)));
    }

    /**
     * One tick of the stance. While it lasts the player is slowed and shows the charging aura;
     * when the time is up the Focus is raised to {@code focus.battleModeCharge}, for free.
     * Being hit cancels it without a charge, and one that is only shown ends with his own next move too: a blow, a
     * dodge, a block. Either way the slow-down ends.
     *
     * @return what this tick came to; {@code IDLE} when no stance is being taken
     */
    public static StanceWindup.Step tickStance(ServerPlayer player) {
        StanceWindup stance = stance(player);
        if (!stance.isActive()) {
            // The usual case: nothing to do.
            return StanceWindup.Step.IDLE;
        }
        SorceryData data = SorceryPlayers.get(player);
        boolean acts = doesSomething(player);
        if (!data.isSorcerer() || !player.isAlive() || player.isSpectator() || !stance.gives() && acts) {
            cancelStance(player);
            return StanceWindup.Step.CANCELLED;
        }
        if (acts) {
            stance.breakEntry();
        }
        StanceWindup.Step step = stance.tick(player.getHealth(), stanceWindupTicks(stance));
        if (step == StanceWindup.Step.WINDING) {
            styleInHand(player).ifPresent(style -> SorceryEntries.cues(style).stream().filter(cue -> stance.entryIsAt(cue.tick()))
                .forEach(cue -> ChargeEffects.entryCue(player, cue.kind())));
            return step;
        }
        // Completed or cancelled: the player may move freely again.
        setSlowed(player, false);
        if (step == StanceWindup.Step.DONE) {
            // Also when it gives nothing: he sees that he is ready.
            SpecialFx.energyGathered(player);
            float before = data.getFocus();
            float after = CeModel.raiseTo(before, shareOf(player, SorceryConfig.ENERGY.focusBattleModeCells.get().floatValue()));
            if (stance.gives() && after > before) {
                data.setFocus(after);
                hold(player).charged(after, player.level().getGameTime());
                stance.given();
                ChargeEffects.stanceCharged(player);
            }
        } else {
            ChargeEffects.stanceBroken(player);
        }
        return step;
    }

    /** Ends a stance that is being taken, with no charge. Nothing happens when none is. */
    private static void cancelStance(ServerPlayer player) {
        if (isInStanceWindup(player)) {
            stance(player).cancel();
            ChargeEffects.stanceBroken(player);
        }
        setSlowed(player, false);
    }

    /**
     * Puts the wind-up's slow-down on the player or takes it off.
     * <p>
     * It is an attribute modifier on movement speed, the same mechanism as a Slowness potion,
     * so the client slows down by itself and nothing has to be sent. "Transient" means the game
     * does not save it: a player who logs out in the middle of a wind-up comes back at full speed.
     */
    private static void setSlowed(ServerPlayer player, boolean slowed) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        // Taken off first in every case: adding a modifier that is already there is an error.
        speed.removeModifier(STANCE_SLOW_ID);
        double slow = SorceryConfig.ENERGY.focusBattleModeSlow.get() * stance(player).share();
        if (slowed && slow > 0.0) {
            // ADD_MULTIPLIED_TOTAL with -0.8 leaves 20% of the final speed, whatever else changed it.
            speed.addTransientModifier(
                new AttributeModifier(STANCE_SLOW_ID, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static int stanceWindupTicks(StanceWindup stance) {
        return stance.lasts((int) Math.round(SorceryConfig.ENERGY.focusBattleModeWindupSeconds.get() * CeTuning.TICKS_PER_SECOND));
    }

    /** The style of his bare hands; empty with a weapon. */
    private static Optional<FightingStyle> styleInHand(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch == null ? Optional.empty() : SpecialPress.styleInHand(patch);
    }

    /** A blow, a special, a dodge, or a block that he holds. */
    private static boolean doesSomething(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch != null && (patch.getEntityState().inaction() || patch.isHoldingAny());
    }

    private static StanceWindup stance(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.STANCE_WINDUP);
    }

    private static FocusHold hold(ServerPlayer player) {
        return HOLDS.computeIfAbsent(player, key -> new FocusHold());
    }

    private static int holdTicks() {
        return (int) Math.round(SorceryConfig.ENERGY.focusHoldSeconds.get() * CeTuning.TICKS_PER_SECOND);
    }

    /**
     * What the player tick does once a second: nothing while the Focus still holds its level
     * ({@code focus.holdSeconds} after it last grew), and the slow leak after that. Public so that a GameTest can let time "pass".
     *
     * @param ticks    how many ticks this step covers
     * @param gameTime the level's game time at the end of the step
     */
    public static void leakAfterHold(ServerPlayer player, int ticks, long gameTime) {
        SorceryData data = SorceryPlayers.get(player);
        float focus = data.getFocus();
        // Asked also for an empty Focus: the clock has to see the Focus at 0, or it would not
        // notice that a Focus which is full again later was charged in between.
        long sinceCharged = hold(player).ticksSinceCharged(focus, gameTime);
        if (!(focus > 0.0F) || data.hasFocusGift() || StillCore.keepsTheFocus(player)) {
            // The first Focus of a new Sorcerer waits for its first blow, however long that takes, and with the vow of the Still Core each one does.
            return;
        }
        data.setFocus(CeModel.leakAfterHold(focus, sinceCharged, ticks, holdTicks(), cells(player), SorceryConfig.ceTuning()));
    }

    /**
     * A player has just become a Sorcerer, whichever way: the first Focus is a gift. It is full and does not
     * drain until its first blow, so that the first fight shows the late hit (the new rules of the Focus).
     */
    public static void firstFocus(ServerPlayer player) {
        SorceryPlayers.get(player).giveFirstFocus();
        heldFromNow(player);
        FightLog.note(player, "The first Focus is a gift: full, and it does not drain until a blow takes from it.");
    }

    /**
     * The Focus grew: by good fighting ({@link FocusGain}) or by a command. Its hold starts now.
     */
    public static void heldFromNow(ServerPlayer player) {
        hold(player).charged(SorceryPlayers.get(player).getFocus(), player.level().getGameTime());
    }

    /**
     * Seconds the player's Focus still keeps its level before the leak starts; 0 when it is
     * leaking already or empty. For {@code /sorcery stats}.
     */
    public static float holdSecondsLeft(ServerPlayer player) {
        float focus = SorceryPlayers.get(player).getFocus();
        long sinceCharged = hold(player).ticksSinceCharged(focus, player.level().getGameTime());
        if (!(focus > 0.0F)) {
            return 0.0F;
        }
        return Math.max(0L, holdTicks() - sinceCharged) / (float) CeTuning.TICKS_PER_SECOND;
    }

    /**
     * The leak alone, with no hold in front of it: a Focus that is left alone leaks away
     * slowly. The player tick uses {@link #leakAfterHold}.
     */
    public static void leak(ServerPlayer player, int ticks) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getFocus() > 0.0F) {
            data.setFocus(CeModel.leak(data.getFocus(), ticks, cells(player), SorceryConfig.ceTuning()));
        }
    }

    // =====================================================================
    // The blow with energy
    // =====================================================================

    /** A Sorcerer's own melee attack is about to deal damage: with the key, it takes from the Focus. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player == null || !(event.getOriginalDamage() > 0.0F)) {
            return; // An arrow or a thrown trident too, and a blow a shield has stopped: the Focus stays for the next fist.
        }
        if (event.getDamageSource().getAnimation() != null && SorceryDefense.isPunish(event.getDamageSource().getAnimation().registryName())) {
            return; // Too light to carry energy. A press waits for the next real blow.
        }
        // Epic Fight records the item the attack was made with; an empty stack is a bare hand.
        float extraDamage = energyOfBlow(player, event.getTarget(), event.getDamageSource().getUsedItem());
        if (extraDamage > 0.0F) {
            // attachDamageModifier is the way to change damage here (AGENTS.md, known traps).
            // Epic Fight adds this amount to the hit first and then applies the multiplier of
            // the attack move, so a heavy move also makes more of the charge.
            event.getDamageSource().attachDamageModifier(ValueModifier.adder(extraDamage));
        }
    }

    /** The same for a vanilla melee hit made outside battle mode: the item is the one in the main hand. */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.vanillaAttacker(event.getSource());
        if (player == null || !(event.getNewDamage() > 0.0F)) {
            return;
        }
        float extraDamage = energyOfBlow(player, event.getEntity(), player.getMainHandItem());
        if (extraDamage > 0.0F) {
            event.setNewDamage(event.getNewDamage() + extraDamage);
        }
    }

    /** The blow of this player that is landing: does his Focus go with it? Asks only, and before the blow has taken anything. */
    public static boolean carriesFocus(ServerPlayer player) {
        return asksEnergyForThisBlow(player) && nextBlowTakes(player);
    }

    private static boolean asksEnergyForThisBlow(ServerPlayer player) {
        return SpecialBlows.isStriking(player) ? SpecialBlows.beganWithEnergy(player) : asksEnergy(player);
    }

    /**
     * A blow of the player lands: does it get energy? A blow asks the key when it lands. A special has asked
     * when it began, because its picture has to be true from the start, and letting go later changes nothing.
     * Without the key the blow is plain and the Focus stays, however full it is.
     * <p>
     * A press is used up by the first blow that takes energy with it. A blow for which the Focus was not
     * enough takes nothing and leaves the press waiting.
     *
     * @return the damage the Focus adds to the blow itself; 0 for a fist, whose energy is the second impact
     */
    private static float energyOfBlow(ServerPlayer player, LivingEntity target, ItemStack usedItem) {
        if (!asksEnergyForThisBlow(player)) {
            return 0.0F;
        }
        SorceryData data = SorceryPlayers.get(player);
        float before = data.getFocus();
        float extraDamage = spendOnHit(player, target, usedItem);
        // In the Zone a blow with energy takes nothing and has used the press all the same.
        if (data.getFocus() < before || Zone.strengthenedIsFree(player) && spentInThisSwing(player)) {
            key(player).used();
            // He has found the key: the line that shows it is not needed any more.
            data.setKnowsEnergyKey(true);
        }
        return extraDamage;
    }

    /**
     * A strengthened special takes its price by itself, at the moment its new part comes ({@code combat/special/Strengthened}), and not with a blow.
     *
     * @param share of a full Focus
     * @return what was really taken: less when less is there
     */
    public static float takes(ServerPlayer player, float share) {
        SorceryData data = SorceryPlayers.get(player);
        float taken = Math.min(data.getFocus(), share);
        if (!(taken > 0.0F)) {
            return 0.0F;
        }
        data.setFocus(data.getFocus() - taken);
        SPENT.done(player);
        key(player).used();
        data.setKnowsEnergyKey(true);
        return taken;
    }

    /**
     * Would a blow of this player take from the Focus, if it landed now on a mob and asked for energy? The
     * key is not looked at. A fist needs one cell, a weapon the cells of a charged hit. For what shows it: the sparks on the fists and the line about the key ({@link FocusSignals}).
     */
    public static boolean nextBlowTakes(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        DivergentFistRules.Tuning tuning = SorceryConfig.divergentTuning();
        DivergentFistRules.Plan plan = carrierOf(player.getMainHandItem()) == CeModel.Carrier.FIST
            ? DivergentFist.planFist(player, data.getStyleStep(), data.getFocus(), true, false, tuning)
            : DivergentFistRules.planWeaponHit(data.getStyleStep(), data.getFocus(), false, tuning);
        return plan.focusSpent() > 0.0F;
    }

    /**
     * The blow with energy and no target named, so Divergent Fist cannot fire: a weapon spends its
     * cells, a fist keeps them. Tests of the weapon's blow use it. Game code calls the
     * version below.
     */
    public static float spendOnHit(ServerPlayer player, ItemStack usedItem) {
        return spendOnHit(player, null, usedItem);
    }

    /**
     * Spends the Focus on one hit and says how much damage that adds to the hit itself. The key is not asked
     * here: whoever calls this has decided that the blow gets energy ({@link #energyOfBlow}).
     * <p>
     * A weapon turns a fixed number of cells into extra damage and wears faster (step 2.7); with less in the Focus it
     * takes nothing, and what is there on top stays.
     * <p>
     * A fist adds nothing to the punch. Its charge is the second impact of Divergent Fist, so
     * Divergent Fist decides how much of the Focus the punch takes (steps 3.2 and 3.3): one cell
     * when it fires, and nothing at all when it does not. A punch that fires
     * nothing keeps the Focus: there is no bonus left to burn it for.
     *
     * @param target   the entity being hit, or null when there is none (see the version above)
     * @param usedItem the item the hit is made with; {@code ItemStack.EMPTY} for a bare hand
     * @return the damage to add to the hit; 0 when there was nothing to spend
     */
    public static float spendOnHit(ServerPlayer player, LivingEntity target, ItemStack usedItem) {
        SorceryData data = SorceryPlayers.get(player);
        CeModel.Carrier carrier = carrierOf(usedItem);
        boolean free = carrier == CeModel.Carrier.FIST && Zone.strengthenedIsFree(player);
        if (!data.isSorcerer() || !free && !(data.getFocus() > 0.0F)) {
            return 0.0F;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float strength = CeModel.armorStrength(player.getArmorValue(), tuning);
        // Divergent Fist decides the share, and remembers the hit if a second impact follows.
        DivergentFistRules.Plan plan = DivergentFist.planHit(player, target, carrier == CeModel.Carrier.FIST);
        float focusSpent = plan.focusSpent();
        if (!(focusSpent > 0.0F)) {
            // A fist hit on which Divergent Fist does not fire (too little Focus, no target a
            // second impact can follow), or another mob of a swing on which it already
            // fired: nothing is taken.
            return 0.0F;
        }
        // The price of a weapon's hit is another share of the bar at each step, and its bonus is always the whole one.
        CeModel.ChargedHit hit = CeModel.chargedHit(1.0F, strength, carrier, tuning, SorceryConfig.weaponTuning());
        // For the line the player reads once the hit has landed.
        HitReport.charged(player, focusSpent, Math.max(0.0F, data.getFocus() - plan.focusLeft()), hit.extraDamage(), carrier);
        SPENT.done(player);

        data.setFocus(plan.focusLeft());
        if (hit.extraDurabilityLoss() > 0) {
            // Vanilla's own wear call: it respects Unbreaking and creative mode, and breaks the
            // item when its durability runs out. The slot only tells clients which hand to show
            // the break in. Epic Fight can swing an offhand weapon, so look in both hands.
            EquipmentSlot slot = player.getOffhandItem() == usedItem ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
            usedItem.hurtAndBreak(hit.extraDurabilityLoss(), player, slot);
        }
        return hit.extraDamage();
    }

    /**
     * Has a blow of the swing this player is in taken from the Focus, or a blow of this very tick? Such a blow
     * fills nothing ({@link FocusGain}): it was paid from the same bar.
     */
    public static boolean spentInThisSwing(ServerPlayer player) {
        return SPENT.isDone(player);
    }

    /**
     * Is this item a fist or a weapon for cursed energy?
     * <p>
     * A fist is whatever Epic Fight swings with its fist moves: an empty hand, an item with no
     * moveset of its own such as a stick or a torch, and gloves. Everything with another weapon
     * category (sword, axe, spear, pickaxe, bow and so on) is a weapon. A weapon that vanilla
     * says cannot be damaged, such as one with the Unbreakable tag, is the unbreakable kind.
     * <p>
     * An axe, a pickaxe and a shovel are asked for by their item class: Epic Fight 21.17.3 gives them moves and damage of
     * their own but forgets to name their category, and then answers "fist".
     */
    public static CeModel.Carrier carrierOf(ItemStack usedItem) {
        if (usedItem.isEmpty()) {
            return CeModel.Carrier.FIST;
        }
        // Never null: an item Epic Fight knows nothing about gets its empty capability, whose category is FIST.
        CapabilityItem capability = EpicFightCapabilities.getItemStackCapability(usedItem);
        WeaponCategory category = capability.getWeaponCategory();
        // NOT_WEAPON is Epic Fight's own word for an item that is no weapon.
        boolean isTool = usedItem.getItem() instanceof DiggerItem;
        if (!isTool && (category == CapabilityItem.WeaponCategories.FIST || category == CapabilityItem.WeaponCategories.NOT_WEAPON)) {
            return CeModel.Carrier.FIST;
        }
        return usedItem.isDamageableItem() ? CeModel.Carrier.WEAPON : CeModel.Carrier.UNBREAKABLE_WEAPON;
    }
}
