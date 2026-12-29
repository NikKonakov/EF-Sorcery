package com.sorcery.epicfightsorcery.client.fx;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.registry.GameRegistries;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The two sets of sounds: the switch between them, the switch of each moment, and that a picture asks for its moment once. */
class SoundMomentTest {

    @BeforeAll
    static void theGameHasItsRegistries() {
        GameRegistries.begin();
    }

    private static final Predicate<ClientSwitch> AS_A_PLAYER_HAS_IT = ClientSwitch::isOn;
    private static final Predicate<ClientSwitch> FIRST_SET = asked -> asked != EffectSwitches.SOUND_SET;

    private static ResourceLocation played(SoundMoment moment, Predicate<ClientSwitch> isOn) {
        return SwitchedSounds.heardAs(moment.asked().getId(), isOn);
    }

    @Test
    void aPlayerHearsTheSecondSetInEveryMoment() {
        Set<ResourceLocation> heard = new HashSet<>();
        for (SoundMoment moment : SoundMoment.values()) {
            ResourceLocation sound = played(moment, AS_A_PLAYER_HAS_IT);
            assertNotNull(sound, moment + " is silent");
            assertTrue(sound.getPath().startsWith("set2."), moment + " plays " + sound);
            assertTrue(heard.add(sound), sound + " belongs to two moments");
        }
    }

    @Test
    void theFirstSetIsAsItWas() {
        assertEquals(SorcerySounds.FLASH_HIT.getId(), played(SoundMoment.HIT, FIRST_SET));
        assertEquals(SorcerySounds.FLASH_SPARK.getId(), played(SoundMoment.SPARK, FIRST_SET));
        for (SoundMoment moment : EnumSet.complementOf(EnumSet.of(SoundMoment.HIT, SoundMoment.SPARK))) {
            assertNull(played(moment, FIRST_SET), moment + " was silent in the first set");
        }
    }

    @Test
    void eachMomentHasASwitchOfItsOwnThatSilencesOnlyIt() {
        for (SoundMoment off : SoundMoment.values()) {
            Predicate<ClientSwitch> isOn = asked -> asked != off.ownSwitch;
            for (SoundMoment moment : SoundMoment.values()) {
                assertEquals(moment == off, played(moment, isOn) == null, moment + " with the switch of " + off + " off");
            }
            assertNull(played(off, asked -> asked != off.ownSwitch && asked != EffectSwitches.SOUND_SET), off + " in the first set");
        }
    }

    @Test
    void theSetChangesNoOtherSound() {
        assertEquals(SorcerySounds.FLASH_READY.getId(), SwitchedSounds.heardAs(SorcerySounds.FLASH_READY.getId(), FIRST_SET));
        assertNotEquals(SorcerySounds.FLASH_READY.getId(), SwitchedSounds.heardAs(SorcerySounds.FLASH_READY.getId(), asked -> asked != EffectSwitches.FLASH_READY));
        assertEquals(SorcerySounds.HIT_FINAL.getId(), SwitchedSounds.heardAs(SorcerySounds.HIT_FINAL.getId(), asked -> false), "it has no switch");
    }

    @Test
    void aPictureAsksForItsMomentOnceAndNotBeforeItsTime() {
        SoundMoment.Once now = SoundMoment.RINGS.once(0.0F);
        assertTrue(now.isDue(0.0F));
        assertFalse(now.isDue(0.0F), "the picture stands still");
        assertFalse(now.isDue(1.0F));
        SoundMoment.Once later = SoundMoment.RINGS.once(0.2F);
        assertFalse(later.isDue(0.19F));
        assertTrue(later.isDue(0.35F), "no picture was drawn at the very moment");
        assertFalse(later.isDue(0.36F));
    }
}
