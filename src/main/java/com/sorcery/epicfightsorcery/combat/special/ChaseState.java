package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import java.util.Optional;
import java.util.OptionalInt;
import javax.annotation.Nullable;

/**
 * One player's chase on the server: how many leaps it has had, whether the next one can be paid, and
 * which leap the key would give at this moment. {@link Chasing} tells it what happens in the game;
 * the choices are in {@link ChaseRules}.
 * <p>
 * A chase begins with an ordinary hit that lands, or that a shield stops and the kick from behind follows, with a blow the player dodged, or with the slow
 * leap from standing. It is over
 * after its last leap, after a leap that hit nobody, after a blow the player takes, or when no hit
 * has landed for a while. Ordinary hits in between do not count as leaps.
 * <p>
 * An ordinary hit that lands always opens a plain leap: when no leap of the running chase can follow it, it begins a new one. How soon the
 * same leap may come again is the business of its cooldown ({@link SpecialCooldown}). Until then a
 * chase that was over had to wait two seconds, and one without payment had one leap for all its hits.
 * <p>
 * <b>Every leap is paid for itself</b>. The plain leaps, one with the
 * config's defaults, need nothing. Each leap after them opens only while the energy key is on and the Focus
 * holds a leap's share, and is asked again when it begins. So one short press never gives three leaps for the
 * price of one.
 * <p>
 * <b>The enemy dies.</b> Then a paid leap goes on to the next one ({@link #nextEnemy}): the count begins anew with him, but all leaps together have a limit
 * of their own. For a moment that way stays open also when the clip of the kill is over. Without payment the kill opens what every hit opens.
 * <p>
 * The follow-ups of the other styles are kept here too ({@link #hitOpens}): nothing is counted or paid for them.
 * <p>
 * Plain Java without a Minecraft import. Time is the level's game time in ticks. Kept in
 * {@code SorceryAttachments.CHASE}: unsaved and gone after a death or a relog.
 */
public final class ChaseState {
    private int leaps;
    @Nullable private SpecialMove last;
    /** The next leap can be paid now: the key is on and the Focus holds a leap's share. {@link Chasing} says so every tick. */
    private boolean paid;
    /** How many leaps need no payment, as the config last said. */
    private int plainLeaps = 1;
    private boolean over;
    private long lastHitAt;
    private long lastLeapAt;
    /** What the key gives now; null = no leap may follow. */
    @Nullable private FollowUpChoice next;
    /** What a new chase, begun by the hit that has landed, would give: a plain leap. It counts when {@link #next} cannot be paid. Null after a leap. */
    @Nullable private FollowUpChoice anew;
    /** The same after a hit of a style that has no chase: {@link FollowUps} and nothing else decides. Null = nothing follows. */
    @Nullable private FollowUpChoice afterHit;

    /** To whom the leap goes on after a kill; empty when nobody was killed, or nobody else is near. */
    private OptionalInt nextEnemy = OptionalInt.empty();
    private long nextEnemyUntil;
    /** All leaps since the chase began, whoever they were for. */
    private int leapsAtAll;

    private OptionalInt struckLast = OptionalInt.empty();
    private OptionalInt struckBefore = OptionalInt.empty();

    // For Chasing only: whose blow has just been dodged, the clip in which the hit landed, and what the player's
    // client knows, also until when the special key is the counter after a parry or the Zone after a block, and the Zone rests (in any style; they belong to no chase).
    OptionalInt strikerId = OptionalInt.empty();
    @Nullable String openInClip;
    /** Game time of the last ordinary hit. */
    long struckAt = StrengthenedRules.NEVER;
    /** He has killed somebody in this tick: once it is known what else that blow opens, the next enemy is looked for. */
    boolean hasKilled;
    /** The cooldown of the leap forward, put aside while it goes on to the next enemy; it comes back when he does not leap. */
    @Nullable SpecialCooldown putAside;
    /** The clip of a special that has gone on with the series: in it the series is still running. */
    @Nullable String seriesClip;
    @Nullable FollowUpChoice sentNext;
    long sentCounterUntil;
    long sentZoneUntil;
    long sentZoneRestUntil;
    @Nullable String sentSeriesClip;
    FocusCue sentCue = FocusCue.NONE;

