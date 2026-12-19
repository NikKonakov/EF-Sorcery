package com.sorcery.epicfightsorcery;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * "The server decides, the client draws" (AGENTS.md): client-only classes are used only inside
 * the {@code client} package, so a dedicated server never loads them. A server that loads a
 * client class crashes at start-up, and a single-player test never shows it.
 * <p>
 * This test reads the source files as text. It catches an import of a client-only class, or of
 * one of this mod's own client classes, in a file outside {@code client/}.
 */
class ClientSeparationTest {

    /** The mod's sources, relative to the project folder that Gradle runs the tests in. */
    private static final Path SOURCES = Path.of("src", "main", "java", "com", "sorcery", "epicfightsorcery");

    private static final List<String> CLIENT_ONLY = List.of(
        "import net.minecraft.client.",
        "import net.neoforged.neoforge.client.",
        "import yesman.epicfight.client.",
        "import yesman.epicfight.api.client.",
        "import com.mojang.blaze3d.",
        "import com.sorcery.epicfightsorcery.client.");

    @Test
    void onlyTheClientPackageUsesClientClasses() throws IOException {
        assertTrue(Files.isDirectory(SOURCES), "sources not found at " + SOURCES.toAbsolutePath());
        Path clientPackage = SOURCES.resolve("client");

        List<String> problems = new ArrayList<>();
        try (Stream<Path> files = Files.walk(SOURCES)) {
            for (Path file : (Iterable<Path>) files::iterator) {
                if (!file.toString().endsWith(".java") || file.startsWith(clientPackage)) {
                    continue;
                }
                for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                    for (String clientOnly : CLIENT_ONLY) {
                        if (line.startsWith(clientOnly)) {
                            problems.add(SOURCES.relativize(file) + ": " + line.trim());
                        }
                    }
                }
            }
        }

        assertTrue(problems.isEmpty(), "client-only classes used outside the client package:\n"
            + String.join("\n", problems));
    }
}
