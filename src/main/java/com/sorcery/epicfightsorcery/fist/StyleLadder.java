package com.sorcery.epicfightsorcery.fist;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.combat.CombatState;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.combat.OncePerSwing;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.feat.FeatEarnedPayload;
import com.sorcery.epicfightsorcery.feat.FeatGrants;
import com.sorcery.epicfightsorcery.feat.ProgressNotice;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;

/**
 * The style ladder in the running game (build plan {@code docs/plans/divergent-fist-v0.1.md},
 * block 2): it notices what a Sorcerer does in a fight, counts toward the next step, opens the
 * step and says so.
 * <p>
 * This class only connects, like {@code technique/DivergentFist}: every number and every yes or
 * no comes from {@link StyleLadderRules}, {@link CleanSeries} and {@code combat/CombatState}.
 * What it listens for, by the step the Sorcerer is on:
 * <ul>
 *   <li><b>Lag:</b> a kill by the second impact ({@link #impactKilled}, told by
 *       {@code DivergentFist}).</li>
 *   <li><b>Echo:</b> bare-hand hits that land one after the other, and health the Sorcerer
 *       loses, which breaks that series.</li>
 *   <li><b>Rhythm:</b> the death of a Cursed mob by the Sorcerer's bare hands or their second
 *       impact, in a fight in which the Sorcerer lost no health.</li>
 *   <li><b>Every step:</b> the minutes of real combat, which {@code combat/CombatTracker}
 *       counts into the player data.</li>
 * </ul>
 * Only a real fight counts: the shared rules of {@code feat/FeatGrants} (a Sorcerer, not in
 * creative, a mob that attacked, not from a spawner). Everything runs on the server. The
 * player's own client learns the step and the count of the next goal with the player data, for
 * the book.
 */
public final class StyleLadder {
    private StyleLadder() {}

    /** How often, in ticks, the ladder looks at the clock of the second way and at a series that ran out. */
    private static final int LOOK_EVERY_TICKS = 20;