    /**
     * Can the next leap be paid at this moment? Told every tick and whenever somebody asks what the
     * special key gives, because the key goes on and off and the Focus changes while the way for a leap is open.
     *
     * @param canPay a leap that began now would carry energy ({@link SpecialCharge#aLeapCarriesEnergy})
     */
    void energy(boolean canPay, ChaseRules.Limits limits) {
        paid = canPay;
        plainLeaps = Math.min(limits.leapsUncharged(), limits.leaps());
    }

    /** An ordinary hit of the style landed. */
    void hitLanded(ChaseRules.Opening opening, boolean canPay, long now, ChaseRules.Limits limits) {
        afterHit = null;
        nextEnemy = OptionalInt.empty();
        hits(canPay, now, limits);
        Optional<ChaseRules.Opening> keys = Optional.of(opening).filter(hit -> limits.movementKeys());
        // The way is open for as many leaps as a chase has. Whether the next one is given is asked when the key asks: choice().
        next = leaps < limits.leaps() ? leap(ChaseRules.pick(opening, last), keys, Optional.ofNullable(last)) : null;
        anew = leap(ChaseRules.after(opening), keys, Optional.empty());
    }

    /** Something that opens the way without a leap before it. A chase that is over does not stand in its way: this is the first moment of a new one. */
    private void hits(boolean canPay, long now, ChaseRules.Limits limits) {
        settle(now, limits);
        energy(canPay, limits);
        if (over) {
            clear();
        }
        lastHitAt = now;
    }

    /**
     * A guard or a shield has stopped an ordinary hit of the ground combo. The way opens for the rows of
     * {@link ChaseRules.Opening#BLOCKED}, so with a key only. It is no hit that landed: a running chase is not kept alive by it.
     */
    void hitBlocked(boolean canPay, long now, ChaseRules.Limits limits) {
        long landedAt = lastHitAt;
        // The same blow may have landed on somebody else, and that opens more.
        if (next != null || anew != null || !limits.movementKeys()) {
            settle(now, limits);
            energy(canPay, limits);
            return;
        }
        hits(canPay, now, limits);
        lastHitAt = landedAt;
        next = leaps < limits.leaps() ? kickFromBehind(Optional.ofNullable(last)) : null;
        anew = kickFromBehind(Optional.empty());
    }

    private static FollowUpChoice kickFromBehind(Optional<SpecialMove> notThis) {
        return new FollowUpChoice(FightingStyle.FOLDING, Optional.empty(), Optional.of(ChaseRules.Opening.BLOCKED), notThis);
    }

    private static FollowUpChoice leap(SpecialMove fits, Optional<ChaseRules.Opening> keys, Optional<SpecialMove> notThis) {
        return new FollowUpChoice(FightingStyle.FOLDING, Optional.of(fits), keys, notThis);
    }

    /**
     * An ordinary hit has met this one. When it meets several, whoever the hit before had met stays the one it is about, or else the first
     * of them, who is the nearest.
     *
     * @param id   of the entity
     * @param clip the hit
     */
    void struck(int id, String clip) {
        boolean sameHit = isWayOpen() && clip.equals(openInClip);
        if (!sameHit) {
            struckBefore = struckLast;
            struckLast = OptionalInt.of(id);
        } else if (struckBefore.equals(OptionalInt.of(id))) {
            struckLast = struckBefore;
        }
    }

    /** The entity id of whom the last ordinary hit was about ({@link #struck}). He may be dead or far away by now. */
    OptionalInt struckLast() {
        return struckLast;
    }

    /** An ordinary hit of a style without a chase landed. The key gives what {@link FollowUps} says until the clip of the hit is over. */
    void hitOpens(FightingStyle style, ChaseRules.Opening hit) {
        next = null;
        anew = null;
        afterHit = FollowUps.any(style, hit)
            ? new FollowUpChoice(style, FollowUps.of(style, hit, ChaseRules.Held.NONE), Optional.of(hit), Optional.empty()) : null;
    }

    /** Has a hit of a style without a chase opened something that has not begun yet? Asked before {@link #followUpBegins}. */
    boolean followsAHit() {
        return afterHit != null;
    }

    /** Would this special, begun now, go on with the series? Asked before {@link #followUpBegins}. */
    boolean mayExtend(SpecialMove move) {
        return afterHit != null && afterHit.keys().filter(hit -> FollowUps.extendsTheSeries(move, hit)).isPresent();
    }

