package com.sorcery.epicfightsorcery.client.fx;

import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * He has waited for this blow. The Powerhouse takes it on his body: the air is pressed flat between the two and bursts to the sides. The
 * Brawler lets it go past: one long line runs by his head. Both say the same thing, that the answer comes now.
 */
final class ReadyAnswer implements DrawnEffect {

    private static final double LASTS = 0.27;
    private static final int WEDGES = 9;
    private static final double OPEN = 0.40;
    private static final double LONG = 0.62;
    private static final double GOES_BY = 3.0;
    /** Out of his own eyes it is so much wider open and so much thinner: the enemy stands in the middle of it. */
    private static final double OPENS_FOR_HIM = 1.55;
    private static final double THIN_FOR_HIM = 0.45;
    private static final double FARTHER_ASIDE_FOR_HIM = 0.30;

    private final Vec3 meets;
    /** From him to the one who struck, level and one block long. */
    private final Vec3 toHim;
    private final Vec3 aside;
    private final boolean goesPast;
    private final AirLook look;
    private final BooleanSupplier ownEyes;

    static void at(@Nullable Entity player, @Nullable LivingEntity attacker, boolean goesPast) {
        if (player != null && attacker != null && EffectSwitches.READY_ANSWER.isOn()) {
            DrawnEffects.start(new ReadyAnswer(player.position().add(0.0, player.getBbHeight() * (goesPast ? 0.86 : 0.70), 0.0),
                attacker.position().subtract(player.position()), goesPast, AirLook.of(player),
                () -> player instanceof LivingEntity living && LimbPlace.isHisOwnView(living)), 0.0F);
        }
    }

    ReadyAnswer(Vec3 meets, Vec3 toHim, boolean goesPast, AirLook look, BooleanSupplier ownEyes) {
        Vec3 level = toHim.multiply(1.0, 0.0, 1.0);
        this.toHim = level.lengthSqr() < 1.0E-4 ? new Vec3(0.0, 0.0, 1.0) : level.normalize();
        this.aside = this.toHim.cross(new Vec3(0.0, 1.0, 0.0)).normalize();
        this.meets = meets;
        this.goesPast = goesPast;
        this.look = look;
        this.ownEyes = ownEyes;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        double age = Splinter.stepped(seconds) / LASTS;
        if (age >= 1.0) {
            return false;
        }
        if (goesPast) {
            goesPast(brush, age, seconds / LASTS);
        } else {
            isPressed(brush, age);
        }
        return true;
    }

    /** Wedges in the plane between the two, longest to the sides, and open in the middle. */
    private void isPressed(Brush brush, double age) {
        boolean own = ownEyes.getAsBoolean();
        Vec3 middle = meets.add(toHim.scale(own ? 0.8 : 0.42));
        double open = own ? OPENS_FOR_HIM : 1.0;
        double thin = own ? THIN_FOR_HIM : 1.0;
        for (int i = 0; i < WEDGES; i++) {
            double angle = 2.0 * Math.PI * (i + 0.4 * Splinter.chance(5, i)) / WEDGES;
            Vec3 out = aside.scale(Math.cos(angle) * 1.25).add(0.0, Math.sin(angle), 0.0);
            double length = LONG * (0.6 + 0.6 * Splinter.chance(6, i)) * (1.0 - age * age);
            Vec3 head = middle.add(out.scale((OPEN + 0.34 * age) * open));
            new Splinter(head, head.add(out.scale(length)), 0.17 * thin * (1.0 - 0.6 * age), true).draw(brush, look.colors());
        }
    }

    /** A long line past his ear and two shreds beside it. The first goes the whole way, the others hang back. */
    private void goesPast(Brush brush, double age, double runs) {
        double gone = 1.0 - Math.pow(1.0 - Math.min(1.0, runs), 2.5);
        boolean own = ownEyes.getAsBoolean();
        double thin = own ? THIN_FOR_HIM : 1.0;
        for (int i = 0; i < 3; i++) {
            Vec3 beside = meets.add(aside.scale(0.36 + 0.09 * i + (own ? FARTHER_ASIDE_FOR_HIM : 0.0))).add(0.0, 0.10 - 0.13 * i, 0.0);
            Vec3 head = beside.add(toHim.scale(1.1 - GOES_BY * gone * (1.0 - 0.22 * i)));
            double length = (1.9 - 0.45 * i) * Math.min(1.0, 0.35 + gone) * (1.0 - 0.8 * age);
            new Splinter(head, head.add(toHim.scale(length)), (i == 0 ? 0.12 : 0.06) * thin * (1.0 - 0.5 * age), false).draw(brush, look.colors());
        }
    }
}
