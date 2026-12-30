package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.hitstop.HitKind;
import com.sorcery.epicfightsorcery.combat.rules.KillingBlowRules.Throw;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import javax.annotation.Nullable;

/**
 * Every blow a special move can land, with what it does. Damage, push and what it does to a block are config values: the
 * damage in every balance profile, under the style it belongs to ({@code core/config/DamageKey}), the others in the section
 * {@code special}, one part for each blow here ({@code core/config/SorceryConfig}). The numbers below are their defaults, all of
 * them calculated first guesses.
 * <p>
 * Damage is a multiplier of the player's plain punch, so Reinforcement, the fighting style and
 * strength effects count in a special too. The defaults keep one rule: a special that
 * lands is worth as much as the punches its style lands in the same time, from the press until he is free again,
 * and at most a third more. Nobody loses by using one, and a miss still costs its endlag. A high fall adds to
 * the elbow drop, and a splash or the sweep hurts more than one enemy.
 * {@code SpecialRulesTest} checks the rule: whoever changes a phase or a pace changes the damage with it.
 * <p>
 * Plain Java without a Minecraft import.
 */
public enum SpecialHit {
    /** Both palms, for everybody in front of him. They keep their feet, and he has room again. */
    TWO_HAND_PUSH("twoHandPush", 3.2, 4.0, SpecialHit.STAGGER_SECONDS, 1.5),
    /** The heel out of the flight, with the whole run behind it: heavy as the kick of the slide, and with the lift he flies as far. A block stops it. */
    FLYING_KICK("flyingKick", 4.5, 2.8, SpecialHit.KNOCKDOWN),
    /** The heel from above. It breaks a block, and then the enemy staggers on the spot. */
    AXE_KICK("axeKick", 2.8, 0.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** The floor around it, 0.4 of the kick, also when the heel has met nobody ({@link #countsAsAHit}). */
    AXE_SPLASH("axeSplash", 1.1, 1.0, 0.5F),
    /** Return Blow, right out of the block. The two jabs push nobody, or the last blow would come too short. */
    RETURN_RIGHT_JAB("returnRightJab", 1.2, 0.0, 0.5F),
    RETURN_LEFT_JAB("returnLeftJab", 1.2, 0.0, 0.5F),
    /**
     * Ends the series: a straight from the hip into the belly, and the target folds over it ({@link #bendsOver}). He steps back half a
     * block himself, so the push is small. Not "returnHook": a file with the three blocks of that throw would send him too far.
     */
    RETURN_STRAIGHT("returnStraight", 2.4, 0.5, 0.8F, 1.5),
    /** The heel into the chest, out of both hands and the other leg: he is thrown about four blocks, a little up. A block stops it and costs somewhat more. */
    BACK_KICK("backKick", 4.0, 2.4, SpecialHit.KNOCKDOWN, 1.25),
    /**
     * Guard Crash, the crossed forearms: one collision. The target is carried in front of them for a
     * few steps; the push is how far he then flies ({@link Ramming}). Not "crashRam": that was the shorter ram of before.
     */
    CRASH_RAM("crashCharge", 4.8, 3.5, 1.2F, 1.5),
    /**
     * All of his weight in one fist: {@link #isHeavy}. The push counts for the floor. With the lift he goes further, about four
     * blocks: in the air he is hardly slowed down. Not "finalBlow": a file with the three blocks of before would throw him too far.
     */
    FINAL_BLOW("finalBlowWeight", 9.4, 2.4, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /**
     * The slide's sole at the shin: hardly any damage, the target bends forward over the feet and stays where he is for the kick. Not
     * "slideTouch": that one pushed, and a small slime, twenty times lighter than a zombie, flew out of reach.
     */
    SLIDE_TOUCH("slideStop", 0.5, 0.0, 0.55F),
    /**
     * Both soles, with a jump off the shoulders behind them: heavy, though less than a Final Blow. With the lift he flies about
     * five and a half blocks. Not "slideKick": that was the lighter kick of before.
     */
    SLIDE_KICK("slideKip", 6.2, 2.8, SpecialHit.KNOCKDOWN),
    /**
     * The right fist at the end of the glide in the Zone ({@link ZoneGlide}). He staggers and stays near, because a Black Flash of it lets the fight go on; a block
     * stops it, because it comes from ten blocks away.
     */
    ZONE_GLIDE("zoneGlide", 5.8, 0.8, SpecialHit.STAGGER_SECONDS),
    /**
     * The Trickster's fist from the floor up, for the one enemy he has picked in the Zone ({@link ZoneShadow}): it throws him up and away. A block stops it, because
     * he has had the whole stance to get ready.
     */
    ZONE_SHADOW("zoneShadow", 6.2, 2.4, SpecialHit.KNOCKDOWN),
    /**
     * The Powerhouse's two fists at the end of his run in the Zone ({@link ZoneRoller}), for everybody he has pushed ahead of him and whoever else stands there: they
     * fly up and apart. A block stops it, because the run can be seen from far.
     */
    ZONE_ROLLER("zoneRoller", 4.6, 2.6, SpecialHit.KNOCKDOWN),
    /**
     * The Base style's right fist at the end of his run behind the forearms in the Zone ({@link ZoneBreach}): it throws the one who stood on the line. A block stops
     * it, because the run can be seen from far.
     */
    ZONE_BREACH("zoneBreach", 5.6, 2.2, SpecialHit.KNOCKDOWN),
    /** A short hook under the ribs: he folds over the fist and stays in reach ({@link #leavesHimStanding}). A block stops it. The push counts for whoever it kills. */
    LIVER_BLOW("liverBlow", 2.8, 0.5, 0.8F),
    /**
     * The knee under the chin: his head flies back, he reels and stays in reach ({@link #leavesHimStanding}). It goes through a raised guard from below
     * ({@link #staggersWhoeverBlocks}).
     */
    KNEE_UP("kneeUp", 2.7, 0.3, SpecialHit.STAGGER_SECONDS, SpecialHit.BREAKS),
    /** With Focus after that knee: the left hook under the ribs, the right fist from above on the head, the left one under the chin ({@link BrawlerForms}). The push takes him to where the next one meets him. */
    KNEE_HOOK("kneeHook", 0.7, 0.8, SpecialHit.STAGGER_SECONDS),
    KNEE_FIST_DOWN("kneeFistDown", 0.8, 0.4, SpecialHit.STAGGER_SECONDS),
    KNEE_CHIN("kneeChin", 1.4, 0.0, SpecialHit.STAGGER_SECONDS),
    /**
     * The leg of the cartwheel at the side of the head: he tips over sideways and flies about three blocks the way the Brawler went
     * ({@link #throwsToHisSide}). A block stops it, because he comes at it out of a dodge.
     */
    CARTWHEEL_KICK("cartwheelKick", 4.0, 1.8, SpecialHit.KNOCKDOWN),
    /**
     * The answer of {@link SpecialMove#COUNTER_BARRAGE}: a hook, seventeen of these punches and one last blow count as one special. The hook
     * goes through a guard, because the enemy's own blow is still out, and he staggers on his feet until the last blow throws him.
     */
    COUNTER_HOOK("counterHook", 2.5, 0.3, SpecialHit.STAGGER_SECONDS, SpecialHit.BREAKS),
    COUNTER_PUNCH("counterPunch", 0.22, 0.0, 0.15F),
    COUNTER_LAST("counterLast", 2.8, 2.4, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** With Focus the far lunge at whoever shot at him there: all of him behind one fist, from behind, and he flies back the way he shot. */
    COUNTER_SHOT("counterShot", 5.8, 3.4, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /**
     * The Brawler's fist under the chin, with the whole leap behind it. The push is small, so that {@link #AIR_KICK} finds the enemy above. Not
     * "risingUppercut": a file with the damage of the shorter one of before would make this too weak.
     */
    RISING_UPPERCUT("uppercutFromBelow", 3.4, 0.15, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /**
     * The shin across, with all of his weight turning: he flies five to six blocks, from the floor or out of the air, so that a dash catches up with him.
     * A raised guard stops it and pays double, because it comes out of any jump at once; whoever has been thrown up cannot
     * hold it off ({@link #throwsOutOfTheAir}).
     */
    AIR_KICK("airKick", 4.4, 2.7, SpecialHit.KNOCKDOWN, 2.0),
    /** With Focus: both fists of the lunge after whom that kick has sent off ({@link BrawlerForms}). */
    AIR_KICK_FISTS("airKickFists", 5.2, 3.0, SpecialHit.KNOCKDOWN, 2.0),
    /** The Powerhouse's joined fists on the floor: whoever stands right there. */
    GROUND_BLOW("groundBlow", 3.0, 0.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** Its splash, all around. */
    GROUND_SPLASH("groundSplash", 1.0, 1.5, 0.5F, 2.0),
    /** Both soles. When it breaks a block the enemy staggers far back on his feet, and the Powerhouse runs after him ({@link RunsAfter}). */
    DROPKICK("dropkick", 3.6, 6.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** The end of that run: both hands from above, into the floor. */
    DROPKICK_CHASE("dropkickChase", 2.0, 0.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** The same blow as the end of his series ({@link SpecialMove#HAMMER}): quicker, so it is worth less. */
    HAMMER("hammer", 1.65, 0.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** The floor around such a blow with both hands ({@link SpecialAims#hammer}). */
    HAMMER_SPLASH("hammerSplash", 0.6, 1.0, 0.5F, 2.0),
    /** With Focus, before the elbow, on an enemy close by: the Powerhouse lands on his head with both feet. It holds him for the elbow ({@link AirDrop}). */
    ELBOW_STOMP("elbowStomp", 1.3, 0.0, SpecialHit.STAGGER_SECONDS),
    /** Grows with the fall, see {@link SpecialRules#elbowDamage}. After the stomp it counts as a fall of four blocks. */
    ELBOW_DROP("elbowDrop", 2.0, 0.0, SpecialHit.KNOCKDOWN, 2.0),
    ELBOW_SPLASH("elbowSplash", 0.75, 1.5, 0.5F),
    /** The arm at the neck, for each one it meets: he turns over it onto his back, his feet to the Powerhouse, and slides on a little the way the Powerhouse flies. */
    AIR_LARIAT("airLariat", 2.0, 1.4, SpecialHit.KNOCKDOWN, 2.0),
    /** The shoulder: far away and still on his feet. A wall behind him stops him, and then he stands stunned ({@link #stunsAtAWall}). */
    SHOULDER_SHOVE("shoulderShove", 1.3, 4.5, SpecialHit.STAGGER_SECONDS, 1.5),
    /** The whole arm, for each one it meets: all of them fly to the side it goes to ({@link #sweepsAside}). */
    SIDE_SWEEP("sideSweep", 1.5, 3.0, SpecialHit.STAGGER_SECONDS),
    /** The answer to a blow he has taken: twice the shoulder and a little more, and no block holds it. */
    BRACE_ANSWER("braceAnswer", 2.8, 5.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /**
     * The three kicks of the Trickster's chase. Each one is weak; three of them do about as much as one big blow
     * of another style. The enemy stumbles but keeps his feet, so that the next one can
     * land; only the last of a chase lays him down ({@link ChaseRules#laysDown}).
     */
    CHASE_FORWARD("chaseForward", 1.6, 2.0, SpecialHit.STAGGER_SECONDS),
    CHASE_UP("chaseUp", 1.6, 0.3, SpecialHit.STAGGER_SECONDS),
    CHASE_DOWN("chaseDown", 1.6, 0.3, SpecialHit.STAGGER_SECONDS),
    /**
     * The storm of kicks out of the air: seven of these and one heel count as one special. The kicks only lead to the heel
     * ({@link #leadsOn}); it drives the enemy into the floor, and he comes up again ({@link #bounces}).
     */
    CHASE_STORM_KICK("chaseStormKick", 0.3, 0.2, 0.4F),
    CHASE_STORM_HEEL("chaseStormHeel", 2.3, 0.0, SpecialHit.STAGGER_SECONDS),
    /**
     * The three a movement key chooses. The kick in the back sends the enemy past where the Trickster came from, and goes through a
     * shield: it is there for whoever hides behind one. The push-off parts the two; the sweep hits everybody
     * round him, each of them once. Not "chaseRound": a file with the numbers of the way round on both hands would let a shield stop it.
     */
    CHASE_ROUND("chaseSideKick", 2.5, 2.0, SpecialHit.STAGGER_SECONDS, SpecialHit.BREAKS),
    CHASE_OFF("chaseOff", 1.9, 1.6, SpecialHit.STAGGER_SECONDS),
    /** What follows the push-off when he has pressed the energy key: the long rush back at him. The fist sends him off to the side. */
    CHASE_RUSH("chaseRush", 4.2, 4.0, SpecialHit.KNOCKDOWN, 2.0),
    CHASE_LOW("chaseLow", 1.8, 0.4, SpecialHit.STAGGER_SECONDS),
    /** The first leap of a chase no hit has opened: the kick of {@link #CHASE_FORWARD} after a wind-up one can see. */
    CHASE_START("chaseStart", 3.0, 2.0, SpecialHit.STAGGER_SECONDS),
    /**
     * The Trickster's forehead, the end of his series: heavy as the kick of the slide, and with the lift he flies as far. It breaks a
     * block, and then he falls where he stands ({@link #fellsWhoeverBlocks}).
     */
    CHASE_HEADBUTT("chaseHeadbutt", 3.6, 2.8, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** The Trickster comes down on the floor with everything: whoever stands right there. A block breaks ({@link #staggersWhoeverBlocks}). */
    CHASE_STOMP("chaseStomp", 3.7, 2.8, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** Its splash, all around. */
    CHASE_STOMP_SPLASH("chaseStompSplash", 1.5, 1.2, 0.5F, 2.0),
    /**
     * The Trickster's spinning top: five of these and one last kick count as one special, for everybody round him. The quick ones push
     * nobody, or he would be out of reach of the last ({@link #leadsOn}). That one breaks a block ({@link #staggersWhoeverBlocks}).
     */
    CHASE_TOP_KICK("chaseTopKick", 0.4, 0.0, 0.4F),
    CHASE_TOP("chaseTop", 3.6, 2.8, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS);

    /** In place of a stun time: the target is thrown on its back and gets up again. */
    private static final float KNOCKDOWN = -1.0F;
    /** As long as Epic Fight's long stagger, which most of the chase's targets play. */
    public static final float STAGGER_SECONDS = 0.83F;

    /** In place of a multiplier: a guard does not stop this blow. */
    private static final double BREAKS = -1.0;

    private final String key;
    private final double defaultDamage;
    private final double defaultPush;
    private final float stunSeconds;
    private final double blockDamage;

    SpecialHit(String key, double defaultDamage, double defaultPush, float stunSeconds) {
        this(key, defaultDamage, defaultPush, stunSeconds, 1.0);
    }

    SpecialHit(String key, double defaultDamage, double defaultPush, float stunSeconds, double blockDamage) {
        this.key = key;
        this.defaultDamage = defaultDamage;
        this.defaultPush = defaultPush;
        this.stunSeconds = stunSeconds;
        this.blockDamage = blockDamage;
    }

    /** Its name in the config: {@code special.<key>.pushBlocks}, and {@code damage.<style>.<key>} in every balance profile. */
    public String key() {
        return key;
    }

    /** Whose special it belongs to. */
    public FightingStyle style() {
        return switch (this) {
            case TWO_HAND_PUSH, FLYING_KICK, AXE_KICK, AXE_SPLASH, RETURN_RIGHT_JAB, RETURN_LEFT_JAB, RETURN_STRAIGHT, BACK_KICK, CRASH_RAM, ZONE_BREACH -> FightingStyle.DIVERGENT;
            case FINAL_BLOW, SLIDE_TOUCH, SLIDE_KICK, LIVER_BLOW, KNEE_UP, KNEE_HOOK, KNEE_FIST_DOWN, KNEE_CHIN, CARTWHEEL_KICK, COUNTER_HOOK, COUNTER_PUNCH, COUNTER_LAST,
                 COUNTER_SHOT, RISING_UPPERCUT, AIR_KICK, AIR_KICK_FISTS, ZONE_GLIDE -> FightingStyle.STEP_IN;
            case GROUND_BLOW, GROUND_SPLASH, DROPKICK, DROPKICK_CHASE, HAMMER, HAMMER_SPLASH, ELBOW_STOMP, ELBOW_DROP, ELBOW_SPLASH, AIR_LARIAT, SHOULDER_SHOVE,
                 SIDE_SWEEP, BRACE_ANSWER, ZONE_ROLLER -> FightingStyle.BRACED;
            case CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_ROUND, CHASE_OFF, CHASE_RUSH, CHASE_LOW, CHASE_START, CHASE_HEADBUTT,
                 CHASE_STOMP, CHASE_STOMP_SPLASH, CHASE_STORM_KICK, CHASE_STORM_HEEL, CHASE_TOP_KICK, CHASE_TOP, ZONE_SHADOW -> FightingStyle.FOLDING;
        };
    }

    public double defaultDamage() {
        return defaultDamage;
    }

    public double defaultPush() {
        return defaultPush;
    }

    /** {@code special.<key>.blockCostsTimes}: what blocking it costs, as a multiplier of what blocking a punch costs. */
    public double defaultBlockDamage() {
        return breaksBlockByDefault() ? 1.0 : blockDamage;
    }

    /** {@code special.<key>.goesThroughAGuard}: a raised guard does not stop it. */
    public boolean breaksBlockByDefault() {
        return blockDamage == BREAKS;
    }

    /** Seconds the target can do nothing; 0 for a blow with no stun of its own. Not asked for a knockdown. */
    public float stunSeconds() {
        return Math.max(0.0F, stunSeconds);
    }

    public boolean knocksDown() {
        return stunSeconds < 0.0F;
    }

    /** The target bends over and stumbles back ({@code combat/rules/Stuns.stagger}) in place of the short flinch. */
    public boolean staggers() {
        return stunSeconds == STAGGER_SECONDS;
    }

    /**
     * {@code special.<key>.liftBlocks}: how high the target flies on top of the push; 0 = this blow throws nobody up.
     * Leap Up: a little higher than a player jumps. In the air the push carries three to four times as far as over the
     * floor, so 0.3 blocks of it become about one block back. The heavy ones: only off his feet.
     */
    public double defaultLift() {
        return switch (this) {
            case CHASE_UP -> 1.5;
            case RISING_UPPERCUT -> 3.3;
            case ZONE_SHADOW, ZONE_ROLLER -> 0.9;
            case ZONE_BREACH -> 0.8;
            case AIR_KICK, COUNTER_SHOT -> 0.5;
            case FINAL_BLOW, COUNTER_LAST -> 0.3;
            case FLYING_KICK, BACK_KICK, SLIDE_KICK, CARTWHEEL_KICK, AIR_KICK_FISTS, CHASE_HEADBUTT, CHASE_STOMP, CHASE_TOP, CHASE_RUSH -> 0.4;
            default -> 0.0;
        };
    }

    /**
     * A blow with an impact of its own ({@link HeavyImpact}): the picture is held longer, the attacker's clip waits with it,
     * the enemy folds over, shudders and only then flies, and it sounds heavier. Another blow gets all of that by being
     * named in {@link #impact}; its clip needs something drawn between the end of the attack and the struck pose, or nothing goes on
     * after the wait.
     */
    public boolean isHeavy() {
        return impact() != null;
    }

    /** Is it as strong as the heavy ones, and is a depth heard under it ({@link LandingSound})? Not under the two short blows inside a series. */
    boolean soundsHeavy() {
        return isHeavy() && !leavesHimStanding() || this == DROPKICK || this == CHASE_RUSH;
    }

    /**
     * A blow of the Trickster's out of a leap or off his hands: he stands only once he is down, and then the blow is over. Not the long rush, which freezes
     * in the pose it strikes with.
     */
    boolean isOutOfALeap() {
        return switch (this) {
            case CHASE_START, CHASE_FORWARD, CHASE_UP, CHASE_DOWN, CHASE_STORM_HEEL, CHASE_ROUND, CHASE_OFF, CHASE_LOW, CHASE_HEADBUTT, CHASE_STOMP, CHASE_TOP -> true;
            default -> false;
        };
    }

    /** Is it heard when somebody flies off from it? The heavy ones, whose fall waits for their impact, have their own place for that. */
    boolean throwsLoudly() {
        return this == DROPKICK || this == BRACE_ANSWER || this == SHOULDER_SHOVE || this == CHASE_RUSH;
    }

    /** This blow's impact lasts as long as the picture is held after this kind of hit; null for a blow that is not heavy. */
    @Nullable
    public HitKind impact() {
        return switch (this) {
            case FINAL_BLOW -> HitKind.HEAVIEST;
            case FLYING_KICK, BACK_KICK, SLIDE_KICK, CARTWHEEL_KICK, COUNTER_LAST, COUNTER_SHOT, AIR_KICK, AIR_KICK_FISTS, AIR_LARIAT, CHASE_HEADBUTT, CHASE_STOMP, CHASE_TOP, ZONE_SHADOW, ZONE_ROLLER,
                 ZONE_BREACH -> HitKind.HEAVY;
            // As long as a special without weight: after the uppercut he has to follow the enemy up, and after the others the series goes on.
            case RISING_UPPERCUT, LIVER_BLOW, KNEE_UP -> HitKind.SPECIAL;
            default -> null;
        };
    }

    /**
     * Whoever has his guard up when this blow breaks it is not thrown: he staggers on his feet, open for the next hit.
     * For how long is {@code SorceryConfig.SPECIAL.brokenBlockSeconds}.
     */
    public boolean staggersWhoeverBlocks() {
        return this == CHASE_STOMP || this == CHASE_TOP || this == CHASE_ROUND || this == DROPKICK || this == COUNTER_LAST
            || this == RISING_UPPERCUT || this == AXE_KICK || this == KNEE_UP;
    }

    /** The same, and he does not keep his place: he staggers far back ({@code special.dropkickBrokenPushBlocks}). */
    public boolean drivesBackWhoeverBlocks() {
        return this == DROPKICK;
    }

    /** The same, but he falls over on the spot, and the floor breaks further round him. */
    public boolean fellsWhoeverBlocks() {
        return this == CHASE_HEADBUTT;
    }

    /** Whom it kills it throws nowhere: he goes down on the spot, and the floor breaks under him ({@link DrivenDown}). */
    public boolean drivesDownWhomItKills() {
        return this == CHASE_HEADBUTT;
    }

    /** Drawn for somebody who is off his feet already: he is thrown on, though nobody else is thrown twice in a row, and his guard does not count ({@link SpecialBlows#goesThroughAGuard}). */
    public boolean throwsOutOfTheAir() {
        return this == AIR_KICK;
    }

    /** A blow that only leads to the one that counts: it carries no energy, fills nothing, and is no landed leap yet. */
    public boolean leadsOn() {
        return this == CHASE_STORM_KICK || this == CHASE_TOP_KICK || this == ELBOW_STOMP
            || this == COUNTER_HOOK || this == COUNTER_PUNCH || this == KNEE_HOOK || this == KNEE_FIST_DOWN;
    }

    /**
     * A blow of a special that has more of them, and not its last one: it never kills ({@link LastBlowKills}). One name here is all a move
     * needs for it. Not for a splash, or for a follow-up that comes only now and then: nothing may come after those.
     */
    public boolean leavesHimAlive() {
        return leadsOn() || this == SLIDE_TOUCH || this == RETURN_RIGHT_JAB || this == RETURN_LEFT_JAB;
    }

    /** Whomever the blows before it have spared dies of it wherever he is by then, also when it meets nobody: the move goes on past them ({@link LastBlowKills}). */
    public boolean takesThemFromAnywhere() {
        return this == CHASE_TOP;
    }

    /** A blow that goes round him, or that comes from beside the enemy: everybody it meets flies away from him, and not the way he faced at the start. */
    public boolean goesRound() {
        return this == CHASE_TOP || this == BACK_KICK;
    }

    /** Fifteen of these come in a second: were the picture held for each of them, it would stand still ({@code combat/hitstop/HitStop}). */
    public boolean holdsNoPicture() {
        return this == COUNTER_PUNCH;
    }

    /**
     * The target is driven into the floor and bounces off it ({@code combat/rules/Stuns.bounce}). He lies for a moment, but not as
     * after a knockdown: every ordinary hit reaches him, so this blow makes a series longer and does not end it.
     */
    public boolean bounces() {
        return this == CHASE_STORM_HEEL;
    }

    /**
     * It never throws, with energy too: he waits out the impact in a picture of his own ({@link HeavyImpact#standsAfter}) and is there
     * for the next hit, so the blow makes a series longer and does not end it.
     */
    public boolean leavesHimStanding() {
        return this == LIVER_BLOW || this == KNEE_UP || this == KNEE_HOOK || this == KNEE_FIST_DOWN || this == KNEE_CHIN;
    }

    /** The push goes ahead and to the side the Brawler wheels to; the target tips over that way, in a fall drawn for it. */
    public boolean throwsToHisSide() {
        return this == CARTWHEEL_KICK;
    }

    /**
     * Whoever staggers from it goes as far as the push says and no further. After the others he glides, which is good for a leap
     * after him and too far for a style that walks.
     */
    public boolean stopsWhereThePushEnds() {
        return this == TWO_HAND_PUSH || stunsLonger();
    }

    /**
     * In the middle of a series it leaves him on his feet, and it stuns longer than the other staggers
     * (the author: "should stun the enemy a little longer"): {@code special.powerhouseStunSeconds}.
     */
    public boolean stunsLonger() {
        return this == SHOULDER_SHOVE || this == SIDE_SWEEP;
    }

    /** A wall in the way of the push holds the target there for {@code special.shoveWallSeconds} ({@link AgainstTheWall}). */
    public boolean stunsAtAWall() {
        return this == SHOULDER_SHOVE || this == CHASE_ROUND;
    }

    /**
     * Only the first enemy of the move gets it in full: the others get a share ({@code special.crowdShare}) and are not thrown.
     * The Trickster's round blows reach everybody near him, but a crowd is the Powerhouse's work.
     */
    public boolean weakensInACrowd() {
        return this == CHASE_STOMP || this == CHASE_STOMP_SPLASH || this == CHASE_TOP_KICK || this == CHASE_TOP;
    }

    /** Into the belly: the target folds over the fist, holds himself there and gives half a block ({@code combat/rules/Stuns.bendOver}). */
    public boolean bendsOver() {
        return this == RETURN_STRAIGHT;
    }

    /** From behind: whoever has his back to it bends away from the blow ({@code combat/rules/Stuns.archTheBack}), and not over it. */
    public boolean meetsTheBack() {
        return this == CHASE_ROUND;
    }

    /** The push goes to the right of the player and a little back: he flies past on the left, and stands behind the enemy at the end. */
    public boolean throwsToTheRight() {
        return this == CHASE_RUSH;
    }

    /**
     * Everybody it meets is pushed straight to the side the blow goes to, wherever he stood, and nobody ahead or back: a crowd ends
     * up at one side, and the way ahead is free.
     */
    public boolean sweepsAside() {
        return this == SIDE_SWEEP;
    }

    /** What the floor around a blow does. It sounds like a light blow, because it can reach many at once. */
    public boolean isSplash() {
        return this == GROUND_SPLASH || this == HAMMER_SPLASH || this == ELBOW_SPLASH || this == CHASE_STOMP_SPLASH || this == AXE_SPLASH;
    }

    /**
     * False for a splash that says nothing about the move: whoever was next to the heel has felt the floor, but the kick has
     * gone past, with the ending and the price of a miss.
     */
    public boolean countsAsAHit() {
        return this != AXE_SPLASH;
    }

    /** How whoever dies of this blow flies ({@code combat/rules/KillingBlow}). Not asked of a blow that {@link #leavesHimAlive}. */
    public Throw whenItKills() {
        return switch (this) {
            case RETURN_STRAIGHT, LIVER_BLOW -> Throw.INTO_THE_BODY;
            case KNEE_UP, KNEE_CHIN, RISING_UPPERCUT, CHASE_UP, ZONE_SHADOW -> Throw.FROM_BELOW;
            case AXE_KICK, GROUND_BLOW, DROPKICK_CHASE, HAMMER, ELBOW_DROP, CHASE_DOWN, CHASE_STORM_HEEL -> Throw.FROM_ABOVE;
            default -> isSplash() ? Throw.FROM_ABOVE : Throw.AHEAD;
        };
    }

    /** It goes over the floor or comes down on it, so nobody gets out of its way with a step to the side ({@link Counter}). */
    public boolean hitsTheFloor() {
        return isSplash() || this == GROUND_BLOW || this == HAMMER || this == DROPKICK_CHASE || this == ELBOW_DROP || this == CHASE_STOMP
            || this == CHASE_LOW || this == AXE_KICK;
    }

    /** False for a splash, because the Focus goes into the enemy the move was meant for, and for a kick before the last one. */
    public boolean carriesFocus() {
        return !isSplash() && !leadsOn();
    }
}
