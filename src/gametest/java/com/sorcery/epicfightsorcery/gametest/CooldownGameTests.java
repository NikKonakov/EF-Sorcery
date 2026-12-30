package com.sorcery.epicfightsorcery.gametest;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldowns;
import com.sorcery.epicfightsorcery.combat.cooldown.CooldownsPayload;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldowns;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.dev.testui.RestsOffForTest;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.OutburstForm;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/** GameTests of the one list of everything that rests ({@code combat/cooldown/Cooldown}): "No cooldowns" holds for all of it, and the player's own client knows of it. */
@GameTestHolder(EpicFightSorcery.MOD_ID)
// Without this line NeoForge would look for the structure "cooldowngametests.empty" instead of "empty".
@PrefixGameTestTemplate(false)
public final class CooldownGameTests {
    private CooldownGameTests() {}

    /** Those with an icon: only the server counts them. */
    private static final Set<Cooldown> TOLD = EnumSet.of(Cooldown.OUTBURST, Cooldown.BREAK_FREE, Cooldown.CURSED_SPRINT, Cooldown.BORROWED_TIME,
        Cooldown.WARDING_RING, Cooldown.ENERGY_SURGE, Cooldown.CURSED_PRESENCE, Cooldown.CURSED_SHROUD, Cooldown.AFTERIMAGE_FEINT);

    /** Lets everything on the list rest. A new one needs a line here, or the tests below say that it is ready. */
    private static void usesEverything(ServerPlayer player) {
        long now = player.level().getGameTime();
        DefenseState state = player.getData(SorceryAttachments.DEFENSE_STATE);
        SpecialCooldowns.begins(player, SpecialCooldown.MOVES.iterator().next());
        state.begins(now - 10, Long.MIN_VALUE);
        state.usesDodgeUp(now - 1, 5.0F);
        state.usesDashUp(now - 1, 5.0F);
        state.zoneBegins(now, 200, Optional.of(OutburstForm.OUTBURST));
        player.setData(SorceryAttachments.BROKE_FREE_AT, now);
        player.getData(SorceryAttachments.CURSED_RUN).end(160);
        player.setData(SorceryAttachments.BORROWED_AT, now);
        player.setData(SorceryAttachments.RING_DRAWN_AT, now);
        player.setData(SorceryAttachments.SURGED_AT, now);
        player.setData(SorceryAttachments.PRESENCE_AT, now);
        player.setData(SorceryAttachments.SHROUDED_AT, now);
        player.setData(SorceryAttachments.FEINTED_AT, now);
    }

    private static void leave(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        for (Cooldown cooldown : Cooldown.values()) {
            cooldown.end(player);
        }
        player.removeData(SorceryAttachments.CURSED_RUN);
        Cooldowns.forget(player);
        DefenseGameTests.leave(patch);
    }

    private static List<Cooldown> ready(ServerPlayer player) {
        return Arrays.stream(Cooldown.values()).filter(one -> one.isReady(player)).toList();
    }

