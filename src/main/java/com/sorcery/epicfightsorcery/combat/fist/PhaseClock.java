package com.sorcery.epicfightsorcery.combat.fist;

/**
 * The phases of a heavy blow: a special move or the hit out of a sprint. The author's rule: a
 * wind-up the enemy can see, the attack itself, and the endlag, in which whoever struck stands open. How long
 * each one lasts is a config value; the clip is drawn once and played slower or faster to fit.
 * <pre>
 * clip:   0 ---- loads ---- strikes ---- closes ---- stands ================ next ------- end
 *         |      wind-up      |  attack  |  comes down | struck pose | way back | as drawn
 * after a hit:                           |-- endlag --|--- pause ---|
 * after a miss or a block:               |------------- endlag --------------|
 * </pre>
 * A blow with an impact ({@link #withImpact}) that has hit nearly stops at {@code closes}, the limb in the enemy, and
 * goes on from there when the impact is over. After every other one the endlag of a hit is at least as long as its picture is held
 * ({@link #freeAfterThePicture}).
 * <ul>
 *   <li><b>Wind-up.</b> Only the part up to {@code loads} is stretched. The release after it (the jump, the
 *       lunge) keeps the speed it was drawn with, or the fighter would hang in the air and the blow would look
 *       weak. A wind-up shorter than drawn speeds up all of it.</li>
 *   <li><b>Endlag</b> is the punishment: he can do nothing. After a miss or a block it holds him in the struck
 *       pose and on the whole way back.</li>
 *   <li><b>Pause</b> is the opposite, the reward: after a hit he stays in the struck pose a moment longer than
 *       he has to, free to go on with whatever he chooses.</li>
 * </ul>
 * This class says how fast the clip runs, how long he stands and when he is free. The standing itself is the
 * one of every other blow ({@link BlowPause}); {@link PhasedClip} joins the two. Nothing is stored for a
 * player: the clip's own time says where he is, so his own client, the server and everybody who watches work it
 * out alone. Plain Java without a Minecraft import, so {@code PhaseClockTest} proves it without the game.
 *
 * @param drawn   the moments of the clip
 * @param wanted  how long the phases should last
 * @param outcome what the blow has come to so far
 * @param pause   seconds he stays in the pose after a hit although he is free
 * @param impact  seconds the clip nearly stops at the end of the attack after a hit; 0 for most blows
 * @param heardAt the moment of the clip at which this side heard of that hit; 0 when it does not matter ({@link #withImpact(float, float)})
 */
public record PhaseClock(Moments drawn, Lengths wanted, BlowOutcome outcome, float pause, float impact, float heardAt) {

    public PhaseClock(Moments drawn, Lengths wanted, BlowOutcome outcome, float pause) {
        this(drawn, wanted, outcome, pause, 0.0F, 0.0F);
    }

    /**
     * How a fighter gets into a clip. Epic Fight blends his body into its first picture. That takes whole ticks, and
     * what is left of the last one is taken off the clip, so with a blend of 0.06 seconds the clip begins 0.10
     * seconds after the press, and at 0.04. In a wind-up stretched to eight times its length that would be a
     * third of a second.
     *
     * @param blend seconds of the blend, as registered; 0 = he is in the clip at once
     * @param skips seconds left out at the beginning of the clip
     */
    public record Start(float blend, float skips) {
        /** For a clip that goes on where another one stopped. */
        public static final Start AT_ONCE = new Start(0.0F, 0.0F);

        public Start blendedIn(float seconds) {
            return new Start(seconds, skips);
        }

        public Start skipping(float seconds) {
            return new Start(blend, seconds);
        }

        /** Real seconds until the clip begins. */
        public float lasts() {
            return (float) Math.ceil(blend / TICK - 0.001F) * TICK;
        }

        /** The first moment of the clip that is played. */
        public float enters() {
            return skips + lasts() - blend;
        }
    }

