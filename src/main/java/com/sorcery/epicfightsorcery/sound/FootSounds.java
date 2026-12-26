package com.sorcery.epicfightsorcery.sound;

import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import net.minecraft.sounds.SoundEvent;

/**
 * The feet of a Sorcerer in the dash and the dodges of his fighting style (the author's pick of Dec 26): he pushes himself
 * off, and later in the clip he is heard to stand again. The light styles tread lighter than the heavy ones, as with
 * the blows ({@link BlowSounds}). To try other sounds it is enough to replace the files under {@code sounds/dodge}.
 */
public final class FootSounds {
    private FootSounds() {}

    /** The sole pushes him off, and the air goes with him. Ask only once the game's registries are filled. */
    public static SoundEvent push(FightingStyle style) {
        return (BlowSounds.isQuick(style) ? SorcerySounds.DODGE_QUICK_PUSH : SorcerySounds.DODGE_MASSIVE_PUSH).get();
    }

    /** Both feet come down, shortly one after the other. */
    public static SoundEvent land(FightingStyle style) {
        return (BlowSounds.isQuick(style) ? SorcerySounds.DODGE_QUICK_LAND : SorcerySounds.DODGE_MASSIVE_LAND).get();
    }
}
