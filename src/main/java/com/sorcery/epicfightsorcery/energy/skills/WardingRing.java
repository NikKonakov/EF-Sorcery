package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.guard.CeGuardSkill;
import com.sorcery.epicfightsorcery.combat.rules.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorceryTags;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.HitByProjectileEvent;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Warding Ring: with the skill key and the sneak key, the special key draws a ring on the ground round him. While he stands in it, the first blow
 * or shot that would hit him is parried by itself, from behind too, and harmful effects go and do not come. It stays where it was drawn, so a Sorcerer
 * who wants its help gives up his ground for it. The sneaking is his movement: it has no clip.
 * <p>
 * A parry of the ring is worth what his own is ({@link CeGuardSkill#parriedForHim}), and it stops only what a guard could stop. A raised guard
 * comes first, so the ring is not used up by a blow he meets himself.
 */
public final class WardingRing {
    private WardingRing() {}

    /** After the guard and the moves that protect him (0), before what counts a blow that was not stopped (-100). */
    private static final int AFTER_HIS_OWN_DEFENCE = -50;
    /** How far above or below the ring he may be, in blocks: a plain jump stays in it. */
    private static final double HIGH = 2.0;
    /** Where on him a shot is stopped, above his feet. */
    private static final double CHEST = 1.2;
    /** A stopped shot loses its force: its speed outward and upward, in blocks a tick. */
    private static final double SHOT_OUT = 0.25;
    private static final double SHOT_UP = 0.25;
    /** A shot stays so far from a wall the ring reaches into. */
    private static final double OFF_THE_WALL = 0.3;

    /**
     * A ring on the ground.
     *
     * @param until     the game time at which it is gone
     * @param hasParried it has done so once, and only keeps effects off since
     */
    public record Drawn(ResourceKey<Level> dimension, Vec3 middle, double reach, long until, boolean hasParried) {}

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.TAKE_DAMAGE_INCOME.registerEvent(WardingRing::beforeABlow, AFTER_HIS_OWN_DEFENCE);
        EpicFightEventHooks.Entity.HIT_BY_PROJECTILE.registerEvent(WardingRing::beforeAShot, AFTER_HIS_OWN_DEFENCE);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((MobEffectEvent.Applicable event) -> {
            if (event.getEntity() instanceof ServerPlayer player && isHarmful(event.getEffectInstance()) && around(player).isPresent()) {
                event.setResult(MobEffectEvent.Applicable.Result.DO_NOT_APPLY);
            }
        });
    }

    /** Server. The special key is pressed with the sneak key: does the ring come in place of the stance? Takes nothing yet. */
    public static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return EnergyRules.comes(EnergySkill.WARDING_RING.has(player), SkillKey.isOn(player), EnergySkill.WARDING_RING.canPay(player))
            && rest(player) == Rest.OVER && SpecialPress.styleInHand(patch).isPresent() && SpecialPress.standsFree(patch);
    }

    /** Server. He draws it where he stands. It guards from this moment on. */
    public static void begins(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        if (!EnergySkill.WARDING_RING.pay(player)) {
            return;
        }
        long now = player.level().getGameTime();
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.wardingRingSeconds.get());
        double reach = SorceryConfig.ENERGY_SKILLS.wardingRingReach.get();
        player.setData(SorceryAttachments.WARDING_RING, Optional.of(new Drawn(player.level().dimension(), player.position(), reach, now + ticks, false)));
        player.setData(SorceryAttachments.RING_DRAWN_AT, now);
        SpecialFx.ringDrawn(player, player.position(), (float) reach, ticks);
        EnergyVoice.flaresUp(player);
        FightLog.note(player, "Warding ring: drawn for " + NumberText.oneDecimal(NumberText.inSeconds(ticks)) + " s.");
        cleanses(player);
    }

    /** Server, for {@code combat/cooldown/Cooldown}. It runs from the drawing, so while the ring lies there too. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.RING_DRAWN_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.RING_DRAWN_AT),
            EnergyRules.ticks(SorceryConfig.BALANCE.rest(SorceryConfig.ENERGY_SKILLS.wardingRingRestSeconds.get()))) : Rest.OVER;
    }

    /** Server, for {@code combat/cooldown/Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.RING_DRAWN_AT);
    }

    /** Server, once a tick: is the ring gone, and does something harmful sit on him? Public for the GameTests. */
    public static void look(ServerPlayer player) {
        Optional<Drawn> ring = of(player);
        if (ring.isEmpty()) {
            return;
        }
        if (player.level().getGameTime() >= ring.get().until() || !player.isAlive() || player.level().dimension() != ring.get().dimension()) {
            player.removeData(SorceryAttachments.WARDING_RING);
        } else if (around(player).isPresent()) {
            cleanses(player);
        }
    }

    private static Optional<Drawn> of(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.WARDING_RING).flatMap(ring -> ring);
    }

    /** His ring, if he stands in it. */
    private static Optional<Drawn> around(ServerPlayer player) {
        return of(player).filter(ring -> player.level().dimension() == ring.dimension() && player.level().getGameTime() < ring.until()
            && Math.abs(player.getY() - ring.middle().y) <= HIGH && player.position().subtract(ring.middle()).horizontalDistance() <= ring.reach());
    }

    private static boolean isHarmful(MobEffectInstance effect) {
        return effect.getEffect().value().getCategory() == MobEffectCategory.HARMFUL;
    }

    private static void cleanses(ServerPlayer player) {
        List<MobEffectInstance> harmful = player.getActiveEffects().stream().filter(WardingRing::isHarmful).toList();
        for (MobEffectInstance effect : harmful) {
            player.removeEffect(effect.getEffect());
            FightLog.note(player, "Warding ring takes off " + effect.getEffect().value().getDisplayName().getString() + ".");
        }
    }

    private static void beforeABlow(TakeDamageEvent.Income event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        Optional<Drawn> ring = around(player).filter(drawn -> !drawn.hasParried());
        if (ring.isEmpty()) {
            return;
        }
        LivingEntity attacker = ForearmBlock.stopFromAnySide(patch, event, SorcerySounds.PARRY_HIT.get());
        if (attacker != null) {
            Vec3 out = attacker.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
            CeGuardSkill.parriedForHim(player, attacker, attacker);
            parries(player, ring.get(), out, attacker.getName().getString());
        }
    }

    private static void beforeAShot(HitByProjectileEvent event) {
        if (!(event.getEntityPatch() instanceof ServerPlayerPatch patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        Projectile shot = event.getProjectile();
        Optional<Drawn> ring = around(player).filter(drawn -> !drawn.hasParried());
        // The same shots his arm would not stop either (ShotAside): they break or come back.
        if (ring.isEmpty() || shot.getOwner() == player || Ricochet.isHeld(shot) || SentShot.isSpear(shot) || shot.getType().is(SorceryTags.NOT_WAVED_ASIDE)) {
            return;
        }
        event.cancel();
        Vec3 out = parries(player, ring.get(), shot.getDeltaMovement().multiply(-1.0, 0.0, -1.0), shot.getName().getString());
        shot.setPos(atTheEdge(player, ring.get(), out));
        shot.setDeltaMovement(out.scale(SHOT_OUT).add(0.0, SHOT_UP, 0.0));
        // The clients have to hear of the new way at once.
        shot.hasImpulse = true;
        shot.hurtMarked = true;
        CeGuardSkill.parriedForHim(player, shot.getOwner(), null);
    }

    /** @param towards where it came from, seen from him. @return the same way, level and one block long */
    private static Vec3 parries(ServerPlayer player, Drawn ring, Vec3 towards, String what) {
        Vec3 out = towards.lengthSqr() > 1.0E-6 ? towards.normalize() : Vec3.directionFromRotation(0.0F, player.getYRot());
        player.setData(SorceryAttachments.WARDING_RING, Optional.of(new Drawn(ring.dimension(), ring.middle(), ring.reach(), ring.until(), true)));
        SpecialFx.ringParries(player, atTheEdge(player, ring, out), out);
        EnergyVoice.atAGuard(player);
        FightLog.add(player, "The ring parries " + what, "That was its one parry. It keeps harmful effects off him until its time is over.");
        return out;
    }

    /** Where a way out of his chest crosses the edge of the ring, or shortly before a wall that stands nearer. */
    private static Vec3 atTheEdge(ServerPlayer player, Drawn ring, Vec3 out) {
        Vec3 chest = player.position().add(0.0, CHEST, 0.0);
        Vec3 edge = chest.add(out.scale(EnergyRules.toTheEdge(chest.x - ring.middle().x, chest.z - ring.middle().z, out.x, out.z, ring.reach())));
        HitResult wall = player.level().clip(new ClipContext(chest, edge, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        return wall.getType() == HitResult.Type.MISS ? edge : wall.getLocation().subtract(out.scale(Math.min(OFF_THE_WALL, wall.getLocation().distanceTo(chest))));
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with his ring. */
    static String panelWords(ServerPlayer player) {
        return of(player).map(ring -> (around(player).isPresent() ? "in it, " : "outside it, ")
                + NumberText.oneDecimal(NumberText.inSeconds((int) (ring.until() - player.level().getGameTime()))) + " s, " + (ring.hasParried() ? "has parried" : "will parry"))
            .orElse("none drawn");
    }
}
