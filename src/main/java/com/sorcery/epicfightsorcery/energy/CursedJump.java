package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.energy.CursedJumpState.Phase;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.FlashHold;
import com.sorcery.epicfightsorcery.fx.SpecialFx;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import com.sorcery.epicfightsorcery.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.special.SpecialMoves;
import com.sorcery.epicfightsorcery.text.NumberText;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The cursed jump (the author, Dec 27): with the skill key he holds the jump key, charges, and jumps up and a little ahead when he lets one of the two go. The longer
 * the charge, the higher the jump and the more it costs. The charge counts from the end of the crouch, not from the key. It is for ground that goes up and down.
 * <p>
 * One move, one job: it only takes him somewhere. It strikes nobody, pushes nobody and protects from nothing. While he charges he stands and is open, and a
 * blow that moves him ends it for nothing. In the air he steers and strikes as after any jump. The height the jump gave him does
 * not hurt when he comes down, but what he lands below his place does ({@link CursedJumpFall}). The ground breaks only in the picture.
 * <p>
 * Where he is belongs to his own client, so the server sends it the speed of the jump. The key is read in {@code client/CursedJumpKey}.
 */
public final class CursedJump {
    private CursedJump() {}

    /** Shares of a full charge at which the ground under him cracks further, and how many blocks of it. */
    private static final double[] CRACKS_AT = {0.25, 0.6, 1.0};
    private static final int[] CRACKED_BLOCKS = {1, 3, 5};
    /** The cracks he leaves behind, in blocks: for the shortest jump and what the charge adds. */
    private static final double LEAVES_CRACKS = 1.0;
    private static final double CHARGE_ADDS = 1.6;

    /** Seconds in the jump's clip by which his feet have left the ground on his own client, also when the word of the speed is late. */
    private static final float LEAVES_BY = 0.5F;

    /** The charge that takes the last of his energy must not fail by a rounding. */
    private static final double ROUNDED_DOWN = 0.9999;

