package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.vow.Weightlessness;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Pushes off the air, a part of the {@link CursedJump} (the author: like the double jump, but no somersault; he "pushes off the air and prolongs his flight", as
 * in One Piece, to come over a small canyon in more than one jump). In the air, after a jump of his own, the jump key with the skill key is one push, and once he
 * is in the body of a cursed jump or of a push the jump key alone ({@link StartedSkills}): first with the
 * right leg, then with the left. Each lifts him as high as a plain jump and costs energy, and it helps him towards where he steers.
 * <p>
 * They only carry him further: no push strikes, protects or takes the harm of a fall ({@link CursedJumpFall}).
 */
public final class AirPushes {
    private AirPushes() {}

    /** As fast as a sprint through the air, in blocks a tick: the part of a push that goes ahead makes nobody faster than that, except an Air master. */
    private static final double SPRINT = 0.28;
    /** The push is quieter and higher than that of any charge. */
    private static final float QUIET = 0.2F;
    private static final float HIGH = 1.4F;
    /** So many ticks before he lands a press of the jump key is meant for the next jump. */
    private static final int JUMPS_ON = 5;

    /** Called by {@link CursedJump#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingJumpEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && EnergySkill.CURSED_JUMP.has(player)) {
                CursedJump.state(player).jumpsPlainly(player.getY());
            }
        });
        NeoForge.EVENT_BUS.addListener(AirPushes::afterABlow);
    }

    /** Both sides. How many one jump gives him: the free ones of a vow first, then those of the skill. */
    public static int most(Player player) {
        return Weightlessness.freePushes(player) + (EnergySkill.AIR_PUSHES.has(player) ? ofTheSkill(player) : 0);
    }

    /** The third is the first again: right leg, left leg, right leg. */
    private static int ofTheSkill(Player player) {
        double more = EnergySkill.AIR_MASTER.has(player) ? SorceryConfig.ENERGY_SKILLS.airMasterMore.get() : 0.0;
        return (int) Math.round(SorceryConfig.ENERGY_SKILLS.airPushesMost.get() + more);
    }

    /** Both sides: has he one that is free, or one his bar can pay, as far as this side knows it? */
    static boolean couldMakeOne(Player player) {
        return Weightlessness.freePushes(player) > 0 || most(player) > 0 && EnergySkill.AIR_PUSHES.seemsPayable(player);
    }

    /**
     * Both sides. Whoever presses the jump key so shortly before he lands wants to jump on: that is no push, unless he has the skill key on.
     */
    static boolean isAboutToLand(Player player) {
        Vec3 goes = player.getKnownMovement();
        double speed = goes.y;
        Vec3 ahead = new Vec3(goes.x, 0.0, goes.z);
        AABB body = player.getBoundingBox();
        for (int tick = 0; tick < JUMPS_ON; tick++) {
            // Over a gap the floor he comes down on is not under him yet. A wall stops him, and is no floor.
            ahead = isFree(player, body.move(ahead)) ? ahead : Vec3.ZERO;
            body = body.move(ahead);
            speed = CursedJumpRules.nextTick(speed);
            if (!isFree(player, body.expandTowards(0.0, speed, 0.0))) {
                if (speed < 0.0) {
                    return true;
                }
                speed = 0.0;
            }
            body = body.move(0.0, speed, 0.0);
        }
        return false;
    }

    private static boolean isFree(Player player, AABB body) {
        return player.level().noCollision(player, body);
    }

