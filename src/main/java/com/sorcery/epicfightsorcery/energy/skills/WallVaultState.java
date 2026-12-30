package com.sorcery.epicfightsorcery.energy.skills;

import java.util.Optional;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

/** The Wall Vault of one player, on the server, from his first kick until he is on the ground again. */
public final class WallVaultState {

    @Nullable
    private Direction lastWall;
    @Nullable
    private Direction asked;
    private boolean strikes;

    /** No wall twice in a row: on one alone nobody climbs. Two that face each other carry him up. */
    boolean mayKick(Direction wall) {
        return wall != this.lastWall;
    }

    /** The leg goes out to this wall. */
    void asks(Direction wall) {
        this.asked = wall;
    }

    /** The sole is there. @return the wall he meant; only once for each kick */
    Optional<Direction> kicks() {
        Optional<Direction> wall = Optional.ofNullable(this.asked);
        this.asked = null;
        return wall;
    }

    void flies(Direction from) {
        this.lastWall = from;
        this.strikes = true;
    }

    /** His first blow of this flight. */
    boolean takesTheStrike() {
        boolean first = this.strikes;
        this.strikes = false;
        return first;
    }

    boolean isFlying() {
        return this.lastWall != null;
    }
}
