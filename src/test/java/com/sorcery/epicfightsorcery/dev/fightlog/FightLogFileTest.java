package com.sorcery.epicfightsorcery.dev.fightlog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The fight log's file gets every line and never grows past its limit. */
class FightLogFileTest {

    @Test
    void everyLineIsInTheFileInOrder(@TempDir Path folder) throws IOException {
        // The folder does not exist yet: the log makes it.
        FightLogFile log = new FightLogFile(folder.resolve("logs").resolve("fight.log"), FightLogFile.LIMIT_BYTES);
        log.append("first");
        log.append("second");
        assertEquals(List.of("first", "second"), Files.readAllLines(log.file()));
        assertFalse(Files.exists(log.older()));
    }

    @Test
    void aFullFileIsKeptOnceAndANewOneStarts(@TempDir Path folder) throws IOException {
        // Room for two lines of ten letters with their line ends, not for three.
        long limit = 2L * ("0123456789" + System.lineSeparator()).length();
        FightLogFile log = new FightLogFile(folder.resolve("fight.log"), limit);
        log.append("aaaaaaaaaa");
        log.append("bbbbbbbbbb");
        log.append("cccccccccc");
        assertEquals(List.of("cccccccccc"), Files.readAllLines(log.file()));
        assertEquals(List.of("aaaaaaaaaa", "bbbbbbbbbb"), Files.readAllLines(log.older()));

        // The next full file replaces the kept one: never more than two files.
        log.append("dddddddddd");
        log.append("eeeeeeeeee");
        assertEquals(List.of("eeeeeeeeee"), Files.readAllLines(log.file()));
        assertEquals(List.of("cccccccccc", "dddddddddd"), Files.readAllLines(log.older()));
        try (var files = Files.list(folder)) {
            assertEquals(2L, files.count());
        }
        assertTrue(Files.size(log.file()) <= limit);
    }
}
