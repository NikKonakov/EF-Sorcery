package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.sound.EnergyVoice;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingJumpEvent;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Pushes off the air, a part of the {@link CursedJump} (the author, Dec 27: like the double jump, but no somersault; he "pushes off the air and prolongs his flight", as
 * in One Piece, to come over a small canyon in more than one jump). In the air, after a jump of his own, the jump key with the skill key is one push: first with the
 * right leg, then with the left. Each lifts him as high as a plain jump and costs energy, and it helps him towards where he steers.
 * <p>
 * They only carry him further: no push strikes, protects or takes the harm of a fall ({@link CursedJumpFall}).
 */
public final class AirPushes {
    private AirPushes() {}

    private static final TriedForm FORM = new TriedForm(() -> SorceryConfig.ENERGY_SKILLS.airPushesOn.get());
    /** As fast as a sprint through the air, in blocks a tick: the part of a push that goes ahead makes nobody faster than that. */
    private static final double SPRINT = 0.28;
    /** The push is quieter and higher than that of any charge. */
    private static final float QUIET = 0.2F;
    private static final float HIGH = 1.4F;

    /** Called by {@link CursedJump#register}. */
    static void register() {
        NeoForge.EVENT_BUS.addListener((LivingJumpEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player && EnergySkill.CURSED_JUMP.has(player)) {
                CursedJump.state(player).jumpsPlainly(player.getY());
            }
        });
        NeoForge.EVENT_BUS.addListener(AirPushes::afterABlow);
    }

    /** Server. Are they switched on for him? */
    public static boolean isOn(ServerPlayer player) {
        return FORM.isOn(player);
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean isTurnedForTest(ServerPlayer player) {
        return FORM.isTurned(player);
    }

    public static void turnForTest(ServerPlayer player) {
        FORM.turn(player);
    }

    /** How many one jump gives. */
    public static int most() {
        return (int) Math.round(SorceryConfig.ENERGY_SKILLS.airPushesMost.get());
    }

    private static float price() {
        return SorceryConfig.ENERGY_SKILLS.airPushPrice.get().floatValue();
    }

    /** Both sides: does his bar hold the price of one, as far as this side knows it? */
    static boolean seemsPayable(Player player) {
        return CeModel.canPay(SorceryPlayers.view(player).cursedEnergy(), CeModel.priceOf(price(), SorceryConfig.ceTuning()));
    }

    /**
     * Server. How many he could really make now: in the air, free, with the skill key on and the energy for one. The server takes everything for a jump that carries him
     * off the ground upwards, so a bounce off slime gives them too; a blow that hurts does not ({@link AirPushState}).
     */
    static int left(ServerPlayer player, CursedJumpState state) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        return patch == null || player.onGround() || !SkillKey.isOn(player) || !CursedJump.isFree(patch) || !EnergySkill.CURSED_JUMP.has(player) || !isOn(player) || !CursedEnergy.canPay(player, price()) ? 0
            : state.pushes().left(most());
    }

    /**
     * Server. He has pressed the jump key in the air. Public for the GameTests.
     *
     * @param steersTo where his movement keys point, level and at most one block long
     * @return whether it became a push
     */
    public static boolean push(ServerPlayer player, Vec3 steersTo) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        CursedJumpState state = CursedJump.state(player);
        if (patch == null || left(player, state) == 0 || !state.pushes().takesOne(most())) {
            return false;
        }
        state.pushesTowards(steersTo.x, steersTo.z);
        patch.playAnimationSynchronized(state.pushes().isWithTheRightLeg() ? SorceryBodyClips.AIR_PUSH_RIGHT : SorceryBodyClips.AIR_PUSH_LEFT, 0.0F);
        return true;
    }

    /** His sole has met the air: he pays and rises. With the floor under him by now nothing comes and nothing is paid. Called by the clip. */
    public static void meetsTheAir(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        CursedJumpState state = CursedJump.state(player);
        if (player.onGround() || !CursedEnergy.spend(player, price(), "Push off the air")) {
            return;
        }
        double blocks = SorceryConfig.ENERGY_SKILLS.airPushBlocks.get();
        // His client moves him. What it has told last is where he is now, a tick of gravity and drag later.
        Vec3 goes = player.getKnownMovement();
        double rises = Math.max(0.0, CursedJumpRules.nextTick(goes.y));
        Vec3 ahead = helped(new Vec3(goes.x, 0.0, goes.z), new Vec3(state.steersX(), 0.0, state.steersZ()).scale(SorceryConfig.ENERGY_SKILLS.airPushAhead.get()), SPRINT);
        player.setDeltaMovement(ahead.x, CursedJumpRules.speedFor(CursedJumpRules.heightOf(rises) + blocks), ahead.z);
        player.hasImpulse = true;
        if (CursedJumpFall.isStoppedByAPush(player)) {
            player.resetFallDistance();
            state.leaves(player.getY(), blocks);
        } else {
            state.isLifted(blocks, player.fallDistance);
        }
        CursedJump.tellHisClient(player);
        SpecialFx.pushesOffTheAir(player, state.pushes().isWithTheRightLeg());
        EnergyVoice.pushesOff(player, QUIET, HIGH);
        FightLog.note(player, "A push off the air, " + state.pushes().left(most()) + " left.");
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