    /** The author: with "No cooldowns" on, the cursed sprint too comes without one. So does everything else on the list, and with the switch off all of it waits. */
    @GameTest(template = "empty")
    public static void withoutCooldownsEverythingOnTheListIsReadyAtOnce(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cooldowns", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        if (SpecialCooldowns.isOffForTest(player)) {
            TestSwitch.NO_COOLDOWNS.flip(player);
        }
        usesEverything(player);
        boolean nothingByItself = !RestsOffForTest.givesBack(player);
        List<Cooldown> readyBefore = ready(player);
        TestSwitch.NO_COOLDOWNS.flip(player);
        RestsOffForTest.givesBack(player);
        List<Cooldown> readyAfter = ready(player);
        boolean nothingMore = !RestsOffForTest.givesBack(player);
        TestSwitch.NO_COOLDOWNS.flip(player);
        leave(patch);
        helper.assertTrue(nothingByItself && readyBefore.isEmpty(), "with the switch off these did not wait: " + readyBefore + ", or something came back by itself");
        helper.assertTrue(readyAfter.size() == Cooldown.values().length && nothingMore, "with No cooldowns on only these are ready: " + readyAfter);
        helper.succeed();
    }

    /** The client hears once of each change: which rest, from when until when; everything anew for a new player entity; and at once when a rest ends early. */
    @GameTest(template = "empty")
    public static void hisClientIsToldWhatRestsAndWhenThatChanges(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cooldowns", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        Cooldowns.forget(player);
        long now = player.level().getGameTime();
        boolean silentAtFirst = !Cooldowns.tell(player);
        usesEverything(player);
        boolean told = Cooldowns.tell(player);
        Map<Cooldown, DefenseState.Rest> rests = Map.copyOf(Cooldowns.told(player).rests());
        boolean once = !Cooldowns.tell(player);
        Cooldowns.forget(player);
        boolean againForANewOne = Cooldowns.tell(player) && Cooldowns.told(player).rests().equals(rests);
        Cooldown.CURSED_SPRINT.end(player);
        boolean ofAnEarlyEnd = Cooldowns.tell(player) && !Cooldowns.told(player).rests().containsKey(Cooldown.CURSED_SPRINT)
            && Cooldowns.told(player).rests().size() == TOLD.size() - 1;
        leave(patch);
        helper.assertTrue(silentAtFirst && told && once && rests.keySet().equals(TOLD), "silent with nothing to say " + silentAtFirst + ", told " + told + ", only once " + once + ": " + rests);
        helper.assertTrue(rests.values().stream().allMatch(rest -> rest.from() == now && rest.until() > now), "each of them began at " + now + ": " + rests);
        helper.assertTrue(rests.get(Cooldown.OUTBURST).until() == now + 200 && rests.get(Cooldown.CURSED_SPRINT).until() == now + 160, "they end at the wrong time: " + rests);
        helper.assertTrue(againForANewOne && ofAnEarlyEnd, "a new player on the client was told " + againForANewOne + ", the early end was told " + ofAnEarlyEnd);
        helper.succeed();
    }

    /** A tester's own client hears at once which skills he has the other way round, and everything anew after a death; the icons and the jump key ask there. */
    @GameTest(template = "empty")
    public static void hisClientIsToldWhichSkillsHeHasSwitchedForHimself(GameTestHelper helper) {
        ServerPlayerPatch patch = DefenseGameTests.fighter(helper, "sorcery_cooldowns", FightingStyle.STEP_IN);
        ServerPlayer player = patch.getOriginal();
        for (Cooldown cooldown : Cooldown.values()) {
            cooldown.end(player);
        }
        Cooldowns.forget(player);
        boolean silentAtFirst = !Cooldowns.tell(player);
        TestSwitch.BORROWED_TIME.flip(player);
        boolean aSkill = Cooldowns.tell(player) && Cooldowns.told(player).turned().equals(Set.of(EnergySkill.BORROWED_TIME));
        TestSwitch.CURSED_RUN.flip(player);
        boolean theSprint = Cooldowns.tell(player) && Cooldowns.told(player).turned().equals(Set.of(EnergySkill.BORROWED_TIME, EnergySkill.CURSED_SPRINT));
        boolean once = !Cooldowns.tell(player);
        CooldownsPayload before = Cooldowns.told(player);
        Cooldowns.forget(player);
        boolean againForANewOne = Cooldowns.tell(player) && Cooldowns.told(player).equals(before);
        TestSwitch.BORROWED_TIME.flip(player);
        TestSwitch.CURSED_RUN.flip(player);
        boolean back = Cooldowns.tell(player) && Cooldowns.told(player).equals(CooldownsPayload.NOTHING);
        leave(patch);
        helper.assertTrue(silentAtFirst && aSkill && theSprint && once && againForANewOne && back, "silent with nothing switched " + silentAtFirst + ", told of a skill " + aSkill
            + ", of the sprint " + theSprint + ", only once " + once + ", again for a new player on the client " + againForANewOne + ", and when all is back " + back);
        helper.succeed();
    }

    /** On a real player, whose ticks the server makes: the packet comes by itself, once, although the rest goes on. */
    @GameTest(template = "empty", batch = RealEventGameTests.BATCH, timeoutTicks = 200)
    public static void aRealPlayerHearsOfARestOnce(GameTestHelper helper) {
        ServerPlayer player = TestPlayers.join(helper);
        helper.runAfterDelay(5, () -> player.setData(SorceryAttachments.BROKE_FREE_AT, player.level().getGameTime()));
        helper.runAfterDelay(15, () -> {
            List<CooldownsPayload> heard = TestPlayers.received(player, CooldownsPayload.class);
            helper.assertTrue(heard.size() == 1 && heard.getFirst().rests().keySet().equals(Set.of(Cooldown.BREAK_FREE)), "he heard " + heard);
            helper.succeed();
        });
    }
}
