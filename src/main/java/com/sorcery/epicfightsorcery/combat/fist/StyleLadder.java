package com.sorcery.epicfightsorcery.combat.fist;

import static com.sorcery.epicfightsorcery.core.text.NumberText.oneDecimal;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashTries;
import com.sorcery.epicfightsorcery.combat.rules.CombatState;
import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.FightVerdict;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogText;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.progress.feat.FeatEarnedPayload;
import com.sorcery.epicfightsorcery.progress.feat.ProgressNotice;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import com.sorcery.epicfightsorcery.progress.tree.PointWell;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;

/**
 * The style ladder in the running game (build plan {@code docs/archive/divergent-fist-v0.1.md},
 * block 2): it notices what a Sorcerer does in a fight, counts toward the next step, opens the
 * step and says so.
 * <p>
 * This class only connects, like {@code combat/divergent/DivergentFist}: every number and every yes or
 * no comes from {@link StyleLadderRules}, {@link SpecialKills} and {@code combat/rules/CombatState}.
 * What it listens for, by the step the Sorcerer is on:
 * <ul>
 *   <li><b>Lag:</b> a kill by the second impact ({@link #impactKilled}, told by
 *       {@code DivergentFist}).</li>
 *   <li><b>Echo:</b> which special hit an enemy last, and his death soon after it: Rhythm asks
 *       for kills with each special of the style ({@link SpecialKills}).</li>
 *   <li><b>Rhythm:</b> the death of a Cursed mob by the Sorcerer's bare hands or their second
 *       impact, in a fight in which the Sorcerer lost no health.</li>
 *   <li><b>Every step:</b> the minutes of real combat, which {@code combat/rules/CombatTracker}
 *       counts into the player data.</li>
 * </ul>
 * Only a real fight counts: the shared rules of {@code progress/feat/FeatGrants} (a Sorcerer, not in
 * creative, a mob that attacked, not from a spawner; debug mode lifts all but the first). Everything runs on the server. The
 * player's own client learns the step and the count of the next goal with the player data, for
 * the book.
 */
public final class StyleLadder {
    private StyleLadder() {}

    /** How often, in ticks, the ladder looks at the clock of the second way and at a series that ran out. */
    private static final int LOOK_EVERY_TICKS = 20;

    /**
     * The newest special that hit an enemy: whose it was, which one, and in which game tick. Server thread only; an
     * enemy that is gone leaves the map by itself.
     */
    private record Mark(ServerPlayer player, SpecialMove move, long gameTime) {
        /** The player as he is in the game now, or null when he has left. After a death the game has a new object for him. */
        @Nullable
        ServerPlayer owner() {
            return player.isRemoved() ? player.server.getPlayerList().getPlayer(player.getUUID()) : player;
        }
    }

    private static final Map<LivingEntity, Mark> MARKS = new WeakHashMap<>();

    /** What became of each player's last kill, as the fight log said it: only for the test panel. */
    private static final Map<ServerPlayer, String> LAST_KILL = new WeakHashMap<>();

