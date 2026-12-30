package com.sorcery.epicfightsorcery.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.electronwill.nightconfig.core.CommentedConfig;
import com.electronwill.nightconfig.core.Config;
import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

/** What becomes of the cursed energy numbers of an older config file. */
class OldEnergyNumbersTest {
    private static final double CLOSE = 0.0001;

    private static double number(Config file, String key) {
        return ((Number) file.get(key)).doubleValue();
    }

    @Test
    void aPriceSomebodyHasSetIsKeptAsPointsWithNothingOnTop() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("energySkills.outburst.outburstPrice", 0.6);
        file.set("energySkills.thorns.thornsPrice", 0.05);
        assertEquals(3, OldEnergyNumbers.bringOver(file));
        SorceryConfig.SPEC.correct(file);
        assertEquals(60.0, number(file, "energySkills.outburst.outburstPricePoints"), CLOSE);
        assertEquals(0.0, number(file, "energySkills.outburst.outburstPriceShare"), CLOSE);
        assertEquals(5.0, number(file, "energySkills.thorns.thornsPricePoints"), CLOSE);
        assertFalse(file.contains("energySkills.outburst.outburstPrice"), "NeoForge left the old place in the file");
        assertEquals(0, OldEnergyNumbers.bringOver(file), "the next start finds nothing to do");
    }

    /** A file nobody touched holds every old start value, and gets every new one. */
    @Test
    void anOldStartPriceFollowsTheNewOne() {
        CommentedConfig file = CommentedConfig.inMemory();
        for (ModConfigSpec.ConfigValue<?> value : SorceryConfig.all()) {
            String now = SorceryConfig.keyOf(value);
            String word = now.substring(now.lastIndexOf('.') + 1).replaceAll("Points$", "");
            if (OldEnergyNumbers.PRICES_BEFORE.containsKey(word)) {
                file.set(now.replaceAll("Points$", ""), OldEnergyNumbers.PRICES_BEFORE.get(word).iterator().next());
            }
        }
        file.set("energySkills.rubble.rubbleChunkPriceTimes", 1.5);
        file.set("ce.capacity", 100.0);
        file.set("guard.energy.shareForFullStamina", 1.0);
        assertEquals(0, OldEnergyNumbers.bringOver(file));
        SorceryConfig.SPEC.correct(file);
        assertEquals(25.0, number(file, "energySkills.outburst.outburstPricePoints"), CLOSE);
        assertEquals(0.2, number(file, "energySkills.outburst.outburstPriceShare"), CLOSE);
        assertEquals(30.0, number(file, "energySkills.rubble.rubbleChunkPricePoints"), CLOSE);
        assertEquals(6.5, number(file, "guard.energy.pointsPerStamina"), CLOSE);
    }

    /** Every price that was a share once is still a price with a key of its own. A skill that came later never had one, and the big chunk was so many times a block. */
    @Test
    void everyOldPriceHasItsKeyStill() {
        List<String> prices = SorceryConfig.all().stream().map(SorceryConfig::keyOf).filter(key -> key.endsWith("PricePoints"))
            .map(key -> key.substring(key.lastIndexOf('.') + 1).replaceAll("Points$", "")).toList();
        assertEquals(List.of(), OldEnergyNumbers.PRICES_BEFORE.keySet().stream().filter(price -> !prices.contains(price)).toList());
    }

    @Test
    void anotherSizeOfTheBarGoesIntoEveryProfileAndCountsForTheRest() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("ce.capacity", 200.0);
        file.set("ce.reserve", 50.0);
        file.set("ce.regenToReserve", 4.0);
        file.set("energySkills.cursedJump.airPushPrice", 0.2);
        file.set("guard.energy.shareForFullStamina", 1.5);
        OldEnergyNumbers.bringOver(file);
        for (BalanceProfile profile : BalanceProfile.values()) {
            assertEquals(200.0, number(file, "profile." + profile.id() + ".economy.ceCapacity"), CLOSE);
        }
        assertEquals(0.25, number(file, "ce.reserveShare"), CLOSE);
        assertEquals(0.02, number(file, "ce.regenToReserveShare"), CLOSE);
        assertEquals(20.0, number(file, "guard.energy.pointsPerStamina"), CLOSE);
        assertEquals(40.0, number(file, "energySkills.cursedJump.airPushPricePoints"), CLOSE);
    }

    @Test
    void theBigChunkKeepsWhatItCost() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("energySkills.rubble.rubblePrice", 0.2);
        file.set("energySkills.rubble.rubbleChunkPriceTimes", 2.0);
        OldEnergyNumbers.bringOver(file);
        assertEquals(20.0, number(file, "energySkills.rubble.rubblePricePoints"), CLOSE);
        assertEquals(40.0, number(file, "energySkills.rubble.rubbleChunkPricePoints"), CLOSE);
        assertEquals(0.0, number(file, "energySkills.rubble.rubbleChunkPriceShare"), CLOSE);
    }

    @Test
    void aNumberAtItsNewPlaceIsNotOverwritten() {
        CommentedConfig file = CommentedConfig.inMemory();
        file.set("energySkills.cursedJump.airPushPrice", 0.2);
        file.set("energySkills.cursedJump.airPushPricePoints", 7.0);
        file.set("ce.reserve", 50.0);
        file.set("ce.reserveShare", 0.1);
        assertEquals(0, OldEnergyNumbers.bringOver(file));
        assertEquals(7.0, number(file, "energySkills.cursedJump.airPushPricePoints"), CLOSE);
        assertEquals(0.1, number(file, "ce.reserveShare"), CLOSE);
    }
}
