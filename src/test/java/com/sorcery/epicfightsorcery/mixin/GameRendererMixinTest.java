package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * {@code GameRendererMixin} and {@code CameraInvoker} are woven in only when a game window starts, which no check on GitHub does, and
 * the first is allowed to fail there in silence. So this test looks for what they hang on in the Minecraft the mod is built against.
 */
class GameRendererMixinTest {

    private static final String CAMERA = "net/minecraft/client/Camera";
    private static final String SETUP = "(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/world/entity/Entity;ZZF)V";

    private static ClassNode read(String name) throws Exception {
        try (InputStream file = GameRendererMixinTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            ClassNode node = new ClassNode();
            new ClassReader(file).accept(node, ClassReader.SKIP_DEBUG);
            return node;
        }
    }

    @Test
    void theCameraGetsItsPlaceOnceInEveryPicture() throws Exception {
        ClassNode renderer = read("net/minecraft/client/renderer/GameRenderer");
        assertTrue(renderer.fields.stream().anyMatch(field -> field.name.equals("mainCamera") && field.desc.equals("L" + CAMERA + ";")));
        var methods = renderer.methods.stream().filter(method -> method.name.equals("renderLevel")).toList();
        assertEquals(1, methods.size());
        assertEquals("(Lnet/minecraft/client/DeltaTracker;)V", methods.getFirst().desc);
        int[] setups = {0};
        methods.getFirst().instructions.forEach(instruction -> setups[0] += instruction instanceof MethodInsnNode call
            && call.owner.equals(CAMERA) && call.name.equals("setup") && call.desc.equals(SETUP) ? 1 : 0);
        assertEquals(1, setups[0]);
    }

    @Test
    void theCameraCanBeMoved() throws Exception {
        assertTrue(read(CAMERA).methods.stream().anyMatch(method -> method.name.equals("setPosition")
            && method.desc.equals("(Lnet/minecraft/world/phys/Vec3;)V")));
    }

    @Test
    void bothAreListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        for (String mixin : List.of("GameRendererMixin", "CameraInvoker")) {
            assertTrue(client > 0 && json.indexOf("\"client." + mixin + "\"") > client, mixin + " must stand in the list \"client\": a dedicated server has no camera");
        }
    }
}
