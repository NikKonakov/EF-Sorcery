package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.energy.CursedJump;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The legs of a player who charges a cursed jump say how far the charge is ({@link LegCharge}): sparks at the heels, then the violet climbs up with a white
 * line at its upper edge, and both legs burn at a full charge, which flashes white once. Everybody sees it, so an enemy knows how high he will jump. The bar at
 * the crosshair stays: from his own eyes his legs are out of sight.
 * <p>
 * Nothing else of the skill is seen at the start of the charge, or nobody would look at the heels ({@link #takesTheStartOf}).
 */
final class ChargedLegs implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final int PICTURES_A_SECOND = 20;
    /** A little over the coat of {@link QuickLegsLook}, which begins with the jump while this one still burns. */
    private static final double OVER_THE_OTHER = 0.004;
    private static final double EDGE = 0.02;
    private static final double FLASH_COVERS = 0.55;
    /** The white lies over the violet and not under it. */
    private static final double FLASH_OVER = 0.024;

    private static final int SPARKS_A_HEEL = 5;
    private static final double SPARK = 0.055;
    private static final double SPARKS_A_SECOND = 2.2;
    /** How far behind the middle of the sole the heel is. */
    private static final double HEEL = 0.10;

    /** The parts of {@link BodyShape#PARTS} that are his legs: first the lower ones. */
    private static final List<Integer> LOWER = List.of(9, 10);
    private static final List<Integer> UPPER = List.of(7, 8);

    /**
     * A tongue on each leg.
     *
     * @param along  the joint of its part, in blocks
     * @param side   of the picture: 1 the right, -1 the left
     * @param share  of the way from the sole to the hip: there it stands
     * @param before the leg and not behind it
     */
    private record Tongue(boolean lower, double along, int side, double share, boolean before) {}

    private static final List<Tongue> TONGUES = List.of(
        new Tongue(true, 0.30, 1, 0.02, false), new Tongue(true, 0.26, -1, 0.10, false), new Tongue(true, 0.12, 1, 0.28, false), new Tongue(true, 0.06, -1, 0.40, true),
        new Tongue(false, 0.28, 1, 0.54, false), new Tongue(false, 0.16, -1, 0.66, false), new Tongue(false, 0.06, 1, 0.80, false));
    private static final double TONGUE = 0.30;
    private static final double GROWS_BY = 0.28;

    /** Whose legs are drawn now, by network id. */
    private static final Map<Integer, ChargedLegs> SEEN = new HashMap<>();

    private final AbstractClientPlayer player;
    private final PlayerPatch<?> patch;
    private final LegCharge charge = new LegCharge();
    private float last;
    /** Has the push come after this charge? A blow that breaks it off can lift him too, and that is no jump. */
    private boolean jumped;
    private final FireLeans leans = new FireLeans();

    private ChargedLegs(AbstractClientPlayer player, PlayerPatch<?> patch) {
        this.player = player;
        this.patch = patch;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        if (!EffectSwitches.JUMP_LEGS.isOn()) {
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            ChargedLegs seen = SEEN.get(player.getId());
            PlayerPatch<?> patch = seen != null && seen.player == player || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)
                ? null : EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
            if (patch != null && CursedJump.isCharging(patch) && BodyShape.isKnown(patch)) {
                ChargedLegs legs = new ChargedLegs(player, patch);
                if (DrawnEffects.start(legs, 0.0F)) {
                    SEEN.put(player.getId(), legs);
                }
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    /** His legs show a charge, or burn on from one. */
    static boolean areSeen(AbstractClientPlayer player) {
        ChargedLegs legs = SEEN.get(player.getId());
        return legs != null && legs.player == player;
    }

    /** A skill of this player begins, and it is the charge of a jump: then his legs show it, and nothing else is to be drawn for it. */
    static boolean takesTheStartOf(@Nullable Entity somebody) {
        PlayerPatch<?> patch = EffectSwitches.JUMP_LEGS.isOn() && somebody instanceof AbstractClientPlayer ? EpicFightCapabilities.getEntityPatch(somebody, PlayerPatch.class) : null;
        return patch != null && CursedJump.isCharging(patch);
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        boolean charges = EffectSwitches.JUMP_LEGS.isOn() && CursedJump.isCharging(patch);
        // Once seen is enough: a blow in the air has a clip of its own.
        jumped = !charges && (jumped || CursedJump.isInTheAir(patch));
        charge.goesOn(charges, charges ? CursedJump.chargeShown(patch, partialTick) : 0.0, jumped, seconds, passed);
        if (!DrawnEffects.isThere(player) || !charges && charge.level() <= 0.0) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        if (!LimbPlace.isHisOwnView(player) && !BurningBody.isHidden(player, patch) && !BurningBody.keepsVioletBack(player) && !BlackFlashView.hidesEnergy(player, partialTick)) {
            BodyShape body = BodyShape.of(patch, partialTick);
            coats(brush, seconds, charges, partialTick);
            if (charges && charge.flashes(seconds)) {
                body.cover(brush, player, BodyShape.Part::isOfALeg, FLASH_OVER, EffectColors.WHITE, 2, FLASH_COVERS);
            }
            if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
                tongues(brush, body, seconds, passed);
            }
            if (charges) {
                LOWER.forEach(leg -> sparks(brush, body, leg, seconds));
            }
        }
        return true;
    }

    private void coats(Brush brush, float seconds, boolean charges, float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        int picture = (int) (seconds * PICTURES_A_SECOND);
        coats(brush, pose, LOWER, charge.lower(), picture, partialTick);
        coats(brush, pose, UPPER, charge.upper(), picture, partialTick);
        double climbed = charge.climbed();
        if (charges && climbed > 0.0 && climbed < 1.0) {
            boolean below = climbed < LegCharge.KNEE;
            for (int leg : below ? LOWER : UPPER) {
                BodyShape.Part part = BodyShape.PARTS.get(leg);
                double along = part.end() * (1.0 - (below ? charge.lower() : charge.upper()));
                LimbCoat.edge(brush, patch, pose, part.joint(), along, EDGE, over(part) + OVER_THE_OTHER, partialTick);
            }
        }
    }

    private void coats(Brush brush, Pose pose, List<Integer> legs, double share, int picture, float partialTick) {
        for (int leg : legs) {
            BodyShape.Part part = BodyShape.PARTS.get(leg);
            LimbCoat.draw(brush, patch, pose, part.joint(), part.end(), true, picture, share, over(part), partialTick);
        }
    }

    /** Neither his trousers nor leggings and boots hide it. */
    private double over(BodyShape.Part part) {
        return BodyShape.outside(player, part) + OVER_THE_OTHER;
    }

    private void tongues(Brush brush, BodyShape body, float seconds, double passed) {
        Vec3 top = leans.top(body.feet(), passed);
        int picture = (int) (seconds * PICTURES_A_SECOND);
        for (int leg = 0; leg < LOWER.size(); leg++) {
            for (int i = 0; i < TONGUES.size(); i++) {
                Tongue tongue = TONGUES.get(i);
                double burns = charge.burnsAt(tongue.share());
                if (burns > 0.0) {
                    double flickers = 0.85 + 0.30 * Math.sin(seconds * 12.0 + i * 2.3 + leg);
                    double size = (TONGUE + GROWS_BY * charge.climbed()) * burns * flickers;
                    Vec3 foot = body.place((tongue.lower() ? LOWER : UPPER).get(leg), tongue.along()).add(brush.right().scale(0.11 * tongue.side()));
                    brush.flame(EffectSheet.flame(true, picture + i * 3 + leg * 5), brush.nearer(foot, tongue.before() ? 0.16 : -0.08), size, size * 1.2, top);
                }
            }
        }
    }

    /** Small blocks that jump off the heel; the fuller the charge, the higher. */
    private void sparks(Brush brush, BodyShape body, int leg, float seconds) {
        BodyShape.Part part = BodyShape.PARTS.get(leg);
        double back = Math.toRadians(player.getYRot()) - Math.PI / 2.0;
        // Boots reach further back than the skin.
        Vec3 heel = body.place(leg, part.to()).add(new Vec3(Math.cos(back), 0.0, Math.sin(back)).scale(HEEL + BodyShape.outside(player, part)));
        for (int i = 0; i < SPARKS_A_HEEL; i++) {
            double runs = seconds * SPARKS_A_SECOND + (double) i / SPARKS_A_HEEL + 0.1 * (leg % 2);
            double way = runs % 1.0;
            // Only to the back and the sides: before the heel is his foot.
            double angle = back + Math.sin(i * 2.4 + 1.3 * (int) runs) * 1.4;
            double out = 0.05 + 0.16 * way;
            double up = 0.02 + (0.26 + 0.45 * charge.level()) * way - 0.10 * way * way;
            brush.block(heel.add(out * Math.cos(angle), up, out * Math.sin(angle)), SPARK * Math.sqrt(1.0 - way),
                new Quaternionf().rotationXYZ(seconds * 6.0F + i, i, 0.0F), EffectColors.CURSED_ENERGY);
        }
    }
}
