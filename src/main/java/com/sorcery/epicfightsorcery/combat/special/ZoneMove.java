package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.Arrays;
import java.util.Optional;

/**
 * What the special out of a run becomes in the state after a Black Flash, one for each style ({@link ZoneForm}): the one table that the server, the screen and
 * the book ask. For the player they are the Zone specials; the zone attack is something else, the sweep out of the block
 * ({@code combat/defense/GuardZone}). Plain Java without a Minecraft import.
 */
public enum ZoneMove {
    /** The Brawler: a stance, a glide that the player steers, a fist ({@link ZoneGlide}). */
    GLIDE("zone_glide", FightingStyle.STEP_IN, SpecialMove.SLIDE, SpecialPhases.ZONE_GLIDE, 0.35F, false, false),
    /** The Trickster: he picks one, is gone and strikes right in front of that one ({@link ZoneShadow}). */
    SHADOW("zone_shadow", FightingStyle.FOLDING, SpecialMove.CHASE_START, SpecialPhases.ZONE_SHADOW, 0.70F, true, true),
    /** The Powerhouse: the shoulder first, everybody he meets goes along, and both fists throw the heap apart ({@link ZoneRoller}). */
    ROLLER("zone_roller", FightingStyle.BRACED, SpecialMove.DROPKICK, SpecialPhases.ZONE_ROLLER, 0.55F, false, false),
    /** Base: a run behind the crossed forearms, which stop what comes from the front, and a fist ({@link ZoneBreach}). */
    BREACH("zone_breach", FightingStyle.DIVERGENT, SpecialMove.FLYING_KICK, SpecialPhases.ZONE_BREACH, 0.45F, false, false);

    private final String id;
    private final FightingStyle style;
    private final SpecialMove inPlaceOf;
    private final SpecialPhases phases;
    private final float untilTheBlow;
    private final boolean needsSomebody;
    private final boolean onlyOutOfARun;

    /**
     * @param inPlaceOf     the special that the key gives everywhere else
     * @param untilTheBlow  seconds after its attack until the blow has landed, and a tick or two for the connection
     * @param needsSomebody it comes only when somebody is there to be picked
     * @param onlyOutOfARun he has to run still when it begins; the others come too when he has stopped while the special waited for the Focus
     */
    ZoneMove(String id, FightingStyle style, SpecialMove inPlaceOf, SpecialPhases phases, float untilTheBlow, boolean needsSomebody, boolean onlyOutOfARun) {
        this.id = id;
        this.style = style;
        this.inPlaceOf = inPlaceOf;
        this.phases = phases;
        this.untilTheBlow = untilTheBlow;
        this.needsSomebody = needsSomebody;
        this.onlyOutOfARun = onlyOutOfARun;
    }

    /** What this style has. */
    public static Optional<ZoneMove> of(FightingStyle style) {
        return Arrays.stream(values()).filter(move -> move.style == style).findFirst();
    }

    /** What this special becomes; empty for one that is the same in the Zone. */
    public static Optional<ZoneMove> inPlaceOf(SpecialMove special) {
        return Arrays.stream(values()).filter(move -> move.inPlaceOf == special).findFirst();
    }

    /** The name of its icon and of its line on the screen. */
    public String id() {
        return id;
    }

    public FightingStyle style() {
        return style;
    }

    public SpecialMove inPlaceOf() {
        return inPlaceOf;
    }

    public SpecialPhases phases() {
        return phases;
    }

    public float untilTheBlow() {
        return untilTheBlow;
    }

    public boolean needsSomebody() {
        return needsSomebody;
    }

    public boolean onlyOutOfARun() {
        return onlyOutOfARun;
    }
}
