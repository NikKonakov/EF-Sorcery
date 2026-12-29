package com.sorcery.epicfightsorcery.combat.hotbar;

import net.minecraft.world.item.ItemStack;

/**
 * What {@code mixin/InventoryMixin} adds to every player's inventory: whether the empty slot is
 * chosen. It is not saved and is new with every player entity, so after a death, a login or the way home from the End a
 * player has an ordinary slot in the hand. Use it through {@link EmptySlot}.
 */
public interface EmptySlotHolder {

    /** The hotbar slot that was selected when the empty slot was chosen, or {@link EmptySlotRules#NOT_CHOSEN}. */
    int sorcery$beside();

    /** Did battle mode choose the empty slot, and not the player himself? */
    boolean sorcery$isForBattle();

    /**
     * @param slot      the selected slot, or {@link EmptySlotRules#NOT_CHOSEN}
     * @param forBattle see {@link #sorcery$isForBattle}; false when the empty slot is not chosen
     */
    void sorcery$setBeside(int slot, boolean forBattle);

    /**
     * Takes out what was put into the hand while the empty slot was chosen, see
     * {@link EmptySlot}; an empty stack when nothing was.
     */
    ItemStack sorcery$takePassing();

    void sorcery$setPassing(ItemStack stack);
}
