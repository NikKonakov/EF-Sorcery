package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.data.FlashShown;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fist.StruckPicture;
import com.sorcery.epicfightsorcery.flash.FlashMove;
import com.sorcery.epicfightsorcery.special.SpecialAims;
import com.sorcery.epicfightsorcery.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.special.SpecialPaths;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;

/**
 * Just before a Black Flash sparks strike over the whole picture of the two fighters ({@link ScreenSpark}), each larger than the one
 * before. From the first one on the world is grey and dark for them ({@link BlackFlashView}). The last two stand in a short hard picture
 * of outlines, first on paper, then on black, and out of the last one the blow comes. Nobody else sees any of it.
 * <p>
 * Nobody knows yet whether the blow will land. So they come only while his gauge is full, in a move that can deliver it, and with
 * somebody within its reach. The very first Black Flash of all and one at the end of a series are decided by the blow itself: they have
 * none, and their hard pictures stand at the blow.
 */
final class BlackFlashSparks {

    /** He is looked at so many seconds before the first of them: two ticks. */
    private static final double LOOKS_AHEAD = 0.10;
    /** Seconds in which the colours come back when it has met nobody. */
    private static final double COMES_BACK = 0.35;
    private static final double FARTHEST = 48.0;
    /** So near to the enemy's side his blow can reach him, in blocks, and so much higher or lower he may be. */
    private static final double REACHES = 2.6;
    private static final double AS_HIGH = 2.5;
    private static final double TICKS_PER_SECOND = 20.0;
    /** The share of its colours that the world keeps between the sparks. */
    private static final double BETWEEN = 0.16;

    /** One for each player at most, by network id. */
    private static final Map<Integer, BlackFlashSparks> COMING = new HashMap<>();

    private final AbstractClientPlayer fighter;
    private final int clip;
    private final float struckAt;
    /** The end of the time in which the blow can meet somebody, on the clip's timeline. */
    private final float closes;
    private final String limb;
    /** The Long Rush runs the whole way within the blow itself, so its enemy is far away until then. */
    private final boolean longRush;
    private final List<ScreenSpark> plan;
    /** Whom the blow could reach first. From then on it is about him, also when he steps out of reach: the world must not blink. */
    @Nullable private LivingEntity met;
    /** One of the hard pictures was seen, so the blow needs none of its own. */
    private boolean announced;
    /** When it was clear that the blow comes no more, in seconds like {@link BlackFlashView#now}. */
    private double missedAt = Double.NaN;

    private BlackFlashSparks(AbstractClientPlayer fighter, int clip, float struckAt, float closes, String limb, boolean longRush, List<ScreenSpark> plan) {
        this.fighter = fighter;
        this.clip = clip;
        this.struckAt = struckAt;
        this.closes = closes;
        this.limb = limb;
        this.longRush = longRush;
        this.plan = plan;
    }

    /** Looks for players whose next blow may be one. */
    static void onClientTick() {
        ClientLevel level = Minecraft.getInstance().level;
        COMING.values().removeIf(sparks -> sparks.isOver(0.0F) || sparks.fighter.level() != level);
        if (level == null || !EffectSwitches.FLASH_SPARKS.isOn()) {
            return;
        }
        for (AbstractClientPlayer player : level.players()) {
            BlackFlashSparks last = COMING.get(player.getId());
            if ((last == null || !Double.isNaN(last.missedAt)) && SorceryPlayers.view(player).flashShown() == FlashShown.ALWAYS && isNear(player)) {
                BlackFlashSparks sparks = before(player);
                if (sparks != null) {
                    COMING.put(player.getId(), sparks);
                }
            }
        }
    }

    private static boolean isNear(AbstractClientPlayer player) {
        Minecraft minecraft = Minecraft.getInstance();
        return player.isAlive() && !player.isInvisible() && minecraft.player != null && player.distanceToSqr(minecraft.player) < FARTHEST * FARTHEST;
    }