    /** Call once from the mod's set-up with the game event bus ({@code NeoForge.EVENT_BUS}). */
    public static void register(IEventBus gameBus) {
        // Epic Fight posts this on the server after an attack of its battle mode has dealt its damage.
        // A special is such an attack, so every blow of one passes here.
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(StyleLadder::afterHitDealt);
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
     * the key the book's Style tab uses ({@code progress/book/BookStep.nameKey}), so a step has one name.
     */
    public static String nameKey(StyleStep step) {
        return "book." + EpicFightSorcery.MOD_ID + ".style_step." + step.id();
    }

    private static final String TOAST = "style_step_";
    private static final String NOTICE = "notice." + EpicFightSorcery.MOD_ID + ".style_step";

    /** The id the "you earned it" packet is sent with for a step ({@link #stepOf}). The client plays the sound; the title names the step. */
    static ResourceLocation toastId(StyleStep step) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, TOAST + step.id());
    }

    /** The step such an id stands for. Empty for a feat. */
    public static Optional<StyleStep> stepOf(ResourceLocation toast) {
        return Arrays.stream(StyleStep.values()).filter(step -> toastId(step).equals(toast)).findFirst();
    }

    // =====================================================================
    // What the game tells the ladder
    // =====================================================================

    /**
     * A second impact killed its target. At Lag this is what Echo asks for; at every other step
     * the game's death event has told {@link #onDeath} already.
     *
     * @param fight         was it a real fight? Asked before the impact: a dead mob is in no fight any more
     * @param countsAsAKill false when the same wave has given its one kill already
     */
    public static void impactKilled(ServerPlayer player, FightVerdict fight, boolean countsAsAKill) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || data.getStyleStep() != StyleStep.LAG) {
            return;
        }
        if (!fight.counts()) {
            doesNotCount(player, fight.limit().words());
        } else if (!countsAsAKill) {
            doesNotCount(player, "one kill for each wave");
        } else {
            countKill(player, fight);
        }
    }

    /** One more kill toward the next step, and the tester is told. */
    private static void countKill(ServerPlayer player, FightVerdict fight) {
        SorceryData data = SorceryPlayers.get(player);
        StyleStep step = data.getStyleStep();
        int count = data.getStyleCount() + 1;
        data.setStyleCount(count);
        tellKill(player, FightLogText.killCounts(step.countedNext().orElseThrow(), count,
            StyleLadderRules.goal(step, SorceryConfig.DIVERGENT.styleLadderTuning(), 0), fight.onlyByDebugMode() ? fight.limit().words() : ""));
        checkGate(player);
    }

    /** The tester is told why a kill was not one toward the next step: a kill that silently does not count looks like a bug. */
    private static void doesNotCount(ServerPlayer player, String why) {
        tellKill(player, FightLogText.killDoesNotCount(SorceryPlayers.get(player).getStyleStep().countedNext().orElseThrow(), why));
    }

    private static void tellKill(ServerPlayer player, String line) {
        FightLog.add(player, line, "");
        if (FightLog.reaches(player)) {
            LAST_KILL.put(player, line);
        }
    }

    private static void afterHitDealt(DealDamageEvent.Post event) {
        ServerPlayer player = MeleeHits.epicFightAttacker(event);
        // A splash and a wave of a special are blows of that special too.
        if (player != null && event.getModifiedDamage() > 0.0F && SpecialBlows.isStriking(player)) {
            SpecialBlows.moveOfBlow(player).ifPresent(move -> specialHit(player, event.getTarget(), move));
        }
    }

    /**
     * A blow of a special has hurt an enemy. At Echo the ladder remembers it: if he dies of this blow or soon after
     * it, the kill is this special's. A newer special takes the place of an older one, whoever made it. Public so
     * that a GameTest can call it with a stand-in player.
     */
    public static void specialHit(ServerPlayer player, LivingEntity target, SpecialMove move) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getStyleStep() == StyleStep.ECHO && data.usesDivergentFist()) {
            MARKS.put(target, new Mark(player, move, target.level().getGameTime()));
        }
    }

    /**
     * An enemy has died whom this player's special hit last. At Echo it is a kill with that special when he died
     * soon enough after it, in a real fight, and the special still needs one. Public so that a GameTest can call it.
     *
     * @param hitAt the game tick in which the special hit him
     */
    public static void specialKilled(ServerPlayer player, LivingEntity dead, SpecialMove move, long hitAt) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.getStyleStep() != StyleStep.ECHO || !data.usesDivergentFist()) {
            return;
        }
        StyleLadderRules.Tuning tuning = SorceryConfig.DIVERGENT.styleLadderTuning();
        List<SpecialKills.Row> rows = specialRows(data, tuning);
        // The fight is asked first, as for every other goal: a kill outside a real fight is nobody's.
        FightVerdict fight = CombatTracker.verdict(player, dead);
        if (!fight.counts()) {
            doesNotCount(player, fight.limit().words());
            return;
        }
        switch (SpecialKills.outcome(rows, move, hitAt, dead.level().getGameTime(), StyleLadderRules.specialKillTicks(tuning))) {
            case NOT_OF_THE_STYLE -> doesNotCount(player, move.words() + " is no special of this style");
            case TOO_LATE -> doesNotCount(player, "it died too long after " + move.words() + " hit it");
            case HAS_ENOUGH -> doesNotCount(player, move.words() + " has its " + StyleLadderRules.killsPerSpecial(tuning) + " already");
            case COUNTS -> {
                data.addSpecialKill(move.id());
                List<SpecialKills.Row> now = specialRows(data, tuning);
                data.setStyleCount(SpecialKills.done(now));
                SpecialKills.Row row = now.stream().filter(one -> one.move() == move).findFirst().orElseThrow();
                tellKill(player, FightLogText.specialKillCounts(move.words(), row.done(), row.goal(), data.getStyleCount(),
                    StyleLadderRules.goal(StyleStep.ECHO, tuning, now.size()), fight.onlyByDebugMode() ? fight.limit().words() : ""));
                checkGate(player);
            }
        }
    }

    /** The specials Rhythm asks kills with, for this player's style, each with its count. The book's rows come from the same list. */
    public static List<SpecialKills.Row> specialRows(ServerPlayer player) {
        return specialRows(SorceryPlayers.get(player), SorceryConfig.DIVERGENT.styleLadderTuning());
    }

    private static List<SpecialKills.Row> specialRows(SorceryData data, StyleLadderRules.Tuning tuning) {
        return SpecialKills.rows(SpecialRules.all(data.getFightingStyle()), data.getSpecialKills(), StyleLadderRules.killsPerSpecial(tuning));
    }

    private static void onDeath(LivingDeathEvent event) {
        LivingEntity dead = event.getEntity();
        DamageSource source = event.getSource();
        // The special that hit him last gets the kill, whatever he died of: a fall after a push is that push's kill.
        Mark mark = MARKS.remove(dead);
        ServerPlayer marker = mark != null ? mark.owner() : null;
        ServerPlayer killer = source.getEntity() instanceof ServerPlayer byPlayer ? byPlayer : null;
        StyleStep killersStep = killer != null ? SorceryPlayers.get(killer).getStyleStep() : null;
        if (marker != null) {
            specialKilled(marker, dead, mark.move(), mark.gameTime());
        }
        // A kill that has just opened a step says so, and is not asked about the step after it as well.
        if (killer != null && SorceryPlayers.get(killer).getStyleStep() == killersStep) {
            ServerPlayer player = killer;
            boolean byImpact = source.is(DivergentFist.DAMAGE_TYPE);
            boolean byBareHand = MeleeHits.isBlowOf(source, player)
                && FocusCharge.carrierOf(player.getMainHandItem()) == CeModel.Carrier.FIST;
            SorceryData data = SorceryPlayers.get(player);
            if (data.usesDivergentFist() && data.getStyleStep() == StyleStep.LAG && !byImpact) {
                doesNotCount(player, "not by the second impact");
            } else if (data.usesDivergentFist() && data.getStyleStep() == StyleStep.ECHO && player != marker) {
                doesNotCount(player, "no special of yours hit it last");
            }
            mobKilled(player, dead, byImpact || byBareHand);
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
        if (data.getStyleStep() != StyleStep.RHYTHM || !data.usesDivergentFist()) {
            return;
        }
        if (!byBareHands) {
            doesNotCount(player, "not by the bare hands");
            return;
        }
        if (!dead.getType().is(SorceryTags.CURSED_MOBS)) {
            doesNotCount(player, "not a Cursed mob");
            return;
        }
        // The fight is asked first: it counts only with a mob that attacked, and the clean
        // fight is one in which the player has lost no health since that first attack and which
        // began after this step opened.
        FightVerdict fight = CombatTracker.verdict(player, dead);
        CombatState.Clean clean = CombatTracker.cleanOf(player, dead);
        if (!fight.counts()) {
            doesNotCount(player, fight.limit().words());
        } else if (clean != CombatState.Clean.CLEAN) {
            doesNotCount(player, clean == CombatState.Clean.HEALTH_LOST ? "you lost health in this fight" : "the fight began before this step");
        } else {
            countKill(player, fight);
        }
    }

    /** The player tick: the second way (minutes of real combat). */
    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % LOOK_EVERY_TICKS != 0) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer() || data.getStyleStep().countedNext().isEmpty()) {
            return;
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
        if (!data.isSorcerer() || step.countedNext().isEmpty()) {
            return false;
        }
        StyleLadderRules.Tuning tuning = SorceryConfig.DIVERGENT.styleLadderTuning();
        List<SpecialKills.Row> specials = specialRows(data, tuning);
        if (step == StyleStep.ECHO) {
            // The one number is the sum of the specials' kills. Worked out here, so that it is true after a save
            // was loaded, and after the settings or the list of specials changed.
            data.setStyleCount(SpecialKills.done(specials));
        }
        if (!StyleLadderRules.opensNext(step, data.getStyleCount(), data.getStyleCombatMinutes(step), tuning, specials.size())) {
            return false;
        }
        open(player, step.countedNext().get());
        return true;
    }

    /**
     * Puts the player on a step and tells them once, so that it cannot be missed: a gold title in the
     * middle of the screen with the step's name, under it what it gives, and a sound. The counter of
     * the next goal starts from zero (the player data does that).
     */
    public static void open(ServerPlayer player, StyleStep step) {
        if (SorceryPlayers.get(player).getStyleStep() == step) {
            return;
        }
        openQuietly(player, step);
        announce(player, step);
    }

    /** Puts the player on a step he has earned and keeps still about it: for one that opens in the middle of a blow. {@link #announce} is owed. */
    public static void openQuietly(ServerPlayer player, StyleStep step) {
        // The minutes fought at the new step earlier stay: each step has its own clock, and only the command clears one.
        enter(player, step, false);
    }

    /** The title, the sound and the fight log's line for the step he is on. */
    public static void announce(ServerPlayer player, StyleStep step) {
        PacketDistributor.sendToPlayer(player, new FeatEarnedPayload(toastId(step)));
        SpecialFx.newStep(player);
        // There is room for one short line, so of two gains the greater one stands there; the book has both.
        ProgressNotice.show(player, Component.translatable(NOTICE, Component.translatable(nameKey(step))),
            SorceryConfig.SPECIAL.energyFrom() == step ? Component.translatable(NOTICE + ".specials")
                : step == StyleStep.BLACK_FLASH ? Component.translatable(NOTICE + ".black_flash") : cellsOf(step));
        // The line after the kill that did it: the fight log says that the step is open.
        tellKill(player, FightLogText.stepOpened(step));
    }

    /** "Focus: 4 cells", with the number of the config. */
    private static Component cellsOf(StyleStep step) {
        return Component.translatable(NOTICE + ".cells", StyleLadderRules.cells(step, SorceryConfig.DIVERGENT.styleLadderTuning()));
    }

    /**
     * Puts the player on a step and says nothing: for {@code /sorcery stage}, which is a test
     * tool. Everything that counts toward the step after it starts from zero: the counter, the
     * kills with each special, the fights that are open, and the combat minutes at this step,
     * also when the player was on it already (minutes fought there earlier would open the next
     * step again at the next look).
     */
    public static void set(ServerPlayer player, StyleStep step) {
        enter(player, step, true);
    }

    /**
     * The player stands on {@code step} from now on, and the goal of the step after it counts
     * from zero: the counter, the kills with each special, and the fights that are open. Without
     * the last one, the kill that opens Rhythm at Echo could, if it was a Cursed mob, open Mastery
     * too.
     *
     * @param clearClock also forget the combat minutes fought at this step
     */
    private static void enter(ServerPlayer player, StyleStep step, boolean clearClock) {
        SorceryData data = SorceryPlayers.get(player);
        if (!step.isAtLeast(data.getStyleStep())) {
            // Set back by a command: he keeps of his skills what the points of the lower step pay for.
            data.setSkillTree(PointWell.fitted(data.getSkillTree(), step, SorceryConfig.TREE.tuning()));
        }
        data.setStyleStep(step);
        data.setStyleCount(0);
        if (clearClock) {
            data.setStyleCombatTicks(step, 0);
        }
        data.clearSpecialKills();
        data.setFlashTries(FlashTries.NONE);
        CombatTracker.cleanFightsStartOver(player);
    }

    // =====================================================================
    // The test panel
    // =====================================================================

    /** The ladder's rows on the test panel ({@code dev/testui/TestPanelSources}), for a Sorcerer. */
    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SorceryData data = SorceryPlayers.get(player);
        if (!data.isSorcerer()) {
            return;
        }
        StyleLadderRules.Tuning tuning = SorceryConfig.DIVERGENT.styleLadderTuning();
        StyleStep step = data.getStyleStep();
        String next = step == StyleStep.MASTERY ? "comes by itself, see First Black Flash" : "none: this is the last step";
        String clock = "not asked here";
        if (step.countedNext().isPresent()) {
            next = step.countedNext().get().id() + ": " + data.getStyleCount() + " of "
                + StyleLadderRules.goal(step, tuning, SpecialRules.all(data.getFightingStyle()).size()) + " " + goalWords(step);
            int minutesGoal = StyleLadderRules.combatMinutesGoal(step, tuning);
            clock = oneDecimal(data.getStyleCombatMinutes(step)) + (minutesGoal > 0 ? " of " + minutesGoal : " (this way is off)");
        }
        // A clean fight is what Mastery's kill asks for: open, no health lost in it, begun after this step did.
        int fights = CombatTracker.opponents(player);
        String clean = fights == 0 ? "no open fight" : CombatTracker.cleanFights(player) + " of " + fights + " open";
        panel.section("Style ladder")
            .row("Step", step.id() + ", " + StyleLadderRules.cells(step, tuning) + " cells")
            .row("Style chosen in the book", data.isStyleChosen() ? "yes" : StyleChoiceRules.calls(true, step, false) ? "no, the book calls" : "not yet")
            .row("Next step", next)
            .row("Last kill", LAST_KILL.getOrDefault(player, "none yet"))
            .row("Combat minutes here", clock)
            .row("Clean fights now", clean);
        if (step == StyleStep.ECHO) {
            // What Rhythm asks for, special by special.
            for (SpecialKills.Row row : specialRows(data, tuning)) {
                panel.row("Kills with " + row.move().words(), row.done() + " of " + row.goal());
            }
        }
    }

    /** What the count toward the step after {@code step} counts, in a few words. */
    public static String goalWords(StyleStep step) {
        return switch (step) {
            case LAG -> "kills by the second impact";
            case ECHO -> "kills with the specials";
            case RHYTHM -> "clean kills of a Cursed mob";
            case MASTERY, BLACK_FLASH -> "";
        };
    }
}
