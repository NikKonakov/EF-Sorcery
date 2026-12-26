package com.sorcery.epicfightsorcery.hotbar;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingSwapItemsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

/**
 * The empty slot: a tenth place right of a Sorcerer's hotbar that never holds an item, so that he
 * can fight with bare hands whatever he picks up (the author's request of Dec 25).
 * <p>
 * <b>It is not a slot of the inventory.</b> Minecraft and many mods use the number of the selected
 * slot to look into the inventory, and a tenth number would lead them to an item that is not in
 * the hand, or out of the list. So one of the nine real slots stays selected, and the inventory
 * only remembers that the hand is empty ({@link EmptySlotHolder}). The game, Epic Fight and this
 * mod all learn what is in the main hand from one method, {@code Inventory.getSelected}, and
 * {@code mixin/InventoryMixin} answers "nothing" there. Other players see an empty hand too,
 * because the server asks the same method before it tells them.
 * <p>
 * <b>Why nothing lands in it.</b> Loot, a picked block and the inventory screen only know real
 * slots. What puts an item straight into the hand (a command, an armor stand, another mod) gets a
 * hand for the rest of the tick, and then the item moves into the inventory, or onto the floor
 * when that is full. It is not moved at once, because Epic Fight lays the item of the off hand
 * into the main hand for the moment of an off-hand hit and takes it back; an item that had moved
 * on by then would be there twice.
 * <p>
 * The client chooses and the server checks: only a Sorcerer, and only while the config allows it.
 * Whoever stops being one gets his selected slot back.
 */
public final class EmptySlot {
    private EmptySlot() {}

    /** Called once from the mod constructor. */
    public static void register(IEventBus bus) {
        bus.addListener(EmptySlot::onPlayerTick);
        bus.addListener(EmptySlot::onSwapHands);
        // Last of all, so that a death another mod prevents moves nothing.
        bus.addListener(EventPriority.LOWEST, EmptySlot::onDeath);
        bus.addListener(EmptySlot::onLogout);
        bus.addListener(EmptySlot::onChangedDimension);
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playBidirectional(EmptySlotPayload.TYPE, EmptySlotPayload.STREAM_CODEC, EmptySlot::handle);
    }

    // =====================================================================
    // Questions, on both sides
    // =====================================================================

    /** True while the empty slot is this player's choice. Of another player a client does not know it: his hand is simply empty. */
    public static boolean isChosen(Player player) {
        Inventory inventory = player.getInventory();
        return EmptySlotRules.isChosen(holder(player).sorcery$beside(), inventory.selected);
    }

    /** The same, and battle mode took it for him ({@code client/FistsInBattle}). */
    public static boolean isChosenForBattle(Player player) {
        return isChosen(player) && holder(player).sorcery$isForBattle();
    }

    /** May this player have the empty slot right now? */
    public static boolean isAllowed(Player player) {
        // A server config has no values until a world is there.
        return SorceryConfig.SPEC.isLoaded() && SorceryConfig.GUARD.hotbarEmptySlot.get()
            && !player.isSpectator() && SorceryPlayers.isSorcerer(player);
    }

    // =====================================================================
    // Choosing and leaving, on both sides
    // =====================================================================

    /**
     * The hand is empty from now on. The other side has to be told.
     *
     * @param forBattle true when battle mode does it, which gives the item back at its end
     */
    public static void choose(Player player, boolean forBattle) {
        holder(player).sorcery$setBeside(player.getInventory().selected, forBattle);
    }

    /** The hand holds the selected slot again. The other side has to be told. */
    public static void leave(Player player) {
        holder(player).sorcery$setBeside(EmptySlotRules.NOT_CHOSEN, false);
    }

    /**
     * The game has just taken a block into the hand with the pick key, on either side: that ends
     * the choice. The server tells the client, because the selected slot may be the same as
     * before; a client notices by itself ({@code client/EmptySlotClient}).
     */
    public static void onPicked(Player player) {
        boolean was = holder(player).sorcery$beside() != EmptySlotRules.NOT_CHOSEN;
        leave(player);
        if (was && player instanceof ServerPlayer serverPlayer) {
            tellClient(serverPlayer);
        }
    }

    /** What one side tells the other. */
    public static EmptySlotPayload stateOf(Player player) {
        return new EmptySlotPayload(isChosen(player), isChosenForBattle(player));
    }

    private static void tellClient(ServerPlayer player) {
        PacketDistributor.sendToPlayer(player, stateOf(player));
    }

    private static void handle(EmptySlotPayload payload, IPayloadContext context) {
        Player player = context.player();
        if (player instanceof ServerPlayer serverPlayer) {
            onChoice(serverPlayer, payload);
        } else if (payload.chosen()) {
            choose(player, payload.forBattle());
        } else {
            leave(player);
        }
    }

    /** Server: what the player chose. */
    private static void onChoice(ServerPlayer player, EmptySlotPayload payload) {
        boolean chosen = payload.chosen();
        if (chosen && !isAllowed(player)) {
            tellClient(player);
            return;
        }
        if (isChosen(player) != chosen && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            // As Minecraft does when another slot is selected.
            player.stopUsingItem();
        }
        if (chosen) {
            choose(player, payload.forBattle());
        } else {
            leave(player);
        }
        player.resetLastActionTime();
    }

    // =====================================================================
    // Nothing stays in it
    // =====================================================================

    /** Before the player's own tick, so that the game never tells anybody about an item that only passed through the hand. */
    private static void onPlayerTick(PlayerTickEvent.Pre event) {
        Player player = event.getEntity();
        if (player instanceof ServerPlayer serverPlayer) {
            moveOut(serverPlayer);
        } else {
            // A client only guesses; the server sends what is really there.
            holder(player).sorcery$takePassing();
        }
        if (holder(player).sorcery$beside() == EmptySlotRules.NOT_CHOSEN) {
            return;
        }
        if (!isChosen(player)) {
            // Another slot was selected. Forget the old one, or coming back to it would choose the empty slot again.
            leave(player);
        } else if (player instanceof ServerPlayer serverPlayer && !isAllowed(player)) {
            // Human now, a spectator now, or switched off in the config.
            leave(player);
            tellClient(serverPlayer);
        }
    }

    /** Server: what was put into the hand goes into the inventory, or onto the floor when that is full. */
    private static void moveOut(ServerPlayer player) {
        ItemStack passing = holder(player).sorcery$takePassing();
        if (passing.isEmpty()) {
            return;
        }
        Inventory inventory = player.getInventory();
        // In creative mode a full inventory swallows what does not fit and calls that added.
        boolean room = inventory.getFreeSlot() >= 0 || inventory.getSlotWithRemainingSpace(passing) >= 0;
        if (!room || !inventory.add(passing)) {
            player.drop(passing, false);
        }
    }

    /** The key that swaps the hands does nothing: it would take the item of the off hand into the empty slot. */
    private static void onSwapHands(LivingSwapItemsEvent.Hands event) {
        if (event.getEntity() instanceof Player player && isChosen(player)) {
            event.setCanceled(true);
        }
    }

    /** What only passed through the hand is dropped or kept with everything else. */
    private static void onDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            moveOut(player);
        }
    }

    /** Before the player is saved. */
    private static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            moveOut(player);
        }
    }

    /** The server keeps the player entity, but the client makes a new one, which knows nothing of the choice. */
    private static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && isChosen(player)) {
            tellClient(player);
        }
    }

    private static EmptySlotHolder holder(Player player) {
        return (EmptySlotHolder) player.getInventory();
    }
}
