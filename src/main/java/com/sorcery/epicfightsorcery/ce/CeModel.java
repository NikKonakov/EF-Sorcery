package com.sorcery.epicfightsorcery.ce;

/**
 * Every cursed energy (CE) number as plain arithmetic (roadmap step 2.1): how much CE a hit
 * gives, how armor weakens it, how it regenerates, and how the Buffer charges and leaks.
 * <p>
 * The class has no Minecraft import and keeps no state. Each method takes numbers and returns
 * numbers, so {@code CeModelTest} can prove every rule without starting the game. The game code
 * of the later M2 steps reads the player's values, calls a method here and stores the result.
 * <p>
 * Two measures are used throughout:
 * <ul>
 *   <li><b>Cursed energy</b> is a pool counted in points, from 0 to {@link CeTuning#capacity}.</li>
 *   <li><b>The Buffer</b> is a share from 0 (empty) to 1 (full), as in the player data.</li>
 * </ul>
 * Methods that end in {@code Tick} describe one game tick, a twentieth of a second.
 */
public final class CeModel {
    private CeModel() {}

    /** What one tick of holding the Charge key leaves behind. */
    public record Charge(float buffer, float cursedEnergy) {}

    public static float armorStrength(int armorPoints, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float gainOnHitDealt(float damageDealt, float targetHealthBefore, float strength, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float gainOnHitTaken(float damageTaken, float ownHealthBefore, float strength, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float add(float cursedEnergy, float gain, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float reserveOf(boolean sorcerer, boolean relicEaten, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float fillToReserve(float cursedEnergy, float reserve) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float regenTick(float cursedEnergy, float reserve, boolean inCombat, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static Charge chargeTick(float buffer, float cursedEnergy, boolean inCombat, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }

    public static float leakTick(float buffer, CeTuning tuning) {
        throw new UnsupportedOperationException("written in the next commit");
    }
}
