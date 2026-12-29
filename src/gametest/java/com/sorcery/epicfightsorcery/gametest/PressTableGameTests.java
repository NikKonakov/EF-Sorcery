package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.ChaseState;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.LeapsGoOn;
import com.sorcery.epicfightsorcery.combat.special.SpecialBlows;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialPaths;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules;
import com.sorcery.epicfightsorcery.combat.special.WhenFocusCounts;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignals;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import org.slf4j.Logger;
import yesman.epicfight.gameasset.Animations;

/**
 * GameTests of one tap on the energy key at every tick of a special, from before it to after its blow. The author, playing: "the results are strange, it is
 * not very stable". A player cannot count ticks, so a special may have one stretch in which the key counts, and no hole in it: whoever is a tick earlier or
 * later gets the same. A quick one takes the key until its blow. And no tap is lost without a word: it counts, or it waits for the next blow, or he is told that it came too late.
 * <p>
 * Each special is one row in the log, one letter for each tick of the tap: {@code B} a Black Flash, {@code E} energy, {@code w} waits for what comes next,
 * {@code l} told too late, {@code x} lost. A {@code |} stands where the special begins, a {@code :} where its first blow lands.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PressTableGameTests {
    private PressTableGameTests() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The special begins in this tick, the first tap comes in tick 1. */
    private static final int BEGINS = 8;
    /** Taps go on for so long after the last blow. */
    private static final int AFTERWARDS = 12;
    /** Half a second after the blow what follows it can still be called; the key is seen a tick later. */
    private static final int STILL_IN_TIME = 8;
    private static final int NEVER = -1;
    /** In the log: the rush came at a full gauge, and its Black Flash met nobody. */
    private static final char RUSHES_PAST = 'r';
    /** One stretch with energy, in it one of Black Flashes, and nothing lost. It begins before the special does. */
    private static final Pattern NO_HOLES = Pattern.compile("E*B*E*[wl]*");
    /** A quick special takes the key until its blow. What comes in the very last tick before it is for the next one. */
    private static final Pattern UNTIL_ITS_BLOW = Pattern.compile("[EB]*[EBw]");

    private static final Pattern ENERGY = Pattern.compile("[EB]+");

    /**
     * A special that begins on the ground.
     *
     * @param ahead    how far ahead the enemy stands
     * @param delivers a full gauge makes it a Black Flash. Written down here for each, by the author's list of the moves that can be one
     */
    private record Row(SpecialMove special, double ahead, boolean delivers) {}

    private static void isWithoutHoles(GameTestHelper helper, FightingStyle style, Row... rows) {
        List<String> wrong = new ArrayList<>();
        SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.25);
        try {
            for (Row row : rows) {
                for (boolean fullGauge : new boolean[] {false, true}) {
                    String what = style.id() + ", " + row.special().id() + (fullGauge ? ", full gauge" : "");
                    List<Integer> blows = new ArrayList<>();
                    tapped(helper, style, row, fullGauge, NEVER, blows, new boolean[1]);
                    if (blows.isEmpty()) {
                        wrong.add(what + ": it meets nobody");
                        continue;
                    }
                    StringBuilder letters = new StringBuilder();
                    StringBuilder shown = new StringBuilder();
                    StringBuilder rings = new StringBuilder();
                    for (int tap = 1; tap <= blows.getLast() + AFTERWARDS; tap++) {
                        boolean[] ring = {false};
                        char came = tapped(helper, style, row, fullGauge, tap, new ArrayList<>(), ring);
                        rings.append(tap == BEGINS ? "|" : "").append(tap == blows.getFirst() ? ":" : "").append(ring[0] ? 'o' : '.');
                        // The Black Flash of the Push Off is the rush after it. The tap has to bring that rush; whether it meets this stand-in is not up to the tap.
                        letters.append(came == RUSHES_PAST ? 'B' : came);
                        shown.append(tap == BEGINS ? "|" : "").append(tap == blows.getFirst() ? ":" : "").append(came);
                    }
                    LOGGER.info("Press table: {} {}", what, shown);
                    // The ring asks the same, a tick sooner than the key is heard.
                    LOGGER.info("Press table, the ring: {} {}", what, rings);
                    boolean isQuick = WhenFocusCounts.kindOf(row.special()) != StrengthenedRules.Kind.SLOW && !ChaseRules.goesOnByItself(row.special());
                    if (!NO_HOLES.matcher(letters).matches() || isQuick && !UNTIL_ITS_BLOW.matcher(letters.substring(0, blows.getFirst() - 1)).matches()) {
                        wrong.add(what + " " + shown);
                    }
                    // Whoever taps before the special has energy in it, and a full gauge makes the Black Flash of it, if it is one of those moves.
                    String before = letters.substring(0, BEGINS - 1);
                    if (!before.equals((fullGauge && row.delivers() ? "B" : "E").repeat(BEGINS - 1)) || !row.delivers() && letters.indexOf("B") >= 0) {
                        wrong.add(what + " " + shown + ": a tap before it gives " + before);
                    }
                    // The Push Off has a moment of its own: until the end of the flip.
                    boolean hasAFollowUp = WhenFocusCounts.kindOf(row.special()) == StrengthenedRules.Kind.WITH_A_FOLLOW_UP && !ChaseRules.goesOnByItself(row.special())
                        && row.special() != SpecialMove.CHASE_OFF;
                    int blow = blows.getFirst() - 1;
                    if (hasAFollowUp && !ENERGY.matcher(letters.substring(blow, blow + STILL_IN_TIME)).matches()) {
                        wrong.add(what + " " + shown + ": a tap after the blow is lost");
                    }
                }
            }
        } finally {
            SorceryConfig.STRENGTHENED.focusWindUpSeconds.set(0.0);
        }
        FormFight.done(helper, wrong);
    }

    /** Plays it once. {@code blows} gets the ticks in which the enemy loses health, {@code ring} whether the ring at the crosshair was open at the tap. */
    private static char tapped(GameTestHelper helper, FightingStyle style, Row row, boolean fullGauge, int tap, List<Integer> blows, boolean[] ring) {
        FormFight fight = new FormFight(helper, "sorcery_test_press_table", style);
        TestPlayers.asShipped(fight.player);
        TestPlayers.letTheEnergyKeyGo(fight.player);
        fight.player.setData(SorceryAttachments.CHASE, new ChaseState());
        SpecialCooldowns.clear(fight.player);
        FocusSignals.forget(fight.player);
        // The round before has left him in its clip.
        fight.patch.toEpicFightMode(false);
        fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        fight.patch.preTick();
        if (fullGauge) {
            fight.withAFullGauge();
        }
        fight.with(EntityType.HUSK, row.ahead(), 0.0);
        boolean[] energy = {false};
        boolean[] waits = {false};
        boolean[] rushes = {false};
        int[] over = {0};
        fight.goesOn(BEGINS + FormFight.TICKS, tick -> {
            if (tick == tap) {
                ring[0] = Chasing.isTheRingOpen(fight.player);
                FocusCharge.setKeyHeld(fight.player, true);
            } else if (tick == tap + 1) {
                FocusCharge.setKeyHeld(fight.player, false);
                waits[0] = FocusCharge.asksEnergy(fight.player);
            }
            if (tick == BEGINS) {
                fight.starts(row.special());
            }
            energy[0] |= SpecialBlows.beganWithEnergy(fight.player);
            rushes[0] |= plays(fight.patch, SorcerySpecials.CHASE_RUSH);
            if (fight.losses.getFirst().size() > blows.size()) {
                blows.add(tick);
            }
            over[0] = tick > Math.max(BEGINS, tap) && SpecialMoves.moveRunning(fight.player).isEmpty() ? over[0] + 1 : 0;
        }, () -> over[0] > AFTERWARDS);
        char came = 'x';
        if (fullGauge && SorceryPlayers.get(fight.player).getFlow() < 0.5F) {
            came = 'B';
        } else if (fullGauge && rushes[0]) {
            came = RUSHES_PAST;
        } else if (energy[0] || fight.impacts() > 0 || fight.focus() < 0.99F) {
            came = 'E';
        } else if (FocusSignals.timesTooLate(fight.player) > 0) {
            came = 'l';
        } else if (waits[0]) {
            came = 'w';
        }
        LeapsGoOn.switchForTest(fight.player, false);
        fight.isOver("", true, new ArrayList<>());
        return came;
    }

    @GameTest(template = "empty")
    public static void theBasesSpecialsTakeATapWithoutHoles(GameTestHelper helper) {
        isWithoutHoles(helper, FightingStyle.DIVERGENT, new Row(SpecialMove.RETURN_BLOW, 1.0, true), new Row(SpecialMove.FLYING_KICK, 1.0, true),
            new Row(SpecialMove.TWO_HAND_PUSH, 1.0, false));
    }

    @GameTest(template = "empty")
    public static void theBrawlersSpecialsTakeATapWithoutHoles(GameTestHelper helper) {
        isWithoutHoles(helper, FightingStyle.STEP_IN, new Row(SpecialMove.FINAL_BLOW, 1.0, true), new Row(SpecialMove.LIVER_BLOW, 1.0, true),
            new Row(SpecialMove.KNEE_UP, 0.8, false), new Row(SpecialMove.RISING_UPPERCUT, 0.8, false), new Row(SpecialMove.SLIDE, 1.5, false));
    }

    @GameTest(template = "empty")
    public static void thePowerhousesSpecialsTakeATapWithoutHoles(GameTestHelper helper) {
        isWithoutHoles(helper, FightingStyle.BRACED, new Row(SpecialMove.GROUND_BLOW, 1.2, false), new Row(SpecialMove.DROPKICK, 1.0, true),
            new Row(SpecialMove.HAMMER, 1.2, true), new Row(SpecialMove.SHOULDER_SHOVE, 0.8, false), new Row(SpecialMove.SIDE_SWEEP, 1.0, false));
    }

    @GameTest(template = "empty")
    public static void theTrickstersSpecialsTakeATapWithoutHoles(GameTestHelper helper) {
        isWithoutHoles(helper, FightingStyle.FOLDING, new Row(SpecialMove.CHASE_START, 1.0, false), new Row(SpecialMove.CHASE_TOP, 1.0, false),
            new Row(SpecialMove.CHASE_HEADBUTT, 0.8, true), new Row(SpecialMove.CHASE_FORWARD, 0.8, false),
            new Row(SpecialMove.CHASE_ROUND, -SpecialPaths.BEHIND_THE_ENEMY, true), new Row(SpecialMove.CHASE_OFF, 0.8, true));
    }
}
