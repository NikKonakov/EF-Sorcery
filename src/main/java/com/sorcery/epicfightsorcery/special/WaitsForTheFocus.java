package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.defense.StyleDefense;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.flash.FlashHold;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.api.animation.types.DynamicAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Focus and the special key pressed together: a special that with Focus is another move from its first picture on cannot turn on the way, so it begins when
 * the Focus is there (the author: "you press, the aura flares, and after that the move comes"; for these few he took the wait). Until then he is as free as
 * before: whatever else he begins, and whatever hits him, ends it. All others begin at once and turn when the Focus comes ({@link Strengthened#tick}).
 * Server only.
 */
final class WaitsForTheFocus {
    private WaitsForTheFocus() {}

    /** In the air he begins so many ticks before the floor would take the move from him, with or without the Focus. */
    private static final int BEFORE_THE_FLOOR = 2;
    /** Blocks a tick, and by how much a fall gets faster in each. */
    private static final double GRAVITY = 0.08;

    /**
     * What he has asked for.
     *
     * @param style     of the hands he has pressed with
     * @param clip      he was in
     * @param needsIt   without the Focus there is no such leap
     * @param toTheNext the leap to the next enemy after a kill
     */
    private record Waiting(SpecialMove move, ChaseRules.Held held, Optional<FightingStyle> style, DynamicAnimation clip, boolean needsIt, boolean toTheNext, int[] ticks) {}

    private static final Map<ServerPlayer, Waiting> WAITING = new WeakHashMap<>();

    static boolean is(ServerPlayer player) {
        return WAITING.containsKey(player);
    }

    /** The special key gives this move now. @return true when it has to wait; a second press changes nothing */
    static boolean begins(ServerPlayerPatch patch, SpecialMove move, ChaseRules.Held held) {
        ServerPlayer player = patch.getOriginal();
        Waiting before = WAITING.get(player);
        if (before != null && before.move == move) {
            return true;
        }
        WAITING.remove(player);
        int ticks = FocusCharge.ticksUntilTheFocusComes(player);
        if (ticks == 0 || !SpecialCharge.carriesEnergy(player, move) || !Strengthened.isAnotherFromTheStart(patch, move)) {
            return false;
        }
        boolean needsIt = move.isLeap() && Chasing.isThereOnlyWithFocus(player);
        if (isOutOfTheAir(move) && isOnTheFloorIn(player, ticks + BEFORE_THE_FLOOR)) {
            if (needsIt) {
                FocusCharge.theFocusHasCome(player);
            }
            return false;
        }
        WAITING.put(player, new Waiting(move, held, SpecialPress.styleInHand(patch), clipOf(patch), needsIt, Chasing.of(player).nextEnemy().isPresent(), new int[] {ticks}));
        FightLog.note(player, "The special waits for the Focus.");
        return true;
    }

    /** Something has come between: the special does not come any more. */
    static void ends(ServerPlayer player) {
        if (WAITING.remove(player) != null) {
            FightLog.note(player, "He did or met something else: the special that waited does not come.");
        }
    }

    /** Every tick of whoever waits. */
    static void tick(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        Waiting waiting = WAITING.get(player);
        if (waiting == null) {
            return;
        }
        if (!mayStillBegin(patch, waiting)) {
            ends(player);
            return;
        }
        boolean isPaid = SpecialCharge.carriesEnergy(player, waiting.move);
        boolean isLanding = isOutOfTheAir(waiting.move) && isOnTheFloorIn(player, BEFORE_THE_FLOOR);
        // The key that was taken back brings no Focus, so there is nothing to wait for.
        if (isPaid && !isLanding && --waiting.ticks[0] > 0) {
            return;
        }
        if (waiting.needsIt && !isPaid) {
            if (Chasing.nextLeap(patch, waiting.held).isPresent()) {
                // A hit has opened a plain one since the last.
                WAITING.remove(player);
                SpecialMoves.start(patch, waiting.held);
            } else {
                ends(player);
            }
            return;
        }
        WAITING.remove(player);
        if (waiting.needsIt || waiting.ticks[0] <= 0) {
            FocusCharge.theFocusHasCome(player);
        }
        boolean stands = waiting.move == SpecialMove.CHASE_START && !waiting.needsIt && SpecialPress.situation(patch) != SpecialRules.Situation.RUNNING;
        if (stands || isOutOfTheAir(waiting.move) && player.onGround() || waiting.toTheNext && Chasing.of(player).nextEnemy().isEmpty()) {
            // He does not run any more, it is too late for it, or nobody is left. What the key gives here is still what he has pressed for.
            SpecialMoves.start(patch, waiting.held);
        } else {
            SpecialMoves.startAfterTheWait(patch, waiting.move, waiting.held);
        }
    }

    private static boolean mayStillBegin(ServerPlayerPatch patch, Waiting waiting) {
        ServerPlayer player = patch.getOriginal();
        DynamicAnimation clip = clipOf(patch);
        boolean beganSomething = clip != waiting.clip && clip instanceof ActionAnimation || StyleDefense.takesTheSpecialKey(patch);
        boolean isThere = waiting.needsIt || isOutOfTheAir(waiting.move) || player.onGround() && SpecialPress.situation(patch) != SpecialRules.Situation.NONE
            // The last bit of a jump on the run is no reason to lose the glide, or the leap.
            || (waiting.move == SpecialMove.SLIDE || waiting.move == SpecialMove.CHASE_START) && SpecialPress.situation(patch) == SpecialRules.Situation.RUNNING;
        return player.isAlive() && patch.isEpicFightMode() && SpecialPress.styleInHand(patch).equals(waiting.style) && !beganSomething && isThere
            && !patch.getEntityState().hurt() && !SpecialPress.waitsForTheLanding(patch) && !FlashHold.isHeld(player) && SpecialCooldowns.isReady(player, waiting.move);
    }

    private static DynamicAnimation clipOf(ServerPlayerPatch patch) {
        return patch.getAnimator().getPlayerFor(null).getRealAnimation().get();
    }

    private static boolean isOutOfTheAir(SpecialMove move) {
        return move == SpecialMove.AIR_LARIAT || move == SpecialMove.CHASE_STOMP;
    }

    /**
     * Going by how far he has fallen, which is all the server knows of his way through the air. As long as he has not fallen he still rises, and the whole
     * way down is before him.
     */
    private static boolean isOnTheFloorIn(ServerPlayer player, int ticks) {
        if (player.onGround()) {
            return true;
        }
        double falls = Math.sqrt(2.0 * GRAVITY * player.fallDistance) * ticks + GRAVITY * ticks * (ticks + 1) / 2.0;
        AABB body = player.getBoundingBox();
        return player.fallDistance > 0.0F && !player.level().noCollision(player, body.expandTowards(0.0, -falls, 0.0));
    }
}
