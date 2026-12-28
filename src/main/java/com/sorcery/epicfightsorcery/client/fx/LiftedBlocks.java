package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.combat.fist.PhasedClip;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The aura of cursed energy at the moment he uses it: the ground lets blocks go, they hang round him as if they had no weight, and run
 * into the limb that needs them, so that they arrive with the blow. Blue is the Focus, violet is cursed energy. Pieces of the ground
 * only hang; when the energy is gone they drop and lie there for a moment. When it is seen is decided in {@link AuraInMoves}.
 */
final class LiftedBlocks implements DrawnEffect {

    /** What the energy is for. */
    enum Use {
        /** The Focus was called: into both fists, where its fire burns from then on. */
        FOCUS(14, 3, 1.20, 0.20, 1.25, EffectColors.FOCUS),
        /** A special with Focus: into the limb that strikes first. */
        SPECIAL(16, 5, 1.75, 0.18, 0.0, EffectColors.CURSED_ENERGY, EffectColors.FOCUS),
        /** A skill of cursed energy with a wind-up. */
        SKILL(20, 5, 1.60, 0.13, 1.40, EffectColors.CURSED_ENERGY);

        private final int blocks;
        private final int ground;
        private final double highest;
        private final double runs;
        private final double ring;
        private final EffectColors[] colors;

        /**
         * @param highest blocks over the floor
         * @param runs    seconds in which a block runs into the limb
         * @param ring    the radius of the ring that runs inwards on the floor as it begins; 0 = the floor cracks
         */
        Use(int blocks, int ground, double highest, double runs, double ring, EffectColors... colors) {
            this.blocks = blocks;
            this.ground = ground;
            this.highest = highest;
            this.runs = runs;
            this.ring = ring;
            this.colors = colors;
        }
    }

    /** Seconds from the press until the Focus is in his fists. */
    private static final double INTO_THE_FISTS = 0.45;
    /** The fire begins so many seconds before the last block is there. */
    private static final double FIRE_BEFORE = 0.10;
    /** The word of the server may come before the clip, or before the player's own state: so many seconds it is waited for both. */
    private static final float WAITS = 0.30F;
    private static final double RISES = 0.12;
    /** They rise on slowly while a long wind-up lasts, but not for longer than this. */
    private static final double RISES_ON = 1.2;
    /** How fast they begin to go round him, in radians a second, and how far they get at most: a long wind-up must not carry them before his face. */
    private static final double TURNS = 1.3;
    private static final double TURNS_AT_MOST = 0.75;
    /** So much of his own way they stay behind, but never more blocks than this: they would hang between him and the camera. */
    private static final double STAYS_BEHIND = 0.65;
    private static final double BEHIND_AT_MOST = 0.5;
    /** A piece of the ground drops when he is so many blocks away from where he let it go. */
    private static final double GROUND_LETS_GO = 1.0;
    /** A hit is told of up to so many seconds after the blow could last meet somebody; one that comes later is not the one the energy was for. */
    private static final double HITS_WITHIN = 0.40;
    /** A hit can be told of in the very picture in which the energy arrives. */
    private static final double AS_GOOD_AS_THERE = 0.06;
    private static final double RIM = 0.026;
    private static final double RING_LASTS = 0.30;
    private static final double CRACKS_LAST = 1.1;
    private static final double CRACKS_WIDE = 0.86;
    private static final double LETS_GO = 0.15;
    /** A piece of the ground is gone so many seconds after it dropped. */
    private static final double LIES = 0.70;
    /** Nearer to the camera than this nothing is drawn. */
    private static final double CLEAR_VIEW = 1.0;
    private static final Vec3 UP = new Vec3(0.0, 1.0, 0.0);

