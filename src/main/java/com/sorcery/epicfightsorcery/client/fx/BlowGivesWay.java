package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * In the second set a Black Flash begins with a moment of near silence, and the blow it comes with would sound right through it. So the hit of
 * that blow, and the weight or the depth under it, give way to the Black Flash, which has both in its own sound. It is louder for it as well: the game turns
 * everything down as long as the sum is too loud for the speakers, and the three together are.
 * <p>
 * The two come from different places in the mod and in either order, so what began just before the Black Flash is stopped and what begins just
 * after it is left out.
 *
 * @param <S> a sound that is being played
 */
final class BlowGivesWay<S> {

    /** The Black Flash of an ordinary attack waits for the arm in the picture, a few pictures after its hit was heard. */
    static final long WITHIN_MILLIS = 150;
    /** Another fighter's blow beside it stays. */
    static final double WITHIN_BLOCKS = 2.0;
    private static final long NEVER = Long.MIN_VALUE / 2;

    private record Begun<S>(S sound, long at, Vec3 place) {}

    private final List<Begun<S>> begun = new ArrayList<>();
    private long flashAt = NEVER;
    private Vec3 flashPlace = Vec3.ZERO;

    /** The hits of the mod's own blows. That of Final Blow stays: it is lower and heavier than the Black Flash itself. */
    static boolean isABlow(ResourceLocation sound) {
        String name = sound.getPath();
        return sound.getNamespace().equals(EpicFightSorcery.MOD_ID) && (name.startsWith("hit.") && !name.equals("hit.final") || name.equals("impact.weight") || name.equals("impact.depth"));
    }

    /** The hit of a blow is about to be played. @return whether it is left out */
    boolean isLeftOut(S sound, long now, Vec3 place) {
        if (now - flashAt <= WITHIN_MILLIS && isNear(place, flashPlace)) {
            return true;
        }
        begun.removeIf(before -> now - before.at() > WITHIN_MILLIS);
        begun.add(new Begun<>(sound, now, place));
        return false;
    }

    /** A Black Flash is about to be played. @return what has to stop for it */
    List<S> flashLands(long now, Vec3 place) {
        flashAt = now;
        flashPlace = place;
        List<S> stopped = begun.stream().filter(before -> now - before.at() <= WITHIN_MILLIS && isNear(before.place(), place)).map(Begun::sound).toList();
        begun.clear();
        return stopped;
    }

    private static boolean isNear(Vec3 one, Vec3 other) {
        return one.distanceToSqr(other) <= WITHIN_BLOCKS * WITHIN_BLOCKS;
    }
}
