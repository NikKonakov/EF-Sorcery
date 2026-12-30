package com.sorcery.epicfightsorcery.dev.testui;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import javax.annotation.Nullable;

/**
 * What the test panel shows, as plain data with no Minecraft in it: groups of "name: value"
 * rows. The server fills it ({@link TestPanelSources}), a packet carries it and the client draws
 * it, so the client never works a value out by itself and the list of values is in one place.
 * <p>
 * The test UI is a tool for the author while the mod is being built.
 * It only reads the mod's values. No rule of the mod depends on anything in this
 * package, and no row is built or sent for a player whose debug mode is off.
 */
public final class TestPanel {
    private TestPanel() {}

    /**
     * The sources may add this many groups together; more are cut off, and the panel says how
     * many. The panel's own group of notes ({@link #NOTES_TITLE}) comes on top, so a packet
     * carries at most {@link #MAX_SECTIONS_IN_PACKET}.
     */
    public static final int MAX_SECTIONS = 24;
    public static final int MAX_SECTIONS_IN_PACKET = MAX_SECTIONS + 1;
    /** Nor more rows in one group. */
    public static final int MAX_ROWS = 16;
    /** The title of the group in which the panel reports on itself: what was cut, which source failed. */
    public static final String NOTES_TITLE = "Test panel";
    /** Nor a longer name or value. A longer text is cut and ends in "...". */
    public static final int MAX_TEXT = 96;

    /** The title of the one group the short view has. */
    public static final String SHORT_TITLE = "Fight";

    /**
     * One line of the panel: what the value is and the value, both as text.
     *
     * @param fight true for a row that matters while fighting; the panel's short view shows
     *              only these ({@link Snapshot#shortView})
     */
    public record Row(String label, String value, boolean fight) {
        public Row {
            label = clean(label);
            value = clean(value);
        }

