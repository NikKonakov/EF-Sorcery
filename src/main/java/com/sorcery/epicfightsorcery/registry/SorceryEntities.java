package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.entity.CursedZombie;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.api.event.types.registry.EntityPatchRegistryEvent;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.world.capabilities.entitypatch.mob.ZombiePatch;

/**
 * The mod's entity types: the Cursed mobs.
 * <p>
 * A new mob needs four things before Epic Fight can animate it, and all four
 * are registered from this class: the entity type itself, its attributes
 * (vanilla ones plus Epic Fight's), an Epic Fight "patch" that holds its
 * fighting style, and an armature (the skeleton Epic Fight animates). The
 * renderers are client-only and live in {@code client/CursedMobsClient}.
 */
public final class SorceryEntities {

    public static final DeferredRegister<EntityType<?>> REGISTRY =
            DeferredRegister.create(Registries.ENTITY_TYPE, EpicFightSorcery.MOD_ID);

    /** Same hitbox, eye height and rider offsets as the vanilla zombie. */
    public static final DeferredHolder<EntityType<?>, EntityType<CursedZombie>> CURSED_ZOMBIE = REGISTRY.register(
            "cursed_zombie",
            () -> EntityType.Builder.<CursedZombie>of(CursedZombie::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.74F)
                    .passengerAttachments(2.0125F)
                    .ridingOffset(-0.7F)
                    .clientTrackingRange(8)
                    .build("cursed_zombie"));

    private SorceryEntities() {
    }

    /** Gives each Cursed mob its attribute list. Without one the game crashes when the mob spawns. */
    public static void createAttributes(EntityAttributeCreationEvent event) {
        // Epic Fight gives its own zombie an impact of 1.0 (ZombiePatch.initAttributes).
        event.put(CURSED_ZOMBIE.get(), withEpicFightHumanoid(Zombie.createAttributes())
                .add(EpicFightAttributes.IMPACT, 1.0)
                .build());
    }

    /**
     * Adds the Epic Fight attributes that every patched mob reads. Epic Fight
     * adds them to vanilla mobs itself (EpicFightAttributes.EventBus#common);
     * a new entity type has to do it for itself.
     */
    private static AttributeSupplier.Builder withEpicFightCommon(AttributeSupplier.Builder builder) {
        return builder
                .add(EpicFightAttributes.WEIGHT)
                .add(EpicFightAttributes.ARMOR_NEGATION)
                .add(EpicFightAttributes.IMPACT)
                .add(EpicFightAttributes.MAX_STRIKES)
                .add(EpicFightAttributes.STUN_ARMOR);
    }

    /** The common set plus the off-hand attributes of two-armed mobs (EpicFightAttributes.EventBus#humanoid). */
    private static AttributeSupplier.Builder withEpicFightHumanoid(AttributeSupplier.Builder builder) {
        return withEpicFightCommon(builder)
                .add(EpicFightAttributes.OFFHAND_ATTACK_SPEED)
                .add(EpicFightAttributes.OFFHAND_MAX_STRIKES)
                .add(EpicFightAttributes.OFFHAND_ARMOR_NEGATION)
                .add(EpicFightAttributes.OFFHAND_IMPACT);
    }

    /**
     * Tells Epic Fight which fighting style each Cursed mob uses. The cursed
     * zombie reuses Epic Fight's own zombie patch unchanged.
     */
    public static void registerEntityPatches(EntityPatchRegistryEvent event) {
        event.registerEntityPatch(CURSED_ZOMBIE.get(), ZombiePatch::new);
    }

    /** Tells Epic Fight which armature each Cursed mob is animated with. */
    public static void registerArmatures(FMLCommonSetupEvent event) {
        // Setup events run on several threads at once; enqueueWork moves this
        // onto the main thread, the same way Epic Fight registers its own.
        event.enqueueWork(() -> Armatures.registerEntityTypeArmature(CURSED_ZOMBIE.get(), Armatures.BIPED));
    }
}
