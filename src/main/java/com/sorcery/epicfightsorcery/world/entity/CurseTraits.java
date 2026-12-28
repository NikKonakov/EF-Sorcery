package com.sorcery.epicfightsorcery.world.entity;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * What every Cursed mob has in common: it is stronger than its vanilla twin,
 * and it carries a status effect. That it looks cursed too is drawn by
 * {@code client/fx/CursedLook}, for every mob in the tag of Cursed mobs.
 * <p>
 * Each Cursed mob extends a different vanilla class (Zombie, Skeleton, ...),
 * and Java allows only one parent class. So the shared behaviour lives here
 * and every Cursed mob class calls it.
 */
public final class CurseTraits {

    /** Name of the attribute changes below, so they can be found and replaced. */
    private static final ResourceLocation CURSE_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "curse");

    private CurseTraits() {
    }

    /**
     * Makes a freshly spawned mob cursed: scaled attributes, full health and
     * the configured status effect. Runs on the server, once, when the mob
     * spawns. The changes are saved with the mob, so they are not applied
     * again when it loads from disk.
     */
    public static void applyTo(Mob mob) {
        scaleAttribute(mob, Attributes.MAX_HEALTH, SorceryConfig.WORLD.cursedMobHealthMultiplier.get());
        scaleAttribute(mob, Attributes.ATTACK_DAMAGE, SorceryConfig.WORLD.cursedMobDamageMultiplier.get());
        scaleAttribute(mob, Attributes.MOVEMENT_SPEED, SorceryConfig.WORLD.cursedMobSpeedMultiplier.get());
        // Raising max health does not heal, so fill the bar by hand.
        mob.setHealth(mob.getMaxHealth());

        ResourceLocation effectId = ResourceLocation.tryParse(SorceryConfig.WORLD.cursedMobBuffEffect.get());
        if (effectId != null) {
            BuiltInRegistries.MOB_EFFECT.getHolder(effectId).ifPresent(effect -> mob.addEffect(new MobEffectInstance(
                    effect,
                    MobEffectInstance.INFINITE_DURATION,
                    SorceryConfig.WORLD.cursedMobBuffAmplifier.get(),
                    false,    // not "ambient" (that flag is for beacon-style effects)
                    false))); // no potion swirls: the red blocks are the visible sign
        }
    }

    private static void scaleAttribute(Mob mob, Holder<Attribute> attribute, double multiplier) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            // ADD_MULTIPLIED_TOTAL with 1.0 means "plus 100% of the final value",
            // so a multiplier of 2.0 is stored as 1.0.
            instance.addOrReplacePermanentModifier(new AttributeModifier(
                    CURSE_MODIFIER_ID, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }
}
