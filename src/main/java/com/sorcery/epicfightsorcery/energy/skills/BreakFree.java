package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState.Rest;
import com.sorcery.epicfightsorcery.combat.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.gameasset.Animations;
import yesman.epicfight.registry.entries.EpicFightMobEffects;
import yesman.epicfight.skill.SkillContainer;
import yesman.epicfight.skill.SkillSlots;
import yesman.epicfight.skill.dodge.DodgeSkill;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Breaking free (the author: "the quick recovery will do, but it needs a cooldown, half a
 * minute for example, so that it is no free card out of every situation"): the dodge key in a stun or on the floor puts a
 * Sorcerer back into the fight for a part of his bar. Standing he goes straight into the dodge he asked for; lying he
 * kips up; in the air he treads on it and his flight ends there. For a moment afterwards no blow stuns him again, though it still hurts. Then the skill rests.
 * <p>
 * Only the stuns named in {@link #stuns} can be broken. Every other clip that holds a player is a grab of something
 * big, such as a boss: it does not let go for cursed energy. While the picture of a Black Flash holds him nothing can be
 * broken either ({@link FlashHold}): nothing hurts him in that time, and its throw is still to come.
 * <p>
 * What else comes with it is the variation he has chosen ({@link BreakFreeForm}).
 * <p>
 * The client sees the press ({@code client/BreakFreeKey}); the server looks again and pays. The rest is counted on the
 * server and told to the player's own client ({@link Cooldown#BREAK_FREE}), which leaves the key alone meanwhile.
 */
public final class BreakFree {
    private BreakFree() {}

    /**
     * The server hears of the press later than the player saw the stun, so there a stun may be this many ticks
     * nearer to its end.
     */
    private static final int LATE_BY_AT_MOST = 6;
    /** In its last ticks Epic Fight's knockdown clip gets him up by itself. */
    private static final int RISES_BY_HIMSELF = 16;

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(BreakFreePayload.TYPE, BreakFreePayload.STREAM_CODEC, BreakFree::onPress);
    }

    /** Both sides: is this Sorcerer held by something he can break, and long enough to be worth the price? */
    public static boolean canBeBroken(PlayerPatch<?> patch) {
        return canBeBroken(patch, 0);
    }

    private static boolean canBeBroken(PlayerPatch<?> patch, int lateBy) {
        Player player = patch.getOriginal();
        if (!EnergySkill.BREAK_FREE.has(player) || !patch.isEpicFightMode() || !player.isAlive() || player.isSpectator()
                || !player.onGround() && !isThrown(player) || player.isPassenger() || player.isInWater() || player.onClimbable() || FlashHold.isHeld(player)) {
            return false;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing == null || playing.isEnd()) {
            return false;
        }
        // By name: Epic Fight may hand out more than one accessor object for one clip, and "no clip" has no name at all.
        String clip = String.valueOf(playing.getRealAnimation().registryName());
        int shortest = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.breakFreeMinStunSeconds.get());
        return stuns().anyMatch(stun -> stun.registryName().toString().equals(clip))
            && ticksOfClip(playing) >= Math.max(1, shortest - lateBy);
    }

    /** In the air he can break free of what threw him. With wings or creative flight no throw carries him. */
    private static boolean isThrown(Player player) {
        return SorceryConfig.ENERGY_SKILLS.breakFreeInTheAir.get() && !player.isFallFlying() && !player.getAbilities().flying;
    }

    private static int ticksOfClip(AnimationPlayer playing) {
        return (int) Math.ceil(HoldStun.secondsOfClip(playing) * 20.0F);
    }

    /** The flinch, the stagger, the fall and the broken guard, Epic Fight's and the mod's own. */
    private static Stream<AnimationAccessor<?>> stuns() {
        return Stream.of(Animations.BIPED_HIT_SHORT, Animations.BIPED_HIT_LONG, Animations.BIPED_KNOCKDOWN,
            Animations.BIPED_COMMON_NEUTRALIZED, Animations.GREATSWORD_GUARD_BREAK,
            SorcerySpecials.THROWN, SorcerySpecials.THROWN_AFTER, SorcerySpecials.STAGGERED, SorcerySpecials.STAGGERED_NEAR, SorcerySpecials.BOUNCED);
    }

    /** Both sides: the skill has rested since he last broke free. */
    public static boolean hasRested(Player player) {
        return Cooldown.BREAK_FREE.isReady(player);
    }

    /** Server: ticks until he may break free again. */
    public static int restLeft(Player player) {
        return (int) Math.max(0L, rest(player).until() - player.level().getGameTime());
    }

    /** Server, for {@link Cooldown}. */
    public static Rest rest(Player player) {
        return player.hasData(SorceryAttachments.BROKE_FREE_AT) ? EnergyRules.rest(player.level().getGameTime(), player.getData(SorceryAttachments.BROKE_FREE_AT),
            BreakFreeForm.of(player).restTicks()) : Rest.OVER;
    }

    /** Server, for {@link Cooldown}. */
    public static void endRest(ServerPlayer player) {
        player.removeData(SorceryAttachments.BROKE_FREE_AT);
    }

    private static void onPress(BreakFreePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            press(player, payload.backward(), payload.yaw(), payload.way());
        }
    }

    /** The key was pressed. True when he is free. A press that comes too late, or while the skill rests, does nothing and costs nothing. */
    public static boolean press(ServerPlayer player, boolean backward, float yaw, float way) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null || !canBeBroken(patch, LATE_BY_AT_MOST)) {
            return false;
        }
        if (!hasRested(player)) {
            FightLog.note(player, "Breaking free rests for " + NumberText.oneDecimal(NumberText.inSeconds(restLeft(player))) + " s more.");
            return false;
        }
        boolean flies = !player.onGround();
        // At the end of a fall he is half up already and dodges like whoever stands.
        boolean lies = patch.getEntityState().knockDown() && ticksOfClip(patch.getAnimator().getPlayerFor(null)) > RISES_BY_HIMSELF;
        SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
        if (!flies && !lies && !(dodge.getSkill() instanceof DodgeSkill)) {
            return false;
        }
        BreakFreeForm form = BreakFreeForm.of(player);
        if (!form.skill().pay(player)) {
            return false;
        }
        player.setData(SorceryAttachments.BROKE_FREE_AT, player.level().getGameTime());
        int steady = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.breakFreeSteadySeconds.get());
        if (steady > 0) {
            // Blows hurt him, but none stops him. Without particles and without an icon.
            player.addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, steady, 0, false, false, false));
        }
        SpecialFx.brokeFree(player, steady);
        EnergyVoice.burstsOut(player);
        form.comesWithIt(player);
        if (flies) {
            // The dodge clips slide over a floor and there is none: his flight ends here, and he comes down on his feet.
            // A push he had asked for before the blow is off: the picture is the same and would bring it.
            CursedJump.state(player).takesThePush();
            patch.playAnimationSynchronized(SorceryBodyClips.AIR_PUSH_RIGHT, 0.0F);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            CursedJump.tellHisClient(player);
        } else if (lies) {
            patch.playAnimationSynchronized(SorceryBodyClips.KIP_UP, 0.0F);
        } else {
            // Past the question whether he may use a skill now, and without its price in stamina.
            dodge.getSkill().executeOnServer(dodge, StyleDodgeSkill.arguments(backward, degrees(yaw, player.getYRot()), degrees(way, 0.0F)));
        }
        return true;
    }

    /** What a client sends may be no number at all. */
    private static float degrees(float sent, float otherwise) {
        return Float.isFinite(sent) ? sent : otherwise;
    }

    /** For the test panel ({@link EnergyPanel}): how it stands with this skill. */
    static String panelWords(ServerPlayer player) {
        int rest = restLeft(player);
        return rest > 0 ? "rests " + NumberText.oneDecimal(NumberText.inSeconds(rest)) + " s more"
            : BreakFreeForm.of(player).skill().canPay(player) ? "ready: the dodge key in a stun, in the air or on the floor" : "too little energy";
    }
}
