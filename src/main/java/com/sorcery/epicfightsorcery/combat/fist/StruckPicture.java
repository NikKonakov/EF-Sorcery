package com.sorcery.epicfightsorcery.combat.fist;

import java.util.function.DoubleUnaryOperator;
import org.joml.Vector3f;
import yesman.epicfight.api.animation.Pose;
import yesman.epicfight.api.animation.property.AnimationProperty.AttackPhaseProperty;
import yesman.epicfight.api.animation.types.AttackAnimation;
import yesman.epicfight.api.animation.types.AttackAnimation.JointColliderPair;
import yesman.epicfight.api.animation.types.AttackAnimation.Phase;
import yesman.epicfight.api.model.Armature;

/**
 * The picture of a strike in which the blow has arrived: the arm or the leg is stretched, or the hands are down. The
 * hit-stop holds this one ({@code combat/hitstop/HitStop}). A hit lands in the first tick in which the box at the fist meets a
 * body, and that is mostly at the beginning of the window, up to a tenth of a second earlier: held there, the picture
 * showed a swing that is not over.
 * <p>
 * It is worked out from the clip, so a new drawing brings its own. What a strike may say in its row, with
 * {@code addProperty(StruckPicture.OF_STRIKE, ...)}, is where the blow goes when that is not ahead, or the picture itself.
 */
public final class StruckPicture {

    /** Of one strike of a clip. Without it the blow goes {@link #AHEAD}. */
    public static final AttackPhaseProperty<StruckPicture> OF_STRIKE = new AttackPhaseProperty<>();

    /** The furthest the limb gets from his middle, the way he looks. */
    public static final StruckPicture AHEAD = new StruckPicture(0.0F, -1.0F, 0.0F);
    /** For somebody who has the enemy at his back as the clip is drawn. */
    public static final StruckPicture BEHIND = new StruckPicture(0.0F, 1.0F, 0.0F);
    public static final StruckPicture UP = new StruckPicture(1.0F, 0.0F, 0.0F);
    /** Onto the floor, or onto somebody below him. */
    public static final StruckPicture DOWN = new StruckPicture(-1.0F, 0.0F, 0.0F);

    /** This very picture, in seconds on the clip's timeline: for a clip whose best picture is not the furthest one. */
    public static StruckPicture at(float seconds) {
        return new StruckPicture(0.0F, 0.0F, seconds);
    }

    /** It is never later than this after the window opens, in seconds: by then the sound and the damage are long over. */
    public static final float LATEST = 0.10F;
    /** So near to the furthest point, in blocks, a limb has arrived. Many creep on for a while after that. */
    static final float ARRIVED = 0.03F;
    private static final int PICTURES_A_SECOND = 120;
    /** Blocks from the knee, which is the joint of the leg, to the sole. */
    private static final float SHIN = 0.39F;

    /** How much of the way up and of the way back counts, 1, 0 or -1; both 0 when the picture is named. */
    private final float up;
    private final float back;
    private final float named;

    private StruckPicture(float up, float back, float named) {
        this.up = up;
        this.back = back;
        this.named = named;
    }

    /**
     * The picture of this strike, in seconds on the clip's timeline.
     *
     * @param strike which of the clip's strikes, counted from 0
     * @param body   whose joints the clip moves
     */
    public static float of(AttackAnimation clip, int strike, Armature body) {
        Phase phase = clip.phases[strike];
        StruckPicture picture = phase.getProperty(OF_STRIKE).orElse(AHEAD);
        // Epic Fight's names for the two ends of the hit window.
        return picture.named > 0.0F ? picture.named
            : arrives(phase.preDelay, phase.contact, seconds -> picture.reach(clip.getRawPose((float) seconds), phase.colliders, body));
    }

    /**
     * The first moment in which the limb is nearly as far as it gets in the window.
     *
     * @param reach how far it is at a moment, in blocks
     */
    static float arrives(float opens, float closes, DoubleUnaryOperator reach) {
        float window = Math.min(closes - opens, LATEST);
        int last = Math.max(1, Math.round(window * PICTURES_A_SECOND));
        double furthest = Double.NEGATIVE_INFINITY;
        for (int picture = 0; picture <= last; picture++) {
            furthest = Math.max(furthest, reach.applyAsDouble(opens + window * picture / last));
        }
        for (int picture = 0; picture < last; picture++) {
            float seconds = opens + window * picture / last;
            if (reach.applyAsDouble(seconds) >= furthest - ARRIVED) {
                return seconds;
            }
        }
        return opens + window;
    }

    /** Blocks from a joint to the far end of its limb, along the limb: from the knee to the sole; a hand is its own end. */
    public static float endOf(String joint) {
        return joint.startsWith("Leg") ? SHIN : 0.0F;
    }

    /** How far the furthest of the limbs that strike gets, in blocks: ahead or back from the middle of the body, up or down from the floor. */
    private float reach(Pose pose, JointColliderPair[] limbs, Armature body) {
        float middle = FeetOnTheFloor.bound(pose, body, "Root").getTranslation(new Vector3f()).z;
        float furthest = Float.NEGATIVE_INFINITY;
        for (JointColliderPair limb : limbs) {
            String joint = limb.getFirst().getName();
            Vector3f end = FeetOnTheFloor.bound(pose, body, joint)
                .transformPosition(new Vector3f(0.0F, endOf(joint), 0.0F));
            furthest = Math.max(furthest, up * end.y + back * (end.z - middle));
        }
        return furthest;
    }
}
