package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

/**
 * How each fighting style tears the air: Base in one clean blade, the Brawler in shreds, the Powerhouse in broad pieces with blunt
 * ends, the Trickster twice and in a curve. Every effect of torn air asks here, so a style is known by its shape and not only by its colour.
 */
enum AirLook {
    BASE(FightingStyle.DIVERGENT, 1.0, 7, 0.0, false, List.of(new Strand(1.0, 0.22, 0.0, 1))),
    BRAWLER(FightingStyle.STEP_IN, 0.7, 10, 0.0, false,
        List.of(new Strand(1.10, 0.075, 0.0, 2), new Strand(0.92, 0.11, 0.05, 3), new Strand(0.72, 0.07, 0.12, 2), new Strand(0.50, 0.05, 0.22, 2))),
    POWERHOUSE(FightingStyle.BRACED, 1.7, 6, 0.0, true, List.of(new Strand(1.0, 0.28, 0.0, 3), new Strand(0.55, 0.16, 0.10, 2))),
    TRICKSTER(FightingStyle.FOLDING, 0.9, 8, 1.5, false, List.of(new Strand(1.06, 0.13, 0.0, 1), new Strand(0.60, 0.13, 0.08, 1)));

    /**
     * One strip behind a limb.
     *
     * @param along  where on the limb it hangs: 0 = the elbow or the knee, 1 = the knuckles or the instep
     * @param wide   in blocks
     * @param later  it begins so far behind the limb, as a share of the whole way
     * @param pieces it is torn into so many
     */
    record Strand(double along, double wide, double later, int pieces) {}

    private final FightingStyle style;
    /** Its lines are so many times as wide as those of Base. */
    final double wide;
    /** So many lines round a body or a fist. */
    final int lines;
    /** So far round, in radians, a line turns on its way inwards. */
    final double curve;
    /** Its pieces end as if broken off, and not in a point. */
    final boolean blunt;
    final List<Strand> strands;

    AirLook(FightingStyle style, double wide, int lines, double curve, boolean blunt, List<Strand> strands) {
        this.style = style;
        this.wide = wide;
        this.lines = lines;
        this.curve = curve;
        this.blunt = blunt;
        this.strands = strands;
    }

    EffectColors colors() {
        return EffectColors.of(style);
    }

    /** That of a player's fighting style; Base for anybody without one. */
    static AirLook of(Entity somebody) {
        return somebody instanceof Player player ? SorceryPlayers.fightingStyleInUse(player).map(AirLook::of).orElse(BASE) : BASE;
    }

    static AirLook of(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> BASE;
            case STEP_IN -> BRAWLER;
            case BRACED -> POWERHOUSE;
            case FOLDING -> TRICKSTER;
        };
    }
}
