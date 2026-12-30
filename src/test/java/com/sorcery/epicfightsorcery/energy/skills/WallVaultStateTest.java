package com.sorcery.epicfightsorcery.energy.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.core.Direction;
import org.junit.jupiter.api.Test;

/** The kicks of one flight: never the same wall twice in a row, and one blow of each flight that throws an enemy down. */
class WallVaultStateTest {

    private final WallVaultState vault = new WallVaultState();

    @Test
    void twoWallsCarryHimUpAndOneDoesNot() {
        assertTrue(this.vault.mayKick(Direction.EAST));
        this.vault.flies(Direction.EAST);
        assertFalse(this.vault.mayKick(Direction.EAST));
        assertTrue(this.vault.mayKick(Direction.WEST));
        this.vault.flies(Direction.WEST);
        assertTrue(this.vault.mayKick(Direction.EAST));
    }

    @Test
    void theSoleMeetsTheWallOnce() {
        this.vault.asks(Direction.NORTH);
        assertFalse(this.vault.isFlying(), "the leg is only on its way");
        assertEquals(Optional.of(Direction.NORTH), this.vault.kicks());
        assertEquals(Optional.empty(), this.vault.kicks());
    }

    @Test
    void eachKickGivesOneStrike() {
        assertFalse(this.vault.takesTheStrike());
        this.vault.flies(Direction.EAST);
        assertTrue(this.vault.takesTheStrike());
        assertFalse(this.vault.takesTheStrike());
        this.vault.flies(Direction.WEST);
        assertTrue(this.vault.takesTheStrike());
    }
}
