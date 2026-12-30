package com.sorcery.epicfightsorcery.combat.cooldown;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** The one list of everything that rests: no rest of the settings is forgotten in it, and what runs out by itself is no news. */
class CooldownTest {

    /** How a setting is called that lets something wait. */
    private static final Pattern A_REST = Pattern.compile("(?i)(rest(Seconds|Times)|(dash|dodge)BackAfterSeconds)$|cooldown\\.[a-z]+Seconds$");

    /** The end of a setting's key, and what of the list it belongs to. */
    private static final Map<String, Cooldown> ON_THE_LIST = Map.ofEntries(
        Map.entry("outburstRestSeconds", Cooldown.OUTBURST),
        Map.entry("zoneRestSeconds", Cooldown.OUTBURST),
        Map.entry("instantPulseRestSeconds", Cooldown.OUTBURST),
        Map.entry("blastEscapeRestSeconds", Cooldown.BREAK_FREE),
        Map.entry("breakFreeRestSeconds", Cooldown.BREAK_FREE),
        Map.entry("cursedRunRestSeconds", Cooldown.CURSED_SPRINT),
        Map.entry("borrowedTimeRestSeconds", Cooldown.BORROWED_TIME),
        Map.entry("wardingRingRestSeconds", Cooldown.WARDING_RING),
        Map.entry("energySurgeRestSeconds", Cooldown.ENERGY_SURGE),
        Map.entry("cursedPresenceRestSeconds", Cooldown.CURSED_PRESENCE),
        Map.entry("cursedShroudRestSeconds", Cooldown.CURSED_SHROUD),
        Map.entry("afterimageFeintRestSeconds", Cooldown.AFTERIMAGE_FEINT),
        Map.entry("dashBackAfterSeconds", Cooldown.DASH),
        Map.entry("dodgeBackAfterSeconds", Cooldown.DODGES),
        Map.entry("dodgeRestTimes", Cooldown.DODGES));

    /** Not on it, and why. */
    private static final Map<String, String> RULES_OF_THE_FIGHT = Map.of(
        "guard.parry.restSeconds", "the time between two tries of a parry: without it whoever hammers the key parries everything",
        "style.todo.shoveRestSeconds", "how soon the same enemy can be shoved again: it belongs to the enemy and not to the move");

    private static List<String> rests() {
        return SorceryConfig.all().stream().map(SorceryConfig::keyOf).filter(key -> A_REST.matcher(key).find()).toList();
    }

    private static Optional<Cooldown> listed(String key) {
        return key.startsWith("special.cooldown.") ? Optional.of(Cooldown.SPECIALS) : Optional.ofNullable(ON_THE_LIST.get(key.substring(key.lastIndexOf('.') + 1)));
    }

    /** Whoever adds a skill with a rest reads here that the list, the icons and "No cooldowns" want to know of it. */
    @Test
    void everyRestOfTheSettingsIsOnTheListOrIsNamedAsARuleOfTheFight() {
        List<String> forgotten = rests().stream().filter(key -> listed(key).isEmpty() && !RULES_OF_THE_FIGHT.containsKey(key)).toList();
        assertTrue(forgotten.isEmpty(), "add these to combat/cooldown/Cooldown, or here with the reason why not: " + forgotten);
    }

    @Test
    void nothingIsNamedHereThatIsGone() {
        List<String> rests = rests();
        Set<Cooldown> found = EnumSet.noneOf(Cooldown.class);
        rests.forEach(key -> listed(key).ifPresent(found::add));
        assertEquals(EnumSet.allOf(Cooldown.class), found, "each of the list has a setting");
        assertTrue(rests.containsAll(RULES_OF_THE_FIGHT.keySet()), "of " + rests);
    }

    @Test
    void whatRunsOutByItselfIsOverForBothSides() {
        Map<Cooldown, Rest> told = new LinkedHashMap<>();
        told.put(Cooldown.CURSED_SPRINT, new Rest(100, 260));
        told.put(Cooldown.BREAK_FREE, new Rest(100, 700));
        assertEquals(told, Cooldowns.stillGoOn(told, 259));
        assertEquals(Map.of(Cooldown.BREAK_FREE, new Rest(100, 700)), Cooldowns.stillGoOn(told, 260));
        assertEquals(Map.of(), Cooldowns.stillGoOn(told, 700));
    }
}
