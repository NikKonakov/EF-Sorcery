package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.skills.CursedJump;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.model.armature.EndermanArmature;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Which cursed jump comes. One that goes at an enemy on a higher place has a right fist that burns violet, for everybody; a plain one has none. The player himself
 * also sees whom he will meet, by a line round that enemy, and small blocks on the way there.
 */
final class AimedJumpLook implements DrawnEffect {

    private static final double FARTHEST = 48.0;
    private static final int PICTURES_A_SECOND = 20;
    private static final double FIST_COMES = 0.10;
    private static final double FIST_GOES = 0.15;
    private static final double OVER = 0.004;
    /** Of the coat at once: the fist is lit from the first picture, and the forearm follows. */
    private static final double COAT_AT_ONCE = 0.3;

    /** @param aside of the picture, in blocks */
    private record Tongue(double aside, double size, boolean isLarge) {}

    private static final List<Tongue> TONGUES = List.of(new Tongue(0.0, 0.42, true), new Tongue(-0.09, 0.30, false), new Tongue(0.09, 0.28, false));

    private static final double LINE_COMES = 0.08;
    private static final double LINE = 0.045;
    private static final double WHITE_LINE = 0.020;
    /** It jumps in from so much further out. */
    private static final double FROM_OUTSIDE = 0.05;
    private static final double CORNER = 0.12;

    private static final int BLOCKS = 10;
    private static final double BLOCK = 0.11;
    private static final double LIT_BLOCK = 0.15;
    private static final double RUNS = 1.6;
    /** So far over the higher place the way goes, before it comes down onto it. */
    private static final double OVER_THE_PLACE = 0.6;
    /** He comes down so far in front of the enemy's body: his fist reaches it from there. */
    private static final double STANDS_OFF = 0.8;
    private static final double WAIST = 0.35;
    private static final double STEP = 0.02;

    private static final Map<Integer, AimedJumpLook> SEEN = new HashMap<>();

    private final AbstractClientPlayer player;
    private final LivingEntityPatch<?> patch;
    private double fist;
    @Nullable private LivingEntity enemy;
    /** Null when he has another body than a person. */
    @Nullable private LivingEntityPatch<?> enemyBody;
    private float enemyFrom;
    /** Where he jumps off. */
    private Vec3 from;
    /** Where he comes down. In the flight it stays where it was as he let go: whoever walks on is missed. */
    private Vec3 to;
    /** So much of the way he has behind him, 0 to 1. */
    private double flown;
    private float last;