    /**
     * Moments of one clip, in seconds on its own timeline.
     *
     * @param start   how he gets into it
     * @param loads   the last picture that may be shown slowly: he still has the floor under his feet
     * @param strikes the attack begins
     * @param closes  the (last) hit window closes
     * @param stands  the struck pose: on his feet, or sitting or lying where the clip lays him
     * @param next    the way back is over
     * @param movesOn an ending in which he staggers on all through the endlag: he is never held in the pose. When the
     *                config wants more seconds than the clip has, he does it more slowly
     */
    public record Moments(Start start, float loads, float strikes, float closes, float stands, float next, boolean movesOn) {
        public Moments(Start start, float loads, float strikes, float closes, float stands, float next) {
            this(start, loads, strikes, closes, stands, next, false);
        }

        public Moments {
            // He stands later than the attack's end, because the clip is asked at that end what he may do in the
            // endlag. And the way back is over later than he stands, or a miss would let him go in the pose.
            if (!(0.0F <= loads && loads <= strikes && strikes <= closes && closes < stands && stands < next)) {
                throw new IllegalArgumentException("The moments of a blow are not in order: " + loads + ", " + strikes + ", " + closes
                    + ", " + stands + ", " + next);
            }
        }
    }

    /** Seconds each phase should last; the endlag depends on the outcome. */
    public record Lengths(float windUp, float attack, float endlagHit, float endlagBlock, float endlagMiss) {

        public float endlag(BlowOutcome outcome) {
            return switch (outcome) {
                case HIT -> endlagHit;
                case BLOCKED -> endlagBlock;
                case MISSED -> endlagMiss;
            };
        }
    }

    /** Whatever the endlag, he is seen standing at least this long (the author: half a second to a second). */
    public static final float SHORTEST_POSE = 0.5F;
    /** The way back is never shown faster than this. */
    private static final float FASTEST_WAY_BACK = 2.0F;
    /** In the impact the clip creeps on at this share of its speed: the weight still goes into the enemy. */
    private static final float CREEPS = 0.1F;
    /** But never by more seconds of the clip than this, however long the impact: he would sink into the enemy. */
    private static final float CREEPS_AT_MOST = 0.032F;
    private static final float TICK = 0.05F;
    private static final float ROUNDING = 0.001F;
    /** No phase takes no time at all, or a clip would jump. */
    private static final float SHORTEST = TICK;
    /** Seconds of the clip that must be left before he stands, or an impact has no room there any more. */
    private static final float ROOM_FOR_AN_IMPACT = 0.01F;

    // =====================================================================
    // Until he stands
    // =====================================================================

    /** How many seconds of the clip pass in one real second at this moment. */
    private float speedAt(float clipTime) {
        if (clipTime < drawn.strikes) {
            float enters = drawn.start.enters();
            float release = drawn.strikes - drawn.loads;
            float windUp = Math.max(SHORTEST, wanted.windUp - drawn.start.lasts());
            if (windUp <= drawn.strikes - enters || !(drawn.loads > enters)) {
                return Math.max(TICK, drawn.strikes - enters) / windUp;
            }
            return clipTime < drawn.loads ? (drawn.loads - enters) / (windUp - release) : 1.0F;
        }
        if (clipTime < drawn.closes) {
            return (drawn.closes - drawn.strikes) / Math.max(SHORTEST, wanted.attack);
        }
        if (clipTime >= impactBegins() && clipTime < goesOnAt()) {
            return impactDrawn() / impact;
        }
        if (clipTime >= drawn.next) {
            return 1.0F;
        }
        return movesOn() ? staggerDrawn() / endlag() : clipTime < drawn.stands ? 1.0F : speedOfTheWayBack();
    }

    /** The end of the part of the clip that has one speed. */
    private float changesAt(float clipTime) {
        for (float moment : new float[] {drawn.loads, drawn.strikes, drawn.closes, impactBegins(), goesOnAt(), drawn.stands, drawn.next}) {
            if (clipTime < moment) {
                return moment;
            }
        }
        return Float.MAX_VALUE;
    }

    /**
     * How fast the clip has to run from this moment on for the next real seconds. A tick can lie in two phases;
     * then it is the middle of both, so that every phase has its length to the hundredth of a second.
     */
    public float speed(float clipTime, float seconds) {
        float time = clipTime;
        float left = seconds;
        while (left > 0.0F) {
            float speed = speedAt(time);
            float border = changesAt(time);
            float needed = (border - time) / speed;
            if (needed > left) {
                time += left * speed;
                break;
            }
            time = border;
            left -= needed;
        }
        return (time - clipTime) / seconds;
    }

