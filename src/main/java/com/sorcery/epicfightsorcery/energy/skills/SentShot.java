package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.entity.PartEntity;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;
import yesman.epicfight.world.damagesource.EpicFightDamageTypeTags;
import yesman.epicfight.world.damagesource.StunType;

/**
 * A shot that a variation of the Ricochet sends off with another strength than it came with: a needle of the Scatter, or the spear of the
 * {@link KeptShot}. The strength is kept on the shot itself, and its hit is dealt here and not by the game: the game would let only one of three
 * needles hurt the same enemy, because of the half second in which nobody is hurt twice, and would stop a spear at a guard.
 */
public final class SentShot {
    private SentShot() {}

    /** {@code epicfight_sorcery:sent_shot}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "sent_shot"));

    /** What the game gives these two, in points of health: they carry no number of their own. */
    private static final float SMALL_FIREBALL = 5.0F;
    private static final float SPIT = 1.0F;
    /** An arrow that burns, and a small fireball, set fire to whoever they hit, for so long. */
    private static final float BURNS_SECONDS = 5.0F;
    /** The game gives an arrow this part of the time of its potion. */
    private static final int PART_OF_A_POTION = 8;

    /**
     * How a shot was sent off.
     *
     * @param times  how many times its own damage it does
     * @param spear  does it go through a guard and a shield?
     * @param stuns  seconds whoever it meets stands still, 0 for not at all
     */
    public record Strength(float times, boolean spear, float stuns) {}

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(SentShot::beforeItHits);
    }

    /**
     * Can this shot be copied and kept? One that only hurts can. A trident belongs to somebody, a pearl or a potion does something where it lands,
     * and the fireball of a ghast bursts.
     */
    static boolean isSimple(Projectile shot) {
        return shot instanceof AbstractArrow && !(shot instanceof ThrownTrident) || shot instanceof SmallFireball || shot instanceof LlamaSpit;
    }

    static void sendsOff(Projectile shot, Strength strength) {
        shot.setData(SorceryAttachments.SENT_SHOT, Optional.of(strength));
    }

    private static Optional<Strength> strengthOf(Projectile shot) {
        return shot.getExistingData(SorceryAttachments.SENT_SHOT).flatMap(strength -> strength);
    }

    /** Server. No guard stops this shot. */
    public static boolean isSpear(Projectile shot) {
        return strengthOf(shot).filter(Strength::spear).isPresent();
    }

    /** All that this shot is, but not which one it is, so that it can be made anew from it. */
    static CompoundTag written(Projectile shot) {
        CompoundTag all = shot.saveWithoutId(new CompoundTag());
        all.remove(Entity.UUID_TAG);
        // It has a new owner, and has not left him yet.
        all.remove("LeftOwner");
        return all;
    }

    /** A shot like the one that was written down, of this player. Not in the world yet. @return null when the game makes none */
    @Nullable
    static Projectile madeFrom(EntityType<?> type, CompoundTag written, ServerPlayer player) {
        Level level = player.level();
        if (!(type.create(level) instanceof Projectile shot)) {
            return null;
        }
        shot.load(written);
        Ricochet.belongsTo(shot, player);
        return shot;
    }

    private static void beforeItHits(ProjectileImpactEvent event) {
        Projectile shot = event.getProjectile();
        if (event.isCanceled() || !(shot.getOwner() instanceof ServerPlayer player) || !(event.getRayTraceResult() instanceof EntityHitResult met)) {
            return;
        }
        Optional<Strength> strength = strengthOf(shot);
        // The dragon is hit at one of its parts, which is no living thing.
        Entity body = met.getEntity() instanceof PartEntity<?> part ? part.getParent() : met.getEntity();
        if (strength.isEmpty() || !(body instanceof LivingEntity target)) {
            return;
        }
        event.setCanceled(true);
        if (BlowTargets.mayHurt(player, target)) {
            hits(player, shot, target, strength.get());
            shot.discard();
        }
    }

    private static void hits(ServerPlayer player, Projectile shot, LivingEntity target, Strength strength) {
        float damage = damageOf(shot) * strength.times();
        EpicFightDamageSource source = new EpicFightDamageSource(
            player.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(DAMAGE_TYPE), shot, player, shot.position())
            .setStunType(StunType.NONE);
        if (strength.spear()) {
            // A plain shield asks Minecraft's own tag.
            source.addRuntimeTag(EpicFightDamageTypeTags.GUARD_PUNCTURE).addRuntimeTag(DamageTypeTags.BYPASSES_SHIELD);
        }
        if (!Prick.hurts(source, target, damage)) {
            return;
        }
        if (target.isAlive()) {
            leavesItsMark(shot, target);
            if (strength.stuns() > 0.0F) {
                Stuns.apply(target, strength.stuns());
            }
        }
        FightLog.note(player, (strength.spear() ? "Arrow catch: the spear" : "Scatter: a needle") + " does " + NumberText.oneDecimal(damage) + " to " + target.getName().getString() + ".");
    }

    /** What the game would let it do where it is now: an arrow hurts more the faster it is. */
    private static float damageOf(Projectile shot) {
        if (shot instanceof AbstractArrow arrow) {
            int damage = Mth.ceil(arrow.getDeltaMovement().length() * arrow.getBaseDamage());
            return arrow.isCritArrow() ? damage + arrow.getRandom().nextInt(damage / 2 + 2) : damage;
        }
        return shot instanceof SmallFireball ? SMALL_FIREBALL : SPIT;
    }

    /** Fire, and what is on the tip of the arrow. */
    private static void leavesItsMark(Projectile shot, LivingEntity target) {
        if (shot.isOnFire() || shot instanceof SmallFireball) {
            target.igniteForSeconds(BURNS_SECONDS);
        }
        if (shot instanceof AbstractArrow arrow) {
            PotionContents tip = arrow.getPickupItemStackOrigin().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
            tip.potion().ifPresent(potion -> potion.value().getEffects().forEach(effect -> target.addEffect(
                new MobEffectInstance(effect.getEffect(), Math.max(1, effect.mapDuration(ticks -> ticks / PART_OF_A_POTION)), effect.getAmplifier()), shot.getOwner())));
            tip.customEffects().forEach(effect -> target.addEffect(new MobEffectInstance(effect), shot.getOwner()));
        }
    }
}
