package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Comparator;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

/**
 * Kept as an idea and switched off in the game ({@code docs/archive/unused-moves/redirect.md}); a tester has it with its switch in the test menu.
 * <p>
 * Redirect: a parry with the skill key on leads the blow into the enemy who stands beside
 * the attacker. That one takes the blow and staggers, and for a few seconds the two fight each other and leave the player
 * alone. With nobody beside the attacker, with too little energy, or with the key up it is the plain parry and nothing is paid.
 * <p>
 * The parry itself stays whole: the attacker staggers as after every parry. What the Redirect takes in exchange is the
 * parry's Focus: one parry is blue or violet, not both ({@code combat/guard/CeGuardSkill}).
 * <p>
 * Only a mob leads and is led, and never a boss, a golem or a creeper. The blow is the attacker's own ({@link Mob#doHurtTarget}): his strength, in
 * his name, so nothing of it counts as a blow of the player. An arrow is not led: its archer is far away.
 */
public final class Redirect {
    private Redirect() {}

    /**
     * Who a mob fights in place of the player, and for how long still.
     *
     * @param foe       the entity id of the other one
     * @param ticksLeft ticks until he remembers the player
     */
    public record Quarrel(int foe, int ticksLeft) {
        /** He quarrels with nobody. */
        public static final Quarrel NONE = new Quarrel(0, 0);
    }

    /** The last blow that was led away: who parried, who struck, and when. Server thread only; {@link Thorns} asks in the same tick. */
    private static int ledBy;
    private static int ledFrom;
    private static long ledAt = Long.MIN_VALUE;

    /** Server: has a parry of this player led a blow of this attacker away in this very tick? */
    public static boolean hasJustLed(ServerPlayer player, LivingEntity attacker) {
        return ledAt == player.level().getGameTime() && ledBy == player.getId() && ledFrom == attacker.getId();
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(Redirect::afterHisTick);
    }

    /**
     * Server. A blow of this attacker was parried just now: is it led away? Call it before the attacker staggers, while the
     * blow is still his. Takes the price if it is.
     */
    public static boolean leads(ServerPlayer player, LivingEntity attacker) {
        if (!EnergyRules.comes(EnergySkill.REDIRECT.has(player), SkillKey.isOn(player), EnergySkill.REDIRECT.canPay(player))
                || !(attacker instanceof Mob striker) || !canBeLed(striker) || striker.getAttribute(Attributes.ATTACK_DAMAGE) == null) {
            return false;
        }
        Optional<Mob> beside = beside(player, striker);
        // His own blow, with his own strength. It may come to nothing, right after another hit: then it is a plain parry.
        if (beside.isEmpty() || !striker.doHurtTarget(beside.get()) || !EnergySkill.REDIRECT.pay(player)) {
            return false;
        }
        Mob other = beside.get();
        ledBy = player.getId();
        ledFrom = striker.getId();
        ledAt = player.level().getGameTime();
        Stuns.apply(other, SorceryConfig.ENERGY_SKILLS.redirectStunSeconds.get().floatValue());
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.redirectSeconds.get());
        if (other.isAlive() && ticks > 0) {
            quarrel(striker, other, ticks);
            quarrel(other, striker, ticks);
        }
        SpecialFx.blowLedAway(player, striker, other, isQuarrelling(striker) ? ticks : 0);
        FightLog.note(player, "Redirect: the blow of " + striker.getName().getString() + " went into " + other.getName().getString() + ".");
        return true;
    }

    /**
     * As it was shown to the author: bosses and golems are not led. A creeper is left out too: led to a quarrel he would walk
     * up to the other one and blow up beside the player.
     */
    private static boolean canBeLed(Mob mob) {
        return mob.isAlive() && !mob.getType().is(Tags.EntityTypes.BOSSES) && !(mob instanceof AbstractGolem) && !(mob instanceof Creeper);
    }

    /** The nearest enemy of the player who stands beside the attacker. */
    private static Optional<Mob> beside(ServerPlayer player, Mob attacker) {
        double reach = SorceryConfig.ENERGY_SKILLS.redirectReach.get();
        return player.level().getEntitiesOfClass(Mob.class, attacker.getBoundingBox().inflate(reach + 1.0, 1.0, reach + 1.0),
                other -> other != attacker && canBeLed(other) && BlowTargets.isEnemy(player, other)
                    && EnergyRules.isBeside(other.position().distanceTo(attacker.position()), reach, attacker.getBbWidth(), other.getBbWidth()))
            .stream().min(Comparator.comparingDouble(other -> other.distanceToSqr(attacker)));
    }

    private static void quarrel(Mob mob, Mob foe, int ticks) {
        mob.setData(SorceryAttachments.QUARREL, new Quarrel(foe.getId(), ticks));
        mob.setTarget(foe);
    }

    /** Server: does this mob fight another one in place of the player? */
    public static boolean isQuarrelling(Entity mob) {
        return mob.hasData(SorceryAttachments.QUARREL) && mob.getData(SorceryAttachments.QUARREL).ticksLeft() > 0;
    }

    private static void afterHisTick(EntityTickEvent.Post event) {
        // The event runs for every entity on both sides; nearly always it ends at this line.
        if (event.getEntity().hasData(SorceryAttachments.QUARREL) && event.getEntity() instanceof Mob mob && !mob.level().isClientSide()) {
            quarrelTick(mob);
        }
    }

    /**
     * One tick of a quarrel. While it lasts he keeps to his foe, whatever his own goals pick. When the time is up, or the foe
     * is gone, he forgets him: his goals find the player again by themselves.
     */
    public static void quarrelTick(Mob mob) {
        Quarrel quarrel = mob.getData(SorceryAttachments.QUARREL);
        Entity foe = mob.level().getEntity(quarrel.foe());
        if (quarrel.ticksLeft() > 1 && foe instanceof LivingEntity living && living.isAlive()) {
            mob.setData(SorceryAttachments.QUARREL, new Quarrel(quarrel.foe(), quarrel.ticksLeft() - 1));
            if (mob.getTarget() != living) {
                mob.setTarget(living);
            }
            return;
        }
        mob.removeData(SorceryAttachments.QUARREL);
        if (mob.getTarget() == foe) {
            mob.setTarget(null);
        }
        if (mob.getLastHurtByMob() == foe) {
            // Or the goal that answers a blow would send him at the foe again.
            mob.setLastHurtByMob(null);
        }
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        return !EnergySkill.REDIRECT.canPay(player) ? "too little energy: the plain parry comes"
            : SkillKey.isOn(player) ? "the next parry beside a second enemy leads the blow into him" : "ready; needs the skill key";
    }
}
