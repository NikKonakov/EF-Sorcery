package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Answer;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Comes;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Told;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.dev.testui.Testers;
import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.List;
import java.util.Optional;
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
 * impact of {@code combat/divergent/DivergentFist}. Whether there is enough Focus is asked in {@link SpecialCharge}. Server only.
 */
public final class Strengthened {
    private Strengthened() {}

    private static final float TICK = 0.05F;

    /** Testers whose specials with Focus are as before, with the late second impact. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** Called once from {@link SpecialMoves#init}. */
    static void init() {
        TestPanelSources.register(Strengthened::panelRows);
    }

    /** Another move in place of this one, from the first picture on: with Focus, and when it can do its work here. */
    static SpecialMove becomes(ServerPlayer player, SpecialMove move) {
        return move == SpecialMove.AIR_LARIAT && !isOffForTest(player, move) && FocusCharge.ticksUntilTheFocusComes(player) == 0
            && SpecialCharge.carriesEnergy(player, FocusCharge.asksEnergy(player), SpecialCharge.ofTheNewPart(player, SpecialMove.ELBOW_DROP, false)) && PowerhouseForms.jumpsOntoAHead(player)
            ? SpecialMove.ELBOW_DROP : move;
    }

    /**
     * Is this one with Focus another move from its first picture on, for what is there right now? Then it cannot turn on the way, and begins only when
     * the Focus is there ({@link WaitsForTheFocus}).
     */
    static boolean isAnotherFromTheStart(ServerPlayerPatch patch, SpecialMove move) {
        ServerPlayer player = patch.getOriginal();
        return move.isLeap() && Chasing.isThereOnlyWithFocus(player) || !isOffForTest(player, move) && switch (move) {
            case AIR_LARIAT -> PowerhouseForms.jumpsOntoAHead(player);
            // In the Zone these four are another move without Focus as well, so it has to be known from the start which of the two he wants.
            case FLYING_KICK, DROPKICK -> ZoneForm.changes(patch, move);
            case SLIDE -> ZoneForm.changes(patch, move) || VanishingForms.SprintsThrough.isSomebodyAhead(patch);
            case CHASE_START -> ZoneForm.changes(patch, move) || !ZoneForm.isTheRunOver(patch, move) && LongLeap.whom(patch).isPresent();
            case CHASE_STOMP -> StompPath.placeHeLooksAt(patch).isPresent();
            default -> false;
        };
    }

    /** For the book: does this special become something else with Focus? Every other one keeps the late second impact. Any side may ask. */
    public static boolean changes(SpecialMove asked) {
        return SpecialCard.of(asked).turnsWithFocus();
    }

    /** The special begins, and whether it has energy is known. */
    static void begins(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        LatePress.begins(player, cast);
        cast.form = cast.move == null ? null : ofTheZone(patch, cast).or(() -> isOffForTest(player, cast.move) ? Optional.empty() : withFocus(player, cast)).orElse(null);
        if (cast.form != null) {
            cast.form.on = cast.withEnergy;
            if (cast.withEnergy && isTooDear(player, cast)) {
                cast.form.stepsBack = true;
            } else {
                cast.form.takesOver(patch, cast);
            }
        }
    }

    /** The Focus has the one cell of a late second impact and not the cells of the new part: he is told so, and the special looks as it does without. */
    private static boolean isTooDear(ServerPlayer player, SpecialCast cast) {
        if (leavesItToTheBlackFlash(player, cast) || !SpecialCharge.tellsOfTooLittle(player, SpecialCharge.needed(player, cast), 0.0F)) {
            return false;
        }
        cast.saidTooLittle = true;
        return true;
    }

    /** The ordinary special is another one in the Zone. With Focus, and also when that is only on its way, it is the strengthened one of everywhere. */
    private static Optional<StrengthenedForm> ofTheZone(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.askedInTime ? Optional.empty() : ZoneForm.of(patch, cast);
    }

    private static Optional<StrengthenedForm> withFocus(ServerPlayer player, SpecialCast cast) {
        return BaseForms.of(cast.move).or(() -> BrawlerForms.of(cast.move)).or(() -> PowerhouseForms.of(cast)).or(() -> TricksterForms.of(player, cast.move));
    }