    /**
     * One block.
     *
     * @param angle  round him, from his right hand side to the front
     * @param late   seconds after the others
     * @param turns  how fast it tumbles, and which way
     * @param colors null for a piece of the ground
     */
    private record Block(double angle, double radius, double high, double size, double late, double turns, @Nullable EffectColors colors) {}

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final Use use;
    private final Vec3 from;
    private final Vec3 ahead;
    private final Vec3 right;
    private final boolean stands;
    private final int ground;
    private final int light;
    private final List<Block> blocks = new ArrayList<>();
    private final List<Scatter> arrivals = new ArrayList<>();
    private final RandomSource random = RandomSource.create();
    /** The blow the energy goes into, and which strike of its clip, once that has begun. */
    @Nullable private AttackAnimation blow;
    private int strike;
    /** When all of it was in the limb, and when he let go of it before that; or no time as yet. */
    private float arrivedAt = Float.MAX_VALUE;
    private float lostAt = Float.MAX_VALUE;
    private float groundLeftAt = Float.MAX_VALUE;
    /** The last moment, as yet, at which the blow could meet somebody: a charge does so for a long way. */
    private float couldHitAt;
    /** When the blow met somebody. The violet ring is for a hit and not for a blow into the air. */
    private float hitAt = Float.MAX_VALUE;
    private boolean hits;
    /** A Black Flash has no violet and no blue in it, and none comes back after it. */
    private boolean flash;
    private boolean over;
    private Vec3 struck = Vec3.ZERO;
    private Vec3 strikesTo = Vec3.ZERO;
    /** Seconds until the energy has to be there. */
    private double left = INTO_THE_FISTS;
    /** Seconds in which they run in; shorter for a blow that waits for the floor while they are on their way. */
    private double runsIn;
    private float drawnAt;

    LiftedBlocks(AbstractClientPlayer player, LivingEntityPatch<?> patch, Use use, boolean inFull) {
        this.player = player;
        this.patch = patch;
        this.use = use;
        this.runsIn = use.runs;
        this.from = player.position();
        this.ahead = Vec3.directionFromRotation(0.0F, player.getYRot());
        this.right = ahead.cross(UP);
        BlockPos below = BlockPos.containing(from.x, from.y - 0.2, from.z);
        BlockState floor = FloorWave.blockAt(player.level(), below);
        this.stands = player.onGround() && !floor.isAir();
        this.ground = GroundColor.of(player.level(), below, floor);
        this.light = LevelRenderer.getLightColor(player.level(), player.blockPosition());
        int energy = FlyingPiece.asMany(inFull ? use.blocks : use.blocks / 2);
        for (int i = 0; i < energy; i++) {
            // The golden angle: however many there are, they stand evenly round him. Before him they stay below the hands.
            double angle = i * 2.399 + between(-0.25, 0.25);
            double high = between(0.45, use.highest);
            high = Math.max(Math.sin(angle), Math.sin(angle + TURNS_AT_MOST)) > 0.25 && high > 0.62 ? between(0.25, 0.55) : high;
            blocks.add(new Block(angle, between(0.50, 0.95), high, between(0.065, 0.12), between(0.0, 0.045), between(-1.0, 1.0), use.colors[i % use.colors.length]));
        }
        for (int i = stands ? FlyingPiece.asMany(use.ground) : 0; i > 0; i--) {
            // Only at his sides: neither before the fist nor right before the camera behind him.
            blocks.add(new Block((i % 2 == 0 ? 0.0 : Math.PI) + between(-0.4, 0.35), between(0.62, 1.07), 0.5 * between(0.45, use.highest), between(0.15, 0.21), between(0.0, 0.045),
                between(-1.0, 1.0), null));
        }
    }

    private double between(double least, double most) {
        return least + (most - least) * random.nextDouble();
    }

    /** The blocks are still on their way into his fists, and the fire of the Focus waits for them. */
    boolean keepsTheFireBack() {
        return use == Use.FOCUS && isOnItsWay() && left > FIRE_BEFORE;
    }

    /** Neither in the limb yet nor given up. */
    boolean isOnItsWay() {
        return !isOver() && arrivedAt == Float.MAX_VALUE && lostAt == Float.MAX_VALUE;
    }

    boolean isOver() {
        return over || !DrawnEffects.isThere(player);
    }

