package com.sorcery.epicfightsorcery.registry;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.world.entity.AfterimageDecoy;
import com.sorcery.epicfightsorcery.world.entity.CursedHusk;
import com.sorcery.epicfightsorcery.world.entity.CursedSkeleton;
import com.sorcery.epicfightsorcery.world.entity.CursedSpider;
import com.sorcery.epicfightsorcery.world.entity.CursedZombie;
import com.sorcery.epicfightsorcery.world.entity.RubbleStone;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import yesman.epicfight.api.event.types.registry.EntityPatchRegistryEvent;
import yesman.epicfight.gameasset.Armatures;
import yesman.epicfight.registry.entries.EpicFightAttributes;
import yesman.epicfight.world.capabilities.entitypatch.mob.SkeletonPatch;
import yesman.epicfight.world.capabilities.entitypatch.mob.SpiderPatch;
import yesman.epicfight.world.capabilities.entitypatch.mob.ZombiePatch;

/**
 * The mod's entity types: the Cursed mobs, the stone a player throws, and the image he leaves for his enemies.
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

    /** The vanilla husk is a zombie with slightly higher rider offsets. */
    public static final DeferredHolder<EntityType<?>, EntityType<CursedHusk>> CURSED_HUSK = REGISTRY.register(
            "cursed_husk",
            () -> EntityType.Builder.<CursedHusk>of(CursedHusk::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F)
                    .eyeHeight(1.74F)
                    .passengerAttachments(2.075F)
                    .ridingOffset(-0.7F)
                    .clientTrackingRange(8)
                    .build("cursed_husk"));

    /** Same numbers as the vanilla skeleton. */
    public static final DeferredHolder<EntityType<?>, EntityType<CursedSkeleton>> CURSED_SKELETON = REGISTRY.register(
            "cursed_skeleton",
            () -> EntityType.Builder.<CursedSkeleton>of(CursedSkeleton::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.99F)
                    .eyeHeight(1.74F)
                    .ridingOffset(-0.7F)
                    .clientTrackingRange(8)
                    .build("cursed_skeleton"));

    /** Same numbers as the vanilla spider. */
    public static final DeferredHolder<EntityType<?>, EntityType<CursedSpider>> CURSED_SPIDER = REGISTRY.register(
            "cursed_spider",
            () -> EntityType.Builder.<CursedSpider>of(CursedSpider::new, MobCategory.MONSTER)
                    .sized(1.4F, 0.9F)
                    .eyeHeight(0.65F)
                    .passengerAttachments(0.765F)
                    .clientTrackingRange(8)
                    .build("cursed_spider"));

    /** The stone of the Rubble ({@code energy/skills/Rubble}). No mob: it is drawn by the mod and lives for one throw. */
    public static final DeferredHolder<EntityType<?>, EntityType<RubbleStone>> RUBBLE_STONE = REGISTRY.register(
            "rubble_stone",
            () -> EntityType.Builder.<RubbleStone>of(RubbleStone::new, MobCategory.MISC)
                    .sized(1.0F, 1.0F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .build("rubble_stone"));

    /** What mobs go for after an Afterimage feint ({@code energy/skills/AfterimageFeint}): as big as a player, and drawn by an effect. */
    public static final DeferredHolder<EntityType<?>, EntityType<AfterimageDecoy>> AFTERIMAGE_DECOY = REGISTRY.register(
            "afterimage_decoy",
            () -> EntityType.Builder.<AfterimageDecoy>of(AfterimageDecoy::new, MobCategory.MISC)
                    .sized(0.6F, 1.8F)
                    .eyeHeight(1.62F)
                    .clientTrackingRange(8)
                    .updateInterval(20)
                    .noSave()
                    .noSummon()
                    .fireImmune()
                    .build("afterimage_decoy"));

    private SorceryEntities() {
    }

    /** Gives each Cursed mob its attribute list. Without one the game crashes when the mob spawns. */
    public static void createAttributes(EntityAttributeCreationEvent event) {
        // Epic Fight gives its own zombie an impact of 1.0 (ZombiePatch.initAttributes).
        event.put(CURSED_ZOMBIE.get(), withEpicFightHumanoid(Zombie.createAttributes())
                .add(EpicFightAttributes.IMPACT, 1.0)
                .build());
        // Husk, skeleton and spider keep Epic Fight's default impact, like their vanilla twins.
        event.put(CURSED_HUSK.get(), withEpicFightHumanoid(Zombie.createAttributes()).build());
        event.put(CURSED_SKELETON.get(), withEpicFightHumanoid(AbstractSkeleton.createAttributes()).build());
        // A spider has no hands, so it gets the common set only.
        event.put(CURSED_SPIDER.get(), withEpicFightCommon(Spider.createAttributes()).build());
        // Epic Fight does not animate it, so it needs nothing of Epic Fight's.
        event.put(AFTERIMAGE_DECOY.get(), LivingEntity.createLivingAttributes().build());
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
     * Tells Epic Fight which fighting style each Cursed mob uses. Each one
     * reuses, unchanged, the patch Epic Fight gives its vanilla twin
     * (CommonEntityPatchProvider#registerVanillaEntityPatches); Epic Fight
     * uses the zombie patch for husks too.
     */
    public static void registerEntityPatches(EntityPatchRegistryEvent event) {
        event.registerEntityPatch(CURSED_ZOMBIE.get(), ZombiePatch::new);
        event.registerEntityPatch(CURSED_HUSK.get(), ZombiePatch::new);
        event.registerEntityPatch(CURSED_SKELETON.get(), SkeletonPatch::new);
        event.registerEntityPatch(CURSED_SPIDER.get(), SpiderPatch::new);
    }

    /** Tells Epic Fight which armature each Cursed mob is animated with. */
    public static void registerArmatures(FMLCommonSetupEvent event) {
        // Setup events run on several threads at once; enqueueWork moves this
        // onto the main thread, the same way Epic Fight registers its own.
        event.enqueueWork(() -> {
            Armatures.registerEntityTypeArmature(CURSED_ZOMBIE.get(), Armatures.BIPED);
            Armatures.registerEntityTypeArmature(CURSED_HUSK.get(), Armatures.BIPED);
            Armatures.registerEntityTypeArmature(CURSED_SKELETON.get(), Armatures.SKELETON);
            Armatures.registerEntityTypeArmature(CURSED_SPIDER.get(), Armatures.SPIDER);
        });
    }
}
