package com.sorcery.epicfightsorcery.combat.special;

/**
 * What meets the enemy in each blow of a special, for the ear: a sole, a shin, a fist out of a leap, a forehead. {@link LandingSound} gives
 * each of them its sound. A new blow has to be named here, or the mod does not compile: that is how it cannot land with the sound of an
 * ordinary punch because nobody thought of it.
 * <p>
 * Plain Java without a Minecraft import.
 */
enum BlowContact {
    /** A fist or a palm: the hit of his style, by the kind of the blow. */
    OF_THE_STYLE,
    BELLY,
    CHEST,
    ALL_HIS_POWER,
    /** A sole of a heavy style, or of any style with a run behind it. */
    HEAVY_SOLE,
    /** A shin that whips in and lets the next leap follow. */
    SHIN,
    /** A kick of a light style that ends something. */
    LIGHT_SOLE,
    /** A fist of a light style with a leap, a run or a whole barrage behind it. */
    LEAPING_FIST,
    BONE,
    /** From above, and the floor stops it. */
    INTO_THE_FLOOR,
    RAM;

    /** What lies under the hit, once for each special. */
    enum Under {
        NOTHING,
        /** For a blow that throws its enemy, or lays him down with all of the fighter's weight. */
        WEIGHT,
        /** For a strong blow that does neither. */
        DEPTH
    }

    static BlowContact of(SpecialHit hit) {
        return switch (hit) {
            case BRACE_ANSWER -> BELLY;
            case SIDE_SWEEP -> CHEST;
            case FINAL_BLOW -> ALL_HIS_POWER;
            case FLYING_KICK, BACK_KICK, DROPKICK -> HEAVY_SOLE;
            case CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF -> SHIN;
            case SLIDE_KICK, CARTWHEEL_KICK, AIR_KICK, CHASE_STOMP, CHASE_STORM_HEEL, CHASE_TOP -> LIGHT_SOLE;
            case ZONE_GLIDE, ZONE_SHADOW, RISING_UPPERCUT, COUNTER_LAST, COUNTER_SHOT, AIR_KICK_FISTS, CHASE_RUSH -> LEAPING_FIST;
            case CHASE_HEADBUTT -> BONE;
            case AXE_KICK, GROUND_BLOW, DROPKICK_CHASE, HAMMER, ELBOW_DROP -> INTO_THE_FLOOR;
            case CRASH_RAM -> RAM;
            case TWO_HAND_PUSH, AXE_SPLASH, RETURN_RIGHT_JAB, RETURN_LEFT_JAB, RETURN_STRAIGHT, ZONE_BREACH, SLIDE_TOUCH, ZONE_ROLLER, LIVER_BLOW, KNEE_UP,
                 KNEE_HOOK, KNEE_FIST_DOWN, KNEE_CHIN, COUNTER_HOOK, COUNTER_PUNCH, GROUND_SPLASH, HAMMER_SPLASH, ELBOW_STOMP, ELBOW_SPLASH, AIR_LARIAT,
                 SHOULDER_SHOVE, CHASE_STORM_KICK, CHASE_LOW, CHASE_STOMP_SPLASH, CHASE_TOP_KICK -> OF_THE_STYLE;
        };
    }

    static Under under(SpecialHit hit) {
        if (hit == SpecialHit.FINAL_BLOW) {
            // Its own sound has a second of depth in it.
            return Under.NOTHING;
        }
        if (hit.soundsHeavy()) {
            return Under.WEIGHT;
        }
        return switch (hit) {
            case TWO_HAND_PUSH, AXE_KICK, CRASH_RAM, ZONE_GLIDE, GROUND_BLOW, DROPKICK_CHASE, HAMMER, ELBOW_DROP, SHOULDER_SHOVE, BRACE_ANSWER -> Under.DEPTH;
            default -> Under.NOTHING;
        };
    }

    /** Is its swing the heavy one? For what throws its enemy, and for what comes down from above with all of the fighter's weight. */
    static boolean tearsTheAir(SpecialHit hit) {
        return hit.soundsHeavy() || of(hit) == INTO_THE_FLOOR || of(hit) == RAM;
    }

    /** Is it a leg that is on its way? A knee is not: it goes a short way and tears no air. */
    static boolean isAKick(SpecialHit hit) {
        return switch (of(hit)) {
            case HEAVY_SOLE, SHIN, LIGHT_SOLE -> true;
            default -> hit == SpecialHit.AXE_KICK || hit == SpecialHit.CHASE_LOW || hit == SpecialHit.CHASE_STORM_KICK || hit == SpecialHit.CHASE_TOP_KICK;
        };
    }
}
