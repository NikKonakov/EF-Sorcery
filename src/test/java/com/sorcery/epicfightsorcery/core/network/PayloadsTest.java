package com.sorcery.epicfightsorcery.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.cooldown.Cooldown;
import com.sorcery.epicfightsorcery.combat.cooldown.CooldownsPayload;
import com.sorcery.epicfightsorcery.combat.defense.DefenseState;
import com.sorcery.epicfightsorcery.combat.defense.PerfectDodgePayload;
import com.sorcery.epicfightsorcery.combat.fist.BlowOutcome;
import com.sorcery.epicfightsorcery.combat.fist.SprintStartPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashComingPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashLandedPayload;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLookPayload;
import com.sorcery.epicfightsorcery.combat.guard.GuardPressPayload;
import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.hitstop.HitStopPayload;
import com.sorcery.epicfightsorcery.combat.hotbar.EmptySlotPayload;
import com.sorcery.epicfightsorcery.combat.special.ChasePayload;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.FeintPayload;
import com.sorcery.epicfightsorcery.combat.special.FollowUpChoice;
import com.sorcery.epicfightsorcery.combat.special.OutcomePayload;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldownsPayload;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.core.command.MenuAnswerPayload;
import com.sorcery.epicfightsorcery.core.command.MenuCommandPayload;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPath;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLogPayload;
import com.sorcery.epicfightsorcery.dev.testui.TestPanel;
import com.sorcery.epicfightsorcery.dev.testui.TestPanelPayload;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.effects.moments.FxMoment;
import com.sorcery.epicfightsorcery.effects.moments.FxShape;
import com.sorcery.epicfightsorcery.effects.moments.SpecialFxPayload;
import com.sorcery.epicfightsorcery.energy.focus.ChargeKeyPayload;
import com.sorcery.epicfightsorcery.energy.focus.FocusCue;
import com.sorcery.epicfightsorcery.energy.focus.FocusSignsPayload;
import com.sorcery.epicfightsorcery.energy.skills.BreakFreePayload;
import com.sorcery.epicfightsorcery.energy.skills.CursedJumpPayload;
import com.sorcery.epicfightsorcery.energy.skills.EnergySkill;
import com.sorcery.epicfightsorcery.energy.skills.SkillKeyPayload;
import com.sorcery.epicfightsorcery.progress.book.network.BookOpenedPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChoosePathPayload;
import com.sorcery.epicfightsorcery.progress.book.network.ChooseStylePayload;
import com.sorcery.epicfightsorcery.progress.feat.FeatEarnedPayload;
import com.sorcery.epicfightsorcery.progress.vow.AncientVow;
import com.sorcery.epicfightsorcery.progress.vow.network.ChooseVowPayload;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import com.sorcery.epicfightsorcery.progress.tree.SkillNode;
import com.sorcery.epicfightsorcery.progress.tree.SkillTree;
import com.sorcery.epicfightsorcery.progress.tree.SkillVariation;
import com.sorcery.epicfightsorcery.progress.tree.network.ConfirmTreePayload;
import org.junit.jupiter.api.Test;

/**
 * Every packet of the mod is written into a buffer and read back, as the network does. A value
 * that is written and not read compiles, and then breaks the game of a real client.
 */
class PayloadsTest {

    /** A packet and the codec it travels with. */
    private record Sent<T extends CustomPacketPayload>(T payload, StreamCodec<FriendlyByteBuf, T> codec) {
        void arrivesUnchanged() {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            codec.encode(buffer, payload);
            assertEquals(payload, codec.decode(buffer));
            assertEquals(0, buffer.readableBytes(), payload + ": the reader must use up everything the writer wrote");
        }
    }

