package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;

/**
 * How long the phases of the special moves last: one part of the config
 * section {@code special.phases} for each row here, with these defaults. They are first guesses from the
 * proposal he took as a start; he picks the final numbers while he plays.
 * <p>
 * The leaps forward, up and down after a hit share one row: they are three pictures of one step in the Trickster's chase.
 * <p>
 * Plain Java without a Minecraft import.
 */
public enum SpecialPhases {
    /** The same with the bound and with one step: the short clip gathers for longer. */
    TWO_HAND_PUSH("twoHandPush", new Lengths(0.83F, 0.10F, 0.30F, 0.50F, 0.95F)),
    /**
     * Its attack is the flight, from the jump to the kick. After a hit he lands and catches his balance before he can do anything. Not
     * "flyingKick": a file with the times of the shorter landing would cut that off.
     */
    FLYING_KICK("flyingKickLands", new Lengths(0.75F, 0.40F, 0.65F, 0.75F, 1.43F), 5.0F),
    /** Its wind-up is that of a jump. Out of a deeper fall he waits with the leg up until the floor is near. */
    AXE_KICK("axeKick", new Lengths(0.55F, 0.12F, 0.40F, 0.60F, 0.95F)),
    /** Not named "returnBlow" or "returnSeries" in the config: a file with the times of before would play its last wind-up too fast. */
    RETURN_BLOW("returnHeavy", new Lengths(0.60F, 1.00F, 0.30F, 0.50F, 0.80F)),
    /** The stance before it. Its attack is the time in which he catches a blow; the endlag comes when nobody struck. */
    ANSWER_STANCE("answerStance", new Lengths(0.20F, 1.05F, 0.50F, 0.50F, 0.50F)),
    /**
     * Roll, hands on the floor and kick in one. On his feet again after a hit; after a miss he lies on his belly. Not "backKick", and below not "liverBlow"
     * and "sideSweep": a file with the times of the ones that hardly left the line would play these too fast.
     */
    BACK_KICK("backKickAside", new Lengths(0.667F, 0.08F, 0.55F, 0.60F, 1.00F)),
    /** Not "guardCrash": a file with the times of the shorter one of before would play this too fast. */
    GUARD_CRASH("guardCharge", new Lengths(1.05F, 0.80F, 0.30F, 0.60F, 0.90F), 7.2F),
    /** Not "finalBlow" and "finalBlowLong": a file with the times of the shorter ones of before would play this too fast. */
    FINAL_BLOW("finalBlowWeight", new Lengths(2.00F, 0.20F, 0.40F, 0.40F, 1.10F)),
    /**
     * Not "slideGlide" and "slideRush": a file with the times of the slower ones of before would play this too slowly, and one with "slideStrides"
     * would cut the landing off. Its blocks are those with the sole out. After its kick he goes on with the series before he can do anything else.
     */
    SLIDE("slideLands", new Lengths(0.85F, 0.60F, 0.61F, 0.80F, 1.38F), 7.2F, 0.39F),
    /** The slide with Focus: into the sprinter's start, the run up to where he is gone, and the stop when nobody is there any more. */
    VANISHING_SPRINT("vanishingSprint", new Lengths(0.62F, 0.30F, 0.92F, 0.92F, 0.92F)),
    /**
     * The slide without Focus in the Zone ({@link ZoneGlide}). From the press to the burst, of which only the stance is made longer or shorter;
     * the glide up to the blow; and the endlags of the blow.
     */
    ZONE_GLIDE("zoneGlide", new Lengths(1.60F, 0.80F, 0.44F, 0.80F, 1.30F)),
    /**
     * The Trickster's leap out of a run without Focus in the Zone ({@link ZoneShadow}). From the press until he is gone, of which only the stance is made longer or
     * shorter; the time in which he is gone; and the endlags of the blow.
     */
    ZONE_SHADOW("zoneShadow", new Lengths(2.50F, 0.50F, 0.60F, 0.90F, 1.70F)),
    /**
     * The Powerhouse's dropkick without Focus in the Zone ({@link ZoneRoller}). From the press until he runs, of which only the stance behind the shoulder is made longer
     * or shorter; the run; and the endlags of the blow with both fists.
     */
    ZONE_ROLLER("zoneRoller", new Lengths(0.72F, 1.17F, 0.60F, 0.90F, 1.40F)),
    /**
     * The Base style's flying kick without Focus in the Zone ({@link ZoneBreach}). From the press until he runs, of which only the stance behind the forearms is made
     * longer or shorter; the run; and the endlags of the blow.
     */
    ZONE_BREACH("zoneBreach", new Lengths(0.64F, 0.92F, 0.50F, 0.80F, 1.30F)),
    /** To the side: the slip and the leap round him are all of its wind-up. */
    LIVER_BLOW("liverBlowAside", new Lengths(0.46F, 0.05F, 0.25F, 0.60F, 0.95F)),
    /** The leg goes up out of the step, and he stands on the other one until it is down again. */
    KNEE_UP("kneeUp", new Lengths(0.30F, 0.05F, 0.25F, 0.50F, 0.95F)),
    /** With Focus: the three blows after it. They begin out of the knee, so there is no wind-up; the attack is all of them. */
    KNEE_BLOWS("kneeBlows", new Lengths(0.0F, 0.83F, 0.22F, 0.50F, 0.95F)),
    /** To the side: slip, wheel and kick in one. The landing is the same after a hit and a block. */
    CARTWHEEL_KICK("cartwheelKick", new Lengths(0.45F, 0.08F, 0.45F, 0.50F, 1.05F)),
    /**
     * The stance of Counter Barrage. Its attack is the time in which it answers a blow; the endlag comes when nobody struck. It listens a
     * third longer than drawn: the enemy is still held by the hit before it, for half a second, and a zombie's blow needs another half.
     */
    COUNTER_STANCE("counterStance", new Lengths(0.20F, 1.50F, 0.45F, 0.45F, 0.45F)),
    /** Its answer: slip and hook, then the punches up to the last blow. Its impact comes on top. */
    COUNTER_ANSWER("counterAnswer", new Lengths(0.27F, 1.90F, 0.13F, 0.60F, 0.80F)),
    /** Its other answer, with Focus, at whoever shot: he has come out behind him, winds up and lunges. The slip and the moment he is gone, 0.25, come before it. */
    COUNTER_LUNGE("counterLunge", new Lengths(0.42F, 0.08F, 0.44F, 0.60F, 0.90F)),
    /** The same as a Black Flash: he waits a moment longer, until whoever shot has turned round. */
    COUNTER_BEHIND_HOOK("counterBehindHook", new Lengths(0.49F, 0.08F, 0.44F, 0.60F, 0.90F)),
    /** The leap with the fist up. After a hit he may dodge at the top of it. */
    /** Not "risingUppercut": a file with the times of the one before would play its short attack too slowly. */
    RISING_UPPERCUT("uppercutFromBelow", new Lengths(0.38F, 0.05F, 0.39F, 0.75F, 1.36F)),
    AIR_KICK("airKick", new Lengths(0.38F, 0.12F, 0.53F, 0.70F, 0.99F)),
    /** What follows it with Focus, once he has landed: he springs after whom he has kicked. */
    AIR_KICK_LUNGE("airKickLunge", new Lengths(0.47F, 0.07F, 0.44F, 0.60F, 1.00F)),
    GROUND_BLOW("groundBlow", new Lengths(1.00F, 0.20F, 0.50F, 0.50F, 1.10F)),
    /**
     * The second movement of the blow on the ground with Focus, in place of its endlag: he tears the wave out. He makes it
     * only with an enemy in the wave's reach, so it has no endlag for a block or a miss.
     */
    GROUND_WAVE("groundWave", new Lengths(0.375F, 0.10F, 0.40F, 0.40F, 0.40F)),
    /** Not "dropkickRun" and "dropkickLeap", for the same reason. After a hit he rolls over his shoulder before he can do anything. */
    DROPKICK("dropkickDrive", new Lengths(1.00F, 0.62F, 0.80F, 0.80F, 1.36F), 5.8F),
    /** What follows a dropkick that has broken a block: he runs after the enemy and strikes from above. Its wind-up is the run. */
    DROPKICK_CHASE("dropkickChase", new Lengths(0.95F, 0.10F, 0.30F, 0.50F, 0.90F)),
    /**
     * Not "elbowDrop": a file with the times of the drop of before would play this too slowly. The wind-up is that of a long
     * fall, without the wait for the floor; the two other ways into it begin later ({@link AirDropRules.Way}) and take less.
     */
    ELBOW_DROP("elbowCrash", new Lengths(0.60F, 0.10F, 0.55F, 0.60F, 0.85F)),
    /** Its wind-up is that of a jump. From higher up he waits with the arm back until the floor is near. The endlag after a miss is counted from the landing. */
    /** Not "airLariat": a file with the times of the shorter wind-up of before, 0.38 seconds, would play this one too fast. */
    AIR_LARIAT("lariatFar", new Lengths(0.51F, 0.17F, 0.38F, 0.60F, 0.98F)),
    /** The end of the Powerhouse's series. It begins in the pose the last hit leaves him in. */
    HAMMER("hammer", new Lengths(0.53F, 0.10F, 0.30F, 0.50F, 0.90F)),
    SHOULDER_SHOVE("shoulderShove", new Lengths(0.40F, 0.12F, 0.35F, 0.55F, 0.95F)),
    SIDE_SWEEP("sideSweepAside", new Lengths(0.62F, 0.18F, 0.35F, 0.60F, 1.00F)),
    /** Only the answer: its wind-up begins with the enemy's blow. How long he waits for that is {@code special.braceWaitSeconds}. */
    BRACE_ANSWER("braceAnswer", new Lengths(0.72F, 0.06F, 0.35F, 0.55F, 1.05F)),
    /** The slow leap from standing. No key gives it since the spinning top took its place; the author keeps it for a later follow-up. */
    CHASE_START("chaseStart", new Lengths(0.80F, 0.20F, 0.30F, 0.60F, 0.90F)),
    /**
     * The same leap out of a run. Its attack begins with the crouch before the jump. The next leap may follow before he can do anything else. Not "chaseRun": a
     * file with the times of the shorter landing would cut that off.
     */
    CHASE_RUN("chaseRunLands", new Lengths(0.56F, 0.43F, 0.50F, 0.60F, 0.90F), 5.0F, 0.30F),
    /** With Focus: over whoever stands in front. The flight is longer than that of the one before, the rest is the same. */
    CHASE_RUN_OVER("chaseRunOver", new Lengths(0.56F, 0.61F, 0.50F, 0.60F, 0.90F)),
    CHASE_LEAP("chaseLeap", new Lengths(0.35F, 0.15F, 0.20F, 0.70F, 0.90F)),
    /** The leap down turns over first, so its blow comes later than those of the other two. */
    CHASE_DOWN("chaseLeapDown", new Lengths(0.62F, 0.12F, 0.20F, 0.70F, 0.90F)),
    /** The storm of kicks out of the air. Its attack is all of it, from the first kick to the heel on the floor. */
    /** Not "chaseStorm" and "chaseStormHop": a file with the times of the quicker somersault would play both faster than they are drawn. */
    CHASE_STORM("chaseKickStorm", new Lengths(0.34F, 1.37F, 0.20F, 0.70F, 0.90F)),
    /** The same off the floor: first he hops up to where the kicks begin. */
    CHASE_STORM_HOP("chaseKickStormHop", new Lengths(0.49F, 1.37F, 0.20F, 0.70F, 0.90F)),
    /**
     * The three a movement key chooses. Each is a move of its own, and the push off the enemy is the safest of them. Not
     * "chaseRound" and "chaseSideKick": those were the way round on both hands and the shorter one, which ended at his side.
     */
    CHASE_ROUND("chaseAllRound", new Lengths(1.00F, 0.12F, 0.20F, 0.45F, 1.10F)),
    CHASE_OFF("chaseOff", new Lengths(0.30F, 0.08F, 0.46F, 0.60F, 0.70F)),
    /**
     * The rush after it, for more of the Focus. Its attack is the part of the way in which the fist can meet somebody. Not
     * "chaseRush": a file with the times of the first rush would play the longer wind-up of this one quicker.
     */
    CHASE_RUSH("chaseLongRush", new Lengths(0.80F, 0.16F, 0.76F, 0.90F, 1.85F)),
    CHASE_LOW("chaseLow", new Lengths(0.25F, 0.39F, 0.15F, 0.70F, 1.00F)),
    CHASE_HEADBUTT("chaseHeadbutt", new Lengths(0.60F, 0.10F, 0.40F, 0.60F, 1.00F)),
    /**
     * Not "chaseStompLeap" and "chaseStompHop": a file with the times of the leap off the floor or of the quicker roll would play this
     * one at a wrong speed. The fall from high up comes on top.
     */
    CHASE_STOMP("chaseStompRoll", new Lengths(0.80F, 0.10F, 0.35F, 0.45F, 1.15F)),
    /** The spinning top. Its attack is all of it, from the first quick kick to the last one. */
    CHASE_TOP("chaseTop", new Lengths(0.96F, 0.99F, 0.35F, 0.45F, 1.25F));