    /** @return null when none of his blows is about to land */
    @Nullable
    private static BlackFlashSparks before(AbstractClientPlayer player) {
        LivingEntityPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, LivingEntityPatch.class);
        if (patch == null || !(patch.getAnimator().getPlayerFor(null).getRealAnimation().get() instanceof SpecialAnimation clip)) {
            return null;
        }
        for (int strike = 0; strike < clip.phases.length; strike++) {
            FlashMove move = FlashMove.of(clip.hitOf(clip.phases[strike])).orElse(null);
            if (move != null) {
                float struckAt = StruckPicture.of(clip, strike, patch.getArmature());
                double left = secondsLeft(patch, clip.getId(), struckAt, 1.0F);
                List<ScreenSpark> plan = ScreenSpark.plan((int) EffectSwitches.SPARKS_COUNT.value(), EffectSwitches.SPARKS_BEFORE.value());
                return left > 0.0 && left < plan.getFirst().before() + LOOKS_AHEAD ? new BlackFlashSparks(player, clip.getId(), struckAt, clip.phases[strike].contact,
                    LimbPlace.thatStrike(clip.phases[strike].colliders).getFirst(), move.isLongRush(), plan) : null;
            }
        }
        return null;
    }

    /** Seconds until this moment of the clip; less than 0 when it is over; not a number when he is in another clip. */
    private static double secondsLeft(LivingEntityPatch<?> patch, int clip, float moment, float partialTick) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getRealAnimation().get() instanceof SpecialAnimation special) || special.getId() != clip) {
            return Double.NaN;
        }
        // While he still blends into it, the clip has not begun.
        float now = playing.getAnimation().get().isLinkAnimation() ? 0.0F : Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime());
        return now <= moment ? special.clock(patch).secondsBetween(now, moment) : -special.clock(patch).secondsBetween(moment, now);
    }

    @Nullable
    private LivingEntityPatch<?> patch() {
        return EpicFightCapabilities.getEntityPatch(fighter, LivingEntityPatch.class);
    }

    /** Seconds since the blow can no longer come: its time is over, or he is in another clip. 0 before that. */
    private double past(float partialTick) {
        double now = BlackFlashView.now(partialTick);
        if (Double.isNaN(missedAt)) {
            LivingEntityPatch<?> patch = patch();
            // False for "not a number" too.
            if (patch == null || !DrawnEffects.isThere(fighter) || !(secondsLeft(patch, clip, closes, partialTick) > 0.0)) {
                missedAt = now;
            }
        }
        return Double.isNaN(missedAt) ? 0.0 : now - missedAt;
    }

    private boolean isOver(float partialTick) {
        return past(partialTick) >= COMES_BACK;
    }

    /** The spark that stands in this picture; null when none does, or when nobody is there whom the blow can reach. */
    @Nullable
    private ScreenSpark now(float partialTick) {
        LivingEntityPatch<?> patch = patch();
        if (patch == null || past(partialTick) > 0.0) {
            return null;
        }
        double left = secondsLeft(patch, clip, struckAt, partialTick);
        if (met == null && left > 0.0 && left <= plan.getFirst().before()) {
            met = enemy(patch, wayLeft(patch, left, partialTick));
        }
        return met == null ? null : plan.stream().filter(spark -> spark.standsAt(left)).findFirst().orElse(null);
    }

    /**
     * The way he still goes until the blow: as fast as now, or as far as the clip is drawn when that is further. Many a clip draws back or
     * stands first and steps in only at the end.
     */
    private Vec3 wayLeft(LivingEntityPatch<?> patch, double secondsLeft, float partialTick) {
        Vec3 asNow = fighter.position().subtract(fighter.xo, fighter.yo, fighter.zo).scale(TICKS_PER_SECOND * secondsLeft);
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (!(playing.getAnimation().get() instanceof SpecialAnimation special)) {
            return asNow;
        }
        double drawn = SpecialPaths.drawn(special, Mth.lerp(partialTick, playing.getPrevElapsedTime(), playing.getElapsedTime()), struckAt);
        return drawn > asNow.horizontalDistance() ? SpecialPaths.ahead(patch.getYRot()).scale(drawn) : asNow;
    }

    /** Whom the blow can reach when it comes: the nearest one to this way. */
    @Nullable
    private LivingEntity enemy(LivingEntityPatch<?> patch, Vec3 way) {
        if (longRush) {
            return SpecialPaths.whoIsAhead(fighter, patch.getYRot(), SpecialAims.RUSH_FINDS).map(SpecialPaths.Ahead::who).filter(this::isAnEnemy).orElse(null);
        }
        Vec3 here = fighter.position();
        double furthest = REACHES + 1.0;
        return fighter.level().getEntitiesOfClass(LivingEntity.class, fighter.getBoundingBox().expandTowards(way).inflate(furthest, AS_HIGH, furthest),
                other -> isAnEnemy(other) && besideTheWay(other, here, way) < REACHES + other.getBbWidth() / 2.0)
            .stream().min(Comparator.comparingDouble(other -> besideTheWay(other, here, way))).orElse(null);
    }

    private static double besideTheWay(LivingEntity other, Vec3 here, Vec3 way) {
        Vec3 there = other.position().subtract(here);
        double share = way.lengthSqr() < 1.0E-6 ? 0.0 : Math.clamp(there.dot(way) / way.lengthSqr(), 0.0, 1.0);
        return there.subtract(way.scale(share)).horizontalDistance();
    }

    private boolean isAnEnemy(LivingEntity other) {
        return other != fighter && other.isAlive() && !other.isSpectator() && !(other instanceof ArmorStand) && !other.isPassengerOfSameVehicle(fighter)
            && !fighter.isAlliedTo(other) && !other.isInvisible();
    }

    enum Look { PAPER, BLACK, GREY }

    /**
     * What the player at this computer sees of the world now.
     *
     * @param back how much of its colours it has: after a blow that has met nobody they come back
     */
    record Picture(AbstractClientPlayer fighter, LivingEntity enemy, Vec3 place, Look look, double back) {}

    /** Asked before the effects of the same picture are drawn. @return null when nothing is coming, or it is about two others */
    @Nullable
    static Picture picture(float partialTick) {
        for (BlackFlashSparks sparks : COMING.values()) {
            ScreenSpark spark = sparks.now(partialTick);
            if (sparks.isForTheViewer() && !sparks.isOver(partialTick)) {
                boolean isHard = spark != null && spark.isHard() && BlackFlashView.showsHardPictures();
                sparks.announced |= isHard;
                Look look = !isHard ? Look.GREY : spark.isOnPaper() ? Look.PAPER : Look.BLACK;
                return new Picture(sparks.fighter, sparks.met, sparks.place(partialTick), look, isHard ? 0.0 : Math.min(1.0, BETWEEN + sparks.past(partialTick) / COMES_BACK));
            }
        }
        return null;
    }

    private boolean isForTheViewer() {
        LivingEntity viewer = Minecraft.getInstance().player;
        return met != null && (fighter == viewer || met == viewer) && met.level() == fighter.level();
    }

    /**
     * Paints the spark of this moment over the picture of the player at this computer. White lightning over the whole screen is not for
     * somebody who has turned lightning flashes off in the game.
     */
    static void overThePicture(ScreenEdge sheet, float partialTick) {
        if (!BlackFlashView.showsHardPictures()) {
            return;
        }
        for (BlackFlashSparks sparks : COMING.values()) {
            ScreenSpark spark = sparks.now(partialTick);
            if (spark != null && sparks.isForTheViewer()) {
                sheet.spark(spark, spark.isOnPaper() && EffectSwitches.FLASH_VIEW.isOn(), sparks.fighter.getId() * 31L + sparks.clip);
                return;
            }
        }
    }

    /** Is the picture of the player at this computer dark because of a blow that comes? Nothing else strikes over it then. */
    static boolean isDark(float partialTick) {
        return COMING.values().stream().anyMatch(sparks -> sparks.isForTheViewer() && sparks.past(partialTick) == 0.0);
    }

    /** Have hard pictures announced this one's blow already? */
    static boolean announced(int fighter) {
        BlackFlashSparks sparks = COMING.get(fighter);
        return sparks != null && sparks.announced;
    }

    private Vec3 place(float partialTick) {
        LivingEntityPatch<?> patch = patch();
        if (patch == null) {
            return fighter.getEyePosition(partialTick);
        }
        Pose pose = patch.getAnimator().getPose(partialTick);
        return limb.startsWith("Hand") ? LimbPlace.seen(patch, pose, limb, new Vec3(0.0, LimbPlace.FIST, 0.0), partialTick) : LimbPlace.end(patch, pose, limb, partialTick);
    }
}
