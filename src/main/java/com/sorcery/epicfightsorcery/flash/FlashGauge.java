package com.sorcery.epicfightsorcery.flash;

import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.text.NumberText.percent;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.HitSplash;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialBlows;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server. The gauge of Black Flash in the game: it hears the blows of a player that land, his parries and dodged blows, the
 * blows that hurt him and the ticks, and takes each to the rules ({@link FlashState}, {@link FlashModel}). The value is saved
 * with the player ({@code SorceryData.getFlow}); his own game is told it with the state of the player ({@link #view}).
 * <p>
 * What fills it: a bare-hand blow of battle mode that takes health from an opponent (a mob, as for the Focus: also one out
 * of a spawner, and a peaceful one only once it fights back). One swing counts once, however many enemies it meets, and a
 * special once, however many blows it has. A blow that carries energy counts like any other. A weapon fills nothing.
 * <p>
 * It counts from the step Mastery on ({@link #counts}).
 */
public final class FlashGauge {
    private FlashGauge() {}

    /**
     * What is kept about one player between two moments, beside the saved gauge. It is an attachment of the player
     * ({@code SorceryAttachments.FLASH_MEMORY}), so a respawned or returning player begins with an empty one.
     */
    public static final class Memory {
        final FlashState state = new FlashState();
        /** The game time of his last ordinary attack that was counted: two enemies met in one tick are one blow. */
        long hitAt = Long.MIN_VALUE;
        /** The special that is running and has been counted; null when none has. */
        @Nullable SpecialMove special;
    }

    /** A swing that meets several enemies, one after the other, feeds once. */
    private static final OncePerSwing FED_IN_SWING = new OncePerSwing();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(FlashGauge::afterHitDealt);
        gameBus.addListener(FlashGauge::afterDamage);
        gameBus.addListener(FlashGauge::onPlayerTick);
        TestPanelSources.register(FlashGauge::panelRows);
    }

    private static Memory memoryOf(ServerPlayer player) {
        return player.getData(SorceryAttachments.FLASH_MEMORY);
    }

    /** His state, with the gauge as it is saved right now: death and the test commands change it there. */
    private static FlashState stateOf(ServerPlayer player, SorceryData data) {
        FlashState state = memoryOf(player).state;
        state.gaugeIs(data.getFlow());
        return state;
    }

    /** Does the gauge count for this player at all? A Sorcerer who has reached Mastery: Black Flash is the step after it. */
    public static boolean counts(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && data.getStyleStep().isAtLeast(StyleStep.MASTERY);
    }

    private static boolean isBareHand(ItemStack item) {
        return FocusCharge.carrierOf(item) == CeModel.Carrier.FIST;
    }

    /**
     * What his own game is told, to draw the gauge. {@code SorceryPlayers} puts it into the state it sends. It asks every tick and
     * for every player, so this only reads.
     */
    public static FlashView view(ServerPlayer player) {
        float gauge = SorceryPlayers.get(player).getFlow();
        FlashState state = memoryOf(player).state;
        if (!state.isLocked() || gauge < 1.0F) {
            return FlashView.of(gauge, 0, 0, 0L);
        }
        return FlashView.of(gauge, state.lockTicksLeft(), FlashModel.lockTicks(SorceryConfig.FLASH.gaugeTuning()),
            player.level().getGameTime());
    }

    /** Forgets what is kept about this player beside the saved gauge. For a GameTest: the game keeps a stand-in player between tests. */
    public static void forget(ServerPlayer player) {
        player.setData(SorceryAttachments.FLASH_MEMORY, new Memory());
        FED_IN_SWING.undo(player);
    }

    /** The next hit is a new blow. For a GameTest that deals several blows within one tick of the world, and with no clip. */
    public static void blowIsOver(ServerPlayer player) {
        Memory memory = memoryOf(player);
        memory.hitAt = Long.MIN_VALUE;
        memory.special = null;
        FED_IN_SWING.undo(player);
    }

    // =====================================================================
    // A blow that lands
    // =====================================================================

    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        if (player != null) {
            Optional<SpecialMove> special = SpecialBlows.moveOfBlow(player);
            // In the "post" event this is the final damage, after the target's armor.
            blowLanded(player, event.getTarget(), event.getModifiedDamage(), event.getDamageSource().getUsedItem(),
                special.orElse(null), special.map(move -> "special " + move.id()).orElseGet(() -> clipOf(player)));
        }
    }

    /** The clip that is playing for him, as the name of an ordinary attack: each hit of a series has its own. */
    private static String clipOf(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        // Epic Fight's empty clip has no name.
        return patch == null ? "" : String.valueOf(patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName());
    }

    /**
     * A melee hit of the player in battle mode has dealt its damage. It feeds the gauge when it is the blow itself: not a
     * splash, not a second enemy of the same swing, not a further blow of the same special.
     * Public so that a GameTest can call it with a stand-in player.
     *
     * @param damage   the final damage of the hit
     * @param usedItem the item the hit was made with; {@code ItemStack.EMPTY} for a bare hand
     * @param special  the special this blow belongs to; null for an ordinary attack
     * @param blow     which blow it is, for "the same again": the clip of an ordinary attack, the name of a special
     * @return how much the gauge grew, 0 to 1
     */
    public static float blowLanded(ServerPlayer player, LivingEntity target, float damage, ItemStack usedItem,
                                   @Nullable SpecialMove special, String blow) {
        // A splash, and all but one under a blow on the floor, are not the blow itself: the same hits that fill no cursed energy.
        // The second impact is no blow of its own.
        if (!(damage > 0.0F) || !counts(player) || !isBareHand(usedItem) || !isOpponent(player, target)
                || HitSplash.isStriking() || DivergentFist.isStriking() || !SpecialBlows.mayGiveEnergy(player)) {
            return 0.0F;
        }
        Memory memory = memoryOf(player);
        long now = player.level().getGameTime();
        if (special != null) {
            if (special == memory.special) {
                return 0.0F;
            }
            memory.special = special;
            return feed(player, FlashModel.Feed.SPECIAL, blow);
        }
        if (memory.hitAt == now || FED_IN_SWING.isDone(player)) {
            return 0.0F;
        }
        memory.hitAt = now;
        FED_IN_SWING.done(player);
        return feed(player, FlashModel.Feed.HIT, blow);
    }

    /**
     * A mob, not a player, not on the exclusion tag; one out of a spawner counts, because the gauge drains and is lost with
     * the fight. "Enemy" is vanilla's marker for mobs that are always hostile, like a zombie: a cow counts once it fights back.
     */
    private static boolean isOpponent(ServerPlayer player, Entity entity) {
        return CombatTracker.canBeOpponentAlsoFromASpawner(player, entity)
            && (entity instanceof Enemy || CombatTracker.isFighting(player, entity));
    }

    // =====================================================================
    // A defence
    // =====================================================================

    /**
     * He has parried a blow of an opponent, or slipped one with a dash or a dodge. {@code ce/FocusGain} calls it for the
     * same defence that fills the Focus: it knows who counts as an opponent and that one dodge counts once. With a weapon in
     * his hand it gives nothing, like a blow with one.
     *
     * @return how much the gauge grew, 0 to 1
     */
    public static float defended(ServerPlayer player) {
        return counts(player) && isBareHand(player.getMainHandItem()) ? feed(player, FlashModel.Feed.DEFENCE, "") : 0.0F;
    }

    // =====================================================================
    // Shared
    // =====================================================================

    private static float feed(ServerPlayer player, FlashModel.Feed feed, String blow) {
        SorceryData data = SorceryPlayers.get(player);
        FlashState state = stateOf(player, data);
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float before = state.gauge();
        FlashState.Fed fed = state.feed(feed, blow, tuning);
        data.setFlow(state.gauge());
        if (!(fed.gain() > 0.0F)) {
            return 0.0F;
        }
        FightLog.note(player, "Black Flash gauge +" + oneDecimal(fed.gain() * 100.0F) + "% for " + wordsOf(feed)
            + (fed.repeated() ? ", a part only: this blow was among his last " + tuning.memory() : "")
            + (fed.chained() ? ", with the piece for a special out of a series" : "")
            + ": " + percent(before) + "% -> " + percent(state.gauge()) + "%.");
        if (fed.locks()) {
            FightLog.add(player, "Black Flash gauge is full",
                "Locked for " + oneDecimal(tuning.lockSeconds()) + " s: "
                    + (tuning.lockedAgainstDamage() ? "neither time nor damage lowers it." : "time does not lower it, a blow he takes does."));
        }
        return state.gauge() - before;
    }

    private static String wordsOf(FlashModel.Feed feed) {
        return switch (feed) {
            case HIT -> "an ordinary attack";
            case SPECIAL -> "a special";
            case DEFENCE -> "a parry or a dodged blow";
            case TIMED_HIT -> "a timed hit";
            case SHOT_ANSWER -> "the answer to a shot";
        };
    }

    // =====================================================================
    // A blow that hurts him
    // =====================================================================

    private static void afterDamage(LivingDamageEvent.Post event) {
        // getEntity() of a damage source is whoever is responsible: for an arrow, the archer. Fire, poison and a fall have nobody.
        Entity attacker = event.getSource().getEntity();
        if (event.getEntity() instanceof ServerPlayer hurt && attacker != null && attacker != hurt && event.getNewDamage() > 0.0F) {
            blowTaken(hurt, event.getNewDamage() / Math.max(1.0F, hurt.getMaxHealth()));
        }
    }

    /**
     * Somebody's blow has taken health from him. Public so that a GameTest can call it with a stand-in player, whom the game cannot hurt.
     *
     * @param healthShareLost the damage as a share of his full health
     * @return how much of the gauge it took, 0 to 1
     */
    public static float blowTaken(ServerPlayer player, float healthShareLost) {
        SorceryData data = SorceryPlayers.get(player);
        if (!(data.getFlow() > 0.0F)) {
            return 0.0F;
        }
        FlashState state = stateOf(player, data);
        float before = state.gauge();
        float lost = state.damaged(healthShareLost, SorceryConfig.FLASH.gaugeTuning());
        data.setFlow(state.gauge());
        if (lost > 0.0F) {
            FightLog.note(player, "Black Flash gauge -" + oneDecimal(lost * 100.0F) + "% for a blow that took "
                + percent(healthShareLost) + "% of his health: " + percent(before) + "% -> " + percent(state.gauge()) + "%.");
        }
        return lost;
    }

    // =====================================================================
    // Time
    // =====================================================================

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** One game tick of this player. Public so that a GameTest can let time pass for a stand-in player, whom the game never ticks. */
    public static void tick(ServerPlayer player) {
        Memory memory = memoryOf(player);
        FlashState state = stateOf(player, SorceryPlayers.get(player));
        // "Under way" lasts until a wave the special sent out is over too, so a late hit of it is not a second special.
        if (memory.special != null && !SpecialMoves.isUnderWay(player)) {
            memory.special = null;
        }
        if (state.isAtRest()) {
            // The usual case: he is not fighting.
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        // The gauge belongs to one fight. After a login he is not in battle mode either, so what was saved is lost then.
        if (patch != null && !patch.isEpicFightMode()) {
            if (state.gauge() > 0.0F) {
                FightLog.note(player, "Black Flash gauge is empty: he has left battle mode.");
            }
            state.clear();
            data.setFlow(0.0F);
            return;
        }
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        FlashState.Turn turn = state.tick(tuning);
        data.setFlow(state.gauge());
        if (turn == FlashState.Turn.LOCK_OVER) {
            FightLog.add(player, "Black Flash gauge: the lock is over",
                "No delivering move landed in it: " + percent(state.gauge()) + "% of the gauge is left.");
        }
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        FlashState state = memoryOf(player).state;
        String lock = state.isLocked() ? oneDecimal(state.lockTicksLeft() / (float) FlashModel.TICKS) + " s left" : "not locked";
        // The end of a clip's name says which hit it is; the panel cuts a long row.
        List<String> blows = state.lastBlows().stream().map(blow -> blow.substring(blow.lastIndexOf('/') + 1)).toList();
        panel.section("Black Flash")
            .fightRow("Gauge", counts(player) ? TestPanel.percent(data.getFlow()) : "counts from Mastery on")
            .row("Lock", lock)
            .row("Last blows", blows.isEmpty() ? "none yet" : String.join(", ", blows));
    }
}