    /** At least one of every kind. Neighbours of one type get different values, so a swap shows. */
    private static final List<Sent<?>> ALL = List.of(
        new Sent<>(new SorceryStatePayload(7, new SorceryData().toView()), SorceryStatePayload.STREAM_CODEC),
        new Sent<>(new FeatEarnedPayload(ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "ce_guard")),
            FeatEarnedPayload.STREAM_CODEC),
        new Sent<>(new HitStopPayload(12, false, 34, 150, true, new HitStopPayload.From(56, 350),
            new HitStopPayload.Look(Optional.of(FightingStyle.FOLDING), HitKind.LAST, true, false)), HitStopPayload.STREAM_CODEC),
        new Sent<>(new ChasePayload(Optional.empty(), 0, 8, 0, Optional.of("epicfight_sorcery:biped/skill/a_wheel"), FocusCue.NONE), ChasePayload.STREAM_CODEC),
        new Sent<>(new ChasePayload(Optional.of(new FollowUpChoice(FightingStyle.FOLDING, Optional.of(SpecialMove.CHASE_FORWARD),
            Optional.of(ChaseRules.Opening.COMBO), Optional.empty())), 0, 0, 0, Optional.empty(), FocusCue.TAKEN),
            ChasePayload.STREAM_CODEC),
        new Sent<>(new ChasePayload(Optional.of(new FollowUpChoice(FightingStyle.STEP_IN, Optional.empty(), Optional.empty(), Optional.of(SpecialMove.CHASE_ROUND))),
            20, 3, 60, Optional.empty(), FocusCue.OPEN), ChasePayload.STREAM_CODEC),
        new Sent<>(new SpecialCooldownsPayload(List.of(new SpecialCooldown(SpecialMove.CHASE_FORWARD, 9_000_000_000L, 240), new SpecialCooldown(SpecialMove.CHASE_ROUND, 9_000_000_020L, 100))),
            SpecialCooldownsPayload.STREAM_CODEC),
        new Sent<>(new SpecialFxPayload(FxMoment.FOCUS_FILLED, FxShape.NONE, 7,
            Optional.of(ResourceLocation.fromNamespaceAndPath("epicfight", "biped/skill/a_parry")), 2, List.of(21, 22), 1.5, 2.5, 3.5,
            0.1F, 0.2F, 0.3F, 4.0F, 5.0F, 6.0F, 0.7F, 8, 9_000_000_000L, -10), SpecialFxPayload.STREAM_CODEC),
        new Sent<>(new SpecialFxPayload(FxMoment.WAS_READY, FxShape.WALL, 7, Optional.empty(), 1, List.of(), 1.5, 2.5, 3.5,
            0.1F, 0.2F, 0.3F, 4.0F, 5.0F, 6.0F, 0.7F, 8, 9_000_000_000L, -10), SpecialFxPayload.STREAM_CODEC),
        new Sent<>(new SprintStartPayload(7, 0.27F, 21), SprintStartPayload.STREAM_CODEC),
        new Sent<>(new PerfectDodgePayload(true, false), PerfectDodgePayload.STREAM_CODEC),
        new Sent<>(new OutcomePayload(7, BlowOutcome.HIT, 650), OutcomePayload.STREAM_CODEC),
        new Sent<>(new FlashComingPayload(7, 300, 8, 11), FlashComingPayload.STREAM_CODEC),
        new Sent<>(new FlashLandedPayload(7, 300, Optional.of(FlashMove.DROPKICK), 800, false, 0), FlashLandedPayload.STREAM_CODEC),
        new Sent<>(new FlashLandedPayload(7, 300, Optional.empty(), 800, true, 460), FlashLandedPayload.STREAM_CODEC),
        new Sent<>(new TestPanelPayload(new TestPanel.Builder().section("Focus").row("Focus", "85%").build()),
            TestPanelPayload.STREAM_CODEC),
        new Sent<>(new TestPanelPayload(new TestPanel.Snapshot(true, List.of(), Set.of(TestSwitch.PIERCE), Set.of(TestSwitch.values()), List.of("form slide focus"), null)),
            TestPanelPayload.STREAM_CODEC),
        new Sent<>(new MenuCommandPayload("test focus"), MenuCommandPayload.STREAM_CODEC),
        new Sent<>(new MenuAnswerPayload("No dummy on Peaceful"), MenuAnswerPayload.STREAM_CODEC),
        new Sent<>(new FightLogPayload("Zombie hit you: 3.0"), FightLogPayload.STREAM_CODEC),
        new Sent<>(new ChargeKeyPayload(true), ChargeKeyPayload.STREAM_CODEC),
        new Sent<>(new FocusSignsPayload(true, 120, 0.12F, true, 0.67F, 0.4F), FocusSignsPayload.STREAM_CODEC),
        new Sent<>(new ZoneLookPayload(ZoneLook.TAILS), ZoneLookPayload.STREAM_CODEC),
        new Sent<>(new EmptySlotPayload(true, false), EmptySlotPayload.STREAM_CODEC),
        new Sent<>(new GuardPressPayload(true), GuardPressPayload.STREAM_CODEC),
        new Sent<>(new BreakFreePayload(true, 91.5F, -45.25F), BreakFreePayload.STREAM_CODEC),
        new Sent<>(new CooldownsPayload(Map.of(Cooldown.BREAK_FREE, new DefenseState.Rest(9_000_000_040L, 9_000_000_640L), Cooldown.CURSED_SPRINT, new DefenseState.Rest(7L, 167L)),
            Set.of(EnergySkill.BORROWED_TIME, EnergySkill.CURSED_JUMP)), CooldownsPayload.STREAM_CODEC),
        new Sent<>(CooldownsPayload.NOTHING, CooldownsPayload.STREAM_CODEC),
        new Sent<>(new SkillKeyPayload(true), SkillKeyPayload.STREAM_CODEC),
        new Sent<>(new CursedJumpPayload(CursedJumpPayload.Keys.IN_THE_AIR, 1.0F, -0.7F), CursedJumpPayload.STREAM_CODEC),
        new Sent<>(new FeintPayload(), FeintPayload.STREAM_CODEC),
        new Sent<>(new ChoosePathPayload(SorceryPath.SORCERER), ChoosePathPayload.STREAM_CODEC),
        new Sent<>(new ChooseStylePayload(FightingStyle.BRACED), ChooseStylePayload.STREAM_CODEC),
        new Sent<>(new ConfirmTreePayload(SkillTree.of(SkillNode.RUBBLE, SkillNode.RICOCHET).with(SkillVariation.REDIRECT)), ConfirmTreePayload.STREAM_CODEC),
        new Sent<>(new ChooseVowPayload(Optional.of(AncientVow.ASH_AND_BLOOD)), ChooseVowPayload.STREAM_CODEC),
        new Sent<>(new BookOpenedPayload(), BookOpenedPayload.STREAM_CODEC));

    @Test
    void everyPacketArrivesUnchanged() {
        ALL.forEach(Sent::arrivesUnchanged);
    }

    @Test
    void noPacketOfTheModIsMissingHere() throws IOException {
        Set<String> tested = ALL.stream().map(sent -> sent.payload().getClass().getSimpleName()).collect(Collectors.toSet());
        assertEquals(sourcesWith("implements CustomPacketPayload"), tested);
        // Two packets must not share a name on the wire either.
        assertEquals(tested.size(), ALL.stream().map(sent -> sent.payload().type().id()).distinct().count());
    }

    /** Only a running server knows whether a packet is registered, and in which direction. That GameTest has its own lists. */
    @Test
    void theGameTestAsksForEveryPacketToo() throws IOException {
        String test = read(Path.of("src/gametest/java/com/sorcery/epicfightsorcery/gametest/RealEventGameTests.java"));
        Set<String> asked = Pattern.compile("(\\w+Payload)\\.TYPE").matcher(test).results().map(found -> found.group(1)).collect(Collectors.toSet());
        assertEquals(sourcesWith("implements CustomPacketPayload"), asked);
    }

    @Test
    void onlyOneClassAsksForARegistrar() throws IOException {
        assertEquals(Set.of("SorceryPayloads"), sourcesWith(".registrar("));
    }

    /** The classes of the mod whose source holds this text. The tests run in the project's folder. */
    private static Set<String> sourcesWith(String text) throws IOException {
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            return files.filter(file -> file.toString().endsWith(".java") && read(file).contains(text))
                .map(file -> file.getFileName().toString().replace(".java", ""))
                .collect(Collectors.toSet());
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
