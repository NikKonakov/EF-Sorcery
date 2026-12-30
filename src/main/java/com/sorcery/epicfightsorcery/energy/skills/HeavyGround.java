package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.AttributeMark;
import com.sorcery.epicfightsorcery.combat.rules.BlowTargets;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.skills.HeavyGroundState.Mire;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Heavy Ground: he lands from a height with the skill key on, and the ground round that place becomes a mire of cursed energy. Enemies in it walk half as
 * fast and cannot jump, which takes the leap from a spider and the speed from a small zombie. This class is the effect on the enemy and the rule.
 */
public final class HeavyGround extends AttributeMark {
    private static final int COLOR = 0x3A1B7A;
    /** Renewed while he stands in it, so it ends a moment after he has left. */
    private static final int HOLDS_TICKS = 8;
    private static final int RENEWED_AT = 3;
    /** Feet so far above or below its middle are still in it: it follows a step in the ground. */
    private static final double HIGH = 1.2;
    /** A leap begins below this height above the floor. Whoever is higher was thrown up by a blow, and that is the player's own work. */
    private static final double LEAP_BEGINS = 0.7;

    public HeavyGround() {
        super("heavy_ground", COLOR, Map.of(Attributes.MOVEMENT_SPEED, () -> 1.0 - SorceryConfig.ENERGY_SKILLS.heavyGroundSlower.get(), Attributes.JUMP_STRENGTH, () -> 0.0));
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
    }

    /** Server, once a tick. Public for the GameTests. */
    public static void tick(ServerPlayer player) {
        if (!EnergySkill.HEAVY_GROUND.has(player)) {
            player.removeData(SorceryAttachments.HEAVY_GROUND);
            return;
        }
        HeavyGroundState state = player.getData(SorceryAttachments.HEAVY_GROUND);
        boolean caught = player.isInWater() || player.onClimbable() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying;
        double fallen = state.landsFrom(player.getY(), player.onGround(), caught);
        if (fallen >= SorceryConfig.ENERGY_SKILLS.heavyGroundFall.get()) {
            lands(player, state, fallen);
        }
        state.mire().ifPresent(mire -> {
            if (player.level().dimension() != mire.dimension() || player.level().getGameTime() >= mire.until()) {
                state.isGone();
            } else {
                holds(player, mire);
            }
        });
    }

    private static void lands(ServerPlayer player, HeavyGroundState state, double fallen) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        // The landing of a special or of a blow is a part of that move.
        if (patch == null || SpecialPress.styleInHand(patch).isEmpty() || patch.getEntityState().inaction() || !EnergySkill.HEAVY_GROUND.takesWithTheKey(player)) {
            return;
        }
        double reach = SorceryConfig.ENERGY_SKILLS.heavyGroundReach.get();
        int ticks = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.heavyGroundSeconds.get());
        state.lies(new Mire(player.level().dimension(), player.position(), reach, player.level().getGameTime() + ticks));
        SpecialFx.groundTurnsHeavy(player, reach, ticks);
        EnergyVoice.flaresUp(player);
        FightLog.add(player, "Heavy ground for " + NumberText.oneDecimal(NumberText.inSeconds(ticks)) + " s", "After a fall of " + NumberText.oneDecimal((float) fallen) + " blocks.");
    }

    private static void holds(ServerPlayer player, Mire mire) {
        Vec3 middle = mire.middle();
        for (LivingEntity other : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(middle, middle).inflate(mire.reach(), HIGH, mire.reach()),
                other -> other.isAlive() && BlowTargets.isEnemy(player, other) && other.position().subtract(middle).horizontalDistance() <= mire.reach()
                    && Math.abs(other.getY() - middle.y) <= HIGH)) {
            MobEffectInstance mired = other.getEffect(SorceryEffects.HEAVY_GROUND);
            if (mired == null || mired.endsWithin(RENEWED_AT)) {
                other.addEffect(new MobEffectInstance(SorceryEffects.HEAVY_GROUND, HOLDS_TICKS, 0, false, false, true), player);
            }
            // A spider and a wolf do not jump, they give themselves a speed upwards, which no value of theirs takes away.
            Vec3 goes = other.getDeltaMovement();
            if (goes.y > 0.0 && !other.onGround() && other.hurtTime == 0 && other.getY() - middle.y < LEAP_BEGINS && other.hasEffect(SorceryEffects.HEAVY_GROUND)) {
                other.setDeltaMovement(0.0, 0.0, 0.0);
                other.hasImpulse = true;
            }
        }
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return player.getExistingData(SorceryAttachments.HEAVY_GROUND).flatMap(HeavyGroundState::mire)
            .map(mire -> NumberText.oneDecimal(NumberText.inSeconds((int) (mire.until() - player.level().getGameTime()))) + " s").orElse("none");
    }
}