    // =====================================================================
    // Real seconds, for whoever has to know when something in the clip happens
    // =====================================================================

    /**
     * The same clip begun later, because somebody is near.
     *
     * @param skips seconds left out at the beginning
     * @param share how much of the seconds of the wind-up are left, 0 to 1
     */
    public PhaseClock begunLater(float skips, float share) {
        return new PhaseClock(new Moments(drawn.start.skipping(skips), drawn.loads, drawn.strikes, drawn.closes, drawn.stands, drawn.next, drawn.movesOn),
            new Lengths(wanted.windUp * share, wanted.attack, wanted.endlagHit, wanted.endlagBlock, wanted.endlagMiss), outcome, pause, impact, heardAt);
    }

    /** The same clip, played to its end after this outcome. */
    public PhaseClock after(BlowOutcome other) {
        return new PhaseClock(drawn, wanted, other, pause, impact, heardAt);
    }

    /**
     * The same clip of a blow with weight. After a hit it nearly stops when the attack is over, for as long as the picture
     * of the enemy is held ({@code combat/hitstop/}), so that what is drawn after the contact is seen and not hidden by the held
     * picture. He is free that much later. A miss and a block know no impact.
     * <p>
     * It is a stretch of the clip's own timeline like every other phase, so it always ends, and a client that hears of the
     * hit too late plays the clip on without it.
     */
    public PhaseClock withImpact(float seconds) {
        return withImpact(seconds, 0.0F);
    }

    /**
     * The same for an impact that nobody may miss, because the picture stands so long that he would walk about in it. The hit can be known
     * only when the attack is over: at its very end, or on a client that is a tick ahead. Then the impact begins at that moment, in its
     * full length, and where he stands already he waits in the pose.
     *
     * @param heardAt the moment of the clip at which this side heard of the hit
     */
    public PhaseClock withImpact(float seconds, float heardAt) {
        if (heardAt > drawn.stands - ROOM_FOR_AN_IMPACT) {
            float endlag = Math.max(wanted.endlagHit, untilHeStands() + seconds);
            return new PhaseClock(drawn, new Lengths(wanted.windUp, wanted.attack, endlag, wanted.endlagBlock, wanted.endlagMiss), outcome, pause, 0.0F, 0.0F);
        }
        return new PhaseClock(drawn, wanted, outcome, pause, seconds, heardAt);
    }

    /**
     * The same clip of a blow without such an impact. The picture is held after its hit too, and what he begins behind the held picture nobody sees:
     * so he is free only when it moves again. A longer endlag stays as it is.
     *
     * @param seconds real seconds the picture is held
     */
    public PhaseClock freeAfterThePicture(float seconds) {
        return new PhaseClock(drawn, new Lengths(wanted.windUp, wanted.attack, Math.max(wanted.endlagHit, seconds), wanted.endlagBlock, wanted.endlagMiss),
            outcome, pause, impact, heardAt);
    }

    /** The moment of the clip at which the impact is over: the end of the attack when there is none. */
    public float goesOnAt() {
        return impactBegins() + impactDrawn();
    }

    private float impactBegins() {
        return hasHit() && impact > 0.0F ? Math.max(drawn.closes, heardAt) : drawn.closes;
    }

    /** The seconds of the clip that pass in the impact. */
    private float impactDrawn() {
        return hasHit() && impact > 0.0F ? Math.min(Math.min(impact * CREEPS, CREEPS_AT_MOST), (drawn.stands - impactBegins()) / 2.0F) : 0.0F;
    }

    /** Real seconds by which the impact makes the way from the attack to the struck pose longer. */
    private float impactAdds() {
        return impactDrawn() > 0.0F ? Math.max(0.0F, impact - impactDrawn()) : 0.0F;
    }

    /** Real seconds from the press until this moment of the clip, the blend into it included. */
    public float secondsUntil(float clipTime) {
        return drawn.start.lasts() + secondsBetween(drawn.start.enters(), clipTime);
    }

