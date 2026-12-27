package com.sorcery.epicfightsorcery.weapon;

import java.util.Optional;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MaceItem;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.CapabilityItem.WeaponCategories;
import yesman.epicfight.world.capabilities.item.WeaponCapability;
import yesman.epicfight.world.capabilities.item.WeaponCategory;

/** Which {@link WeaponKind} somebody holds, any mod's. Works on the server and on clients. */
public final class HeldKind {
    private HeldKind() {}

    /**
     * Empty for bare hands, a tool, a bow, a weapon that sits in the off hand alone, and for every weapon whose series needs the left
     * hand while that hand holds something. Then he fights with it as Epic Fight has it.
     */
    public static Optional<WeaponKind> of(LivingEntityPatch<?> patch) {
        if (patch.isMirrorMode() || !(patch.getHoldingItemCapability(InteractionHand.MAIN_HAND) instanceof WeaponCapability weapon)) {
            return Optional.empty();
        }
        Optional<WeaponKind> kind = kindOf(patch.getOriginal().getMainHandItem(), weapon);
        if (kind.filter(WeaponKind.DAGGER::equals).isPresent()) {
            ItemStack left = patch.getOriginal().getOffhandItem();
            if (!left.isEmpty() && patch.getHoldingItemCapability(InteractionHand.OFF_HAND).getWeaponCategory() == WeaponCategories.DAGGER) {
                return Optional.of(WeaponKind.TWO_DAGGERS);
            }
        }
        return kind.filter(found -> isLeftHandFree(patch, weapon));
    }

    private static Optional<WeaponKind> kindOf(ItemStack stack, CapabilityItem weapon) {
        // Epic Fight knows no category for these two: it would answer "fist".
        if (stack.getItem() instanceof MaceItem) {
            return Optional.of(WeaponKind.MACE);
        }
        if (stack.getItem() instanceof AxeItem || stack.is(ItemTags.AXES)) {
            return Optional.of(WeaponKind.AXE);
        }
        WeaponCategory category = weapon.getWeaponCategory();
        if (!(category instanceof WeaponCategories known)) {
            return Optional.empty();
        }
        return switch (known) {
            case SWORD -> Optional.of(WeaponKind.SWORD);
            case DAGGER -> Optional.of(WeaponKind.DAGGER);
            case LONGSWORD, TACHI, UCHIGATANA -> Optional.of(WeaponKind.LONG_BLADE);
            case GREATSWORD -> Optional.of(WeaponKind.GREATSWORD);
            case SPEAR, TRIDENT -> Optional.of(WeaponKind.SPEAR);
            default -> Optional.empty();
        };
    }

    /** A weapon that Epic Fight holds in both hands hides what is in the left one, and then that hand is free as well. */
    private static boolean isLeftHandFree(LivingEntityPatch<?> patch, CapabilityItem weapon) {
        return patch.getOriginal().getOffhandItem().isEmpty() || !weapon.getStyle(patch).canUseOffhand();
    }
}
