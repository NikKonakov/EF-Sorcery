package com.sorcery.epicfightsorcery.mixin;

import static com.sorcery.epicfightsorcery.mixin.CompiledMixins.code;
import static com.sorcery.epicfightsorcery.mixin.CompiledMixins.method;
import static com.sorcery.epicfightsorcery.mixin.CompiledMixins.mixin;
import static com.sorcery.epicfightsorcery.mixin.CompiledMixins.onMethod;
import static com.sorcery.epicfightsorcery.mixin.CompiledMixins.read;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * The mixins of the empty slot hang on methods that Minecraft and Epic Fight have for another reason. That the names fit is
 * proven by {@link MixinTargetsTest}; here is that these methods still do what the empty slot needs them for.
 */
class EmptySlotMixinsTest {
    private static String target(ClassNode mixin, String handler, String kind) {
        return (String) CompiledMixins.list(onMethod(mixin, handler, kind).get("method")).getFirst();
    }

    /** {@code GuiMixin} moves one picture of the hotbar, which it knows by its name. */
    @Test
    void theHotbarHasAPictureOfTheNameTheMixinLooksFor() {
        ClassNode gui = read("net/minecraft/client/gui/Gui");
        String frame = (String) mixin("client.GuiMixin").fields.stream().filter(field -> field.name.equals("SELECTION_FRAME")).findFirst().orElseThrow().value;
        assertTrue(code(method(gui, "<clinit>")).stream().anyMatch(instruction -> instruction instanceof LdcInsnNode text && frame.equals(text.cst)),
            "Minecraft has no picture " + frame);
    }

    /** {@code InventoryWheelMixin}. */
    @Test
    void theWheelTurnsThroughTheMethodTheMixinChanges() {
        String turn = target(mixin("client.InventoryWheelMixin"), "sorcery$throughTheEmptySlot", ".Inject");
        assertTrue(code(method(read("net/minecraft/client/MouseHandler"), "onScroll")).stream().anyMatch(instruction ->
            instruction instanceof MethodInsnNode call && call.owner.equals("net/minecraft/world/entity/player/Inventory") && call.name.equals(turn)),
            "the wheel does not call " + turn);
    }

    /** {@code LocalPlayerPatchMixin}: the hand has to change before the packet of the battle mode leaves. */
    @Test
    void battleModeIsSentFromTheMethodTheMixinComesFirstIn() {
        String begins = target(mixin("client.LocalPlayerPatchMixin"), "sorcery$fistsComeFirst", ".Inject");
        ClassNode patch = read("yesman/epicfight/client/world/capabilites/entitypatch/player/LocalPlayerPatch");
        assertTrue(code(method(patch, begins)).stream().anyMatch(instruction -> instruction instanceof TypeInsnNode made
            && made.desc.equals("yesman/epicfight/network/client/CPChangePlayerMode")), "the packet is not sent from " + begins);
    }

    /** {@code MultiPlayerGameModeInvoker}. */
    @Test
    void theInvokedMethodSendsTheSelectedSlot() {
        String sends = (String) onMethod(mixin("client.MultiPlayerGameModeInvoker"), "sorcery$sendSelectedSlot", ".Invoker").get("value");
        assertTrue(code(method(read("net/minecraft/client/multiplayer/MultiPlayerGameMode"), sends)).stream()
            .anyMatch(instruction -> instruction instanceof MethodInsnNode call && call.name.equals("<init>")
                && call.owner.equals("net/minecraft/network/protocol/game/ServerboundSetCarriedItemPacket")), sends + " sends something else");
    }
}
