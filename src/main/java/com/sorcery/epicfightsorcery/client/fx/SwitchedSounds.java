package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import yesman.epicfight.registry.entries.EpicFightSounds;

/**
 * The sounds of the mod that the test menu can switch ({@link EffectSwitches}, the rows "Sounds"). The server plays a sound for
 * everybody and knows nothing of a switch in one player's game, so the switch works here, as this game is about to play the sound:
 * with its switch off, a sound that has no other in its place is left out, and one that has is played as that other one.
 * <p>
 * The moments that differ between the two sets of sounds are in {@link SoundMoment}: there a sound may be replaced with every switch on.
 * <p>
 * So a switch changes only what this player hears, of his own moves and of everybody else's.
 */
final class SwitchedSounds {
    private SwitchedSounds() {}

    /** @param inItsPlace what is played with the switch off, or null when nothing is. Asked only then: another mod's sound has its id late */
    private record Rule(ClientSwitch asked, @Nullable Supplier<ResourceLocation> inItsPlace) {}

    /** By the id of the sound. The ids are known before the game has filled its registries. */
    private static final Map<ResourceLocation, Rule> RULES = new HashMap<>();
    private static final BlowGivesWay<SoundInstance> BLOWS = new BlowGivesWay<>();

    static {
        added(EffectSwitches.DODGE_SOUND, SorcerySounds.DODGE_PERFECT.getId());
        added(EffectSwitches.ENERGY_VOICE, SorcerySounds.ENERGY_VOICE_HOLD.getId());
        added(EffectSwitches.ENERGY_VOICE, SorcerySounds.ENERGY_VOICE_FLARE.getId());
        added(EffectSwitches.ENERGY_VOICE, SorcerySounds.ENERGY_VOICE_PUFF.getId());
        added(EffectSwitches.ENERGY_VOICE, SorcerySounds.ENERGY_VOICE_BURST.getId());
        // Without the voice, the way into the plain style's stance has the bowl of the Focus.
        replaces(EffectSwitches.ENERGY_VOICE, SorcerySounds.ENERGY_VOICE_STANCE.getId(), SorcerySounds.FOCUS_ON::getId);
        added(EffectSwitches.FOCUS_AGAIN, SorcerySounds.SECOND_IMPACT_FOCUS.getId());
        replaces(EffectSwitches.CATCH_SOUND, SorcerySounds.BLOCK_ANSWER_CATCH.getId(), SorcerySounds.BLOCK_PLAIN::getId);
        replaces(EffectSwitches.PARRY_SLIP, SorcerySounds.PARRY_SLIP.getId(), SorcerySounds.PARRY_HIT::getId);
        replaces(EffectSwitches.PARRY_SLIP, SorcerySounds.PARRY_SLIP_SHOT.getId(), SorcerySounds.PARRY_SHOT::getId);
        replaces(EffectSwitches.GUARD_GLASS, SorcerySounds.BLOCK_BROKEN.getId(), () -> EpicFightSounds.NEUTRALIZE_MOBS.get().getLocation());
        added(EffectSwitches.FINAL_CHARGE, SorcerySounds.WINDUP_FINAL_CHARGE.getId());
        added(EffectSwitches.FINAL_HEART, SorcerySounds.WINDUP_FINAL_HEART.getId());
        added(EffectSwitches.REFUSED, SorcerySounds.FOCUS_REFUSED.getId());
        added(EffectSwitches.SPECIAL_NOT_READY, SorcerySounds.SPECIAL_NOT_READY.getId());
        added(EffectSwitches.JUMP_LOW, SorcerySounds.ENERGY_JUMP_LOW.getId());
        added(EffectSwitches.ENERGY_KEY_SOUND, SorcerySounds.ENERGY_KEY_ON.getId());
        added(EffectSwitches.ENERGY_KEY_SOUND, SorcerySounds.ENERGY_KEY_OFF.getId());
        replaces(EffectSwitches.SPECIAL_HITS, SorcerySounds.HIT_QUICK_SOLE.getId(), SorcerySounds.HIT_QUICK_SPECIAL::getId);
        replaces(EffectSwitches.SPECIAL_HITS, SorcerySounds.HIT_QUICK_SMASH.getId(), SorcerySounds.HIT_QUICK_SPECIAL::getId);
        replaces(EffectSwitches.SPECIAL_HITS, SorcerySounds.HIT_QUICK_BONE.getId(), SorcerySounds.HIT_QUICK_SPECIAL::getId);
        replaces(EffectSwitches.SPECIAL_HITS, SorcerySounds.HIT_MASSIVE_SMASH.getId(), SorcerySounds.HIT_MASSIVE_SPECIAL::getId);
        replaces(EffectSwitches.SPECIAL_HITS, SorcerySounds.HIT_MASSIVE_RAM.getId(), SorcerySounds.HIT_MASSIVE_HEAVY::getId);
        added(EffectSwitches.SPECIAL_DEPTH, SorcerySounds.IMPACT_DEPTH.getId());
        replaces(EffectSwitches.LEG_SWING, SorcerySounds.SWING_LEG_LIGHT.getId(), SorcerySounds.SWING_BLOW_LIGHT::getId);
        replaces(EffectSwitches.LEG_SWING, SorcerySounds.SWING_LEG_HEAVY.getId(), SorcerySounds.SWING_BLOW_HEAVY::getId);
        added(EffectSwitches.COMES_DOWN, SorcerySounds.LAND_QUICK.getId());
        added(EffectSwitches.COMES_DOWN, SorcerySounds.LAND_MASSIVE.getId());
        added(EffectSwitches.COMES_DOWN, SorcerySounds.LAND_BODY.getId());
        // The quieter files are in the mod under these two names, which only this class plays.
        replaces(EffectSwitches.HEAVY_HITS, SorcerySounds.HIT_MASSIVE_LIGHT.getId(), () -> quieter("hit.massive_light_before"));
        replaces(EffectSwitches.HEAVY_HITS, SorcerySounds.HIT_MASSIVE_HEAVY.getId(), () -> quieter("hit.massive_heavy_before"));
        replaces(EffectSwitches.FLASH_READY, SorcerySounds.FLASH_READY.getId(), SoundEvents.WARDEN_HEARTBEAT::getLocation);
    }

