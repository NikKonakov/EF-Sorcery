package com.sorcery.epicfightsorcery.combat.rules;

/**
 * Why somebody is off the floor: by himself, or because a blow threw him. Nothing tells it when he lands; it is worked out
 * from what is seen of him once a tick. Plain arithmetic, no Minecraft, the same on the server and on the player's own client.
 */
public final class AirborneState {

    /**
     * A blow that lifts him has him off the floor by then, in ticks: one for the speed to be told, one for the first step up, one
     * to spare. Whoever goes up later has jumped. The server sees all of it later, by the way to the client and back.
     */
    static final int LIFTED_WITHIN = 3;

    /** Off the floor by less than this, in blocks, he is still at its height. */
    private static final double UP = 0.01;

    /** He is off the floor and no longer at its height. */
    private boolean gone;
    private boolean thrown;
    private double floor = Double.NaN;
    /** The tick of a blow that lifts him no more: it has thrown him already, or met him in the air. */
    private int spent = Integer.MIN_VALUE;
    /** The tick of the last blow the server has counted for him. */
    private int struck = Integer.MIN_VALUE;
    private boolean closed;

    /** Server. A blow has just cost him health. Young or not, he may be red from an older one still. */
    public void isStruck(int now) {
        this.struck = now;
    }

    /** The tick of that blow. */
    public int struckAt() {
        return this.struck;
    }

    /** Server. Within his tick the game moves him by itself and puts him back afterwards: what is seen then is not true. */
    public void close(boolean closed) {
        this.closed = closed;
    }

    /**
     * What is seen of him now. The same tick may be seen more than once.
     *
     * @param onTheFloor whether he touches it
     * @param height     his y
     * @param now        a clock of his own, in ticks
     * @param sinceBlow  ticks since the last blow, or below 0 when none is so young that he is still red from it
     * @param late       ticks this side learns later what he does
     * @param byHisMove  he plays a special of his own, which may lift him
     */
    public void see(boolean onTheFloor, double height, int now, int sinceBlow, int late, boolean byHisMove) {
        if (this.closed) {
            return;
        }
        int blow = now - sinceBlow;
        if (onTheFloor) {
            if (this.gone && sinceBlow > 0) {
                // What struck him up there is over: the next jump is his own.
                this.spent = blow;
            }
            this.gone = false;
            this.thrown = false;
            this.floor = height;
            return;
        }
        if (this.gone) {
            // What happens in the air changes nothing: whoever jumped and is struck there has still jumped.
            return;
        }
        double up = height - this.floor;
        if (Math.abs(up) <= UP) {
            // A push along the floor loses it for a tick, and a server has him off it before his client says that he rises. Not
            // decided yet, and the blow is not used up.
            this.thrown = sinceBlow >= 0 && !byHisMove;
            return;
        }
        this.gone = true;
        // Over an edge he slides as long as he is red from the blow; upwards only a fresh blow counts, and each only once.
        this.thrown = sinceBlow >= 0 && !byHisMove && (!(up > 0.0) || sinceBlow <= LIFTED_WITHIN + late && blow != this.spent);
        if (this.thrown) {
            this.spent = blow;
        }
    }

    /** He is off the floor and has not left it by himself. */
    public boolean isThrown() {
        return this.thrown;
    }
}
