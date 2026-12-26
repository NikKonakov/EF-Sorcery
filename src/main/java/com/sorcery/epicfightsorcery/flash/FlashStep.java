package com.sorcery.epicfightsorcery.flash;

import static com.sorcery.epicfightsorcery.text.NumberText.oneDecimal;
import static com.sorcery.epicfightsorcery.testui.TestPanel.percent;

import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import com.sorcery.epicfightsorcery.flash.FlashMove.Situation;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.gametest.framework.GameTestServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;

/**
 * Server. The step after Mastery in the game. It opens with the first Black Flash, and that one comes by itself: the rules are in
 * {@link FirstFlash}, how near he is in {@link FlashTries}. This class rolls, opens the step and says so afterwards.
 * <p>
 * The step is open from that blow on, so that the gauge works in this first Zone already. Its title waits until the Zone is over: it
 * would stand in the middle of the fight. Until then he only sees what has happened to him.
 */
public final class FlashStep {
    private FlashStep() {}

    /** A timed hit after a timed hit is the same kind of blow, whichever hit of the series it was. */
    private static final String TIMED_HIT = "timed hit";

    /** Whether the enemy of the blow that is landing counts. Asked before the blow hurts him: whoever is dead is in no fight any more. */
    private record Asked(LivingEntity enemy, long at, boolean counts) {}

    private static final Map<ServerPlayer, Asked> ASKED = new WeakHashMap<>();