    /** A special that is no leap has begun: one hit opens one follow-up. */
    void followUpBegins() {
        afterHit = null;
        seriesClip = null;
    }

    /**
     * The enemy is dead, and this one may be the next.
     *
     * @param most leaps in one chase, whoever they are for. When he has had them nothing happens
     */
    void goesOnTo(int enemy, long until, int most) {
        if (leapsAtAll < most) {
            nextEnemy = OptionalInt.of(enemy);
            nextEnemyUntil = until;
        }
    }

    /** The entity id of whom the leap goes on to; empty when none does. Asked before {@link #leapBegins}, which forgets it. */
    OptionalInt nextEnemy() {
        return nextEnemy;
    }

    /** Another one in his place: the one before has died or gone, or nobody is left. The time is not longer for it. */
    void nextEnemyIs(OptionalInt enemy) {
        nextEnemy = enemy;
    }

    boolean isTooLateForTheNext(long now) {
        return now > nextEnemyUntil;
    }

    /** What follows has been decided without the special key, and the key gives no other leap any more. */
    void nothingElseFollows() {
        next = null;
        anew = null;
    }

    /** Has he had the leaps of this chase that need no Focus? A chase that is over counts for nothing. */
    boolean isPastThePlainOnes(long now, ChaseRules.Limits limits) {
        settle(now, limits);
        return !over && !ChaseRules.goesOn(leaps, false, limits);
    }

    /** Was it a hit in the middle of the series that has opened the way, landed or stopped by a guard? Asked before {@link #leapBegins}. */
    boolean isInTheSeries() {
        FollowUpChoice open = anew != null ? anew : next;
        return open != null && open.keys().filter(hit -> hit == ChaseRules.Opening.COMBO || hit == ChaseRules.Opening.BLOCKED).isPresent();
    }

    /**
     * A leap begins. Returns its number in the chase, or 0 for the special out of standing or a run when it belongs to
     * none: the last chase ended a moment ago, or this leap would have to be paid and is not.
     *
     * @param canPay this leap carries energy ({@link SpecialCharge#aLeapCarriesEnergy} when it began)
     *               and takes its share when it lands
     */
    int leapBegins(SpecialMove leap, boolean canPay, long now, ChaseRules.Limits limits) {
        return leapBegins(leap, 1, canPay, now, limits);
    }

    /** @param together this leap and what follows it by itself ({@link ChaseRules#leapsIn}) */
    int leapBegins(SpecialMove leap, int together, boolean canPay, long now, ChaseRules.Limits limits) {
        boolean goesOnToTheNext = nextEnemy.isPresent() && canPay;
        int leapsBefore = leapsAtAll;
        settle(now, limits);
        if (goesOnToTheNext) {
            // With him the count begins anew, or he would fall over at once. That of all leaps goes on.
            clear();
            leapsAtAll = leapsBefore;
        }
        energy(canPay, limits);
        boolean afterAHit = anew != null;
        next = null;
        anew = null;
        nextEnemy = OptionalInt.empty();
        if (!over && afterAHit && !ChaseRules.goesOn(leaps + together - 1, canPay, limits)) {
            // The hit before it begins a new chase, and this is its first leap. Also when only the first half of what he has begun had room in the old one.
            clear();
        } else if (!over && !ChaseRules.goesOn(leaps, canPay, limits)) {
            // The special out of standing or a run, pressed in a chase that has had its plain leaps: it is no way round the price.
            end();
        }
        if (over) {
            return 0;
        }
        leaps++;
        leapsAtAll++;
        last = leap;
        lastLeapAt = now;
        return leaps;
    }

    /**
     * The leap has hit somebody. Asked for each target of it; the second one changes nothing.
     *
     * @param stands he keeps his feet: another leap can reach him. Thrown away he is out of reach, and no leap follows
     */
    void leapLanded(boolean stands, boolean canPay, long now, ChaseRules.Limits limits) {
        energy(canPay, limits);
        anew = null;
        if (over || last == null) {
            return;
        }
        lastHitAt = now;
        if (leaps >= limits.leaps()) {
            end();
        } else if (stands) {
            next = leap(ChaseRules.after(last), Optional.empty(), Optional.of(last));
        }
    }

