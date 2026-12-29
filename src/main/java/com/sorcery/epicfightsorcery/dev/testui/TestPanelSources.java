package com.sorcery.epicfightsorcery.dev.testui;

import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;

/**
 * The list of everything that writes rows into the test panel.
 * <p>
 * <b>A feature that tracks a value adds it here, with one line.</b> It writes a method that
 * takes a player and the panel and adds a group of rows, and registers it once when the mod
 * starts:
 * <pre>{@code
 * TestPanelSources.register((player, panel) -> panel
 *     .section("Zone")
 *     .row("Seconds left", String.valueOf(seconds(player))));
 * }</pre>
 * The groups appear in the order they were registered. The feature's own code does not change:
 * a source only reads. That is the rule of the test UI: no rule of the mod depends on it.
 */
public final class TestPanelSources {
    private TestPanelSources() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** Writes one or more groups of rows about a player into the panel. Runs on the server thread. */
    @FunctionalInterface
    public interface Source {
        void fill(ServerPlayer player, TestPanel.Builder panel);
    }

    /** Sources are registered while mods load, possibly from several threads, and read on the server thread. */
    private static final List<Source> SOURCES = new CopyOnWriteArrayList<>();

    /** Sources whose failure is in the log already. The panel is built several times a second, so each is logged once. */
    private static final Set<Source> REPORTED = ConcurrentHashMap.newKeySet();

    /** Adds a source. Call it once, when the mod starts. */
    public static void register(Source source) {
        if (source != null) {
            SOURCES.add(source);
        }
    }

    /** How many sources there are, for tests. */
    public static int count() {
        return SOURCES.size();
    }

    /**
     * Everything the panel shows about this player right now.
     * <p>
     * A source that throws is skipped, counted in a row of its own and written to the log once. A mistake
     * in one feature's rows must cost that group, not the panel and never the server tick.
     */
    public static TestPanel.Snapshot snapshot(ServerPlayer player) {
        TestPanel.Builder panel = new TestPanel.Builder();
        int broken = 0;
        for (Source source : SOURCES) {
            try {
                source.fill(player, panel);
            } catch (RuntimeException e) {
                broken++;
                if (REPORTED.add(source)) {
                    LOGGER.warn("A source of the Sorcery test panel failed. It is tried again every time; this is logged once", e);
                }
            }
            // The next source starts with no group open, so its rows cannot join this one's group.
            panel.endGroup();
        }
        if (broken > 0) {
            panel.note("Sources that failed", broken + " (see the game log)");
        }
        return panel.switches(TestSwitch.allOf(player)).changed(TestSwitch.changedOf(player)).formsOff(SpecialForms.wordsOff(player))
            .enemy(EnemyWatch.seenBy(player)).build();
    }
}
