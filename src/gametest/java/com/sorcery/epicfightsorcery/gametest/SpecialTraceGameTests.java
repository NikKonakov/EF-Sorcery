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
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a special tells the clients beside its blow ({@code combat/special/SpecialTraces}): that it winds up, that the blow goes, that somebody is
 * thrown, driven ahead, stopped by a wall or was waited for. Each of them once, and none of them for a thing that did not happen.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class SpecialTraceGameTests {

    private SpecialTraceGameTests() {
    }

    /** These need somebody else for their moment. */
    private static final Set<FxMoment> ABOUT_ANOTHER = EnumSet.of(FxMoment.IS_THROWN, FxMoment.HITS_WALL, FxMoment.DRIVES_AHEAD, FxMoment.WAS_READY);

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

    private static void leaves(ServerPlayerPatch patch, Mob... mobs) {
        for (Mob mob : mobs) {
            mob.discard();
        }
        SorceryPlayers.get(patch.getOriginal()).reset();
    }

    /** The one packet of this moment, about this mob. */
    private static void onceAbout(GameTestHelper helper, List<SpecialFxPayload> sent, FxMoment moment, Mob mob) {
        List<SpecialFxPayload> of = of(sent, moment);
        helper.assertTrue(of.size() == 1 && of.getFirst().targets().equals(List.of(mob.getId())), moment + " for " + mob.getId() + " came as " + of);
    }

    private static void never(GameTestHelper helper, List<SpecialFxPayload> sent, FxMoment moment, String why) {
        helper.assertTrue(of(sent, moment).isEmpty(), moment + " was sent " + why + ": " + of(sent, moment));
    }

    /** With nobody there every special still winds up and tears the air, once, and tells of nobody who was thrown, driven or waited for. */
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
            sent.stream().filter(one -> ABOUT_ANOTHER.contains(one.moment())).forEach(one -> wrong.add(move + " with nobody there: " + one.moment()));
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

    /** Whoever flies off leaves a way in the air, and whoever is only shaken does not. */
    @GameTest(template = "empty")
    public static void onlyWhoIsThrownLeavesAWay(GameTestHelper helper) {
        ServerPlayerPatch heavy = sorcerer(helper, "sorcery_test_trace_heavy", FightingStyle.BRACED);
        Mob flies = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        List<SpecialFxPayload> thrown = sentBy(heavy, SpecialMove.DROPKICK);
        leaves(heavy, flies);
        onceAbout(helper, thrown, FxMoment.IS_THROWN, flies);

        ServerPlayerPatch close = sorcerer(helper, "sorcery_test_trace_close", FightingStyle.STEP_IN);
        Mob stays = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.0);
        float full = stays.getHealth();
        List<SpecialFxPayload> shaken = sentBy(close, SpecialMove.LIVER_BLOW);
        boolean met = stays.getHealth() < full;
        leaves(close, stays);
        helper.assertTrue(met, "the liver blow met nobody");
        never(helper, shaken, FxMoment.IS_THROWN, "for one who stays where he is");
        helper.succeed();
    }

    /** A heavy blow holds everybody first and throws them when its impact is over: whoever lives and whoever it has killed. */
    @GameTest(template = "empty")
    public static void whoeverAHeavyBlowHeldLeavesAWayToo(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_trace_held", SpecialMoveGameTests.styleOf(SpecialMove.FINAL_BLOW));
        Mob lives = CounterGameTests.tough(helper, 1.2);
        List<SpecialFxPayload> atTheLiving = sentBy(patch, SpecialMove.FINAL_BLOW);
        boolean survived = lives.isAlive();
        leaves(patch, lives);
        helper.assertTrue(survived, "the blow has killed him, so this shows nothing about the living");
        onceAbout(helper, atTheLiving, FxMoment.IS_THROWN, lives);

        ServerPlayerPatch again = sorcerer(helper, "sorcery_test_trace_kills", SpecialMoveGameTests.styleOf(SpecialMove.FINAL_BLOW));
        Mob dies = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 1.2);
        dies.setHealth(1.0F);
        List<SpecialFxPayload> atTheDead = sentBy(again, SpecialMove.FINAL_BLOW);
        boolean died = dies.isDeadOrDying();
        leaves(again, dies);
        helper.assertTrue(died, "the blow has not killed him");
        onceAbout(helper, atTheDead, FxMoment.IS_THROWN, dies);
        helper.succeed();
    }

    /** The ram has two on the forearms first and throws both at the end. The groove in the floor is that of the first: one is enough. */
    @GameTest(template = "empty")
    public static void theRamDrivesAheadAndThenThrows(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_trace_ram", FightingStyle.DIVERGENT);
        Mob caught = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.9);
        Mob another = SpecialMoveGameTests.put(helper, EntityType.HUSK, 1.0);
        List<SpecialFxPayload> sent = sentBy(patch, SpecialMove.GUARD_CRASH);
        leaves(patch, caught, another);
        List<SpecialFxPayload> drives = of(sent, FxMoment.DRIVES_AHEAD);
        List<Integer> thrown = of(sent, FxMoment.IS_THROWN).stream().flatMap(one -> one.targets().stream()).sorted().toList();
        List<Integer> both = Stream.of(caught.getId(), another.getId()).sorted().toList();
        helper.assertTrue(drives.size() == 1 && both.containsAll(drives.getFirst().targets()), "driven ahead: " + drives);
        helper.assertTrue(thrown.equals(both), "thrown: " + thrown + " of " + both);
        helper.assertTrue(sent.indexOf(drives.getFirst()) < sent.indexOf(of(sent, FxMoment.IS_THROWN).getFirst()), "thrown before he was caught");
        helper.succeed();
    }

    /** A wall behind him takes the mark of his back; without one there is no mark. */
    @GameTest(template = "empty")
    public static void onlyAWallTakesTheMarkOfHisBack(GameTestHelper helper) {
        ServerPlayerPatch patch = sorcerer(helper, "sorcery_test_trace_wall", FightingStyle.BRACED);
        BlockPos low = BlockPos.containing(SpecialMoveGameTests.FIELD.add(0.0, 0.0, 1.5));
        helper.getLevel().setBlockAndUpdate(low, Blocks.STONE.defaultBlockState());
        helper.getLevel().setBlockAndUpdate(low.above(), Blocks.STONE.defaultBlockState());
        Mob pinned = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.9);
        List<SpecialFxPayload> atTheWall = sentBy(patch, SpecialMove.SHOULDER_SHOVE);
        helper.getLevel().removeBlock(low.above(), false);
        helper.getLevel().removeBlock(low, false);
        leaves(patch, pinned);
        onceAbout(helper, atTheWall, FxMoment.HITS_WALL, pinned);

        ServerPlayerPatch again = sorcerer(helper, "sorcery_test_trace_open", FightingStyle.BRACED);
        Mob free = SpecialMoveGameTests.put(helper, EntityType.ZOMBIE, 0.9);
        List<SpecialFxPayload> inTheOpen = sentBy(again, SpecialMove.SHOULDER_SHOVE);
        leaves(again, free);
        never(helper, inTheOpen, FxMoment.HITS_WALL, "in the open field");
        helper.succeed();
    }

    /** The two stances that wait show the blow they caught, and how: past the Brawler, into the Powerhouse. */
    @GameTest(template = "empty")
    public static void aStanceShowsTheBlowItWaitedFor(GameTestHelper helper) {
        ServerPlayerPatch light = CounterGameTests.whoCanBeHurt(helper, "sorcery_test_trace_counter", FightingStyle.STEP_IN);
        Mob first = CounterGameTests.tough(helper, 1.2);
        List<SpecialFxPayload> slips = sentBy(() -> {
            CounterGameTests.waits(light, SpecialMove.COUNTER_BARRAGE, 0.60F);
            CounterGameTests.hits(light, first);
        });
        leaves(light, first);
        onceAbout(helper, slips, FxMoment.WAS_READY, first);
        helper.assertTrue(of(slips, FxMoment.WAS_READY).getFirst().blow() == 1, "the Brawler lets it go past him");

        ServerPlayerPatch heavy = CounterGameTests.whoCanBeHurt(helper, "sorcery_test_trace_brace", FightingStyle.BRACED);
        Mob second = CounterGameTests.tough(helper, 1.4);
        boolean[] struck = {false};
        List<SpecialFxPayload> takes = sentBy(() -> SpecialMoveGameTests.play(heavy, SpecialMove.BRACE_ANSWER, time -> {
            if (!struck[0] && time >= 0.5F) {
                struck[0] = true;
                CounterGameTests.hits(heavy, second);
            }
        }));
        leaves(heavy, second);
        onceAbout(helper, takes, FxMoment.WAS_READY, second);
        helper.assertTrue(of(takes, FxMoment.WAS_READY).getFirst().blow() == 0, "the Powerhouse takes it with his body");
        List<SpecialFxPayload> fist = of(takes, FxMoment.BLOW_GOES);
        helper.assertTrue(fist.size() == 1 && fist.getFirst().shape() == FxShape.LIMB, "his answer tears the air behind the fist: " + fist);
        helper.succeed();
    }
}
