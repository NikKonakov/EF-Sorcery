package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/** Looks for the two methods {@code SkillEditScreenMixin} names, for the reason given in {@link ClientAnimatorMixinTest}. */
class SkillEditScreenMixinTest {

    @Test
    void theMethodsTheMixinNamesExistInEpicFight() throws Exception {
        // "false": load the classes without running them, there is no game here.
        ClassLoader loader = getClass().getClassLoader();
        Class<?> screen = Class.forName("yesman.epicfight.client.gui.screen.SkillEditScreen", false, loader);
        Class<?> graphics = Class.forName("net.minecraft.client.gui.GuiGraphics", false, loader);
        assertEquals(void.class, screen.getDeclaredMethod("render", graphics, int.class, int.class, float.class).getReturnType());
        assertEquals(void.class, screen.getDeclaredMethod("refreshEquipSkillButtonStates").getReturnType());
    }

    @Test
    void theMixinIsListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        assertTrue(client > 0 && json.indexOf("\"client.SkillEditScreenMixin\"") > client,
            "SkillEditScreenMixin must stand in the list \"client\": a dedicated server has no screens");
    }
}
