package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFist;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.guard.SorcererSkills;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopSet;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.command.MenuAnswerPayload;
import com.sorcery.epicfightsorcery.core.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.core.config.BalanceProfile;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.dev.testui.KeptSwitches;
import com.sorcery.epicfightsorcery.dev.testui.RestsOffForTest;
import com.sorcery.epicfightsorcery.dev.testui.RunLengths;
import com.sorcery.epicfightsorcery.dev.testui.TestDial;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelSources;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.dev.testui.TestUi;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.skills.SkillKey;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.ServerOpList;
import net.minecraft.server.players.ServerOpListEntry;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.food.FoodConstants;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * GameTests of the test UI. They run inside the real dedicated server of the "server-start"
 * check, like the ones in {@link SorceryGameTests}, which explains how such a test works.
 * <p>
 * They prove what a unit test cannot: that the panel's rows can be built from a real player in
 * a running server, with the loaded config and Epic Fight's own player object, and that the
 * debug mode switch is kept on the player. They do not prove how the panel looks, that it can
 * be dragged or that its place is kept; those need a game window and are the author's check.
 */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "testuigametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class TestUiGameTests {
    /** These are no marks for the test: they write what he has in his save, and other switches change with them ({@code SkillTreeGameTests}, {@code AncientVowGameTests}). */
    private static final Set<TestSwitch> WRITE_HIS_PROGRESS = EnumSet.of(TestSwitch.WHOLE_TREE, TestSwitch.STILL_CORE, TestSwitch.ASH_AND_BLOOD, TestSwitch.WEIGHTLESSNESS,
        TestSwitch.BLIND_SIGHT, TestSwitch.OVERTIME, TestSwitch.CRUSHING_TIDE);

    private TestUiGameTests() {
    }

    private static List<String> titles(TestPanel.Snapshot snapshot) {
        List<String> titles = new ArrayList<>();
        for (TestPanel.Section section : snapshot.sections()) {
            titles.add(section.title());
        }
        return titles;
    }

    private static String value(TestPanel.Snapshot snapshot, String title, String label) {
        for (TestPanel.Section section : snapshot.sections()) {
            if (section.title().equals(title)) {
                for (TestPanel.Row row : section.rows()) {
                    if (row.label().equals(label)) {
                        return row.value();
                    }
                }
            }
        }
        return null;
    }

    /**
     * The switches of the test menu: each starts off, what the server sends says which one is
     * on, and it goes off again. When debug mode goes off, all of them are as usual again.
     */
    @GameTest(template = "empty")
    public static void everyTestSwitchGoesOnAndOffAndTheClientHearsOfIt(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-switches");
        for (TestSwitch each : TestSwitch.values()) {
            helper.assertTrue(!each.isChanged(player), each + " is not as usual for a player who never pressed it");
        }
        List<TestSwitch> marks = Arrays.stream(TestSwitch.values()).filter(each -> !WRITE_HIS_PROGRESS.contains(each)).toList();
        TestPanel.Snapshot usual = TestPanelSources.snapshot(player);
        for (TestSwitch each : marks) {
            boolean was = each.isOn(player);
            helper.assertTrue(each.flip(player) != was && each.isChanged(player), each + " did not go the other way");
            TestPanel.Snapshot sent = TestPanelSources.snapshot(player);
            for (TestSwitch other : marks) {
                helper.assertTrue(other.isOnIn(sent) == (other.isOnIn(usual) != (other == each)), "with " + each + " pressed the client is told a wrong state of " + other);
            }
            helper.assertTrue(each.flip(player) == was && !each.isChanged(player), each + " did not come back");
        }
        // One tool of the tester and one part of the game: both are as usual again.
        TestSwitch.VOICES.flip(player);
        TestSwitch.OUTBURST.flip(player);
        TestUi.setOn(player, false);
        helper.assertTrue(!TestSwitch.VOICES.isOn(player) && TestSwitch.OUTBURST.isOn(player), "a switch stays as pressed when debug mode goes off");
        helper.succeed();
    }

    /**
     * "No cooldowns" holds for the dash and the dodges too (the author, playing: the setting "does not reach the dashes").
     * With the switch on, a dash and a dodge that are used up are back as soon as the move itself is over, and not before;
     * while the second move of the Trickster's pair may still follow, his dodge is not given back; with the switch off
     * nothing comes back by itself.
     */
    @GameTest(template = "empty")
    public static void withoutCooldownsTheDashAndTheDodgesAreBackAtOnce(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-no-rests");
        long now = player.level().getGameTime();
        DefenseState state = player.getData(SorceryAttachments.DEFENSE_STATE);
        if (SpecialCooldowns.isOffForTest(player)) {
            SpecialCooldowns.toggleForTest(player);
        }
        // A dodge and a dash that ended a tick ago and rest for five seconds.
        state.begins(now - 10, Long.MIN_VALUE);
        state.usesDodgeUp(now - 1, 5.0F);
        state.usesDashUp(now - 1, 5.0F);
        helper.assertTrue(state.missing(now) == 1 && !state.mayDash(now), "the dodge and the dash were not used up");
        helper.assertTrue(!RestsOffForTest.givesBack(player) && state.missing(now) == 1 && !state.mayDash(now),
            "with the switch off a dodge or the dash came back by itself");

        SpecialCooldowns.toggleForTest(player);
        helper.assertTrue(TestSwitch.NO_COOLDOWNS.isOn(player), "the switch is not on");
        helper.assertTrue(RestsOffForTest.givesBack(player) && state.missing(now) == 0 && state.mayDash(now),
            "with No cooldowns on, " + state.missing(now) + " dodge is missing and the dash is " + (state.mayDash(now) ? "there" : "resting"));
        helper.assertTrue(!RestsOffForTest.givesBack(player), "something came back although nothing was missing");

        // Still in the move: its rest begins in five ticks.
        state.begins(now, Long.MIN_VALUE);
        state.usesDodgeUp(now + 5, 5.0F);
        state.usesDashUp(now + 5, 5.0F);
        helper.assertTrue(!RestsOffForTest.givesBack(player) && state.missing(now) == 1 && !state.mayDash(now), "a dodge came back in the middle of the dodge");
        state.comesBack(true, true);

        // The first move of a pair is over, and the second may follow for ten more ticks.
        state.begins(now - 10, now + 10);
        state.usesDodgeUp(now - 1, 5.0F);
        helper.assertTrue(state.maySecond(now) && !RestsOffForTest.givesBack(player) && state.missing(now) == 1,
            "the dodge came back while the second move of the pair may still follow");
        state.comesBack(true, true);
        SpecialCooldowns.toggleForTest(player);
        helper.succeed();
    }

    /**
     * What a tester switched is his again when he is back in the world. The server's memory of a switch is gone with his
     * entity, as here; the list of what was switched is saved with him.
     */
    @GameTest(template = "empty")
    public static void whoComesBackHasTheSwitchesHeLeftWith(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-kept-switches");
        TestUi.setOn(player, true);
        TestUi.resetSwitches(player);
        TestSwitch.ZONE.flip(player);
        TestSwitch.NO_COOLDOWNS.flip(player);
        SpecialForms.Cell form = new SpecialForms.Cell(SpecialMove.SLIDE, SpecialCard.Form.WITH_FOCUS);
        SpecialForms.flip(player, form);
        KeptSwitches.remember(player);
        SpecialForms.allBack(player);
        // As for a new entity: what the features keep in memory is not there.
        player.removeData(SorceryAttachments.NO_ZONE_FOR_TEST);
        player.removeData(SorceryAttachments.NO_COOLDOWNS_FOR_TEST);
        helper.assertTrue(!TestSwitch.ZONE.isChanged(player) && !TestSwitch.NO_COOLDOWNS.isChanged(player), "the memory of the switches was not taken away");
        KeptSwitches.giveBack(player);
        helper.assertTrue(TestSwitch.ZONE.isChanged(player) && TestSwitch.NO_COOLDOWNS.isOn(player),
            "back in the world the Zone is " + (TestSwitch.ZONE.isOn(player) ? "on" : "off") + " and the cooldowns are " + (TestSwitch.NO_COOLDOWNS.isOn(player) ? "off" : "on"));
        helper.assertTrue(SpecialForms.wordsOff(player).equals(List.of(form.word())), "of the forms switched off he has back " + SpecialForms.wordsOff(player));
        // One that came through by itself is not pressed a second time.
        KeptSwitches.giveBack(player);
        helper.assertTrue(TestSwitch.ZONE.isChanged(player) && TestSwitch.NO_COOLDOWNS.isOn(player), "a switch that was still his went back");
        // A reset is kept too: nothing follows him into the next world.
        TestUi.resetSwitches(player);
        helper.assertTrue(!player.hasData(SorceryAttachments.TEST_SWITCHES), "after a reset the list of his switches is still written down");
        KeptSwitches.giveBack(player);
        helper.assertTrue(!TestSwitch.ZONE.isChanged(player) && !TestSwitch.NO_COOLDOWNS.isChanged(player), "after a reset a switch came back");
        helper.assertTrue(SpecialForms.wordsOff(player).isEmpty(), "after a reset a form of a special is still switched off");
        // And one he switches back by hand leaves nothing written either.
        TestSwitch.ZONE.flip(player);
        KeptSwitches.remember(player);
        TestSwitch.ZONE.flip(player);
        KeptSwitches.remember(player);
        helper.assertTrue(!player.hasData(SorceryAttachments.TEST_SWITCHES), "with every switch as usual a list is still written down");
        TestUi.setOn(player, false);
        helper.succeed();
    }

    /**
     * The meters that never run out, on a real player: whatever takes from them, they are full again a
     * tick later, a deadly blow does not kill, and once they are off they stay as they are.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void anEndlessMeterIsFullAgainInTheNextTickUntilItIsSwitchedOff(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        data.awaken();
        TestUi.setOn(player, true);
        TestSwitch.ENDLESS.forEach(each -> each.flip(player));
        empty(player, data, patch);
        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            helper.assertTrue(data.getFocus() == 1.0F, "the Focus is " + data.getFocus());
            helper.assertTrue(data.getCursedEnergy() == SorceryConfig.ceTuning().capacity(), "the cursed energy is " + data.getCursedEnergy());
            helper.assertTrue(patch.getStamina() == patch.getMaxStamina(), "the stamina is " + patch.getStamina());
            helper.assertTrue(player.getHealth() == player.getMaxHealth(), "the health is " + player.getHealth());
            FoodData food = player.getFoodData();
            helper.assertTrue(food.getFoodLevel() == FoodConstants.MAX_FOOD && food.getSaturationLevel() == FoodConstants.MAX_SATURATION,
                "the hunger bar is " + food.getFoodLevel() + ", the saturation " + food.getSaturationLevel());

            player.hurt(player.damageSources().generic(), 1000.0F);
            helper.assertTrue(player.isAlive() && player.getHealth() == player.getMaxHealth(), "a deadly blow left " + player.getHealth() + " health");

            TestUi.setOn(player, false);
            empty(player, data, patch);
            helper.runAfterDelay(3, () -> {
                helper.assertTrue(data.getFocus() < 0.5F && data.getCursedEnergy() < SorceryConfig.ceTuning().capacity() / 2.0F
                    && player.getHealth() < player.getMaxHealth() && player.getFoodData().getFoodLevel() < FoodConstants.MAX_FOOD, "with test mode off a meter is still filled");
                helper.succeed();
            });
        });
    }

    /** A tester with endless energy who blocks with the skill key: no block takes stamina, and a moment later his energy is full again. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void withEndlessEnergyNoBlockTakesStamina(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        SorceryData data = SorceryPlayers.get(player);
        ServerPlayerPatch patch = CeGuardGameTests.patchOf(helper, player);
        data.awaken();
        SorcererSkills.settle(player);
        TestUi.setOn(player, true);
        TestSwitch.ENDLESS_ENERGY.flip(player);
        helper.runAfterDelay(RealEventGameTests.SPAWN_PROTECTION_TICKS, () -> {
            CeGuardGameTests.raiseGuard(helper, player);
            player.getData(SorceryAttachments.PARRY_TIMER).raised(player.level().getGameTime() - 100, 0, true);
            SkillKey.setHeld(player, true);
            Mob zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
            Vec3 ahead = player.position().add(player.getLookAngle().multiply(1.0, 0.0, 1.0).normalize());
            zombie.moveTo(ahead.x, ahead.y, ahead.z);
            patch.setStamina(patch.getMaxStamina());
            float full = SorceryConfig.ceTuning().capacity();
            boolean stopped = !patch.tryHurt(player.damageSources().mobAttack(zombie), 3.0F).resultType.dealtDamage();
            float energy = data.getCursedEnergy();
            float stamina = patch.getStamina();
            zombie.discard();
            helper.assertTrue(stopped && energy < full && stamina == patch.getMaxStamina(), "stopped " + stopped + ", energy " + energy + ", stamina " + stamina);
            helper.runAfterDelay(2, () -> {
                helper.assertTrue(data.getCursedEnergy() == full, "the energy is not full again: " + data.getCursedEnergy());
                TestUi.setOn(player, false);
                helper.succeed();
            });
        });
    }

    /** The dash is as long as the hit out of a run, as short as before or both are short: the settings take each, and the reset gives the first one back. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void theDashAndTheRunHitCanBeEquallyLong(GameTestHelper helper) {
        Map<ModConfigSpec.ConfigValue<?>, Object> before = new LinkedHashMap<>();
        SorceryConfig.all().forEach(each -> before.put(each, each.get()));
        List<String> wrong = new ArrayList<>();
        try {
            TestDial.setAllUsual();
            for (RunLengths each : RunLengths.values()) {
                each.put();
                if (RunLengths.now().filter(each::equals).isEmpty() || TestDial.areAllUsual() != (each == RunLengths.USUAL)) {
                    wrong.add(each + " was written, and it is " + RunLengths.now());
                }
                for (FightingStyle style : FightingStyle.values()) {
                    double dash = SorceryConfig.STYLE.defense(style).blocks(DefenseMove.DASH);
                    double hit = SorceryConfig.STYLE.sprintOf(style).blocks().get();
                    if ((each != RunLengths.OLD_DASH || style == FightingStyle.BRACED) && Math.abs(dash - hit) > 1.0E-3) {
                        wrong.add(each + ", " + style.id() + ": the dash goes " + dash + " and the hit " + hit);
                    }
                }
            }
            TestDial.setAllUsual();
            if (RunLengths.now().filter(RunLengths.USUAL::equals).isEmpty()) {
                wrong.add("after a reset it is " + RunLengths.now());
            }
        } finally {
            before.forEach(TestUiGameTests::putBack);
            SorceryConfig.SPEC.save();
        }
        helper.assertTrue(wrong.isEmpty(), String.join("; ", wrong));
        helper.succeed();
    }

    /**
     * The numbers of the tab "Config": each can be set to both ends, the settings behind it take that, and it comes back; what is
     * changed stands in the text to hand on, and "usual" gives everything back.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void everyNumberOfTheTestMenuIsSetAndGivenBack(GameTestHelper helper) {
        // The settings are the whole server's, so they are as they were before another test sees them.
        Map<ModConfigSpec.ConfigValue<?>, Object> before = new LinkedHashMap<>();
        SorceryConfig.all().forEach(each -> before.put(each, each.get()));
        CommandSourceStack source = helper.getLevel().getServer().createCommandSourceStack().withSuppressedOutput();
        Commands commands = helper.getLevel().getServer().getCommands();
        try {
            TestDial.setAllUsual();
            helper.assertTrue(TestDial.areAllUsual(), "after a reset something is not as usual");
            for (TestDial each : TestDial.values()) {
                helper.assertTrue(each.isUsual() && Math.abs(each.number() - each.usual()) < 1.0E-4, each + " is " + each.number() + ", usual " + each.usual());
                for (double end : new double[] {each.min(), each.max()}) {
                    // Without the file: the game reads it again a moment after each time it was written.
                    each.put(end);
                    helper.assertTrue(Math.abs(each.number() - end) < 1.0E-3 && each.isUsual() == Math.abs(end - each.usual()) < 1.0E-3, each + " was set to " + end + " and is " + each.number());
                    for (ModConfigSpec.DoubleValue setting : each.settings()) {
                        helper.assertTrue(setting.getSpec().test(setting.get()),
                            SorceryConfig.keyOf(setting) + " does not take " + setting.get() + ", for " + each + " at " + end);
                    }
                }
                String changed = TestDial.changed(FightingStyle.DIVERGENT);
                helper.assertTrue(changed.contains(each.shownName()) && changed.contains(SorceryConfig.keyOf(each.settings().getFirst())), "the text to hand on is: " + changed);
                each.put(each.usual());
                helper.assertTrue(TestDial.areAllUsual(), each + " was put back and something is not as usual");
            }
            commands.performPrefixedCommand(source, "sorcery test set rest 1.5");
            helper.assertTrue(Math.abs(TestDial.DODGE_REST.number() - 1.5) < 1.0E-3, "typed as 1.5 the rest is " + TestDial.DODGE_REST.number());
            commands.performPrefixedCommand(source, "sorcery test set rest " + TestDial.USUAL);
            helper.assertTrue(TestDial.areAllUsual(), "the typed word gave nothing back");
        } finally {
            before.forEach(TestUiGameTests::putBack);
            SorceryConfig.SPEC.save();
        }
        helper.succeed();
    }

    @SuppressWarnings("unchecked")
    private static <T> void putBack(ModConfigSpec.ConfigValue<T> setting, Object value) {
        setting.set((T) value);
    }

    /**
     * The buttons of the test menu, as a client sends them: each does what its command does and writes
     * nothing into the chat, a line that fails tells the menu why, and without operator rights nothing happens.
     */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH)
    public static void aButtonOfTheTestMenuWritesNothingIntoTheChat(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        // Not PlayerList.op: it gives the level of the server's settings, and the test server's is 0.
        ServerOpList operators = helper.getLevel().getServer().getPlayerList().getOps();
        operators.add(new ServerOpListEntry(player.getGameProfile(), Commands.LEVEL_GAMEMASTERS, false));
        helper.assertTrue(player.hasPermissions(Commands.LEVEL_GAMEMASTERS), "the player of the test did not become an operator");
        TestPlayers.forgetReceived(player);
        try {
            TestPlayers.sendFromClient(player, new MenuCommandPayload("path sorcerer"));
            for (TestSwitch each : TestSwitch.values()) {
                boolean was = each.isOn(player);
                TestPlayers.sendFromClient(player, new MenuCommandPayload("test " + each.word()));
                helper.assertTrue(TestUi.isOn(player) && each.isOn(player) != was, "the button for " + each + " did not switch it");
            }
            TestPlayers.sendFromClient(player, new MenuCommandPayload("stage echo"));
            TestPlayers.sendFromClient(player, new MenuCommandPayload("style brawler"));
            // For the whole server, so the one the settings begin with comes last, before another test sees it.
            for (HitStopSet set : List.of(HitStopSet.SHORT, HitStopSet.LONG, HitStopSet.START)) {
                TestPlayers.sendFromClient(player, new MenuCommandPayload("test freeze " + set.word()));
                helper.assertTrue(SorceryConfig.HIT_STOP.hitStopSet().filter(set::equals).isPresent()
                    && Math.abs(SorceryConfig.HIT_STOP.impactSeconds(SpecialHit.SLIDE_KICK) - set.seconds(HitKind.HEAVY)) < 0.001, "the freeze is not " + set);
            }
            for (BalanceProfile profile : List.of(BalanceProfile.CANON, BalanceProfile.BALANCED)) {
                TestPlayers.sendFromClient(player, new MenuCommandPayload("config profile " + profile.id()));
                helper.assertTrue(SorceryConfig.BALANCE.profile() == profile, "the button did not put the world on the profile " + profile.id());
            }
            // For the whole server too, and back again.
            for (double times : new double[] {2.0, 0.5, TestDial.DODGE_REST.usual()}) {
                TestPlayers.sendFromClient(player, new MenuCommandPayload("test set " + TestDial.DODGE_REST.word() + " " + times));
                float usual = SorceryConfig.STYLE.defense(FightingStyle.BRACED).dodgeRestSeconds();
                helper.assertTrue(Math.abs(SorceryConfig.STYLE.restSeconds(FightingStyle.BRACED, DefenseMove.LEFT) - usual * times) < 0.001, "the rest is not " + times + " times as long");
            }
            SorceryData data = SorceryPlayers.get(player);
            helper.assertTrue(data.isSorcerer() && data.getStyleStep() == StyleStep.ECHO, "a button did not do what its command does");
            for (MenuAnswerPayload answer : TestPlayers.received(player, MenuAnswerPayload.class)) {
                helper.assertTrue(answer.problem().isEmpty(), "a button that worked says: " + answer.problem());
            }
            assertNothingInTheChat(helper, player);

            TestPlayers.forgetReceived(player);
            TestPlayers.sendFromClient(player, new MenuCommandPayload("style nobody"));
            List<MenuAnswerPayload> answers = TestPlayers.received(player, MenuAnswerPayload.class);
            helper.assertTrue(answers.size() == 1 && answers.getFirst().problem().contains("nobody"), "the menu is not told what went wrong: " + answers);
            assertNothingInTheChat(helper, player);

            operators.remove(player.getGameProfile());
            TestPlayers.sendFromClient(player, new MenuCommandPayload("test off"));
            helper.assertTrue(TestUi.isOn(player), "a player without operator rights pressed a button of the test menu");
            assertNothingInTheChat(helper, player);
        } finally {
            operators.remove(player.getGameProfile());
        }
        helper.succeed();
    }

    private static void assertNothingInTheChat(GameTestHelper helper, ServerPlayer player) {
        for (ClientboundSystemChatPacket line : TestPlayers.receivedFromTheGame(player, ClientboundSystemChatPacket.class)) {
            // An overlay is the line above the hotbar, not the chat.
            helper.assertTrue(line.overlay(), "the chat says: " + line.content().getString());
        }
    }

    private static void empty(ServerPlayer player, SorceryData data, ServerPlayerPatch patch) {
        data.setFocus(0.0F);
        data.setCursedEnergy(0.0F);
        patch.setStamina(0.0F);
        player.setHealth(1.0F);
        player.getFoodData().setFoodLevel(1);
        player.getFoodData().setSaturation(0.0F);
    }

    /**
     * The panel's rows for a real player: a Human gets the groups that apply to everyone, a
     * Sorcerer also the cursed energy groups, and the values are the player's own.
     */
    @GameTest(template = "empty")
    public static void thePanelShowsTheValuesTheModTracksForAPlayer(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-panel");
        SorceryData data = SorceryPlayers.get(player);

        TestPanel.Snapshot human = TestPanelSources.snapshot(player);
        helper.assertTrue(human.on(), "a built panel is not marked as on");
        List<String> humanTitles = titles(human);
        helper.assertTrue(humanTitles.contains("Player") && humanTitles.contains("Epic Fight") && humanTitles.contains("Last hit"),
            "a Human's panel lacks a group everyone has: " + humanTitles);
        helper.assertTrue(!humanTitles.contains("Cursed energy") && !humanTitles.contains("Hidden meters"),
            "a Human's panel has cursed energy groups: " + humanTitles);
        helper.assertTrue("none yet".equals(value(human, "Last hit", "Hit")), "a player who never hit anything has a last hit");
        helper.assertTrue("none yet".equals(value(human, "Last hit", "Hit taken")), "a player who was never hit has a last hit taken");
        helper.assertTrue(value(human, "Player", "Fights count here") != null, "the panel does not say whether fights count for this player");
        helper.assertTrue(value(human, "Last hit", "Chat line per hit") == null, "the panel still has the switch of the removed chat lines");
        helper.assertTrue(!humanTitles.contains("Test panel"), "a source of the panel failed; see the server log");

        data.awaken();
        data.setCursedEnergy(42.0F);
        data.setFocus(0.5F);
        TestPanel.Snapshot sorcerer = TestPanelSources.snapshot(player);
        List<String> titles = titles(sorcerer);
        for (String expected : List.of("Player", "Cursed energy", "Focus", "Last hit", "Epic Fight", "Guard", "Hidden meters")) {
            helper.assertTrue(titles.contains(expected), "a Sorcerer's panel lacks the group " + expected + ": " + titles);
        }
        helper.assertTrue(!titles.contains("Test panel"), "a source of the panel failed; see the server log");
        String ce = value(sorcerer, "Cursed energy", "CE");
        helper.assertTrue(ce != null && ce.startsWith("42.0 / "), "the CE row does not show the player's cursed energy: " + ce);
        helper.assertTrue("50%".equals(value(sorcerer, "Focus", "Focus")), "the Focus row does not show the player's Focus");
        String profile = value(sorcerer, "Cursed energy", "Balance profile");
        helper.assertTrue(profile != null && profile.startsWith(SorceryConfig.BALANCE.profile().id() + ":"), "the panel does not name the balance profile in use: " + profile);
        String atLag = value(sorcerer, "Cursed energy", "Fist at this step");
        data.setStyleStep(StyleStep.BLACK_FLASH);
        String atTheTop = value(TestPanelSources.snapshot(player), "Cursed energy", "Fist at this step");
        helper.assertTrue(atLag != null && atTheTop != null && atLag.startsWith("x") && !atLag.equals(atTheTop), "the fist of the step does not grow on the panel: " + atLag + ", " + atTheTop);
        helper.assertTrue(value(sorcerer, "Epic Fight", "Max stamina") != null, "the panel does not show the most stamina the player can have");
        helper.assertTrue("no".equals(value(sorcerer, "Cursed energy", "In combat")), "a player who fights nobody is shown in combat");
        helper.assertTrue(sorcerer.rowCount() >= 20, "the panel has only " + sorcerer.rowCount() + " rows");

        data.reset();
        helper.succeed();
    }

    /**
     * The groups this work adds from its own packages: the Focus's hold time, the second impacts
     * of Divergent Fist and the fighting style. The values are read after a real second impact.
     */
    @GameTest(template = "empty")
    public static void thePanelShowsDivergentFistAndTheFightingStyle(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-panel-fist");
        SorceryData data = SorceryPlayers.get(player);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));

        TestPanel.Snapshot human = TestPanelSources.snapshot(player);
        helper.assertTrue(!titles(human).contains("Divergent Fist") && !titles(human).contains("Fighting style"),
            "a Human's panel has the groups of a Sorcerer's fists: " + titles(human));

        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        data.setCursedEnergy(SorceryConfig.ceTuning().capacity());
        data.setFocus(1.0F);
        TestPanel.Snapshot before = TestPanelSources.snapshot(player);
        helper.assertTrue(!titles(before).contains("Test panel"), "a source of the panel failed; see the server log");
        helper.assertTrue(value(before, "Focus", "Focus holds for") != null, "the Focus group does not say how long the Focus holds");
        helper.assertTrue("none".equals(value(before, "Divergent Fist", "Impacts on their way")), "an impact is on its way before any punch");
        helper.assertTrue("none yet".equals(value(before, "Divergent Fist", "Last impact")), "there is a last impact before any punch");
        String price = value(before, "Divergent Fist", "Energy of one cell");
        helper.assertTrue(price != null, "the Divergent Fist group does not show what a cell of the Focus is worth");
        // The step and the way to the next one have a group of their own (combat/fist/StyleLadder).
        String step = value(before, "Style ladder", "Step");
        helper.assertTrue(step != null && step.startsWith("lag, "), "the Style ladder group does not show the step a new Sorcerer is on: " + step);
        String next = value(before, "Style ladder", "Next step");
        helper.assertTrue(next != null && next.startsWith("echo: 0 of "), "the kills toward Echo do not start at 0: " + next);
        helper.assertTrue(value(before, "Style ladder", "Combat minutes here") != null, "the Style ladder group does not show the combat minutes");
        helper.assertTrue(value(before, "Style ladder", "Clean fights now") != null, "the Style ladder group does not show the clean fights");
        helper.assertTrue(data.getFightingStyle().shownName().equals(value(before, "Fighting style", "Style")),
            "the Fighting style group does not show the player's style");
        helper.assertTrue("none yet".equals(value(before, "Fighting style", "Last time it landed")), "a combo's last hit landed before any punch");

        // A fist hit with a full Focus puts one impact on its way.
        FocusCharge.spendOnHit(player, zombie, ItemStack.EMPTY);
        DivergentFist.landed(player, zombie, 1.0F);
        String waiting = value(TestPanelSources.snapshot(player), "Divergent Fist", "Impacts on their way");
        helper.assertTrue(waiting != null && waiting.startsWith("1, next in "), "the panel does not show the impact that is on its way: " + waiting);

        // Delivered: nothing waits, and the last impact is on the panel.
        long due = player.level().getGameTime() + DivergentFistRules.delayTicks(SorceryConfig.divergentTuning());
        helper.assertTrue(DivergentFist.runDue(player, due) == 1, "the second impact was not delivered");
        TestPanel.Snapshot after = TestPanelSources.snapshot(player);
        helper.assertTrue("none".equals(value(after, "Divergent Fist", "Impacts on their way")), "a delivered impact is still shown as on its way");
        String last = value(after, "Divergent Fist", "Last impact");
        helper.assertTrue(last != null && !"none yet".equals(last), "the panel does not show the last impact");

        zombie.discard();
        data.reset();
        helper.succeed();
    }

    /** A feature adds its own group with one registration, and a source that throws costs only its own group. */
    @GameTest(template = "empty")
    public static void aFeatureAddsItsOwnGroupAndABrokenOneDoesNotBreakThePanel(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-panel-sources");
        int before = TestPanelSources.count();
        // The two sources stay registered for the rest of this server run; they only answer for this stand-in player.
        TestPanelSources.register((who, panel) -> {
            if (who == player) {
                panel.section("From a test").row("Answer", "42");
            }
        });
        TestPanelSources.register((who, panel) -> {
            if (who == player) {
                throw new IllegalStateException("thrown on purpose by a GameTest of the test panel");
            }
        });
        helper.assertTrue(TestPanelSources.count() == before + 2, "the sources were not registered");

        TestPanel.Snapshot snapshot = TestPanelSources.snapshot(player);
        helper.assertTrue("42".equals(value(snapshot, "From a test", "Answer")), "the group a feature registered is not on the panel");
        helper.assertTrue(titles(snapshot).contains("Player"), "a broken source took the other groups with it");
        String failed = value(snapshot, "Test panel", "Sources that failed");
        helper.assertTrue(failed != null && failed.startsWith("1 "), "the panel does not say that one source failed: " + failed);
        helper.succeed();
    }

    /**
     * Debug mode starts on in this run, which is not a built jar, and the switch is kept on the
     * player. The stand-in player is no operator; in a run that is not a built jar the panel is
     * shown all the same, and switching debug mode off hides it.
     */
    @GameTest(template = "empty")
    public static void debugModeIsOneSwitchKeptOnThePlayer(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-debug-mode");
        player.removeData(com.sorcery.epicfightsorcery.registry.SorceryAttachments.DEBUG_MODE);
        helper.assertTrue(TestUi.isOn(player), "debug mode does not start on in the development run");
        TestUi.setOn(player, false);
        helper.assertTrue(!TestUi.isOn(player), "debug mode did not switch off");
        TestUi.setOn(player, true);
        helper.assertTrue(TestUi.isOn(player), "debug mode did not switch on again");
        helper.assertTrue(TestUi.shows(player), "in a run that is not a built jar the panel needs no operator rights");
        TestUi.setOn(player, false);
        helper.assertTrue(!TestUi.shows(player), "the panel is shown with debug mode off");
        player.removeData(com.sorcery.epicfightsorcery.registry.SorceryAttachments.DEBUG_MODE);
        helper.succeed();
    }

    /**
     * The fight log is for a player with debug mode on and for nobody else: with it on, a
     * second impact adds a line to the screen and to the file; with it off, the same impact
     * adds nothing anywhere. The stand-in player's connection swallows the packet, so the test
     * reads the log's own count of lines sent.
     */
    @GameTest(template = "empty")
    public static void theFightLogIsOnlyForAPlayerWithDebugMode(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.standIn(helper, "sorcery-test-fight-log");
        SorceryData data = SorceryPlayers.get(player);
        data.awaken();
        data.setStyleStep(StyleStep.LAG);
        Zombie zombie = helper.spawn(EntityType.ZOMBIE, new BlockPos(1, 1, 1));
        java.nio.file.Path file = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("logs").resolve(FightLog.FILE_NAME);

        TestUi.setOn(player, true);
        helper.assertTrue(FightLog.reaches(player), "the fight log does not reach a player with debug mode on");
        int before = FightLog.shownCount();
        DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        helper.assertTrue(FightLog.shownCount() == before + 1, "a second impact did not add one line to the fight log");
        helper.assertTrue(FightLog.lastShown().startsWith("Second impact"), "the line is not about the second impact: " + FightLog.lastShown());
        helper.assertTrue(FightLog.lastShown().contains(zombie.getName().getString()), "the line does not name the target: " + FightLog.lastShown());
        long sizeWithDebug = size(file);
        helper.assertTrue(sizeWithDebug > 0L, "the fight log's file was not written: " + file);

        TestUi.setOn(player, false);
        helper.assertTrue(!FightLog.reaches(player), "the fight log reaches a player with debug mode off");
        before = FightLog.shownCount();
        zombie.setHealth(zombie.getMaxHealth());
        DivergentFist.strike(player, zombie, StyleStep.LAG, 1.0F);
        FightLog.add(player, "a line nobody may get", "");
        FightLog.note(player, "a note nobody may get");
        helper.assertTrue(FightLog.shownCount() == before, "a player with debug mode off was sent a line of the fight log");
        helper.assertTrue(size(file) == sizeWithDebug, "the fight log's file grew for a player with debug mode off");

        player.removeData(com.sorcery.epicfightsorcery.registry.SorceryAttachments.DEBUG_MODE);
        data.reset();
        helper.succeed();
    }

    /** The size of a file in bytes, 0 when it does not exist or cannot be read. */
    private static long size(java.nio.file.Path file) {
        try {
            return java.nio.file.Files.exists(file) ? java.nio.file.Files.size(file) : 0L;
        } catch (java.io.IOException e) {
            return 0L;
        }
    }
}