    private AimedJumpLook(AbstractClientPlayer player, LivingEntityPatch<?> patch) {
        this.player = player;
        this.patch = patch;
        this.from = player.position();
        this.to = from;
    }

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null || minecraft.player == null) {
            SEEN.clear();
            return;
        }
        if (!EffectSwitches.JUMP_AIM.isOn()) {
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            AimedJumpLook seen = SEEN.get(player.getId());
            if (seen != null && seen.player == player || CursedJump.aimsAt(player) == null || player.distanceToSqr(minecraft.player) > FARTHEST * FARTHEST || !DrawnEffects.isThere(player)) {
                continue;
            }
            LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
            if (patch != null) {
                AimedJumpLook look = new AimedJumpLook(player, patch);
                if (DrawnEffects.start(look, 0.0F)) {
                    SEEN.put(player.getId(), look);
                }
            }
        }
    }

    /** The world is left. */
    static void forgetAll() {
        SEEN.clear();
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double passed = Math.max(0.0, seconds - last);
        last = seconds;
        boolean there = DrawnEffects.isThere(player);
        LivingEntity aimedAt = there && EffectSwitches.JUMP_AIM.isOn() ? CursedJump.aimsAt(player) : null;
        fist = Mth.clamp(fist + (aimedAt != null ? passed / FIST_COMES : -passed / FIST_GOES), 0.0, 1.0);
        if (!there || aimedAt == null && fist <= 0.0) {
            SEEN.remove(player.getId(), this);
            return false;
        }
        if (aimedAt != enemy) {
            enemy = aimedAt;
            enemyFrom = seconds;
            LivingEntityPatch<?> his = aimedAt == null ? null : EpicFightCapabilities.getEntityPatch(aimedAt, LivingEntityPatch.class);
            enemyBody = his != null && BodyShape.isKnown(his) && !(his.getArmature() instanceof EndermanArmature) ? his : null;
        }
        if (BurningBody.keepsVioletBack(player) || BlackFlashView.hidesEnergy(player, partialTick)) {
            return true;
        }
        if (fist > 0.0 && !LimbPlace.isHisOwnView(player) && !BurningBody.isHidden(player, patch)) {
            fist(brush, seconds, partialTick);
        }
        if (enemy != null && player == Minecraft.getInstance().player && DrawnEffects.isThere(enemy) && !enemy.isInvisibleTo(player)) {
            double comes = Math.min(1.0, (seconds - enemyFrom) / LINE_COMES);
            line(brush, comes, partialTick);
            way(brush, comes, seconds, partialTick);
        }
        return true;
    }

    private void fist(Brush brush, float seconds, float partialTick) {
        Pose pose = patch.getAnimator().getPose(partialTick);
        Limb arm = Limb.RIGHT_ARM;
        int picture = (int) (seconds * PICTURES_A_SECOND);
        // Where the Focus waits its blue fire is on that arm already: then only the flames say it.
        if (!EffectSwitches.FIRE.isOn() || SorceryPlayers.view(player).energy() == EnergyShown.NONE) {
            double over = BodyShape.outside(player, BodyShape.PARTS.get(5)) + OVER;
            LimbCoat.draw(brush, patch, pose, arm.lower(), arm.length(), true, picture, fist * (COAT_AT_ONCE + (1.0 - COAT_AT_ONCE) * fist), over, partialTick);
        }
        if (Minecraft.getInstance().options.particles().get() != ParticleStatus.MINIMAL) {
            Vec3 knuckles = arm.at(patch, pose, 1.0, partialTick);
            for (int i = 0; i < TONGUES.size(); i++) {
                Tongue tongue = TONGUES.get(i);
                Vec3 foot = brush.nearer(knuckles.add(brush.right().scale(tongue.aside())), i < 2 ? 0.12 : -0.10);
                int now = picture / 2 + i * 2;
                brush.flame(tongue.isLarge() ? EffectSheet.flame(true, now) : EffectSheet.lick(true, now % (EffectSheet.LICK_PICTURES - 1)), foot, tongue.size() * fist, tongue.size() * fist, new Vec3(0.0, 1.0, 0.0));
            }
        }
    }

    /** Round an enemy with another body than a person's the line has no shape to follow: then a block stands at each corner of the space he takes. */
    private void line(Brush brush, double comes, float partialTick) {
        double out = FROM_OUTSIDE * (1.0 - comes);
        if (enemyBody != null) {
            BodyShape body = BodyShape.of(enemyBody, partialTick);
            body.rim(brush, enemy, LINE + out, EffectColors.CURSED_ENERGY.at(2));
            body.rim(brush, enemy, WHITE_LINE + out / 2.0, EffectColors.CURSED_ENERGY.at(4));
            return;
        }
        AABB space = enemy.getBoundingBox().move(enemy.getPosition(partialTick).subtract(enemy.position())).inflate(CORNER / 2.0 + out);
        for (int i = 0; i < 8; i++) {
            Vec3 corner = new Vec3(i % 2 == 0 ? space.minX : space.maxX, i / 2 % 2 == 0 ? space.minY : space.maxY, i < 4 ? space.minZ : space.maxZ);
            brush.block(corner, CORNER * comes, new Quaternionf(), EffectColors.CURSED_ENERGY);
        }
    }

    /** From him over the edge to the place beside the enemy. What he has flown past is gone. */
    private void way(Brush brush, double comes, float seconds, float partialTick) {
        Vec3 now = player.getPosition(partialTick);
        if (CursedJump.isCharging(patch) || to == from) {
            from = now;
            Vec3 his = enemy.getPosition(partialTick);
            Vec3 level = his.subtract(now).multiply(1.0, 0.0, 1.0);
            to = his.subtract(level.normalize().scale(Math.min(level.length(), enemy.getBbWidth() / 2.0 + STANDS_OFF)));
            flown = 0.0;
        }
        Vec3 way = to.subtract(from);
        double rises = Math.max(0.0, way.y);
        // A throw that is highest so far over that place.
        double bends = rises + 2.0 * OVER_THE_PLACE + Math.sqrt(4.0 * OVER_THE_PLACE * (rises + OVER_THE_PLACE));
        // Where he is on that way is the place of it that is nearest to him: his own jump may bend a little otherwise.
        while (flown < 1.0 && on(way, bends, flown + STEP).distanceToSqr(now) < on(way, bends, flown).distanceToSqr(now)) {
            flown += STEP;
        }
        for (int i = 1; i <= BLOCKS; i++) {
            double share = i / (BLOCKS + 1.0);
            if (share > comes || share < flown + 0.08) {
                continue;
            }
            boolean isLit = Mth.positiveModulo(seconds * RUNS - share, 1.0) < 0.2;
            brush.block(on(way, bends, share).add(0.0, WAIST * (1.0 - share) + 0.12, 0.0), isLit ? LIT_BLOCK : BLOCK, new Quaternionf().rotationY(0.3F * i), EffectColors.CURSED_ENERGY);
        }
    }
    /** A place on the way of his feet. @param share of it, 0 to 1 */
    private Vec3 on(Vec3 way, double bends, double share) {
        return from.add(way.x * share, way.y * share + bends * share * (1.0 - share), way.z * share);
    }
}
