package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.VanishView;
import com.sorcery.epicfightsorcery.data.EnergyShown;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.BlowPause;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * The whole body of a player burns a little while a move of his spends cursed energy: small violet tongues at its edge and a line
 * round it. From the start of a special with Focus or of a skill until its last blow is over; never while energy is merely there,
 * or he would burn all the time and it would say nothing.
 * <p>
 * It stays fainter than the fire of the limb that strikes ({@link BurningLimbs}), and most of it stands behind him, so that he, the
 * blow and the enemy stay in sight. From his own eyes nothing of it is drawn.
 */
final class BurningBody implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final double CATCHES = 0.08;
    private static final double GOES_OUT = 0.30;
    /** It burns on for so many seconds after the last blow could first meet somebody. */
    private static final float BURNS_AFTER = 0.12F;
    /** The word that a skill begins may come so many seconds before its clip. */
    private static final float WAITS = 0.30F;
    /** Seconds for a skill that happens at once and has no blow of its own. */
    private static final float AT_ONCE = 0.45F;
    private static final double PICTURES_A_SECOND = 20.0;
    /** A tongue leans away from where its part of the body goes, as fast as it went in this many seconds. */
    private static final double SPEED_OVER = 0.09;
    private static final double LEANS = 0.18;
    private static final double LEANS_AT_MOST = 0.9;
    /** Blocks from the middle of a part to the edge of the body, as it is seen. */
    private static final double TO_THE_EDGE = 0.19;
    /** A part so near to the middle of the picture of him has no side of its own. */
    private static final double IN_THE_MIDDLE = 0.10;
    private static final double RIM = 0.022;
    /** Where in {@link BodyShape#PARTS} the hips are, from which left and right are told. */
    private static final int MIDDLE = 2;

    /**
     * One tongue.
     *
     * @param part of {@link BodyShape#PARTS}
     * @param side of the picture, for a part in the middle of the body: 1 right, -1 left; 0 = it stands on him and not at his edge
     */
    private record Tongue(int part, double along, int side, double size) {}

    private static final double AT_THE_EDGE = 0.62;
    private static final double ON_HIM = 0.32;
    private static final List<Tongue> TONGUES = List.of(
        new Tongue(0, 0.40, 0, 0.62 * AT_THE_EDGE), new Tongue(0, 0.26, 1, 0.80 * AT_THE_EDGE), new Tongue(0, 0.26, -1, 0.80 * AT_THE_EDGE),
        new Tongue(3, -0.02, 1, 1.10 * AT_THE_EDGE), new Tongue(4, -0.02, -1, 1.10 * AT_THE_EDGE),
        new Tongue(1, 0.15, 1, AT_THE_EDGE), new Tongue(1, 0.15, -1, AT_THE_EDGE),
        new Tongue(2, 0.08, 1, AT_THE_EDGE), new Tongue(2, 0.08, -1, AT_THE_EDGE),
        new Tongue(3, 0.12, 1, 0.90 * AT_THE_EDGE), new Tongue(4, 0.12, -1, 0.90 * AT_THE_EDGE),
        new Tongue(7, 0.12, 1, 0.95 * AT_THE_EDGE), new Tongue(8, 0.12, -1, 0.95 * AT_THE_EDGE),
        new Tongue(9, 0.12, 1, 0.85 * AT_THE_EDGE), new Tongue(10, 0.12, -1, 0.85 * AT_THE_EDGE),
        new Tongue(1, 0.28, 0, ON_HIM), new Tongue(2, 0.10, 0, ON_HIM), new Tongue(7, 0.05, 0, ON_HIM), new Tongue(8, 0.18, 0, ON_HIM));

    /** Whoever burns now, by network id. */
    private static final Map<Integer, BurningBody> BURNING = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    /** Where each tongue stood a moment ago. */
    private final Vec3[] before = new Vec3[TONGUES.size()];
    private double strength;
    private float last;
    /** A skill was used, and is not yet taken up by a picture. */
    private boolean skill;
    private boolean hasBlow;
    /** When the skill began; below 0 = none. */
    private float skillFrom = -1.0F;
    /** In this special a blow of his has begun: what follows it without one is only its end. */
    private boolean struck;
    private boolean flash;

    private BurningBody(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            BURNING.clear();
            return;
        }
        for (AbstractClientPlayer player : minecraft.level.players()) {
            if (SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL) {
                of(player);
            }
        }
    }

    /** He has used a skill of cursed energy. @param hasBlow it comes with a blow of his own, and he burns until that is over */
    static void uses(@Nullable Entity somebody, boolean hasBlow) {
        BurningBody body = somebody instanceof AbstractClientPlayer player ? of(player) : null;
        if (body != null) {
            body.skill = true;
            body.hasBlow = hasBlow;
        }
    }

    /** The fire of this player, a new one if he has none; null when he is not to burn. */
    @Nullable
    private static BurningBody of(AbstractClientPlayer player) {
        BurningBody burns = BURNING.get(player.getId());
        if (burns != null && burns.player == player) {
            return burns;
        }
        AbstractClientPlayer viewer = Minecraft.getInstance().player;
        if (!EffectSwitches.BODY_FIRE.isOn() || viewer == null || player.distanceToSqr(viewer) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)) {
            return null;
        }
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        BurningBody body = patch == null || !BodyShape.isKnown(patch) ? null : new BurningBody(player, patch);
        if (body == null || !DrawnEffects.start(body, 0.0F)) {
            return null;
        }
        BURNING.put(player.getId(), body);
        return body;
    }

    /** The world is left. */
    static void forgetAll() {
        BURNING.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        // A Black Flash has no violet in it, and none comes back after it.
        boolean special = SorceryPlayers.view(player).energy() == EnergyShown.SPECIAL;
        flash = BlackFlashView.isHeldBy(player, partialTick) || flash && special;
        boolean there = DrawnEffects.isThere(player) && EffectSwitches.BODY_FIRE.isOn();
        skill &= !flash;
        boolean burns = there && !flash && (usesASkill(seconds) | (special && isStillToStrike()));
        struck &= special;
        strength = flash ? 0.0 : Mth.clamp(strength + (burns ? passed / CATCHES : -passed / GOES_OUT), 0.0, 1.0);
        if (!there || !burns && !special && strength <= 0.0) {
            BURNING.remove(player.getId(), this);
            return false;
        }
        // Whoever has vanished is not given away by his fire.
        if (strength > 0.0 && !VanishView.isUnseen(patch) && !BlackFlashView.hidesEnergy(player, partialTick) && !LimbPlace.isHisOwnView(player)) {
            BodyShape body = BodyShape.of(patch, partialTick);
            body.rim(brush, player, RIM * strength, EffectColors.CURSED_ENERGY.at(3));
            if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
                tongues(brush, body, seconds, passed);
            }
        } else {
            Arrays.fill(before, null);
        }
        return true;
    }

    /** From the start of a special with Focus, with its run-up or its stance, to the end of its last blow. */
    private boolean isStillToStrike() {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof AttackAnimation attack)) {
            return !struck;
        }
        struck = true;
        return isBefore(playing, attack);
    }

    /** Is the last blow of this clip not over yet? */
    private static boolean isBefore(AnimationPlayer playing, AttackAnimation attack) {
        // In the struck pose the clip hardly goes on: that is no part of the blow any more.
        float stands = BlowPause.of(attack).map(BlowPause::standsAt).orElse(Float.MAX_VALUE);
        return playing.getAnimation().get().isLinkAnimation() || playing.getElapsedTime() < Math.min(stands, attack.phases[attack.phases.length - 1].contact + BURNS_AFTER);
    }

    private boolean usesASkill(float seconds) {
        if (skill) {
            skill = false;
            skillFrom = seconds;
        }
        if (skillFrom < 0.0F) {
            return false;
        }
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        boolean goesOn = !hasBlow ? seconds - skillFrom < AT_ONCE
            : seconds - skillFrom < WAITS || playing.getRealAnimation().get() instanceof AttackAnimation attack && isBefore(playing, attack);
        if (!goesOn) {
            skillFrom = -1.0F;
        }
        return goesOn;
    }

    private void tongues(Brush brush, BodyShape body, float seconds, double passed) {
        int picture = (int) (seconds * PICTURES_A_SECOND);
        Vec3 right = brush.right();
        Vec3 middle = body.place(MIDDLE, 0.10);
        for (int i = 0; i < TONGUES.size(); i++) {
            Tongue tongue = TONGUES.get(i);
            Vec3 place = body.place(tongue.part(), tongue.along());
            Vec3 was = before[i] == null ? place : before[i];
            Vec3 speed = place.subtract(was).scale(1.0 / SPEED_OVER);
            before[i] = was.lerp(place, 1.0 - Math.exp(-passed / SPEED_OVER));
            boolean onHim = tongue.side() == 0 && tongue.part() != 0;
            if (onHim && (picture / 3 + i) % 3 == 0) {
                continue; // Those on him come and go: a fire that is always there would hide his back.
            }
            double height = tongue.size() * strength * (0.75 + 0.4 * Math.sin(seconds * 11.0 + i * 2.1));
            if (height < 0.05) {
                continue;
            }
            double aside = place.subtract(middle).dot(right);
            double side = tongue.side() == 0 ? 0.0 : Math.abs(aside) > IN_THE_MIDDLE ? Math.signum(aside) : tongue.side();
            Vec3 lean = new Vec3(leans(speed.x), leans(speed.y), leans(speed.z));
            Vec3 foot = brush.nearer(place.add(right.scale(side * TO_THE_EDGE)).add(0.0, 0.04, 0.0), onHim ? 0.24 : -0.08);
            brush.flame(i % 2 == 0 ? EffectSheet.lick(true, (picture / 2 + i * 2) % (EffectSheet.LICK_PICTURES - 1)) : EffectSheet.flame(true, picture / 2 + i * 2),
                foot, height, height, new Vec3(0.0, 1.0, 0.0).subtract(lean));
        }
    }

    private static double leans(double speed) {
        return Mth.clamp(speed * LEANS, -LEANS_AT_MOST, LEANS_AT_MOST);
    }
}
