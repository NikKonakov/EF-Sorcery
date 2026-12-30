package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.text.NumberText;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.sound.EnergyVoice;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.ChargeEffects;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpState.Phase;
import com.sorcery.epicfightsorcery.energy.vow.AshAndBlood;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryBodyClips;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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
 * The cursed jump: with the skill key he holds the jump key, charges, and jumps up and a little ahead when he
 * lets the jump key go; the skill key may come up before ({@link StartedSkills}). The longer
 * the charge, the higher the jump and the more it costs. The charge counts from the end of the crouch, not from the key. It is for ground that goes up and down.
 * <p>
 * One move, one job: it only takes him somewhere, and protects from nothing. It strikes nobody but the one enemy above him he means ({@link JumpAtEnemy}). In the air
 * the jump key pushes him off it once more, and again ({@link AirPushes}). While he charges he stands and is open, and a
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

    /** The game keeps his speed after the drag of the floor: the next step is about so many times as long. */
    private static final double STEP_AFTER_DRAG = 2.0;
    /** Blocks under his feet in which the floor has to be. */
    private static final double JUST_BELOW = 0.1;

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
        AirPushes.register();
    }

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        registrar.playToServer(CursedJumpPayload.TYPE, CursedJumpPayload.STREAM_CODEC, CursedJump::onKeys);
    }

    /** Runs on the server's main thread. */
    private static void onKeys(CursedJumpPayload payload, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) {
            switch (payload.keys()) {
                case HELD -> charge(player);
                case LET_GO -> letGo(player);
                case IN_THE_AIR -> AirPushes.push(player, steersTo(payload.x(), payload.z()));
            }
        }
    }

    /** One block long at most, whatever a client says. */
    private static Vec3 steersTo(float x, float z) {
        Vec3 way = Float.isFinite(x) && Float.isFinite(z) ? new Vec3(x, 0.0, z) : Vec3.ZERO;
        return way.lengthSqr() > 1.0 ? way.normalize() : way;
    }

    // =====================================================================
    // Both sides
    // =====================================================================

    /** Could a charge begin now, as far as this side knows it? Whether his skill key is on is asked elsewhere. */
    public static boolean couldBegin(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        return EnergySkill.CURSED_JUMP.has(player) && EnergySkill.CURSED_JUMP.seemsPayable(player, (float) SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get().doubleValue())
            && player.onGround() && isFree(patch);
    }

    /**
     * Client. The next step takes him off an edge. The jump key is held back for some ticks until it is clear what it means, and in the air it would come to nothing:
     * at an edge it is the plain jump at once. Public for the GameTests.
     */
    public static boolean isAtAnEdge(Player player) {
        Vec3 goes = player.getDeltaMovement();
        return (goes.x != 0.0 || goes.z != 0.0) && player.level().noCollision(player, player.getBoundingBox().move(goes.x * STEP_AFTER_DRAG, -JUST_BELOW, goes.z * STEP_AFTER_DRAG));
    }

    /** Can his legs throw him anywhere now? On the ground, or off the air ({@link AirPushes}). */
    public static boolean isFree(PlayerPatch<?> patch) {
        Player player = patch.getOriginal();
        return player.isAlive() && !player.isSpectator() && !player.isPassenger() && !player.isInWater() && !player.isInLava() && !player.getAbilities().flying
            && !player.isFallFlying() && !player.onClimbable() && !patch.getEntityState().inaction() && !patch.isHoldingAny() && !player.isUsingItem() && !FlashHold.isHeld(player);
    }

    /**
     * Client. Could a push off the air or a wall come now, as far as this side knows it ({@link AirPushes}, {@link WallVault})? A press the server would refuse should reach the game.
     *
     * @param skillKeyOn    after a plain jump the first push asks for the skill key
     * @param hasJustJumped the word of the server on this jump may still be on its way
     */
    public static boolean couldPush(PlayerPatch<?> patch, boolean skillKeyOn, boolean hasJustJumped) {
        Player player = patch.getOriginal();
        return !player.onGround() && isFree(patch) && (skillKeyOn && WallVault.couldKick(player) || pushesLeft(player) > 0 && (skillKeyOn || isInTheAir(patch) && !AirPushes.isAboutToLand(player))
            || skillKeyOn && hasJustJumped && EnergySkill.CURSED_JUMP.has(player) && AirPushes.couldMakeOne(player));
    }

    /** In each of the three crouches: the first one, the one with the hand at an enemy above, and the one after that. */
    public static boolean isCharging(LivingEntityPatch<?> patch) {
        return isPlaying(patch, SorceryBodyClips.JUMP_CHARGE) || isPlaying(patch, SorceryBodyClips.JUMP_CHARGE_AIMED) || isPlaying(patch, SorceryBodyClips.JUMP_CHARGE_ON);
    }

    /** On every client, for every player: how many pushes off the air he could make now with the jump key. 0 on the ground, after a plain jump while his skill key is up, and when he is not free or his energy does not pay for one. */
    public static int pushesLeft(Player player) {
        return SorceryPlayers.view(player).jump().pushesLeft();
    }

    /** On every client, for every player: the enemy he would jump at if he let go now, or whom he flies at. */
    @Nullable
    public static LivingEntity aimsAt(Player player) {
        return player.level().getEntity(SorceryPlayers.view(player).jump().aimsAt()) instanceof LivingEntity enemy ? enemy : null;
    }

    /** From the push to the ground again, as long as he does nothing else: a blow in the air has its own clip. */
    public static boolean isInTheAir(LivingEntityPatch<?> patch) {
        return isPlaying(patch, SorceryBodyClips.JUMP) || isPlaying(patch, SorceryBodyClips.AIR_PUSH_RIGHT) || isPlaying(patch, SorceryBodyClips.AIR_PUSH_LEFT)
            || isPlaying(patch, SorceryBodyClips.JUMP_AT_ENEMY);
    }

    /** Client. Is the body still the one of the jump? Down again it is not, even before the server has said that he lands. */
    public static boolean keepsItsPose(LivingEntityPatch<?> patch) {
        boolean fromTheGround = isPlaying(patch, SorceryBodyClips.JUMP) || isPlaying(patch, SorceryBodyClips.JUMP_AT_ENEMY);
        return isInTheAir(patch) && (!patch.getOriginal().onGround() || fromTheGround && patch.getAnimator().getPlayerFor(null).getElapsedTime() < LEAVES_BY);
    }

    /**
     * Client. How far the charge is, 0 to 1 and still 0 while he goes down into the crouch, for the bar at the crosshair and for his legs: only as far as the
     * energy he has can pay it. What another player has nobody is told: his charge goes by its time alone.
     */
    public static double chargeShown(PlayerPatch<?> patch, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean blends = playing.getAnimation().get().isLinkAnimation();
        double played = Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime());
        SorceryView view = SorceryPlayers.view(patch.getOriginal());
        double seconds = isPlaying(patch, SorceryBodyClips.JUMP_CHARGE) ? blends ? 0.0 : CursedJumpAnimation.BLENDS_IN + played
            // In the other two crouches he has charged a part before.
            : view.jump().chargedBefore() + (blends ? 0.0 : CursedJumpAnimation.TURNS_TO_HIM) + played;
        double payable = view.own().isEmpty() ? 1.0 : CursedJumpRules.payable(pricesIn(patch.getOriginal(), view.cursedEnergy()), SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get());
        return Math.clamp(payable, 0.0, chargeAfter(seconds));
    }

    private static double chargeAfter(double seconds) {
        return CursedJumpRules.charge(seconds, CursedJumpAnimation.SINKS, SorceryConfig.ENERGY_SKILLS.cursedJumpFullSeconds.get());
    }

    private static boolean isPlaying(LivingEntityPatch<?> patch, AnimationAccessor<?> clip) {
        return SpecialMoves.isPlaying(patch, clip.registryName().toString());
    }

    /** How many full charges so much energy in the bar lets him pay, at what they cost him now. */
    private static double pricesIn(Player player, float energy) {
        double price = EnergySkill.CURSED_JUMP.priceFor(player);
        return price > 0.0 ? AshAndBlood.couldPay(player, EnergySkill.CURSED_JUMP, energy) / price : 1.0;
    }

    // =====================================================================
    // Server
    // =====================================================================

    /** He holds the jump key with the skill key. Public for the GameTests. */
    public static void charge(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            return;
        }
        if (!EnergySkill.CURSED_JUMP.has(player) || !StartedSkills.mayCharge(player)) {
            // A tester has only just switched something off, and his own client has not heard of that yet: he gets the jump it has held back.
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

    /** The jump key came up: he jumps with what he has charged. Public for the GameTests. */
    public static void letGo(ServerPlayer player) {
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        CursedJumpState state = state(player);
        if (patch == null || state.phase() != Phase.CHARGES || !isCharging(patch)) {
            return;
        }
        double least = SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get();
        double charge = Math.min(charged(state), CursedJumpRules.payable(pricesIn(player, SorceryPlayers.get(player).getCursedEnergy()), least));
        if (charge < 0.0 || !EnergySkill.CURSED_JUMP.pay(player, (float) (CursedJumpRules.priceTimes(charge, least) * ROUNDED_DOWN))) {
            ends(player, state, "too little energy");
            patch.playAnimationSynchronized(SorceryBodyClips.JUMP_LAND, 0.0F);
            return;
        }
        JumpAtEnemy.isDecided(player, state, highest(charge));
        state.letsGo(charge);
        patch.playAnimationSynchronized(state.aimsAt() == JumpShown.NOBODY ? SorceryBodyClips.JUMP : SorceryBodyClips.JUMP_AT_ENEMY, 0.0F);
    }

    /** How high this charge takes him, in blocks. */
    private static double highest(double charge) {
        return CursedJumpRules.height(charge, SorceryConfig.ENERGY_SKILLS.cursedJumpLowestBlocks.get(), SorceryConfig.ENERGY_SKILLS.cursedJumpHighestBlocks.get());
    }

    private static float secondsOf(CursedJumpState state) {
        return state.ticks() / (float) CeTuning.TICKS_PER_SECOND;
    }

    /** The push is over: his feet leave the ground. Called by the clip. */
    public static void leavesTheGround(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        CursedJumpState state = state(player);
        if (state.phase() != Phase.FLIES) {
            return;
        }
        double height = highest(state.charge());
        state.pushes().jumps();
        if (state.aimsAt() == JumpShown.NOBODY) {
            Vec3 ahead = Vec3.directionFromRotation(0.0F, player.getYRot()).scale(SorceryConfig.ENERGY_SKILLS.cursedJumpAhead.get());
            player.setDeltaMovement(ahead.x, CursedJumpRules.speedFor(height), ahead.z);
            state.leaves(player.getY(), height);
        } else {
            Optional<Vec3> atHim = JumpAtEnemy.leaves(patch, state, height);
            if (atHim.isEmpty()) {
                // He is gone, or something stands in the way now: the same push, up. Its clip comes back here.
                state.letsGo(state.charge());
                state.aimsAt(JumpShown.NOBODY, 0.0F);
                patch.playAnimationSynchronized(SorceryBodyClips.JUMP, 0.0F);
                return;
            }
            player.setDeltaMovement(atHim.get());
        }
        FloorWave.crack(player, player.position(), LEAVES_CRACKS + CHARGE_ADDS * state.charge());
        player.hasImpulse = true;
        tellHisClient(player);
        SpecialFx.leapsUp(player);
        EnergyVoice.pushesOff(player, CursedJumpRules.pushVolume(state.charge()), CursedJumpRules.pushPitch(state.charge()));
        FightLog.note(player, "Cursed jump: " + Math.round(100.0 * state.charge()) + "% charged, " + NumberText.oneDecimal((float) height) + " blocks high.");
    }

    /** At once: the game's own mark ({@code hurtMarked}) sends the speed after the server has taken a tick of gravity from it, a fifth of the height. */
    static void tellHisClient(ServerPlayer player) {
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    /** One tick of one player. Public for the GameTests, whose stand-ins do not tick. */
    public static void tick(ServerPlayer player) {
        if (!player.hasData(SorceryAttachments.CURSED_JUMP)) {
            return;
        }
        CursedJumpState state = state(player);
        boolean caught = player.isInWater() || player.onClimbable() || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying;
        CursedJumpFall.tick(player, state, caught);
        state.pushes().tick(player.onGround(), caught);
        ServerPlayerPatch patch = EpicFightCapabilities.getServerPlayerPatch(player);
        if (patch == null) {
            return;
        }
        if (state.phase() == Phase.NONE) {
            if (state.aimsAt() != JumpShown.NOBODY && !isPlaying(patch, SorceryBodyClips.JUMP_AT_ENEMY_BLOW)) {
                // The blow at its end was broken off.
                state.ends();
            }
            return;
        }
        state.tick(player.onGround());
        if (state.phase() == Phase.CHARGES) {
            if (!isCharging(patch)) {
                ends(player, state, "broken off, nothing is paid");
            } else if (!SkillKey.isOn(player) && !StartedSkills.isOn(player)) {
                letGo(player);
            } else {
                cracksTheGround(player, state);
                looksUp(patch, state);
            }
        } else if (!isInTheAir(patch)) {
            // A blow, a special or a dodge in the air has its own movement.
            state.ends();
        } else if (isPlaying(patch, SorceryBodyClips.JUMP_AT_ENEMY) && JumpAtEnemy.arrives(patch, state)) {
            state.strikes();
        } else if (state.hasLanded(player.onGround())) {
            state.ends();
            patch.playAnimationSynchronized(SorceryBodyClips.JUMP_LAND, 0.0F);
        }
    }

    /** Down in the crouch he looks for an enemy who stands higher. */
    private static void looksUp(ServerPlayerPatch patch, CursedJumpState state) {
        float seconds = secondsOf(state);
        double charge = Math.min(charged(state), CursedJumpRules.payable(pricesIn(patch.getOriginal(), SorceryPlayers.get(patch.getOriginal()).getCursedEnergy()), SorceryConfig.ENERGY_SKILLS.cursedJumpLeastPrice.get()));
        if (seconds >= CursedJumpAnimation.SINKS && charge >= 0.0) {
            JumpAtEnemy.looksForOne(patch, state, highest(charge), seconds);
        }
    }

    /** Server. What everybody sees of his jump beside the clip. */
    public static JumpShown shown(ServerPlayer player) {
        if (!player.hasData(SorceryAttachments.CURSED_JUMP)) {
            return JumpShown.NONE;
        }
        CursedJumpState state = state(player);
        // The bar at his own crosshair needs the charge also when nobody sees him.
        return ChargeEffects.hidden(player) ? new JumpShown(0, JumpShown.NOBODY, state.chargedBefore())
            : new JumpShown(AirPushes.left(player, state), state.aimsAt(), state.chargedBefore());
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

    static CursedJumpState state(ServerPlayer player) {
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
