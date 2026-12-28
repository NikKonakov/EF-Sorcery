package com.sorcery.epicfightsorcery.mixin;

import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotHolder;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotRules;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The empty slot ({@link EmptySlot}), and with {@link PlayerMixin} the mod's only change inside a
 * class of Minecraft that a server has too: while the empty slot is chosen, a player's inventory
 * says that nothing is in the hand.
 * <p>
 * {@code getSelected} is what everybody asks about the main hand. Next to it, only what looks past
 * it into the selected slot is changed: what the drop key throws, how fast the hand digs, and whether
 * an item is told that it is held. While the empty slot is not chosen, every method answers as before.
 */
@Mixin(Inventory.class)
public abstract class InventoryMixin implements EmptySlotHolder {

    @Shadow
    public int selected;

    @Shadow
    @Final
    public Player player;

    @Unique
    private int sorcery$beside = EmptySlotRules.NOT_CHOSEN;

    @Unique
    private boolean sorcery$forBattle;

    /** What was put into the hand while the empty slot was chosen. {@link EmptySlot} takes it out at the next tick. */
    @Unique
    private ItemStack sorcery$passing = ItemStack.EMPTY;

    @Override
    public int sorcery$beside() {
        return this.sorcery$beside;
    }

    @Override
    public boolean sorcery$isForBattle() {
        return this.sorcery$forBattle;
    }

    @Override
    public void sorcery$setBeside(int slot, boolean forBattle) {
        this.sorcery$beside = slot;
        this.sorcery$forBattle = forBattle;
    }

    @Override
    public ItemStack sorcery$takePassing() {
        ItemStack stack = this.sorcery$passing;
        this.sorcery$passing = ItemStack.EMPTY;
        return stack;
    }

    @Override
    public void sorcery$setPassing(ItemStack stack) {
        this.sorcery$passing = stack;
    }

    @Unique
    private boolean sorcery$isChosen() {
        return EmptySlotRules.isChosen(this.sorcery$beside, this.selected);
    }

    @Inject(method = "getSelected", at = @At("HEAD"), cancellable = true)
    private void sorcery$nothingInTheHand(CallbackInfoReturnable<ItemStack> callback) {
        if (this.sorcery$isChosen()) {
            callback.setReturnValue(this.sorcery$passing);
        }
    }

    /** The drop key. Without this an item that is just passing through the hand would make the game throw the one in the selected slot. */
    @Inject(method = "removeFromSelected", at = @At("HEAD"), cancellable = true)
    private void sorcery$dropsNothingFromTheSlotBeside(boolean wholeStack, CallbackInfoReturnable<ItemStack> callback) {
        if (this.sorcery$isChosen()) {
            ItemStack inHand = this.sorcery$passing;
            callback.setReturnValue(inHand.isEmpty() ? ItemStack.EMPTY : inHand.split(wholeStack ? inHand.getCount() : 1));
        }
    }

    /** Minecraft reads the selected slot itself here: without this a pickaxe in it would dig for the bare hand. */
    @Inject(method = "getDestroySpeed", at = @At("HEAD"), cancellable = true)
    private void sorcery$digsWithTheBareHand(BlockState state, CallbackInfoReturnable<Float> callback) {
        if (this.sorcery$isChosen()) {
            callback.setReturnValue(this.sorcery$passing.getDestroySpeed(state));
        }
    }

    /** The last argument tells an item "you are in the hand". */
    @ModifyArg(method = "tick", index = 3, at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;inventoryTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V"))
    private boolean sorcery$noItemIsHeld(boolean isSelected) {
        return isSelected && !this.sorcery$isChosen();
    }

    /** The pick key: {@code setPickedItem} is the creative one, on the client; {@code pickSlot} runs on the server. */
    @Inject(method = {"setPickedItem", "pickSlot"}, at = @At("RETURN"))
    private void sorcery$aPickedItemIsHeld(CallbackInfo callback) {
        EmptySlot.onPicked(this.player);
    }
}
