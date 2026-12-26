package com.sorcery.epicfightsorcery.entity;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import org.joml.Vector3f;

/**
 * What every Cursed mob has in common: it is stronger than its vanilla twin,
 * it carries a status effect, and it shows a dark red aura.
 * <p>
 * Each Cursed mob extends a different vanilla class (Zombie, Skeleton, ...),
 * and Java allows only one parent class. So the shared behaviour lives here
 * and every Cursed mob class calls these two methods.
 */
public final class CurseTraits {

    /** Name of the attribute changes below, so they can be found and replaced. */
    private static final ResourceLocation CURSE_MODIFIER_ID =
            ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "curse");

    /** Aura colour as red, green, blue from 0 to 1 (a dark crimson) and the particle size. */
    private static final DustParticleOptions AURA_PARTICLE =
            new DustParticleOptions(new Vector3f(0.55F, 0.05F, 0.20F), 1.0F);

    /** One aura particle appears every this many ticks on average. Lower = denser aura. */
    private static final int AURA_TICKS_PER_PARTICLE = 2;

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
                    false))); // no potion swirls: the aura is the visible sign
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

    /**
     * Draws the aura. Call it every tick; it only does something on the
     * client, because particles are drawn there and the server has no screen.
     */
    public static void tickAura(LivingEntity entity) {
        if (entity.level().isClientSide && entity.isAlive()
                && entity.getRandom().nextInt(AURA_TICKS_PER_PARTICLE) == 0) {
            entity.level().addParticle(AURA_PARTICLE,
                    entity.getRandomX(0.6), entity.getRandomY(), entity.getRandomZ(0.6),
                    0.0, 0.0, 0.0);
        }
    }
}
