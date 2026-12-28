package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusCue;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.special.PressDecision.Comes;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.testui.Testers;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Specials with Focus, from Mastery on: the door to the forms of all styles. {@link SpecialMoves}, {@link SpecialBlows} and {@link SpecialAims} call here
 * at the few moments a form may change something, and know no form by name. A move without a form ({@link SpecialCast#form} is null) keeps the late second
 * impact of {@code technique/DivergentFist}. Whether there is enough Focus is asked in {@link SpecialCharge}. Server only.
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
        LatePress.begins(player, cast);
        cast.everyLatePressCostsMore = WhenFocusCounts.isOffForTest(player);
        cast.form = cast.move == null ? null : ofTheZone(patch, cast).or(() -> isOffForTest(player) ? Optional.empty() : withFocus(player, cast)).orElse(null);
        if (cast.form != null) {
            cast.form.on = cast.withEnergy;
            cast.form.takesOver(patch, cast);
        }
    }

    /** The ordinary special is another one in the Zone. With Focus, and also when that is only on its way, it is the strengthened one of everywhere. */
    private static Optional<StrengthenedForm> ofTheZone(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.askedInTime ? Optional.empty() : ZoneForm.of(patch, cast);
    }

    private static Optional<StrengthenedForm> withFocus(ServerPlayer player, SpecialCast cast) {
        return BaseForms.of(cast.move).or(() -> BrawlerForms.of(player, cast.move)).or(() -> PowerhouseForms.of(cast)).or(() -> TricksterForms.of(player, cast.move));
    }

    /** For {@code testui/TestSwitch}: the specials of this tester get no new part with Focus. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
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

    /** The gauge is full, and this move delivers the Black Flash: only its energy is asked for now. */
    private static boolean wouldBeABlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.move != null && cast.move != SpecialMove.CHASE_OFF && FlashGauge.isLockedBeforeThisBlow(player) && !Zone.isFull(player)
            && SorceryPlayers.fightingStyleInUse(player).filter(style -> FlashMove.canDeliver(cast.move, style)).isPresent();
    }

    /**
     * A press counts for a Black Flash until its blow lands. The Focus needs a moment to come ({@code strengthened.focusWindUpSeconds}), and in a quick
     * move the blow can be sooner: then it comes at once, and the flash is seen without the Focus before it.
     *
     * @param comesIn ticks until it is there
     * @return the ticks it really takes
     */
    private static int notAfterTheBlackFlash(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        if (comesIn <= 0 || cast.flash != null || cast.lastBlowDone || !wouldBeABlackFlash(patch.getOriginal(), cast)
                || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return comesIn;
        }
        return BlackFlash.blowThatDelivers(patch.getOriginal(), clip).filter(blow -> time < blow.contact && isSoonerThan(patch, clip, time, blow, comesIn)).isPresent() ? 0 : comesIn;
    }

    /**
     * Only a strengthened special is a Black Flash (the author: "not just an ordinary move"), but for the answer out of a stance that waits for a blow: there
     * he has spent his strength already, and it comes by itself, and for the moves of the Zone ({@link ZoneForm}). Everywhere else Focus counts here for as long as it still counts for the
     * blow itself; pressed after that blow it brings what follows, and a blow that follows is no Black Flash, but for the second Liver Blow
     * ({@link #makesTheSecondHookABlackFlash}). The long rush is there only because of its energy.
     */
    static boolean hasEnergyForABlackFlash(ServerPlayer player, SpecialCast cast) {
        return BlackFlash.comesWithoutFocusForTest(player) || cast.answersACaughtBlow || cast.form != null && cast.form.isABlackFlashWithoutFocus() || cast.move != null && cast.move.waitsForABlow() || cast.withEnergy && (cast.part == SpecialCast.Part.RUSH || !cast.energyCameAfterTheBlow);
    }

    /**
     * He has called the Focus only after the first Liver Blow, and paid for the second: with a full gauge that one is the Black Flash (the author, Dec 27, of
     * this follow-up alone). He has seen the first one land by then, so unlike every other Black Flash this one takes its Focus.
     */
    static boolean makesTheSecondHookABlackFlash(ServerPlayer player, SpecialCast cast) {
        return cast.move == SpecialMove.LIVER_BLOW && !BlackFlash.isSecondHookOffForTest(player) && wouldBeABlackFlash(player, cast);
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
        if (LatePress.isNew(player, cast) && cast.focusComesIn == SpecialCast.NOT_CALLED) {
            PressDecision.Answer meant = PressNotes.meant(patch, cast, time);
            Comes came = Comes.IT_WAITS_FOR_THE_NEXT;
            int comesIn = notTooLate(patch, cast, time, notAfterTheBlackFlash(patch, cast, time, FocusCharge.ticksUntilTheFocusComes(player)));
            boolean turns = takesAPressNow(patch, cast, time, comesIn);
            boolean joins = joinsTheBlow(player, cast, time, comesIn);
            if (WhenFocusCounts.isTooLate(player, cast, time, LatePress.at(player))) {
                WhenFocusCounts.refuses(player, cast);
                came = Comes.ORDINARY;
            } else if (LatePress.isForTheNextLeapToo(player, cast)) {
                // This one has its energy already.
                cast.goesOnToo = true;
            } else if (turns || joins) {
                // Too little for the new part, and enough for the blow alone: that one has it then, and he is told (focusIsThere).
                float needed = joins ? SpecialCharge.needed(player, cast) : cast.form.needs(player, cast);
                if (SpecialCharge.couldStillCarryEnergy(player, cast, needed)) {
                    cast.focusComesIn = comesIn;
                    came = whatComes(player, cast, time, turns);
                    FightLog.note(player, "Focus was pressed in the middle of the special.");
                } else {
                    came = Comes.ORDINARY;
                    if (LatePress.isRefused(player, cast)) {
                        cast.saidTooLittle |= SpecialCharge.tellsOfTooLittle(player, needed, cast.focusGained);
                    }
                }
            }
            PressNotes.compares(player, cast, meant, came);
        }
        cast.focusComesIn = notAfterTheBlackFlash(patch, cast, time, cast.focusComesIn);
        // A key that was down when he began may be let go meanwhile.
        if (hasTheFocusCome(player, cast) && (cast.askedInTime || FocusCharge.asksEnergy(player))) {
            focusIsThere(patch, cast, time, takesAPressNow(patch, cast, time, 0));
        }
        if (cast.form != null) {
            cast.form.tick(patch, cast, time);
        }
    }

    /** For {@link PressNotes}: what a press that has just been taken will come to. */
    private static Comes whatComes(ServerPlayer player, SpecialCast cast, float time, boolean turns) {
        boolean isAfterItsBlow = !isBeforeItsBlow(cast, time);
        boolean isPaid = turns && SpecialCharge.couldStillCarryEnergy(player, cast, cast.form.needs(player, cast));
        boolean isAFlash = cast.move == SpecialMove.CHASE_OFF ? isPaid && FlashGauge.isLockedBeforeThisBlow(player)
            : isAfterItsBlow ? makesTheSecondHookABlackFlash(player, cast) : wouldBeABlackFlash(player, cast);
        return isAFlash ? Comes.BLACK_FLASH : !isPaid ? Comes.A_LATE_IMPACT : isAfterItsBlow ? Comes.THE_FOLLOW_UP_ALONE : Comes.STRENGTHENED;
    }

    /** For {@link PressNotes}: could a press in this moment still bring the new part, however long the Focus needs? */
    static boolean wouldTurn(ServerPlayerPatch patch, SpecialCast cast, float time) {
        return takesAPressNow(patch, cast, time, 0);
    }

    /** See {@link StrengthenedForm#isOver}. */
    static void isOver(ServerPlayer player, SpecialCast cast) {
        if (cast.form != null) {
            cast.form.isOver(player, cast);
        }
        TornApart.finishes(player, cast);
    }

    /** Its new part, when that can still come and the Focus is enough for it. Else the late second impact, until its blow. */
    private static void focusIsThere(ServerPlayerPatch patch, SpecialCast cast, float time, boolean turns) {
        ServerPlayer player = patch.getOriginal();
        if (turns && SpecialCharge.couldStillCarryEnergy(player, cast, cast.form.needs(player, cast))) {
            cast.form.on = true;
            cast.form.pressedLate = true;
            cast.withEnergy = true;
            cast.goesOnToo = !cast.askedInTime && LatePress.isForTheNextLeapToo(player, cast);
            cast.energyCameAfterTheBlow = cast.hits > 0 && !isBeforeTheLastBlow(cast, time);
            FightLog.note(player, "The Focus is there, and it still counts.");
            if (!leavesItToTheBlackFlash(player, cast)) {
                cast.form.isPressedLate(patch, cast);
            }
        } else if ((cast.askedInTime ? isBeforeItsBlow(cast, time) : LatePress.mayJoinTheBlow(player, cast, time)) && SpecialCharge.couldStillCarryEnergy(player, cast, SpecialCharge.needed(player, cast))) {
            cast.withEnergy = true;
            cast.goesOnToo = !cast.askedInTime && LatePress.isForTheNextLeapToo(player, cast);
            FightLog.note(player, "The Focus is there: the special has energy, and no new part.");
            if (cast.form != null) {
                cast.form.on = true;
                cast.form.stepsBack = true;
                cast.saidTooLittle |= SpecialCharge.tellsOfTooLittle(player, cast.form.needs(player, cast), cast.focusGained);
            }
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

    /**
     * The same for a blow that is no Black Flash. It is the moment of the press that counts: until its blow for the special, and for as long after it as what
     * follows can be called ({@link WhenFocusCounts#lateSeconds}). Where the Focus would come only when that is over, it comes at once. In a leap that another one
     * follows such a press is for the next one.
     */
    private static int notTooLate(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        ServerPlayer player = patch.getOriginal();
        if (comesIn <= 0 || LatePress.opensTheNextLeap(player, cast)) {
            return comesIn;
        }
        boolean comesTooLate = LatePress.mayJoinTheBlow(player, cast, time)
            ? SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip && isSoonerThan(patch, clip, time, clip.phases[clip.phases.length - 1], comesIn)
            : !takesAPressNow(patch, cast, time, comesIn) && takesAPressNow(patch, cast, time, 0);
        return comesTooLate ? 0 : comesIn;
    }

    /** Will the Focus be there for its blow? Not too late ({@link #notTooLate}) it always is, but in a leap that another one follows: its first kick is asked. */
    private static boolean joinsTheBlow(ServerPlayer player, SpecialCast cast, float time, int comesIn) {
        return LatePress.mayJoinTheBlow(player, cast, LatePress.opensTheNextLeap(player, cast) ? time + comesIn * TICK : time);
    }

    /** Does this blow come before the Focus that needs so many ticks? One tick to spare: what comes in a tick is there for the blows of the next. */
    private static boolean isSoonerThan(ServerPlayerPatch patch, SpecialAnimation clip, float time, Phase blow, int comesIn) {
        return clip.secondsUntil(patch, SpecialMoves.shorterWindUp(patch, clip), time, blow.preDelay) <= (comesIn + 1) * TICK;
    }

    /** Could the Focus still make the special that runs a strengthened one? @param comesIn ticks until it is there */
    private static boolean takesAPressNow(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        return cast.form != null && !cast.form.on && isInTime(patch, cast, time, comesIn);
    }

    private static boolean isInTime(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        cast.form.comesIn = comesIn;
        boolean before = isBeforeTheLastBlow(cast, cast.form.waitsAfterTheBlow() ? time : time + comesIn * TICK);
        return cast.part != SpecialCast.Part.OVER && (cast.form.comesBesideABlackFlash() || !leavesItToTheBlackFlash(patch.getOriginal(), cast))
            && cast.form.isInTime(patch.getOriginal(), cast, before);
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
        int comesIn = notTooLate(patch, cast, time, notAfterTheBlackFlash(patch, cast, time, isComing ? cast.focusComesIn : SorceryConfig.STRENGTHENED.focusComesTicks()));
        boolean turns = takesAPressNow(patch, cast, time, comesIn);
        boolean joins = joinsTheBlow(player, cast, time, comesIn);
        if (!isComing && (LatePress.isOffForTest(player) || WhenFocusCounts.isTooLate(player, cast, time, StrengthenedForm.now(player))) || !turns && !joins) {
            return FocusCue.NONE;
        }
        return FocusCue.of(true, isComing, SpecialCharge.couldStillCarryEnergy(player, cast, turns ? cast.form.needs(player, cast) : SpecialCharge.needed(player, cast)));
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
