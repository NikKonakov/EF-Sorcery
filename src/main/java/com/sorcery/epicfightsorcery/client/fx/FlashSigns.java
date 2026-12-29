package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.flash.FlashModel;
import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import com.sorcery.epicfightsorcery.core.data.FlashShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * How the gauge of Black Flash looks: black and red bolts in the corners of the player's own picture, which grow with it, and
 * bolts on the fists that everybody sees. There is no bar and no number. The corners belong to one lightning that says the Zone too
 * ({@link EdgeLightning}). With that one switched off they have bolts of their own; in the Zone the edge then belongs to the wire
 * ({@link ZoneWire}) and the gauge keeps only its bolts from the sides, since in the corners the two would tangle.
 * <p>
 * The corners show what his own game is told ({@code combat/flash/FlashView}); on the fists there is only what everybody is told
 * ({@code core/data/FlashShown}).
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class FlashSigns {

    private static final double FARTHEST = 32.0;
    private static final List<String> FISTS = List.of("Hand_R", "Hand_L");
    private static final List<String> SHOULDERS = List.of("Arm_R", "Arm_L");
    private static final int BLOCKS = 6;
    private static final double BLOCKS_APART = 0.05;
    /** In first person the fists are close to the eyes. */
    private static final double SIZE_CLOSE = 0.35;

    /** Whose fists are drawn now, by network id. */
    private static final Map<Integer, Fists> SEEN = new HashMap<>();

    public FlashSigns() {
        NeoForge.EVENT_BUS.addListener(FlashSigns::onClientTick);
    }

    /** What the one lightning at the edge shows of this player's own gauge. */
    static EdgeLightning.Gauge inTheCorners(LocalPlayer player) {
        FlashView gauge = SorceryPlayers.view(player).flash();
        long now = player.level().getGameTime();
        return EffectSwitches.FLASH_GAUGE.isOn() ? EdgeLightning.Gauge.of(stage(gauge, now), gauge.withinStage(), gauge.lockLeft(now)) : EdgeLightning.Gauge.NONE;
    }

    /** Between the end of the lock and the server's word of it the gauge still reads full. */
    private static FlashModel.Stage stage(FlashView gauge, long now) {
        return gauge.lockedUntil() > 0L ? FlashModel.Stage.LOCKED : gauge.stage(now);
    }

    /** Draws the bolts for this player's own gauge: in the corners, unless the one lightning is there, and from the sides. @param isDark a Black Flash is coming, and its sparks have the picture to themselves */
    static void corners(ScreenEdge edge, LocalPlayer player, double seconds, boolean isDark) {
        FlashView gauge = SorceryPlayers.view(player).flash();
        long now = player.level().getGameTime();
        FlashModel.Stage stage = stage(gauge, now);
        if (stage == FlashModel.Stage.NOTHING || stage == FlashModel.Stage.ASLEEP) {
            return;
        }
        double share = stage == FlashModel.Stage.LOCKED ? gauge.lockLeft(now) : gauge.withinStage();
        // White flashes, more than three a second at a full gauge: not for somebody who has turned lightning flashes off in the game.
        boolean strikesFromTheSides = EffectSwitches.FLASH_SIDES.isOn() && BlackFlashView.showsHardPictures();
        boolean wireHasTheEdge = EffectSwitches.ZONE_WIRE.isOn() && secondsOfTheZone(player, 0.0F) > 0.0;
        if (EffectSwitches.FLASH_GAUGE.isOn() && !EffectSwitches.ONE_LIGHTNING.isOn() && !(strikesFromTheSides && wireHasTheEdge)) {
            edge.bolts(stage, share, seconds);
        }
        if (strikesFromTheSides && !isDark) {
            edge.sideBolts(stage, share, seconds);
        }
    }

    /** 0 when he is not in it. */
    static double secondsOfTheZone(LocalPlayer player, float partialTick) {
        return SorceryPlayers.view(player).zone().secondsLeft(player.level().getGameTime() + (double) partialTick);
    }

    private static FlashShown shown(AbstractClientPlayer player) {
        return EffectSwitches.FLASH_GAUGE.isOn() ? SorceryPlayers.view(player).flashShown() : FlashShown.NONE;
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        SEEN.values().removeIf(fists -> fists.over);
        for (AbstractClientPlayer player : level.players()) {
            if (!SEEN.containsKey(player.getId()) && sparks(player)) {
                Fists fists = new Fists(player);
                if (DrawnEffects.start(fists, 0.0F)) {
                    SEEN.put(player.getId(), fists);
                }
            }
        }
    }

    private static boolean sparks(AbstractClientPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        return player.isAlive() && !player.isRemoved() && !player.isInvisible() && !player.isSpectator() && player.level() == minecraft.level
            && minecraft.player != null && player.distanceToSqr(minecraft.player) < FARTHEST * FARTHEST && shown(player) != FlashShown.NONE;
    }

    /** The bolts on both fists of one player. */
    private static final class Fists implements DrawnEffect {

        private final AbstractClientPlayer player;
        private boolean over;

        private Fists(AbstractClientPlayer player) {
            this.player = player;
        }

        @Override
        public boolean draw(Brush brush, float seconds, float partialTick) {
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            over = patch == null || !sparks(player);
            if (over) {
                return false;
            }
            if (BlackFlashSparks.isDark(partialTick)) {
                return true; // The sparks over the picture have it to themselves: nothing at the fist beside them.
            }
            boolean full = shown(player) == FlashShown.ALWAYS;
            double size = LimbPlace.isHisOwnView(player) ? SIZE_CLOSE : 1.0;
            Pose pose = patch.getAnimator().getPose(partialTick);
            for (int i = 0; i < FISTS.size(); i++) {
                if (patch.getArmature().hasJoint(FISTS.get(i))) {
                    Vec3 fist = LimbPlace.seen(patch, pose, FISTS.get(i), new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick);
                    RandomSource random = Lightning.now(seconds, player.getId() * 2 + i);
                    if (full) {
                        Lightning.burst(brush, fist, new Vec3(0.0, 1.0, 0.0), 0.25, Lightning.fewer(3), 0.70 * size, 0.065 * size, random);
                        blocks(brush, fist, i, seconds, size);
                        if (size == 1.0) {
                            upTheArm(brush, patch, pose, i, fist, partialTick, random);
                        }
                    } else if (random.nextInt(11) < 2) {
                        Lightning.draw(brush, Lightning.path(fist, fist.add(Lightning.anywhere(random).scale(0.5 * size)), 0.10 * size, random), 0.045 * size, true);
                    }
                }
            }
            return true;
        }

        /** From behind him his fists are hidden by his own back: so a bolt runs up each arm, over the shoulder. */
        private void upTheArm(Brush brush, LivingEntityPatch<?> patch, Pose pose, int which, Vec3 fist, float partialTick, RandomSource random) {
            String shoulder = SHOULDERS.get(which);
            if (patch.getArmature().hasJoint(shoulder)) {
                Vec3 up = LimbPlace.inTheWorld(patch, pose, shoulder, new Vec3(0.0, -0.05, 0.0), partialTick).add(0.0, 0.18, 0.0);
                Lightning.blazing(brush, Lightning.path(brush.nearer(fist, 0.12), brush.nearer(up, 0.18), 0.13, random), 0.045);
            }
        }

        /** Small black and red blocks that rise from the fist. */
        private void blocks(Brush brush, Vec3 fist, int which, float seconds, double size) {
            double lives = BLOCKS * BLOCKS_APART;
            for (int i = 0; i < BLOCKS; i++) {
                double age = (seconds + i * BLOCKS_APART) % lives;
                RandomSource random = RandomSource.create((long) ((seconds + i * BLOCKS_APART) / lives) * 7919L + i * 31L + which);
                random.nextFloat();
                Vec3 place = fist.add((random.nextDouble() - 0.5) * 0.24 * size, (age * 1.1 + random.nextDouble() * 0.1) * size, (random.nextDouble() - 0.5) * 0.24 * size);
                brush.block(place, 0.075 * size * (1.0 - age / lives), new Quaternionf().rotationXYZ((float) age * 9.0F, i, 0.0F), EffectColors.BLACK_FLASH);
            }
        }
    }
}