    /**
     * Server. How many he could really make now: in the air, free, asking for them, and with the energy for one that costs some. The server takes everything for a jump that carries him
     * off the ground upwards, so a bounce off slime gives them too; a blow that hurts does not ({@link AirPushState}).
     */
    static int left(ServerPlayer player, CursedJumpState state) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || player.onGround() || !asks(player, state, patch) || !CursedJump.isFree(patch) || !EnergySkill.CURSED_JUMP.has(player)) {
            return 0;
        }
        return state.pushes().left(EnergySkill.AIR_PUSHES.canPay(player) ? most(player) : Weightlessness.freePushes(player));
    }

    private static boolean asks(ServerPlayer player, CursedJumpState state, ServerPlayerPatch patch) {
        return SkillKey.isOn(player)
            || StartedSkills.isOn(player) && state.phase() == CursedJumpState.Phase.FLIES && CursedJump.isInTheAir(patch) && !isAboutToLand(player);
    }

    /**
     * Server. He has pressed the jump key in the air. Public for the GameTests.
     *
     * @param steersTo where his movement keys point, level and at most one block long
     * @return whether it became a push
     */
    public static boolean push(ServerPlayer player, Vec3 steersTo) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (WallVault.push(player, steersTo)) {
            return true;
        }
        CursedJumpState state = CursedJump.state(player);
        if (patch == null || left(player, state) == 0 || !state.pushes().takesOne(most(player))) {
            return false;
        }
        state.pushesTowards(steersTo.x, steersTo.z);
        patch.playAnimationSynchronized(state.pushes().isWithTheRightLeg() ? SorceryBodyClips.AIR_PUSH_RIGHT : SorceryBodyClips.AIR_PUSH_LEFT, 0.0F);
        return true;
    }

    /** His sole has met the air: he pays and rises. With the floor under him by now nothing comes and nothing is paid. Called by the clip. */
    public static void meetsTheAir(ServerPlayerPatch patch) {
        if (WallVault.meets(patch)) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
        CursedJumpState state = CursedJump.state(player);
        if (!state.takesThePush() || player.onGround() || !state.pushes().isAmongTheFirst(Weightlessness.freePushes(player)) && !EnergySkill.AIR_PUSHES.pay(player)) {
            return;
        }
        double blocks = SorceryConfig.ENERGY_SKILLS.airPushBlocks.get();
        // His client moves him. What it has told last is where he is now, a tick of gravity and drag later.
        Vec3 goes = player.getKnownMovement();
        double rises = Math.max(0.0, CursedJumpRules.nextTick(goes.y));
        double farther = EnergySkill.AIR_MASTER.has(player) ? SorceryConfig.ENERGY_SKILLS.airMasterFarther.get() : 1.0;
        Vec3 helps = new Vec3(state.steersX(), 0.0, state.steersZ()).scale(SorceryConfig.ENERGY_SKILLS.airPushAhead.get() * farther);
        Vec3 ahead = helped(new Vec3(goes.x, 0.0, goes.z), helps, SPRINT * farther);
        lifts(player, state, new Vec3(ahead.x, CursedJumpRules.speedFor(CursedJumpRules.heightOf(rises) + blocks), ahead.z), blocks);
        SpecialFx.pushesOffTheAir(player, state.pushes().isWithTheRightLeg());
        EnergyVoice.pushesOff(player, QUIET, HIGH);
        FightLog.note(player, "A push off the air, " + state.pushes().left(most(player)) + " left.");
    }

    /** Server. Something under his sole in the air has thrown him: this is his speed now, and his fall counts from here. @param blocks how much higher it carries him */
    static void lifts(ServerPlayer player, CursedJumpState state, Vec3 speed, double blocks) {
        player.setDeltaMovement(speed);
        player.hasImpulse = true;
        if (CursedJumpFall.isStoppedByAPush(player)) {
            player.resetFallDistance();
            state.leaves(player.getY(), blocks);
        } else {
            state.isLifted(blocks, player.fallDistance);
        }
        CursedJump.tellHisClient(player);
    }

    /**
     * His speed ahead after something has helped him on: in the way he steers, but not faster than a limit, unless he was faster before.
     *
     * @param goes  his level speed
     * @param helps what is added
     */
    private static Vec3 helped(Vec3 goes, Vec3 helps, double limit) {
        Vec3 now = goes.add(helps);
        double most = Math.max(limit, goes.length());
        return now.length() > most ? now.normalize().scale(most) : now;
    }

    /** A blow that hurts him takes those he has left, also one that golden hearts take. Fire, poison and a fall do not. */
    private static void afterABlow(LivingDamageEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.hasData(SorceryAttachments.CURSED_JUMP) && event.getSource().getEntity() != null
                && event.getSource().getEntity() != player && event.getNewDamage() + event.getReduction(DamageContainer.Reduction.ABSORPTION) > 0.0F) {
            CursedJump.state(player).pushes().areTaken();
        }
    }
}
