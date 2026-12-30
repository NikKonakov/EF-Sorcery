package com.sorcery.epicfightsorcery.energy.focus;

/**
 * Every cursed energy (CE) number as plain arithmetic (roadmap step 2.1): how much CE a hit
 * gives, how armor weakens it, how it regenerates, what a price comes to, and how the Focus charges and leaks.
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
        return reserveOf(sorcerer, relicEaten, tuning.reserveShare(), tuning);
    }

    /** The same for somebody whose reserve is another share of the pool, as with the vow of the Still Core. */
    public static float reserveOf(boolean sorcerer, boolean relicEaten, float share, CeTuning tuning) {
        return (sorcerer || relicEaten) ? shareOf(share, tuning) : 0.0F;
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
     * It has two speeds. Below the reserve the pool comes back
     * fast, by a share of the full pool, so that a big one is ready as soon as a small one, and a fight never starts empty for long. From the reserve up to the capacity it comes
     * back much slower, so that running from a fight, or waiting before one, to fill the pool is
     * not worth the time. A step that crosses the reserve uses each speed for its part.
     */
    public static float regen(float cursedEnergy, float reserve, boolean inCombat, int ticks, CeTuning tuning) {
        if (inCombat || ticks <= 0 || !(reserve > 0.0F)) {
            return cursedEnergy;
        }
        float slow = atLeastZero(tuning.regenPerSecond());
        // The fast part is never slower than the slow part, whatever the config says.
        float fast = Math.max(slow, shareOf(tuning.fastRegenShare(), tuning));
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
    // What cursed energy is spent on (config section energySkills)
    // =====================================================================

    /** No payment yet: the value {@link #refillPaused} reads as "never". */
    public static final long NEVER_PAID = -1L;

    /** A share of the full pool, in points: a third of 100 is 33. */
    public static float shareOf(float shareOfCapacity, CeTuning tuning) {
        return atLeastZero(shareOfCapacity) * atLeastZero(tuning.capacity());
    }

    /** What a skill costs in points, with this pool and in this balance profile. */
    public static float priceOf(CeCost cost, CeTuning tuning) {
        return (atLeastZero(cost.points()) + shareOf(cost.shareOfCapacity(), tuning)) * atLeastZero(tuning.skillPriceFactor());
    }

    /** A price or a gain of somebody with a vow: so many times as much. */
    public static float underAVow(float amount, float times) {
        return atLeastZero(amount) * atLeastZero(times);
    }

    /**
     * What somebody can pay who also pays with his blood.
     *
     * @param inBar           the cursed energy he has
     * @param health          the health he may give
     * @param energyPerHealth what one point of health is worth
     */
    public static float withBlood(float inBar, float health, float energyPerHealth) {
        return atLeastZero(inBar) + atLeastZero(health) * atLeastZero(energyPerHealth);
    }

    /** The health a price takes: only for the part of it that the bar does not hold. */
    public static float bloodFor(float price, float inBar, float energyPerHealth) {
        return energyPerHealth > 0.0F ? atLeastZero(price - atLeastZero(inBar)) / energyPerHealth : 0.0F;
    }

    /** What is left of the pool once this price is taken. Never below 0; {@link #canPay} is asked first. */
    public static float afterPaying(float cursedEnergy, float price) {
        return Math.max(0.0F, cursedEnergy - atLeastZero(price));
    }

    /**
     * What is left of a pool that runs down at one speed for everybody (borrowed time, the author: the bar is the
     * clock). Never below 0.
     *
     * @param perSecond the cursed energy it loses in a second
     * @param ticks     how long it ran
     */
    public static float afterRunningDown(float cursedEnergy, float perSecond, int ticks) {
        return afterPaying(cursedEnergy, atLeastZero(perSecond) * Math.max(0, ticks) / CeTuning.TICKS_PER_SECOND);
    }

    /** For how many ticks such a pool still runs. As long as an int can say when it does not run down at all. */
    public static int ticksUntilEmpty(float cursedEnergy, float perSecond) {
        if (!(perSecond > 0.0F)) {
            return Integer.MAX_VALUE;
        }
        return (int) Math.ceil(atLeastZero(cursedEnergy) * CeTuning.TICKS_PER_SECOND / perSecond);
    }

    /** Is there enough for this price? Nothing is sold on credit: whoever has too little pays nothing and gets nothing. */
    public static boolean canPay(float cursedEnergy, float price) {
        return cursedEnergy >= price;
    }

    /**
     * After a payment the pool does not refill by itself for a while. Without this pause the fast part of the
     * regeneration would pay for a skill that is held, and it would cost less the longer it lasts.
     *
     * @param now    the game time in ticks
     * @param paidAt the game time of the last payment, or {@link #NEVER_PAID}
     */
    public static boolean refillPaused(long now, long paidAt, int pauseTicks) {
        return paidAt != NEVER_PAID && now >= paidAt && now - paidAt < pauseTicks;
    }

    // =====================================================================
    // The Focus
    // =====================================================================

    /**
     * The charge of the stance a Sorcerer takes on entering battle mode: the Focus is raised to
     * {@code level} if it holds less, and left alone if it holds as much or more.
     * <p>
     * It takes nothing from the pool. Its price is the time the Sorcerer has to stand still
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

    /** One tick of a Focus that is not being charged: it leaks slowly and never drops below empty. */
    public static float leakTick(float focus, int cells, CeTuning tuning) {
        return leak(focus, 1, cells, tuning);
    }

    /**
     * The same leak over several ticks in one step. The game calls it once a second with {@code ticks = 20}.
     *
     * @param cells how many cells a full Focus has at the player's step: the leak is given in cells, the Focus is a share
     */
    public static float leak(float focus, int ticks, int cells, CeTuning tuning) {
        if (ticks <= 0) {
            return focus;
        }
        return Math.max(0.0F, focus - perTick(tuning.focusLeakCellsPerSecond()) * ticks / Math.max(1, cells));
    }

    /**
     * The leak with the hold in front of it: a Focus that was charged keeps its level for
     * {@code holdTicks} and only then starts to leak (the author: "I
     * charged it, and I have 20 seconds of grace"). Only the part of the step that lies after
     * the hold leaks.
     *
     * @param ticksSinceCharged how many ticks ago the Focus last grew, counted at the end of this step
     * @param ticks             how many ticks this step covers; the game calls it once a second with 20
     * @param holdTicks         {@code focus.holdSeconds} in ticks; 0 or less means the leak starts at once
     * @param cells             how many cells a full Focus has at the player's step
     */
    public static float leakAfterHold(float focus, long ticksSinceCharged, int ticks, int holdTicks, int cells, CeTuning tuning) {
        long afterHold = ticksSinceCharged - Math.max(0, holdTicks);
        if (afterHold <= 0L) {
            return focus;
        }
        return leak(focus, (int) Math.min(ticks, afterHold), cells, tuning);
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
     * second impact of Divergent Fist, see {@code combat/divergent/DivergentFistRules.impactDamage}.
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
     * What one hit that spends the Focus comes to.
     *
     * @param extraDamage         the damage the Focus adds to the hit; 0 is an ordinary hit
     * @param extraDurabilityLoss durability the weapon loses on top of normal wear
     */
    public record ChargedHit(float extraDamage, int extraDurabilityLoss) {}

    /**
     * The hit that spends Focus, for a fist or a weapon.
     * <p>
     * A fist gets no damage from it: the energy of a fist arrives a moment later as the second impact of
     * Divergent Fist ({@code combat/divergent/DivergentFistRules}), so that the punch and the energy are not both
     * paid out for the same Focus.
     * A weapon gets {@link WeaponTuning#efficiency} of {@link #chargedHitDamage} and wears faster; a weapon
     * that cannot wear pays nothing for it. The Focus is earned in the fight and has no
     * price, so that fell away.
     *
     * @param focus    the Focus the hit spends, 0 to 1
     * @param strength {@link #armorStrength} of the Sorcerer
     */
    public static ChargedHit chargedHit(float focus, float strength, Carrier carrier, CeTuning tuning, WeaponTuning weapon) {
        float spent = clamp01(focus);
        if (carrier == Carrier.FIST || spent <= 0.0F) {
            return new ChargedHit(0.0F, 0);
        }
        float weaponDamage = chargedHitDamage(focus, strength, tuning) * clamp01(weapon.efficiency());
        int wear = carrier == Carrier.WEAPON ? Math.max(0, weapon.extraDurabilityLoss()) : 0;
        return new ChargedHit(weaponDamage, wear);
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
