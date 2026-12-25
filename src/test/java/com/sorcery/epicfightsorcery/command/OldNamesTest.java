package com.sorcery.epicfightsorcery.command;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** An old name of a {@code /sorcery} command is answered with the new one, and nothing else is touched. */
class OldNamesTest {

    private static void becomes(String old, String now) {
        assertEquals(Optional.of("The command has a new name: " + now), OldNames.answer(old, true));
    }

    @Test
    void anOldNameIsAnsweredWithTheNewLine() {
        becomes("sorcery melee todo", "/sorcery style powerhouse");
        becomes("sorcery melee divergent", "/sorcery style base");
        becomes("sorcery style divergent", "/sorcery style base");
        becomes("/sorcery energy focus 50 Nik", "/sorcery focus 50 Nik");
        becomes("sorcery feats grant ce_guard", "/sorcery trial ce_guard");
        becomes("sorcery debug dummy", "/sorcery dummy");
        becomes("sorcery debug dummy mortal", "/sorcery dummy mortal");
    }

    @Test
    void aNameThatIsGoneSaysWhereTheThingIsNow() {
        assertTrue(OldNames.answer("sorcery debug on", true).orElseThrow().startsWith("/sorcery debug "));
        assertTrue(OldNames.answer("sorcery feats revoke ce_guard", true).orElseThrow().contains("/sorcery stats reset"));
    }

    @Test
    void theNamesInUseAndOtherCommandsPassUntouched() {
        for (String line : new String[] {"sorcery", "sorcery style todo", "sorcery energy 42", "sorcery focus 50", "sorcery debug",
            "sorcery debug steps", "sorcery dummy cursed", "sorcery stats reset", "say sorcery melee todo", "sorcery meleeing"}) {
            assertEquals(Optional.empty(), OldNames.answer(line, true), line);
        }
    }

    /** The names of the styles in saves still work, without an answer. */
    @Test
    void aStylesNameInSavesIsReadAsTheOneThePlayerSees() {
        assertEquals("sorcery style brawler", OldNames.newStyle("sorcery style itadori"));
        assertEquals("/sorcery style trickster Nik", OldNames.newStyle("/sorcery style mahito Nik"));
        for (String line : new String[] {"sorcery style powerhouse", "sorcery style todos", "say sorcery style todo"}) {
            assertEquals(line, OldNames.newStyle(line));
        }
    }

    @Test
    void aBuiltJarNamesNoWordForTesting() {
        assertEquals(Optional.empty(), OldNames.answer("sorcery debug dummy", false));
        assertEquals(Optional.empty(), OldNames.answer("sorcery debug on", false));
        assertTrue(OldNames.answer("sorcery melee todo", false).isPresent());
    }
}
