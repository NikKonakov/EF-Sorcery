package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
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
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/**
 * The Focus in the running game (roadmap step 2.6): holding the Charge key moves cursed energy
 * into the Focus, a charged Focus keeps its level for a while and then leaks slowly, and the next melee hit spends all
 * of it for extra damage, in Epic Fight's battle mode and outside it. A fist hit spends only
 * the share of the style ladder's step the Sorcerer is on (see {@link #spendOnHit}).
 * <p>
 * A Sorcerer who enters battle mode also takes a stance: they are slowed for a moment, and then
 * the Focus gets a small charge for free ({@link #beginStance}, {@link #tickStance}). A parry moves
 * cursed energy into the Focus all at once ({@link #fillFromPool}).
 * <p>
 * Like {@link CursedEnergy}, this class only connects the game to {@link CeModel}. Everything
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

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(FocusCharge::onPlayerTick);
        // Epic Fight posts this on the server just before it works out an attack's damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(FocusCharge::beforeHitDealt);
        // A plain vanilla punch or swing, made outside battle mode, never reaches that hook.
        // LOWEST makes this listener run after Epic Fight's own, which applies Reinforcement
        // to the same event, so the charge is always added last.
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
    // The Charge key
    // =====================================================================

    /** A client says its Charge key went down or came up. Runs on the server's main thread. */
    private static void onChargeKey(ChargeKeyPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            setKeyHeld(player, payload.held());
        }
    }

    /**
     * Remembers whether the player holds the Charge key. It is kept in an unsaved attachment on
     * the player entity, so it is gone after death or a relog, where the key counts as released
     * until the client says otherwise.
     */
    public static void setKeyHeld(ServerPlayer player, boolean held) {
        player.setData(SorceryAttachments.CHARGE_KEY_HELD, held);
    }

    /** True while the player is charging: the key is held and the player can act. */
    public static boolean isCharging(ServerPlayer player) {
        return player.getData(SorceryAttachments.CHARGE_KEY_HELD) && player.isAlive() && !player.isSpectator();
    }

    // =====================================================================
    // Charging and leaking
    // =====================================================================

    /** The player tick, not the level tick, which runs once for every loaded dimension. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (isCharging(player)) {
            charge(player);
        } else if (player.tickCount % LEAK_INTERVAL_TICKS == 0) {
            leakAfterHold(player, LEAK_INTERVAL_TICKS, player.level().getGameTime());
        }
        tickStance(player);
    }

    /**
     * One tick of charging for a Sorcerer: faster in a real fight than outside one, paid from
     * the cursed energy pool, and with no effect on movement. A full Focus just holds.
     */
    public static void charge(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        float before = data.getFocus();
        CeModel.Charge charged = CeModel.chargeTick(
            before, data.getCursedEnergy(), CombatTracker.isInCombat(player), SorceryConfig.ceTuning());
        store(player, data, charged);
        // What everybody sees: an aura while the Focus grows, a burst when it becomes full.
        ChargeEffects.charging(player, CeModel.chargeLook(before, charged.focus()));
    }

    /**
     * Raises a Sorcerer's Focus to {@code upTo} at once, for the price the Charge key takes too: a
     * parry does this. A pool that cannot pay for all of it pays for what it can, a Focus that is
     * higher stays, and the hold before the leak starts again. Nothing is shown here, because what
     * it looks like belongs to whatever filled it.
     *
     * @param upTo the level to reach, 0 to 1
     * @return how much the Focus grew, 0 to 1; 0 for a Human too
     */
    public static float fillFromPool(ServerPlayer player, float upTo) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return 0.0F;
        }
        float before = data.getFocus();
        CeModel.Charge filled = CeModel.fillTo(before, data.getCursedEnergy(), upTo, SorceryConfig.ceTuning());
        store(player, data, filled);
        return filled.focus() - before;
    }

    /** Writes what a charge left behind and starts the hold before the leak again. */
    private static void store(ServerPlayer player, SorceryData data, CeModel.Charge charged) {
        // Both setters do nothing when the value did not change, so a full Focus sends no updates.
        data.setFocus(charged.focus());
        data.setCursedEnergy(charged.cursedEnergy());
        if (charged.focus() > 0.0F) {
            // The hold is counted from the last tick of charging, also when a full Focus is only
            // being held: the 20 seconds start when the key is released.
            hold(player).charged(charged.focus(), player.level().getGameTime());
        }
    }

    // =====================================================================
    // The stance on entering battle mode
    // =====================================================================

    /** The name of the slow-down a player carries during the wind-up; removing it by this name ends it. */
    public static final ResourceLocation STANCE_SLOW_ID =
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "stance_windup");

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
     * {@code focus.battleModeWindupSeconds} the game slows them by {@code focus.battleModeSlow},
     * and then the Focus is charged a little ({@link #tickStance}). The stance may be taken
     * again as often as the player likes.
     * <p>
     * There is no stance, and no slow-down, when it has nothing to give: the Focus already
     * holds {@code focus.battleModeCharge} or more.
     *
     * @return true when the wind-up started; false for a Human, a dead player or a spectator,
     *         and when the Focus is full enough already
     */
    public static boolean beginStance(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        float level = SorceryConfig.FOCUS_BATTLE_MODE_CHARGE.get().floatValue();
        if (!(CeModel.raiseTo(data.getFocus(), level) > data.getFocus())) {
            return false;
        }
        stance(player).begin(player.getHealth());
        setSlowed(player, true);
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

    /** How far the wind-up has come, from 0 to 1; 0 when no stance is being taken. */
    public static float stanceProgress(ServerPlayer player) {
        return stance(player).progress(stanceWindupTicks());
    }

    /**
     * One tick of the stance. While it lasts the player is slowed and shows the charging aura;
     * when the time is up the Focus is raised to {@code focus.battleModeCharge}, for free.
     * Being hit cancels it without a charge. Either way the slow-down ends.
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
        if (!data.isSorcerer() || !player.isAlive() || player.isSpectator()) {
            cancelStance(player);
            return StanceWindup.Step.CANCELLED;
        }
        StanceWindup.Step step = stance.tick(player.getHealth(), stanceWindupTicks());
        if (step == StanceWindup.Step.WINDING) {
            ChargeEffects.stanceWindup(player);
            return step;
        }
        // Completed or cancelled: the player may move freely again.
        setSlowed(player, false);
        if (step == StanceWindup.Step.DONE) {
            float before = data.getFocus();
            float after = CeModel.raiseTo(before, SorceryConfig.FOCUS_BATTLE_MODE_CHARGE.get().floatValue());
            if (after > before) {
                data.setFocus(after);
                hold(player).charged(after, player.level().getGameTime());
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
        double slow = SorceryConfig.FOCUS_BATTLE_MODE_SLOW.get();
        if (slowed && slow > 0.0) {
            // ADD_MULTIPLIED_TOTAL with -0.8 leaves 20% of the final speed, whatever else changed it.
            speed.addTransientModifier(
                new AttributeModifier(STANCE_SLOW_ID, -slow, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    private static int stanceWindupTicks() {
        return (int) Math.round(SorceryConfig.FOCUS_BATTLE_MODE_WINDUP_SECONDS.get() * CeTuning.TICKS_PER_SECOND);
    }

    private static StanceWindup stance(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.STANCE_WINDUP);
    }

    private static FocusHold hold(ServerPlayer player) {
        return HOLDS.computeIfAbsent(player, key -> new FocusHold());
    }

    private static int holdTicks() {
        return (int) Math.round(SorceryConfig.FOCUS_HOLD_SECONDS.get() * CeTuning.TICKS_PER_SECOND);
    }

    /**
     * What the player tick does once a second for a Focus that is not being charged: nothing
     * while the charged Focus still holds its level ({@code focus.holdSeconds} after it last
     * grew), and the slow leak after that. Public so that a GameTest can let time "pass".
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
        if (!(focus > 0.0F)) {
            return;
        }
        data.setFocus(CeModel.leakAfterHold(focus, sinceCharged, ticks, holdTicks(), SorceryConfig.ceTuning()));
    }

    /**
     * The Focus was set from outside the Charge key and the stance, by a command: its hold
     * starts now, as after charging.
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
            data.setFocus(CeModel.leak(data.getFocus(), ticks, SorceryConfig.ceTuning()));
        }
    }

    // =====================================================================
    // The charged hit
    // =====================================================================

    /** A Sorcerer's own melee attack is about to deal damage: spend the Focus on it. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player == null) {
            return; // An arrow or a thrown trident too: the Focus stays for the next fist.
        }
        // Epic Fight records the item the attack was made with; an empty stack is a bare hand.
        float extraDamage = spendOnHit(player, event.getTarget(), event.getDamageSource().getUsedItem());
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
        if (player == null) {
            return;
        }
        float extraDamage = spendOnHit(player, event.getEntity(), player.getMainHandItem());
        if (extraDamage > 0.0F) {
            event.setNewDamage(event.getNewDamage() + extraDamage);
        }
    }

    /**
     * The charged hit with no target named, so Divergent Fist cannot fire: a weapon spends the
     * whole Focus, a fist keeps it. Tests of the plain charged hit use it. Game code calls the
     * version below.
     */
    public static float spendOnHit(ServerPlayer player, ItemStack usedItem) {
        return spendOnHit(player, null, usedItem);
    }

    /**
     * Spends the Focus on one hit and says how much damage that adds to the hit itself.
     * <p>
     * A weapon turns the whole Focus into extra damage, takes extra cursed energy from the pool
     * and wears faster; a weapon that cannot wear pays more cursed energy instead (step 2.7).
     * <p>
     * A fist adds nothing to the punch. Its charge is the second impact of Divergent Fist, so
     * Divergent Fist decides how much of the Focus the punch takes (steps 3.2 and 3.3): the share
     * of the style ladder's step when it fires, and nothing at all when it does not. A punch that fires
     * nothing keeps the Focus: there is no bonus left to burn it for.
     *
     * @param target   the entity being hit, or null when there is none (see the version above)
     * @param usedItem the item the hit is made with; {@code ItemStack.EMPTY} for a bare hand
     * @return the damage to add to the hit; 0 when there was nothing to spend
     */
    public static float spendOnHit(ServerPlayer player, LivingEntity target, ItemStack usedItem) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !(data.getFocus() > 0.0F)) {
            return 0.0F;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float strength = CeModel.armorStrength(player.getArmorValue(), tuning);
        CeModel.Carrier carrier = carrierOf(usedItem);
        // Divergent Fist decides the share, and remembers the hit if a second impact follows.
        DivergentFistRules.Plan plan = DivergentFist.planHit(player, target, carrier == CeModel.Carrier.FIST);
        float focusSpent = plan.focusSpent();
        if (!(focusSpent > 0.0F)) {
            // A fist hit on which Divergent Fist does not fire (too little Focus, no target a
            // second impact can follow), or another mob of a swing on which it already
            // fired: nothing is taken.
            return 0.0F;
        }
        CeModel.ChargedHit hit = CeModel.chargedHit(
            focusSpent, data.getCursedEnergy(), strength, carrier, tuning, SorceryConfig.weaponTuning());
        // For the line the player reads once the hit has landed.
        HitReport.charged(player, focusSpent, hit.extraDamage(), carrier);

        data.setFocus(plan.focusLeft());
        data.setCursedEnergy(hit.cursedEnergy());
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
     * Is this item a fist or a weapon for cursed energy?
     * <p>
     * A fist is whatever Epic Fight swings with its fist moves: an empty hand, an item with no
     * moveset of its own such as a stick or a torch, and gloves. Everything with another weapon
     * category (sword, axe, spear, pickaxe, bow and so on) is a weapon. A weapon that vanilla
     * says cannot be damaged, such as one with the Unbreakable tag, is the unbreakable kind.
     */
    public static CeModel.Carrier carrierOf(ItemStack usedItem) {
        if (usedItem.isEmpty()) {
            return CeModel.Carrier.FIST;
        }
        // Never null: an item Epic Fight knows nothing about gets its empty capability, whose category is FIST.
        CapabilityItem capability = EpicFightCapabilities.getItemStackCapability(usedItem);
        WeaponCategory category = capability.getWeaponCategory();
        // NOT_WEAPON is Epic Fight's own word for an item that is no weapon.
        if (category == CapabilityItem.WeaponCategories.FIST || category == CapabilityItem.WeaponCategories.NOT_WEAPON) {
            return CeModel.Carrier.FIST;
        }
        return usedItem.isDamageableItem() ? CeModel.Carrier.WEAPON : CeModel.Carrier.UNBREAKABLE_WEAPON;
    }
}
