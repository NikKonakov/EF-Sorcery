package com.sorcery.epicfightsorcery.special;

import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

/**
 * The special moves of the bare-hand fighting styles (build plan
 * {@code docs/plans/divergent-fist-v0.1.md}, block 3). One key,
 * Epic Fight's own key for a weapon's skill, starts all of them; which one comes depends on the
 * style and on what the player is doing ({@link SpecialRules#pick}).
 * <p>
 * Each move names here what belongs to it alone: its phases and its blows. Its clips are in {@code registry/SpecialClips}.
 * <p>
 * Plain Java without a Minecraft import, so the rules can be tested without the game.
 */
public enum SpecialMove {
    /** Plain style, standing: sinks onto the rear foot, goes in with two long steps, one when somebody is near, and both palms send everybody in front of him away. */
    TWO_HAND_PUSH("two_hand_push", SpecialPhases.TWO_HAND_PUSH, SpecialHit.TWO_HAND_PUSH),
    /** Plain style, out of a sprint: a jump, a turn to the right in the air, and the left leg goes straight through the enemy, the body one line with it. */
    FLYING_KICK("flying_kick", SpecialPhases.FLYING_KICK, SpecialHit.FLYING_KICK),
    /** Plain style, in the air: the leg goes up beside his head and the heel comes down with the whole fall on the enemy and on the floor. */
    AXE_KICK("axe_kick", SpecialPhases.AXE_KICK, SpecialHit.AXE_KICK),
    /** Plain style, after a hit of its series: a short block, then the answer: right jab, left jab, and a right hook that throws the enemy to his left. */
    RETURN_BLOW("return_blow", SpecialPhases.RETURN_BLOW, 0.15F, 0.50F, SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT),
    /**
     * Plain style, with "sneak" held, standing or after a hit of its series: he waits behind his raised forearms. A blow from the front that he catches
     * there costs him nothing, and the three blows of {@link #RETURN_BLOW} follow by themselves ({@link AnswerStance}).
     */
    ANSWER_STANCE("answer_stance", SpecialPhases.ANSWER_STANCE, SpecialHit.RETURN_RIGHT_JAB, SpecialHit.RETURN_LEFT_JAB, SpecialHit.RETURN_STRAIGHT),
    /**
     * Plain style, after a hit of its series with "left" or "right" held: a roll to that side, both hands on the floor with the back up and to
     * the enemy, and hands and one leg push the other heel into his chest. It costs stamina.
     */
    BACK_KICK("back_kick", SpecialPhases.BACK_KICK, SpecialHit.BACK_KICK),
    /** Plain style, running: covered by both forearms he runs the enemy over: one collision, no punch. */
    GUARD_CRASH("guard_crash", SpecialPhases.GUARD_CRASH, 0.40F, 1.85F, SpecialHit.CRASH_RAM),
    /** Step-in, standing: long wind-up, one lunge, one straight. */
    FINAL_BLOW("final_blow", SpecialPhases.FINAL_BLOW, SpecialHit.FINAL_BLOW),
    /** Step-in, running: a slide. Whoever the sole touches gets a kick with both feet. */
    SLIDE("slide", SpecialPhases.SLIDE, SpecialHit.SLIDE_TOUCH, SpecialHit.SLIDE_KICK),
    /**
     * Step-in, standing or after a combo hit, with "left" or "right" held, never out of a run: his head slips out of the line, and out of
     * the crouch comes a short hook under the ribs. The enemy folds over it and stays where he is.
     */
    LIVER_BLOW("liver_blow", SpecialPhases.LIVER_BLOW, SpecialHit.LIVER_BLOW),
    /**
     * Step-in, after a hit of the series before the last one, no key held: steps in, and the knee goes up under the chin. It goes through a raised
     * guard, so it follows a hit that was blocked too, with any key.
     */
    KNEE_UP("knee_up", SpecialPhases.KNEE_UP, SpecialHit.KNEE_UP),
    /**
     * Put aside ({@link PutAside}). Step-in, standing or after a combo hit, with "left" or "right" held: slips aside, and a cartwheel kicks
     * the enemy over that way.
     */
    CARTWHEEL_KICK("cartwheel_kick", SpecialPhases.CARTWHEEL_KICK, SpecialHit.CARTWHEEL_KICK),
    /**
     * Step-in, with "sneak" held, standing or after a combo hit: a stance that waits. Whoever strikes at him from close by then meets nobody and gets
     * a hook, seventeen quick punches and one heavy one ({@link Counter}). When nobody strikes it is over, and he has lost time.
     */
    COUNTER_BARRAGE("counter_barrage", SpecialPhases.COUNTER_STANCE, quickOnesAndALast(List.of(SpecialHit.COUNTER_HOOK), 17, SpecialHit.COUNTER_PUNCH, SpecialHit.COUNTER_LAST)),
    /**
     * Step-in, after the last hit of the series: he leaps two blocks high behind his right fist, and the enemy flies higher still.
     */
    RISING_UPPERCUT("rising_uppercut", SpecialPhases.RISING_UPPERCUT, SpecialHit.RISING_UPPERCUT),
    /** Step-in, in the air: the right leg comes round from far behind while the upper body turns against it, and the enemy flies far away. */
    AIR_KICK("air_kick", SpecialPhases.AIR_KICK, SpecialHit.AIR_KICK),
    /** Braced, standing: the hands joined into one fist come down on the floor, and it bursts around them. */
    GROUND_BLOW("ground_blow", SpecialPhases.GROUND_BLOW, SpecialHit.GROUND_BLOW),
    /** Braced, running: both soles first. */
    DROPKICK("dropkick", SpecialPhases.DROPKICK, SpecialHit.DROPKICK),
    /** Braced, out of a jump: he throws himself behind his right arm, and everybody in front of him turns over it onto his back ({@link Lariat}). */
    AIR_LARIAT("air_lariat", SpecialPhases.AIR_LARIAT, SpecialHit.AIR_LARIAT),
    /** Braced, after a fall of four blocks: drops like a stone, with the elbow first ({@link AirDrop}). */
    ELBOW_DROP("elbow_drop", SpecialPhases.ELBOW_DROP, SpecialHit.ELBOW_DROP),
    /** Braced, after the last hit of the combo: both arms go round at his sides, meet over the enemy and drive him into the floor. */
    HAMMER("hammer", SpecialPhases.HAMMER, SpecialHit.HAMMER),
    /** Braced, after a combo hit: steps in between the enemy's feet and goes through him with the back of the shoulder. */
    SHOULDER_SHOVE("shoulder_shove", SpecialPhases.SHOULDER_SHOVE, SpecialHit.SHOULDER_SHOVE),
    /** Braced, after a combo hit with "left" or "right" held: a step out to that side, and the whole arm goes round through everybody there. */
    SIDE_SWEEP("side_sweep", SpecialPhases.SIDE_SWEEP, SpecialHit.SIDE_SWEEP),
    /** Braced, with "sneak" held, standing or after a combo hit: he sets himself, lets one blow come, slides half a block and strikes back twice as hard. */
    BRACE_ANSWER("brace_answer", SpecialPhases.BRACE_ANSWER, SpecialHit.BRACE_ANSWER),
    /** Folding, running, no hit has landed: a wind-up the enemy can see, then the same leap as {@link #CHASE_FORWARD}. */
    CHASE_START("chase_start", SpecialPhases.CHASE_START, SpecialHit.CHASE_START),
    /** Folding, after a combo hit before the last: he leaps after the enemy, turns once in the air and kicks his chest. */
    CHASE_FORWARD("chase_forward", SpecialPhases.CHASE_LEAP, SpecialHit.CHASE_FORWARD),
    /** Folding, after {@link #CHASE_FORWARD}: sinks under the enemy, somersault with the foot under his chin. */
    CHASE_UP("chase_up", SpecialPhases.CHASE_LEAP, SpecialHit.CHASE_UP),
    /**
     * Folding, after the knee out of a run and after the kick in the air: he hangs over the enemy and goes along with him with
     * seven quick kicks, a somersault, and the heel drives him into the floor, off which he bounces: the series can go on.
     */
    CHASE_STORM("chase_storm", SpecialPhases.CHASE_STORM, quickOnesAndALast(List.of(), 7, SpecialHit.CHASE_STORM_KICK, SpecialHit.CHASE_STORM_HEEL)),
    /** Folding, after {@link #CHASE_UP}: pushes off the enemy, rises once more, the heel comes down. */
    CHASE_DOWN("chase_down", SpecialPhases.CHASE_DOWN, SpecialHit.CHASE_DOWN),
    /** Folding, after a combo hit with "left" or "right" held, also after one that a shield stopped: a short step aside, round the enemy, and the outer leg into his back. */
    CHASE_ROUND("chase_round", SpecialPhases.CHASE_ROUND, SpecialHit.CHASE_ROUND),
    /** Folding, after a combo hit with "back" held: steps on the enemy, pushes off with both legs and is out of reach. */
    CHASE_OFF("chase_off", SpecialPhases.CHASE_OFF, SpecialHit.CHASE_OFF),
    /** Put aside ({@link PutAside}). Folding, after a combo hit with "sneak" held: down on his hands, one leg sweeps everybody round him. */
    CHASE_LOW("chase_low", SpecialPhases.CHASE_LOW, SpecialHit.CHASE_LOW),
    /** Folding, after the last hit of the combo: shoots off the floor and drives his forehead into the enemy's face. */
    CHASE_HEADBUTT("chase_headbutt", SpecialPhases.CHASE_HEADBUTT, SpecialHit.CHASE_HEADBUTT),
    /** Folding, in the air: a short hop up with a roll, then feet and fists break the floor. */
    CHASE_STOMP("chase_stomp", SpecialPhases.CHASE_STOMP, SpecialHit.CHASE_STOMP),
    /** Folding, standing, no hit has landed: a second of wind-up, then a spinning top on his hands; the last kick throws everybody round him. */
    CHASE_TOP("chase_top", SpecialPhases.CHASE_TOP, quickOnesAndALast(List.of(), 5, SpecialHit.CHASE_TOP_KICK, SpecialHit.CHASE_TOP));

