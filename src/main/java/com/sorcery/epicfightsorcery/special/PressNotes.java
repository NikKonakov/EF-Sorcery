package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.special.PressDecision.Answer;
import com.sorcery.epicfightsorcery.special.PressDecision.Comes;
import com.sorcery.epicfightsorcery.special.PressDecision.Facts;
import com.sorcery.epicfightsorcery.special.PressDecision.Moment;
import com.sorcery.epicfightsorcery.special.PressDecision.Move;
import com.sorcery.epicfightsorcery.special.PressDecision.Press;
import com.sorcery.epicfightsorcery.special.PressDecision.Stock;
import com.sorcery.epicfightsorcery.special.PressDecision.When;
import com.sorcery.epicfightsorcery.special.StrengthenedRules.Kind;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * {@link PressDecision} beside the code that still decides: for a press of the energy key while a special runs it is asked the same, and where it would have said
 * something else the fight log gets a line. Nothing in play depends on it. It goes away when the questions are asked of {@link PressDecision} itself.
 * Server only.
 */
public final class PressNotes {
    private PressNotes() {}

    private static final float TICKS = 20.0F;
    private static final Map<ServerPlayer, String> LAST = new WeakHashMap<>();

    /** For a GameTest: how the two last differed for this player; empty when they never did since {@link #forget}. */
    public static Optional<String> lastDifference(ServerPlayer player) {
        return Optional.ofNullable(LAST.get(player));
    }

    public static void forget(ServerPlayer player) {
        LAST.remove(player);
    }

    /** What it says to the press that is there now. Asked before the code that decides, which changes the cast. Null where it has no word: no style in his hands, or none so far that a special takes energy. */
    @Nullable
    static Answer meant(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (cast.move == null || !SorceryPlayers.get(player).getStyleStep().isAtLeast(SorceryConfig.SPECIAL.energyFrom()) || !(SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip)) {
            return null;
        }
        return SpecialPress.styleInHand(patch).map(style -> {
            Kind kind = WhenFocusCounts.kindOf(cast.move);
            Move move = Move.of(cast.move, style, kind, cast.form != null);
            Moment moment = momentOf(patch, cast, clip, time, kind);
            int sinceItBegan = (int) (LatePress.at(player) - cast.beganAt);
            boolean hasItsEnergy = cast.withEnergy || cast.focusComesIn != SpecialCast.NOT_CALLED;
            return PressDecision.of(new Facts(move, new Press(When.WHILE_IT_RUNS, sinceItBegan, FocusCharge.ticksUntilTheFocusComes(player), hasItsEnergy), moment, stockOf(player, cast, moment)));
        }).orElse(null);
    }

    private static Moment momentOf(ServerPlayerPatch patch, SpecialCast cast, SpecialAnimation clip, float time, Kind kind) {
        ServerPlayer player = patch.getOriginal();
        double windUp = SorceryConfig.SPECIAL.lengths(cast.move.phases()).windUp();
        int startEnds = (int) StrengthenedRules.ticksOfTheStart(windUp, SorceryConfig.STRENGTHENED.startShare.get());
        int lateTicks = (int) Math.round(WhenFocusCounts.lateSeconds(player, cast) * TICKS);
        boolean mayStillTurn = Strengthened.wouldTurn(patch, cast, time);
        boolean isOneOfTheZone = cast.form instanceof ZoneForm;
        if (kind == Kind.WAITS) {
            return new Moment(startEnds, Strengthened.isBeforeItsBlow(cast, time) || mayStillTurn ? PressDecision.NEVER : 0, mayStillTurn ? PressDecision.NEVER : 0, PressDecision.NEVER,
                lateTicks, true, false, isOneOfTheZone);
        }
        Phase blow = clip.phases[LatePress.opensTheNextLeap(player, cast) ? 0 : clip.phases.length - 1];
        boolean isBefore = Strengthened.isBeforeItsBlow(cast, time) && time < blow.contact;
        // At least one: it has not landed.
        int untilItsBlow = isBefore ? Math.max(1, Math.round(clip.secondsUntil(patch, SpecialMoves.shorterWindUp(patch, clip), time, blow.preDelay) * TICKS))
            : cast.landedAt == StrengthenedRules.NEVER ? 0 : (int) Math.min(0L, cast.landedAt - StrengthenedForm.now(player));
        return new Moment(startEnds, untilItsBlow, mayStillTurn ? PressDecision.NEVER : 0, PressDecision.NEVER, lateTicks, true, !isBefore && mayStillTurn, isOneOfTheZone);
    }

    private static Stock stockOf(ServerPlayer player, SpecialCast cast, Moment moment) {
        SorceryData data = SorceryPlayers.get(player);
        float price = SpecialCharge.needed(player, cast);
        float newPart = cast.form == null ? price : cast.form.needs(player, cast);
        // Only a leap has a price that grows, and the late one is what the form asks for once the blow has met somebody.
        boolean isFull = FlashGauge.staysLockedFor(player, moment.untilItsBlow() == PressDecision.NEVER ? 0 : Math.max(0, moment.untilItsBlow()));
        return new Stock(true, Math.max(0.0F, data.getFocus() - cast.focusGained), price, newPart, newPart,
            isFull ? PressDecision.NEVER : 0);
    }

    /** @param came what the code that decides has made of the press */
    static void compares(ServerPlayer player, SpecialCast cast, @Nullable Answer meant, Comes came) {
        if (meant == null || meant.comes() == came) {
            return;
        }
        String words = cast.move.words() + ": the press gives " + came + ", by the rules " + meant.comes() + (meant.told() == PressDecision.Told.NOTHING ? "" : ", " + meant.told()) + ".";
        LAST.put(player, words);
        FightLog.note(player, words);
    }
}
