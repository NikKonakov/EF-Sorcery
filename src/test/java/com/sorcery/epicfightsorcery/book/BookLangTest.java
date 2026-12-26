package com.sorcery.epicfightsorcery.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.data.CeStep;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPath;
import com.sorcery.epicfightsorcery.data.TechniqueStage;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.feat.Feats;
import com.sorcery.epicfightsorcery.item.RelicOutcome;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Every text key the code builds from an id must exist in the English lang file. A missing key
 * does not break the build; the game just shows the raw key, so this test is the only guard.
 */
class BookLangTest {

    private static JsonObject lang() throws IOException {
        try (InputStream in = BookLangTest.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json")) {
            assertNotNull(in, "en_us.json is not on the test classpath");
            try (Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        }
    }

    @Test
    void everyKeyBuiltFromAnIdHasAText() throws IOException {
        List<String> keys = new ArrayList<>();
        for (SorceryPath path : SorceryPath.values()) {
            keys.add(BookText.nameKey(path));
            keys.add(BookText.descriptionKey(path));
        }
        for (CeStep step : CeStep.values()) {
            keys.add(BookText.nameKey(step));
            keys.add(BookText.descriptionKey(step));
        }
        for (CeStep step : EnergyPage.BUILT) {
            keys.add(BookText.goalKey(step));
        }
        for (TechniqueStage stage : TechniqueStage.values()) {
            keys.add(BookText.nameKey(stage));
            keys.add(BookText.descriptionKey(stage));
        }
        for (TechniqueStats.Stat stat : TechniqueStats.DIVERGENT_FIST) {
            keys.add(stat.nameKey());
        }
        for (BookStep step : StylePage.LADDER) {
            // The ??? step has no name and no goal, and so no text that could give one away.
            if (!step.nameless()) {
                keys.add(step.nameKey());
                keys.add(step.descriptionKey());
            }
            if (step.hasGoal()) {
                keys.add(step.goalKey());
            }
        }
        for (Feat feat : Feats.ALL) {
            keys.add(feat.nameKey());
            keys.add(feat.descriptionKey());
        }
        for (TreeNode node : TrialsPageTest.everyNode()) {
            keys.addAll(Stream.of(node.step().nameKey(), node.step().goalKey(), node.branchKey(), node.opensKey(), node.pageKey())
                .filter(Objects::nonNull).toList());
        }
        for (String line : List.of("count", "next", "next_counted", "all_done", "or_choose", "opens", "beyond")) {
            keys.add("book.epicfight_sorcery.trials." + line); // client/book/TrialsView and GoalTreeView
        }
        for (String line : List.of("count", "goal_and_count", "minutes", "kills_left", "kills_with_it")) {
            keys.add("book.epicfight_sorcery.style." + line); // client/book/StepHint and KillsLeftView
        }
        keys.add("toast.epicfight_sorcery.feat");
        for (RelicOutcome outcome : RelicOutcome.values()) {
            keys.add(outcome.messageKey());
        }
        for (String tab : List.of("path", "ce", "style", "feats")) {
            // The same keys client/book/BookTab builds. That class is client code, so it is not used here.
            keys.add("book.epicfight_sorcery.tab." + tab);
            keys.add("book.epicfight_sorcery.tab." + tab + ".hint");
        }
        for (FightingStyle style : FightingStyle.values()) {
            keys.add(BookText.nameKey(style));
            keys.add(BookText.descriptionKey(style));
            keys.add(BookText.weakKey(style));
            keys.add(MovesPage.noteKey(style));
            for (BookMove move : MovesPage.of(style)) {
                keys.add(move.nameKey());
                keys.add(move.descriptionKey());
                MovesPage.styleKey(style, move).ifPresent(keys::add);
                keys.add(move.group().nameKey());
                if (move.group().special()) {
                    keys.add(move.group().ruleKey());
                }
                keys.add(move.press().sentenceKey());
                if (move.when() != BookMove.When.ALWAYS) {
                    keys.add(move.when().nameKey());
                    keys.add(move.when().sentenceKey());
                }
                if (move.press() != BookMove.Press.TAP) {
                    keys.add(move.press().nameKey());
                }
            }
        }
        for (String text : List.of("at.leap", "at.hit_too", "leaps_behind", "tab.hits_and_guard", "tab.specials")) {
            keys.add("book.epicfight_sorcery.moves." + text); // client/book/MovesView
        }
        // A special on a key of its own is pressed and not held (client/book/KeySign).
        keys.add(BookMove.Press.TAP.sentenceKey());
        keys.add("book.epicfight_sorcery.style.view.steps");
        keys.add("book.epicfight_sorcery.style.view.moves");
        keys.add("book.epicfight_sorcery.style.view.styles");
        keys.add("book.epicfight_sorcery.style.this_style"); // client/book/MovesView
        for (String line : List.of("arrows", "beats", "known_for", "about", "about.block", "about.dash", "choose", "change", "later")) {
            keys.add("book.epicfight_sorcery.styles." + line); // client/book/StylesView and SorceryBookScreen
        }
        for (String text : List.of("title", "title.change", "calls", "click", "bar.damage", "bar.reach", "bar.crowds", "back", "yes", "first", "free",
                "cost", "closed", "price.none", "price.one", "price.many", "ask.keep", "ask.take", "ask.cost")) {
            keys.add("book.epicfight_sorcery.styles." + text);
        }
        keys.add("message.epicfight_sorcery.style.no_relic");
        keys.add("message.epicfight_sorcery.style.in_a_fight");
        keys.add("item.epicfight_sorcery.cursed_relic.tooltip");
        keys.add("book.epicfight_sorcery.style.title");
        keys.add("book.epicfight_sorcery.style.steps_note");
        keys.add("book.epicfight_sorcery.style.moves_note");
        keys.add("book.epicfight_sorcery.sorcerer_only");
        keys.add("book.epicfight_sorcery.sorcerer_only.chosen");

        JsonObject lang = lang();
        for (String key : keys) {
            assertTrue(lang.has(key), "en_us.json has no text for '" + key + "'");
        }
    }

    /** The hint of the next step as a player reads it, built the way the game fills in the %s. */
    @Test
    void theNextGoalReadsLikeAQuest() throws IOException {
        JsonObject lang = lang();
        StepNode next = StylePage.nodes(new StyleProgress(0, 0, 5, 0, 60, false, false)).get(1);

        String count = String.format(lang.get("book.epicfight_sorcery.style.count").getAsString(), next.count(), next.goal());
        String goal = String.format(lang.get("book.epicfight_sorcery.style.goal_and_count").getAsString(),
            lang.get(next.goalKey()).getAsString(), count);
        String minutes = String.format(lang.get("book.epicfight_sorcery.style.minutes").getAsString(),
            next.minutes(), next.minutesGoal());

        assertEquals("Kills by the second impact: 0 of 5", goal);
        assertEquals("Or minutes in real fights: 0 of 60", minutes);
    }

    /** Until Dec 24 the page said "Divergent Fist" whatever style the player had chosen. */
    @Test
    void theStylePageNamesTheChosenStyle() throws IOException {
        JsonObject lang = lang();
        Map<FightingStyle, String> titles = Map.of(
            FightingStyle.DIVERGENT, "Style: Base", FightingStyle.STEP_IN, "Style: Brawler",
            FightingStyle.BRACED, "Style: Powerhouse", FightingStyle.FOLDING, "Style: Trickster");
        assertEquals(FightingStyle.values().length, titles.size());
        SorceryData data = new SorceryData();
        for (Map.Entry<FightingStyle, String> title : titles.entrySet()) {
            data.setFightingStyle(title.getKey());
            BookState book = BookState.fromView(data.toView());
            assertEquals(title.getValue(), String.format(lang.get("book.epicfight_sorcery.style.title").getAsString(),
                lang.get("book.epicfight_sorcery.tab.style").getAsString(),
                lang.get(BookText.nameKey(book.fightingStyle())).getAsString()));
        }
    }

    /** The author's wish of 2026-12-22: a trial must not be mistaken for a step or a stage. */
    @Test
    void noTrialIsNamedLikeAStepOrAStage() throws IOException {
        JsonObject lang = lang();
        Set<String> taken = new HashSet<>();
        for (BookStep step : StylePage.LADDER) {
            if (!step.nameless()) {
                taken.add(lang.get(step.nameKey()).getAsString());
            }
        }
        for (CeStep step : CeStep.values()) {
            taken.add(lang.get(BookText.nameKey(step)).getAsString());
        }
        for (TechniqueStage stage : TechniqueStage.values()) {
            taken.add(lang.get(BookText.nameKey(stage)).getAsString());
        }
        Set<String> names = new HashSet<>();
        for (TreeNode node : TrialsPageTest.everyNode()) {
            if (!node.step().nameHidden()) {
                String name = lang.get(node.step().nameKey()).getAsString();
                assertFalse(taken.contains(name), name + " is also a step or a stage");
                names.add(name);
            }
        }
        assertEquals(Set.of("Cursed Meal", "Back from the Brink", "Chosen Path", "Second Knock", "No Reply", "Untouched",
            "Unbroken"), names);
    }

    @Test
    void theUnknownStepHasNoTexts() throws IOException {
        for (String key : lang().keySet()) {
            assertFalse(key.contains("nameless"), key + " would tell what is behind the ??? step");
        }
    }
}