    /** A blow of this player has met somebody. */
    void hits() {
        hits |= arrivedAt != Float.MAX_VALUE ? drawnAt - couldHitAt < HITS_WITHIN : blow != null && left < AS_GOOD_AS_THERE;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (isOver()) {
            over = true;
            return false;
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        List<Limb> limbs = follow(seconds, partialTick);
        drawnAt = seconds;
        List<Vec3> ends = limbs.stream().map(limb -> limb.at(patch, pose, 1.0, partialTick)).toList();
        if (left <= 0.0 && isOnItsWay()) {
            arrivedAt = seconds;
            couldHitAt = seconds;
            if (use == Use.FOCUS) {
                strikesTo = ahead;
                ends.forEach(end -> arrivals.add(Scatter.of(end, from.y, strikesTo.add(0.0, 0.4, 0.0).normalize(), 8, 2.4, 0.085, 0.30, EffectColors.FOCUS, random)));
            }
        }
        if (hits && use == Use.SPECIAL && hitAt == Float.MAX_VALUE && arrivedAt != Float.MAX_VALUE) {
            hitAt = seconds;
            struck = ends.getFirst();
            // Where the limb is by now and not where he looked at the press.
            Vec3 out = struck.subtract(player.getPosition(partialTick)).multiply(1.0, 0.0, 1.0);
            strikesTo = out.length() < 0.2 ? Vec3.directionFromRotation(0.0F, player.getYRot()) : out.normalize();
            arrivals.add(Scatter.of(struck, from.y, strikesTo.add(0.0, 0.15, 0.0).normalize(), 14, 7.0, 0.16, 0.60, EffectColors.CURSED_ENERGY, random));
        }
        boolean lost = lostAt != Float.MAX_VALUE;
        double after = seconds - Math.min(arrivedAt, lostAt);
        if (after >= LIES && seconds - couldHitAt >= HITS_WITHIN + LIES && seconds >= CRACKS_LAST) {
            over = true;
            return false;
        }
        flash |= BlackFlashView.isHeldBy(player, partialTick);
        boolean hidden = BlackFlashView.hidesEnergy(player, partialTick);
        if (stands && !flash && !hidden) {
            onTheFloor(brush, seconds);
        }
        // Whoever has vanished is not given away by what hangs round him.
        boolean shows = !flash && !VanishView.isUnseen(patch) && !hidden;
        if (shows && after < 0.10 && !LimbPlace.isHisOwnView(player) && BodyShape.isKnown(patch)) {
            BodyShape.of(patch, partialTick).rim(brush, player, RIM * Math.min(1.0, seconds / 0.08) * Mth.clamp(1.0 - after / 0.10, 0.0, 1.0), use.colors[0].at(3));
        }
        Vec3 moved = player.getPosition(partialTick).subtract(from);
        double behind = Math.min(STAYS_BEHIND * moved.length(), BEHIND_AT_MOST);
        Vec3 goesWith = moved.subtract(moved.normalize().scale(behind));
        if (moved.length() > GROUND_LETS_GO) {
            groundLeftAt = Math.min(groundLeftAt, seconds);
        }
        for (int i = 0; i < blocks.size(); i++) {
            Block block = blocks.get(i);
            double since = seconds - block.late();
            if (since < 0.0) {
                continue;
            }
            if (block.colors() == null) {
                piece(brush, block, since, Math.max(after, seconds - groundLeftAt), !flash && !hidden);
            } else if (shows && (!lost || after < LETS_GO)) {
                energy(brush, block, i, since, goesWith, ends.get(i % ends.size()), lost ? 1.0 - after / LETS_GO : 1.0);
            }
        }
        if (shows) {
            released(brush, ends, seconds);
        }
        return true;
    }

    /** Works out how many seconds are left until the energy has to be there, and in which limbs. */
    private List<Limb> follow(float seconds, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        AttackAnimation attack = playing.getRealAnimation().get() instanceof AttackAnimation striking ? striking : null;
        boolean blendsIn = playing.getAnimation().get().isLinkAnimation();
        double at = playing.getPrevElapsedTime() + (playing.getElapsedTime() - playing.getPrevElapsedTime()) * partialTick;
        if (!isOnItsWay()) {
            if (arrivedAt != Float.MAX_VALUE) {
                left = 0.0;
                if (attack != null && attack == blow && !blendsIn && at <= attack.phases[strike].contact) {
                    couldHitAt = seconds;
                }
            }
            return limbs();
        }
        EnergyShown energy = SorceryPlayers.view(player).energy();
        double calm = use == Use.FOCUS ? INTO_THE_FISTS - seconds : Double.MAX_VALUE;
        // Blocks that are already on their way into the fists do not turn round to a foot.
        boolean takesIt = switch (use) {
            case FOCUS -> calm > use.runs && energy == EnergyShown.NEXT_BLOW;
            // An ordinary blow can begin before the server has said that the special is over.
            case SPECIAL -> attack instanceof SpecialAnimation && energy == EnergyShown.SPECIAL;
            case SKILL -> true;
        };
        if (takesIt && attack != null && attack != blow) {
            int next = nextStrike(attack, blendsIn, at);
            if (next >= 0) {
                blow = attack;
                strike = next;
                left = Double.MAX_VALUE;
            }
        }
        if (attack != null && attack == blow) {
            // While the picture is held the clip hardly moves: what is on its way must not turn back.
            left = Math.min(left, Math.min(calm, untilTheStrike(playing, blendsIn, at)));
            if (!blendsIn && playing.getElapsedTime() == playing.getPrevElapsedTime() && left > 0.0) {
                // He waits for the floor: they hang on with him, and what has set out comes back.
                runsIn = Mth.clamp(runsIn - (seconds - drawnAt), Math.min(left, use.runs), use.runs);
            }
            return limbs();
        }
        boolean goesOn = switch (use) {
            // Called in the middle of a special, they come for what is about to grow stronger.
            case FOCUS -> energy == EnergyShown.NEXT_BLOW || attack instanceof SpecialAnimation;
            // A guard, a slide or a run-up comes first, or he called the Focus after its first blow: the blow is still to come.
            case SPECIAL -> energy == EnergyShown.SPECIAL;
            case SKILL -> false;
        };
        if (!goesOn && seconds > WAITS) {
            lostAt = seconds;
            return limbs();
        }
        blow = null;
        left = use == Use.FOCUS ? calm : use.runs;
        return limbs();
    }

    /** The first strike of this clip that is still to come, or -1. */
    private static int nextStrike(AttackAnimation attack, boolean blendsIn, double at) {
        for (int i = 0; i < attack.phases.length; i++) {
            if (blendsIn || at < attack.phases[i].preDelay) {
                return i;
            }
        }
        return -1;
    }

    /** In real seconds, with the attack speed and everything else in them. */
    private double untilTheStrike(AnimationPlayer playing, boolean blendsIn, double at) {
        float opens = blow.phases[strike].preDelay;
        if (blow instanceof PhasedClip clip) {
            return blendsIn ? clip.clock(patch).secondsUntil(opens) - at : at >= opens ? 0.0 : clip.clock(patch).secondsBetween((float) at, opens);
        }
        double speed = Math.max(0.1, (playing.getElapsedTime() - playing.getPrevElapsedTime()) * 20.0);
        return blendsIn ? playing.getAnimation().get().getTotalTime() - at + opens : (opens - at) / speed;
    }

    private List<Limb> limbs() {
        return blow == null ? List.of(Limb.RIGHT_ARM, Limb.LEFT_ARM) : strikes();
    }

    private List<Limb> strikes() {
        List<Limb> limbs = LimbPlace.thatStrike(blow.phases[strike].colliders).stream().map(Limb::of).distinct().toList();
        return limbs.isEmpty() ? List.of(Limb.RIGHT_ARM) : limbs;
    }

    private void onTheFloor(Brush brush, float seconds) {
        Vec3 floor = from.add(0.0, 0.02, 0.0);
        if (use.ring == 0.0) {
            if (seconds < CRACKS_LAST) {
                brush.onTheFloor(EffectSheet.cracks(seconds < 0.3), floor, EffectSheet.CRACKS_BLOCKS * CRACKS_WIDE * Math.min(1.0, (CRACKS_LAST - seconds) / 0.25));
            }
        } else {
            brush.ring(use == Use.FOCUS, floor.add(0.0, 0.08, 0.0), UP, seconds / RING_LASTS, use.ring, 0.35, 0.12);
        }
    }

    /** How far they have gone round him by then, in radians. */
    private static double turned(double since) {
        return TURNS_AT_MOST * (1.0 - Math.exp(-TURNS * Math.max(0.0, since) / TURNS_AT_MOST));
    }

    /** A piece of the ground: it hangs, and drops when the energy is gone. */
    private void piece(Brush brush, Block block, double since, double over, boolean glows) {
        double rises = Math.min(1.0, since / RISES);
        double height = 0.05 + block.high() * (1.0 - Math.pow(1.0 - rises, 2.6)) + 0.08 * Mth.clamp(since - RISES, 0.0, RISES_ON);
        double size = block.size() * Math.min(1.0, since / 0.04);
        double angle = block.angle() + 0.4 * turned(since - Math.max(0.0, over));
        Quaternionf tumbles = new Quaternionf().rotationXYZ((float) (since * block.turns() * 2.2), (float) angle, (float) (block.turns() * 3.0));
        if (over > 0.0) {
            height -= 5.0 * over * over;
            if (height <= size * 0.42) {
                height = size * 0.42;
                tumbles = new Quaternionf().rotationY((float) angle);
                size *= Mth.clamp((LIES - over) / 0.25, 0.0, 1.0);
            }
        }
        Vec3 place = from.add(right.scale(Math.cos(angle) * block.radius())).add(ahead.scale(Math.sin(angle) * block.radius())).add(0.0, height, 0.0);
        if (size < 0.01 || brush.distanceTo(place) < CLEAR_VIEW) {
            return;
        }
        brush.block(place, size, size, tumbles, brightness -> WeightlessAura.shaded(ground, brightness), light);
        if (over <= 0.0 && glows) {
            // What lifts it glows under it.
            brush.block(place.add(0.0, -0.6 * size, 0.0), size * 0.5, size * 0.25, tumbles, use.colors[0]::at, LightTexture.FULL_BRIGHT);
        }
    }

    /** @param share of its size, when he let go of it */
    private void energy(Brush brush, Block block, int which, double since, Vec3 goesWith, Vec3 end, double share) {
        double runs = (1.0 - left / runsIn) * (1.0 + 0.08 * (which % 4));
        if (runs >= 1.0) {
            return;
        }
        double rises = Math.min(1.0, since / RISES);
        double angle = block.angle() + turned(since);
        Vec3 place = from.add(goesWith).add(right.scale(Math.cos(angle) * block.radius())).add(ahead.scale(Math.sin(angle) * block.radius()))
            .add(0.0, 0.05 + block.high() * (1.0 - Math.pow(1.0 - rises, 2.6)) + 0.08 * Mth.clamp(since - RISES, 0.0, RISES_ON), 0.0);
        double size = block.size() * Math.min(1.0, since / 0.04) * share;
        double stretched = 1.0;
        if (runs > 0.0) {
            double way = runs * runs;
            place = place.lerp(end, way);
            if (Math.sin(angle) < 0.2) {
                // From behind him it goes round his body and not through it.
                place = place.add(right.scale(Math.signum(Math.cos(angle)) * 0.50 * Math.sin(Math.PI * way) * (1.0 - 0.6 * Math.abs(Math.cos(angle)))));
            }
            size *= 1.0 - 0.45 * way;
            stretched = 1.0 + 5.2 * way * (1.0 - way);
        }
        if (size < 0.01 || brush.distanceTo(place) < CLEAR_VIEW) {
            return;
        }
        brush.block(place, size, size * stretched, new Quaternionf().rotationXYZ((float) (since * block.turns() * 2.2), (float) (block.turns() * 3.0), (float) angle),
            block.colors()::at, LightTexture.FULL_BRIGHT);
    }

    /** What comes out of the limb: of the Focus as it is there, of a special as it hits. A skill shows that for itself. */
    private void released(Brush brush, List<Vec3> ends, float seconds) {
        if (use == Use.FOCUS && arrivedAt != Float.MAX_VALUE) {
            ends.forEach(end -> brush.ring(true, end, strikesTo, (seconds - arrivedAt) / 0.16, 0.08, 0.38, 0.12));
            arrivals.forEach(arrival -> arrival.draw(brush, seconds - arrivedAt));
        } else if (hitAt != Float.MAX_VALUE) {
            double since = seconds - hitAt;
            double way = 1.0 - Math.pow(1.0 - Math.min(1.0, since / RING_LASTS), 2.4);
            brush.ring(false, struck.add(strikesTo.scale(0.5 * way)), strikesTo, since / RING_LASTS, 0.25, 1.0, 0.30);
            arrivals.forEach(arrival -> arrival.draw(brush, since));
        }
    }
}
