package com.sorcery.epicfightsorcery.combat.flash;

import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.api.utils.math.ValueModifier;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Server. The Zone in the game, the state after a Black Flash. The rules are in {@link ZoneModel} and {@link ZoneState}; this class
 * hears what happens and gives what the Zone gives:
 * <ul>
 *   <li>every blow of his bare hands in battle mode is a little harder ({@link #beforeHitDealt});</li>
 *   <li>a strengthened attack costs no Focus ({@link #strengthenedIsFree}, asked by {@code combat/divergent/DivergentFist}). A strengthened
 *       special still does: it takes the whole Focus for one big blow, and free it would be all he does;</li>
 *   <li>the next Black Flash is ready again after a short rest, without a blow that fills the gauge ({@link FlashModel#rested}), up to
 *       a limit.</li>
 * </ul>
 * Nothing protects him. A blow that hurts him takes time from it, and the end of a fight does not end it, because most Black
 * Flashes kill. Leaving battle mode and death do.
 * <p>
 * Not the sweep out of a block, which the config calls "zone" too ({@code combat/defense/StyleDefense}).
 */
public final class Zone {
    private Zone() {}

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(Zone::beforeHitDealt);
        gameBus.addListener(Zone::afterDamage);
        gameBus.addListener(Zone::onPlayerTick);
        gameBus.addListener(Zone::onClone);
        TestPanelSources.register(Zone::panelRows);
    }

    private static ZoneState stateOf(ServerPlayer player) {
        return player.getData(SorceryAttachments.ZONE_STATE);
    }

    public static boolean isIn(ServerPlayer player) {
        return stateOf(player).isIn();
    }

    /** Is he in one that lasts until he switches it off ({@link ZoneForTest})? */
    static boolean isEndless(ServerPlayer player) {
        return stateOf(player).isEndless();
    }

    /** In it, or his Black Flash has just landed and the Zone begins when the picture moves again. */
    static boolean isOnOrComing(ServerPlayer player) {
        ZoneState zone = stateOf(player);
        return zone.isIn() || zone.isComing();
    }

    /** The Zone has had all its Black Flashes: none can land before it is over. */
    public static boolean isFull(ServerPlayer player) {
        return stateOf(player).isFull(SorceryConfig.FLASH.zoneTuning());
    }

    /** How many Black Flashes have landed in the Zone he is in; 0 outside it. */
    public static int flashes(ServerPlayer player) {
        ZoneState zone = stateOf(player);
        return zone.isIn() ? zone.flashes() : 0;
    }

    /** Does his Zone last for so many ticks more, when nothing happens to it? */
    public static boolean lastsFor(ServerPlayer player, int ticks) {
        ZoneState zone = stateOf(player);
        return zone.isIn() && zone.ticksUntilItEnds() > ticks;
    }

    /** Its clock stands from now on, for so many ticks at most ({@code combat/special/ZoneGlide}). Blows he takes still cost him time. */
    public static void waits(ServerPlayer player, int ticks) {
        stateOf(player).waits(ticks);
    }

    /** Its clock runs again. @param gone ticks that it has stood for nothing */
    public static void goesOn(ServerPlayer player, int gone) {
        ZoneState zone = stateOf(player);
        zone.goesOn(gone);
        saves(player, zone);
    }

    /** What the gauge has to know before it takes anything. */
    static void tells(ServerPlayer player, FlashState gauge) {
        ZoneState zone = stateOf(player);
        FlashModel.Refill refill = !zone.isIn() || isFilledByBlows(player) ? FlashModel.Refill.BY_BLOWS
            : zone.standsForAPicture() ? FlashModel.Refill.STANDS : FlashModel.Refill.BY_TIME;
        gauge.zoneIs(zone.isIn(), zone.isAsleep(), zone.isFull(SorceryConfig.FLASH.zoneTuning()), refill);
    }

    /**
     * A full gauge for his own game. In the Zone the next Black Flash stays ready until that ends, so what is left of the lock is what is left
     * of the Zone. This only reads.
     */
    static FlashView locked(ServerPlayer player, float gauge, FlashState state) {
        ZoneState zone = stateOf(player);
        long now = player.level().getGameTime();
        if (zone.isEndless()) {
            return new FlashView(gauge, ZoneView.NEVER, zone.whole(), false);
        }
        return zone.isIn() && !isFilledByBlows(player) ? FlashView.of(gauge, zone.ticksUntilItEnds(), zone.whole(), now)
            : FlashView.of(gauge, state.lockTicksLeft(), FlashModel.lockTicks(SorceryConfig.FLASH.gaugeTuning()), now);
    }

    /** The same picture for his own game, with the sleep after the Zone in it. This only reads. */
    static FlashView view(ServerPlayer player, FlashView gauge) {
        return stateOf(player).isAsleep() ? gauge.fallsAsleep() : gauge;
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(ZoneLookPayload.TYPE, ZoneLookPayload.STREAM_CODEC, (payload, context) -> context.player().setData(SorceryAttachments.ZONE_LOOK, payload.look()));
    }

    /** What everybody who sees him is told about his Zone. Asked every tick, so it only reads. */
    public static ZoneView shown(ServerPlayer player) {
        return ZoneView.of(stateOf(player), player.level().getGameTime()).with(player.getData(SorceryAttachments.ZONE_LOOK));
    }

    /** Server. Does this player go without the Zone, to test? */
    public static boolean isOffForTest(ServerPlayer player) {
        return player.hasData(SorceryAttachments.NO_ZONE_FOR_TEST) && player.getData(SorceryAttachments.NO_ZONE_FOR_TEST);
    }

    /** {@code /sorcery test zone}: a Black Flash opens no Zone, and one that runs is over; and back again. */
    public static void toggleForTest(ServerPlayer player) {
        boolean off = !isOffForTest(player);
        player.setData(SorceryAttachments.NO_ZONE_FOR_TEST, off);
        if (off) {
            clear(player);
        }
        FightLog.add(player, off ? "The Zone: off" : "The Zone: on", "");
    }

    /** Server. Is a further Black Flash of this player earned with blows, as outside the Zone, to compare the two? */
    public static boolean isFilledByBlowsForTest(ServerPlayer player) {
        return player.hasData(SorceryAttachments.ZONE_BY_BLOWS_FOR_TEST) && player.getData(SorceryAttachments.ZONE_BY_BLOWS_FOR_TEST);
    }

    /** Does the gauge fill with blows in his Zone too? In one without end it is always full. */
    static boolean isFilledByBlows(ServerPlayer player) {
        return isFilledByBlowsForTest(player) && !stateOf(player).isEndless();
    }

    /** {@code /sorcery test zonerest}: in the Zone the gauge fills with blows and not by itself; and back again. */
    public static void toggleRestForTest(ServerPlayer player) {
        boolean byBlows = !isFilledByBlowsForTest(player);
        player.setData(SorceryAttachments.ZONE_BY_BLOWS_FOR_TEST, byBlows);
        FightLog.add(player, byBlows ? "The next Black Flash in the Zone: earned with blows" : "The next Black Flash in the Zone: after a rest", "");
    }

    /** Server. Does every further Black Flash of this player lengthen the Zone by the same share, to compare? */
    public static boolean areMovesAlikeForTest(ServerPlayer player) {
        return player.hasData(SorceryAttachments.ZONE_MOVES_ALIKE_FOR_TEST) && player.getData(SorceryAttachments.ZONE_MOVES_ALIKE_FOR_TEST);
    }

    /** {@code /sorcery test zonemoves}: a new move lengthens the Zone no more than a repeated one; and back again. */
    public static void toggleMovesForTest(ServerPlayer player) {
        boolean alike = !areMovesAlikeForTest(player);
        player.setData(SorceryAttachments.ZONE_MOVES_ALIKE_FOR_TEST, alike);
        FightLog.add(player, alike ? "The Zone: every further Black Flash adds the same" : "The Zone: a Black Flash with a new move adds more", "");
    }

    /** A new player object, after a death or on the way out of the End, keeps the test switches and nothing else. */
    private static void onClone(PlayerEvent.Clone event) {
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && isOffForTest(before)) {
            player.setData(SorceryAttachments.NO_ZONE_FOR_TEST, true);
        }
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && isFilledByBlowsForTest(before)) {
            player.setData(SorceryAttachments.ZONE_BY_BLOWS_FOR_TEST, true);
        }
        if (event.getOriginal() instanceof ServerPlayer before && event.getEntity() instanceof ServerPlayer player && areMovesAlikeForTest(before)) {
            player.setData(SorceryAttachments.ZONE_MOVES_ALIKE_FOR_TEST, true);
        }
    }

    // =====================================================================
    // Beginning and end
    // =====================================================================

    /**
     * A Black Flash of his has landed.
     *
     * @param move          the special that delivered it: the harder it was to land, the longer the Zone, and a move that is new in this Zone
     *                      lengthens it more than a repeated one. Empty for an ordinary attack
     * @param freezeSeconds how long the picture stands. A new Zone begins after it
     */
    public static void flashLanded(ServerPlayer player, Optional<FlashMove> move, float freezeSeconds) {
        if (isOffForTest(player)) {
            return;
        }
        ZoneState zone = stateOf(player);
        boolean alike = areMovesAlikeForTest(player);
        ZoneTuning tuning = alike ? SorceryConfig.FLASH.zoneTuning().allAlike() : SorceryConfig.FLASH.zoneTuning();
        boolean further = zone.isIn() && !zone.isEndless();
        boolean isNew = zone.isNew(move);
        int before = zone.ticksLeft();
        zone.flashLanded(move, Math.round(Math.max(0.0F, freezeSeconds) * FlashModel.TICKS), tuning);
        if (further) {
            FightLog.add(player, "The Zone goes on: Black Flash " + zone.flashes() + " of " + tuning.maxFlashes(),
                (alike ? "It adds " : isNew ? "A new move adds " : "The same move again adds ") + seconds(zone.ticksLeft() - before) + " s, "
                    + seconds(zone.ticksLeft()) + " s are left.");
        }
        saves(player, zone);
    }

    /** He is in no Zone any more, and his gauge does not sleep either. */
    public static void clear(ServerPlayer player) {
        ZoneState zone = stateOf(player);
        zone.clear();
        saves(player, zone);
    }

    /** The saved numbers are what the test panel and the command read. After a login the Zone itself is over. */
    private static void saves(ServerPlayer player, ZoneState zone) {
        SorceryPlayers.get(player).setZone(zone.ticksLeft(), zone.flashes());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /** One game tick of this player. Public so that a GameTest can let time pass for a stand-in player, whom the game never ticks. */
    public static void tick(ServerPlayer player) {
        ZoneState zone = stateOf(player);
        boolean withoutEnd = ZoneForTest.isOn(player) && isForTestNow(player);
        if (withoutEnd && !zone.isIn() && !zone.isComing()) {
            // The sleep after the last one does not count for him.
            zone.clear();
            zone.flashLanded(Optional.empty(), 0, SorceryConfig.FLASH.zoneTuning());
        }
        zone.neverEnds(withoutEnd);
        if (zone.isAtRest()) {
            // The usual case. A Zone in the save is one that a logout has ended.
            if (SorceryPlayers.get(player).isInZone()) {
                saves(player, zone);
            }
            return;
        }
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        ZoneTuning tuning = SorceryConfig.FLASH.zoneTuning();
        if (!player.isAlive()) {
            clear(player);
            return;
        }
        if (isOnOrComing(player) && patch != null && !patch.isEpicFightMode()) {
            // The sleep comes all the same, or leaving battle mode for a moment would be the way round it.
            zone.breaksOff(tuning);
            saves(player, zone);
            FightLog.note(player, "The Zone is over: he has left battle mode.");
            return;
        }
        ZoneState.Turn turn = zone.tick(tuning);
        saves(player, zone);
        switch (turn) {
            case BEGINS -> FightLog.add(player, "The Zone begins", seconds(zone.ticksLeft()) + " s: every blow x" + oneDecimal(tuning.damageFactor())
                + (SorceryConfig.FLASH.strengthenedFree.get() ? ", strengthened attacks cost no Focus." : "."));
            case ENDS -> {
                FlashGauge.zoneEnds(player);
                FightLog.add(player, "The Zone is over", "The gauge of Black Flash takes nothing for " + seconds(zone.sleepTicksLeft()) + " s.");
            }
            case WAKES -> FightLog.note(player, "The gauge of Black Flash takes again.");
            case NOTHING -> { }
        }
        if (zone.isEndless() && !zone.standsForAPicture()) {
            FlashGauge.fill(player);
        }
    }

    /** Can a tester have his Zone without end right now? */
    private static boolean isForTestNow(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return SorceryPlayers.isSorcerer(player) && player.isAlive() && !isOffForTest(player) && patch != null && patch.isEpicFightMode();
    }

    private static String seconds(int ticks) {
        return oneDecimal(ticks / (float) FlashModel.TICKS);
    }

    // =====================================================================
    // What it gives
    // =====================================================================

    /** Does a strengthened attack of his bare hands cost no Focus right now, and works with an empty one too? */
    public static boolean strengthenedIsFree(ServerPlayer player) {
        return isIn(player) && SorceryConfig.FLASH.strengthenedFree.get();
    }

    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        // The second impact has its own damage type, and it is worth what its Focus was worth.
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && isIn(player) && !DivergentFist.isStriking()
                && MeleeHits.isBlowOf(event.getDamageSource(), player)
                && FocusCharge.carrierOf(event.getDamageSource().getUsedItem()) == CeModel.Carrier.FIST) {
            event.getDamageSource().attachDamageModifier(ValueModifier.multiplier(ZoneModel.damageFactor(true, SorceryConfig.FLASH.zoneTuning())));
        }
    }

    // =====================================================================
    // What it costs
    // =====================================================================

    private static void afterDamage(LivingDamageEvent.Post event) {
        // As for the gauge: a blow is damage somebody dealt. Fire, poison and a fall have nobody.
        Entity attacker = event.getSource().getEntity();
        if (event.getEntity() instanceof ServerPlayer hurt && attacker != null && attacker != hurt && event.getNewDamage() > 0.0F) {
            blowTaken(hurt);
        }
    }

    /** Somebody's blow has hurt him. Public so that a GameTest can call it with a stand-in player, whom the game cannot hurt. */
    public static void blowTaken(ServerPlayer player) {
        ZoneState zone = stateOf(player);
        if (zone.blowTaken(SorceryConfig.FLASH.zoneTuning())) {
            saves(player, zone);
            FightLog.note(player, "The Zone: a blow has taken time from it, " + seconds(zone.ticksLeft()) + " s are left.");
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
        ZoneState zone = stateOf(player);
        panel.section("Zone")
            .fightRow("Zone", isOffForTest(player) ? "off" : zone.isEndless() ? "without end, for a test" : zone.isIn() ? seconds(zone.ticksLeft()) + " s left" + (zone.standsTicks() > 0 ? ", the clock stands" : "") : zone.isComing() ? "begins" : "not in it")
            .row("Black Flashes in it", zone.flashes() + " of " + SorceryConfig.FLASH.zoneTuning().maxFlashes())
            .row("The gauge sleeps", zone.isAsleep() ? seconds(zone.sleepTicksLeft()) + " s left" : "no");
    }
}