    /** A blow went past the player: the way at that enemy is open, forward only. */
    void enemyMissed(boolean canPay, long now, ChaseRules.Limits limits) {
        hits(canPay, now, limits);
        next = leaps < limits.leaps() ? leap(SpecialMove.CHASE_FORWARD, Optional.empty(), Optional.ofNullable(last)) : null;
        anew = leap(SpecialMove.CHASE_FORWARD, Optional.empty(), Optional.empty());
    }

    /** A leap hit nobody, a blow reached the player, or the last leap is done. */
    void end() {
        next = null;
        anew = null;
        afterHit = null;
        nextEnemy = OptionalInt.empty();
        if (leaps > 0) {
            // Only a hit begins a new one, or a leap without a hit when this one is forgotten: see settle.
            over = true;
        } else {
            clear();
        }
    }

    /**
     * The clip in which the hit landed is over: too late for a leap. The chase goes on, unless its next leap
     * had to be paid and could not be: then it is over, as it was after the one leap of an empty Focus.
     */
    void tooLate() {
        next = null;
        anew = null;
        afterHit = null;
        if (nextEnemy.isEmpty() && leaps > 0 && leaps >= plainLeaps && !paid) {
            end();
        }
    }

    /** Time passes: an old chase is forgotten. */
    void settle(long now, ChaseRules.Limits limits) {
        if (isForgotten(now, limits)) {
            clear();
        }
    }

    /** Has nothing happened for so long that the next hit begins a new chase? Changes nothing. */
    boolean isForgotten(long now, ChaseRules.Limits limits) {
        return now - (over ? lastLeapAt : Math.max(lastHitAt, lastLeapAt)) > limits.pauseTicks();
    }

    private void clear() {
        leaps = 0;
        leapsAtAll = 0;
        last = null;
        over = false;
        next = null;
        anew = null;
        nextEnemy = OptionalInt.empty();
    }

    /** What the key gives now without a movement key, or null when no leap may follow. */
    @Nullable
    public SpecialMove next() {
        FollowUpChoice given = choice();
        return given == null ? null : given.fits().orElse(null);
    }

    /**
     * What the key gives now, for whichever movement key is held; null when no leap may follow: the way is
     * not open, or the next leap has to be paid and cannot be at this moment. After an ordinary hit it is then the first leap of a new chase.
     */
    @Nullable
    FollowUpChoice choice() {
        if (afterHit != null) {
            return afterHit;
        }
        if (nextEnemy.isPresent() && paid) {
            return ontoTheNext();
        }
        return next != null && (leaps < plainLeaps || paid) ? next : plainLeaps > 0 ? anew : null;
    }

    private static FollowUpChoice ontoTheNext() {
        return leap(SpecialMove.CHASE_FORWARD, Optional.empty(), Optional.empty());
    }

    /** Is the way open for a leap, paid for or not, or for the follow-up of another style? {@link Chasing} closes it in time also while the leap cannot be paid. */
    boolean isWayOpen() {
        return next != null || anew != null || afterHit != null || nextEnemy.isPresent();
    }

    /** Leaps so far, the one that is running included. */
    public int leaps() {
        return leaps;
    }

    /** The next leap can be paid at this moment. For the fight log, the test panel and what the player is shown of the energy key. */
    public boolean canPayNext() {
        return paid;
    }

    /**
     * Does a leap wait for the energy key alone? The way is open for the next leap of this chase, the chase has had its plain
     * leaps, and no plain leap of a new chase is open beside it: without the key the special key gives no leap now, with it the
     * next one. After an ordinary hit a plain leap of a new chase is open too, unless the config gives no plain leaps at all. The leap to the next enemy
     * always waits for it.
     */
    boolean waitsForEnergy() {
        return afterHit == null && nextEnemy.isPresent() || afterHit == null && next != null && leaps >= plainLeaps && (anew == null || plainLeaps == 0);
    }

    /** The leap that waits for the energy key alone ({@link #waitsForEnergy}), or empty when none does. */
    Optional<SpecialMove> leapWaitingForEnergy() {
        return !waitsForEnergy() ? Optional.empty() : nextEnemy.isPresent() ? ontoTheNext().fits() : next.fits();
    }

    public boolean isOver() {
        return over;
    }
}
