package com.sorcery.epicfightsorcery.client.dig;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;

/**
 * What can be checked of {@code mixin/client/LocalPlayerPatchMixin} without a game window. A mixin
 * names its target method as text, so the compiler does not notice when an Epic Fight update
 * renames it; the switch would silently do nothing. No check on GitHub starts a game client, so
 * this test asks Epic Fight's own jar.
 */
class LocalPlayerPatchMixinTest {

    @Test
    void epicFightStillHasTheMethodTheMixinChanges() throws NoSuchMethodException {
        assertEquals(boolean.class, LocalPlayerPatch.class.getDeclaredMethod("canPlayAttackAnimation").getReturnType());
    }

    /** Under "mixins" a dedicated server would load it too, and crash on the client-only class. */
    @Test
    void theMixinIsListedForTheClientOnly() throws IOException {
        JsonObject config;
        try (InputStream file = getClass().getResourceAsStream("/epicfight_sorcery.mixins.json")) {
            assertNotNull(file, "epicfight_sorcery.mixins.json is not on the classpath");
            config = JsonParser.parseReader(new InputStreamReader(file, StandardCharsets.UTF_8)).getAsJsonObject();
        }
        assertTrue(config.getAsJsonArray("client").toString().contains("\"client.LocalPlayerPatchMixin\""));
        assertFalse(config.getAsJsonArray("mixins").toString().contains("LocalPlayerPatchMixin"));
    }
}
