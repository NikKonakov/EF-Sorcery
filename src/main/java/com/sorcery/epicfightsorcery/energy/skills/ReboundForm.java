package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;

/**
 * How the flight of an enemy whom the player threw ends: the skill Rebound itself and its two variations. What they have in common, whom they
 * meet and how often, is asked once in {@link Rebound}; here stands only what differs.
 */
enum ReboundForm {
    /** A wall sends him back. */
    WALL(EnergySkill.REBOUND, " came back from the wall."),
    /** There is no wall, and a seal in the air sends him back like one. */
    SEAL(EnergySkill.PHANTOM_WALL, " came back from a seal in the air."),
    /** A wall holds him and hurts him once more. */
    CRUSH(EnergySkill.WALL_CRUSH, " is pressed to the wall.");

    private final EnergySkill skill;
    private final String logged;

    ReboundForm(EnergySkill skill, String logged) {
        this.skill = skill;
        this.logged = logged;
    }

    /** The one whose price is taken. */
    EnergySkill skill() {
        return this.skill;
    }

    float stunSeconds() {
        return (this == CRUSH ? SorceryConfig.ENERGY_SKILLS.wallCrushStunSeconds : SorceryConfig.ENERGY_SKILLS.reboundStunSeconds).get().floatValue();
    }

    /** For the fight log. */
    String words(String name) {
        return "Rebound: " + name + this.logged;
    }
}
