package com.sorcery.epicfightsorcery.stance;

import java.util.random.RandomGenerator;
import javax.annotation.Nullable;

/**
 * Counts how long one fighter stands still and says which scene comes ({@link IdleScene}); a new one is made whenever
 * he begins to stand. Plain Java, no game classes, so it can be tested without a running game.
 * <p>
 * Three layers (the author, Dec 25): the stance goes round and round; its 4th or 5th round is a habit of the style,
 * never the same twice in a row; after half a minute he puts the guard away and stands in another way, round and
 * round, until the player does something, with a small scene now and then. A scene starts only where a round is over,
 * because there the clips meet; so it can come up to one round late.
 */
public final class IdleClock {

    /**
     * The numbers of the settings.
     *
     * @param variationRound which round of the stance is a variation; it is this one or the next
     * @param afkSeconds     how long he stands before he puts the guard away
     * @param afkSceneRound  which round of the stance of a player who is away is a small scene; this one or the next
     */
    public record Times(int variationRound, double afkSeconds, int afkSceneRound) {}

    private static final int TICKS_A_SECOND = 20;

    private final RandomGenerator dice;
    private int ticksUntilAfk;
    /** Rounds of the stance, or of the stance of a player who is away, until something else comes. */
    private int roundsLeft;
    private IdleScene lastVariation;
    private IdleScene lastAfkScene;
    @Nullable
    private IdleScene playing;

    /** @param dice the same for everybody who sees him, so that they see the same scenes */
    public IdleClock(RandomGenerator dice, Times times) {
        this.dice = dice;
        this.lastVariation = dice.nextBoolean() ? IdleScene.VARIATION_1 : IdleScene.VARIATION_2;
        this.lastAfkScene = dice.nextBoolean() ? IdleScene.AFK_1 : IdleScene.AFK_2;
        waitForAfk(times);
        waitFor(times.variationRound());
    }

    /**
     * Asked once every tick while he stands.
     *
     * @param roundIsOver the clip that plays, stance or scene, has come to its end in this tick
     * @return the scene that plays now, or null for the stance
     */
    @Nullable
    public IdleScene tick(boolean roundIsOver, Times times) {
        this.ticksUntilAfk--;
        if (roundIsOver) {
            this.playing = whatComesAfter(this.playing, times);
        }
        return this.playing;
    }

    @Nullable
    private IdleScene whatComesAfter(@Nullable IdleScene scene, Times times) {
        if (scene == null) {
            if (this.ticksUntilAfk <= 0) {
                return IdleScene.AFK_IN;
            }
            if (--this.roundsLeft > 0) {
                return null;
            }
            this.lastVariation = this.lastVariation == IdleScene.VARIATION_1 ? IdleScene.VARIATION_2 : IdleScene.VARIATION_1;
            return this.lastVariation;
        }
        return switch (scene) {
            case VARIATION_1, VARIATION_2, AFK_OUT -> {
                waitFor(times.variationRound());
                yield null;
            }
            case AFK_IN, AFK_1, AFK_2 -> {
                waitFor(times.afkSceneRound());
                yield IdleScene.AFK_LOOP;
            }
            case AFK_LOOP -> {
                if (--this.roundsLeft > 0) {
                    yield IdleScene.AFK_LOOP;
                }
                this.lastAfkScene = this.lastAfkScene == IdleScene.AFK_1 ? IdleScene.AFK_2 : IdleScene.AFK_1;
                yield this.lastAfkScene;
            }
        };
    }

    /**
     * The player has looked round, so he is there: the wait begins anew, and whoever had put the guard away takes it
     * up again. A variation runs on, it is part of standing in the guard.
     */
    @Nullable
    public IdleScene lookedRound(Times times) {
        waitForAfk(times);
        if (this.playing != null && !this.playing.isVariation()) {
            this.playing = IdleScene.AFK_OUT;
        }
        return this.playing;
    }

    private void waitForAfk(Times times) {
        this.ticksUntilAfk = (int) Math.round(times.afkSeconds() * TICKS_A_SECOND);
    }

    /** The 4th round is something else: three rounds come before it. */
    private void waitFor(int round) {
        this.roundsLeft = Math.max(1, round - 1 + this.dice.nextInt(2));
    }
}
