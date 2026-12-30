package com.sorcery.epicfightsorcery.client.fx;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The Cursed Shroud round his body: three broken hoops of cursed energy that turn against each other for as long as it lasts. They leave his figure
 * and his fists free, and from his own eyes only the lower ones are seen.
 */
final class ShroudLook implements DrawnEffect {

    private static final double TICKS_PER_SECOND = 20.0;
    private static final int PARTS = 12;
    /** Every third part is left out, or the hoops would look like a cage. */
    private static final int GAP = 3;
    /** Where the hoops are, as a share of his height. */
    private static final double[] HEIGHTS = {0.12, 0.45, 0.80};
    private static final double AWAY = 0.68;
    private static final double THICK = 0.07;
    private static final double TURNS = 5.0;
    private static final double COMES = 0.10;
    private static final double GOES = 0.20;

    /** Those that are round somebody now, for the moment one gives way to another skill. */
    private static final List<ShroudLook> ROUND = new ArrayList<>();

    private final LivingEntity player;
    private final double lasts;

    /** @param ticks 0 = it is taken back at once */
    static void at(@Nullable Entity somebody, int ticks) {
        ROUND.removeIf(look -> look.player == somebody || !DrawnEffects.isThere(look.player));
        if (somebody instanceof LivingEntity player && ticks > 0 && EffectSwitches.CURSED_SHROUD.isOn()) {
            ShroudLook look = new ShroudLook(player, ticks / TICKS_PER_SECOND);
            if (DrawnEffects.start(look, 0.0F)) {
                ROUND.add(look);
            }
        }
    }

    static void forgetAll() {
        ROUND.clear();
    }

    private ShroudLook(LivingEntity player, double lasts) {
        this.player = player;
        this.lasts = lasts;
    }

    @Override
    public boolean draw(Brush brush, float seconds, float partialTick) {
        if (seconds >= lasts || !DrawnEffects.isThere(player) || !ROUND.contains(this)) {
            ROUND.remove(this);
            return false;
        }
        double strength = Math.min(1.0, seconds / COMES) * Mth.clamp((lasts - seconds) / GOES, 0.0, 1.0);
        Vec3 feet = player.getPosition(partialTick);
        for (int hoop = 0; hoop < HEIGHTS.length; hoop++) {
            // From his own eyes the upper one would lie across the enemy.
            if (hoop == HEIGHTS.length - 1 && LimbPlace.isHisOwnView(player)) {
                continue;
            }
            double turn = seconds * TURNS * (hoop % 2 == 0 ? 1.0 : -1.0);
            Vec3 middle = feet.add(0.0, player.getBbHeight() * HEIGHTS[hoop], 0.0);
            for (int part = 0; part < PARTS; part++) {
                if (part % GAP != GAP - 1) {
                    brush.bar(middle.add(aside(part, turn)), middle.add(aside(part + 1, turn)), THICK * strength, THICK * strength, EffectColors.CURSED_ENERGY, hoop == 1 ? 2 : 1);
                }
            }
        }
        return true;
    }

    private static Vec3 aside(int part, double turn) {
        double angle = 2.0 * Math.PI * part / PARTS + turn;
        return new Vec3(AWAY * Math.cos(angle), 0.0, AWAY * Math.sin(angle));
    }
}
