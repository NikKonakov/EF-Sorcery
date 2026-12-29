package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayDeque;
import java.util.Deque;
import javax.annotation.Nullable;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/** Blocks that stay hanging where something went by fast: long and bright at first, then they shrink and tear apart. */
final class Wake {

    private static final double LASTS = 0.42;
    /** A piece is at least so long, in seconds and in blocks: more frames in a second make no finer wake. */
    private static final double PIECE_SECONDS = 0.0125;
    private static final double PIECE_BLOCKS = 0.02;

    private record Piece(Vec3 from, Vec3 to, float seconds, double torn, double thick, Vec3 aside) {}

    private final RandomSource random = RandomSource.create();
    private final Deque<Piece> pieces = new ArrayDeque<>();
    private final double wide;
    private final EffectColors colors;
    @Nullable private Vec3 last;
    private float lastAt;

    /** Of cursed energy. */
    Wake(double wide) {
        this(wide, EffectColors.CURSED_ENERGY);
    }

    Wake(double wide, EffectColors colors) {
        this.wide = wide;
        this.colors = colors;
    }

    /** It is here now. */
    void goesOn(Vec3 place, float seconds) {
        if (last == null) {
            last = place;
            lastAt = seconds;
        } else if (seconds - lastAt >= PIECE_SECONDS) {
            if (place.distanceTo(last) >= PIECE_BLOCKS) {
                pieces.addLast(new Piece(last, place, seconds, random.nextDouble(), 0.7 + 0.55 * random.nextDouble(),
                    new Vec3(random.nextDouble() - 0.5, random.nextDouble() - 0.3, random.nextDouble() - 0.5).scale(0.1)));
            }
            last = place;
            lastAt = seconds;
        }
    }

    /** It is not to be seen for a while: what comes after that begins anew, with nothing between the two places. */
    void breaksOff() {
        last = null;
    }

    /** @return whether anything of it is still seen */
    boolean draw(Brush brush, float seconds) {
        while (!pieces.isEmpty() && seconds - pieces.getFirst().seconds() >= LASTS) {
            pieces.removeFirst();
        }
        for (Piece piece : pieces) {
            double since = seconds - piece.seconds();
            if (piece.torn() < 1.3 * since) {
                continue;
            }
            double thick = wide * piece.thick() * (1.0 - since / LASTS);
            Vec3 way = piece.to().subtract(piece.from());
            brush.bar(piece.from().add(piece.aside()), piece.to().add(piece.aside()).add(way.scale(0.25)), thick, thick, colors,
                since < 0.05 ? 2 : since < 0.14 ? 1 : since < 0.28 ? 0 : -1);
        }
        return !pieces.isEmpty();
    }
}
