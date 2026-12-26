package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Cursed energy takes the weight out of the air round a body: blocks of energy and pieces of the ground lift off, circle him, and
 * circle faster the longer he gathers. Rings on the floor run inwards, and the floor cracks. At the end all of it runs into his
 * fists.
 * <p>
 * The pieces of the ground have the colour of the block he stands on and the light of the place. Off the ground there are none.
 * No block is drawn before his face or close to the camera: the enemy has to stay in sight, also from over the shoulder.
 */
final class WeightlessAura implements DrawnEffect {

    private static final int BLOCKS = 40;
    private static final int BLOCKS_OF_OTHERS = 12;
    /** Every so many blocks one is a piece of the ground. */
    private static final int GROUND_EVERY = 4;
    private static final double COMES = 0.18;
    private static final double GOES = 0.35;
    /** Seconds in which everything runs into the fists. */
    private static final float GATHERS = 0.26F;
    /** Radians a second at the start, and how much faster in every further second, up to so many seconds. */
    private static final double TURNS = 0.75;
    private static final double TURNS_FASTER = 1.6;
    private static final double FASTER_FOR = 1.5;
    private static final double HEIGHT = 1.95;
    private static final double HEIGHT_OF_GROUND = 1.15;
    /** Nearer to the camera than this nothing is drawn. */
    private static final double CLEAR_VIEW = 1.0;
    /** When the rings on the floor run inwards, in seconds, and how long one takes. */
    private static final float[] RINGS_AT = {0.0F, 0.06F, 0.12F, 1.0F, 1.06F};
    private static final float RING_LASTS = 0.36F;
    private static final double RING_WIDTH = 1.25;

    /**
     * One block on its way round him.
     *
     * @param angle  where it starts
     * @param radius of its circle
     * @param phase  how far it has risen at the start, 0 to 1
     * @param lives  seconds from the floor to the top
     * @param turns  how fast it tumbles, and which way
     */
    private record Lifted(double angle, double radius, double phase, double lives, double size, double turns, boolean ground) {}

    private final AbstractClientPlayer player;
    private final List<Lifted> blocks = new ArrayList<>();
    private double strength;
    private float last;
    /** The moment from which all runs into the fists; below 0 while it does not. */
    private float gathersFrom = -1.0F;
    private boolean mayGather;
    private boolean gone;

    WeightlessAura(AbstractClientPlayer player, boolean inFull) {
        this.player = player;
        ParticleStatus particles = Minecraft.getInstance().options.particles().get();
        int most = inFull ? BLOCKS : BLOCKS_OF_OTHERS;
        int count = particles == ParticleStatus.ALL ? most : particles == ParticleStatus.DECREASED ? most / 2 : most / 4;
        RandomSource random = RandomSource.create();
        for (int i = 0; i < count; i++) {
            boolean ground = i % GROUND_EVERY == 0;
            // The golden angle: however many there are, they stand evenly round him.
            blocks.add(new Lifted(i * 2.399 + between(random, -0.3, 0.3), between(random, 0.72, 1.12) + (ground ? 0.18 : 0.0), random.nextDouble(),
                ground ? between(random, 2.2, 3.4) : between(random, 1.5, 2.5), ground ? between(random, 0.13, 0.21) : between(random, 0.045, 0.10),
                between(random, -1.0, 1.0), ground));
        }
    }

