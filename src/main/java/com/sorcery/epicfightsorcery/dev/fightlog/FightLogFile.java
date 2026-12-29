package com.sorcery.epicfightsorcery.dev.fightlog;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * The fight log's file: every line of the log with its details, for reading after the fight.
 * <p>
 * It has a size limit. A line that would take the file over the limit starts a new file, and
 * the full one is kept beside it under the same name with ".1" at the end, replacing the one
 * kept before. So the log never takes more than twice the limit on disk, and the last lines
 * before a problem are never lost to a clean-up.
 * <p>
 * Plain Java with no Minecraft import, so {@code FightLogFileTest} can write to a temporary
 * folder. Every line is written at once and the file is closed again: this is a tool for a
 * tester, a few lines per second at most, and a line must be in the file even if the game
 * stops right after it.
 */
public final class FightLogFile {

    /** Tunes the size limit of one file: 1 MiB, some ten thousand lines. */
    public static final long LIMIT_BYTES = 1024L * 1024L;

    private final Path file;
    private final long limitBytes;

    /**
     * @param file       where the log is written; its folder is made when missing
     * @param limitBytes the size one file may reach
     */
    public FightLogFile(Path file, long limitBytes) {
        this.file = file;
        this.limitBytes = limitBytes;
    }

    /** The file the lines go to. */
    public Path file() {
        return file;
    }

    /** Where a full file is kept: the same name with ".1" at the end. */
    public Path older() {
        return file.resolveSibling(file.getFileName() + ".1");
    }

    /** Writes one line at the end of the file, starting a new file first when this one is full. */
    public synchronized void append(String line) throws IOException {
        byte[] bytes = (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8);
        Path folder = file.toAbsolutePath().getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        if (Files.exists(file) && Files.size(file) + bytes.length > limitBytes) {
            Files.move(file, older(), StandardCopyOption.REPLACE_EXISTING);
        }
        Files.write(file, bytes, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }
}
