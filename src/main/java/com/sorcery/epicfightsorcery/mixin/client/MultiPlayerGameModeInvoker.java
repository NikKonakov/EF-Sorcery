package com.sorcery.epicfightsorcery.mixin.client;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/**
 * Opens the private method with which Minecraft tells the server the number of the selected slot, if
 * it has not yet. {@code client/EmptySlotClient} calls it before its own packet. Sending that number
 * in another way would not do: Minecraft remembers what it sent last and would keep a later change
 * for itself.
 */
@Mixin(MultiPlayerGameMode.class)
public interface MultiPlayerGameModeInvoker {

    @Invoker("ensureHasSentCarriedItem")
    void sorcery$sendSelectedSlot();
}
