package com.sorcery.epicfightsorcery.combat;

import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingKnockBackEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The hold for everybody Epic Fight does not animate: slimes, chickens, mobs of other mods. They have no flinch to play, so
 * {@link HoldStun} could not hold them, and they hopped away between the two parts of a special (the author, Dec 26: "the first
 * phase stuns him, so that he can't move, and the second phase hits him").
 * <p>
 * Such a one stands where he is: he neither walks nor jumps nor thinks ({@code mixin/LivingEntityMixin} gives the game's own
 * answer "he cannot move"), nothing knocks him back, his touch does not hurt, and in the air he falls straight down. It ends by itself after its ticks. They
 * are counted in his own ticks, and nothing is saved: after a reload he is free.
 * <p>
 * {@link HoldStun} alone decides when and how long. Players and bosses are never held here. Server thread only.
 */
public final class HeldStill {
    private HeldStill() {}

    /** Called once by {@link HoldStun#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(HeldStill::afterHisTick);
        NeoForge.EVENT_BUS.addListener(HeldStill::beforeHeHurts);
        NeoForge.EVENT_BUS.addListener(HeldStill::beforeHeIsPushed);
    }

    /** Is this somebody only this class can hold? */
    static boolean fits(LivingEntity target) {
        return target.isAlive() && !(target instanceof Player) && !target.getType().is(Tags.EntityTypes.BOSSES)
            && !target.hasEffect(EpicFightMobEffects.STUN_IMMUNITY)
            && EpicFightCapabilities.getEntityPatch(target, LivingEntityPatch.class) == null;
    }

    /** From now on he stands still for so many ticks; when he does already, the longer time counts. */
    static void hold(LivingEntity target, int ticks) {
        if (ticks <= 0) {
            return;
        }
        target.setData(SorceryAttachments.HELD_STILL, Math.max(ticks, ticksLeft(target)));
        target.setDeltaMovement(0.0, Math.min(0.0, target.getDeltaMovement().y), 0.0);
        target.hurtMarked = true;
    }

    /** He can act again. */
    static void letGo(LivingEntity target) {
        target.removeData(SorceryAttachments.HELD_STILL);
    }

    static int ticksLeft(LivingEntity target) {
        return target.hasData(SorceryAttachments.HELD_STILL) ? target.getData(SorceryAttachments.HELD_STILL) : 0;
    }

    /** Asked by the mixin in every tick of every living thing. */
    public static boolean isHeld(LivingEntity target) {
        return ticksLeft(target) > 0;
    }

    private static void afterHisTick(EntityTickEvent.Post event) {
        // The event runs for every entity on both sides; nearly always it ends at this line.
        if (!event.getEntity().hasData(SorceryAttachments.HELD_STILL)) {
            return;
        }
        int left = event.getEntity().getData(SorceryAttachments.HELD_STILL) - 1;
        if (left > 0) {
            event.getEntity().setData(SorceryAttachments.HELD_STILL, left);
        } else {
            event.getEntity().removeData(SorceryAttachments.HELD_STILL);
        }
    }

    /** A slime hurts whoever touches it, also while it can do nothing. */
    private static void beforeHeHurts(LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() instanceof LivingEntity by && isHeld(by)) {
            event.setCanceled(true);
        }
    }

    /** The game's own push of a hit. A push of a special does not come this way. */
    private static void beforeHeIsPushed(LivingKnockBackEvent event) {
        if (isHeld(event.getEntity())) {
            event.setCanceled(true);
        }
    }
}
