package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.FxShape;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFx;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a special tells the clients beside its blow ({@code combat/special/SpecialTraces}): that it winds up and that the
 * blow goes. Each of them once, and not for a blow that never came.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpecialTraceGameTests {

    private SpecialTraceGameTests() {
    }

    /** A row of quick blows tears no air, and neither does a stance at which nobody strikes. */
    private static final Set<SpecialMove> WITHOUT_AIR = EnumSet.of(SpecialMove.RETURN_BLOW, SpecialMove.CHASE_STORM, SpecialMove.ANSWER_STANCE, SpecialMove.COUNTER_BARRAGE,
        SpecialMove.BRACE_ANSWER);

    private static ServerPlayerPatch sorcerer(GameTestHelper helper, String name, FightingStyle style) {
        return SpecialMoveGameTests.patchOf(helper, SpecialMoveGameTests.sorcerer(helper, name, style));
    }

    private static List<SpecialFxPayload> of(List<SpecialFxPayload> sent, FxMoment moment) {
        return sent.stream().filter(one -> one.moment() == moment).toList();
    }

    private static List<SpecialFxPayload> sentBy(Runnable played) {
        SpecialFxPayload before = SpecialFx.lastSent();
        played.run();
        return SpecialFx.sentSince(before);
    }

    private static List<SpecialFxPayload> sentBy(ServerPlayerPatch patch, SpecialMove move) {
        return sentBy(() -> SpecialMoveGameTests.play(patch, move, time -> { }));
    }

    private static void leaves(ServerPlayerPatch patch) {
        SorceryPlayers.get(patch.getOriginal()).reset();
    }

    private static void never(GameTestHelper helper, List<SpecialFxPayload> sent, FxMoment moment, String why) {
        helper.assertTrue(of(sent, moment).isEmpty(), moment + " was sent " + why + ": " + of(sent, moment));
    }

    /** With nobody there every special still winds up and tears the air, once. */
    @GameTest(template = "empty")
    public static void everySpecialTellsWhatItDoesToTheAirOnce(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        Map<FxShape, Integer> shapes = new EnumMap<>(FxShape.class);
        int windUps = 0;
        for (SpecialMove move : SpecialMove.values()) {
            if (PutAside.is(move)) {
                continue;
            }
            ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_trace", SpecialMoveGameTests.styleOf(move));
            List<SpecialFxPayload> sent = sentBy(patch, move);
            List<SpecialFxPayload> goes = of(sent, FxMoment.BLOW_GOES);
            List<SpecialFxPayload> windsUp = of(sent, FxMoment.WINDS_UP);
            windUps += windsUp.size();
            if (goes.size() != (WITHOUT_AIR.contains(move) ? 0 : 1)) {
                wrong.add(move + " tore the air " + goes.size() + " times");
            }
            if (windsUp.size() > 1) {
                wrong.add(move + " wound up " + windsUp.size() + " times");
            }
            if (!windsUp.isEmpty() && !goes.isEmpty() && sent.indexOf(windsUp.getFirst()) > sent.indexOf(goes.getFirst())) {
                wrong.add(move + " wound up after its blow");
            }
            for (SpecialFxPayload one : goes) {
                shapes.merge(one.shape(), 1, Integer::sum);
                if (one.actionId().isEmpty() || one.shape() == FxShape.NONE) {
                    wrong.add(move + " does not say with what: " + one);
                }
            }
            leaves(patch);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.assertTrue(shapes.keySet().equals(EnumSet.complementOf(EnumSet.of(FxShape.NONE))) && windUps >= 8, shapes + ", wind-ups: " + windUps);
        helper.succeed();
    }

    /** Whoever is broken off in the wind-up has gathered air, but torn none. */
    @GameTest(template = "empty")
    public static void aBrokenWindUpTearsNoAir(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_trace_broken", FightingStyle.DIVERGENT);
        boolean[] broken = {false};
        List<SpecialFxPayload> sent = sentBy(() -> SpecialMoveGameTests.play(patch, SpecialMove.AXE_KICK, time -> {
            if (!broken[0] && time > 0.30F) {
                broken[0] = true;
                patch.applyStun(yesman.epicfight.world.damagesource.StunType.LONG, 1.0F);
            }
        }));
        leaves(patch);
        helper.assertTrue(broken[0] && of(sent, FxMoment.WINDS_UP).size() == 1, "he never wound up: " + sent);
        never(helper, sent, FxMoment.BLOW_GOES, "by a kick that never came");
        helper.succeed();
    }
}
