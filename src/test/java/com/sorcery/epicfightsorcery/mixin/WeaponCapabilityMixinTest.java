package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;

/** {@code WeaponCapabilityMixin} names two methods of Epic Fight and what they are asked with. */
class WeaponCapabilityMixinTest {

    private static final String PATCH = "Lyesman/epicfight/world/capabilities/entitypatch/";

    @Test
    void epicFightAsksAWeaponForItsHitsAndForItsStance() throws Exception {
        ClassNode weapon = new ClassNode();
        try (InputStream file = WeaponCapabilityMixinTest.class.getClassLoader()
                .getResourceAsStream("yesman/epicfight/world/capabilities/item/WeaponCapability.class")) {
            new ClassReader(file).accept(weapon, ClassReader.SKIP_CODE);
        }
        List<String> methods = weapon.methods.stream().map(method -> method.name + method.desc).toList();
        assertTrue(methods.contains("getAutoAttackMotion(" + PATCH + "player/PlayerPatch;)Ljava/util/List;"), "found: " + methods);
        assertTrue(methods.contains("getLivingMotionModifier(" + PATCH + "LivingEntityPatch;Lnet/minecraft/world/InteractionHand;)Ljava/util/Map;"), "found: " + methods);
    }
}