    private final String id;
    private final SpecialPhases phases;
    private final float blockFrom;
    private final float blockUntil;
    private final List<SpecialHit> hits;

    SpecialMove(String id, SpecialPhases phases, SpecialHit... hits) {
        this(id, phases, List.of(hits));
    }

    SpecialMove(String id, SpecialPhases phases, List<SpecialHit> hits) {
        this(id, phases, 0.0F, 0.0F, hits);
    }

    /** With the forearms up between two moments of its first clip, in seconds ({@link #blocksAt}). */
    SpecialMove(String id, SpecialPhases phases, float blockFrom, float blockUntil, SpecialHit... hits) {
        this(id, phases, blockFrom, blockUntil, List.of(hits));
    }

    SpecialMove(String id, SpecialPhases phases, float blockFrom, float blockUntil, List<SpecialHit> hits) {
        this.id = id;
        this.phases = phases;
        this.blockFrom = blockFrom;
        this.blockUntil = blockUntil;
        this.hits = hits;
    }

    private static List<SpecialHit> quickOnesAndALast(List<SpecialHit> before, int howMany, SpecialHit quick, SpecialHit last) {
        return Stream.of(before, Collections.nCopies(howMany, quick), List.of(last)).flatMap(List::stream).toList();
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

    /**
     * How long its phases last. Two moves have another row beside it: the first leap of the chase out of a run
     * ({@link SpecialPhases#CHASE_RUN}) and the storm of kicks off the floor ({@link SpecialPhases#CHASE_STORM_HOP}).
     */
    public SpecialPhases phases() {
        return phases;
    }

    /** What one enemy gets who takes the whole move, blow by blow. */
    public List<SpecialHit> hits() {
        return hits;
    }

    /**
     * The special whose blows it strikes: itself, but for the answer stance, which is a second way into Return Blow. So the two have one rest, one
     * icon and one count of kills.
     */
    public SpecialMove strikesAs() {
        return this == ANSWER_STANCE ? RETURN_BLOW : this;
    }

    /** Does he stand and wait for the enemy's blow? With none, or a late one, he has lost time. Its answer is a Black Flash without Focus too. */
    public boolean waitsForABlow() {
        return this == ANSWER_STANCE || this == COUNTER_BARRAGE || this == BRACE_ANSWER;
    }

    /** Is it another move in the Zone ({@link ZoneGlide}, {@link ZoneShadow})? For the book, which marks it; the server asks the form itself. */
    public boolean hasAFormInTheZone() {
        return this == SLIDE || this == CHASE_START;
    }

    /** True for the leaps of the Trickster's chase ({@link ChaseRules}). */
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
