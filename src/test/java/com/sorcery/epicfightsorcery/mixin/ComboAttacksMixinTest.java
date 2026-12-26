package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** {@code ComboAttacksMixin} answers two questions of Epic Fight anew, by their names alone. So each may be asked only once there. */
class ComboAttacksMixinTest {

    @Test
    void epicFightAsksOnceForTheFloorAndOnceForTheRun() throws Exception {
        ClassNode combo = new ClassNode();
        try (InputStream file = ComboAttacksMixinTest.class.getClassLoader()
                .getResourceAsStream("yesman/epicfight/skill/common/ComboAttacks.class")) {
            new ClassReader(file).accept(combo, ClassReader.SKIP_DEBUG);
        }
        List<String> asked = new ArrayList<>();
        combo.methods.stream().filter(method -> method.name.equals("executeOnServer")).forEach(method -> method.instructions.forEach(
            instruction -> {
                if (instruction instanceof MethodInsnNode call && call.desc.equals("()Z")) {
                    asked.add(call.name);
                }
            }));
        assertEquals(1, asked.stream().filter("onGround"::equals).count(), "asked: " + asked);
        assertEquals(1, asked.stream().filter("isSprinting"::equals).count(), "asked: " + asked);
    }
}
