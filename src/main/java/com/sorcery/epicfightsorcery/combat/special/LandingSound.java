package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.effects.sound.BlowSounds;
import com.sorcery.epicfightsorcery.effects.sound.LaterSound;
import java.util.Optional;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

/**
 * What is heard where a special lands, so that every step from an ordinary hit up to Final Blow sounds stronger than the one before it
 * (the author: "the special with the kick sounds far too weak, like an ordinary attack, although it is quite powerful"):
 * <ol>
 *   <li>the hit: that of his style, or one of its own ({@link #own}), for each enemy;</li>
 *   <li>under a blow with weight a depth without a hit in it ({@link #lands}), once;</li>
 *   <li>a gust when whoever it throws tears off ({@link #tearsOff}), once: the freeze lasts longer than the hit, and then he flew in
 *       silence.</li>
 * </ol>
 */
final class LandingSound {
    private LandingSound() {}

    /** The weight under a kick, which has the body behind the sole in its own sound already. */
    private static final float UNDER_A_KICK = 0.7F;
    /** The seventeen punches of the counter grow from the first to the last, so that they lead to the blow that ends them. */
    private static final float FIRST_PUNCH = 0.5F;
    private static final float LAST_PUNCH = 0.8F;
    private static final float FIRST_PITCH = 0.94F;
    private static final float LAST_PITCH = 1.06F;
    /** Ticks after the heel that drives an enemy into the floor. */
    private static final int STONE_FOLLOWS = 1;
    private static final float TICK = 0.05F;

    /** The hit of this one blow; empty = that of the style ({@link BlowSounds#hit}). */
    static Optional<SoundEvent> own(SpecialHit hit) {
        return Optional.ofNullable(switch (hit) {
            case BRACE_ANSWER -> BlowSounds.intoTheBelly();
            case SIDE_SWEEP -> BlowSounds.acrossTheChest();
            case FINAL_BLOW -> BlowSounds.ofAllHisPower();
            case FLYING_KICK, BACK_KICK, DROPKICK -> BlowSounds.soleWithTheBodyBehindIt();
            case CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF -> BlowSounds.shinThatWhipsIn();
            default -> null;
        });
    }

    /** Server. The blow has taken health. */
    static void lands(SpecialCast cast, LivingEntity target, SpecialHit hit) {
        if (hit.soundsHeavy() && hit != SpecialHit.FINAL_BLOW && !cast.weightHeard) {
            cast.weightHeard = true;
            boolean kick = own(hit).filter(BlowSounds.soleWithTheBodyBehindIt()::equals).isPresent();
            target.level().playSound(null, target.getX(), target.getY(), target.getZ(), BlowSounds.weight(), target.getSoundSource(),
                kick ? UNDER_A_KICK : 1.0F, 1.0F);
        }
        if (hit == SpecialHit.CHASE_STORM_HEEL) {
            LaterSound.play(target.level(), target.position(), BlowSounds.stoneUnderAHeel(), SoundSource.BLOCKS, STONE_FOLLOWS);
        }
    }

    /**
     * Server. He flies off now, or when the held picture of the blow is over.
     *
     * @param seconds real seconds until then
     */
    static void tearsOff(SpecialCast cast, LivingEntity target, float seconds) {
        if (!cast.gustHeard) {
            cast.gustHeard = true;
            LaterSound.play(target.level(), target.position(), BlowSounds.gustOfTheThrown(), target.getSoundSource(), Math.round(seconds / TICK));
        }
    }

    /** @param place 0 for the first blow of its kind in the clip, 1 for the last */
    static float volume(SpecialHit hit, float place) {
        return hit == SpecialHit.COUNTER_PUNCH ? FIRST_PUNCH + (LAST_PUNCH - FIRST_PUNCH) * place : 1.0F;
    }

    static float pitch(SpecialHit hit, float place) {
        return hit == SpecialHit.COUNTER_PUNCH ? FIRST_PITCH + (LAST_PITCH - FIRST_PITCH) * place : 1.0F;
    }
}
