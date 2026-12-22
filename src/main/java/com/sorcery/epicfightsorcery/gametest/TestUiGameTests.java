package com.sorcery.epicfightsorcery.gametest;

import com.mojang.authlib.GameProfile;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.testui.TestUi;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/**
 * GameTests of the test UI. They run inside the real dedicated server of the "server-start"
 * check, like the ones in {@link SorceryGameTests}, which explains how such a test works.
 * <p>
 * They prove what a unit test cannot: that the panel's rows can be built from a real player in
 * a running server, with the loaded config and Epic Fight's own player object, and that the
 * debug mode switch is kept on the player. They do not prove how the panel looks, that it can
 * be dragged or that its place is kept; those need a game window and are the author's check.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "testuigametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class TestUiGameTests {

    private TestUiGameTests() {
    }

    /** A stand-in player with fresh Sorcery data, as in {@link FightRulesGameTests}. */
    private static ServerPlayer testPlayer(GameTestHelper helper, String name) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(),
            new GameProfile(UUID.nameUUIDFromBytes(name.getBytes(StandardCharsets.UTF_8)), name));
        SorceryPlayers.get(player).reset();
        return player;
    }

    private static List<String> titles(TestPanel.Snapshot snapshot) {
        List<String> titles = new ArrayList<>();
        for (TestPanel.Section section : snapshot.sections()) {
            titles.add(section.title());
        }
        return titles;
    }

    private static String value(TestPanel.Snapshot snapshot, String title, String label) {
        for (TestPanel.Section section : snapshot.sections()) {
            if (section.title().equals(title)) {
                for (TestPanel.Row row : section.rows()) {
                    if (row.label().equals(label)) {
                        return row.value();
                    }
                }
            }
        }
        return null;
    }

    /**
     * The panel's rows for a real player: a Human gets the groups that apply to everyone, a
     * Sorcerer also the cursed energy groups, and the values are the player's own.
     */
    @GameTest(template = "empty")
    public static void thePanelShowsTheValuesTheModTracksForAPlayer(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-test-panel");
        SorceryData data = SorceryPlayers.get(player);

        TestPanel.Snapshot human = TestPanelSources.snapshot(player);
        helper.assertTrue(human.on(), "a built panel is not marked as on");
        List<String> humanTitles = titles(human);
        helper.assertTrue(humanTitles.contains("Player") && humanTitles.contains("Epic Fight") && humanTitles.contains("Last hit"),
            "a Human's panel lacks a group everyone has: " + humanTitles);
        helper.assertTrue(!humanTitles.contains("Cursed energy") && !humanTitles.contains("Hidden meters"),
            "a Human's panel has cursed energy groups: " + humanTitles);
        helper.assertTrue("none yet".equals(value(human, "Last hit", "Hit")), "a player who never hit anything has a last hit");
        helper.assertTrue("none yet".equals(value(human, "Last hit", "Hit taken")), "a player who was never hit has a last hit taken");
        helper.assertTrue(value(human, "Player", "Fights count here") != null, "the panel does not say whether fights count for this player");
        helper.assertTrue("off".equals(value(human, "Last hit", "Chat line per hit")), "the chat switch of /sorcery debug hits is not on the panel");
        helper.assertTrue(!humanTitles.contains("Test panel"), "a source of the panel failed; see the server log");

        data.awaken();
        data.setCursedEnergy(42.0F);
        data.setBuffer(0.5F);
        TestPanel.Snapshot sorcerer = TestPanelSources.snapshot(player);
        List<String> titles = titles(sorcerer);
        for (String expected : List.of("Player", "Cursed energy", "Buffer", "Last hit", "Epic Fight", "Guard", "Hidden meters")) {
            helper.assertTrue(titles.contains(expected), "a Sorcerer's panel lacks the group " + expected + ": " + titles);
        }
        helper.assertTrue(!titles.contains("Test panel"), "a source of the panel failed; see the server log");
        String ce = value(sorcerer, "Cursed energy", "CE");
        helper.assertTrue(ce != null && ce.startsWith("42.0 / "), "the CE row does not show the player's cursed energy: " + ce);
        helper.assertTrue("50%".equals(value(sorcerer, "Buffer", "Buffer")), "the Buffer row does not show the player's Buffer");
        helper.assertTrue("no".equals(value(sorcerer, "Cursed energy", "In combat")), "a player who fights nobody is shown in combat");
        helper.assertTrue(sorcerer.rowCount() >= 20, "the panel has only " + sorcerer.rowCount() + " rows");

        data.reset();
        helper.succeed();
    }

    /** A feature adds its own group with one registration, and a source that throws costs only its own group. */
    @GameTest(template = "empty")
    public static void aFeatureAddsItsOwnGroupAndABrokenOneDoesNotBreakThePanel(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-test-panel-sources");
        int before = TestPanelSources.count();
        // The two sources stay registered for the rest of this server run; they only answer for this stand-in player.
        TestPanelSources.register((who, panel) -> {
            if (who == player) {
                panel.section("From a test").row("Answer", "42");
            }
        });
        TestPanelSources.register((who, panel) -> {
            if (who == player) {
                throw new IllegalStateException("thrown on purpose by a GameTest of the test panel");
            }
        });
        helper.assertTrue(TestPanelSources.count() == before + 2, "the sources were not registered");

        TestPanel.Snapshot snapshot = TestPanelSources.snapshot(player);
        helper.assertTrue("42".equals(value(snapshot, "From a test", "Answer")), "the group a feature registered is not on the panel");
        helper.assertTrue(titles(snapshot).contains("Player"), "a broken source took the other groups with it");
        String failed = value(snapshot, "Test panel", "Sources that failed");
        helper.assertTrue(failed != null && failed.startsWith("1 "), "the panel does not say that one source failed: " + failed);
        helper.succeed();
    }

    /**
     * Debug mode starts on in this run, which is not a built jar, and the switch is kept on the
     * player. The stand-in player is no operator; in a run that is not a built jar the panel is
     * shown all the same, and switching debug mode off hides it.
     */
    @GameTest(template = "empty")
    public static void debugModeIsOneSwitchKeptOnThePlayer(GameTestHelper helper) {
        ServerPlayer player = testPlayer(helper, "sorcery-test-debug-mode");
        player.removeData(com.sorcery.epicfightsorcery.registry.SorceryAttachments.DEBUG_MODE);
        helper.assertTrue(TestUi.isOn(player), "debug mode does not start on in the development run");
        TestUi.setOn(player, false);
        helper.assertTrue(!TestUi.isOn(player), "debug mode did not switch off");
        TestUi.setOn(player, true);
        helper.assertTrue(TestUi.isOn(player), "debug mode did not switch on again");
        helper.assertTrue(TestUi.shows(player), "in a run that is not a built jar the panel needs no operator rights");
        TestUi.setOn(player, false);
        helper.assertTrue(!TestUi.shows(player), "the panel is shown with debug mode off");
        player.removeData(com.sorcery.epicfightsorcery.registry.SorceryAttachments.DEBUG_MODE);
        helper.succeed();
    }
}