    private final String key;
    private final Lengths defaults;
    private final float attackBlocks;
    private final float goesOnSeconds;

    SpecialPhases(String key, Lengths defaults) {
        this(key, defaults, 0.0F);
    }

    SpecialPhases(String key, Lengths defaults, float attackBlocks) {
        this(key, defaults, attackBlocks, 0.0F);
    }

    SpecialPhases(String key, Lengths defaults, float attackBlocks, float goesOnSeconds) {
        this.key = key;
        this.defaults = defaults;
        this.attackBlocks = attackBlocks;
        this.goesOnSeconds = goesOnSeconds;
    }

    /** The name of its part of the config: {@code special.phases.<key>}. */
    public String key() {
        return key;
    }

    public Lengths defaults() {
        return defaults;
    }

    /** False for a movement that strikes nobody or cannot fail: it has one endlag, whatever comes of it. */
    public boolean canFail() {
        return this != GROUND_WAVE && this != COUNTER_STANCE && this != ANSWER_STANCE && this != VANISHING_SPRINT;
    }

    /** True for a move out of a sprint that covers ground ({@code attackBlocks} in the config). */
    public boolean isDash() {
        return attackBlocks > 0.0F;
    }

    /** Blocks from the take-off to the end of the attack. The run-up before it comes on top. */
    public float defaultAttackBlocks() {
        return attackBlocks;
    }

    /** Seconds after a hit from which what goes on with the fight may follow already ({@link GoesOn}); 0 for a move after which all comes at once. */
    public float goesOnSeconds() {
        return goesOnSeconds;
    }
}
