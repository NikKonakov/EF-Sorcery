package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.ForearmBlock;
import com.sorcery.epicfightsorcery.combat.HoldStun;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.registry.PlainSpecials;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.event.types.entity.TakeDamageEvent;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * Base's answer stance on the server: he waits behind his forearms, catches a blow, gives under it for a moment, and goes on with the three
 * blows of Return Blow. {@link AnswerStanceRules} decides what he catches, {@link SpecialMoves} runs the clips. It is a second way
 * into Return Blow: from the first of those blows on it is that special ({@link SpecialMoves#answersWith}), and the two share one rest.
 */
public final class AnswerStance {
    private AnswerStance() {}

    /** Testers without the stance: their key gives what no key gives. By their ids, so that a death does not bring it back. */
    private static final Set<UUID> OFF_FOR_TEST = new HashSet<>();

    /** A blow is about to reach him while this special runs. */
    static void isStruckAt(ServerPlayerPatch patch, SpecialCast cast, TakeDamageEvent.Income event) {
        if (event.isCanceled()) {
            return;
        }
        // Thorns are the answer to his own blow and nothing that anybody struck.
        LivingEntity attacker = event.getDamageSource().is(DamageTypes.THORNS) ? null : ForearmBlock.couldStop(patch, event);
        if (attacker != null && AnswerStanceRules.catches(waits(patch, cast), true, attacker.distanceTo(patch.getOriginal()))) {
            ForearmBlock.stop(patch, event, SorcerySounds.BLOCK_ANSWER_CATCH.get());
            catches(patch, cast, attacker);
        }
    }

    private static boolean waits(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.part == SpecialCast.Part.MOVE && SorcerySpecials.ANSWER_STANCE.get().listensAt(SpecialMoves.timeIn(patch, SorcerySpecials.ANSWER_STANCE));
    }

    /** The blow is in his forearms: he gives under it, and whoever struck stands there until the first blow of the answer arrives. */
    private static void catches(ServerPlayerPatch patch, SpecialCast cast, LivingEntity attacker) {
        ServerPlayer player = patch.getOriginal();
        cast.target = attacker;
        cast.next(SpecialCast.Part.ANSWER);
        SpecialAnimation blows = SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH.get();
        HoldStun.afterParry(player, attacker, PlainSpecials.CATCH_GOES_ON + blows.clock(patch).after(BlowOutcome.MISSED).secondsUntil(blows.phases[0].contact));
        // At any moment of the wait he stands nearly as in its first picture, and a blend would hide how the blow presses his arms down.
        patch.playAnimationInstantly(SorcerySpecials.ANSWER_CATCH);
        patch.setModelYRot(SpecialPaths.yawTo(player, attacker), true);
        FightLog.add(player, cast.move.words() + " caught " + attacker.getName().getString(), "Stopped with the raised forearms, at no cost. The answer follows.");
    }

    /** Every tick of the clip. As long as he waits there is nothing to do. */
    static void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        if (cast.part == SpecialCast.Part.ANSWER && time >= PlainSpecials.CATCH_GOES_ON - 0.001F) {
            SpecialMoves.answersWith(patch, cast.move.strikesAs(), SorcerySpecials.RETURN_BLOW_AFTER_THE_CATCH, cast.target);
        }
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.contains(player.getUUID());
    }

    public static void toggleForTest(ServerPlayer player) {
        if (!OFF_FOR_TEST.remove(player.getUUID())) {
            OFF_FOR_TEST.add(player.getUUID());
        }
    }

    /**
     * The movement key that counts: with the stance off for a tester of Base "sneak" is as good as no key. Only the server knows of that, so his slot goes
     * on showing the icon of the stance.
     */
    static ChaseRules.Held keyThatCounts(Player player, ChaseRules.Held held) {
        return held == ChaseRules.Held.SNEAK && player instanceof ServerPlayer tester && isOffForTest(tester)
            && SorceryPlayers.fightingStyleInUse(tester).filter(style -> style == FightingStyle.DIVERGENT).isPresent() ? ChaseRules.Held.NONE : held;
    }
}
