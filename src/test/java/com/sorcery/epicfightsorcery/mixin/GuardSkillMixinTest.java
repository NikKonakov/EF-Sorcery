package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** {@code GuardSkillMixin} keeps one flash of a block back. A second one would go on lying over the picture of the block. */
class GuardSkillMixinTest {

    @Test
    void epicFightSendsOneFlashForABlock() throws Exception {
        ClassNode guard = new ClassNode();
        try (InputStream file = GuardSkillMixinTest.class.getClassLoader().getResourceAsStream("yesman/epicfight/skill/guard/GuardSkill.class")) {
            new ClassReader(file).accept(guard, ClassReader.SKIP_DEBUG);
        }
        List<String> sent = new ArrayList<>();
        guard.methods.stream().filter(method -> method.name.equals("guard")).forEach(method -> method.instructions.forEach(instruction -> {
            if (instruction instanceof MethodInsnNode call && call.name.equals("spawnParticleWithArgument")) {
                sent.add(call.owner + call.desc);
            }
        }));
        assertEquals(List.of("yesman/epicfight/particle/HitParticleType(Lnet/minecraft/server/level/ServerLevel;Ljava/util/function/BiFunction;Ljava/util/function/BiFunction;"
            + "Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/Entity;)V"), sent);
    }
}