        /** A row that the short view leaves out. */
        public Row(String label, String value) {
            this(label, value, false);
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
     * @param switches which switches for testing are on
     * @param changed  which of them are not as usual for this player
     * @param formsOff which forms of the specials the tester has taken away ({@code combat/special/SpecialForms}), by their words
     * @param enemy    what the window "Enemy" shows, or null while it is switched off
     */
    public record Snapshot(boolean on, List<Section> sections, Set<TestSwitch> switches, Set<TestSwitch> changed, List<String> formsOff,
            @Nullable EnemyState enemy) {
        /** Debug mode off: nothing to draw. Also what a client has before the first packet. */
        public static final Snapshot OFF = new Snapshot(false, List.of(), Set.of());

        public Snapshot(boolean on, List<Section> sections, Set<TestSwitch> switches) {
            this(on, sections, switches, Set.of(), List.of(), null);
        }

        public Snapshot {
            switches = Set.copyOf(switches);
            changed = Set.copyOf(changed);
            formsOff = List.copyOf(formsOff);
            sections = sections == null ? List.of()
                : List.copyOf(sections.size() > MAX_SECTIONS_IN_PACKET ? sections.subList(0, MAX_SECTIONS_IN_PACKET) : sections);
        }

        /**
         * The short view of the panel (a way to shorten
         * it): one group with the rows marked as mattering in a fight, in their order, and
         * nothing else. A panel with no such row says so in one line, so the short view is
         * never an empty frame.
         */
        public Snapshot shortView() {
            if (!on) {
                return this;
            }
            List<Row> rows = new ArrayList<>();
            for (Section section : sections) {
                for (Row row : section.rows()) {
                    if (row.fight() && rows.size() < MAX_ROWS) {
                        rows.add(row);
                    }
                }
            }
            if (rows.isEmpty()) {
                rows.add(new Row("Short view", "no fight values yet"));
            }
            return new Snapshot(true, List.of(new Section(SHORT_TITLE, rows)), switches, changed, formsOff, enemy);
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

    /**
     * Collects rows group by group; the server-side code reads better with it.
     * <p>
     * Nothing is cut in silence. A group past {@link #MAX_SECTIONS}, a row past
     * {@link #MAX_ROWS} and a row added before any group are counted, and {@link #build} says
     * so in the panel's own group of notes, where {@link #note} lines go too.
     */
    public static final class Builder {
        private final List<Section> sections = new ArrayList<>();
        private final List<Row> notes = new ArrayList<>();
        private String title;
        private List<Row> rows;
        private int groupsCut;
        private int rowsCut;
        private Set<TestSwitch> switches = Set.of();
        private Set<TestSwitch> changed = Set.of();
        private List<String> formsOff = List.of();
        private EnemyState enemy;

        /** Starts a new group. */
        public Builder section(String newTitle) {
            close();
            title = newTitle;
            rows = new ArrayList<>();
            return this;
        }

        /** Adds a row to the group that was started last. Without a group, or in a full group, it is cut and counted. */
        public Builder row(String label, String value) {
            return add(new Row(label, value, false));
        }

        /**
         * The same for a row that matters while fighting: the panel's short view shows these
         * rows and no others. Keep them few: the short view is meant to be about six lines.
         */
        public Builder fightRow(String label, String value) {
            return add(new Row(label, value, true));
        }

        private Builder add(Row row) {
            if (rows != null && rows.size() < MAX_ROWS) {
                rows.add(row);
            } else {
                rowsCut++;
            }
            return this;
        }

        /**
         * Ends the group in progress. {@link TestPanelSources} calls it after every source, so
         * a row that a source adds before starting a group of its own cannot land in the group
         * of the source before it.
         */
        public Builder endGroup() {
            close();
            return this;
        }

        /** A line of the panel about itself, shown in its own group at the end. */
        public Builder note(String label, String value) {
            notes.add(new Row(label, value));
            return this;
        }

        /** Which switches for testing are on, see {@link Snapshot#switches}. */
        Builder switches(Set<TestSwitch> on) {
            switches = on;
            return this;
        }

        /** Which switches are not as usual, see {@link Snapshot#changed}. */
        Builder changed(Set<TestSwitch> notUsual) {
            changed = notUsual;
            return this;
        }

        /** Which forms of the specials are taken away, see {@link Snapshot#formsOff}. */
        Builder formsOff(List<String> words) {
            formsOff = words;
            return this;
        }

        /** What the window "Enemy" shows, see {@link Snapshot#enemy}. */
        Builder enemy(@Nullable EnemyState seen) {
            enemy = seen;
            return this;
        }

        public Snapshot build() {
            close();
            List<Section> all = new ArrayList<>(sections);
            List<Row> own = new ArrayList<>(notes);
            if (groupsCut > 0) {
                own.add(new Row("Groups cut off", groupsCut + " (the panel holds " + MAX_SECTIONS + ")"));
            }
            if (rowsCut > 0) {
                own.add(new Row("Rows cut off", rowsCut + " (a group holds " + MAX_ROWS + ", and a row needs a group)"));
            }
            if (!own.isEmpty()) {
                all.add(new Section(NOTES_TITLE, own));
            }
            return new Snapshot(true, all, switches, changed, formsOff, enemy);
        }

        private void close() {
            // A group with no rows would be a title over nothing.
            if (rows != null && !rows.isEmpty()) {
                if (sections.size() < MAX_SECTIONS) {
                    sections.add(new Section(title, rows));
                } else {
                    groupsCut++;
                }
            }
            rows = null;
        }
    }

    /**
     * A share between 0 and 1 as a whole percentage, by the rule the Focus bar uses
     * ({@code client/hud/CeHudLayout}), so that the panel and the bar never disagree and two rows
     * never round the same value differently: any amount shows at least 1, and only a full one
     * shows 100.
     */
    public static String percent(float share) {
        if (!(share > 0.0F)) {
            return "0%";
        }
        if (share >= 1.0F) {
            return "100%";
        }
        return Math.max(1, Math.min(99, (int) Math.floor(share * 100.0F))) + "%";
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