    /** Testers whose next blow of the right kind is the first Black Flash. By their ids, so that a death does not take it away. */
    private static final Set<UUID> NEXT_FOR_TEST = new HashSet<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_PRE.registerEvent(FlashStep::beforeHitDealt);
        gameBus.addListener(FlashStep::onPlayerTick);
        TestPanelSources.register(FlashStep::panelRows);
    }

    /** He is at Mastery, and the step after it is still closed. */
    private static boolean isBefore(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        return data.isSorcerer() && data.getStyleStep() == StyleStep.MASTERY && !FlashGauge.isOffForTest(player);
    }

    // =====================================================================
    // A try
    // =====================================================================

    private static void beforeHitDealt(DealDamageEvent.Pre event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && isBefore(player)) {
            ASKED.put(player, new Asked(event.getTarget(), player.level().getGameTime(), CombatTracker.verdict(player, event.getTarget()).counts()));
        }
    }

    /**
     * A delivering move of his style is hurting this one. Is it the first Black Flash? Asked once for each special he does: every
     * question is a roll.
     */
    public static boolean comesWith(ServerPlayer player, LivingEntity target, FlashMove move) {
        Asked asked = ASKED.get(player);
        boolean realEnemy = asked != null && asked.enemy() == target && asked.at() == player.level().getGameTime() && asked.counts();
        return isTheFirst(player, "special " + move.name(), realEnemy, false, true);
    }

    /** The same for a timed hit whose energy has just landed. */
    public static boolean comesWithTheFist(ServerPlayer player, boolean realEnemy) {
        return isTheFirst(player, TIMED_HIT, realEnemy, true, false);
    }

    private static boolean isTheFirst(ServerPlayer player, String blow, boolean realEnemy, boolean timedHit, boolean delivering) {
        FirstFlashTuning tuning = SorceryConfig.FLASH.stepTuning();
        SorceryData data = SorceryPlayers.get(player);
        if (!FirstFlash.isATry(data.getStyleStep().isAtLeast(StyleStep.BLACK_FLASH), isBefore(player), timedHit, delivering, tuning)) {
            return false;
        }
        if (NEXT_FOR_TEST.contains(player.getUUID())) {
            return true;
        }
        int fought = data.getStyleCombatTicks(StyleStep.MASTERY);
        if (!FirstFlash.counts(realEnemy, data.getFlashTries().since(fought), tuning)) {
            return false;
        }
        FlashTries tries = data.getFlashTries().with(blow, fought, tuning);
        data.setFlashTries(tries);
        float chance = tries.chance(tuning);
        boolean happens = FirstFlash.happens(chance, roll(player));
        if (!happens) {
            FightLog.note(player, "First Black Flash: try " + tries.counted() + " (" + blow + ") was none, its chance was " + percent(chance) + ".");
        }
        return happens;
    }

    /** From 0 up to, not including, 1. The server of the GameTests rolls the highest, so that no test meets one by chance: there only a certain one happens. */
    private static float roll(ServerPlayer player) {
        return player.server instanceof GameTestServer ? Math.nextDown(1.0F) : player.getRandom().nextFloat();
    }

    // =====================================================================
    // It has happened
    // =====================================================================

    /**
     * The first one has landed: the step is open, and so is its Zone.
     *
     * @param situation     decides how long the Zone is
     * @param freezeSeconds how long the picture stands
     */
    public static void opens(ServerPlayer player, Situation situation, float freezeSeconds) {
        NEXT_FOR_TEST.remove(player.getUUID());
        StyleLadder.openQuietly(player, StyleStep.BLACK_FLASH);
        if (SorceryConfig.FLASH.stepTuning().opensZone()) {
            Zone.flashLanded(player, situation, freezeSeconds);
        }
        player.setData(SorceryAttachments.FLASH_STEP_NOTICE, player.level().getGameTime() + Math.round(freezeSeconds * FlashModel.TICKS));
        FightLog.add(player, "The first Black Flash", "The step Black Flash is open. Its title comes when the Zone is over.");
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            tick(player);
        }
    }

    /**
     * Says that the step is open, once the Zone is over or there was none; also to somebody who died in it or left the world. Public so that a GameTest can let time pass.
     *
     * @return true when it was said just now
     */
    public static boolean tick(ServerPlayer player) {
        if (!player.hasData(SorceryAttachments.FLASH_STEP_NOTICE) || !player.isAlive() || Zone.isOnOrComing(player)
                || player.level().getGameTime() < player.getData(SorceryAttachments.FLASH_STEP_NOTICE)) {
            return false;
        }
        player.removeData(SorceryAttachments.FLASH_STEP_NOTICE);
        if (SorceryPlayers.get(player).getStyleStep() != StyleStep.BLACK_FLASH) {
            // A test command has put him elsewhere meanwhile.
            return false;
        }
        StyleLadder.announce(player, StyleStep.BLACK_FLASH);
        return true;
    }

    // =====================================================================
    // For a tester
    // =====================================================================

    public static boolean isNextForTest(ServerPlayer player) {
        return NEXT_FOR_TEST.contains(player.getUUID());
    }

    /** {@code /sorcery test firstflash}: the next blow of the right kind is the first Black Flash, without a roll and on any enemy; and back again. */
    public static void toggleNextForTest(ServerPlayer player) {
        if (!NEXT_FOR_TEST.remove(player.getUUID())) {
            NEXT_FOR_TEST.add(player.getUUID());
        }
        FightLog.add(player, isNextForTest(player) ? "First Black Flash: with the next right blow" : "First Black Flash: by chance", "");
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        if (!isBefore(player)) {
            return;
        }
        FirstFlashTuning tuning = SorceryConfig.FLASH.stepTuning();
        SorceryData data = SorceryPlayers.get(player);
        FlashTries tries = data.getFlashTries();
        int fought = data.getStyleCombatTicks(StyleStep.MASTERY);
        int since = tries.since(fought);
        float rests = tuning.gapSeconds() - since / (float) FlashModel.TICKS;
        panel.section("First Black Flash")
            .row("Tries so far", tries.counted() + ", certain at " + tuning.certainAt())
            .row("Chance of the next", isNextForTest(player) ? "certain" : percent(tries.with("", fought, tuning).chance(tuning)) + ", less for the same kind of blow")
            .fightRow("The next try counts", rests > 0.0F ? "after " + oneDecimal(rests) + " s of fighting" : "now");
    }
}
