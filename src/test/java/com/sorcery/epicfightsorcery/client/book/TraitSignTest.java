package com.sorcery.epicfightsorcery.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.progress.book.MoveTrait;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TraitSignTest {

    @Test
    void everyTraitHasASignOfItsOwn() {
        Set<String> seen = new HashSet<>();
        for (MoveTrait trait : MoveTrait.values()) {
            String[] rows = TraitSign.of(trait).rows();
            assertEquals(TraitSign.SIZE, rows.length, trait.name());
            assertTrue(Arrays.stream(rows).allMatch(row -> row.length() == TraitSign.SIZE && row.matches("[ #or]*")), trait.name());
            assertTrue(seen.add(String.join("\n", rows)), trait + " looks like another one");
        }
        assertEquals(MoveTrait.values().length, TraitSign.values().length);
    }
}
