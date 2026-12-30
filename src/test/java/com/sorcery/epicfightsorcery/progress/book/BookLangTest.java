package com.sorcery.epicfightsorcery.progress.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.AncientVows;
import java.util.Locale;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.progress.tree.TreeBranch;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import com.sorcery.epicfightsorcery.progress.tree.SkillTreeChanges;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.PointWell;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.client.book.BookTab;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.progress.feat.Feat;
import com.sorcery.epicfightsorcery.progress.feat.Feats;
import com.sorcery.epicfightsorcery.world.item.RelicOutcome;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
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
            keys.add(step.nameKey());
            keys.add(step.descriptionKey());
            if (step.hasGoal()) {
                keys.add(step.goalKey());
            }
        }
        for (Feat feat : Feats.ALL) {
            keys.add(feat.nameKey());
            keys.add(feat.descriptionKey());
        }
        for (TreeNode node : TrialsPageTest.everyNode()) {
            keys.addAll(Stream.of(node.step().nameKey(), node.step().goalKey(), node.opensKey(), node.pageKey())
                .filter(Objects::nonNull).toList());
        }
        for (String line : List.of("count", "all_done", "or_choose", "opens", "beyond")) {
            keys.add("book.epicfight_sorcery.trials." + line); // client/book/TrialsView and GoalTreeView
        }
        for (String line : List.of("count", "goal_and_count", "minutes", "kills_left", "kills_with_it")) {
            keys.add("book.epicfight_sorcery.style." + line); // client/book/StepHint and KillsLeftView
        }
        for (String line : List.of("here", "skills", "hold", "press", "then", "without")) {
            keys.add("book.epicfight_sorcery.energy." + line); // client/book/EnergyView
        }
        for (EnergySkill skill : EnergySkill.values()) {
            keys.add(BookText.skillKey(skill.id()));
            keys.add(BookText.skillHowKey(skill.id()));
        }
        keys.add("toast.epicfight_sorcery.feat");
        for (RelicOutcome outcome : RelicOutcome.values()) {
            keys.add(outcome.messageKey());
        }
        for (BookTab tab : BookTab.values()) {
            keys.add(tab.titleKey());
            keys.add(tab.titleKey() + ".hint");
        }
        keys.add("book.epicfight_sorcery.tab.tree");
        keys.add("book.epicfight_sorcery.tab.tree.hint");
        keys.addAll(treeKeys());
        for (FightingStyle style : FightingStyle.values()) {
            keys.add(BookText.nameKey(style));
            keys.add(BookText.descriptionKey(style));
            keys.add(BookText.weakKey(style));
            for (BookMove move : MovesPage.of(style)) {
                keys.add(move.nameKey());
                keys.add(move.descriptionKey());
                MovesPage.styleKey(style, move).ifPresent(keys::add);
                if (move.when() != BookMove.When.ALWAYS) {
                    keys.add(move.when().nameKey());
                    keys.add(move.when().aloneKey());
                }
            }
            for (GuideMove move : GuideMove.of(style, StyleStep.BLACK_FLASH, SpecialHit::breaksBlockByDefault)) {
                keys.add(move.whenKey(true));
                keys.add(move.whenKey(false));
            }
        }
        for (String text : List.of("hit", "special", "hold", "keys", "bare", "battle", "when", "side_or_dodge", "this_style", "attacks", "wind_up",
                "hands_full", "empty_slot", "empty_slot_in_battle", "sort", "focus", "focus.impact", "focus.hold", "focus.press", "focus.on", "press", "press.slow", "flash", "flash.desc", "flash.focus", "flash.hook", "flash.rush", "flash.stance")) {
            keys.add("book.epicfight_sorcery.moves." + text); // client/book/MovesView and MoveOrderMenu
        }
        keys.add("book.epicfight_sorcery.moves.in_the_zone");
        Arrays.stream(SpecialMove.values()).filter(SpecialMove::hasAFormInTheZone).forEach(move -> keys.add("book.epicfight_sorcery.moves.zone." + move.id()));
        for (MoveOrder order : MoveOrder.values()) {
            keys.add(order.nameKey());
        }
        for (MoveTrait trait : MoveTrait.values()) {
            keys.add(trait.nameKey());
            keys.add(trait.descriptionKey());
        }
        keys.add("book.epicfight_sorcery.style.view.steps");
        keys.add("book.epicfight_sorcery.style.view.moves");
        keys.add("book.epicfight_sorcery.style.view.styles");
        for (String line : List.of("about.block", "about.dash", "choose", "change", "later")) {
            keys.add("book.epicfight_sorcery.styles." + line); // client/book/StylePanel and SorceryBookScreen
        }
        for (String text : List.of("title", "title.change", "calls", "click", "bar.hit", "bar.reach", "bar.crowds", "back", "yes", "first", "free",
                "cost", "closed", "price.none", "price.one", "price.many", "ask.keep", "ask.take", "ask.cost")) {
            keys.add("book.epicfight_sorcery.styles." + text);
        }
        keys.add("message.epicfight_sorcery.style.no_relic");
        keys.add("message.epicfight_sorcery.style.in_a_fight");
        keys.add("item.epicfight_sorcery.cursed_relic.tooltip");
        keys.add("book.epicfight_sorcery.path.hint");
        keys.add("book.epicfight_sorcery.path.mark.selected");
        keys.add("book.epicfight_sorcery.sorcerer_only");
        keys.add("book.epicfight_sorcery.sorcerer_only.chosen");

        JsonObject lang = lang();
        for (String key : keys) {
            assertTrue(lang.has(key) && !lang.get(key).getAsString().isBlank(), "en_us.json has no text for '" + key + "'");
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

    /** The author's wish: a trial must not be mistaken for a step or a stage. */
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

    /** The ??? step has a name and a line for whoever has it. How it is earned stands nowhere: no goal, and no deed on the Trials page. */
    @Test
    void noTextSaysHowTheUnknownStepIsEarned() throws IOException {
        List<BookStep> unknown = StylePage.LADDER.stream().filter(BookStep::nameless).toList();
        assertEquals(1, unknown.size());
        assertFalse(unknown.getFirst().hasGoal());
        JsonObject lang = lang();
        assertFalse(lang.has(BookText.deedKey(unknown.getFirst())));
        Set<String> goals = new HashSet<>();
        lang.keySet().stream().filter(key -> key.startsWith("book.epicfight_sorcery.style_goal.")).forEach(goals::add);
        assertEquals(StylePage.LADDER.stream().filter(BookStep::hasGoal).map(BookStep::goalKey).collect(Collectors.toSet()), goals);
    }

    /** What client/book/TreeView says. A node or variation without code has its name, because the page shows the nodes and will show the rest. */
    private static List<String> treeKeys() {
        String texts = "tree.epicfight_sorcery.";
        List<String> keys = new ArrayList<>();
        for (String line : List.of("title", "variation", "variation.none", "variation.how", "first_free", "confirm", "confirm.levels", "reset", "vow", "vow.none", "vow.where", "vow.how")) {
            keys.add(texts + line);
        }
        Arrays.stream(TreeBranch.values()).forEach(branch -> keys.add(texts + "branch." + branch.id()));
        for (SkillNode node : SkillNode.values()) {
            keys.add(texts + "node." + node.id());
            keys.add(texts + "node." + node.id() + ".desc");
        }
        Arrays.stream(SkillVariation.values()).filter(SkillVariation::isBuilt).forEach(one -> {
            keys.add(texts + "variation." + one.id());
            keys.add(texts + "variation." + one.id() + ".desc");
        });
        Arrays.stream(PointWell.Refusal.values()).forEach(one -> keys.add(texts + "refusal." + one.name().toLowerCase(Locale.ROOT)));
        Arrays.stream(SkillTreeChanges.Answer.values()).filter(one -> one != SkillTreeChanges.Answer.OK && one != SkillTreeChanges.Answer.NOTHING_NEW)
            .forEach(one -> keys.add(texts + "answer." + one.name().toLowerCase(Locale.ROOT)));
        Arrays.stream(AncientVows.Answer.values()).filter(one -> one != AncientVows.Answer.OK && one != AncientVows.Answer.NOTHING_NEW)
            .forEach(one -> keys.add(texts + "vow.answer." + one.name().toLowerCase(Locale.ROOT)));
        return keys;
    }

    /** The names and texts of the vows, on their scrolls and in the book, and what a scroll says when it is read. */
    @Test
    void everyVowAndEveryScrollHasItsTexts() throws IOException {
        JsonObject lang = lang();
        for (AncientVow vow : AncientVow.values()) {
            for (String end : List.of("", ".gift", ".sacrifice")) {
                assertTrue(lang.has(vow.nameKey() + end), vow.nameKey() + end);
            }
            assertTrue(lang.has("item.epicfight_sorcery.scroll_of_" + vow.id()), vow.id());
        }
        for (String line : List.of("how", "no_sorcerer", "known", "kept", "learned")) {
            assertTrue(lang.has("item.epicfight_sorcery.vow_scroll." + line), line);
        }
    }
}
