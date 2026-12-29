package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.effects.moments.FxShape;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.registry.PlainSpecials;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a special does to the air and to the floor beside its blow: something gathers in a heavy wind-up, the limb or the whole body
 * tears the air, a leap comes down in dust, and whoever is thrown leaves a way behind him. The blow itself has its picture already.
 * <p>
 * Here stands which special does what; what it looks like is decided on the client. Only for the picture: no rule asks this class.
 * The specials of the Zone ({@code cast.move} is null) have a look of their own.
 */
final class SpecialTraces {
    private SpecialTraces() {}

    private static final float TICK = 0.05F;
    /** Blocks the dust goes where a leap comes down: a light body, and one with weight. */
    private static final float LIGHT = 0.9F;
    private static final float WITH_WEIGHT = 1.4F;

    /** What the blow of this move does to the air. {@link FxShape#NONE} for a row of quick blows: each of them has its picture, and more would hide the enemy. */
    static FxShape shapeOf(SpecialMove move) {
        return switch (move) {
            case AXE_KICK, BACK_KICK, LIVER_BLOW, KNEE_UP, CARTWHEEL_KICK, RISING_UPPERCUT, AIR_KICK, GROUND_BLOW, HAMMER, AIR_LARIAT, SIDE_SWEEP, BRACE_ANSWER,
                 CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_LOW, CHASE_STOMP, CHASE_TOP -> FxShape.LIMB;
            case FLYING_KICK, GUARD_CRASH, FINAL_BLOW, DROPKICK, ELBOW_DROP, SHOULDER_SHOVE, CHASE_START, CHASE_FORWARD, CHASE_OFF, CHASE_HEADBUTT -> FxShape.BODY;
            case SLIDE -> FxShape.FLOOR;
            case TWO_HAND_PUSH -> FxShape.WALL;
            case RETURN_BLOW, ANSWER_STANCE, COUNTER_BARRAGE, CHASE_STORM -> FxShape.NONE;
        };
    }

    /** How far the dust goes where he comes down; 0 for a move that stays on the floor, and for one whose blow breaks the floor itself. */
    static float landingOf(SpecialMove move) {
        return switch (move) {
            case FLYING_KICK, RISING_UPPERCUT, AIR_KICK, CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF -> LIGHT;
            case DROPKICK, AIR_LARIAT -> WITH_WEIGHT;
            case TWO_HAND_PUSH, AXE_KICK, RETURN_BLOW, ANSWER_STANCE, BACK_KICK, GUARD_CRASH, FINAL_BLOW, SLIDE, LIVER_BLOW, KNEE_UP, CARTWHEEL_KICK, COUNTER_BARRAGE,
                 GROUND_BLOW, ELBOW_DROP, HAMMER, SHOULDER_SHOVE, SIDE_SWEEP, BRACE_ANSWER, CHASE_STORM, CHASE_LOW, CHASE_HEADBUTT, CHASE_STOMP, CHASE_TOP -> 0.0F;
        };
    }

    /**
     * Server, once for each clip with a wind-up that can be broken off, when the sound of it begins to rise ({@link WindUpSound}).
     *
     * @param left real seconds until the blow begins
     */
    static void windsUp(ServerPlayer player, SpecialCast cast, SpecialAnimation special, float left) {
        SpecialHit first = special.hitOf(special.phases[0]);
        if (cast.move != null && (first.soundsHeavy() || first.hitsTheFloor())) {
            SpecialFx.windsUp(player, special.getRegistryName(), Math.round(left / TICK));
        }
    }

    /** Server, once for each such clip, in the tick in which the blow begins. */
    static void blowGoes(ServerPlayer player, SpecialCast cast, SpecialAnimation special) {
        if (cast.move == null) {
            return;
        }
        FxShape shape = switch (cast.part) {
            case MOVE, ANSWER -> shapeOf(cast.move);
            case KICK -> FxShape.LIMB;
            // What Focus adds is mostly a lunge, and the lines are seen only while he is fast.
            case RUSH, RUN, DROP, NEW -> FxShape.BODY;
            case DRIVES_DOWN, MISSED, OVER -> FxShape.NONE;
        };
        if (shape != FxShape.NONE) {
            SpecialFx.blowGoes(player, special.getRegistryName(), shape, cast.part == SpecialCast.Part.MOVE ? landingOf(cast.move) : 0.0F);
        }
    }

    /** Server. The ram has caught the first one and drives him ahead until the forearms open. */
    static void drivesAhead(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        AnimationPlayer playing = patch.getAnimator().getPlayerFor(null);
        if (playing != null && SpecialMoves.clipOf(cast).get() instanceof SpecialAnimation clip) {
            float left = clip.secondsUntil(patch, 0.0F, playing.getElapsedTime(), PlainSpecials.CRASH_THROWS);
            SpecialFx.drivesAhead(patch.getOriginal(), target, Math.max(1, Math.round(left / TICK)));
        }
    }

    /** Server. This one tears off now, or when the held picture of the blow is over. @param seconds real seconds until then */
    static void tearsOff(ServerPlayer player, LivingEntity target, float seconds) {
        SpecialFx.isThrown(player, target, Math.round(seconds / TICK));
    }
}
