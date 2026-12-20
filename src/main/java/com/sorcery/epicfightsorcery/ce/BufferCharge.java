package com.sorcery.epicfightsorcery.ce;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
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
 * The Buffer in the running game (roadmap step 2.6): holding the Charge key moves cursed energy
 * into the Buffer, a Buffer that is left alone leaks slowly, and the next melee hit spends all
 * of it for extra damage, in Epic Fight's battle mode and outside it.
 * <p>
 * A Sorcerer who enters battle mode also takes a stance: after standing still for a moment the
 * Buffer gets a small charge for free ({@link #beginStance}, {@link #tickStance}).
 * <p>
 * Like {@link CursedEnergy}, this class only connects the game to {@link CeModel}. Everything
 * runs on the server. The client's part is one packet, "key down" or "key up".
 */
public final class BufferCharge {
    private BufferCharge() {}

    /** The leak runs once a second, not every tick, so clients get one update a second. */
    private static final int LEAK_INTERVAL_TICKS = 20;

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        gameBus.addListener(BufferCharge::onPlayerTick);
        // Epic Fight posts this on the server just before it works out an attack's damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(BufferCharge::beforeHitDealt);
        // A plain vanilla punch or swing, made outside battle mode, never reaches that hook.
        // LOWEST makes this listener run after Epic Fight's own, which applies Reinforcement
        // to the same event, so the charge is always added last.
        gameBus.addListener(EventPriority.LOWEST, BufferCharge::beforeVanillaHitDealt);
        // Epic Fight posts this when a player switches between vanilla mode and battle mode,
        // on the client and on the server.
        EpicFightEventHooks.Player.TOGGLE_MODE.registerEvent(BufferCharge::onModeToggled);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        // playToServer: this packet only ever travels from a client to the server.
        registrar.playToServer(ChargeKeyPayload.TYPE, ChargeKeyPayload.STREAM_CODEC, BufferCharge::onChargeKey);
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
            leak(player, LEAK_INTERVAL_TICKS);
        }
        tickStance(player);
    }

    /**
     * One tick of charging for a Sorcerer: faster in a real fight than outside one, paid from
     * the cursed energy pool, and with no effect on movement. A full Buffer just holds.
     */
    public static void charge(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        float before = data.getBuffer();
        CeModel.Charge charged = CeModel.chargeTick(
            before, data.getCursedEnergy(), CombatTracker.isInCombat(player), SorceryConfig.ceTuning());
        // Both setters do nothing when the value did not change, so a full Buffer sends no updates.
        data.setBuffer(charged.buffer());
        data.setCursedEnergy(charged.cursedEnergy());
        // What everybody sees: an aura while the Buffer grows, a burst when it becomes full.
        ChargeEffects.charging(player, CeModel.chargeLook(before, charged.buffer()));
    }

    // =====================================================================
    // The stance on entering battle mode
    // =====================================================================

    /** Tunes how far from the starting spot still counts as standing still, in blocks. */
    private static final double STANCE_MAX_DRIFT = 0.5;

    /** A player switched mode, on the client or on the server. Only the server's player matters here. */
    private static void onModeToggled(TogglePlayerModeEvent event) {
        if (!(event.getPlayerPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getPlayerMode() == PlayerPatch.PlayerMode.EPICFIGHT) {
            beginStance(player);
        } else {
            // Leaving battle mode gives the stance up.
            stance(player).cancel();
        }
    }

    /**
     * A Sorcerer who enters battle mode takes a stance: they stand still for
     * {@code buffer.battleModeWindupSeconds}, and then the fists are charged a little
     * ({@link #tickStance}). The stance may be taken again as often as the player likes.
     *
     * @return true when the wind-up started; false for a Human, a dead player or a spectator
     */
    public static boolean beginStance(ServerPlayer player) {
        if (!SorceryPlayers.get(player).isSorcerer() || !player.isAlive() || player.isSpectator()) {
            return false;
        }
        stance(player).begin(player.getX(), player.getZ(), player.getHealth());
        return true;
    }

    /**
     * True while the player is winding the stance up: battle mode was entered, the time has not
     * run out, and the player has neither moved nor been hit. This is the state a stance pose
     * follows; {@link #stanceProgress} says how far it has come.
     */
    public static boolean isInStanceWindup(ServerPlayer player) {
        return stance(player).isActive();
    }

    /** How far the wind-up has come, from 0 to 1; 0 when no stance is being taken. */
    public static float stanceProgress(ServerPlayer player) {
        return stance(player).progress(stanceWindupTicks());
    }

    /**
     * One tick of the stance. While the player stands still it shows the charging aura; when the
     * time is up the Buffer is raised to {@code buffer.battleModeCharge}, for free. Moving away
     * or being hit cancels it without a charge.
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
            stance.cancel();
            return StanceWindup.Step.CANCELLED;
        }
        float level = SorceryConfig.BUFFER_BATTLE_MODE_CHARGE.get().floatValue();
        float before = data.getBuffer();
        float after = CeModel.raiseTo(before, level);
        StanceWindup.Step step = stance.tick(
            player.getX(), player.getZ(), player.getHealth(), stanceWindupTicks(), STANCE_MAX_DRIFT);
        if (after > before) {
            // The aura follows what happens: a Buffer that the stance cannot raise shows nothing.
            if (step == StanceWindup.Step.WINDING) {
                ChargeEffects.stanceWindup(player);
            } else if (step == StanceWindup.Step.DONE) {
                data.setBuffer(after);
                ChargeEffects.stanceCharged(player);
            }
        }
        return step;
    }

    private static int stanceWindupTicks() {
        return (int) Math.round(SorceryConfig.BUFFER_BATTLE_MODE_WINDUP_SECONDS.get() * CeTuning.TICKS_PER_SECOND);
    }

    private static StanceWindup stance(ServerPlayer player) {
        // getData creates an empty one the first time it is asked, so this is never null.
        return player.getData(SorceryAttachments.STANCE_WINDUP);
    }

    /** A Buffer that is not being charged leaks away slowly. */
    public static void leak(ServerPlayer player, int ticks) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getBuffer() > 0.0F) {
            data.setBuffer(CeModel.leak(data.getBuffer(), ticks, SorceryConfig.ceTuning()));
        }
    }

    // =====================================================================
    // The charged hit
    // =====================================================================

    /** A Sorcerer's own melee attack is about to deal damage: spend the Buffer on it. */
    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player)) {
            return;
        }
        // For a melee hit the player is also the "direct" cause. For an arrow or a thrown
        // trident the direct cause is the projectile, and the Buffer stays for the next fist.
        if (event.getDamageSource().getDirectEntity() != player) {
            return;
        }
        // Epic Fight records the item the attack was made with; an empty stack is a bare hand.
        float extraDamage = spendOnHit(player, event.getDamageSource().getUsedItem());
        if (extraDamage > 0.0F) {
            // attachDamageModifier is the way to change damage here (AGENTS.md, known traps).
            // Epic Fight adds this amount to the hit first and then applies the multiplier of
            // the attack move, so a heavy move also makes more of the charge.
            event.getDamageSource().attachDamageModifier(ValueModifier.adder(extraDamage));
        }
    }

    /** The same for a vanilla melee hit made outside battle mode: the item is the one in the main hand. */
    private static void beforeVanillaHitDealt(LivingDamageEvent.Pre event) {
        ServerPlayer player = CursedEnergy.vanillaMeleeAttacker(event.getSource());
        if (player == null) {
            return;
        }
        float extraDamage = spendOnHit(player, player.getMainHandItem());
        if (extraDamage > 0.0F) {
            event.setNewDamage(event.getNewDamage() + extraDamage);
        }
    }

    /**
     * Spends the whole Buffer on one hit and says how much damage that adds. A fist gets
     * the most out of it. A weapon gets less, takes extra cursed energy from the pool and wears
     * faster; a weapon that cannot wear pays more cursed energy instead (step 2.7).
     *
     * @param usedItem the item the hit is made with; {@code ItemStack.EMPTY} for a bare hand
     * @return the damage to add to the hit; 0 when there was nothing to spend
     */
    public static float spendOnHit(ServerPlayer player, ItemStack usedItem) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || !(data.getBuffer() > 0.0F)) {
            return 0.0F;
        }
        CeTuning tuning = SorceryConfig.ceTuning();
        float strength = CeModel.armorStrength(player.getArmorValue(), tuning);
        CeModel.Carrier carrier = carrierOf(usedItem);
        float bufferSpent = data.getBuffer();
        CeModel.ChargedHit hit = CeModel.chargedHit(
            bufferSpent, data.getCursedEnergy(), strength, carrier, tuning, SorceryConfig.weaponTuning());
        // For the line the player reads once the hit has landed.
        HitReport.charged(player, bufferSpent, hit.extraDamage(), carrier);

        data.setBuffer(0.0F);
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
