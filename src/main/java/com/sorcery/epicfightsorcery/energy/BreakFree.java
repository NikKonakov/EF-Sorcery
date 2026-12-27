package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.defense.StyleDodgeSkill;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.text.NumberText;
import java.util.stream.Stream;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.PacketDistributor;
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
 * kips up. For a moment afterwards no blow stuns him again, though it still hurts. Then the skill rests.
 * <p>
 * Only the stuns named in {@link #stuns} can be broken. Every other clip that holds a player is a grab of something
 * big, such as a boss: it does not let go for cursed energy.
 * <p>
 * The client sees the press ({@code client/BreakFreeKey}); the server looks again and pays. The rest is counted on the
 * server and told to the player's own client ({@link BreakFreeRestPayload}), which leaves the key alone meanwhile.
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
        registrar.playToClient(BreakFreeRestPayload.TYPE, BreakFreeRestPayload.STREAM_CODEC, BreakFree::onRest);
    }

    /** Both sides: is this Sorcerer held by something he can break, and long enough to be worth the price? */
    public static boolean canBeBroken(PlayerPatch<?> patch) {
        return canBeBroken(patch, 0);
    }

    private static boolean canBeBroken(PlayerPatch<?> patch, int lateBy) {
        Player player = patch.getOriginal();
        if (!EnergySkill.BREAK_FREE.has(player) || !patch.isEpicFightMode() || !player.isAlive() || player.isSpectator() || !player.onGround()
                || player.isPassenger() || player.isInWater() || player.onClimbable()) {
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

    private static int ticksOfClip(AnimationPlayer playing) {
        return (int) Math.ceil(HoldStun.secondsOfClip(playing) * 20.0F);
    }

    /** The flinch, the stagger, the fall and the broken guard, Epic Fight's and the mod's own. */
    private static Stream<AnimationAccessor<?>> stuns() {
        return Stream.of(Animations.BIPED_HIT_SHORT, Animations.BIPED_HIT_LONG, Animations.BIPED_KNOCKDOWN,
            Animations.BIPED_COMMON_NEUTRALIZED, Animations.GREATSWORD_GUARD_BREAK,
            SorcerySpecials.THROWN, SorcerySpecials.THROWN_AFTER, SorcerySpecials.STAGGERED, SorcerySpecials.STAGGERED_NEAR, SorcerySpecials.BOUNCED);
    }

    /** Both sides: the skill has rested since he last broke free. His own client knows of it by {@link BreakFreeRestPayload}. */
    public static boolean hasRested(Player player) {
        return restLeft(player) == 0;
    }

    /** Both sides: ticks until he may break free again. */
    public static int restLeft(Player player) {
        return EnergyRules.restLeft(player.level().getGameTime(), player.getData(SorceryAttachments.BROKE_FREE_AT),
            EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.breakFreeRestSeconds.get()));
    }

    private static void onPress(BreakFreePayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            press(player, payload.backward(), payload.yaw(), payload.way());
        }
    }

    /** Client. No client-only class is used, so a dedicated server may load this. */
    private static void onRest(BreakFreeRestPayload payload, IPayloadContext context) {
        context.player().setData(SorceryAttachments.BROKE_FREE_AT, payload.usedAt());
    }

    /** The key was pressed. True when he is free. A press that comes too late, or while the skill rests, does nothing and costs nothing. */
    public static boolean press(ServerPlayer player, boolean backward, float yaw, float way) {
        ServerPlayerPatch patch = EpicFightCapabilities.getEntityPatch(player, ServerPlayerPatch.class);
        if (patch == null || !canBeBroken(patch, LATE_BY_AT_MOST)) {
            return false;
        }
        if (!hasRested(player)) {
            // His client did not know, after another world or a new body: now it does.
            PacketDistributor.sendToPlayer(player, new BreakFreeRestPayload(player.getData(SorceryAttachments.BROKE_FREE_AT)));
            FightLog.note(player, "Breaking free rests for " + NumberText.oneDecimal(NumberText.inSeconds(restLeft(player))) + " s more.");
            return false;
        }
        // At the end of a fall he is half up already and dodges like whoever stands.
        boolean lies = patch.getEntityState().knockDown() && ticksOfClip(patch.getAnimator().getPlayerFor(null)) > RISES_BY_HIMSELF;
        SkillContainer dodge = patch.getSkill(SkillSlots.DODGE);
        if (!lies && !(dodge.getSkill() instanceof DodgeSkill)) {
            return false;
        }
        if (!EnergySkill.BREAK_FREE.pay(player)) {
            return false;
        }
        long now = player.level().getGameTime();
        player.setData(SorceryAttachments.BROKE_FREE_AT, now);
        PacketDistributor.sendToPlayer(player, new BreakFreeRestPayload(now));
        int steady = EnergyRules.ticks(SorceryConfig.ENERGY_SKILLS.breakFreeSteadySeconds.get());
        if (steady > 0) {
            // Blows hurt him, but none stops him. Without particles and without an icon.
            player.addEffect(new MobEffectInstance(EpicFightMobEffects.STUN_IMMUNITY, steady, 0, false, false, false));
        }
        SpecialFx.brokeFree(player, steady);
        EnergyVoice.burstsOut(player);
        if (lies) {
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
            : EnergySkill.BREAK_FREE.canPay(player) ? "ready: the dodge key in a stun or on the floor" : "too little energy";
    }
}
