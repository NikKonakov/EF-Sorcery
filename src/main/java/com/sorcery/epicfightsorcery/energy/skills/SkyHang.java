package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.rules.AttributeMark;
import com.sorcery.epicfightsorcery.combat.rules.OncePerSwing;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import java.util.Map;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.event.EpicFightEventHooks;
import yesman.epicfight.api.event.types.entity.DealDamageEvent;

/**
 * The Sky Hang: a blow in the air with the skill key on takes the weight from him and from the enemy he has thrown up, so the next blow finds both of them
 * still there. This class is the effect, whose modifier of the weight the game tells every client by itself, and the moment it comes.
 */
public final class SkyHang extends AttributeMark {
    private static final int COLOR = 0x9A6BFF;
    /** What is left of a speed ahead: they hang beside each other and do not drift apart. */
    private static final double DRIFTS = 0.3;

    private static final OncePerSwing HANGS = new OncePerSwing();

    public SkyHang() {
        super("sky_hang", COLOR, Map.of(Attributes.GRAVITY, () -> 0.0));
    }

    /** Call once from the mod's set-up. */
    public static void register() {
        EpicFightEventHooks.Entity.DELIVER_DAMAGE_POST.registerEvent(SkyHang::afterHitDealt);
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                look(player);
            }
        });
    }

    /** Server, once a tick: on the ground he has all of them again, and his weight at once. Public for the GameTests. */
    public static void look(ServerPlayer player) {
        if (player.hasData(SorceryAttachments.SKY_HANGS) && (player.onGround() || player.isInWater() || player.getAbilities().flying)) {
            player.removeData(SorceryAttachments.SKY_HANGS);
            player.removeEffect(SorceryEffects.SKY_HANG);
        }
    }

    private static void afterHitDealt(DealDamageEvent.Post event) {
        if (event.getEntityPatch().getOriginal() instanceof ServerPlayer player && event.getModifiedDamage() > 0.0F && OrdinaryBlow.isIt(event.getEntityPatch(), event.getDamageSource())) {
            strikes(player, event.getTarget());
        }
    }

    /** Server. His blow has met this enemy. One blow is paid once, however many it meets. Public for the GameTests. */
    public static void strikes(ServerPlayer player, LivingEntity target) {
        if (player.onGround() || player.isInWater() || player.getAbilities().flying) {
            return;
        }
        if (!HANGS.isDone(player)) {
            if (left(player) <= 0 || !EnergySkill.SKY_HANG.takesWithTheKey(player)) {
                return;
            }
            HANGS.done(player);
            player.setData(SorceryAttachments.SKY_HANGS, player.getData(SorceryAttachments.SKY_HANGS) + 1);
            hangs(player, player);
            CursedJump.tellHisClient(player);
            FightLog.note(player, "Sky hang: held up, " + left(player) + " left.");
        }
        if (target.isAlive() && !target.onGround()) {
            hangs(player, target);
        }
    }

    private static void hangs(ServerPlayer player, LivingEntity body) {
        body.addEffect(new MobEffectInstance(SorceryEffects.SKY_HANG, EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.skyHangSeconds.get()), 0, false, false, false), player);
        Vec3 goes = body.getDeltaMovement();
        body.setDeltaMovement(goes.x * DRIFTS, 0.0, goes.z * DRIFTS);
        body.hasImpulse = true;
    }

    private static int left(ServerPlayer player) {
        return (int) Math.round(SorceryConfig.ENERGY_SKILLS.skyHangMost.get()) - player.getExistingData(SorceryAttachments.SKY_HANGS).orElse(0);
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return left(player) + " blows left in the air";
    }
}
