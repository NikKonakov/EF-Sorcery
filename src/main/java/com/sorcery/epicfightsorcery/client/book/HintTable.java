package com.sorcery.epicfightsorcery.client.book;

import java.util.Arrays;
import java.util.List;

/**
 * What a hint says, as a small table: a label for each case and a few words about it (the author, Dec 26: "take out as much as you
 * can"). A move has a row only for what is special about it.
 * <p>
 * In {@code en_us.json} it is one text, "Hit|throws the enemy;Miss|you roll on": the rows stand between semicolons, and a bar
 * parts the label from the words. No Minecraft classes, so that {@code HintTableTest} reads every such text.
 */
record HintTable(List<Row> rows) {

    static final String ROW_END = ";";
    static final String LABEL_END = "|";

    record Row(String label, String words) {
    }

    /** True for a text that is written as a table, and not as a sentence. */
    static boolean isTable(String text) {
        return text.contains(LABEL_END);
    }

    static HintTable of(String text) {
        return new HintTable(Arrays.stream(text.split(ROW_END)).map(HintTable::row).toList());
    }

    private static Row row(String text) {
        int bar = text.indexOf(LABEL_END);
        return bar < 0 ? new Row("", text) : new Row(text.substring(0, bar), text.substring(bar + 1));
    }
}
