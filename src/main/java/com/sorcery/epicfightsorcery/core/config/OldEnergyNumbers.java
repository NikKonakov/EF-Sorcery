package com.sorcery.epicfightsorcery.core.config;

import com.electronwill.nightconfig.core.Config;
import java.util.Map;
import java.util.Set;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Turns the cursed energy numbers of an older config file into what the file holds now. They changed their meaning and not
 * only their place: a price was a share of the bar and is points, the reserve was points and is a share, and the size of
 * the bar belongs to the profile. So each of them has a new key, and what somebody has set himself is worked out for it.
 * An old start value is left behind: nobody chose it, and the new one is meant to follow. {@link OldConfigKeys} calls this
 * before NeoForge takes the old keys out of the file.
 */
final class OldEnergyNumbers {
    private OldEnergyNumbers() {}

    private static final String POINTS = "Points";
    private static final String SHARE = "Share";
    private static final double CAPACITY_BEFORE = 100.0;
    /** The stamina of a player without any bonus: the old price of a block was "a full energy bar for a full stamina bar". */
    private static final double FULL_STAMINA = 15.0;

    private static final String SKILLS = "energySkills.";
    private static final String RUBBLE = SKILLS + "rubble.rubblePrice";
    private static final String CHUNK = SKILLS + "rubble.rubbleChunkPrice";
    private static final String CHUNK_TIMES = CHUNK + "Times";
    private static final double CHUNK_TIMES_BEFORE = 1.5;

    /** What each price started at, by the last word of its key. Breaking free has had two. */
    static final Map<String, Set<Double>> PRICES_BEFORE = Map.ofEntries(
        Map.entry("outburstPrice", Set.of(0.45)),
        Map.entry("thornsPrice", Set.of(0.03)),
        Map.entry("storedPulsePrice", Set.of(0.05)),
        Map.entry("shockSlowPrice", Set.of(0.03)),
        Map.entry("breakFreePrice", Set.of(0.3, 0.33)),
        Map.entry("quickLegsPrice", Set.of(0.15)),
        Map.entry("quickLegsDodgePrice", Set.of(0.1)),
        Map.entry("redirectPrice", Set.of(0.25)),
        Map.entry("ricochetPrice", Set.of(0.1)),
        Map.entry("piercePrice", Set.of(0.01)),
        Map.entry("crushingTouchPrice", Set.of(0.12)),
        Map.entry("phantomReachPrice", Set.of(0.06)),
        Map.entry("implosionPrice", Set.of(0.45)),
        Map.entry("instantPulsePrice", Set.of(0.45)),
        Map.entry("blastEscapePrice", Set.of(0.3)),
        Map.entry("phantomSlipPrice", Set.of(0.3)),
        Map.entry("rubblePrice", Set.of(0.33)),
        Map.entry("reboundPrice", Set.of(0.2)),
        Map.entry("phantomWallPrice", Set.of(0.25)),
        Map.entry("wallCrushPrice", Set.of(0.3)),
        Map.entry("borrowedTimePrice", Set.of(0.1)),
        Map.entry("debtorsFuryPrice", Set.of(0.2)),
        Map.entry("wardingRingPrice", Set.of(0.3)),
        Map.entry("cursedJumpPrice", Set.of(0.25)),
        Map.entry("airPushPrice", Set.of(0.1)));

    /** @return how many values were written anew */
    static int bringOver(Config file) {
        double capacity = number(file, "ce.capacity", CAPACITY_BEFORE);
        int moved = 0;
        if (capacity != CAPACITY_BEFORE) {
            for (BalanceProfile profile : BalanceProfile.values()) {
                moved += put(file, "profile." + profile.id() + "." + ProfileNumber.CE_CAPACITY.path(), capacity);
            }
        }
        if (capacity > 0.0) {
            moved += shareInPlaceOfPoints(file, "ce.reserve", capacity);
            moved += shareInPlaceOfPoints(file, "ce.regenToReserve", capacity);
        }
        double block = number(file, "guard.energy.shareForFullStamina", 1.0);
        if (block != 1.0) {
            moved += put(file, SorceryConfig.keyOf(SorceryConfig.GUARD.energyPerStamina), block * capacity / FULL_STAMINA);
        }
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String now = SorceryConfig.keyOf(value);
            if (now.startsWith(SKILLS) && now.endsWith(POINTS)) {
                moved += price(file, now.substring(0, now.length() - POINTS.length()), capacity);
            }
        }
        return moved + chunk(file, capacity);
    }

    private static int shareInPlaceOfPoints(Config file, String old, double capacity) {
        return file.get(old) instanceof Number points ? put(file, old + SHARE, points.doubleValue() / capacity) : 0;
    }

    private static int price(Config file, String old, double capacity) {
        Set<Double> before = PRICES_BEFORE.get(old.substring(old.lastIndexOf('.') + 1));
        if (before == null || !(file.get(old) instanceof Number share) || before.contains(share.doubleValue())) {
            return 0;
        }
        return points(file, old, share.doubleValue() * capacity);
    }

    /** The big chunk was so many times the price of a block. */
    private static int chunk(Config file, double capacity) {
        double usual = PRICES_BEFORE.get("rubblePrice").iterator().next();
        double block = number(file, RUBBLE, usual);
        double times = number(file, CHUNK_TIMES, CHUNK_TIMES_BEFORE);
        return block == usual && times == CHUNK_TIMES_BEFORE ? 0 : points(file, CHUNK, block * times * capacity);
    }

    /** A price somebody has set himself was one number, so nothing comes on top of it. */
    private static int points(Config file, String price, double points) {
        int moved = put(file, price + POINTS, points);
        boolean hasShare = SorceryConfig.all().stream().anyMatch(value -> SorceryConfig.keyOf(value).equals(price + SHARE));
        return hasShare ? moved + put(file, price + SHARE, 0.0) : moved;
    }

    private static double number(Config file, String key, double usual) {
        return file.get(key) instanceof Number number ? number.doubleValue() : usual;
    }

    private static int put(Config file, String key, double value) {
        if (file.contains(key)) {
            return 0;
        }
        file.set(key, value);
        return 1;
    }
}
