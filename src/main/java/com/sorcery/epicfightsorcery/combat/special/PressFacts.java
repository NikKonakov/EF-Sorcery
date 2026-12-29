package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Answer;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Facts;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Flash;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Moment;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Move;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Press;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.Stock;
import com.sorcery.epicfightsorcery.combat.special.PressDecision.When;
import com.sorcery.epicfightsorcery.combat.special.StrengthenedRules.Kind;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Brings {@link PressDecision} the facts of the special that runs, and asks it. The press that is there now, the Focus on its way and the ring at the crosshair
 * ("what would a press give now?") all ask here, so they cannot disagree. For the screen {@link #beforeItBegins} asks the same of a special that has not begun.
 */
public final class PressFacts {
    private PressFacts() {}

    private static final float TICKS = 20.0F;
    /** What a clock may be off by. */
    private static final float HAIR = 0.001F;

    /**
     * On both sides. What does this special give with the energy key as it is, if he begins it now? Of the Focus it knows only how much there is: whether somebody
     * is there, and what the Zone makes of the move, is asked elsewhere ({@link ZoneForm#shownNow}).
     *
     * @param keyOn  the energy key is on, or he has tapped it
     * @param isFull the next Black Flash is ready, and still will be when the blow lands
     */
    public static Answer beforeItBegins(SorceryView view, SpecialMove move, boolean keyOn, boolean isFull) {
        StyleStep step = view.styleStep();
        Press press = keyOn ? new Press(When.BEFORE_IT_BEGAN, 0, 0, false) : Press.NONE;
        Moment moment = new Moment(0, PressDecision.NEVER, PressDecision.NEVER, PressDecision.NEVER, 0, true, false, false);
        float price = SpecialCharge.priceBefore(step, move, false);
        float newPart = SpecialCharge.priceBefore(step, move, true);
        Stock stock = new Stock(step.isAtLeast(SorceryConfig.SPECIAL.energyFrom()), view.focus(), price, newPart, newPart, isFull ? PressDecision.NEVER : 0);
        return PressDecision.of(new Facts(Move.of(move, view.fightingStyle(), WhenFocusCounts.kindOf(move), Strengthened.changes(move)), press, moment, stock));
    }

    /** What does a press give that comes in this moment? @param comesIn ticks that the Focus needs from now on */
    static Answer ofAPressNow(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        return of(patch, cast, time, StrengthenedForm.now(patch.getOriginal()), comesIn);
    }

    /** What does the press give whose Focus is on its way to this special? @param comesIn ticks until it is there, 0 once it has come */
    static Answer ofTheOneOnItsWay(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn) {
        return of(patch, cast, time, cast.askedInTime ? cast.beganAt : cast.pressedAt, comesIn);
    }

    /** @param pressedAt game time of the press; one from before the special counts as one in its first tick */
    static Answer of(ServerPlayerPatch patch, SpecialCast cast, float time, long pressedAt, int comesIn) {
        ServerPlayer player = patch.getOriginal();
        Kind kind = WhenFocusCounts.kindOf(cast.move);
        boolean opensTheNextLeap = LatePress.opensTheNextLeap(player, cast) && !cast.askedInTime;
        Moment moment = moment(patch, cast, time, comesIn, opensTheNextLeap);
        Flash flash = SorceryPlayers.fightingStyleInUse(player).map(style -> Move.of(cast.move, style, kind, false).flash()).orElse(Flash.NONE);
        Press press = new Press(When.WHILE_IT_RUNS, (int) (pressedAt - cast.beganAt), comesIn, Strengthened.needsNoMoreEnergy(player, cast));
        return PressDecision.of(new Facts(new Move(kind, cast.form != null, flash, opensTheNextLeap), press, moment, stock(player, cast)));
    }

    private static Moment moment(ServerPlayerPatch patch, SpecialCast cast, float time, int comesIn, boolean opensTheNextLeap) {
        ServerPlayer player = patch.getOriginal();
        boolean mayTurn = Strengthened.takesAPressNow(patch, cast, time, 0);
        // Where the Focus would come only when that is over, this is the last tick for it.
        int turnsFor = !mayTurn ? 0 : comesIn == 0 || Strengthened.takesAPressNow(patch, cast, time, comesIn) ? PressDecision.NEVER : comesIn;
        int untilItsBlow = Strengthened.isBeforeItsBlow(cast, time) ? untilItsBlow(patch, cast, time, opensTheNextLeap) : 0;
        if (untilItsBlow <= 0 && mayTurn && cast.move.waitsForABlow()) {
            // He waits on, though the clip that plays does not say so.
            untilItsBlow = PressDecision.NEVER;
        }
        boolean hasLanded = untilItsBlow <= 0;
        return new Moment(WhenFocusCounts.ticksOfTheStart(cast), hasLanded ? -sinceItsBlow(player, cast) : untilItsBlow, hasLanded ? 0 : turnsFor, turnsFor,
            WhenFocusCounts.lateTicks(cast), true, hasLanded && mayTurn, cast.form instanceof ZoneForm);
    }

    /** Ticks until the blow that the press has to be sooner than; 0 when it is over. */
    private static int untilItsBlow(ServerPlayerPatch patch, SpecialCast cast, float time, boolean opensTheNextLeap) {
        ServerPlayer player = patch.getOriginal();
        if (!(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return PressDecision.NEVER;
        }
        if (opensTheNextLeap) {
            // It takes the energy for itself too, as long as none of its blows has come; from then on the press is for the next one alone.
            Phase first = clip.phases[0];
            boolean isForTheNextAlone = cast.hits > 0 || time >= first.contact;
            // In real time: he blends into the leap first, and the clip stands at its beginning meanwhile.
            return isForTheNextAlone ? 0 : Math.max(1, Math.round(secondsUntil(patch, clip, time, first) * TICKS));
        }
        Optional<Phase> flash = Strengthened.wouldBeABlackFlash(player, cast) ? BlackFlash.blowThatDelivers(player, clip).filter(blow -> time < blow.contact) : Optional.empty();
        Phase blow = flash.orElse(clip.phases[clip.phases.length - 1]);
        // One tick to spare: what comes in a tick is there for the blows of the next.
        return Math.max(1, ticks(secondsUntil(patch, clip, time, blow)) - 1);
    }

    private static float secondsUntil(ServerPlayerPatch patch, SpecialAnimation clip, float time, Phase blow) {
        return clip.secondsUntil(patch, SpecialMoves.shorterWindUp(patch, clip), time, blow.preDelay);
    }

    private static int ticks(float seconds) {
        return Math.max(1, (int) Math.ceil(seconds * TICKS - HAIR));
    }

    private static int sinceItsBlow(ServerPlayer player, SpecialCast cast) {
        long landedAt = cast.form != null && cast.form.landedAt != StrengthenedRules.NEVER ? cast.form.landedAt : cast.landedAt;
        return landedAt == StrengthenedRules.NEVER ? 0 : (int) Math.max(0L, StrengthenedForm.now(player) - landedAt);
    }

    private static Stock stock(ServerPlayer player, SpecialCast cast) {
        SorceryData data = SorceryPlayers.get(player);
        float newPart = cast.form == null ? 0.0F : cast.form.needs(player, cast, false);
        float late = cast.form == null ? 0.0F : cast.form.needs(player, cast, true);
        // A lock that is over before the blow needs no word here: the energy is as well spent on the strengthened special that it is then.
        return new Stock(data.getStyleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom()), Math.max(0.0F, data.getFocus() - cast.focusGained), SpecialCharge.needed(player, cast),
            newPart, late, FlashGauge.isLockedBeforeThisBlow(player) ? PressDecision.NEVER : 0);
    }
}
