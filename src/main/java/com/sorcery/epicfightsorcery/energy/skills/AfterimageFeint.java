package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.world.entity.AfterimageDecoy;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.memory.MemoryStatus;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;

/**
 * The Afterimage Feint: the dodge back with the skill key leaves an image of him where he stood, and the mobs that were after him go for it. Whoever strikes
 * it is caught in its burst and staggers with everybody beside it. It hurts nobody.
 */
public final class AfterimageFeint {
    private AfterimageFeint() {}

    private static final int BURSTS_TICKS = 6;

    /** Call once from the mod's set-up. */
    public static void register() {
        // The image stands between him and his enemy: what he shoots goes on through it.
        NeoForge.EVENT_BUS.addListener((ProjectileImpactEvent event) -> {
            if (event.getRayTraceResult() instanceof EntityHitResult hit && hit.getEntity() instanceof AfterimageDecoy decoy
                    && decoy.owner() != null && event.getProjectile().getOwner() == decoy.owner()) {
                event.setCanceled(true);
            }
        });
    }

    /** Server. A dodge back begins, and he still stands where he began it. */
    public static void backDodgeBegins(ServerPlayer player) {
        // StartedSkills is asked in every case: its mark is for this one dodge.
        boolean asks = StartedSkills.dodgeAsks(player);
        if (!asks || !EnergySkill.AFTERIMAGE_FEINT.has(player) || rest(player) != Rest.OVER || !EnergySkill.AFTERIMAGE_FEINT.pay(player)) {
            return;
        }
        player.getData(SorceryAttachments.CURSED_RUN).pressIsSpent();
        player.setData(SorceryAttachments.FEINTED_AT, player.level().getGameTime());
        AfterimageDecoy decoy = new AfterimageDecoy(SorceryEntities.AFTERIMAGE_DECOY.get(), player.level());
        decoy.standsFor(player, EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.afterimageFeintSeconds.get()));
        double reach = SorceryConfig.ENERGY_SKILLS.afterimageFeintLures.get();
        List<Mob> lured = player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(reach),
            mob -> mob.isAlive() && mob.getTarget() == player && mob.distanceTo(player) <= reach);
        decoy.lures(lured);
        // Into the world before the moment is sent: a client looks for it as soon as it hears of the image.
        player.level().addFreshEntity(decoy);
        lured.forEach(mob -> aimsAt(mob, decoy));
        SpecialFx.leavesAnImage(player, decoy);
        EnergyVoice.flaresUp(player);
        FightLog.add(player, "Afterimage feint: " + lured.size() + " go for it", "Mobs within " + reach + " blocks that were after him.");
    }

    /** Server. This mob goes for somebody else from now on. */
    public static void aimsAt(Mob mob, LivingEntity target) {
        mob.setTarget(target);
        // A mob with a brain, such as a piglin, reads its target from there and not from the field.
        if (mob.getBrain().checkMemory(MemoryModuleType.ATTACK_TARGET, MemoryStatus.REGISTERED)) {
            mob.getBrain().setMemory(MemoryModuleType.ATTACK_TARGET, target);
        }
    }

    /** Server. Somebody has struck the image: it bursts, and is gone. */
    public static void isStruck(AfterimageDecoy decoy, ServerPlayer player) {
        double reach = SorceryConfig.ENERGY_SKILLS.afterimageFeintReach.get();
        float seconds = SorceryConfig.ENERGY_SKILLS.afterimageFeintStagger.get().floatValue();
        List<LivingEntity> beside = player.level().getEntitiesOfClass(LivingEntity.class, decoy.getBoundingBox().inflate(reach),
            other -> other != player && other.isAlive() && other.distanceTo(decoy) <= reach && BlowTargets.isMeant(player, other));
        // First gone, then the stagger: the mobs look for a target anew, and a second blow of the same swing meets nothing.
        decoy.goesAway();
        int staggered = 0;
        for (LivingEntity other : beside) {
            staggered += Stuns.stagger(other, seconds) ? 1 : 0;
        }
        SpecialFx.energyRunsOut(player, decoy.position(), reach, BURSTS_TICKS);
        FightLog.add(player, "The image bursts: " + staggered + " stagger", beside.size() + " enemies within " + reach + " blocks of it.");
    }

    /** Both sides, for {@code combat/cooldown/Cooldown}. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.FEINTED_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.FEINTED_AT),
            EnergyRules.ticks(SorceryConfig.BALANCE.rest(SorceryConfig.ENERGY_SKILLS.afterimageFeintRestSeconds.get()))) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.FEINTED_AT);
    }
}