    /** One swing is one hit of the clean series, however many enemies it meets. */
    private static final OncePerSwing COUNTED_IN_SWING = new OncePerSwing();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(StyleLadder::afterHitDealt);
        // A plain vanilla punch, made outside battle mode, never reaches that hook. The same
        // event also says when the player lost health.
        gameBus.addListener(StyleLadder::afterVanillaDamage);
        // HIGH: before CombatTracker's listener, which ends the fight with the dead mob. The
        // question "was this a clean fight?" has to be asked while the fight is still open.
        gameBus.addListener(EventPriority.HIGH, StyleLadder::onDeath);
        gameBus.addListener(StyleLadder::onPlayerTick);
        // The ladder's own group on the test panel. The panel only reads; nothing here depends on it.
        TestPanelSources.register(StyleLadder::panelRows);
    }

    // =====================================================================
    // Names
    // =====================================================================

    /**
     * The lang key of a step's name, for example {@code book.epicfight_sorcery.style_step.echo}:
     * the key the book's Style tab uses ({@code book/BookStep.nameKey}), so a step has one name.
     */
    public static String nameKey(StyleStep step) {
        return "book." + EpicFightSorcery.MOD_ID + ".style_step." + step.id();
    }

    /**
     * The id the "you earned it" toast is sent with for a step. The toast names what it shows
     * by the lang key {@code feat.<namespace>.<path>}, so each step has such a key too.
     */
    static ResourceLocation toastId(StyleStep step) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "style_step_" + step.id());
    }

    // =====================================================================
    // What the game tells the ladder
    // =====================================================================

    /**
     * A second impact killed its target in a real fight (the caller has asked
     * {@code FeatGrants}). At Lag this is what Echo asks for.
     */
    public static void impactKilled(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.isSorcerer() && data.getStyleStep() == StyleStep.LAG) {
            data.setStyleCount(data.getStyleCount() + 1);
            checkGate(player);
        }
    }

    private static void afterHitDealt(DealDamageEvent.Post event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player
                // A projectile the player shot is not a hit of the hands.
                && event.getDamageSource().getDirectEntity() == player
                // The splash of Todo's last hit belongs to that hit; the series counts swings of the hands.
                && !HitSplash.isStriking()) {
            // In the "post" event this is the final damage, after the target's armor.
            punchLanded(player, event.getTarget(), event.getDamageSource().getUsedItem(), event.getModifiedDamage());
        }
    }

    private static void afterVanillaDamage(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer hurt && event.getNewDamage() > 0.0F) {
            healthLost(hurt);
        }
        // Null for everything but a vanilla punch or swing, also for the second impact: that is
        // not a hit of the series.
        ServerPlayer player = CursedEnergy.vanillaMeleeAttacker(event.getSource());
        if (player != null) {
            punchLanded(player, event.getEntity(), player.getMainHandItem(), event.getNewDamage());
        }
    }

    /**
     * A melee hit of the player has dealt its damage. At Echo a bare-hand hit on a mob the
     * player is really fighting is one hit of the clean series. Public so that a GameTest can
     * call it with a stand-in player.
     *
     * @param usedItem the item the hit was made with; {@code ItemStack.EMPTY} for a bare hand
     * @param damage   the final damage of the hit
     */
    public static void punchLanded(ServerPlayer player, LivingEntity target, ItemStack usedItem, float damage) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getStyleStep() != StyleStep.ECHO || !data.usesDivergentFist() || !(damage > 0.0F)) {
            return;
        }
        if (FocusCharge.carrierOf(usedItem) != CeModel.Carrier.FIST) {
            // The ladder is the bare-hand style's: a sword hit is no part of its series (roadmap question 86).
            return;
        }
        if (!FeatGrants.mayEarn(player) || !FeatGrants.counts(player, target)) {
            return;
        }
        if (COUNTED_IN_SWING.isDone(player)) {
            return; // A second enemy of the same swing.
        }
        COUNTED_IN_SWING.done(player);
        StyleLadderRules.Tuning tuning = SorceryConfig.styleLadderTuning();
        int hits = player.getData(SorceryAttachments.CLEAN_SERIES)
            .hit(player.level().getGameTime(), StyleLadderRules.seriesGapTicks(tuning));
        data.setStyleCount(hits);
        checkGate(player);
    }

    /**
     * The player lost health, to anything. A series that is running is broken. Public so that
     * a GameTest can call it. (The fights that stop being clean are marked by
     * {@code CombatTracker}, which hears the same event.)
     */
    public static void healthLost(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getStyleStep() != StyleStep.ECHO) {
            return;
        }
        player.getData(SorceryAttachments.CLEAN_SERIES).hitTaken();
        data.setStyleCount(0);
    }

    private static void onDeath(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        if (source.getEntity() instanceof ServerPlayer player) {
            boolean byImpact = source.is(DivergentFist.DAMAGE_TYPE);
            // A melee kill: the damage is a player's attack (Epic Fight's attacks use the same
            // vanilla type) and the player is also its "direct" cause. For an arrow that is the
            // arrow, and thorns on the player's armor have a type of their own.
            boolean byBareHand = source.is(DamageTypes.PLAYER_ATTACK) && source.getDirectEntity() == player
                && FocusCharge.carrierOf(player.getMainHandItem()) == CeModel.Carrier.FIST;
            mobKilled(player, event.getEntity(), byImpact || byBareHand);
        }
    }

    /**
     * A mob died by the player. At Rhythm, the kill of a Cursed mob in a real fight in which
     * the player lost no health is what Mastery asks for. Public so that a GameTest can call it.
     *
     * @param byBareHands true when the bare hands or their second impact made the kill
     */
    public static void mobKilled(ServerPlayer player, LivingEntity dead, boolean byBareHands) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getStyleStep() != StyleStep.RHYTHM || !data.usesDivergentFist() || !byBareHands) {
            return;
        }
        if (!dead.getType().is(SorceryTags.CURSED_MOBS)) {
            return;
        }
        if (!FeatGrants.mayEarn(player)) {
            // Creative and the like: nothing is earned there, and the tester knows it.
            return;
        }
        // The fight is asked first: counts() is true only for a mob that attacked, and the clean
        // fight is one in which the player has lost no health since that first attack and which
        // began after this step opened.
        boolean fought = FeatGrants.counts(player, dead);
        CombatState.Clean clean = CombatTracker.cleanOf(player, dead);
        boolean counted = fought && clean == CombatState.Clean.CLEAN;
        // The tester is told either way: a kill that silently does not count looks like a bug.
        FightLog.add(player, FightLogText.cleanKill(counted, fought, clean == CombatState.Clean.HEALTH_LOST),
            counted ? "" : "Mastery asks for the kill of a Cursed mob in a real fight: the mob attacked you, you lost no"
                + " health since then, and the fight began after you reached Rhythm.");
        if (counted) {
            data.setStyleCount(data.getStyleCount() + 1);
            checkGate(player);
        }
    }

    /** The player tick: the second way (minutes of real combat), and a series whose pause ran out. */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % LOOK_EVERY_TICKS != 0) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || data.getStyleStep().next().isEmpty()) {
            return;
        }
        if (data.getStyleStep() == StyleStep.ECHO && data.getStyleCount() > 0) {
            // The count the book shows falls back once the pause between two hits is over.
            int stillWorth = player.getData(SorceryAttachments.CLEAN_SERIES).hitsAt(
                player.level().getGameTime(), StyleLadderRules.seriesGapTicks(SorceryConfig.styleLadderTuning()));
            if (stillWorth == 0) {
                data.setStyleCount(0);
            }
        }
        checkGate(player);
    }

    // =====================================================================
    // Opening a step
    // =====================================================================

    /**
     * Opens the next step if the Sorcerer has done enough for it: the step's own goal, or the
     * minutes of real combat at the step they are on. Asked whenever one of the two numbers
     * can have grown.
     *
     * @return true when a step was opened just now
     */
    public static boolean checkGate(ServerPlayer player) {
        SorceryData data = SorceryPlayers.get(player);
        StyleStep step = data.getStyleStep();
        if (!data.isSorcerer() || step.next().isEmpty()) {
            return false;
        }
        if (!StyleLadderRules.opensNext(step, data.getStyleCount(), data.getStyleCombatMinutes(step),
                SorceryConfig.styleLadderTuning())) {
            return false;
        }
        open(player, step.next().get());
        return true;
    }

    /**
     * Puts the player on a step and tells them so that it cannot be missed: the toast, a gold
     * title in the middle of the screen and a line in the chat, like a feat. The counter of the
     * next goal starts from zero (the player data does that).
     */
    public static void open(ServerPlayer player, StyleStep step) {
        if (SorceryPlayers.get(player).getStyleStep() == step) {
            return;
        }
        // The minutes fought at the new step earlier stay: each step has its own clock, and only the command clears one.
        enter(player, step, false);
        PacketDistributor.sendToPlayer(player, new FeatEarnedPayload(toastId(step)));
        ProgressNotice.show(player, Component.translatable(nameKey(step)),
            Component.translatable("notice.epicfight_sorcery.style_step"));
    }

    /**
     * Puts the player on a step and says nothing: for {@code /sorcery stage}, which is a test
     * tool. Everything that counts toward the step after it starts from zero: the counter, a
     * series that was running, the fights that are open, and the combat minutes at this step,
     * also when the player was on it already (minutes fought there earlier would open the next
     * step again at the next look).
     */
    public static void set(ServerPlayer player, StyleStep step) {
        enter(player, step, true);
    }

    /**
     * The player stands on {@code step} from now on, and the goal of the step after it counts
     * from zero: the counter, a series that was running, and the fights that are open. Without
     * the last one, the punch that completes the series at Echo could open Rhythm and, by
     * killing a Cursed mob with the same blow, Mastery too.
     *
     * @param clearClock also forget the combat minutes fought at this step
     */
    private static void enter(ServerPlayer player, StyleStep step, boolean clearClock) {
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(step);
        data.setStyleCount(0);
        if (clearClock) {
            data.setStyleCombatTicks(step, 0);
        }
        player.getData(SorceryAttachments.CLEAN_SERIES).reset();
        CombatTracker.cleanFightsStartOver(player);
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    /** The ladder's rows on the test panel ({@code testui/TestPanelSources}), for a Sorcerer. */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        StyleLadderRules.Tuning tuning = SorceryConfig.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        String next = "none: this is the last step";
        String clock = "not counted at the last step";
        if (step.next().isPresent()) {
            next = step.next().get().id() + ": " + data.getStyleCount() + " of " + StyleLadderRules.goal(step, tuning)
                + " " + goalWords(step);
            int minutesGoal = StyleLadderRules.combatMinutesGoal(step, tuning);
            clock = oneDecimal(data.getStyleCombatMinutes(step)) + (minutesGoal > 0 ? " of " + minutesGoal : " (this way is off)");
        }
        // A clean fight is what Mastery's kill asks for: open, no health lost in it, begun after this step did.
        int fights = CombatTracker.opponents(player);
        String clean = fights == 0 ? "no open fight" : CombatTracker.cleanFights(player) + " of " + fights + " open";
        panel.section("Style ladder")
            .row("Step", step.id() + ", " + StyleLadderRules.impacts(step, tuning) + " per Focus")
            .row("Next step", next)
            .row("Combat minutes here", clock)
            .row("Clean fights now", clean);
    }

    /** What the count toward the step after {@code step} counts, in a few words. */
    public static String goalWords(StyleStep step) {
        return switch (step) {
            case LAG -> "kills by the second impact";
            case ECHO -> "hits in a row, none taken";
            case RHYTHM -> "clean kills of a Cursed mob";
            case MASTERY -> "";
        };
    }

    private static String oneDecimal(float value) {
        // Locale.ROOT keeps the decimal point a point on every computer.
        return String.format(Locale.ROOT, "%.1f", value);
    }
}