    private static double between(RandomSource random, double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    void gather() {
        mayGather = true;
    }

    boolean isGone() {
        return gone;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        if (mayGather && gathersFrom < 0.0F) {
            gathersFrom = seconds;
        }
        boolean gathers = gathersFrom >= 0.0F;
        // The word that he is complete and the end of the stance come in two messages: so it is not let go while it may still gather.
        strength = Mth.clamp(strength + (gathers || Aura.isOn(player) ? passed / COMES : -passed / GOES), 0.0, 1.0);
        double gathered = gathers ? (seconds - gathersFrom) / GATHERS : 0.0;
        gone = player.isRemoved() || gathered >= 1.0 || strength <= 0.0 && seconds > 0.0F;
        if (gone) {
            return false;
        }
        Vec3 feet = player.getPosition(partialTick);
        BlockPos below = BlockPos.containing(feet.x, feet.y - 0.2, feet.z);
        BlockState floor = player.level().getBlockState(below);
        boolean stands = player.onGround() && !floor.isAir();
        if (stands) {
            onTheFloor(brush, feet, seconds);
        }
        Vec3[] fists = gathers ? fists(partialTick) : null;
        Vec3 look = Vec3.directionFromRotation(0.0F, player.getViewYRot(partialTick));
        Vec3 aside = look.cross(new Vec3(0.0, 1.0, 0.0));
        Vec3 goes = new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo).scale(20.0);
        double faster = Math.min(seconds, FASTER_FOR);
        // Up to then faster and faster, from then on as fast as it has got.
        double turned = TURNS * seconds + TURNS_FASTER * (faster * faster + 2.0 * FASTER_FOR * (seconds - faster));
        double closer = 1.0 - 0.3 * faster / FASTER_FOR;
        int ground = floor.getMapColor(player.level(), below).col;
        int light = LevelRenderer.getLightColor(player.level(), player.blockPosition());
        double pull = Math.pow(Math.clamp(gathered, 0.0, 1.0), 2.6);

        for (int i = 0; i < blocks.size(); i++) {
            Lifted block = blocks.get(i);
            if (block.ground() && !stands) {
                continue;
            }
            double risen = (seconds / block.lives() + block.phase()) % 1.0;
            double angle = block.angle() + turned * (block.ground() ? 0.6 : 1.0) + risen * 0.8;
            double radius = block.radius() * closer;
            // It hangs back when he moves, the more the higher it has risen.
            Vec3 middle = feet.subtract(goes.scale(0.16 * risen));
            double height = 0.03 + (block.ground() ? HEIGHT_OF_GROUND : HEIGHT) * (1.0 - (1.0 - risen) * (1.0 - risen)) * Math.min(1.0, seconds * 3.0);
            Vec3 round = new Vec3(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
            boolean beforeHisFace = round.dot(look) > 0.25 && Math.abs(round.dot(aside)) < 0.55 && height > 0.75;
            double size = block.size() * strength * Math.min(1.0, risen / 0.12) * Math.min(1.0, (1.0 - risen) / 0.2) * (beforeHisFace && !gathers ? 0.35 : 1.0);
            Vec3 place = middle.add(round).add(0.0, height, 0.0);
            double stretched = 1.0;
            if (fists != null) {
                place = place.lerp(fists[i % fists.length], pull);
                size *= 1.0 - 0.45 * pull;
                stretched = 1.0 + 6.4 * pull * (1.0 - pull);
            }
            if (size < 0.01 || brush.distanceTo(place) < CLEAR_VIEW) {
                continue;
            }
            Quaternionf tumbles = new Quaternionf().rotationXYZ((float) (seconds * block.turns() * 0.9), (float) angle, (float) (block.turns() * 3.0));
            if (block.ground()) {
                brush.block(place, size, size * stretched, tumbles, brightness -> shaded(ground, brightness), light);
                // What lifts it glows under it.
                brush.block(place.add(0.0, -0.62 * size, 0.0), size * 0.55, size * 0.3, tumbles, EffectColors.CURSED_ENERGY::at, LightTexture.FULL_BRIGHT);
            } else {
                brush.block(place, size, size * stretched, tumbles, EffectColors.CURSED_ENERGY::at, LightTexture.FULL_BRIGHT);
            }
        }
        return true;
    }

    private void onTheFloor(Brush brush, Vec3 feet, float seconds) {
        Vec3 floor = feet.add(0.0, 0.02, 0.0);
        brush.onTheFloor(EffectSheet.cracks((int) (seconds * 10.0F) % 4 != 0), floor, EffectSheet.CRACKS_BLOCKS * strength);
        for (float begins : RINGS_AT) {
            double age = (seconds - begins) / RING_LASTS;
            if (age >= 0.0 && age < 1.0) {
                double inwards = 1.0 - Math.pow(1.0 - age, 2.4);
                brush.wave(EffectSheet.energyWave((int) (age * EffectSheet.WAVE_PICTURES)), floor.add(0.0, 0.10, 0.0), new Vec3(0.0, 1.0, 0.0),
                    RING_WIDTH - 0.9 * inwards, 0.10, 0.1);
            }
        }
    }

    /** Both his fists, or his chest twice when Epic Fight does not animate him. */
    private Vec3[] fists(float partialTick) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch == null) {
            Vec3 chest = player.getPosition(partialTick).add(0.0, player.getBbHeight() * 0.7, 0.0);
            return new Vec3[] {chest, chest};
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        return new Vec3[] {Limb.RIGHT_ARM.at(patch, pose, 1.0, partialTick), Limb.LEFT_ARM.at(patch, pose, 1.0, partialTick)};
    }

    /** The colour of the ground as the game's map has it, darker or lighter. */
    private static int shaded(int color, int brightness) {
        float share = 0.55F + 0.15F * brightness;
        return Math.min(255, (int) ((color >> 16 & 255) * share)) << 16 | Math.min(255, (int) ((color >> 8 & 255) * share)) << 8
            | Math.min(255, (int) ((color & 255) * share));
    }
}
