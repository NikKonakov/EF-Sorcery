package com.sorcery.epicfightsorcery.special;

/**
 * The special moves of the bare-hand fighting styles (build plan
 * {@code docs/plans/divergent-fist-v0.1.md}, block 3; the author picked them on Dec 23). One key,
 * Epic Fight's own key for a weapon's skill, starts all of them; which one comes depends on the
 * style and on what the player is doing ({@link SpecialRules#pick}).
 * <p>
 * Plain Java without a Minecraft import, so the rules can be tested without the game.
 */
public enum SpecialMove {
    /** Plain style, standing: sinks onto the rear foot, goes in with two long steps, one when somebody is near, and both palms send everybody in front of him away. */
    TWO_HAND_PUSH("two_hand_push", 0.0F, 0.0F),
    /** Plain style, out of a sprint: a jump, a turn to the right in the air, and the left leg goes straight through the enemy, the body one line with it. */
    FLYING_KICK("flying_kick", 0.0F, 0.0F),
    /** Plain style, in the air: the leg goes up beside his head and the heel comes down with the whole fall on the enemy and on the floor. */
    AXE_KICK("axe_kick", 0.0F, 0.0F),
    /** Plain style, after a hit of its series: a short block, then the answer: right jab, left jab, and a right hook that throws the enemy to his left. */
    RETURN_BLOW("return_blow", 0.15F, 0.50F),
    /**
     * Plain style, after a hit of its series with "left" or "right" held: a roll to that side, both hands on the floor with the back up and to
     * the enemy, and hands and one leg push the other heel into his chest. It costs stamina.
     */
    BACK_KICK("back_kick", 0.0F, 0.0F),
    /** Plain style, running: covered by both forearms he runs the enemy over: one collision, no punch. */
    GUARD_CRASH("guard_crash", 0.40F, 1.85F),
    /** Step-in, standing: long wind-up, one lunge, one straight. */
    FINAL_BLOW("final_blow", 0.0F, 0.0F),
    /** Step-in, running: a slide. Whoever the sole touches gets a kick with both feet. */
    SLIDE("slide", 0.0F, 0.0F),
    /**
     * Step-in, standing or after a combo hit, with "left" or "right" held, never out of a run: his head slips out of the line, and out of
     * the crouch comes a short hook under the ribs. The enemy folds over it and stays where he is.
     */
    LIVER_BLOW("liver_blow", 0.0F, 0.0F),
    /**
     * Step-in, after a hit of the series before the last one, no key held: steps in, and the knee goes up under the chin. It goes through a raised
     * guard, so it follows a hit that was blocked too, with any key.
     */
    KNEE_UP("knee_up", 0.0F, 0.0F),
    /**
     * Put aside ({@link PutAside}). Step-in, standing or after a combo hit, with "left" or "right" held: slips aside, and a cartwheel kicks
     * the enemy over that way.
     */
    CARTWHEEL_KICK("cartwheel_kick", 0.0F, 0.0F),
    /**
     * Step-in, with "sneak" held, standing or after a combo hit: a stance that waits. Whoever strikes at him from close by then meets nobody and gets
     * a hook, seventeen quick punches and one heavy one ({@link Counter}). When nobody strikes it is over, and he has lost time.
     */
    COUNTER_BARRAGE("counter_barrage", 0.0F, 0.0F),
    /**
     * Step-in, after the last hit of the series: he leaps two blocks high behind his right fist, and the enemy flies higher still.
     */
    RISING_UPPERCUT("rising_uppercut", 0.0F, 0.0F),
    /** Step-in, in the air: the right leg comes round from far behind while the upper body turns against it, and the enemy flies far away. */
    AIR_KICK("air_kick", 0.0F, 0.0F),
    /** Braced, standing: the hands joined into one fist come down on the floor, and it bursts around them. */
    GROUND_BLOW("ground_blow", 0.0F, 0.0F),
    /** Braced, running: both soles first. */
    DROPKICK("dropkick", 0.0F, 0.0F),
    /** Braced, out of a jump: he throws himself behind his right arm, and everybody in front of him turns over it onto his back ({@link Lariat}). */
    AIR_LARIAT("air_lariat", 0.0F, 0.0F),
    /** Braced, after a fall of four blocks: drops like a stone, with the elbow first ({@link AirDrop}). */
    ELBOW_DROP("elbow_drop", 0.0F, 0.0F),
    /** Braced, after the last hit of the combo: both arms go round at his sides, meet over the enemy and drive him into the floor. */
    HAMMER("hammer", 0.0F, 0.0F),
    /** Braced, after a combo hit: steps in between the enemy's feet and goes through him with the back of the shoulder. */
    SHOULDER_SHOVE("shoulder_shove", 0.0F, 0.0F),
    /** Braced, after a combo hit with "left" or "right" held: a step out to that side, and the whole arm goes round through everybody there. */
    SIDE_SWEEP("side_sweep", 0.0F, 0.0F),
    /** Braced, with "sneak" held, standing or after a combo hit: he sets himself, lets one blow come, slides half a block and strikes back twice as hard. */
    BRACE_ANSWER("brace_answer", 0.0F, 0.0F),
    /** Folding, running, no hit has landed: a wind-up the enemy can see, then the same leap as {@link #CHASE_FORWARD}. */
    CHASE_START("chase_start", 0.0F, 0.0F),
    /** Folding, after a combo hit before the last: he leaps after the enemy, turns once in the air and kicks his chest. */
    CHASE_FORWARD("chase_forward", 0.0F, 0.0F),
    /** Folding, after {@link #CHASE_FORWARD}: sinks under the enemy, somersault with the foot under his chin. */
    CHASE_UP("chase_up", 0.0F, 0.0F),
    /**
     * Folding, after the knee out of a run and after the kick in the air: he hangs over the enemy and goes along with him with
     * seven quick kicks, a somersault, and the heel drives him into the floor, off which he bounces: the series can go on.
     */
    CHASE_STORM("chase_storm", 0.0F, 0.0F),
    /** Folding, after {@link #CHASE_UP}: pushes off the enemy, rises once more, the heel comes down. */
    CHASE_DOWN("chase_down", 0.0F, 0.0F),
    /** Folding, after a combo hit with "left" or "right" held, also after one that a shield stopped: a short step aside, round the enemy, and the outer leg into his back. */
    CHASE_ROUND("chase_round", 0.0F, 0.0F),
    /** Folding, after a combo hit with "back" held: steps on the enemy, pushes off with both legs and is out of reach. */
    CHASE_OFF("chase_off", 0.0F, 0.0F),
    /** Put aside ({@link PutAside}). Folding, after a combo hit with "sneak" held: down on his hands, one leg sweeps everybody round him. */
    CHASE_LOW("chase_low", 0.0F, 0.0F),
    /** Folding, after the last hit of the combo: shoots off the floor and drives his forehead into the enemy's face. */
    CHASE_HEADBUTT("chase_headbutt", 0.0F, 0.0F),
    /** Folding, in the air: a short hop up with a roll, then feet and fists break the floor. */
    CHASE_STOMP("chase_stomp", 0.0F, 0.0F),
    /** Folding, standing, no hit has landed: a second of wind-up, then a spinning top on his hands; the last kick throws everybody round him. */
    CHASE_TOP("chase_top", 0.0F, 0.0F);

    private final String id;
    private final float blockFrom;
    private final float blockUntil;

    SpecialMove(String id, float blockFrom, float blockUntil) {
        this.id = id;
        this.blockFrom = blockFrom;
        this.blockUntil = blockUntil;
    }

    /** The name in the fight log's file. */
    public String id() {
        return id;
    }

    /** The name a tester reads, for example "Return blow". */
    public String words() {
        String words = id.replace('_', ' ');
        return Character.toUpperCase(words.charAt(0)) + words.substring(1);
    }

    /** True for the leaps of Mahito's chase ({@link ChaseRules}). */
    public boolean isLeap() {
        return switch (this) {
            case CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_STORM, CHASE_DOWN, CHASE_ROUND, CHASE_OFF, CHASE_LOW, CHASE_HEADBUTT,
                 CHASE_STOMP, CHASE_TOP -> true;
            default -> false;
        };
    }

    /**
     * True while the forearms are up in this move: a blow from the front is stopped then.
     *
     * @param clipSeconds how far the move's first clip has played
     */
    public boolean blocksAt(float clipSeconds) {
        return clipSeconds >= blockFrom && clipSeconds < blockUntil;
    }
}
