package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusCue;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Specials with Focus, from Mastery on: the door to the forms of all styles. {@link SpecialMoves}, {@link SpecialBlows} and {@link SpecialAims} call here
 * at the few moments a form may change something, and know no form by name. A move without a form ({@link SpecialCast#form} is null) keeps the late second
 * impact of {@code technique/DivergentFist}. Whether there is enough Focus is asked in {@link SpecialCharge}. Server only.
 */
public final class Strengthened {
    private Strengthened() {}

    /** Testers whose specials with Focus are as before, with the late second impact. By their ids, so that a death does not bring the forms back. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    /** Called once from {@link SpecialMoves#init}. */
    static void init() {
        TestPanelSources.register(Strengthened::panelRows);
    }

    /** Another move in place of this one, from the first picture on: with Focus, and when it can do its work here. */
    static SpecialMove becomes(ServerPlayer player, SpecialMove move) {
        return move == SpecialMove.AIR_LARIAT && !isOffForTest(player) && FocusCharge.ticksUntilTheFocusComes(player) == 0
            && SpecialCharge.carriesEnergy(player, move) && PowerhouseForms.jumpsOntoAHead(player)
            ? SpecialMove.ELBOW_DROP : move;
    }

    /**
     * Is this one with Focus another move from its first picture on, for what is there right now? Then it cannot turn on the way, and begins only when
     * the Focus is there ({@link WaitsForTheFocus}).
     */
    static boolean isAnotherFromTheStart(ServerPlayerPatch patch, SpecialMove move) {
        ServerPlayer player = patch.getOriginal();
        return move.isLeap() && Chasing.isThereOnlyWithFocus(player) || !isOffForTest(player) && switch (move) {
            case AIR_LARIAT -> PowerhouseForms.jumpsOntoAHead(player);
            case SLIDE -> VanishingForms.SprintsThrough.isSomebodyAhead(patch);
            case CHASE_START -> SpecialPress.situation(patch) == SpecialRules.Situation.RUNNING && LongLeap.whom(patch).isPresent();
            case CHASE_STOMP -> StompPath.placeHeLooksAt(patch).isPresent();
            default -> false;
        };
    }

    /** For the book: does this special become something else with Focus? Every other one keeps the late second impact. Any side may ask. */
    public static boolean changes(SpecialMove asked) {
        // A stance is its answer: the blows it goes over into have the form.
        SpecialMove move = asked.strikesAs();
        return switch (move) {
            // These two have no form for it: the lariat becomes the leap onto a head ({@link #becomes}), and the leaps follow each other ({@link LeapsGoOn}).
            case AIR_LARIAT, CHASE_FORWARD -> true;
            default -> BaseForms.of(move).or(() -> BrawlerForms.of(move)).or(() -> PowerhouseForms.of(new SpecialCast(move, SpecialCast.Part.MOVE)))
                .or(() -> TricksterForms.of(move)).isPresent();
        };
    }

    /** The special begins, and whether it has energy is known. */
    static void begins(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        cast.form = cast.move == null || isOffForTest(player) ? null
            : BaseForms.of(cast.move).or(() -> BrawlerForms.of(cast.move)).or(() -> PowerhouseForms.of(cast)).or(() -> TricksterForms.of(player, cast.move)).orElse(null);
        if (cast.form != null) {
            cast.form.on = cast.withEnergy;
            cast.form.keyWasOn = FocusCharge.asksEnergy(player);
            cast.form.beganAt = StrengthenedForm.now(player);
            cast.form.takesOver(patch, cast);
        }
    }

    /** For {@code testui/TestSwitch}: the specials of this tester get no new part with Focus. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /** Is the energy of this special in its new part? Then its blows carry none, and fill no Focus either. */
    static boolean carriesTheEnergy(ServerPlayer player, SpecialCast cast) {
        return cast.form != null && cast.form.carriesTheEnergy() && !leavesItToTheBlackFlash(player, cast);
    }

    /**
     * The gauge is full, and this is a move that delivers the Black Flash, or it has delivered it already: the Black Flash comes, and the Focus stays for the
     * next special. So nothing of the energy goes into this one, neither a new part nor a late impact. The Trickster's push-off is left out: the long rush
     * is there only because its energy has been paid.
     */
    static boolean leavesItToTheBlackFlash(ServerPlayer player, SpecialCast cast) {
        if (cast.move == null || cast.move == SpecialMove.CHASE_OFF || isOffForTest(player)) {
            return false;
        }
        return cast.flash != null || FlashGauge.isLockedBeforeThisBlow(player) && !Zone.isFull(player)
            && SorceryPlayers.fightingStyleInUse(player).filter(style -> FlashMove.canDeliver(cast.move, style)).isPresent();
    }

    /** The same just before a blow takes this one's health: is the new part of any use against him? If not, the form steps back here. */
    static boolean keepsTheEnergyBack(ServerPlayer player, SpecialCast cast, @Nullable LivingEntity target) {
        if (leavesItToTheBlackFlash(player, cast)) {
            return true;
        }
        ServerPlayerPatch patch = target != null && carriesTheEnergy(player, cast) && !cast.focusSpent ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
        if (patch != null && cast.form.isUselessOn(patch, cast, target)) {
            cast.form.stepsBack = true;
        }
        return carriesTheEnergy(player, cast);
    }

    /** Blocks by which the splash of a blow on the floor reaches further. See {@link StrengthenedForm#widens}. */
    static double widens(ServerPlayer player, SpecialCast cast, Vec3 middle, double radius) {
        if (cast.form == null || leavesItToTheBlackFlash(player, cast)) {
            return 0.0;
        }
        stopsWithoutFocus(player, cast);
        return cast.form.carriesTheEnergy() ? cast.form.widens(player, cast, middle, radius) : 0.0;
    }

    /** See {@link StrengthenedForm#untilTheNewPart}. */
    static float untilTheNewPart(ServerPlayerPatch patch, SpecialCast cast, float time) {
        return cast.part == SpecialCast.Part.MOVE && carriesTheEnergy(patch.getOriginal(), cast) ? cast.form.untilTheNewPart(patch, cast, time) : 0.0F;
    }

    /** See {@link StrengthenedForm#goesOnAfterAMiss}. */
    static boolean goesOnAfterAMiss(ServerPlayer player, SpecialCast cast) {
        return cast.part == SpecialCast.Part.MOVE && carriesTheEnergy(player, cast) && cast.form.goesOnAfterAMiss(player);
    }

    /** See {@link StrengthenedForm#keepsThemNear}. */
    static boolean keepsThemNear(SpecialCast cast) {
        return cast.form != null && cast.form.keepsThemNear();
    }

    /** See {@link StrengthenedForm#shareOfTheOthers}. */
    static float shareOfTheOthers(ServerPlayer player, SpecialCast cast) {
        return carriesTheEnergy(player, cast) ? cast.form.shareOfTheOthers() : 0.0F;
    }

    /** See {@link StrengthenedForm#strikes}. */
    static void strikes(ServerPlayerPatch patch, SpecialCast cast) {
        if (cast.form != null && cast.part == SpecialCast.Part.NEW) {
            cast.form.strikes(patch, cast);
        }
    }

    /** The blow is about to land on these. See {@link StrengthenedForm#meets}. */
    static void meets(ServerPlayer player, SpecialCast cast, List<LivingEntity> there, Vec3 middle, double radius) {
        if (cast.form != null) {
            stopsWithoutFocus(player, cast);
            cast.form.meets(player, cast, there, middle, radius);
        }
    }

    /** The blow has landed on somebody who lives. @return true when the form has done to him what the blow does */
    static boolean lands(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target, SpecialHit hit, boolean blockBroken) {
        if (cast.form == null || leavesItToTheBlackFlash(patch.getOriginal(), cast)) {
            return false;
        }
        stopsWithoutFocus(patch.getOriginal(), cast);
        return cast.form.lands(patch, cast, target, hit, blockBroken);
    }

    /** The Focus has run out since the key was pressed, before anything was taken: then the special is an ordinary one again. */
    private static void stopsWithoutFocus(ServerPlayer player, SpecialCast cast) {
        if (cast.form.on && !cast.focusSpent && !(StrengthenedForm.price(player, cast) > 0.0F)) {
            cast.form.on = false;
            cast.withEnergy = false;
            FightLog.note(player, "The Focus has run out: the special stays ordinary.");
            SpecialCharge.tellsOfTooLittle(player, SpecialCharge.needed(player, cast.move), cast.focusGained);
        }
    }

    /** Every tick of the special, once it is known what its blows of this tick have come to: a late press, the Focus that comes, then the part that comes by itself. */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (cast.form == null) {
            // Only the late impact goes with it, so until its blow it makes no difference when the Focus comes. A stance hands it on to its answer.
            if (hasTheFocusCome(player, cast) && (cast.move == SpecialMove.ANSWER_STANCE || isBeforeItsBlow(cast, time)) && SpecialCharge.carriesEnergy(player, cast.move)) {
                cast.withEnergy = true;
                FightLog.note(player, "The Focus is there: the special has energy.");
            }
            return;
        }
        boolean keyOn = FocusCharge.asksEnergy(player);
        long downFor = FocusCharge.ticksSinceKeyDown(player);
        boolean pressed = keyOn && (!cast.form.keyWasOn || downFor >= 0L && StrengthenedForm.now(player) - downFor > cast.form.beganAt);
        cast.form.keyWasOn = keyOn;
        boolean counts = pressed && takesAPressNow(patch, cast, time);
        if (counts && !SpecialCharge.couldStillCarryEnergy(player, cast)) {
            // Once for each press: a held key is asked in every tick.
            if (cast.form.refusedPress != StrengthenedForm.now(player) - downFor) {
                cast.form.refusedPress = StrengthenedForm.now(player) - downFor;
                SpecialCharge.tellsOfTooLittle(player, cast.form.needs(player, cast), cast.focusGained);
            }
        } else if (counts && cast.focusComesIn == SpecialCast.NOT_CALLED) {
            cast.focusComesIn = FocusCharge.ticksUntilTheFocusComes(player);
            FightLog.note(player, "Focus was pressed in the middle of the special.");
        }
        boolean comes = hasTheFocusCome(player, cast) && keyOn;
        if (comes && !(takesAPressNow(patch, cast, time) && SpecialCharge.couldStillCarryEnergy(player, cast))) {
            // Too late for the new part, or the Focus is too low for it. As with a form that would do nothing here, the late impact goes with the blow.
            if (isBeforeItsBlow(cast, time) && SpecialCharge.carriesEnergy(player, cast.move)) {
                cast.form.on = true;
                cast.form.stepsBack = true;
                cast.withEnergy = true;
                FightLog.note(player, "The Focus is there: the special has energy, and no new part.");
                SpecialCharge.tellsOfTooLittle(player, cast.form.needs(player, cast), cast.focusGained);
            }
        } else if (comes) {
            cast.form.on = true;
            cast.form.pressedLate = true;
            cast.withEnergy = true;
            FightLog.note(player, "The Focus is there, and it still counts.");
            cast.form.isPressedLate(patch, cast);
        }
        cast.form.tick(patch, cast, time);
    }

    /** One tick less until the Focus is there. @return true in the tick in which it is */
    private static boolean hasTheFocusCome(ServerPlayer player, SpecialCast cast) {
        if (cast.focusComesIn > 0) {
            cast.focusComesIn--;
            return false;
        }
        if (cast.focusComesIn == SpecialCast.NOT_CALLED) {
            return false;
        }
        cast.focusComesIn = SpecialCast.NOT_CALLED;
        FocusCharge.theFocusHasCome(player);
        return true;
    }

    /** Could the Focus, if it were there now, still make the special that runs a strengthened one? */
    static boolean takesAPressNow(ServerPlayerPatch patch, SpecialCast cast, float time) {
        return cast.form != null && !cast.form.on && isInTime(patch, cast, time);
    }

    private static boolean isInTime(ServerPlayerPatch patch, SpecialCast cast, float time) {
        return cast.part != SpecialCast.Part.OVER && (cast.form.comesBesideABlackFlash() || !leavesItToTheBlackFlash(patch.getOriginal(), cast))
            && cast.form.isInTime(patch.getOriginal(), cast, isBeforeTheLastBlow(cast, time));
    }

    /** Does he wait on in the stance of Counter Barrage, or braced ({@link StrengthenedForm#waitsOn})? */
    static boolean waitsOn(SpecialCast cast, float time) {
        return cast.form != null && cast.form.waitsOn(time);
    }

    /** See {@link StrengthenedForm#standsFirm}. */
    static boolean standsFirm(SpecialCast cast) {
        return cast.form != null && cast.form.standsFirm();
    }

    /** Something shot at him is about to hit. @return true when it goes past him */
    static boolean letsAShotPast(ServerPlayerPatch patch, SpecialCast cast, DamageSource shot) {
        return cast.form != null && cast.form.lets(patch, cast, shot);
    }

    /**
     * What the ring at his crosshair says of the special he is in: open while a press would still make it a strengthened one and the Focus holds the
     * price, taken when such a press has come, until the time for it is over. {@link Chasing} tells his own game.
     */
    static FocusCue cue(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        SpecialCast cast = SpecialMoves.castOf(player);
        if (cast.form == null || cast.form.on && !cast.form.pressedLate || SpecialMoves.moveRunning(player).isEmpty()
                || !isInTime(patch, cast, SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast)))) {
            return FocusCue.NONE;
        }
        return FocusCue.of(true, cast.form.on || cast.focusComesIn != SpecialCast.NOT_CALLED, SpecialCharge.couldStillCarryEnergy(player, cast));
    }

    /** The same for the answer out of a stance, too. */
    private static boolean isBeforeItsBlow(SpecialCast cast, float time) {
        return isBeforeTheLastBlow(cast, time) || cast.part == SpecialCast.Part.ANSWER && !cast.lastBlowDone && isBeforeTheEndOf(cast, time);
    }

    private static boolean isBeforeTheLastBlow(SpecialCast cast, float time) {
        return cast.part == SpecialCast.Part.MOVE && !cast.lastBlowDone && isBeforeTheEndOf(cast, time);
    }

    /** Has the clip that plays not come to its last blow yet? */
    private static boolean isBeforeTheEndOf(SpecialCast cast, float time) {
        return SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip && time < clip.phases[clip.phases.length - 1].contact;
    }

    private static void panelRows(ServerPlayer player, TestPanel.Builder panel) {
        SpecialCast cast = SpecialMoves.castOf(player);
        if (cast.move == null) {
            return;
        }
        StrengthenedForm form = cast.form;
        panel.section("Special with Focus").row("The last one", form == null ? cast.move.words() + ": the late second impact"
            : !form.on ? cast.move.words() + ": ordinary" : form.stepsBack ? cast.move.words() + ": would do nothing here, so the late second impact"
            : cast.move.words() + (cast.focusSpent ? ": its new part came" : ": nothing paid yet"));
    }
}
