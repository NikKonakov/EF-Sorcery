package com.sorcery.epicfightsorcery.flash;

import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.text.NumberText.percent;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.ChargeEffects;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.MeleeHits;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FlashShown;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.HitSplash;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.special.SpecialBlows;
import com.sorcery.epicfightsorcery.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.special.SpecialHit;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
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
 * special once, however many blows it has; the answer to a shot counts for more than any other. A blow that carries energy counts like any other. A weapon fills nothing.
 * <p>
 * It counts from the step Black Flash on ({@link #counts}).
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
        /** The game time of an attack whose energy was timed before the attack itself was counted. */
        long timedAt = Long.MIN_VALUE;
    }

    /** A swing that meets several enemies, one after the other, feeds once. */
    private static final OncePerSwing FED_IN_SWING = new OncePerSwing();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(FlashGauge::afterHitDealt);
        gameBus.addListener(FlashGauge::afterDamage);
        gameBus.addListener(FlashGauge::onPlayerTick);
        gameBus.addListener(FlashGauge::onClone);
        TestPanelSources.register(FlashGauge::panelRows);
    }

    private static Memory memoryOf(ServerPlayer player) {
        return player.getData(SorceryAttachments.FLASH_MEMORY);
    }

    /** His state, with the gauge as it is saved right now: death and the test commands change it there. */
    private static FlashState stateOf(ServerPlayer player, SorceryData data) {
        FlashState state = memoryOf(player).state;
        state.gaugeIs(data.getFlow());
        Zone.tells(player, state);
        return state;
    }

    /** Does the gauge count for this player at all? Only for a Sorcerer who has the step of Black Flash ({@link FlashStep}), and for a tester in a Zone without end. */
    public static boolean counts(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && (data.getStyleStep().isAtLeast(StyleStep.BLACK_FLASH) || Zone.isEndless(player)) && !isOffForTest(player);
    }

    /** Server. Does this player go without Black Flash, to test? */
    public static boolean isOffForTest(ServerPlayer player) {
        // Asked with hasData first, so that nothing is made for a player who never used it.
        return player.hasData(SorceryAttachments.NO_BLACK_FLASH_FOR_TEST) && player.getData(SorceryAttachments.NO_BLACK_FLASH_FOR_TEST);
    }

    /** {@code /sorcery test flash}: the gauge fills no more and what is in it is gone, so no blow is a Black Flash; and back again. */
    public static void toggleForTest(ServerPlayer player) {
        boolean off = !isOffForTest(player);
        player.setData(SorceryAttachments.NO_BLACK_FLASH_FOR_TEST, off);
        if (off) {
            memoryOf(player).state.clear();
            SorceryPlayers.get(player).setFlow(0.0F);
        }
        FightLog.add(player, off ? "Black Flash: off" : "Black Flash: on", "");
    }

    /** A new player object, after a death or on the way out of the End, keeps the test switch. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && isOffForTest(before)) {
            player.setData(SorceryAttachments.NO_BLACK_FLASH_FOR_TEST, true);
        }
    }

    /**
     * Is his gauge full and locked, and was it before the blow that is landing? The blow that fills it is not the Black Flash too: he has
     * to see and hear first that it is ready.
     */
    public static boolean isLockedBeforeThisBlow(ServerPlayer player) {
        FlashState state = memoryOf(player).state;
        return counts(player) && !Zone.isFull(player) && state.isLocked() && SorceryPlayers.get(player).getFlow() >= 1.0F
            && state.lockTicksLeft() < FlashModel.lockTicks(SorceryConfig.FLASH.gaugeTuning());
    }

    /** The same, and will it still be locked after so many ticks? In the Zone the lock lasts as long as the Zone. */
    public static boolean staysLockedFor(ServerPlayer player, int ticks) {
        return isLockedBeforeThisBlow(player) && (Zone.isIn(player) && !Zone.isFilledByBlows(player) || memoryOf(player).state.lockTicksLeft() > ticks);
    }

    /** His Black Flash has landed, and the gauge is empty. @param by the special that delivered it, which fills nothing any more; null for an ordinary attack */
    public static void spent(ServerPlayer player, @Nullable SpecialMove by) {
        Memory memory = memoryOf(player);
        memory.state.spent();
        memory.special = by;
        SorceryPlayers.get(player).setFlow(0.0F);
    }

    /** The Zone has run out, and with it a lock that began in it: the gauge sleeps now. */
    static void zoneEnds(ServerPlayer player) {
        memoryOf(player).state.spent();
        SorceryPlayers.get(player).setFlow(FlashModel.whenTheZoneEnds());
    }

    /**
     * The gauge has just locked. The specials that deliver a Black Flash are ready, whatever rest they had, and he alone hears that it is time.
     */
    private static void lockBegins(ServerPlayer player) {
        SorceryPlayers.fightingStyleInUse(player).ifPresent(style ->
            SpecialCooldowns.end(player, FlashMove.readyAtLock(style, SorceryConfig.FLASH.lockFreesDeliveringMoves.get())));
        if (player.connection != null) {
            // The author's pick: air that is drawn in and cut off, then two dry knocks. Not mistaken for a blow.
            player.playNotifySound(SorcerySounds.FLASH_READY.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        }
    }

    private static boolean isBareHand(ItemStack item) {
        return FocusCharge.carrierOf(item) == CeModel.Carrier.FIST;
    }

    /**
     * What his own game is told, to draw the gauge and the Zone. {@code SorceryPlayers} puts it into the state it sends. It asks every tick and
     * for every player, so this only reads.
     */
    public static FlashView view(ServerPlayer player) {
        float gauge = SorceryPlayers.get(player).getFlow();
        FlashState state = memoryOf(player).state;
        if (!state.isLocked() || gauge < 1.0F) {
            return Zone.view(player, FlashView.of(gauge, 0, 0, 0L));
        }
        return Zone.view(player, Zone.locked(player, gauge, state));
    }

    /** What everybody else sees of it: bolts on his fists. Asked every tick too, so it only reads. */
    public static FlashShown shown(ServerPlayer player) {
        FlashView his = view(player);
        if (ChargeEffects.hidden(player)) {
            return FlashShown.NONE;
        }
        return switch (his.stage(player.level().getGameTime())) {
            case LOCKED -> FlashShown.ALWAYS;
            case ALL_CORNERS -> FlashShown.NOW_AND_THEN;
            case NOTHING, LOWER_CORNERS, ASLEEP -> FlashShown.NONE;
        };
    }

    /** For a tester: the gauge is full, and the next tick locks it. Not outside battle mode, where it would be emptied again at once. */
    public static void fill(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (counts(player) && patch != null && patch.isEpicFightMode()) {
            SorceryPlayers.get(player).setFlow(1.0F);
        }
    }

    /** Forgets what is kept about this player beside the saved gauge. For a GameTest: the game keeps a stand-in player between tests. */
    public static void forget(ServerPlayer player) {
        player.setData(SorceryAttachments.FLASH_MEMORY, new Memory());
        Zone.clear(player);
        FED_IN_SWING.undo(player);
    }

    /** The next hit is a new blow. For a GameTest that deals several blows within one tick of the world, and with no clip. */
    public static void blowIsOver(ServerPlayer player) {
        Memory memory = memoryOf(player);
        memory.hitAt = Long.MIN_VALUE;
        memory.timedAt = Long.MIN_VALUE;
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
            boolean answersAShot = SpecialBlows.hitOfBlow().filter(SpecialHit.COUNTER_SHOT::equals).isPresent();
            return feed(player, answersAShot ? FlashModel.Feed.SHOT_ANSWER : FlashModel.Feed.SPECIAL, blow);
        }
        if (memory.hitAt == now || FED_IN_SWING.isDone(player)) {
            return 0.0F;
        }
        memory.hitAt = now;
        FED_IN_SWING.done(player);
        float gain = feed(player, FlashModel.Feed.HIT, blow);
        return memory.timedAt == now ? gain + feed(player, FlashModel.Feed.TIMED_HIT, "") : gain;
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

    /**
     * His answer has reached whoever shot at him from far away without a blow of his own: the crack in the floor. A special counts once, this way too.
     *
     * @return how much the gauge grew, 0 to 1
     */
    public static float shotAnswered(ServerPlayer player, LivingEntity shooter, SpecialMove by) {
        Memory memory = memoryOf(player);
        if (!counts(player) || !isBareHand(player.getMainHandItem()) || !isOpponent(player, shooter) || memory.special == by) {
            return 0.0F;
        }
        memory.special = by;
        return feed(player, FlashModel.Feed.SHOT_ANSWER, "special " + by.id());
    }

    /**
     * A tap of the energy key was in time and the energy went in with the fist ({@code technique/TimedHit}). The attack itself counts like
     * every other, so this adds only what a timed one is worth more. With a tap a little early the energy lands before the attack is
     * counted; then it waits for that.
     *
     * @param touchedAt the game time at which the fist touched
     * @return how much the gauge grew at once, 0 to 1
     */
    public static float timedHit(ServerPlayer player, LivingEntity target, long touchedAt) {
        if (!counts(player) || !isOpponent(player, target)) {
            return 0.0F;
        }
        Memory memory = memoryOf(player);
        if (memory.hitAt != touchedAt) {
            memory.timedAt = touchedAt;
            return 0.0F;
        }
        return feed(player, FlashModel.Feed.TIMED_HIT, "");
    }

    // =====================================================================
    // Shared
    // =====================================================================

    private static float feed(ServerPlayer player, FlashModel.Feed feed, String blow) {
        SorceryData data = SorceryPlayers.get(player);
        FlashState state = stateOf(player, data);
        FlashTuning tuning = SorceryConfig.FLASH.gaugeTuning();
        float before = state.gauge();
        return tells(player, feed, before, state, feed == FlashModel.Feed.TIMED_HIT ? state.timed(tuning) : state.feed(feed, blow, tuning), tuning);
    }

    private static float tells(ServerPlayer player, FlashModel.Feed feed, float before, FlashState state, FlashState.Fed fed, FlashTuning tuning) {
        SorceryPlayers.get(player).setFlow(state.gauge());
        if (!(fed.gain() > 0.0F)) {
            return 0.0F;
        }
        FightLog.note(player, "Black Flash gauge +" + oneDecimal(fed.gain() * 100.0F) + "% for " + wordsOf(feed)
            + (fed.repeated() ? ", a part only: this blow was among his last " + tuning.memory() : "")
            + (fed.chained() ? ", with the piece for a special out of a series" : "")
            + ": " + percent(before) + "% -> " + percent(state.gauge()) + "%.");
        if (fed.locks()) {
            lockBegins(player);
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
            case TIMED_HIT -> "his timing, on top of the attack";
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
        if (turn == FlashState.Turn.LOCKED) {
            lockBegins(player);
            if (Zone.isIn(player)) {
                FightLog.note(player, "In the Zone the next Black Flash is ready.");
            }
        } else if (turn == FlashState.Turn.LOCK_OVER) {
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
            .fightRow("Gauge", counts(player) ? TestPanel.percent(data.getFlow()) : "counts from the step Black Flash on")
            .row("Lock", lock)
            .row("Last blows", blows.isEmpty() ? "none yet" : String.join(", ", blows));
    }
}
