package com.sorcery.epicfightsorcery.ce;

/**
 * Every cursed energy (CE) number as plain arithmetic (roadmap step 2.1): how much CE a hit
 * gives, how armor weakens it, how it regenerates, and how the Focus charges and leaks.
 * <p>
 * The class has no Minecraft import and keeps no state. Each method takes numbers and returns
 * numbers, so {@code CeModelTest} can prove every rule without starting the game. The game code
 * of the later M2 steps reads the player's values, calls a method here and stores the result.
 * <p>
 * Two measures are used throughout:
 * <ul>
 *   <li><b>Cursed energy</b> is a pool counted in points, from 0 to {@link CeTuning#capacity}.</li>
 *   <li><b>The Focus</b> is a share from 0 (empty) to 1 (full), as in the player data.</li>
 * </ul>
 * Methods that end in {@code Tick} describe one game tick, a twentieth of a second.
 */
public final class CeModel {
    private CeModel() {}

    /** What a charge leaves behind: the Focus and the pool after it. */
    public record Charge(float focus, float cursedEnergy) {}

    // =====================================================================
    // Armor
    // =====================================================================

    /**
     * How strong cursed energy is in this much armor, from 1.0 (full strength) down to
     * {@code 1 - armorMaxPenalty}. Design doc section 3: full strength up to 7 armor points (a
     * leather set), then a straight line down to 30% at 20 points (a diamond set), and no lower.
     * <p>
     * The game passes {@code player.getArmorValue()}, the total of all armor pieces, so armor
     * from other mods counts too. Everything a Sorcerer does with CE is multiplied by this.
     */
    public static float armorStrength(int armorPoints, CeTuning tuning) {
        int free = tuning.armorFreePoints();
        int full = tuning.armorFullPenaltyPoints();
        float weakest = 1.0F - clamp01(tuning.armorMaxPenalty());
        if (armorPoints <= free) {
            return 1.0F;
        }
        if (armorPoints >= full || full <= free) {
            // The second check is a config with no room between the two points: there is no
            // line to walk down (and a division by zero to avoid), so heavier armor pays in full.
            return weakest;
        }
        float wayDown = (armorPoints - free) / (float) (full - free);
        return 1.0F - wayDown * (1.0F - weakest);
    }

    // =====================================================================
    // Where cursed energy comes from
    // =====================================================================

    /**
     * Cursed energy for a hit the Sorcerer landed. Dealing a hit gives the most.
     * <p>
     * Only the damage the target could still take counts: 50 damage on a mob with 3 health left
     * is worth 3, so a huge killing blow farms nothing.
     *
     * @param damageDealt        the final damage of the hit, after the target's armor
     * @param targetHealthBefore the target's health just before the hit
     * @param strength           {@link #armorStrength} of the Sorcerer
     */
    public static float gainOnHitDealt(float damageDealt, float targetHealthBefore, float strength, CeTuning tuning) {
        return countedDamage(damageDealt, targetHealthBefore) * tuning.gainPerDamageDealt() * clamp01(strength);
    }

    /**
     * Cursed energy for a hit the Sorcerer took. It gives less than dealing one, and it is capped
     * by the Sorcerer's own health the same way.
     *
     * @param damageTaken     the final damage of the hit, after the Sorcerer's armor
     * @param ownHealthBefore the Sorcerer's health just before the hit
     * @param strength        {@link #armorStrength} of the Sorcerer
     */
    public static float gainOnHitTaken(float damageTaken, float ownHealthBefore, float strength, CeTuning tuning) {
        return countedDamage(damageTaken, ownHealthBefore) * tuning.gainPerDamageTaken() * clamp01(strength);
    }

    /**
     * Adds a gain to the pool and stops at the capacity. An amount that is already above the
     * capacity (set by an admin with {@code /sorcery energy}) is left as it is.
     */
    public static float add(float cursedEnergy, float gain, CeTuning tuning) {
        if (!(gain > 0.0F) || cursedEnergy >= tuning.capacity()) {
            // "!(gain > 0)" is also true for NaN, which "gain <= 0" would let through.
            return cursedEnergy;
        }
        return Math.min(tuning.capacity(), cursedEnergy + gain);
    }

    // =====================================================================
    // The reserve
    // =====================================================================

