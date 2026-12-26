package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * The mixin that keeps an early punch, and the block key apart from it, is woven in only when a game window starts, which no check on
 * GitHub does. This test looks for the names it uses in the Epic Fight the mod is built against.
 */
class ControlEngineMixinTest {

    @Test
    void theNamesTheMixinUsesExistInEpicFight() throws Exception {
        // "false": load the class without running it, there is no game here.
        Class<?> engine = Class.forName("yesman.epicfight.client.events.engine.ControlEngine", false, getClass().getClassLoader());
        assertEquals(int.class, engine.getDeclaredField("reserveCounter").getType());
        assertEquals("SkillSlot", engine.getDeclaredField("reservedOrHoldingSkillSlot").getType().getSimpleName());
        assertEquals("LocalPlayerPatch", engine.getDeclaredField("playerpatch").getType().getSimpleName());
        assertEquals("net.minecraft.client.KeyMapping", engine.getDeclaredField("currentHoldingKey").getType().getName());
        assertEquals(Set.class, engine.getDeclaredField("packetsToSend").getType());
        assertEquals(1, engine.getDeclaredConstructors().length);
        assertEquals(void.class, engine.getDeclaredMethod("handleEpicFightKeyMappings").getReturnType());
        assertTrue(Arrays.stream(engine.getDeclaredMethods()).anyMatch(method -> method.getName().equals("reserveKey")
            && method.getReturnType() == void.class && Arrays.stream(method.getParameterTypes()).map(Class::getName).toList()
                .equals(List.of("yesman.epicfight.skill.SkillSlot", "net.minecraft.client.KeyMapping"))));
    }

    @Test
    void theMixinIsListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        assertTrue(client > 0 && json.indexOf("\"client.ControlEngineMixin\"") > client,
            "ControlEngineMixin must stand in the list \"client\": a dedicated server has no ControlEngine");
    }
}
