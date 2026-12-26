package com.sorcery.epicfightsorcery.fist;

/**
 * How fast somebody runs who has to be at a certain place at a certain moment: the run-up of an attack out of a sprint with an
 * enemy near. One curve from the press to the blow. With one even speed for the steps and another one for the attack it
 * looked as if he shuffled his feet and then burst forward (the author, Dec 25).
 * <p>
 * Worked out anew in every tick from what is left, because the enemy walks and the player turns. Plain Java without a
 * Minecraft import, so {@code RunUpRulesTest} proves it without the game.
 */
public final class RunUpRules {
    private RunUpRules() {}

    /** Blocks per second he hits with. */
    static final float HITS_WITH = 5.5F;
    /** And so many when he gets faster all the way: hardly more than on his hip. */
    private static final float FASTEST = 13.0F;
    /** With enough room he is never slower than this on the way. */
    private static final float SLOWEST = 1.3F;
    /** After a run-up that had no room at all he pushes off with this. */
    private static final float PUSHES_OFF_WITH = 2.5F;
    /** Blocks per second he gains in a second of the attack at most: whoever he has met is heavy. */
    private static final float GAINS = 20.0F;
    /** Blocks per second in the air when there is hardly any room. Slower, he would hang on the spot. */
    private static final float FLIES = 0.6F;

    /** Blocks per second of the bound before a braking step at most. */
    static final float BOUNDS_WITH = 7.4F;
    /** And when there is no bound and the first picture already has a foot on the floor. */
    static final float PUTS_THE_FOOT_DOWN_WITH = 2.0F;

    /**
     * A piece of the way.
     *
     * @param blocks how far he comes
     * @param speed  blocks per second he has then
     */
    public record Step(float blocks, float speed) {}

    /**
     * The room there will be at the blow. A zombie walks towards him all the time; measured to where it stands now, the room
     * went away under his feet, and he braked to nothing and then burst forward (the gate, Dec 25).
     *
     * @param room   blocks left up to where the enemy is now
     * @param nearer blocks per second the enemy comes nearer
     * @param left   seconds left until the blow
     */
    public static float roomAtTheBlow(float room, float nearer, float left) {
        // As long as there is any room he goes slowly on: standing still he would only wait for the other.
        return Math.max(room - nearer * left, Math.min(room, SLOWEST * left));
    }

    /**
     * The next piece of the run-up. The speed follows the simplest curve (a parabola) that begins with the speed he has,
     * ends with {@link #HITS_WITH} and covers just the room there is.
     *
     * @param speed   blocks per second he has now
     * @param room    blocks left until he is close enough to hit
     * @param left    seconds left until then
     * @param seconds the length of this piece
     */
    public static Step next(float speed, float room, float left, float seconds) {
        return next(speed, room, left, seconds, HITS_WITH);
    }

    /**
     * The same for a move of long strides (the author, Dec 26: he "should run faster and not slow down"): he ends as much faster than the
     * even speed as he is slower than it now, so he gets evenly faster and never brakes, as long as there is room for that.
     */
    public static Step quickens(float speed, float room, float left, float seconds) {
        float even = left > 0.0F ? Math.max(0.0F, room) / left : speed;
        return next(speed, room, left, seconds, Math.clamp(2.0F * even - speed, HITS_WITH, FASTEST));
    }

    private static Step next(float speed, float room, float left, float seconds, float endsWith) {
        float space = Math.max(0.0F, room);
        if (!(left > 0.0F)) {
            return new Step(space, speed);
        }
        float even = space / left;
        // With little room he has to slow down in the middle. Then both ends are slower too, or he would have to go back.
        float most = Math.max(0.0F, (1.5F * even - SLOWEST) * 4.0F);
        float share = Math.min(1.0F, most / (speed + endsWith));
        float first = speed * share;
        float last = endsWith * share;
        if (seconds >= left) {
            return new Step(space, last);
        }
        float u = seconds / left;
        float blocks = left * (first * u * (1.0F - u) * (1.0F - u) + last * u * u * (u - 1.0F) + even * u * u * (3.0F - 2.0F * u));
        float then = first * (1.0F - u) * (1.0F - 3.0F * u) + last * u * (3.0F * u - 2.0F) + 6.0F * even * u * (1.0F - u);
        return new Step(Math.min(space, Math.max(0.0F, blocks)), Math.max(0.0F, then));
    }

    /**
     * The next piece of a run-up that ends in the air. On the floor he gets evenly slower or faster, up to the speed that
     * brings him to the enemy, and in the air that speed stays: nothing pushes a man there.
     *
     * @param floor seconds left until he takes off; 0 or less = he is in the air
     * @param air   seconds left in the air until he is close enough to hit
     */
    public static Step leaps(float speed, float room, float floor, float air, float seconds) {
        float space = Math.max(0.0F, room);
        if (!(floor > 0.0F)) {
            float flies = air > 0.0F ? Math.min(speed, space / air) : speed;
            return new Step(flies * seconds, flies);
        }
        float flies = Math.max((space - speed * floor / 2.0F) / (floor + 2.0F * air) * 2.0F, Math.min(FLIES, space / (floor + air)));
        // With too little room for that he brakes harder, at once.
        float first = Math.min(speed, Math.max(0.0F, 2.0F * (space - flies * air) / floor - flies));
        float onTheFloor = Math.min(seconds, floor);
        float then = first + (flies - first) * onTheFloor / floor;
        return new Step((first + then) / 2.0F * onTheFloor + flies * (seconds - onTheFloor), then);
    }

    /**
     * Blocks per second in the air in a drawing in which he brakes and gathers in between ({@link RunUp.Brakes}): the same in the bound before it and in the
     * leap after it, so that the two and the way over his foot together end at the enemy.
     *
     * @param room   blocks left until he is close enough to hit
     * @param stands blocks he still goes while a foot stands
     * @param off    seconds he is still in the air
     * @param most   no faster than this
     */
    static float flies(float room, float stands, float off, float most) {
        return Math.min(most, off > 0.0F ? Math.max(FLIES, (room - stands) / off) : FLIES);
    }

    /**
     * A piece of the way over the braking foot: exactly as drawn. Only when there is less room than the drawing takes, he comes less far, evenly.
     *
     * @param drawn  blocks the clip goes in this piece, less than nothing when he sways back
     * @param stands blocks it goes from here until he leaves the floor
     * @param room   blocks left until he is close enough to hit
     * @param leap   seconds in the air after it
     * @param share  the part of the time left on the floor that this piece takes, 0 to 1
     */
    static float onTheFoot(float drawn, float stands, float room, float leap, float share) {
        float tooFar = Math.clamp(stands + FLIES * leap - room, 0.0F, Math.max(0.0F, stands));
        return drawn - tooFar * share;
    }

    /** A piece of the way after a kick in the air: as drawn, but never faster than he is. */
    public static Step glides(float speed, float drawn, float seconds) {
        if (!(seconds > 0.0F)) {
            return new Step(0.0F, speed);
        }
        float then = Math.min(drawn / seconds, speed);
        return new Step(then * seconds, then);
    }

    /**
     * A piece of the attack: as drawn, but after a slow run-up he gathers speed instead of bursting forward.
     *
     * @param speed blocks per second he has now
     * @param drawn blocks the clip goes in this piece
     */
    public static Step drives(float speed, float drawn, float seconds) {
        if (!(seconds > 0.0F)) {
            return new Step(0.0F, speed);
        }
        float then = Math.min(drawn / seconds, Math.max(PUSHES_OFF_WITH, speed) + GAINS * seconds);
        return new Step(then * seconds, then);
    }
}
