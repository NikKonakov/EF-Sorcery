package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * The client mixin of the hit-stop is woven in only when a game window starts, which no check on
 * GitHub does: with a wrong name the build and the server test would stay green and the author's
 * game would not start. This test looks at the class of Epic Fight the mod is built against.
 */
class ClientAnimatorMixinTest {

    @Test
    void theMethodTheMixinNamesExistsInEpicFight() throws Exception {
        // "false": load the class without running it, there is no game here.
        Class<?> animator = Class.forName("yesman.epicfight.api.client.animation.ClientAnimator", false,
            getClass().getClassLoader());
        Method getPose = animator.getDeclaredMethod("getPose", float.class);
        assertEquals("yesman.epicfight.api.animation.Pose", getPose.getReturnType().getName());
    }

    @Test
    void theMixinIsListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        assertTrue(client > 0 && json.indexOf("\"client.ClientAnimatorMixin\"") > client,
            "ClientAnimatorMixin must stand in the list \"client\": a dedicated server has no ClientAnimator");
    }
}
