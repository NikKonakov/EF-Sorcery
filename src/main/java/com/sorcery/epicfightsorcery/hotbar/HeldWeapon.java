package com.sorcery.epicfightsorcery.hotbar;

import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.RangedWeaponCapability;
import yesman.epicfight.world.capabilities.item.WeaponCapability;

/** Which items a Sorcerer fights with, for {@link FistsInBattleRules#leavesTheItem}. */
public final class HeldWeapon {
    private HeldWeapon() {}

    /**
     * Everything Epic Fight has a weapon's moves for, except a pickaxe, a shovel and a hoe: they have such
     * moves too, but are there to work with. An axe is a weapon, any mod's (the author, Dec 26).
     * <p>
     * Epic Fight's own list of combat items is no answer to this. It is filled when the game starts, before
     * any item has its moves, so the mace, the shield and many an addon's weapon are missing there, and so is the axe.
     */
    public static boolean isWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (stack.getItem() instanceof AxeItem || stack.is(ItemTags.AXES)) {
            return true;
        }
        if (stack.is(ItemTags.PICKAXES) || stack.is(ItemTags.SHOVELS) || stack.is(ItemTags.HOES)) {
            return false;
        }
        // By class as well: Epic Fight knows another mod's shield, mace or trident only when a data pack names it.
        Item item = stack.getItem();
        if (item instanceof SwordItem || item instanceof ProjectileWeaponItem || item instanceof ShieldItem
                || item instanceof MaceItem || item instanceof TridentItem) {
            return true;
        }
        CapabilityItem capability = EpicFightCapabilities.getItemStackCapability(stack);
        return capability instanceof WeaponCapability || capability instanceof RangedWeaponCapability;
    }
}
