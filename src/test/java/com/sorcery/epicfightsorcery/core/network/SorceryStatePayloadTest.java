package com.sorcery.epicfightsorcery.core.network;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.FlashView;
import com.sorcery.epicfightsorcery.combat.flash.ZoneLook;
import com.sorcery.epicfightsorcery.combat.flash.ZoneView;
import com.sorcery.epicfightsorcery.core.data.CeStep;
import com.sorcery.epicfightsorcery.core.data.EnergyShown;
import com.sorcery.epicfightsorcery.core.data.FlashShown;
import com.sorcery.epicfightsorcery.core.data.JumpShown;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.core.data.TechniqueStage;
import io.netty.buffer.Unpooled;
import java.util.List;
import java.util.Set;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/**
 * Writes the state packet into a buffer and reads it back, as the network does. The packet's
 * write and read must take the values in the same order; a swap of two neighbours of the same
 * type (the three yes/no flags at the end) would otherwise go unseen.
 */
class SorceryStatePayloadTest {

    private static SorceryStatePayload throughTheWire(SorceryStatePayload sent) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        SorceryStatePayload.STREAM_CODEC.encode(buffer, sent);
        SorceryStatePayload received = SorceryStatePayload.STREAM_CODEC.decode(buffer);
        assertEquals(0, buffer.readableBytes(), "the reader must use up everything the writer wrote");
        return received;
    }

    /** Data in which every flag differs from its neighbour: relic yes, path choice no, unseen yes. */
    private static SorceryData mixedData() {
        SorceryData data = new SorceryData();
        data.awaken();
        data.setCursedEnergy(42.0F);
        data.setFocus(0.75F);
        data.setTechniqueStage(TechniqueStage.CONTROL);
        data.unlockCeStep(CeStep.CE_GUARD);
        data.grantFeat(ResourceLocation.fromNamespaceAndPath("epicfight_sorcery", "ce_guard"));
        data.setRelicEaten(true);
        data.setPathChosen(false);
        return data;
    }

    @Test
    void theOwnPlayersStateArrivesUnchanged() {
        SorceryStatePayload sent = new SorceryStatePayload(7, mixedData().toView());

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        SorceryView.Progress progress = received.view().progress().orElseThrow();
        assertTrue(progress.relicEaten());
        assertFalse(progress.pathChosen());
        assertTrue(progress.unseenProgress());
        assertTrue(progress.awakeningUnseen());
    }

    @Test
    void theStyleLaddersStepAndNumbersArriveInTheirOwnPlaces() {
        SorceryData data = mixedData();
        data.setStyleStep(StyleStep.RHYTHM);
        data.setStyleCount(4);
        data.setStyleCombatTicks(StyleStep.RHYTHM, 7 * SorceryData.TICKS_PER_MINUTE);

        // Four different numbers, so two of them swapped on the wire would show.
        SorceryView received = throughTheWire(new SorceryStatePayload(7, data.toView(6, 60, true))).view();

        assertEquals(StyleStep.RHYTHM, received.styleStep());
        assertEquals(new SorceryView.Style(4, 6, 7, 60, true, false), received.progress().orElseThrow().style());

        // What Rhythm asks for travels special by special, in the style's order.
        List<SorceryView.SpecialCount> specials = List.of(new SorceryView.SpecialCount("two_hand_push", 3, 3),
            new SorceryView.SpecialCount("flying_kick", 1, 3), new SorceryView.SpecialCount("axe_kick", 0, 3));
        SorceryView withSpecials = throughTheWire(new SorceryStatePayload(7, data.toView(9, 60, false, specials))).view();
        assertEquals(new SorceryView.Style(4, 9, 7, 60, false, false, specials), withSpecials.progress().orElseThrow().style());
        assertTrue(received.progress().orElseThrow().style().specials().isEmpty(), "a goal that asks for no special sends none");

        // Another player sees the step, and none of the numbers.
        SorceryView forOthers = throughTheWire(new SorceryStatePayload(7, data.toUpdate().forWatchers())).view();
        assertEquals(StyleStep.RHYTHM, forOthers.styleStep());
        assertTrue(forOthers.progress().isEmpty());
    }

    @Test
    void theOtherWayRoundForTheFlags() {
        SorceryData data = mixedData();
        data.setRelicEaten(false);
        data.setPathChosen(true);
        data.markBookSeen();

        SorceryView.Progress progress =
            throughTheWire(new SorceryStatePayload(7, data.toView())).view().progress().orElseThrow();

        assertFalse(progress.relicEaten());
        assertTrue(progress.pathChosen());
        assertFalse(progress.unseenProgress());
        assertFalse(progress.awakeningUnseen());
    }

    @Test
    void theStanceAndTheFightArriveInTheirOwnPlaces() {
        SorceryView view = mixedData().toUpdate();

        SorceryView inStance = throughTheWire(new SorceryStatePayload(7, view.withUnsaved(2, EnergyShown.SPECIAL, false, true, false, new JumpShown(2, 41, 0.55F)))).view();
        assertTrue(inStance.inStance());
        assertEquals(2, inStance.entry());
        assertFalse(inStance.inCombat());
        assertTrue(inStance.skillKey());
        assertFalse(inStance.energyPays());
        assertEquals(new JumpShown(2, 41, 0.55F), inStance.jump());
        SorceryView inCombat = throughTheWire(new SorceryStatePayload(7, view.withUnsaved(0, EnergyShown.NONE, true, false, true, JumpShown.NONE))).view();
        assertFalse(inCombat.inStance());
        assertTrue(inCombat.inCombat());
        assertFalse(inCombat.skillKey());
        assertTrue(inCombat.energyPays());
        assertEquals(JumpShown.NONE, inCombat.jump());
        assertEquals(42.0F, inCombat.cursedEnergy());
        assertEquals(0.75F, inCombat.focus());
    }

    @Test
    void theGaugeOfBlackFlashArrivesWithItsLockAndOnlyAtHisOwnClient() {
        // Locked until tick 1160 of the level, by a lock of 160 ticks: the values differ so that a swap of two would show.
        FlashView flash = new FlashView(1.0F, 1160L, 160, true, Set.of(FlashMove.LIVER_BLOW, FlashMove.ZONE_GLIDE));
        SorceryView view = mixedData().toUpdate().withFlash(flash, FlashShown.ALWAYS, new ZoneView(1250L, 1110L, 140, ZoneLook.RINGS));

        assertEquals(flash, throughTheWire(new SorceryStatePayload(7, view)).view().flash());
        assertEquals(flash, throughTheWire(new SorceryStatePayload(7, view.withUnsaved(2, EnergyShown.NONE, true, false, false, JumpShown.NONE))).view().flash(),
            "the stance and the fight leave the gauge as it is");
        SorceryView seenByOthers = throughTheWire(new SorceryStatePayload(7, view.forWatchers())).view();
        assertEquals(FlashShown.ALWAYS, seenByOthers.flashShown(), "the bolts on his fists everybody sees");
        assertEquals(FlashView.NONE, seenByOthers.flash(),
            "how near somebody is to a Black Flash is not for other players");
        assertEquals(new ZoneView(1250L, 1110L, 140, ZoneLook.RINGS), seenByOthers.zone(), "how long his Zone still lasts and what it looks like everybody sees");
        assertTrue(seenByOthers.inZone());
        assertFalse(throughTheWire(new SorceryStatePayload(7, view.withFlash(flash, FlashShown.ALWAYS, ZoneView.NONE))).view().inZone());
        assertEquals(FlashView.NONE, throughTheWire(new SorceryStatePayload(7, mixedData().toUpdate())).view().flash());
    }

    @Test
    void anotherPlayersStateArrivesWithoutNumbersAndProgress() {
        SorceryStatePayload sent = new SorceryStatePayload(12, mixedData().toUpdate().forWatchers());

        SorceryStatePayload received = throughTheWire(sent);

        assertEquals(sent, received);
        assertTrue(received.view().own().isEmpty());
        assertTrue(received.view().progress().isEmpty());
    }
}
