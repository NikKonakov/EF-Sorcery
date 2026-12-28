package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.combat.hotbar.FistsInBattleRules;
import com.sorcery.epicfightsorcery.combat.hotbar.HeldWeapon;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;

/**
 * A Sorcerer who enters battle mode has his fists at once: his hand goes to the empty slot by itself,
 * and back to the item beside it when he leaves battle mode.
 * Before the step Rhythm that holds for a weapon too; from Rhythm on a weapon stays in the hand.
 * <p>
 * There is no slot to remember: the one he had stays selected beside the empty one all the time
 * ({@link EmptySlot}). Whoever selects something himself in the fight leaves the empty slot, and
 * then nothing is given back.
 * <p>
 * Being in battle mode already is not entering it: after a login, a death or the awakening the hand stays as it is.
 * <p>
 * It has to happen before Epic Fight tells the server of the battle mode, because the server draws
 * the style's way into the stance at that moment and looks at the hand ({@code energy/focus/FocusCharge}).
 * Epic Fight's event comes after that packet, so {@code mixin/client/LocalPlayerPatchMixin} asks
 * here first. Client only, as Epic Fight's own switch between the two modes.
 */
public final class FistsInBattle {
    private FistsInBattle() {}

    /** Whose hand has to wait for its fists, and which slot was selected then. Null while nobody's has. */
    private static LocalPlayer waitingFor;
    private static int waitingSlot;

    /** No player is there any more. */
    static void forget() {
        waitingFor = null;
    }

    /** Battle mode is about to begin, by the key, by a weapon in the hand or by a command. */
    public static void onBattleModeBegins(LocalPlayerPatch patch) {
        LocalPlayer player = patch.getOriginal();
        if (player != null) {
            act(player, FistsInBattleRules.onEnter(isWanted(player, patch), isFree(player)));
        }
    }

    /** Called every client tick by {@link EmptySlotClient}, before it tells the server what is chosen. */
    static void tick(LocalPlayer player) {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch == null || patch.getOriginal() != player) {
            return;
        }
        boolean waiting = waitingFor == player && waitingSlot == player.getInventory().selected;
        act(player, FistsInBattleRules.onTick(patch.isEpicFightMode(), EmptySlot.isChosenForBattle(player), waiting,
            waiting && isWanted(player, patch), isFree(player)));
    }

    private static void act(LocalPlayer player, FistsInBattleRules.Step step) {
        waitingFor = null;
        switch (step) {
            case NONE -> { }
            case WAIT -> {
                waitingFor = player;
                waitingSlot = player.getInventory().selected;
            }
            case TAKE_FISTS -> EmptySlotClient.choose(player, true);
            case GIVE_BACK -> EmptySlotClient.select(player, player.getInventory().selected);
        }
    }

    private static boolean isWanted(LocalPlayer player, LocalPlayerPatch patch) {
        return EmptySlotClient.isReachable() && !EmptySlot.isChosen(player) && leavesTheItem(player, patch);
    }

    /** Would battle mode take the item out of his main hand? The book asks it too. */
    public static boolean leavesTheItem(LocalPlayer player, LocalPlayerPatch patch) {
        return SorceryConfig.GUARD.hotbarFistsInBattle.get() && !isSwitchedByAnItem(player) && !fightsWithTheOffHand(patch)
            && FistsInBattleRules.leavesTheItem(SorceryPlayers.view(player).styleStep(), isWeapon(player.getMainHandItem()));
    }

    /** A player who puts a tool among the combat items in Epic Fight's settings fights with it. */
    private static boolean isWeapon(ItemStack stack) {
        return HeldWeapon.isWeapon(stack) || isCombatItem(stack);
    }

    private static boolean isCombatItem(ItemStack stack) {
        return !stack.isEmpty() && ClientConfig.combatCategorizedItems.contains(stack.getItem());
    }

    /** What he eats or draws is not taken out of his hand: he finishes it first. */
    private static boolean isFree(LocalPlayer player) {
        boolean uses = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND;
        return !uses && !EmptySlotClient.isItemLocked();
    }

    /**
     * Epic Fight can switch battle mode by the held item (its setting "Switching Mode"). There a combat item in
     * either hand turns battle mode on whenever the hand changes. Taking it away and giving it back would start
     * battle mode anew each time he ends it, so it stays, on every step.
     */
    private static boolean isSwitchedByAnItem(LocalPlayer player) {
        return ClientConfig.playerBehaviorStrategy == ClientConfig.PlayerBehaviorStrategy.SWITCHING_MODE
            && (isCombatItem(player.getMainHandItem()) || isCombatItem(player.getOffhandItem()));
    }

    /**
     * With an empty main hand Epic Fight would swing the weapon in the other hand, and no fists: the same question
     * as its {@code isMirrorMode}. A shield there does not matter.
     */
    private static boolean fightsWithTheOffHand(LocalPlayerPatch patch) {
        CapabilityItem offHand = patch.getHoldingItemCapability(InteractionHand.OFF_HAND);
        return !offHand.isEmpty() && offHand.getWeaponCategory() != CapabilityItem.WeaponCategories.FIST
            && offHand.getWeaponCategory() != CapabilityItem.WeaponCategories.SHIELD;
    }
}