    /** For {@code dev/testui/TestSwitch}: the specials of this tester get no new part with Focus. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    /** That, or the form with Focus of this one special is taken away ({@link SpecialForms}). */
    private static boolean isOffForTest(ServerPlayer player, SpecialMove move) {
        return isOffForTest(player) || SpecialForms.isOff(player, move, SpecialCard.Form.WITH_FOCUS);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** Is the energy of this special in its new part? Then its blows carry none, and fill no Focus either. */
    static boolean carriesTheEnergy(ServerPlayer player, SpecialCast cast) {
        return cast.form != null && cast.form.carriesTheEnergy() && !leavesItToTheBlackFlash(player, cast);
    }

    /**
     * The gauge is full, and this is a move that delivers the Black Flash and has its energy ({@link #hasEnergyForABlackFlash}), or it has delivered it
     * already: the Black Flash comes, and the Focus stays for the next special. So nothing of the energy goes into this one, neither a new part nor a late impact. The Trickster's push-off is left out: the long rush
     * is there only because its energy is there; what it would pay when it lands it keeps too, once that blow was a Black Flash.
     */
    static boolean leavesItToTheBlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.flash != null || !isOffForTest(player) && hasEnergyForABlackFlash(player, cast) && wouldBeABlackFlash(player, cast);
    }

    /** It has its Focus, whether that came before it or in the middle of it, and does not keep it for the next one. */
    static boolean hasTheFocusInIt(ServerPlayer player, SpecialCast cast) {
        return cast.withEnergy && !leavesItToTheBlackFlash(player, cast);
    }

    /** It has its energy, or its blow is a Black Flash without any: a press can bring it nothing more, but for what comes beside a Black Flash. */
    static boolean needsNoMoreEnergy(ServerPlayer player, SpecialCast cast) {
        return cast.withEnergy || !cast.askedInTime && leavesItToTheBlackFlash(player, cast) && !(cast.form != null && cast.form.comesBesideABlackFlash());
    }