    /**
     * The player's reserve: the amount of cursed energy that comes back fast by itself. A Cursed Relic
     * gives it for good, and so does becoming a Sorcerer by any route; a plain Human has none.
     * <p>
     * This is the answer to roadmap question 12: the reserve is a level the pool returns to, not
     * a one-time gift that a single charged hit would use up for ever.
     */
    public static float reserveOf(boolean sorcerer, boolean relicEaten, CeTuning tuning) {
        return (sorcerer || relicEaten) ? Math.max(0.0F, tuning.reserve()) : 0.0F;
    }

    /**
     * What eating a relic or awakening does to the pool: it is raised to the reserve at once.
     * Cursed energy that is already higher stays.
     */
    public static float fillToReserve(float cursedEnergy, float reserve) {
        return Math.max(cursedEnergy, reserve);
    }

    /**
     * One tick of regeneration. See {@link #regen}.
     */
    public static float regenTick(float cursedEnergy, float reserve, boolean inCombat, CeTuning tuning) {
        return regen(cursedEnergy, reserve, inCombat, 1, tuning);
    }

    /**
     * Regeneration over a number of ticks. The game calls it once a second with
     * {@code ticks = 20}: the result is the same as twenty single ticks, and the clients get one
     * update a second instead of twenty.
     * <p>
     * It runs out of combat only. While the player is in a real fight nothing regenerates:
     * there, cursed energy comes from the fight alone.
     * <p>
     * It has two speeds (the author's decision of Dec 20). Below the reserve the pool comes back
     * fast, so a fight never starts empty for long. From the reserve up to the capacity it comes
     * back much slower, so that running from a fight, or waiting before one, to fill the pool is
     * not worth the time. A step that crosses the reserve uses each speed for its part.
     */
    public static float regen(float cursedEnergy, float reserve, boolean inCombat, int ticks, CeTuning tuning) {
        if (inCombat || ticks <= 0 || !(reserve > 0.0F)) {
            return cursedEnergy;
        }
        float slow = atLeastZero(tuning.regenPerSecond());
        // The fast part is never slower than the slow part, whatever the config says.
        float fast = Math.max(slow, atLeastZero(tuning.fastRegenPerSecond()));
        float seconds = ticks / (float) CeTuning.TICKS_PER_SECOND;
        float result = cursedEnergy;

        if (result < reserve) {
            if (!(fast > 0.0F)) {
                return cursedEnergy;
            }
            float secondsToReserve = (reserve - result) / fast;
            if (secondsToReserve >= seconds) {
                return Math.min(reserve, result + fast * seconds);
            }
            result = reserve;
            seconds -= secondsToReserve;
        }
        // Cursed energy above the capacity, set by a command, is left alone.
        if (result < tuning.capacity()) {
            result = Math.min(tuning.capacity(), result + slow * seconds);
        }
        return result;
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /**
     * Moves cursed energy from the pool into the Focus until the Focus stands at {@code level}, at
     * the normal price: a whole Focus costs {@link CeTuning#ceCostOfFullFocus}, a part of it that
     * part of the price. A pool that cannot pay for all of it pays for what it can. A Focus that is
     * as high already stays, and nothing is paid.
     * <p>
     * The one place with the price of the Focus. The Charge key goes through here a small step at a
     * time ({@link #chargeTick}), and it is public for whoever fills the Focus to a level at once.
     *
     * @param level the level to reach, 0 to 1
     * @return the Focus and the pool afterwards; both unchanged when nothing could be filled
     */
    public static Charge fillTo(float focus, float cursedEnergy, float level, CeTuning tuning) {
        float goal = clamp01(level);
        // "!(goal > focus)" is also true for a NaN Focus, which is left as it is.
        if (!(goal > focus)) {
            return new Charge(focus, cursedEnergy);
        }
        float fullPrice = tuning.ceCostOfFullFocus();
        if (!(fullPrice > 0.0F)) {
            // A price of zero: charging is free.
            return new Charge(goal, cursedEnergy);
        }
        float price = (goal - focus) * fullPrice;
        if (price >= cursedEnergy) {
            // The pool cannot pay for all of it: it pays for what it can and ends at exactly
            // zero. Subtracting instead could leave a tiny rounding remainder.
            float affordable = Math.max(0.0F, cursedEnergy) / fullPrice;
            return new Charge(Math.min(goal, focus + affordable), 0.0F);
        }
        return new Charge(goal, cursedEnergy - price);
    }

    /**
     * One tick of holding the Charge key: the Focus grows by the charge speed (faster in combat),
     * but never past full and never by more than the pool can pay for ({@link #fillTo}).
     *
     * @return the Focus and the pool after the tick; both unchanged when nothing could be charged
     */
    public static Charge chargeTick(float focus, float cursedEnergy, boolean inCombat, CeTuning tuning) {
        float speed = inCombat ? tuning.chargePerSecondInCombat() : tuning.chargePerSecondOutOfCombat();
        return fillTo(focus, cursedEnergy, focus + perTick(speed), tuning);
    }

    /**
     * The charge of the stance a Sorcerer takes on entering battle mode: the Focus is raised to
     * {@code level} if it holds less, and left alone if it holds as much or more.
     * <p>
     * It takes nothing from the pool, unlike {@link #fillTo}. Its price is the time the Sorcerer has to stand still
     * before it is given ({@link StanceWindup}). Because the Focus is raised to a level and
     * not by an amount, taking the stance again and again never stacks.
     *
     * @param level the level to reach, 0 to 1
     */
    public static float raiseTo(float focus, float level) {
        float goal = clamp01(level);
        // The comparison is false for a NaN Focus, which is then left as it is.
        return focus < goal ? goal : focus;
    }

    /** What a tick of holding the Charge key looks like to the people around: the rule behind the charging aura. */
    public enum ChargeLook {
        /** Nothing is charging: the key does nothing, for example because the pool is empty. */
        NONE,
        /** The Focus grew and is not full yet. */
        CHARGING,
        /** This tick filled the Focus. It happens once per charge. */
        JUST_FULL,
        /** The Focus was full already and the key is still held. */
        FULL
    }

    /**
     * Compares the Focus before and after one tick of {@link #chargeTick}.
     * <p>
     * The look follows what really happened, not the key: a held key with an empty pool charges
     * nothing, so it shows nothing.
     */
    public static ChargeLook chargeLook(float focusBefore, float focusAfter) {
        if (focusAfter >= 1.0F) {
            return focusBefore < 1.0F ? ChargeLook.JUST_FULL : ChargeLook.FULL;
        }
        // Both comparisons are false for NaN, which ends as NONE.
        return focusAfter > focusBefore ? ChargeLook.CHARGING : ChargeLook.NONE;
    }

    /** One tick of a Focus that is not being charged: it leaks slowly and never drops below empty. */
    public static float leakTick(float focus, CeTuning tuning) {
        return leak(focus, 1, tuning);
    }

    /** The same leak over several ticks in one step. The game calls it once a second with {@code ticks = 20}. */
    public static float leak(float focus, int ticks, CeTuning tuning) {
        if (ticks <= 0) {
            return focus;
        }
        return Math.max(0.0F, focus - perTick(tuning.focusLeakPerSecond()) * ticks);
    }

    /**
     * The leak with the hold in front of it: a Focus that was charged keeps its level for
     * {@code holdTicks} and only then starts to leak (the author's word of 2026-12-21: "I
     * charged it, and I have 20 seconds of grace"). Only the part of the step that lies after
     * the hold leaks.
     *
     * @param ticksSinceCharged how many ticks ago the Focus last grew, counted at the end of this step
     * @param ticks             how many ticks this step covers; the game calls it once a second with 20
     * @param holdTicks         {@code focus.holdSeconds} in ticks; 0 or less means the leak starts at once
     */
    public static float leakAfterHold(float focus, long ticksSinceCharged, int ticks, int holdTicks, CeTuning tuning) {
        long afterHold = ticksSinceCharged - Math.max(0, holdTicks);
        if (afterHold <= 0L) {
            return focus;
        }
        return leak(focus, (int) Math.min(ticks, afterHold), tuning);
    }

    /**
     * The base of the damage a charged weapon hit adds, before the weapon's own share
     * ({@link WeaponTuning#efficiency}) is taken from it.
     * <p>
     * It is an amount that is added, not a multiplier: a multiplier would give a strong sword
     * far more from the same charge than a weak one. An empty Focus adds 0. A full one adds
     * {@link CeTuning#chargedHitDamage}. Armor weakens the added part only, so a charged hit is
     * never weaker than an ordinary one.
     * <p>
     * A fist adds nothing of this to its punch (plan decision 1.1): its charge travels in the
     * second impact of Divergent Fist, see {@code technique/DivergentFistRules.impactDamage}.
     *
     * @param focus   the Focus at the moment of the hit, 0 to 1
     * @param strength {@link #armorStrength} of the Sorcerer
     */
    public static float chargedHitDamage(float focus, float strength, CeTuning tuning) {
        return clamp01(focus) * atLeastZero(tuning.chargedHitDamage()) * clamp01(strength);
    }

    // =====================================================================
    // Fists and weapons (design doc section 4, step 2.7)
    // =====================================================================

    /** What carries a charged hit. Fists are the best carrier of cursed energy. */
    public enum Carrier {
        /** A bare hand, or anything Epic Fight swings like a fist. */
        FIST,
        /** A weapon that can lose durability. */
        WEAPON,
        /** A weapon that cannot lose durability, so it pays in cursed energy instead. */
        UNBREAKABLE_WEAPON
    }

    /**
     * What one charged hit comes to.
     *
     * @param extraDamage         the damage the charge adds to the hit; 0 is an ordinary hit
     * @param cursedEnergy        the cursed energy pool after the hit
     * @param extraDurabilityLoss durability the weapon loses on top of normal wear
     */
    public record ChargedHit(float extraDamage, float cursedEnergy, int extraDurabilityLoss) {}

    /**
     * The hit that spends Focus, for a fist or a weapon.
     * <p>
     * A fist gets no damage from it and pays nothing more: the energy of a fist arrives a
     * moment later as the second impact of Divergent Fist ({@code technique/DivergentFistRules}),
     * so that the punch and the energy are not both paid out for the same Focus.
     * A weapon gets {@link WeaponTuning#efficiency} of {@link #chargedHitDamage}, takes extra cursed
     * energy from the pool and wears faster. A weapon that cannot wear pays more cursed energy
     * instead. If the pool cannot pay the extra, the added damage shrinks by the unpaid part of the
     * whole price, so an empty pool is not a way around the higher cost.
     *
     * @param focus       the Focus at the moment of the hit, 0 to 1
     * @param cursedEnergy the cursed energy pool at the moment of the hit
     * @param strength     {@link #armorStrength} of the Sorcerer
     */
    public static ChargedHit chargedHit(float focus, float cursedEnergy, float strength, Carrier carrier,
                                        CeTuning tuning, WeaponTuning weapon) {
        float pool = cursedEnergy > 0.0F ? cursedEnergy : 0.0F; // also turns NaN into 0
        float fistDamage = chargedHitDamage(focus, strength, tuning);
        float spent = clamp01(focus);
        if (carrier == Carrier.FIST || spent <= 0.0F) {
            return new ChargedHit(0.0F, pool, 0);
        }

        float weaponDamage = fistDamage * clamp01(weapon.efficiency());

        // The extra price is a share of what the spent Focus cost when it was charged.
        float extraShare = atLeastZero(weapon.extraCeCost());
        if (carrier == Carrier.UNBREAKABLE_WEAPON) {
            extraShare += atLeastZero(weapon.unbreakableExtraCeCost());
        }
        float alreadyPaid = spent * atLeastZero(tuning.ceCostOfFullFocus());
        float owed = alreadyPaid * extraShare;
        float paidNow = Math.min(pool, owed);
        // With nothing owed (free charging, or no extra price) the whole added damage stands.
        float paidPart = owed > 0.0F ? (alreadyPaid + paidNow) / (alreadyPaid + owed) : 1.0F;

        int wear = carrier == Carrier.WEAPON ? Math.max(0, weapon.extraDurabilityLoss()) : 0;
        return new ChargedHit(weaponDamage * paidPart, pool - paidNow, wear);
    }

    // =====================================================================
    // Small helpers
    // =====================================================================

    /** The part of a hit that counts for cursed energy: never more than the health that was there. */
    private static float countedDamage(float damage, float healthBefore) {
        if (!(damage > 0.0F) || !(healthBefore > 0.0F)) {
            // Also true for NaN, which must not reach the pool.
            return 0.0F;
        }
        return Math.min(damage, healthBefore);
    }

    /** A per-second value as its share for one tick. Never negative. */
    private static float perTick(float perSecond) {
        return perSecond > 0.0F ? perSecond / CeTuning.TICKS_PER_SECOND : 0.0F;
    }

    /** Never negative; NaN counts as 0. */
    private static float atLeastZero(float value) {
        return value > 0.0F ? value : 0.0F;
    }

    private static float clamp01(float value) {
        if (!(value > 0.0F)) {
            return 0.0F;
        }
        return Math.min(1.0F, value);
    }
}
