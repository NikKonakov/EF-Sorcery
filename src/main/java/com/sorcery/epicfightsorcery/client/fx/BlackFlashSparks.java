package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.combat.fist.StruckPicture;
import com.sorcery.epicfightsorcery.combat.flash.FlashComing;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.core.data.FlashShown;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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
 * Nobody knows yet whether the blow will land. So they come only while his gauge is full, in a move that can deliver it, and once
 * the server has seen somebody within its reach, which is 0.4 seconds before the blow at the earliest. The very first Black Flash of all and one at the end of a series are decided by the blow itself: they have
 * none, and their hard pictures stand at the blow.
 */
final class BlackFlashSparks {

    /** He is looked at so many seconds before the first of them: two ticks. */
    private static final double LOOKS_AHEAD = 0.10;
    /** Seconds in which the colours come back when it has met nobody. */
    private static final double COMES_BACK = 0.35;
    private static final double FARTHEST = 48.0;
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
    private final List<ScreenSpark> plan;
    /** Whom the blow can reach. From then on it is about him, also when he steps out of reach: the world must not blink. */
    @Nullable private LivingEntity met;
    /** One of the hard pictures was seen, so the blow needs none of its own. */
    private boolean announced;
    /** The last spark that was heard, counted from the end; more than there are while none was. */
    private int heard = Integer.MAX_VALUE;
    /** When it was clear that the blow comes no more, in seconds like {@link BlackFlashView#now}. */
    private double missedAt = Double.NaN;

    private BlackFlashSparks(AbstractClientPlayer fighter, int clip, float struckAt, float closes, String limb, List<ScreenSpark> plan) {
        this.fighter = fighter;
        this.clip = clip;
        this.struckAt = struckAt;
        this.closes = closes;
        this.limb = limb;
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
            if (FlashMove.of(clip.hitOf(clip.phases[strike])).isPresent()) {
                float struckAt = StruckPicture.of(clip, strike, patch.getArmature());
                double left = secondsLeft(patch, clip.getId(), struckAt, 1.0F);
                List<ScreenSpark> plan = ScreenSpark.plan((int) EffectSwitches.SPARKS_COUNT.value(), EffectSwitches.SPARKS_BEFORE.value(), EffectSwitches.SPARKS_LAST.value());
                return left > 0.0 && left < plan.getFirst().before() + LOOKS_AHEAD ? new BlackFlashSparks(player, clip.getId(), struckAt, clip.phases[strike].contact,
                    LimbPlace.thatStrike(clip.phases[strike].colliders).getFirst(), plan) : null;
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
            met = whomTheServerSees();
        }
        return met == null ? null : plan.stream().filter(spark -> spark.standsAt(left)).findFirst().orElse(null);
    }

    /** Whom the server has seen in front of him ({@code combat/special/FlashCheck}). It tells the two fighters only, and nobody else is to see a spark. */
    @Nullable
    private LivingEntity whomTheServerSees() {
        LivingEntity viewer = Minecraft.getInstance().player;
        if (viewer == null || !viewer.hasData(SorceryAttachments.FLASH_COMING)) {
            return null;
        }
        FlashComing coming = viewer.getData(SorceryAttachments.FLASH_COMING);
        return coming.attackerId() == fighter.getId() && coming.isComing(viewer.level().getGameTime())
            && viewer.level().getEntity(coming.targetId()) instanceof LivingEntity enemy ? enemy : null;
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
                sparks.isHeard(spark);
                return;
            }
        }
    }

    /**
     * Each spark is heard as it is painted, once: a short dry tick, a little higher than the one before ({@link ScreenSpark#pitch}). So their
     * number and their times are those of the test menu, and whoever sees no spark hears none. Its switch is asked by {@link SwitchedSounds}.
     */
    private void isHeard(ScreenSpark spark) {
        LivingEntity viewer = Minecraft.getInstance().player;
        if (viewer != null && spark.fromTheEnd() < heard) {
            heard = spark.fromTheEnd();
            viewer.level().playLocalSound(viewer.getX(), viewer.getY(), viewer.getZ(), SorcerySounds.FLASH_SPARK.get(), SoundSource.PLAYERS, 1.0F, spark.pitch(), false);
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
