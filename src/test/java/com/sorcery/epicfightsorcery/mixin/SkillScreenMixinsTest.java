package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * The mixins that close a slot and a row of Epic Fight's skill screen, and the icon of a weapon's
 * skill in the fight, are woven in only when a game window starts, which no check on GitHub does. This test looks for the names they use in the Epic
 * Fight the mod is built against.
 */
class SkillScreenMixinsTest {

    private static final String SCREEN = "yesman.epicfight.client.gui.screen.SkillEditScreen";

    private static Class<?> load(String name) throws ClassNotFoundException {
        // "false": load the class without running it, there is no game here.
        return Class.forName(name, false, SkillScreenMixinsTest.class.getClassLoader());
    }

    @Test
    void theNamesTheMixinsUseExistInEpicFight() throws Exception {
        assertButton(load(SCREEN + "$SlotButton"), "skillContainer", "yesman.epicfight.skill.SkillContainer");
        assertButton(load(SCREEN + "$EquipSkillButton"), "skill", "yesman.epicfight.skill.Skill");
        assertTrue(Modifier.isPublic(load(SCREEN).getDeclaredField("EMPTY_SKILL_SLOT_ICON").getModifiers()));
    }

    @Test
    void theNamesOfTheIconInTheFightExistInEpicFight() throws Exception {
        Class<?> gui = load("yesman.epicfight.client.gui.BattleModeGui");
        assertEquals(void.class, gui.getDeclaredMethod("renderWeaponInnateSkill", load("net.minecraft.client.gui.GuiGraphics"),
            load("net.minecraft.client.DeltaTracker")).getReturnType());
        assertEquals(float.class, gui.getDeclaredMethod("getSliding", float.class).getReturnType());
        assertEquals("yesman.epicfight.api.utils.math.Vec2i",
            load("yesman.epicfight.config.ClientConfig").getDeclaredMethod("getWeaponInnatePosition").getReturnType().getName());
    }

    private static void assertButton(Class<?> button, String field, String type) throws Exception {
        assertEquals("net.minecraft.client.gui.components.Button", button.getSuperclass().getName());
        assertEquals(type, button.getDeclaredField(field).getType().getName());
        assertEquals(void.class, button.getDeclaredMethod("renderWidget", load("net.minecraft.client.gui.GuiGraphics"),
            int.class, int.class, float.class).getReturnType());
        // The mixins add these two. If Epic Fight had them as well, theirs would be lost.
        assertTrue(Arrays.stream(button.getDeclaredMethods())
            .noneMatch(method -> method.getName().equals("onPress") || method.getName().equals("isValidClickButton")));
    }

    @Test
    void theMixinsAreListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        for (String mixin : new String[] {"SkillSlotButtonMixin", "SkillRowButtonMixin", "BattleModeGuiMixin"}) {
            assertTrue(client > 0 && json.indexOf("\"client." + mixin + "\"") > client,
                mixin + " must stand in the list \"client\": a dedicated server has no screens");
        }
    }
}
