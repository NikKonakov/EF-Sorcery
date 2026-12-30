package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import com.sorcery.epicfightsorcery.energy.skills.SurfaceStride;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * A player in the air who can still push himself off it has a lit shoe for each push that is left: both at first, and after the push with the right leg only the
 * left one. Everybody sees it, so an enemy knows whether he can still change his way. Both are lit too while they carry him over water.
 */
final class LitSoles implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final int PICTURES_A_SECOND = 20;
    private static final double COMES = 0.08;
    /** It goes out quickly: the push has used it. */
    private static final double GOES = 0.05;
    /** So much of the leg from the sole is lit, in blocks. */
    private static final double SHOE = 0.15;
    private static final double OVER = 0.006;
    private static final double TONGUE = 0.30;
    private static final double FLAME = 0.40;
    /** The parts of {@link BodyShape#PARTS}, in the order in which the legs push. */
    private static final int[] LEGS = {9, 10};

    private static final Map<Integer, LitSoles> SEEN = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private final double[] lit = new double[LEGS.length];
    private final FireLeans leans = new FireLeans();
    private float last;

    private LitSoles(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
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
        if (!EffectSwitches.AIR_PUSHES.isOn() && !EffectSwitches.SURFACE_STRIDE.isOn()) {
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            LitSoles seen = SEEN.get(player.getId());
            if (seen != null && seen.player == player || litShoes(player) <= 0 || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)) {
                continue;
            }
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null && BodyShape.isKnown(patch)) {
                LitSoles soles = new LitSoles(player, patch);
                if (DrawnEffects.start(soles, 0.0F)) {
                    SEEN.put(player.getId(), soles);
                }
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    /** From his first push that is left until he is on the ground again. */
    static boolean areSeen(Entity player) {
        LitSoles seen = SEEN.get(player.getId());
        return seen != null && seen.player == player;
    }

    private static int litShoes(AbstractClientPlayer player) {
        if (EffectSwitches.SURFACE_STRIDE.isOn() && SurfaceStride.isCarried(player)) {
            return LEGS.length;
        }
        return EffectSwitches.AIR_PUSHES.isOn() ? CursedJump.pushesLeft(player) : 0;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        int left = DrawnEffects.isThere(player) ? litShoes(player) : 0;
        boolean isLit = false;
        for (int i = 0; i < LEGS.length; i++) {
            // The right leg pushes first: its shoe says that both are left.
            lit[i] = Mth.clamp(lit[i] + (left >= LEGS.length - i ? passed / COMES : -passed / GOES), 0.0, 1.0);
            isLit |= lit[i] > 0.0;
        }
        boolean isInTheAir = DrawnEffects.isThere(player) && EffectSwitches.AIR_PUSHES.isOn() && !player.onGround() && !player.isInWater() && !player.isPassenger() && !player.getAbilities().flying;
        // Until he lands his legs stay dark after the last push too: else that would look like one more.
        if (left <= 0 && !isLit && !isInTheAir) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        if (isLit && !LimbPlace.isHisOwnView(player) && !BurningBody.isHidden(player, patch) && !BurningBody.keepsVioletBack(player) && !BlackFlashView.hidesEnergy(player, partialTick)) {
            BodyShape body = BodyShape.of(patch, partialTick);
            boolean sparkles = Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL;
            Pose pose = patch.getAnimator().getPose(partialTick);
            Vec3 top = leans.top(body.feet(), passed);
            for (int i = 0; i < LEGS.length; i++) {
                if (lit[i] > 0.0) {
                    shoe(brush, body, pose, i, lit[i], partialTick, seconds);
                    if (sparkles) {
                        fire(brush, body, i, lit[i], top, seconds);
                        HeelSparks.draw(brush, body, player, LEGS[i], 0.0, lit[i], seconds);
                    }
                }
            }
        }
        return true;
    }

    private void shoe(Brush brush, BodyShape body, Pose pose, int which, double strength, float partialTick, float seconds) {
        int leg = LEGS[which];
        BodyShape.Part part = BodyShape.PARTS.get(leg);
        double over = BodyShape.outside(player, part) + OVER;
        double high = SHOE * strength;
        // Violet all over, and the coat with its bright spots runs on it: from afar the holes of the coat alone would leave a dark shoe.
        brush.block(body.place(leg, part.end() + over / 2.0 - high / 2.0),
            new Vector3f((float) (part.across() + over), (float) ((high + over) / 2.0), (float) (part.depth() + over)).mul(2.0F * body.scale(leg)), body.turned(leg), EffectColors.CURSED_ENERGY, -1);
        int picture = (int) (seconds * PICTURES_A_SECOND);
        LimbCoat.draw(brush, patch, pose, part.joint(), part.end(), true, picture, high / part.end(), over + OVER, partialTick);
    }

    private void fire(Brush brush, BodyShape body, int which, double strength, Vec3 top, float seconds) {
        double along = BodyShape.PARTS.get(LEGS[which]).end() - SHOE / 2.0;
        int picture = (int) (seconds * PICTURES_A_SECOND) / 2;
        brush.flame(EffectSheet.lick(true, picture % (EffectSheet.LICK_PICTURES - 1)), brush.nearer(body.place(LEGS[which], along), 0.16), TONGUE * strength, TONGUE * strength, top);
        // On the outer side of each foot.
        brush.flame(EffectSheet.flame(true, picture + which * 3), brush.nearer(body.place(LEGS[which], which == 0 ? 0.13 : -0.13, along), -0.08), FLAME * strength, FLAME * strength, top);
    }
}
