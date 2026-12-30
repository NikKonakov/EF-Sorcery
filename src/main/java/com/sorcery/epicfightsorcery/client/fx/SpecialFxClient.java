package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseStep;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.registry.SorceryEntities;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.EnumSet;
import java.util.Set;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import yesman.epicfight.api.utils.LevelUtil;
import yesman.epicfight.config.ClientConfig;
import yesman.epicfight.world.level.block.FractureBlock;
import yesman.epicfight.world.level.block.FractureBlockState;

/**
 * Draws the moments the server tells about ({@code effects/moments/SpecialFx}). The one place that decides what
 * they look like. The energy and the new step are drawn by the mod ({@link DrawnEffect}); the sparks of a parry are still
 * vanilla particles.
 * <p>
 * Everything here runs on the game's main client thread. {@code dist = Dist.CLIENT} makes NeoForge
 * load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class SpecialFxClient {

    /** The slabs of a small crack: how far they tilt and turn at most, in radians, and how long they stay, in ticks. */
    private static final float TILTS = 0.14F;
    /** So many blocks tilt by {@link #TILTS}; more of them by more. */
    private static final float TILT_AS_DRAWN = 4.0F;
    private static final float TURNS = 0.22F;
    private static final int LIES_BROKEN = 30;

    /** The moments in which a player pays for a skill of cursed energy, and burns for it ({@link BurningBody}). */
    private static final Set<FxMoment> SPENDS_ENERGY = EnumSet.of(FxMoment.SKILL_BEGINS, FxMoment.THORNS, FxMoment.BROKE_FREE, FxMoment.QUICK_LEGS, FxMoment.BLOW_LED_AWAY,
        FxMoment.PIERCED, FxMoment.SHOT_TURNS_ROUND, FxMoment.CAME_BACK, FxMoment.BLOW_KEPT, FxMoment.PULSE_BURSTS, FxMoment.IS_SLOWED, FxMoment.IS_CRUSHED,
        FxMoment.FIST_GROWS, FxMoment.SEAL_THROWS_BACK, FxMoment.PINNED_TO_WALL, FxMoment.SHOT_KEPT,
        FxMoment.RING_DRAWN, FxMoment.SHROUDED, FxMoment.MIRE, FxMoment.LEAVES_AN_IMAGE);

    /** The dust runs so many blocks beyond the blocks that break. */
    private static final double PRESSED_BEYOND = 0.6;

    public SpecialFxClient(IEventBus modEventBus) {
        SpecialFx.onClient(SpecialFxClient::draw);
        DefenseStep.onClient(DodgeCast::remember);
        ZoneBodyLook.register();
        NeoForge.EVENT_BUS.addListener(SwitchedSounds::onSound);
        NeoForge.EVENT_BUS.addListener(StoppedShot::onImpact);
        NeoForge.EVENT_BUS.addListener(Afterimage::onRenderLevel);
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> {
            VioletLimbs.onClientTick();
            ChargedLegs.onClientTick();
            LitSoles.onClientTick();
            AimedJumpLook.onClientTick();
            AuraInMoves.onClientTick();
            BurningBody.onClientTick();
            EnergyWall.onClientTick();
            ZoneWings.onClientTick();
            ZoneBodyLook.onClientTick();
            PickedSign.onClientTick();
            ZoneEdges.onClientTick();
        });
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            DebtSigns.forgetAll();
            BlowLedAway.forgetAll();
            AuraInMoves.forgetAll();
            BurningBody.forgetAll();
            VioletLimbs.forgetAll();
            ChargedLegs.forgetAll();
            LitSoles.forgetAll();
            AimedJumpLook.forgetAll();
            QuickLegsLook.forgetAll();
            EnergyWall.forgetAll();
            Afterimage.forgetAll();
            ZoneWings.forgetAll();
            ZoneEdges.forgetAll();
            PickedSign.forgetAll();
            RubbleEnergy.forgetAll();
            RingOnTheFloor.forgetAll();
            ShroudLook.forgetAll();
            SensedOnes.forgetAll();
            TornMob.forgetAll();
        });
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(SorceryEntities.RUBBLE_STONE.get(), RubbleStoneRenderer::new);
            // What is seen of it is the Afterimage.
            event.registerEntityRenderer(SorceryEntities.AFTERIMAGE_DECOY.get(), NoopRenderer::new);
        });
    }

    private static void draw(SpecialFxPayload payload) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return; // The player is leaving the world.
        }
        if (payload.moment() == FxMoment.SKILL_BEGINS && ChargedLegs.takesTheStartOf(level.getEntity(payload.playerId()))) {
            return;
        }
        if (SPENDS_ENERGY.contains(payload.moment())) {
            BurningBody.uses(level.getEntity(payload.playerId()), payload.moment() == FxMoment.SKILL_BEGINS);
        }
        switch (payload.moment()) {
            case SKILL_BEGINS, PIERCED, IS_CRUSHED, FIST_GROWS -> VioletLimbs.strikes(level.getEntity(payload.playerId()), payload.moment() == FxMoment.SKILL_BEGINS);
            case THORNS, BLOW_LED_AWAY, SHOT_TURNS_ROUND, SHOT_KEPT, BLOW_KEPT, PULSE_BURSTS, IS_SLOWED -> VioletLimbs.work(level.getEntity(payload.playerId()));
            default -> {}
        }
        switch (payload.moment()) {
            case FOCUS_FILLED -> FilledForearms.at(level.getEntity(payload.playerId()), payload.strength(), payload.seed());
            case FLOOR_CRACKED -> cracksUnderAFoot(level, payload);
            case FLOOR_BURSTS -> {
                Vec3 inTheFloor = new Vec3(payload.x(), payload.y(), payload.z());
                FlyingStones.at(level, inTheFloor, payload.reach(), payload.seed());
                if (EffectSwitches.FLOOR_PRESS.isOn()) {
                    // The packet names a place in the block that breaks, and the dust lies on it.
                    PressedRing.at(level, new Vec3(inTheFloor.x, Math.floor(inTheFloor.y) + 1.0, inTheFloor.z), payload.reach() + PRESSED_BEYOND, payload.seed());
                }
            }
            case ENERGY_GATHERED -> Aura.gathers(payload.playerId());
            case FLASH_THROWS -> {
                LivingEntity thrown = struck(level, payload);
                BlackFlashTrail.of(level.getEntity(payload.playerId()), thrown, payload.blow() > 0);
                if (thrown != null && payload.blow() == 0) { // Once for the blow, however many it throws.
                    SoundMoment.THROW.playAt(level, thrown.position());
                }
            }
            case FLASH_STAYS_IN -> BlackFlashStaysIn.in(struck(level, payload), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()));
            case FLASH_GOES_THROUGH -> BlackFlashTrail.through(struck(level, payload), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.reach());
            case FLASH_BREAKS_GROUND -> BlackFlashEnd.breaksTheGround(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.reach());
            case FLASH_MARKS -> BlackFlashMark.on(struck(level, payload), payload.durationTicks());
            case NEW_STEP -> NewStepArrows.at(level.getEntity(payload.playerId()));
            case DODGED_IN_TIME -> {
                DodgeCast.at(level.getEntity(payload.playerId()), struck(level, payload));
                platesAreHeard(level, level.getEntity(payload.playerId()));
            }
            case BURSTS_THROUGH -> BurstThrough.at(new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()),
                payload.reach(), payload.endWidth(), payload.seed());
            case ENERGY_BREAKS_OUT -> EnergyBurst.at(level.getEntity(payload.playerId()));
            case FOCUS_CALLED -> {
                AuraInMoves.begins(level.getEntity(payload.playerId()), LiftedBlocks.Use.FOCUS);
                BurningBody.callsTheFocus(level.getEntity(payload.playerId()));
            }
            case SKILL_BEGINS -> AuraInMoves.begins(level.getEntity(payload.playerId()), LiftedBlocks.Use.SKILL);
            case OUTBURST -> SlabRing.at(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.reach(), payload.targets(), payload.seed());
            case THORNS -> ThornsOut.at(level.getEntity(payload.playerId()), struck(level, payload), payload.seed());
            case BROKE_FREE -> BreakFreeLook.at(level.getEntity(payload.playerId()), payload.durationTicks(), payload.seed());
            case QUICK_LEGS -> QuickLegsLook.at(level.getEntity(payload.playerId()), payload.dirY() > 0.0F, payload.seed());
            case AIR_PUSH -> AirPush.at(level.getEntity(payload.playerId()), payload.blow() == 0);
            case TORN_APART -> {
                LivingEntity torn = struck(level, payload);
                Entity player = level.getEntity(payload.playerId());
                if (torn != null) {
                    TornMob.at(level, torn, player == null ? torn.position() : player.position(), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.blow() == 1, payload.seed());
                }
            }
            case BLOW_LED_AWAY -> BlowLedAway.at(level.getEntity(payload.playerId()), struck(level, payload),
                payload.targets().size() < 2 ? null : level.getEntity(payload.targets().get(1)), payload.durationTicks(), payload.seed());
            case CAME_BACK -> WallThrowsBack.at(level, struck(level, payload), new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.seed());
            case ENERGY_RUNS_OUT, ENERGY_STANDS -> BlocksOnTheFloor.at(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.reach(), payload.moment() == FxMoment.ENERGY_RUNS_OUT, payload.durationTicks(), payload.seed());
            case PIERCED -> PierceRays.at(level, payload.targets(), payload.seed());
            case RING_DRAWN -> RingOnTheFloor.at(level, level.getEntity(payload.playerId()), new Vec3(payload.x(), payload.y(), payload.z()), payload.reach(), payload.durationTicks());
            case RING_PARRIES -> RingOnTheFloor.parries(payload.playerId(), new Vec3(payload.x(), payload.y(), payload.z()),
                new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.seed());
            case SHROUDED -> ShroudLook.at(level.getEntity(payload.playerId()), payload.durationTicks());
            case SENSES -> SensedOnes.at(level, payload);
            case MIRE -> MireOnTheFloor.at(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.reach(), payload.durationTicks());
            case SHOT_KEPT -> ShotInOrb.at(level.getEntity(payload.playerId()), new Vec3(payload.x(), payload.y(), payload.z()), payload.durationTicks());
            case KEPT_SHOT_GOES -> {
                ShotInOrb.goesOff(payload.playerId(), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.seed());
                TailOfAShot.at(level, payload.targets(), new Vec3(payload.x(), payload.y(), payload.z()), TailOfAShot.OF_A_SPEAR);
            }
            case SHOT_SCATTERS -> TailOfAShot.at(level, payload.targets(), new Vec3(payload.x(), payload.y(), payload.z()), TailOfAShot.OF_A_NEEDLE);
            case SHOT_TURNS_ROUND -> ShotSentBack.at(level, payload.targets(), new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.reach(), payload.seed());
            case BLOW_BLOCKED -> {
                Entity player = level.getEntity(payload.playerId());
                boolean paid = payload.strength() > 0.0F;
                if (paid) {
                    BurningBody.uses(player, false);
                    VioletLimbs.work(player);
                }
                if (!paid || !EnergyWall.holds(player)) {
                    BlockedBlow.at(player, struck(level, payload), payload.seed());
                }
            }
            case BLOW_PARRIED -> ParriedBlow.at(level.getEntity(payload.playerId()), struck(level, payload), payload.strength() > 0.0F, payload.seed());
            case SHOT_STOPPED -> {
                Vec3 goes = new Vec3(payload.dirX(), payload.dirY(), payload.dirZ());
                // Only one that meets his arms meets the wall.
                if (payload.strength() <= 0.0F && goes.lengthSqr() > 0.0 && EnergyWall.holdsAShot(level.getEntity(payload.playerId()))) {
                    return;
                }
                StoppedShot.at(level, level.getEntity(payload.playerId()), payload.targets().getFirst(), payload.strength() > 0.0F, new Vec3(payload.x(), payload.y(), payload.z()),
                    goes.lengthSqr() > 0.0 ? goes : Vec3.ZERO, payload.seed());
            }
            case OWES_BLOWS -> {
                Entity debtor = level.getEntity(payload.playerId());
                // It is said again as long as the debt stands: only its beginning is a payment, and not that he comes into view with one.
                if (payload.blow() > 0 && EffectSwitches.BORROWED_TIME.isOn() && debtor != null && !DebtSigns.owes(debtor) && BurningBody.isKnown(debtor)) {
                    BurningBody.uses(debtor, false);
                }
                DebtSigns.of(debtor, struck(level, payload), payload.blow(), payload.strength(), payload.durationTicks());
            }
            case WINDS_UP -> GatheringAir.at(level.getEntity(payload.playerId()), payload.actionId(), payload.durationTicks());
            case BLOW_GOES -> blowGoes(level, payload);
            case IS_THROWN -> ThrownWay.of(level, level.getEntity(payload.playerId()), struck(level, payload), payload.durationTicks() / 20.0F, payload.seed());
            case HITS_WALL -> WallStar.at(level, level.getEntity(payload.playerId()), new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.seed());
            case DRIVES_AHEAD -> Furrow.ofHeels(level, level.getEntity(payload.playerId()), struck(level, payload), payload.durationTicks(), payload.seed());
            case WAS_READY -> ReadyAnswer.at(level.getEntity(payload.playerId()), struck(level, payload), payload.blow() == 1);
            case BLOW_KEPT -> EnergyTouch.at(level, payload.playerId(), struck(level, payload), EnergyTouch.Look.KEPT, payload.seed());
            case IS_SLOWED -> EnergyTouch.at(level, payload.playerId(), struck(level, payload), EnergyTouch.Look.SLOWED, payload.seed());
            case IS_CRUSHED -> EnergyTouch.at(level, payload.playerId(), struck(level, payload), EnergyTouch.Look.CRUSHED, payload.seed());
            case PULLED_TOGETHER -> PulledTogether.at(level, new Vec3(payload.x(), payload.y(), payload.z()), payload.reach(), payload.targets(), payload.seed());
            case SEAL_THROWS_BACK -> SealInTheAir.at(struck(level, payload), new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()), payload.seed());
            case PINNED_TO_WALL -> {
                Vec3 flew = new Vec3(payload.dirX(), payload.dirY(), payload.dirZ());
                WallThrowsBack.at(level, struck(level, payload), new Vec3(payload.x(), payload.y(), payload.z()), flew, payload.seed());
                WallHolds.at(level, struck(level, payload), flew, payload.durationTicks() / 20.0F);
            }
            case SLIPS_AWAY -> Afterimage.leave(payload.playerId());
            case LEAVES_AN_IMAGE -> Afterimage.leaveFor(payload.playerId(), struck(level, payload));
            case FIST_GROWS -> EnergyTouch.at(level, payload.playerId(), struck(level, payload), EnergyTouch.Look.GREW, payload.seed());
            case PULSE_BURSTS -> BurstThrough.ofAGuard(new Vec3(payload.x(), payload.y(), payload.z()), new Vec3(payload.dirX(), payload.dirY(), payload.dirZ()),
                payload.reach(), payload.endWidth(), payload.seed());
        }
    }

    /** A special strikes: what it does to the air, and the dust of its leap. */
    private static void blowGoes(ClientLevel level, SpecialFxPayload payload) {
        Entity player = level.getEntity(payload.playerId());
        switch (payload.shape()) {
            case NONE -> {}
            case LIMB -> TornAir.at(player, payload.actionId());
            case BODY -> RushLines.at(player, payload.actionId());
            case FLOOR -> Furrow.ofAFoot(level, player, payload.actionId(), payload.seed());
            case WALL -> PushedAir.at(player);
        }
        LeapDust.at(level, player, payload.reach(), payload.seed());
    }

    /**
     * A perfect dodge is heard where the player is, by everybody whose game was told of it. The client plays it and not the server,
     * so that it comes with the picture, at the same moment and for the same dodges. Its switch is asked by {@link SwitchedSounds}.
     */
    private static void platesAreHeard(ClientLevel level, @Nullable Entity player) {
        if (player != null) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(), SorcerySounds.DODGE_PERFECT.get(), SoundSource.PLAYERS, 1.0F, 1.0F, false);
        }
    }

    /** The first target, or null when this client does not know him. */
    @Nullable
    private static LivingEntity struck(ClientLevel level, SpecialFxPayload payload) {
        return !payload.targets().isEmpty() && level.getEntity(payload.targets().getFirst()) instanceof LivingEntity living ? living : null;
    }

    /**
     * The nearest solid blocks break loose, tilt and close again after a second and a half. The same stand-in block as in
     * Epic Fight's own cracks: only this client sees it, and the real block comes back by itself. Whoever has switched
     * those off in Epic Fight's settings gets none here either. More blocks also tilt more: a harder push.
     */
    private static void cracksUnderAFoot(ClientLevel level, SpecialFxPayload payload) {
        if (!ClientConfig.groundSlams) {
            return;
        }
        RandomSource random = RandomSource.create(payload.seed());
        float tilts = TILTS * Math.max(1.0F, payload.reach() / TILT_AS_DRAWN);
        FloorWave.nearestBlocks(new Vec3(payload.x(), payload.y(), payload.z())).stream()
            .filter(block -> mayCrack(level, block)).limit(Math.round(payload.reach())).forEach(block -> {
                BlockState real = level.getBlockState(block);
                FractureBlockState broken = FractureBlock.getDefaultFractureBlockState(null);
                broken.setFractureInfo(block, real, new Vector3f(), new Quaternionf().rotationXYZ(
                    upTo(random, tilts), upTo(random, TURNS), upTo(random, tilts)), 0.0, LIES_BROKEN);
                level.setBlock(block, broken, 0);
                if (real.shouldSpawnTerrainParticles()) {
                    LevelUtil.createParticle(level, block, real);
                }
            });
    }

    /** At least half of it, to one side or the other: a slab that hardly moves is no crack. */
    private static float upTo(RandomSource random, float most) {
        return (random.nextBoolean() ? 1.0F : -1.0F) * most * (0.5F + 0.5F * random.nextFloat());
    }

    /** A solid block with nothing solid on it, that is not broken yet and holds nothing, as a chest does. */
    private static boolean mayCrack(ClientLevel level, BlockPos block) {
        BlockState state = level.getBlockState(block);
        BlockPos above = block.above();
        return LevelUtil.canTransferShockWave(level, block, state) && !(state instanceof FractureBlockState)
            && !(state.getBlock() instanceof EntityBlock) && !LevelUtil.canTransferShockWave(level, above, level.getBlockState(above));
    }
}