    /** Call once from the mod's set-up. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                tick(player);
            }
        });
        CursedJumpFall.register();
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(CursedJumpPayload.TYPE, CursedJumpPayload.STREAM_CODEC, CursedJump::onKeys);
    }

    /** Runs on the server's main thread. */
    private static void onKeys(CursedJumpPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            if (payload.charges()) {
                charge(player);
            } else {
                letGo(player);
            }
        }
    }

    // =====================================================================
    // Both sides
    // =====================================================================

    /** Could a charge begin now, as far as this side knows it? Whether his skill key is on is asked elsewhere. */
    public static boolean couldBegin(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        return EnergySkill.CURSED_JUMP.has(player) && EnergySkill.CURSED_JUMP.seemsPayable(player, (float) SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get().doubleValue())
            && player.isAlive() && player.onGround() && !player.isSpectator() && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.getAbilities().flying
            && !patch.getEntityState().inaction() && !patch.isHoldingAny() && !player.isUsingItem() && !FlashHold.isHeld(player);
    }

    public static boolean isCharging(LivingEntityPatch<?> patch) {
        return isPlaying(patch, SorceryBodyClips.JUMP_CHARGE);
    }

    /** From the push to the ground again, as long as he does nothing else: a blow in the air has its own clip. */
    public static boolean isInTheAir(LivingEntityPatch<?> patch) {
        return isPlaying(patch, SorceryBodyClips.JUMP);
    }

    /** Client. Is the body still the one of the jump? Down again it is not, even before the server has said that he lands. */
    public static boolean keepsItsPose(LivingEntityPatch<?> patch) {
        return isInTheAir(patch) && (!patch.getOriginal().onGround() || patch.getAnimator().getPlayerFor(null).getElapsedTime() < LEAVES_BY);
    }

    /**
     * Client. How far the charge is, 0 to 1 and still 0 while he goes down into the crouch, for the bar at the crosshair and for his legs: only as far as the
     * energy he has can pay it. What another player has nobody is told: his charge goes by its time alone.
     */
    public static double chargeShown(PlayerPatch<?> patch, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        double seconds = playing.getAnimation().get().isLinkAnimation() ? 0.0
            : CursedJumpAnimation.BLENDS_IN + Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime());
        SorceryView view = SorceryPlayers.view(patch.getOriginal());
        double payable = view.own().isEmpty() ? 1.0 : CursedJumpRules.payable(pricesIn(view.cursedEnergy()), SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get());
        return Math.clamp(payable, 0.0, chargeAfter(seconds));
    }

    private static double chargeAfter(double seconds) {
        return CursedJumpRules.charge(seconds, CursedJumpAnimation.SINKS, SorceryConfig.ENERGY_SKILLS.cursedJumpFullSeconds.get());
    }

    private static boolean isPlaying(LivingEntityPatch<?> patch, AnimationAccessor<?> clip) {
        return SpecialMoves.isPlaying(patch, clip.registryName().toString());
    }

    /** How many full charges so much energy pays. */
    private static double pricesIn(float energy) {
        double price = EnergySkill.CURSED_JUMP.price() * SorceryConfig.ceTuning().capacity();
        return price > 0.0 ? energy / price : 1.0;
    }

    // =====================================================================
    // Server
    // =====================================================================

    /** He holds the jump key with the skill key. Public for the GameTests. */
    public static void charge(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null || !SkillKey.isOn(player)) {
            return;
        }
        if (!EnergySkill.CURSED_JUMP.has(player)) {
            // A tester has switched the skill off, and his own client does not hear of that: he gets the jump it has held back.
            if (player.onGround()) {
                player.jumpFromGround();
                tellHisClient(player);
            }
            return;
        }
        if (state(player).phase() == Phase.CHARGES || !couldBegin(patch)) {
            return;
        }
        state(player).begins();
        patch.playAnimationSynchronized(SorceryBodyClips.JUMP_CHARGE, 0.0F);
        SpecialFx.skillBegins(player);
        EnergyVoice.flaresUp(player);
    }

    /** One of the two keys came up: he jumps with what he has charged. Public for the GameTests. */
    public static void letGo(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        CursedJumpState state = state(player);
        if (patch == null || state.phase() != Phase.CHARGES || !isCharging(patch)) {
            return;
        }
        double least = SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get();
        double charge = Math.min(charged(state), CursedJumpRules.payable(pricesIn(SorceryPlayers.get(player).getCursedEnergy()), least));
        if (charge < 0.0 || !EnergySkill.CURSED_JUMP.pay(player, (float) (CursedJumpRules.priceTimes(charge, least) * ROUNDED_DOWN))) {
            ends(player, state, "too little energy");
            patch.playAnimationSynchronized(SorceryBodyClips.JUMP_LAND, 0.0F);
            return;
        }
        state.letsGo(charge);
        patch.playAnimationSynchronized(SorceryBodyClips.JUMP, 0.0F);
    }

    /** The push is over: his feet leave the ground. Called by the clip. */
    public static void leavesTheGround(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        CursedJumpState state = state(player);
        if (state.phase() != Phase.FLIES) {
            return;
        }
        double height = CursedJumpRules.height(state.charge(), SorceryConfig.ENERGY_SKILLS.cursedJumpLowestBlocks.get(), SorceryConfig.ENERGY_SKILLS.cursedJumpHighestBlocks.get());
        Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(SorceryConfig.ENERGY_SKILLS.cursedJumpAhead.get());
        FloorWave.crack(player, player.position(), LEAVES_CRACKS + CHARGE_ADDS * state.charge());
        player.setDeltaMovement(ahead.x, CursedJumpRules.speedFor(height), ahead.z);
        player.hasImpulse = true;
        state.leaves(player.getY(), height);
        tellHisClient(player);
        SpecialFx.leapsUp(player);
        EnergyVoice.pushesOff(player, CursedJumpRules.pushVolume(state.charge()), CursedJumpRules.pushPitch(state.charge()));
        FightLog.note(player, "Cursed jump: " + Math.round(100.0 * state.charge()) + "% charged, " + NumberText.oneDecimal((float) height) + " blocks high.");
    }

    /** At once: the game's own mark ({@code hurtMarked}) sends the speed after the server has taken a tick of gravity from it, a fifth of the height. */
    private static void tellHisClient(ServerPlayer player) {
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    /** One tick of one player. Public for the GameTests, whose stand-ins do not tick. */
    public static void tick(ServerPlayer player) {
        if (!player.hasData(SorceryAttachments.CURSED_JUMP)) {
            return;
        }
        CursedJumpState state = state(player);
        CursedJumpFall.tick(player, state);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (state.phase() == Phase.NONE || patch == null) {
            return;
        }
        state.tick();
        if (state.phase() == Phase.CHARGES) {
            if (!isCharging(patch)) {
                ends(player, state, "broken off, nothing is paid");
            } else if (!SkillKey.isOn(player)) {
                letGo(player);
            } else {
                cracksTheGround(player, state);
            }
        } else if (!isInTheAir(patch)) {
            // A blow, a special or a dodge in the air has its own movement.
            state.ends();
        } else if (state.hasLanded(player.onGround())) {
            state.ends();
            patch.playAnimationSynchronized(SorceryBodyClips.JUMP_LAND, 0.0F);
        }
    }

    private static void cracksTheGround(ServerPlayer player, CursedJumpState state) {
        double now = charged(state);
        double before = chargeAfter((state.ticks() - 1) / (double) CeTuning.TICKS_PER_SECOND);
        for (int i = 0; i < CRACKS_AT.length; i++) {
            if (before < CRACKS_AT[i] && now >= CRACKS_AT[i]) {
                SpecialFx.floorCracked(player, player.position().subtract(0.0, 0.5, 0.0), CRACKED_BLOCKS[i]);
            }
        }
    }

    private static double charged(CursedJumpState state) {
        return chargeAfter(state.ticks() / (double) CeTuning.TICKS_PER_SECOND);
    }

    private static void ends(ServerPlayer player, CursedJumpState state, String why) {
        state.ends();
        FightLog.note(player, "Cursed jump: " + why + ".");
    }

    private static CursedJumpState state(ServerPlayer player) {
        return player.getData(SorceryAttachments.CURSED_JUMP);
    }

    /** For the test panel ({@link EnergyPanel}). */
    static String panelWords(ServerPlayer player) {
        return switch (state(player).phase()) {
            case CHARGES -> "charging, " + Math.round(100.0 * charged(state(player))) + "%";
            case FLIES -> "in the air";
            case NONE -> EnergySkill.CURSED_JUMP.canPay(player, (float) SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get().doubleValue())
                ? "ready; hold the skill key and the jump key" : "too little energy";
        };
    }
}