    private static void added(ClientSwitch asked, ResourceLocation sound) {
        RULES.put(sound, new Rule(asked, null));
    }

    private static void replaces(ClientSwitch asked, ResourceLocation sound, Supplier<ResourceLocation> inItsPlace) {
        RULES.put(sound, new Rule(asked, inItsPlace));
    }

    private static ResourceLocation quieter(String name) {
        return ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, name);
    }

    /** NeoForge's event for every sound this game is about to play. Registered by {@link SpecialFxClient}. */
    static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        if (sound == null) {
            return;
        }
        ResourceLocation heard = heardAs(sound.getLocation(), ClientSwitch::isOn);
        if (!sound.getLocation().equals(heard)) {
            event.setSound(heard == null ? null : as(sound, heard));
        }
        if (event.getSound() != null && heard != null) {
            givesWay(event, heard, new Vec3(sound.getX(), sound.getY(), sound.getZ()));
        }
    }

    /** The blow under a Black Flash of the second set: {@link BlowGivesWay}. */
    private static void givesWay(PlaySoundEvent event, ResourceLocation heard, Vec3 place) {
        if (heard.equals(SorcerySounds.SET2_HIT.getId())) {
            BLOWS.flashLands(Util.getMillis(), place).forEach(event.getEngine()::stop);
        } else if (BlowGivesWay.isABlow(heard) && BLOWS.isLeftOut(event.getSound(), Util.getMillis(), place)) {
            event.setSound(null);
        }
    }

    /** What is played when this sound is asked for: itself, another one, or nothing (null). */
    @Nullable
    static ResourceLocation heardAs(ResourceLocation sound, Predicate<ClientSwitch> isOn) {
        SoundMoment moment = SoundMoment.of(sound);
        if (moment != null) {
            return moment.heard(isOn.test(moment.ownSwitch), isOn.test(EffectSwitches.SOUND_SET));
        }
        Rule rule = RULES.get(sound);
        if (rule == null || isOn.test(rule.asked())) {
            return sound;
        }
        return rule.inItsPlace() == null ? null : rule.inItsPlace().get();
    }

    /** The other sound at the same place, as loud and as high. Null when the game knows nothing of the sound it was asked for. */
    @Nullable
    private static SoundInstance as(SoundInstance sound, ResourceLocation other) {
        // How loud and how high it is can be asked only once the game has picked its file.
        if (sound.resolve(Minecraft.getInstance().getSoundManager()) == null) {
            return null;
        }
        return new SimpleSoundInstance(other, sound.getSource(), sound.getVolume(), sound.getPitch(), SoundInstance.createUnseededRandom(),
            false, 0, sound.getAttenuation(), sound.getX(), sound.getY(), sound.getZ(), sound.isRelative());
    }
}
