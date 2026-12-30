package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.FIELD;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.patchOf;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.play;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.put;
import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.sorcerer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashHold;
import com.sorcery.epicfightsorcery.combat.rules.HoldStun;
import com.sorcery.epicfightsorcery.combat.rules.Stuns;
import com.sorcery.epicfightsorcery.combat.special.Chasing;
import com.sorcery.epicfightsorcery.combat.special.SpecialCast;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialMoves;
import com.sorcery.epicfightsorcery.combat.special.SpecialProtection;
import com.sorcery.epicfightsorcery.combat.special.Strengthened;
import com.sorcery.epicfightsorcery.core.config.DamageKey;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusGain;
import com.sorcery.epicfightsorcery.progress.book.GuideMove;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorceryEffects;
import com.sorcery.epicfightsorcery.registry.SorceryStyleHits;
import com.sorcery.epicfightsorcery.registry.SpecialClips;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** What Base's specials become with Focus at Mastery, those of the Brawler are in {@link BrawlerFormGameTests}: the new part comes, the Focus goes into it, and with nobody there nothing is taken. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StrengthenedGameTests {
    private StrengthenedGameTests() {}

    private static final float CLOSE = 0.002F;
    /** With a floor of its own round it for the Back Kick: four blocks beside the place of the other tests. */
    private static final Vec3 PLACE = SpecialMoveGameTests.RUNWAY.add(0.0, 0.0, 5.0);

    /** At Mastery, with a full Focus and the energy key held. */
    private static ServerPlayer ready(GameTestHelper helper, String name) {
        return ready(helper, name, FightingStyle.DIVERGENT);
    }

    static ServerPlayer ready(GameTestHelper helper, String name, FightingStyle style) {
        ServerPlayer player = sorcerer(helper, name, style);
        SorceryData data = SorceryPlayers.get(player);
        data.setStyleStep(StyleStep.MASTERY);
        data.setFocus(1.0F);
        DivergentFist.forgetAfterDeath(player);
        return player;
    }

    static void leave(ServerPlayer player, Mob... mobs) {
        for (Mob mob : mobs) {
            mob.discard();
        }
        DivergentFist.forgetAfterDeath(player);
        player.setData(SorceryAttachments.SPECIAL_CAST, SpecialCast.none());
        SorceryPlayers.get(player).reset();
    }

    /** Somebody who survives everything, so many blocks ahead and to his left. */
    static Mob tough(GameTestHelper helper, EntityType<? extends Mob> type, double ahead, double aside) {
        Mob mob = put(helper, type, ahead);
        mob.setPos(FIELD.x + aside, FIELD.y, FIELD.z + ahead);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(400.0);
        mob.setHealth(400.0F);
        return mob;
    }

    private static double speed(Mob mob) {
        return mob.getDeltaMovement().horizontalDistance();
    }

    @GameTest(template = "empty")
    public static void thePushLeavesTheOneAtTheCrosshair(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        // Once the one straight ahead, once the one he looks at beside him.
        for (float yaw : new float[] {0.0F, -35.0F}) {
            ServerPlayer player = ready(helper, "sorcery_test_push_one_stays");
            ServerPlayerPatch patch = patchOf(helper, player);
            Mob ahead = tough(helper, EntityType.HUSK, 1.3, 0.0);
            Mob beside = tough(helper, EntityType.HUSK, 1.1, 0.9);
            player.setYRot(yaw);
            player.setYHeadRot(yaw);
            double[] fastest = {0.0, 0.0};
            boolean[] held = {false, false};
            play(patch, SpecialMove.TWO_HAND_PUSH, time -> {
                fastest[0] = Math.max(fastest[0], speed(ahead));
                fastest[1] = Math.max(fastest[1], speed(beside));
            });
            held[0] = Stuns.isKnockedDown(ahead);
            Mob stays = yaw == 0.0F ? ahead : beside;
            int is = stays == ahead ? 0 : 1;
            if (!(ahead.getHealth() < 400.0F && beside.getHealth() < 400.0F) || fastest[is] > 0.15 || fastest[1 - is] < 0.3 || held[0]) {
                wrong.add("looking to " + yaw + ": the one who is to stay goes " + fastest[is] + " blocks a tick, the other one " + fastest[1 - is]);
            }
            if (!TestPlayers.paid(SorceryPlayers.get(player).getFocus(), 2) || DivergentFist.waiting(player) != 0) {
                wrong.add("Focus " + SorceryPlayers.get(player).getFocus() + ", late impacts " + DivergentFist.waiting(player));
            }
            leave(player, ahead, beside);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** Nothing holds a golem, so there the ordinary special comes and sends the late second impact for the same price. */
    @GameTest(template = "empty")
    public static void againstAGolemTheLateImpactComes(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.AXE_KICK)) {
            ServerPlayer player = ready(helper, "sorcery_test_golem_form");
            Mob golem = tough(helper, EntityType.IRON_GOLEM, 1.3, 0.0);
            play(patchOf(helper, player), move, time -> { });
            if (DivergentFist.waiting(player) != 1 || !TestPlayers.paid(SorceryPlayers.get(player).getFocus(), 1)) {
                wrong.add(move.id() + ": " + DivergentFist.waiting(player) + " late impacts, Focus " + SorceryPlayers.get(player).getFocus());
            }
            leave(player, golem);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The first heel holds the one under it and the one beside, neither falls; the second fells both and hurts both once more. */
    @GameTest(template = "empty")
    public static void theHeelOfTheAxeKickFallsTwice(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_second_heel");
        Mob under = tough(helper, EntityType.HUSK, 0.8, 0.0);
        Mob beside = tough(helper, EntityType.HUSK, 0.8, 1.7);
        int[] ticks = {0};
        int[] first = {0};
        int[] second = {0};
        float[] afterFirst = {0.0F, 0.0F};
        boolean[] fell = {false, false, false};
        play(patchOf(helper, player), SpecialMove.AXE_KICK, time -> {
            ticks[0]++;
            if (first[0] == 0 && under.getHealth() < 400.0F) {
                first[0] = ticks[0];
                afterFirst[0] = under.getHealth();
                afterFirst[1] = beside.getHealth();
            } else if (first[0] > 0 && second[0] == 0) {
                if (under.getHealth() < afterFirst[0]) {
                    second[0] = ticks[0];
                    fell[1] = Stuns.isKnockedDown(under);
                    fell[2] = Stuns.isKnockedDown(beside);
                } else {
                    fell[0] |= Stuns.isKnockedDown(under) || Stuns.isKnockedDown(beside);
                }
            }
        });
        float focus = SorceryPlayers.get(player).getFocus();
        int impacts = DivergentFist.waiting(player);
        int delay = second[0] - first[0];
        float besideLost = afterFirst[1] - beside.getHealth();
        float underLost = afterFirst[0] - under.getHealth();
        float share = (float) SorceryConfig.BALANCE.damage(DamageKey.HEEL_OTHERS_SHARE);
        leave(player, under, beside);
        helper.assertTrue(first[0] > 0 && afterFirst[1] < 400.0F && !fell[0], "the first heel: at tick " + first[0] + ", somebody fell " + fell[0]);
        helper.assertTrue(Math.abs(delay - SorceryConfig.DIVERGENT.delaySeconds.get() * 20.0) <= 2.0, "the second one came " + delay + " ticks later");
        helper.assertTrue(fell[1] && fell[2] && besideLost > 0.0F && Math.abs(besideLost - share * underLost) < 0.05F, "under it fell " + fell[1] + ", beside it " + fell[2] + " and lost " + besideLost + ", the one under it " + underLost);
        helper.assertTrue(TestPlayers.paid(focus, 2) && impacts == 0, "Focus " + focus + ", late impacts on top " + impacts);
        helper.succeed();
    }

    /** With the key from the beginning three echoes for the two cells of the special. */
    @GameTest(template = "empty")
    public static void everyBlowOfReturnBlowLandsAgain(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_echoes");
        Mob husk = tough(helper, EntityType.HUSK, 1.2, 0.0);
        int[] blows = {0};
        float[] health = {400.0F};
        boolean[] shown = {false};
        play(patchOf(helper, player), SpecialMove.RETURN_BLOW, time -> {
            blows[0] += husk.getHealth() < health[0] ? 1 : 0;
            health[0] = husk.getHealth();
            shown[0] |= Chasing.keyCountsInTheSpecial(player);
        });
        float left = SorceryPlayers.get(player).getFocus();
        int echoes = DivergentFist.waiting(player);
        leave(player, husk);
        helper.assertTrue(blows[0] == 3 && echoes == 3 && TestPlayers.paid(left, 2) && !shown[0],
            blows[0] + " blows, " + echoes + " echoes, Focus left " + left + ", the ring says a press has counted " + shown[0]);
        helper.succeed();
    }

    /** What came of one Back Kick at Mastery. */
    private record Away(boolean went, boolean firmInTheAir, boolean lay, boolean mayBeThrown, double gap, float focus, int impacts) {}

    /**
     * @param health of the one he kicks
     * @param late   Focus is pressed only when the kick has landed
     * @param second another one stands close by, whom the kick does not meet
     */
    private static Away backKick(GameTestHelper helper, boolean toTheLeft, float health, boolean late, boolean second) {
        ServerPlayer player = ready(helper, "sorcery_test_back_kick_away");
        ServerPlayerPatch patch = patchOf(helper, player);
        if (late) {
            TestPlayers.letTheEnergyKeyGo(player);
        }
        player.setPos(PLACE);
        Mob husk = tough(helper, EntityType.HUSK, 0.0, 0.0);
        husk.setPos(PLACE.add(0.0, 0.0, 1.2));
        husk.setHealth(health);
        Mob other = second ? tough(helper, EntityType.HUSK, 0.0, 0.0) : null;
        if (other != null) {
            other.setPos(PLACE.add(0.0, 0.0, -1.6));
        }
        ActionAnimation kick = SpecialClips.sideOf(SpecialMove.BACK_KICK, toTheLeft).kick().get();
        ActionAnimation away = SpecialClips.awayAfterTheBackKick(toTheLeft).get();
        SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
        boolean went = false;
        boolean firm = false;
        boolean lay = false;
        patch.preTick();
        SpecialMoves.start(patch, SpecialMove.BACK_KICK, toTheLeft);
        for (int tick = 0; tick < SpecialMoveGameTests.MORE_TICKS_THAN_ANY_MOVE; tick++) {
            patch.preTick();
            SpecialMoveGameTests.looksWhereHeTurns(patch);
            boolean isAway = plays(patch, SpecialClips.awayAfterTheBackKick(toTheLeft));
            if (isAway || plays(patch, SpecialClips.sideOf(SpecialMove.BACK_KICK, toTheLeft).kick())) {
                traveller.go(patch, isAway ? away : kick);
            }
            SpecialMoves.tick(patch);
            if (late && husk.getHealth() < health) {
                FocusCharge.setKeyHeld(player, true);
            }
            firm |= isAway && !went && SpecialProtection.cannotBeBrokenOff(player);
            went |= isAway;
            lay |= went && husk.isAlive() && Stuns.isKnockedDown(husk);
        }
        Away seen = new Away(went, firm, lay, HoldStun.mayBeThrown(husk), husk.position().subtract(player.position()).horizontalDistance(),
            SorceryPlayers.get(player).getFocus(), DivergentFist.waiting(player));
        husk.discard();
        if (other != null) {
            other.discard();
        }
        leave(player);
        return seen;
    }

    private static void floor(GameTestHelper helper, Block block) {
        BlockPos middle = BlockPos.containing(PLACE).below();
        for (BlockPos place : BlockPos.betweenClosed(middle.offset(-6, 0, -6), middle.offset(6, 0, 6))) {
            helper.getLevel().setBlockAndUpdate(place, block.defaultBlockState());
        }
    }

    /**
     * To both sides, with the key from the beginning and pressed when the kick has landed: he ends about three blocks away, a blow in the air does not
     * break him off, and the enemy has not fallen and may still be thrown.
     */
    @GameTest(template = "empty")
    public static void theBackKickCarriesHimAway(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        floor(helper, Blocks.STONE);
        for (boolean toTheLeft : new boolean[] {false, true}) {
            for (boolean late : new boolean[] {false, true}) {
                Away seen = backKick(helper, toTheLeft, 400.0F, late, false);
                if (!seen.went() || !seen.firmInTheAir() || seen.lay() || !seen.mayBeThrown() || seen.gap() < 2.5 || seen.gap() > 5.0
                        || !TestPlayers.paid(seen.focus(), late ? 3 : 2) || seen.impacts() != 0) {
                    wrong.add((toTheLeft ? "left" : "right") + ", late " + late + ": " + seen);
                }
            }
        }
        floor(helper, Blocks.AIR);
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The kick kills. With nobody else there he stays and keeps his Focus; with another one close by he goes. */
    @GameTest(template = "empty")
    public static void theBackKickThatKillsCarriesHimAwayOnlyFromSomebodyElse(GameTestHelper helper) {
        floor(helper, Blocks.STONE);
        Away alone = backKick(helper, false, 1.0F, false, false);
        Away among = backKick(helper, false, 1.0F, false, true);
        floor(helper, Blocks.AIR);
        helper.assertTrue(!alone.went() && alone.focus() > 1.0F - CLOSE && alone.impacts() == 0, "alone: " + alone);
        helper.assertTrue(among.went() && TestPlayers.paid(among.focus(), 2), "with another one: " + among);
        helper.succeed();
    }

    /** Focus pressed when the first heel is on the floor already: the ordinary kick has done its work, and the second heel still comes. */
    @GameTest(template = "empty")
    public static void pressedLateTheSecondHeelStillFalls(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_second_heel_late");
        TestPlayers.letTheEnergyKeyGo(player);
        Mob under = tough(helper, EntityType.HUSK, 0.8, 0.0);
        float[] first = {400.0F};
        int[] blows = {0};
        play(patchOf(helper, player), SpecialMove.AXE_KICK, time -> {
            if (under.getHealth() < first[0]) {
                blows[0]++;
                first[0] = under.getHealth();
                FocusCharge.setKeyHeld(player, true);
            }
        });
        float focus = SorceryPlayers.get(player).getFocus();
        int impacts = DivergentFist.waiting(player);
        leave(player, under);
        helper.assertTrue(blows[0] == 2 && impacts == 0, blows[0] + " heels, " + impacts + " late impacts");
        helper.assertTrue(TestPlayers.paid(focus, 3), "Focus left " + focus);
        helper.succeed();
    }

    /** Pressed while the palms are on their way the push still leaves one; a key held since before a Focus that was too small does nothing. */
    @GameTest(template = "empty")
    public static void onlyANewPressStrengthensAPushThatRuns(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean pressed : new boolean[] {true, false}) {
            ServerPlayer player = ready(helper, "sorcery_test_push_late");
            FocusGain.blowIsOver(player);
            float focus = pressed ? 1.0F : 0.1F;
            SorceryPlayers.get(player).setFocus(focus);
            if (pressed) {
                TestPlayers.letTheEnergyKeyGo(player);
            }
            Mob husk = tough(helper, EntityType.HUSK, 1.2, 0.0);
            double[] fastest = {0.0};
            play(patchOf(helper, player), SpecialMove.TWO_HAND_PUSH, time -> {
                FocusCharge.setKeyHeld(player, true);
                if (!pressed) {
                    // Enough from now on, but the key has been down all the time.
                    SorceryPlayers.get(player).setFocus(0.5F);
                }
                fastest[0] = Math.max(fastest[0], speed(husk));
            });
            float left = SorceryPlayers.get(player).getFocus();
            if (pressed ? fastest[0] > 0.15 || !TestPlayers.paid(left, 2) : fastest[0] < 0.3 || left < 0.5F - CLOSE) {
                wrong.add("pressed " + pressed + ": he goes " + fastest[0] + " blocks a tick, Focus left " + left);
            }
            leave(player, husk);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The one special of Base without a new part: it keeps the late second impact. */
    @GameTest(template = "empty")
    public static void theFlyingKickKeepsTheLateImpact(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_flying_kick_energy");
        Mob husk = tough(helper, EntityType.HUSK, 1.1, 0.0);
        play(patchOf(helper, player), SpecialMove.FLYING_KICK, time -> { });
        int impacts = DivergentFist.waiting(player);
        float focus = SorceryPlayers.get(player).getFocus();
        leave(player, husk);
        helper.assertTrue(impacts == 1 && TestPlayers.paid(focus, 1), impacts + " late impacts, Focus " + focus);
        helper.succeed();
    }

    /**
     * With a full gauge the last blow of a move that delivers it is the Black Flash. The energy key is held all the time, and still nothing is taken from
     * the Focus: neither echoes nor a late impact come. With the switch off it is the same: its own energy is the one strong blow after the fist.
     */
    @GameTest(template = "empty")
    public static void withAFullGaugeTheBlackFlashComesAndTheFocusStays(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (boolean off : new boolean[] {false, true}) {
            for (SpecialMove move : List.of(SpecialMove.RETURN_BLOW, SpecialMove.FLYING_KICK)) {
                ServerPlayer player = ready(helper, "sorcery_test_full_gauge");
                SorceryPlayers.get(player).setStyleStep(StyleStep.BLACK_FLASH);
                ServerPlayerPatch patch = patchOf(helper, player);
                patch.toEpicFightMode(false);
                FlashGauge.forget(player);
                SorceryPlayers.get(player).setFlow(1.0F);
                FlashGauge.tick(player);
                FlashGauge.tick(player);
                if (off) {
                    TestSwitch.STRENGTHENED.flip(player);
                }
                Mob husk = tough(helper, EntityType.HUSK, 1.2, 0.0);
                int[] blows = {0};
                int[] flashAt = {0};
                float[] health = {400.0F};
                float[] focus = {1.0F};
                int[] impacts = {0};
                boolean[] over = {false};
                play(patch, move, time -> {
                    // After the kick the series begins by itself, and its first hit has energy because the key is held.
                    over[0] |= plays(patch, SorceryStyleHits.of(FightingStyle.DIVERGENT).combo().getFirst());
                    if (over[0]) {
                        return;
                    }
                    focus[0] = SorceryPlayers.get(player).getFocus();
                    impacts[0] = DivergentFist.waiting(player);
                    blows[0] += husk.getHealth() < health[0] ? 1 : 0;
                    health[0] = husk.getHealth();
                    if (flashAt[0] == 0 && SorceryPlayers.get(player).getFlow() < 0.5F) {
                        flashAt[0] = blows[0];
                    }
                });
                boolean marked = husk.hasEffect(SorceryEffects.BLACK_FLASH_MARK);
                if (off) {
                    TestSwitch.STRENGTHENED.flip(player);
                }
                patch.toVanillaMode(false);
                FlashGauge.forget(player);
                leave(player, husk);
                int last = move == SpecialMove.RETURN_BLOW ? 3 : 1;
                if (!marked || flashAt[0] != last || impacts[0] != 0 || focus[0] < 1.0F - CLOSE) {
                    wrong.add(move.id() + ", switched off " + off + ": a Black Flash " + marked + " at blow " + flashAt[0] + " of " + blows[0] + ", " + impacts[0]
                        + " impacts wait, Focus left " + focus[0]);
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** While the picture of a Black Flash stands, the second heel hurts whom it holds and does not fell him. */
    @GameTest(template = "empty")
    public static void theSecondHeelDoesNotFellWhoeverABlackFlashHolds(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_heel_and_flash");
        Mob under = tough(helper, EntityType.HUSK, 0.8, 0.0);
        float[] health = {400.0F};
        int[] heels = {0};
        boolean[] fell = {false};
        play(patchOf(helper, player), SpecialMove.AXE_KICK, time -> {
            if (under.getHealth() < health[0]) {
                health[0] = under.getHealth();
                heels[0]++;
                under.setData(SorceryAttachments.FLASH_HOLD, FlashHold.begins(under, 5.0F));
            }
            fell[0] |= Stuns.isKnockedDown(under);
        });
        leave(player, under);
        helper.assertTrue(heels[0] == 2 && !fell[0], heels[0] + " heels, he fell " + fell[0]);
        helper.succeed();
    }

    /** A tester has switched the new parts off: every special sends the late second impact as before. */
    @GameTest(template = "empty")
    public static void switchedOffTheLateImpactIsBack(GameTestHelper helper) {
        ServerPlayer player = ready(helper, "sorcery_test_forms_off");
        Mob husk = tough(helper, EntityType.HUSK, 1.2, 0.0);
        double[] fastest = {0.0};
        TestSwitch.STRENGTHENED.flip(player);
        play(patchOf(helper, player), SpecialMove.TWO_HAND_PUSH, time -> fastest[0] = Math.max(fastest[0], speed(husk)));
        TestSwitch.STRENGTHENED.flip(player);
        int impacts = DivergentFist.waiting(player);
        float focus = SorceryPlayers.get(player).getFocus();
        leave(player, husk);
        helper.assertTrue(impacts == 1 && TestPlayers.paid(focus, 1) && fastest[0] > 0.3, impacts + " late impacts, Focus " + focus + ", he flies with " + fastest[0]);
        helper.succeed();
    }

    /**
     * A shield stops the kick and all three blows of Return Blow. With Focus both feet go through it, and so does the last of the three; only that one has
     * its energy then, and only that is paid.
     */
    @GameTest(template = "empty")
    public static void withFocusBaseGoesThroughARaisedShield(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.FLYING_KICK, SpecialMove.RETURN_BLOW)) {
            for (boolean focus : new boolean[] {true, false}) {
                FormFight fight = new FormFight(helper, "sorcery_test_form_shield", FightingStyle.DIVERGENT);
                if (!focus) {
                    TestPlayers.letTheEnergyKeyGo(fight.player);
                }
                Mob enemy = fight.with(EntityType.HUSK, 1.2, 0.0);
                // A blocked blow still pushes a mob, and the stand-in does not walk after it.
                enemy.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
                DropkickChaseGameTests.raisesAShield(helper, enemy, 1.2);
                fight.starts(move).goesOn(FormFight.TICKS, tick -> { });
                fight.isOver(move.id() + " at a shield, with Focus " + focus, focus
                    ? fight.losses.getFirst().size() == 1 && fight.impacts() == 1 && TestPlayers.paid(fight.focus(), 1)
                    : fight.losses.getFirst().isEmpty() && fight.impacts() == 0 && fight.focus() >= 1.0F - CLOSE, wrong);
                DivergentFist.forgetAfterDeath(fight.player);
            }
        }
        FormFight.done(helper, wrong);
    }

    @GameTest(template = "empty")
    public static void withNobodyThereNothingIsTaken(GameTestHelper helper) {
        List<String> wrong = new ArrayList<>();
        for (SpecialMove move : List.of(SpecialMove.TWO_HAND_PUSH, SpecialMove.AXE_KICK, SpecialMove.RETURN_BLOW, SpecialMove.BACK_KICK)) {
            ServerPlayer player = ready(helper, "sorcery_test_form_nobody");
            play(patchOf(helper, player), move, time -> { });
            if (SorceryPlayers.get(player).getFocus() < 1.0F - CLOSE || DivergentFist.waiting(player) != 0) {
                wrong.add(move.id() + ": Focus " + SorceryPlayers.get(player).getFocus());
            }
            leave(player);
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /** The Moves page of the book shows what becomes something else with Focus, by the forms themselves: each has a name there, and nothing else has one. */
    @GameTest(template = "empty")
    public static void whateverChangesWithFocusHasItsNameInTheBook(GameTestHelper helper) throws IOException {
        JsonObject lang;
        try (InputStream file = StrengthenedGameTests.class.getResourceAsStream("/assets/epicfight_sorcery/lang/en_us.json");
             Reader reader = new InputStreamReader(file, StandardCharsets.UTF_8)) {
            lang = JsonParser.parseReader(reader).getAsJsonObject();
        }
        List<String> wrong = new ArrayList<>();
        for (FightingStyle style : FightingStyle.values()) {
            for (GuideMove move : GuideMove.of(style, StyleStep.BLACK_FLASH, SorceryConfig.SPECIAL::breaksBlock)) {
                boolean changes = !move.isHit() && Strengthened.changes(move.special());
                for (String key : List.of(move.line().focusNameKey(), move.line().focusShortKey(), move.line().focusDescriptionKey())) {
                    if (lang.has(key) != changes) {
                        wrong.add(key + (changes ? " is missing" : " is for a move that stays the same"));
                    }
                }
            }
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }
}
