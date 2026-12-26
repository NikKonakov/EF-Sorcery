package com.sorcery.epicfightsorcery.flash;

import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;

/**
 * Somebody whom a Black Flash has just met: for so long he hangs over the fist and nothing else reaches him. Both sides keep it
 * ({@code SorceryAttachments.FLASH_HOLD}): the server so that nothing hurts him meanwhile, and everybody so that the clip of his fall
 * waits as long as the picture stands ({@code special/HeavyImpact}). It ends by the time of the world, so nothing has to end it.
 *
 * @param seconds how long the picture stands
 * @param until   the game time at which it moves again
 */
public record FlashHold(float seconds, long until) {
    public static final FlashHold NONE = new FlashHold(0.0F, Long.MIN_VALUE);

    /** For so many ticks after that his clip may still ask how long it was: the message and the blend into the clip take a moment. */
    private static final int STILL_KNOWN = 6;

    /** From now on. */
    public static FlashHold begins(LivingEntity who, float seconds) {
        return new FlashHold(seconds, who.level().getGameTime() + Math.round(seconds * FlashModel.TICKS));
    }

    /** The picture moves again now, earlier than planned when the fighter was broken off. */
    public FlashHold isOverAt(long now) {
        return new FlashHold(seconds, Math.min(until, now));
    }

    /** Both sides. Does the picture of a Black Flash hold him now? */
    public static boolean isHeld(LivingEntity who) {
        // Asked with hasData first, so that nothing is made for the many who never meet one.
        return who.hasData(SorceryAttachments.FLASH_HOLD) && who.level().getGameTime() < who.getData(SorceryAttachments.FLASH_HOLD).until();
    }

    /** Both sides. The seconds of the hold he is in, or has just come out of; 0 for everybody else. */
    public static float secondsOf(@Nullable LivingEntity who) {
        if (who == null || !who.hasData(SorceryAttachments.FLASH_HOLD)) {
            return 0.0F;
        }
        FlashHold hold = who.getData(SorceryAttachments.FLASH_HOLD);
        return who.level().getGameTime() - STILL_KNOWN < hold.until() ? hold.seconds() : 0.0F;
    }
}
