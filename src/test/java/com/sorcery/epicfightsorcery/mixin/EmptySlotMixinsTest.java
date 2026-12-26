package com.sorcery.epicfightsorcery.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * The client mixins of the empty slot are woven in only when a game window starts, which no check
 * on GitHub does, and two of them are allowed to fail there in silence. So this test reads the
 * compiled Minecraft the mod is built against and looks for the very instructions they hang on.
 */
class EmptySlotMixinsTest {

    private static final String INVENTORY = "net/minecraft/world/entity/player/Inventory";

    private static ClassNode read(String name) throws Exception {
        try (InputStream file = EmptySlotMixinsTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            ClassNode node = new ClassNode();
            new ClassReader(file).accept(node, ClassReader.SKIP_DEBUG);
            return node;
        }
    }

    private static List<AbstractInsnNode> code(ClassNode owner, String method) {
        List<MethodNode> found = owner.methods.stream().filter(node -> node.name.equals(method)).toList();
        assertEquals(1, found.size(), owner.name + " has " + found.size() + " methods " + method);
        List<AbstractInsnNode> code = new ArrayList<>();
        found.getFirst().instructions.forEach(code::add);
        return code;
    }

    /** {@code MinecraftMixin}: the game writes the number of the selected slot in both methods. */
    @Test
    void theNumberKeysAndThePickKeyWriteTheSelectedSlot() throws Exception {
        ClassNode minecraft = read("net/minecraft/client/Minecraft");
        for (String method : List.of("handleKeybinds", "pickBlock")) {
            assertTrue(code(minecraft, method).stream().anyMatch(instruction -> instruction instanceof FieldInsnNode field
                && field.getOpcode() == Opcodes.PUTFIELD && field.owner.equals(INVENTORY) && field.name.equals("selected")
                && field.desc.equals("I")), method + " selects no slot");
        }
        assertEquals(181, Opcodes.PUTFIELD);
    }

    /** {@code GuiMixin}: the frame of the selected slot is a picture of this name, drawn with this call. */
    @Test
    void theHotbarDrawsItsFrameWithTheCallTheMixinChanges() throws Exception {
        ClassNode gui = read("net/minecraft/client/gui/Gui");
        assertTrue(code(gui, "renderItemHotbar").stream().anyMatch(instruction -> instruction instanceof MethodInsnNode call
            && call.owner.equals("net/minecraft/client/gui/GuiGraphics") && call.name.equals("blitSprite")
            && call.desc.equals("(Lnet/minecraft/resources/ResourceLocation;IIII)V")), "the hotbar is drawn in another way");
        assertTrue(code(gui, "<clinit>").stream().anyMatch(instruction -> instruction instanceof LdcInsnNode text
            && "hud/hotbar_selection".equals(text.cst)), "the frame's picture has another name");
    }

    /** {@code InventoryWheelMixin}. The methods of {@code InventoryMixin} are proven by the server that starts with them. */
    @Test
    void theWheelTurnsThroughSwapPaint() throws Exception {
        assertEquals("(D)V", read(INVENTORY).methods.stream().filter(node -> node.name.equals("swapPaint")).findFirst().orElseThrow().desc);
        assertTrue(code(read("net/minecraft/client/MouseHandler"), "onScroll").stream().anyMatch(instruction ->
            instruction instanceof MethodInsnNode call && call.owner.equals(INVENTORY) && call.name.equals("swapPaint")));
    }

    /**
     * {@code LocalPlayerPatchMixin}: the hand changes before Epic Fight sends the packet of the battle mode,
     * and an empty hand ends battle mode through this call.
     */
    @Test
    void epicFightSwitchesBattleModeWhereTheMixinWaits() throws Exception {
        String owner = "yesman/epicfight/client/world/capabilites/entitypatch/player/LocalPlayerPatch";
        ClassNode patch = read(owner);
        assertTrue(code(patch, "toEpicFightMode").stream().anyMatch(instruction -> instruction instanceof TypeInsnNode made
            && made.desc.equals("yesman/epicfight/network/client/CPChangePlayerMode")), "the packet is sent from another place");
        String capability = "Lyesman/epicfight/world/capabilities/item/CapabilityItem;";
        MethodNode held = patch.methods.stream()
            .filter(method -> method.name.equals("updateHeldItem") && method.desc.equals("(" + capability + capability + ")V")).findFirst().orElseThrow();
        int calls = 0;
        for (AbstractInsnNode instruction : held.instructions) {
            if (instruction instanceof MethodInsnNode call && call.owner.equals(owner) && call.name.equals("toVanillaMode") && call.desc.equals("(Z)V")) {
                calls++;
            }
        }
        assertEquals(1, calls, "battle mode ends in another way");
    }

    /** {@code MultiPlayerGameModeInvoker}. */
    @Test
    void theGameHasTheMethodThatSendsTheSelectedSlot() throws Exception {
        assertTrue(code(read("net/minecraft/client/multiplayer/MultiPlayerGameMode"), "ensureHasSentCarriedItem").stream()
            .anyMatch(instruction -> instruction instanceof MethodInsnNode call && call.name.equals("<init>")
                && call.owner.equals("net/minecraft/network/protocol/game/ServerboundSetCarriedItemPacket")));
    }

    @Test
    void theClientMixinsAreListedForTheClientOnly() throws Exception {
        String json = Files.readString(Path.of("src/main/resources/epicfight_sorcery.mixins.json"));
        int client = json.indexOf("\"client\": [");
        for (String mixin : List.of("MinecraftMixin", "GuiMixin", "InventoryWheelMixin", "MultiPlayerGameModeInvoker")) {
            assertTrue(client > 0 && json.indexOf("\"client." + mixin + "\"") > client, mixin + " must stand in the list \"client\"");
        }
        for (String mixin : List.of("InventoryMixin", "PlayerMixin")) {
            assertTrue(json.contains("\"" + mixin + "\"") && json.indexOf("\"" + mixin + "\"") < client, mixin + " must stand in the list for both sides");
        }
    }
}
