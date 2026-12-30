package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleEffects;
import com.sorcery.epicfightsorcery.combat.fist.HitSplash;
import com.sorcery.epicfightsorcery.combat.fist.OrdinaryHit;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jetbrains.annotations.Nullable;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.StaticAnimation;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;
import yesman.epicfight.world.damagesource.EpicFightDamageSource;

/**
 * Pierce: an ordinary attack in which the skill key is on, at whatever moment ({@link StartedSkills}), goes through the enemy it hits, and the enemies beside him take a small share
 * of it (the author: "if it did 10 damage, the nearest take about 2"). They flinch, so that none of them strikes into his blow, and are not pushed
 * ({@link Prick}). The price grows with the blow, and with nobody beside him nothing is paid.
 * <p>
 * The share is of the blow's final damage, so a blow with Focus in it scratches more and costs more. One swing pierces once,
 * through the first enemy it hurts, and whoever the swing hits himself is not scratched on top. Specials, the two blows out of the block
 * (there the key feeds the block), a splash on the floor, the second impact of Divergent Fist
 * and a blow out of the cursed sprint, which this press of the key was for, do not pierce.
 */
public final class Pierce {
    private Pierce() {}

    /** {@code epicfight_sorcery:pierce}. */
    public static final ResourceKey<DamageType> DAMAGE_TYPE = ResourceKey.create(Registries.DAMAGE_TYPE,
        ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "pierce"));

    /** A swing often meets its second enemy a tick after the first, and that one is not to be scratched as well. */
    private static final int WAITS_TICKS = 1;

    /** A blow that landed and pierces a tick later. @param hit whom the swing has hit by itself so far */
    private record Landed(ServerPlayer player, LivingEntity target, float damage, int tick, Set<LivingEntity> hit) {}

    /** Only of the running tick and the one before, so nobody is kept here. Server thread only. */
    private static final List<Landed> LANDED = new ArrayList<>();
    private static final OncePerSwing PIERCED = new OncePerSwing();

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(Pierce::afterHitDealt);
        NeoForge.EVENT_BUS.addListener(Pierce::afterServerTick);
    }

    /** Server, battle mode. The final damage of a hit is known. */
    private static void afterHitDealt(DealDamageEvent.Post event) {
        if (!(event.getEntityPatch().getOriginal() instanceof ServerPlayer player) || !(event.getModifiedDamage() > 0.0F)
                || EnergySkill.CRUSHING_TOUCH.has(player) || EnergySkill.PHANTOM_REACH.has(player) // They come in place of it.
                || PIERCED.isDoneInSwing(player) || !isItsBlow(event.getEntityPatch(), event.getDamageSource())) {
            return;
        }
        PIERCED.done(player);
        LANDED.add(new Landed(player, event.getTarget(), event.getModifiedDamage(), player.server.getTickCount(), new HashSet<>()));
    }

    /** Server, battle mode. Is this damage a blow the skill is for: his own fist, not what the mod adds to it? The variations ask the same. */
    static boolean isItsBlow(LivingEntityPatch<?> patch, EpicFightDamageSource source) {
        return patch.getOriginal() instanceof ServerPlayer player && !DivergentFist.isStriking() && !HitSplash.isStriking()
            && MeleeHits.isBlowOf(source, player) && isItsBlow(patch, source.getAnimation());
    }

    /** The same for the clip of a blow that has met nobody yet: an ordinary attack, with his skill and the key on. */
    static boolean isItsBlow(LivingEntityPatch<?> patch, @Nullable AnimationAccessor<? extends StaticAnimation> clip) {
        return patch.getOriginal() instanceof ServerPlayer player
            && EnergySkill.PIERCE.has(player) && StartedSkills.pierces(player) && !CursedRun.isBlowOutOfIt(player)
            && FightingStyleEffects.ordinaryHitOf(patch, clip).filter(hit -> hit != OrdinaryHit.ZONE && hit != OrdinaryHit.PUNISH).isPresent();
    }

    private static void afterServerTick(ServerTickEvent.Post event) {
        if (LANDED.isEmpty()) {
            return;
        }
        for (Landed blow : LANDED) {
            ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(blow.player(), ServerPlayerPatch.class);
            if (patch != null) {
                blow.hit().addAll(patch.getCurrentlyActuallyHitEntities());
            }
        }
        List<Landed> due = LANDED.stream().filter(blow -> event.getServer().getTickCount() - blow.tick() >= WAITS_TICKS).toList();
        LANDED.removeAll(due);
        for (Landed blow : due) {
            if (!blow.player().isRemoved()) {
                pierces(blow.player(), blow.target(), blow.damage(), blow.hit());
            }
        }
    }

    /**
     * Server. A blow of this player went through this enemy: scratches the ones beside him, and takes the price if it scratched
     * anybody. Public for the GameTests.
     *
     * @param damage what the blow did in the end
     * @param hit    whom the swing has hit by itself
     * @return whom it scratched
     */
    public static List<LivingEntity> pierces(ServerPlayer player, LivingEntity target, float damage, Collection<? extends LivingEntity> hit) {
        float share = EnergyRules.pierced(damage, SorceryConfig.ENERGY_SKILLS.pierceShare.get().floatValue(), SorceryConfig.ENERGY_SKILLS.pierceMost.get().floatValue());
        // Above its most a harder blow scratches no more, so it does not cost more either.
        float counted = share / SorceryConfig.ENERGY_SKILLS.pierceShare.get().floatValue();
        if (share <= 0.0F || !EnergySkill.PIERCE.canPay(player, counted)) {
            return List.of();
        }
        List<LivingEntity> scratched = beside(player, target, hit).stream()
            .filter(other -> Prick.hurts(player, other, DAMAGE_TYPE, share)).toList();
        if (!scratched.isEmpty() && EnergySkill.PIERCE.pay(player, counted)) {
            float flinch = SorceryConfig.ENERGY_SKILLS.pierceFlinchSeconds.get().floatValue();
            scratched.stream().filter(LivingEntity::isAlive).forEach(other -> Stuns.apply(other, flinch));
            SpecialFx.pierced(player, target, scratched);
            EnergyVoice.flaresUp(player);
            FightLog.note(player, "Pierce: " + NumberText.oneDecimal(share) + " to each of " + scratched.size() + " beside " + target.getName().getString() + ".");
        }
        return scratched;
    }

    /** The nearest enemies beside the one he hit, with no wall between: not himself, not the target, nobody the swing hit too. */
    private static List<LivingEntity> beside(ServerPlayer player, LivingEntity target, Collection<? extends LivingEntity> hit) {
        double reach = SorceryConfig.ENERGY_SKILLS.pierceReach.get();
        return target.level().getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(reach + 1.0, 1.0, reach + 1.0),
                other -> other != target && other != player && other.isAlive() && !hit.contains(other) && BlowTargets.isEnemy(player, other)
                    && EnergyRules.isBeside(other.position().distanceTo(target.position()), reach, target.getBbWidth(), other.getBbWidth())
                    && target.hasLineOfSight(other))
            .stream().sorted(Comparator.comparingDouble(other -> other.distanceToSqr(target)))
            .limit(SorceryConfig.ENERGY_SKILLS.pierceTargets.get()).toList();
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return SkillKey.isOn(player) ? "the next attack scratches the enemies beside its target" : "ready; needs the skill key";
    }
}