    /** Real seconds from one moment of the clip to a later one; when he stands in between, the whole pose counts. */
    public float secondsBetween(float from, float to) {
        float seconds = from <= drawn.stands && drawn.stands < to ? standSeconds() : 0.0F;
        for (float time = from; time < to; ) {
            float border = Math.min(to, changesAt(time));
            seconds += (border - time) / speedAt(time);
            time = border;
        }
        return seconds;
    }

    // =====================================================================
    // From then on
    // =====================================================================

    /** From the end of the attack until he stands. Played as drawn: he comes down, or the momentum runs out. */
    private float untilHeStands() {
        return drawn.stands - drawn.closes;
    }

    private float wayBack() {
        return drawn.next - drawn.stands;
    }

    /** He loses his balance and has no pose: the whole ending is played as slowly as the endlag is long. */
    private boolean movesOn() {
        return drawn.movesOn && !hasHit();
    }

    /** The seconds of such an ending in the clip. */
    private float staggerDrawn() {
        return drawn.next - drawn.closes;
    }

    private boolean hasHit() {
        return outcome == BlowOutcome.HIT;
    }

    /** Seconds of the pose in which he can do nothing. */
    public float heldFor() {
        if (movesOn()) {
            return 0.0F;
        }
        float left = wanted.endlag(outcome) - untilHeStands();
        return Math.min(BlowPauseRules.LONGEST, hasHit() ? Math.max(0.0F, left) : Math.max(SHORTEST_POSE, left - wayBack()));
    }

    /** Seconds he stands in the struck pose. */
    public float standSeconds() {
        if (movesOn()) {
            return 0.0F;
        }
        float stands = heldFor() + (hasHit() ? Math.max(0.0F, pause) : 0.0F);
        return Math.min(BlowPauseRules.LONGEST, Math.max(SHORTEST_POSE, stands));
    }

    /**
     * Seconds from the end of the attack until he can do something again. As long as the config says, but he has
     * to be on his feet, and after a miss or a block the pose and the way back need their time. An impact comes on top.
     */
    public float endlag() {
        if (movesOn()) {
            return Math.max(wanted.endlag(outcome), staggerDrawn());
        }
        float least = untilHeStands() + heldFor() + (hasHit() ? 0.0F : wayBack() / FASTEST_WAY_BACK);
        return Math.max(wanted.endlag(outcome), least) + impactAdds();
    }

    private float speedOfTheWayBack() {
        float time = endlag() - untilHeStands() - heldFor();
        // After a hit nobody waits for the way back, so it plays as drawn.
        return hasHit() || !(time > 0.0F) ? 1.0F : wayBack() / time;
    }

    /** After the attack: can he do something again? */
    public boolean isFree(float clipTime) {
        return pose(0.0F).hasBegun(clipTime);
    }

    /**
     * After a hit: is a moment over at which he may already do a part of all that? It can lie before he stands. An impact comes on top, as with the endlag.
     *
     * @param after real seconds after the attack
     */
    public boolean isPast(float clipTime, float after) {
        if (!hasHit() || clipTime < drawn.closes) {
            return false;
        }
        float since = secondsBetween(drawn.closes, Math.min(clipTime, drawn.stands)) + pose(0.0F).stoodFor(clipTime);
        return since >= after + impactAdds() - ROUNDING;
    }

    /**
     * Epic Fight asks a clip what the player may do at a moment of its timeline, and that is built into the clip
     * once. So the clip is asked about another moment that has the right answer: the end of the attack as long
     * as the endlag lasts, and a moment after {@code opens} once he is free.
     *
     * @param opens the moment in the pose from which the clip itself allows everything
     */
    public float askedAt(float clipTime, float opens) {
        if (clipTime < drawn.closes) {
            return clipTime;
        }
        return isFree(clipTime) ? Math.max(clipTime, opens) : drawn.closes;
    }

    /**
     * The clock of the pose, for {@link BlowPause}. After a miss or a block he is not free in it at all, only when
     * the way back is over.
     *
     * @param length the whole clip in seconds
     */
    BlowPauseRules pose(float length) {
        float free = hasHit() ? BlowPauseRules.freeAt(drawn.stands, drawn.stands + heldFor()) : drawn.next;
        return new BlowPauseRules(drawn.stands, free, length, standSeconds());
    }
}
