package com.sorcery.epicfightsorcery.combat.flash;

import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;

/**
 * Somebody whom a Black Flash has just met: for so long he hangs over the fist and nothing else reaches him. Both sides keep it
 * ({@code SorceryAttachments.FLASH_HOLD}): the server so that nothing hurts him meanwhile, and everybody so that the clip of his fall
 * waits as long as the picture stands ({@code combat/special/HeavyImpact}). It ends by the time of the world, so nothing has to end it.
 * The fighter himself has one only when it came with an ordinary attack: the clip of a special waits by a clock of its own.
 *
 * @param seconds how long the picture stands
 * @param until   the game time at which it moves again
 * @param inABlow he is the one who struck, and he is still in that blow: its clip stands with the picture ({@code combat/fist/BlowPause})
 * @param standsAt where on its timeline that clip stands, in seconds: the fist touches before the arm is stretched, and until then it goes
 *                 on ({@code combat/fist/StruckPicture}). 0 = where it is
 */
public record FlashHold(float seconds, long until, boolean inABlow, float standsAt) {
    public static final FlashHold NONE = new FlashHold(0.0F, Long.MIN_VALUE, false, 0.0F);

    /** For so many ticks after that his clip may still ask how long it was: the message and the blend into the clip take a moment. */
    private static final int STILL_KNOWN = 6;

    /** From now on. */
    public static FlashHold begins(LivingEntity who, float seconds) {
        return begins(who, seconds, false, 0.0F);
    }

    /** From now on. */
    public static FlashHold begins(LivingEntity who, float seconds, boolean inABlow, float standsAt) {
        return new FlashHold(seconds, who.level().getGameTime() + Math.round(seconds * FlashModel.TICKS), inABlow, standsAt);
    }

    /** The picture moves again now, earlier than planned when the fighter was broken off. */
    public FlashHold isOverAt(long now) {
        return new FlashHold(seconds, Math.min(until, now), inABlow, standsAt);
    }

    /** Both sides. Does the picture of a Black Flash hold him now? */
    public static boolean isHeld(LivingEntity who) {
        // Asked with hasData first, so that nothing is made for the many who never meet one.
        return who.hasData(SorceryAttachments.FLASH_HOLD) && who.level().getGameTime() < who.getData(SorceryAttachments.FLASH_HOLD).until();
    }

    /** Both sides. Does the clip of his own ordinary attack stand in the picture of a Black Flash now? */
    public static boolean standsInABlow(LivingEntity who) {
        return isHeld(who) && who.getData(SorceryAttachments.FLASH_HOLD).inABlow();
    }

    /** Both sides. The clip of the blow he stands in was at {@code before} and would now be at {@code after}: where it is. */
    public static float clipOf(LivingEntity who, float before, float after) {
        return FlashModel.clipStands(before, after, who.getData(SorceryAttachments.FLASH_HOLD).standsAt());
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
