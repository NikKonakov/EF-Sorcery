package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * The energy of a blow leaves the back of the one it met and scatters behind him like shot: tongues of blue fire and blocks, as far
 * and as wide as the burst really reaches, so that it shows who else is met.
 */
final class BurstThrough implements DrawnEffect {

    private static final int PIECES = 22;
    private static final double DRAG = 3.0;
    private static final float WAVE_LASTS = 0.32F;
    private static final float FLASH_LASTS = 0.28F;
    /** Pieces leave his back within so many seconds. */
    private static final double LEAVE_WITHIN = 0.06;

    /** @param leaves seconds after the burst */
    private record Piece(FlyingPiece flies, double leaves, boolean fire) {}

    /** Blue as the Focus, or violet as cursed energy. */
    private final boolean focus;
    private final Vec3 place;
    private final Vec3 way;
    private final List<Piece> pieces = new ArrayList<>();

    /**
     * @param way   away from the one who struck, one block long and level
     * @param reach blocks
     * @param wide  blocks across at the far end
     */
    static void at(Vec3 place, Vec3 way, double reach, double wide, int seed) {
        if (EffectSwitches.FIRE.isOn()) {
            DrawnEffects.start(new BurstThrough(place, way, reach, wide, true, RandomSource.create(seed)), 0.0F);
        }
    }

    /** The same in the violet of cursed energy: what a guard had kept ({@code energy/skills/StoredPulse}). */
    static void ofAGuard(Vec3 place, Vec3 way, double reach, double wide, int seed) {
        if (EffectSwitches.THORNS.isOn()) {
            DrawnEffects.start(new BurstThrough(place, way, reach, wide, false, RandomSource.create(seed)), 0.0F);
        }
    }

    private BurstThrough(Vec3 place, Vec3 way, double reach, double wide, boolean focus, RandomSource random) {
        this.focus = focus;
        this.place = place;
        this.way = way;
        int count = FlyingPiece.asMany(PIECES);
        Vec3 aside = new Vec3(-way.z, 0.0, way.x);
        for (int i = 0; i < count; i++) {
            // So far a piece has come when it is gone; the drag alone would let it fly a quarter further.
            double ahead = reach * (0.45 + 0.55 * random.nextDouble());
            double beside = (random.nextDouble() * 2.0 - 1.0) * (1.0 + (wide - 1.0) * ahead / Math.max(reach, 0.1)) / 2.0;
            Vec3 speed = way.scale(ahead).add(aside.scale(beside)).add(0.0, 0.35 * random.nextGaussian(), 0.0).scale(DRAG * 1.25);
            pieces.add(new Piece(new FlyingPiece(speed, 0.35F + 0.25F * random.nextFloat(), random.nextFloat() * 6.0F), LEAVE_WITHIN * random.nextDouble(), i % 3 != 0));
        }
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        boolean goesOn = seconds < WAVE_LASTS;
        if (seconds < WAVE_LASTS) {
            double age = seconds / WAVE_LASTS;
            double out = 1.0 - Math.pow(1.0 - age, 2.4);
            int picture = (int) (age * EffectSheet.WAVE_PICTURES);
            brush.wave(focus ? EffectSheet.wave(FightingStyle.STEP_IN, true, picture) : EffectSheet.energyWave(picture), place.add(way.scale(0.2 + 0.5 * out)), way,
                0.35 + 0.55 * out, 0.25 * (1.0 - 0.55 * age), 0.6);
        }
        if (!focus) {
            brush.energyRing(place.add(way.scale(0.2)), way, seconds / WAVE_LASTS, 0.25, 0.95, 0.20);
        } else if (seconds < FLASH_LASTS) {
            double across = 1.1 + 0.6 * seconds / FLASH_LASTS;
            brush.picture(EffectSheet.hit(FightingStyle.DIVERGENT, true, (int) (seconds / FLASH_LASTS * EffectSheet.HIT_PICTURES)),
                brush.nearer(place.add(way.scale(0.2)), 0.2), across, across, null, 0.0);
        }
        for (Piece piece : pieces) {
            double since = seconds - piece.leaves();
            double age = since / piece.flies().seconds();
            if (age >= 1.0) {
                continue;
            }
            goesOn = true;
            if (since < 0.0) {
                continue;
            }
            Vec3 at = piece.flies().at(place, since, DRAG, 0.0);
            if (piece.fire()) {
                brush.standing(EffectSheet.lick(!focus, (int) (age * EffectSheet.LICK_PICTURES)), at, 0.55 - 0.25 * age, piece.flies().speed());
            } else {
                float turned = piece.flies().turn() + (float) since * 7.0F;
                brush.block(at, 0.09 * (1.0 - 0.5 * age), new Quaternionf().rotationXYZ(turned, turned * 0.7F, piece.flies().turn()), focus ? EffectColors.FOCUS : EffectColors.CURSED_ENERGY);
            }
        }
        return goesOn;
    }
}
