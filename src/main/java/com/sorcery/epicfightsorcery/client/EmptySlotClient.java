package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.hud.EmptySlotCell;
import com.sorcery.epicfightsorcery.client.ui.UiKeys;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotPayload;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotRules;
import com.sorcery.epicfightsorcery.mixin.client.MultiPlayerGameModeInvoker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;
import yesman.epicfight.client.events.engine.ControlEngine;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

/**
 * How a player gets into the empty slot and out of it ({@link EmptySlot}): with the key 0, the
 * mouse wheel, the number keys and the pick key. The empty slot is chosen here at once and the
 * server is told; it says no only to somebody who may not have the slot.
 * <p>
 * While its cell is hidden with F7, the wheel passes it by and the key says why it does nothing.
 * <p>
 * Like the hotbar itself, it cannot be reached while Epic Fight locks the held item, which it does
 * during a blow.
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class EmptySlotClient {

    /**
     * Default: 0, the key right of the 9. Vanilla, Epic Fight and the addons in docs/agents/checks.md
     * (section 2) leave it free.
     */
    public static final KeyMapping KEY = new KeyMapping("key.epicfight_sorcery.empty_slot",
        KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_0, "key.categories.epicfight_sorcery");

    /** What a server knows of a new player entity: it has an ordinary slot in the hand. */
    private static final EmptySlotPayload NOTHING = new EmptySlotPayload(false, false);
    /** What the server knows of the choice, and for which player entity it knows it. */
    private static EmptySlotPayload told = NOTHING;
    private static LocalPlayer toldFor;

    public EmptySlotClient(IEventBus modEventBus) {
        modEventBus.addListener(EmptySlotClient::registerKeys);
        NeoForge.EVENT_BUS.addListener(EmptySlotClient::onClientTick);
        EmptySlotCell.register();
    }

    private static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(KEY);
    }

    /** Is there an empty slot beside this player's hotbar? */
    public static boolean isThere() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && EmptySlot.isAllowed(player);
    }

    /** Can the player get into it? Not while it is hidden with F7. */
    public static boolean isReachable() {
        return isThere() && !EmptySlotCell.isHidden();
    }

    /** Is the empty slot the player's choice right now? */
    public static boolean isChosen() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && EmptySlot.isChosen(player);
    }

    /** Before the game looks at the number keys: of two keys pressed in one tick the number key counts. */
    private static void onClientTick(ClientTickEvent.Pre event) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Every press is taken off the key's count, also one that may do nothing: it must not work later.
        while (KEY.consumeClick()) {
            if (player != null && isThere() && !isItemLocked()) {
                if (EmptySlotCell.isHidden()) {
                    player.displayClientMessage(Component.translatable("message.epicfight_sorcery.empty_slot_hidden",
                        UiKeys.ARRANGE.getTranslatedKeyMessage()), true);
                } else {
                    choose(player, false);
                }
            }
        }
        if (player != null && isChosen() && EmptySlotCell.isHidden() && !isItemLocked()) {
            // Hidden just now, on F7: the item beside it comes back into the hand, with its frame.
            EmptySlot.leave(player);
        }
        if (player != null) {
            FistsInBattle.tick(player);
            // Whatever ended the choice, a pick in creative mode or another mod: the server learns it here at the latest.
            tellServer(player);
        } else {
            // No world: whoever was in the last one would keep all of it in memory.
            toldFor = null;
            FistsInBattle.forget();
        }
    }

    /**
     * The same rule Epic Fight has for the number keys. Its lock for a pressed attack or block ends by itself,
     * but only in battle mode; outside it, where it holds no number key, it would stay for good.
     */
    static boolean isItemLocked() {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null) {
            return false;
        }
        return patch.isEpicFightMode() ? ControlEngine.getInstance().isSwitchOrDropBlocked() : !patch.getEntityState().canSwitchHoldingItem();
    }

    /**
     * The wheel was turned by one slot.
     *
     * @param direction above 0 goes to the left, below 0 to the right
     * @return true when this was a step into the empty slot or out of it, and the game has nothing left to do
     */
    public static boolean turn(Inventory inventory, double direction) {
        LocalPlayer player = Minecraft.getInstance().player;
        // Epic Fight stops the wheel in the same method; which of the two is asked first is not fixed.
        if (player == null || inventory != player.getInventory() || ControlEngine.isHotbarCyclingDisabled()) {
            return false;
        }
        boolean chosen = EmptySlot.isChosen(player);
        // A hidden slot is passed by: the hand would be empty and no frame on the screen would say why.
        if (!chosen && !isReachable()) {
            return false;
        }
        int slots = Inventory.getSelectionSize();
        return switch (EmptySlotRules.turn(chosen, inventory.selected, direction, slots)) {
            case LEFT_TO_THE_GAME -> false;
            case TO_EMPTY -> choose(player, false);
            case TO_FIRST -> select(player, 0);
            case TO_LAST -> select(player, slots - 1);
        };
    }

    /** A number key or the pick key has just selected a slot, maybe the one that was selected all the time. */
    public static void onSlotSelected() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player != null) {
            select(player, player.getInventory().selected);
        }
    }

    /**
     * @param forBattle true when battle mode does it and not the player ({@link FistsInBattle})
     * @return false when it cannot be chosen: a mod with a longer hotbar may have a slot selected that the server would not take
     */
    static boolean choose(LocalPlayer player, boolean forBattle) {
        if (EmptySlot.isChosen(player)) {
            // The key pressed once more changes nothing, not even who chose it.
            return true;
        }
        if (!Inventory.isHotbarSlot(player.getInventory().selected)) {
            return false;
        }
        EmptySlot.choose(player, forBattle);
        tellServer(player);
        return true;
    }

    static boolean select(LocalPlayer player, int slot) {
        player.getInventory().selected = slot;
        EmptySlot.leave(player);
        tellServer(player);
        return true;
    }

    /**
     * Tells the server the choice, if that is news. Minecraft sends the number of the selected slot
     * only once a tick; it goes out first here, because the choice belongs to that slot.
     */
    private static void tellServer(LocalPlayer player) {
        EmptySlotPayload state = EmptySlot.stateOf(player);
        if (player != toldFor) {
            // A new player entity, after a death or in another dimension: the choice starts anew.
            toldFor = player;
            told = NOTHING;
        }
        MultiPlayerGameMode gameMode = Minecraft.getInstance().gameMode;
        if (!state.equals(told) && gameMode != null) {
            told = state;
            ((MultiPlayerGameModeInvoker) gameMode).sorcery$sendSelectedSlot();
            PacketDistributor.sendToServer(state);
        }
    }
}
