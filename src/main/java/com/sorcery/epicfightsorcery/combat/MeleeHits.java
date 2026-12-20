package com.sorcery.epicfightsorcery.combat;

import javax.annotation.Nullable;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.item.CapabilityItem;
import yesman.epicfight.world.capabilities.item.WeaponCategory;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * The one answer to "is this damage a melee hit the player made with their own hand?".
 * <p>
 * Cursed energy, the charged hit, Reinforcement and the awakening all count melee hits only.
 * Each of them used to ask in its own words, and two of them forgot a part of the question: an
 * arrow gave cursed energy, and thorns got the fist bonus. Now they all ask here.
 * <p>
 * Every damage has two entities behind it. The <b>causing</b> entity is whoever is responsible:
 * for an arrow, the archer. The <b>direct</b> entity is the thing that touched the target: for
 * an arrow, the arrow. A punch or a sword swing is the one case where both are the player and
 * the damage type is vanilla's {@code player_attack}. Thorns have the player as both entities
 * too, but another damage type, which is why the type is part of the test.
 * <p>
 * A hit reaches the mod on one of two roads, and a listener stands on each:
 * <ul>
 *   <li>Epic Fight's "deliver damage" hooks, for an attack made in battle mode. Epic Fight also
 *       posts them for arrows and thrown tridents, because it wraps their damage in its own
 *       class ({@code MixinDamageSources}); {@link #epicFightAttacker} turns those away.</li>
 *   <li>NeoForge's damage events, for a plain vanilla punch or swing made outside battle mode;
 *       {@link #vanillaAttacker}.</li>
 * </ul>
 * No hit is on both roads: the vanilla road refuses Epic Fight's damage class.
 */
public final class MeleeHits {
    private MeleeHits() {}

    /**
     * True when {@code source} is a punch or a swing by {@code player}: vanilla's player-attack
     * damage with the player as both the causing and the direct entity. False for an arrow, a
     * thrown trident, thorns, a potion, and for damage the mod deals in a player's name under
     * a damage type of its own.
     */
    public static boolean isMeleeHitBy(DamageSource source, Entity player) {
        return source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() == player && source.getDirectEntity() == player;
    }

    /**
     * The player whose own melee hit this Epic Fight hook is about, or null when it is anything
     * else: a mob's attack, or a player's arrow or thrown trident.
     */
    @Nullable
    public static ServerPlayer epicFightAttacker(DealDamageEvent event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && isMeleeHitBy(event.getDamageSource(), player)) {
            return player;
        }
        return null;
    }

    /**
     * The player behind a plain vanilla melee hit, or null when the damage is anything else.
     * An attack made in Epic Fight's battle mode answers null here: it has Epic Fight's own
     * damage class, travels through Epic Fight's hooks and must not be counted twice.
     */
    @Nullable
    public static ServerPlayer vanillaAttacker(DamageSource source) {
        if (source instanceof EpicFightDamageSource) {
            return null;
        }
        if (source.getEntity() instanceof ServerPlayer player && isMeleeHitBy(source, player)) {
            return player;
        }
        return null;
    }

    /**
     * Is a hit made with this item a fist hit?
     * <p>
     * A fist is whatever Epic Fight swings with its fist moves: an empty hand, an item with no
     * moveset of its own such as a stick or a torch, and gloves. Everything with another weapon
     * category (sword, axe, spear, pickaxe, bow, shield and so on) is a weapon.
     *
     * @param usedItem the item the hit was made with; {@code ItemStack.EMPTY} for a bare hand
     */
    public static boolean isFist(ItemStack usedItem) {
        if (usedItem.isEmpty()) {
            return true;
        }
        // Never null: an item Epic Fight knows nothing about gets its empty capability, whose category is FIST.
        CapabilityItem capability = EpicFightCapabilities.getItemStackCapability(usedItem);
        WeaponCategory category = capability.getWeaponCategory();
        // NOT_WEAPON is Epic Fight's own word for an item that is no weapon.
        return category == CapabilityItem.WeaponCategories.FIST || category == CapabilityItem.WeaponCategories.NOT_WEAPON;
    }
}
