package com.sorcery.epicfightsorcery.testui;

import java.util.ArrayList;
import java.util.List;

/**
 * What the test panel shows, as plain data with no Minecraft in it: groups of "name: value"
 * rows. The server fills it ({@code TestPanelData}), a packet carries it and the client draws
 * it, so the client never works a value out by itself and the list of values is in one place.
 * <p>
 * The test UI is a tool for the author while the mod is being built (his request of
 * 2026-12-21). It only reads the mod's values. No rule of the mod depends on anything in this
 * package, and nothing of it is built or sent for a player whose debug mode is off.
 */
public final class TestPanel {
    private TestPanel() {}

    /** A packet never carries more groups than this; the rest is cut off. */
    public static final int MAX_SECTIONS = 16;
    /** Nor more rows in one group. */
    public static final int MAX_ROWS = 16;
    /** Nor a longer name or value. A longer text is cut and ends in "...". */
    public static final int MAX_TEXT = 96;

    /** One line of the panel: what the value is and the value, both as text. */
    public record Row(String label, String value) {
        public Row {
            label = clean(label);
            value = clean(value);
        }
    }

    /** A group of rows under a title, for example "Focus". */
    public record Section(String title, List<Row> rows) {
        public Section {
            title = clean(title);
            rows = rows == null ? List.of() : List.copyOf(rows.size() > MAX_ROWS ? rows.subList(0, MAX_ROWS) : rows);
        }
    }

    /**
     * Everything the panel shows at one moment.
     *
     * @param on       false = debug mode is off for this player and the client draws no panel
     * @param sections the groups, in the order they are drawn
     */
    public record Snapshot(boolean on, List<Section> sections) {
        /** Debug mode off: nothing to draw. Also what a client has before the first packet. */
        public static final Snapshot OFF = new Snapshot(false, List.of());

        public Snapshot {
            sections = sections == null ? List.of()
                : List.copyOf(sections.size() > MAX_SECTIONS ? sections.subList(0, MAX_SECTIONS) : sections);
        }

        /** How many rows all groups have together. */
        public int rowCount() {
            int rows = 0;
            for (Section section : sections) {
                rows += section.rows().size();
            }
            return rows;
        }
    }

    /** Collects rows group by group; the server-side code reads better with it. */
    public static final class Builder {
        private final List<Section> sections = new ArrayList<>();
        private String title;
        private List<Row> rows;

        /** Starts a new group. */
        public Builder section(String newTitle) {
            close();
            title = newTitle;
            rows = new ArrayList<>();
            return this;
        }

        /** Adds a row to the group that was started last. Without a group it is dropped. */
        public Builder row(String label, String value) {
            if (rows != null) {
                rows.add(new Row(label, value));
            }
            return this;
        }

        public Snapshot build() {
            close();
            return new Snapshot(true, sections);
        }

        private void close() {
            // A group with no rows would be a title over nothing.
            if (rows != null && !rows.isEmpty()) {
                sections.add(new Section(title, rows));
            }
            rows = null;
        }
    }

    /** No null, no line breaks, not longer than {@link #MAX_TEXT}. */
    static String clean(String text) {
        if (text == null) {
            return "";
        }
        String oneLine = text.replace('\n', ' ').replace('\r', ' ');
        return oneLine.length() > MAX_TEXT ? oneLine.substring(0, MAX_TEXT - 3) + "..." : oneLine;
    }
}