    /** The gauge is full, and this move delivers the Black Flash: only its energy is asked for now. */
    static boolean wouldBeABlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.move != null && cast.move != SpecialMove.CHASE_OFF && !SpecialForms.isOff(player, cast.move, SpecialCard.Form.BLACK_FLASH) && FlashGauge.isLockedBeforeThisBlow(player) && !Zone.isFull(player)
            && SorceryPlayers.fightingStyleInUse(player).filter(style -> FlashMove.canDeliver(cast.move, style)).isPresent();
    }

    /**
     * Only a strengthened special is a Black Flash (the author: "not just an ordinary move"), but for the answer out of a stance that waits for a blow: there
     * he has spent his strength already, and it comes by itself, and for the Zone specials ({@link ZoneForm}). Everywhere else Focus counts here for as long as it still counts for the
     * blow itself; pressed after that blow it brings what follows, and a blow that follows is no Black Flash, but for the second Liver Blow
     * ({@link #makesTheSecondHookABlackFlash}). The long rush is there only because of its energy.
     */
    static boolean hasEnergyForABlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.answersACaughtBlow || cast.form != null && cast.form.isABlackFlashWithoutFocus() || cast.move != null && cast.move.waitsForABlow() || cast.withEnergy && (cast.part == SpecialCast.Part.RUSH || !cast.energyCameAfterTheBlow);
    }

    /**
     * He has called the Focus only after the first Liver Blow, and paid for the second: with a full gauge that one is the Black Flash (this
     * follow-up alone). He has seen the first one land by then, so unlike every other Black Flash this one takes its Focus.
     */
    static boolean makesTheSecondHookABlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.move == SpecialMove.LIVER_BLOW && wouldBeABlackFlash(player, cast);
    }

    /** The same just before a blow takes this one's health: is the new part of any use against him? If not, the form steps back here. */
    static boolean keepsTheEnergyBack(ServerPlayer player, SpecialCast cast, @Nullable LivingEntity target) {
        if (leavesItToTheBlackFlash(player, cast) || cast.flipsFar && FlashGauge.isLockedBeforeThisBlow(player)) {
            // Also the push-off before a long rush that will be one: its own impact would come a second later, right into it.
            return true;
        }
        ServerPlayerPatch patch = target != null && carriesTheEnergy(player, cast) && !cast.focusSpent ? EpicFightCapabilities.getServerPlayerPatch(player) : null;
        if (patch != null && cast.form.isUselessOn(patch, cast, target)) {
            cast.form.stepsBack = true;
        }
        return carriesTheEnergy(player, cast);
    }

    /** See {@link StrengthenedForm#goesThroughAGuard}. A Black Flash takes no Focus, so it gets nothing of this either. */
    static boolean goesThroughAGuard(ServerPlayer player, SpecialCast cast, SpecialHit hit) {
        return cast.form != null && cast.form.on && cast.form.goesThroughAGuard(hit) && !leavesItToTheBlackFlash(player, cast);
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

    /** See {@link StrengthenedForm#throwsSoFar}. */
    static float throwsSoFar(SpecialCast cast, LivingEntity target) {
        return cast.form != null && cast.form.carriesTheEnergy() ? cast.form.throwsSoFar(target) : 0.0F;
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
            SpecialCharge.tellsOfTooLittle(player, SpecialCharge.needed(player, cast), cast.focusGained);
        }
    }

    /** Every tick of the special, once it is known what its blows of this tick have come to: a late press, the Focus that comes, then the part that comes by itself. */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (LatePress.isNew(player, cast) && cast.focusComesIn == SpecialCast.NOT_CALLED && cast.move != null) {
            isPressed(patch, cast, time);
        }
        if (cast.focusComesIn > 0) {
            // The gauge may have filled meanwhile, and the blow that is a Black Flash now can be sooner than the Focus.
            Answer answer = PressFacts.ofTheOneOnItsWay(patch, cast, time, cast.focusComesIn);
            cast.focusComesIn = answer.comes().isEnergy() ? answer.theFocusComes() : cast.focusComesIn;
        }
        // A key that was down when he began may be let go meanwhile.
        if (hasTheFocusCome(player, cast) && (cast.askedInTime || FocusCharge.asksEnergy(player))) {
            focusIsThere(patch, cast, time);
        }
        if (cast.form != null) {
            cast.form.tick(patch, cast, time);
        }
        if (hasTheFocusInIt(player, cast) && !cast.focusGoesInHeard) {
            cast.focusGoesInHeard = true;
            ChargeEffects.focusGoesIn(player);
        }
    }

    /** The energy key has gone down in the middle of it. {@link PressDecision} says what that gives. */
    private static void isPressed(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        long at = LatePress.at(player);
        Answer answer = PressFacts.of(patch, cast, time, at, FocusCharge.ticksUntilTheFocusComes(player));
        if (answer.comes().isEnergy()) {
            // Too little for the new part, and enough for the blow alone: that one has it then, and he is told when it is there.
            cast.focusComesIn = answer.theFocusComes();
            cast.pressedAt = at;
            FightLog.note(player, "Focus was pressed in the middle of the special.");
        } else if (answer.told() == Told.TOO_LATE) {
            WhenFocusCounts.refuses(player, cast);
        } else if (answer.told() == Told.TOO_LITTLE_FOCUS) {
            if (LatePress.isRefused(player, cast)) {
                float needed = cast.form == null || isBeforeItsBlow(cast, time) ? SpecialCharge.needed(player, cast) : cast.form.needs(player, cast, true);
                cast.saidTooLittle |= SpecialCharge.tellsOfTooLittle(player, needed, cast.focusGained);
            }
        } else if (LatePress.isForTheNextLeapToo(player, cast)) {
            // This one has its energy already.
            cast.goesOnToo = true;
        }
    }

    /** See {@link StrengthenedForm#isOver}. */
    static void isOver(ServerPlayer player, SpecialCast cast) {
        if (cast.form != null) {
            cast.form.isOver(player, cast);
        }
        TornApart.finishes(player, cast);
    }

    /** Its new part, when that can still come and the Focus is enough for it. Else the late second impact, until its blow. */
    private static void focusIsThere(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        Answer answer = PressFacts.ofTheOneOnItsWay(patch, cast, time, 0);
        if (!answer.comes().isEnergy()) {
            return;
        }
        boolean turns = answer.comes() != Comes.A_LATE_IMPACT && takesAPressNow(patch, cast, time, 0);
        cast.withEnergy = true;
        SpecialMoves.focusPaysAfterAll(player, cast);
        cast.goesOnToo = !cast.askedInTime && LatePress.isForTheNextLeapToo(player, cast);
        if (turns) {
            cast.form.on = true;
            cast.form.pressedLate = true;
            cast.energyCameAfterTheBlow = cast.hits > 0 && !isBeforeTheLastBlow(cast, time);
            FightLog.note(player, "The Focus is there, and it still counts.");
            if (!leavesItToTheBlackFlash(player, cast)) {
                cast.form.isPressedLate(patch, cast);
            }
            return;
        }
        FightLog.note(player, "The Focus is there: the special has energy, and no new part.");
        if (cast.form != null) {
            cast.form.on = true;
            cast.form.stepsBack = true;
        }
        if (answer.told() == Told.TOO_LITTLE_FOCUS) {
            cast.saidTooLittle |= SpecialCharge.tellsOfTooLittle(player, cast.form.needs(player, cast, false), cast.focusGained);
        }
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

    /** Could the Focus still make the special that runs a strengthened one? @param comesIn ticks until it is there */
    static boolean takesAPressNow(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        return cast.form != null && !cast.form.on && isInTime(patch, cast, time, comesIn);
    }

    private static boolean isInTime(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        cast.form.comesIn = comesIn;
        boolean before = isBeforeTheLastBlow(cast, cast.form.waitsAfterTheBlow() ? time : time + comesIn * TICK);
        ServerPlayer player = patch.getOriginal();
        if (!before && cast.form.landedAt != StrengthenedRules.NEVER && !cast.form.endsByItself()
                && !StrengthenedRules.isInTime(cast.form.whenItComes(player), cast.form.landedAt, WhenFocusCounts.lateSeconds(cast))) {
            return false;
        }
        return cast.part != SpecialCast.Part.OVER && (cast.form.comesBesideABlackFlash() || !leavesItToTheBlackFlash(player, cast))
            && cast.form.isInTime(player, cast, before);
    }

    /** Does he wait on in the stance of Counter Barrage, or braced ({@link StrengthenedForm#waitsOn})? */
    static boolean waitsOn(SpecialCast cast, float time) {
        return cast.form != null && cast.form.waitsOn(time);
    }

    /** See {@link StrengthenedForm#coversTheFront}. */
    static boolean coversTheFront(SpecialCast cast) {
        return cast.form != null && cast.part == SpecialCast.Part.NEW && cast.form.coversTheFront();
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
        if (cast.move == null || SpecialMoves.moveRunning(player).isEmpty()) {
            return FocusCue.NONE;
        }
        float time = SpecialMoves.timeIn(patch, SpecialMoves.clipOf(cast));
        if (cast.withEnergy) {
            boolean stillCounts = cast.form != null ? cast.form.pressedLate && (isInTime(patch, cast, time, 0) || leavesItToTheBlackFlash(player, cast) && isBeforeItsBlow(cast, time)) : !cast.askedInTime && isBeforeItsBlow(cast, time);
            return stillCounts ? FocusCue.TAKEN : FocusCue.NONE;
        }
        boolean isComing = cast.focusComesIn != SpecialCast.NOT_CALLED;
        Answer answer = isComing ? PressFacts.ofTheOneOnItsWay(patch, cast, time, cast.focusComesIn)
            : PressFacts.ofAPressNow(patch, cast, time, SorceryConfig.STRENGTHENED.focusComesTicks());
        return FocusCue.of(answer.comes().isEnergy(), isComing, true);
    }

    /** Has the last blow of all not come yet? A stance that waits, and the answer out of one, have it still before them. */
    static boolean isBeforeItsBlow(SpecialCast cast, float time) {
        if (cast.move == SpecialMove.ANSWER_STANCE) {
            return cast.part == SpecialCast.Part.ANSWER || cast.part == SpecialCast.Part.MOVE && SorcerySpecials.ANSWER_STANCE.get().listensAt(time);
        }
        // The kick out of a slide and the second blow of the dropkick are blows of their own.
        boolean later = cast.part == SpecialCast.Part.ANSWER || cast.part == SpecialCast.Part.KICK || cast.part == SpecialCast.Part.RUN;
        return isBeforeTheLastBlow(cast, time) || later && !cast.lastBlowDone && isBeforeTheEndOf(cast, time);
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
