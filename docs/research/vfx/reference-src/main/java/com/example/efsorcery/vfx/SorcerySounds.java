package com.example.efsorcery.vfx;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Sound events for combat music. The .ogg files are not included: put your own in
 * assets/efsorcery/sounds/music/ (see sounds.json). All stems must have the same length and BPM.
 */
public final class SorcerySounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(Registries.SOUND_EVENT, SorceryVfx.MODID);

    /** Layer 1: pads/bass, the calm base of a fight. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBAT_BASE = register("music.combat.base");
    /** Layer 2: drums and percussion, adds drive. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBAT_DRUMS = register("music.combat.drums");
    /** Layer 3: lead/choir, only while you are in Zone. */
    public static final DeferredHolder<SoundEvent, SoundEvent> COMBAT_ZONE = register("music.combat.zone");
    /** One-shot hit on Black Flash, on top of the music. */
    public static final DeferredHolder<SoundEvent, SoundEvent> STINGER_BLACK_FLASH = register("music.stinger.black_flash");

    private SorcerySounds() {}

    private static DeferredHolder<SoundEvent, SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(SorceryVfx.id(name)));
    }
}
