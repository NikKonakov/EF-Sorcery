package com.sorcery.epicfightsorcery.special;

/**
 * Every blow a special move can land, with what it does. Damage, push and what it does to a block are config values
 * (section {@code special}, one part for each blow here, {@code config/SorceryConfig}); the
 * numbers below are their defaults, all of them calculated first guesses.
 * <p>
 * Damage is a multiplier of the player's plain punch, so Reinforcement, the fighting style and
 * strength effects count in a special too. The defaults keep one rule: against one
 * enemy a special is no way to deal much more damage than punching for the same time (less in the
 * plain style and in Step-in, up to 1.6 times as much in slow Braced; a high fall adds to the
 * elbow drop). What it gives is reach, a push, a knockdown or a block.
 * <p>
 * Plain Java without a Minecraft import.
 */
public enum SpecialHit {
    /** Return Blow, right out of the block. The two jabs push nobody, or the hook would come too short. */
    RETURN_RIGHT_JAB("returnRightJab", 0.6, 0.0, 0.5F),
    RETURN_LEFT_JAB("returnLeftJab", 0.6, 0.0, 0.5F),
    /** Ends the series: the target flies to the player's left ({@link #throwsToTheLeft}). */
    RETURN_HOOK("returnHook", 1.3, 3.0, 0.8F, 1.5),
    /**
     * Guard Crash, the crossed forearms: one collision. The target is carried in front of them for a
     * few steps; the push is how far he then flies ({@link Ramming}).
     */
    CRASH_RAM("crashRam", 2.0, 3.5, 1.2F, 1.5),
    FINAL_BLOW("finalBlow", 3.0, 3.0, 1.0F, SpecialHit.BREAKS),
    /** The slide's sole at the shin: hardly any damage, the target bends forward over the feet. */
    SLIDE_TOUCH("slideTouch", 0.4, 0.4, 0.8F),
    SLIDE_KICK("slideKick", 1.8, 4.5, SpecialHit.KNOCKDOWN),
    /** Todo's joined fists on the floor: whoever stands right there. */
    GROUND_BLOW("groundBlow", 3.0, 0.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** Its splash, all around. */
    GROUND_SPLASH("groundSplash", 1.0, 1.5, 0.5F, 2.0),
    DROPKICK("dropkick", 2.0, 6.0, SpecialHit.KNOCKDOWN, SpecialHit.BREAKS),
    /** Grows with the fall, see {@link SpecialRules#elbowDamage}. */
    ELBOW_DROP("elbowDrop", 2.0, 0.0, SpecialHit.KNOCKDOWN, 2.0),
    ELBOW_SPLASH("elbowSplash", 0.75, 1.5, 0.5F),
    /**
     * The three kicks of Mahito's chase. Each one is weak: three of them do about as much as one slam
     * and take a little longer. The enemy stumbles but keeps his feet, so that the next one can
     * land; only the last of a chase lays him down ({@link ChaseRules#laysDown}).
     */
    CHASE_FORWARD("chaseForward", 1.0, 2.0, SpecialHit.STAGGER_SECONDS),
    CHASE_UP("chaseUp", 1.0, 0.3, SpecialHit.STAGGER_SECONDS),
    CHASE_DOWN("chaseDown", 1.0, 0.3, SpecialHit.STAGGER_SECONDS),
    /**
     * The three a movement key chooses. The heel in the back pushes the enemy to where Mahito came from;
     * the push-off hurts least and parts the two; the sweep hits everybody round him, each of them once.
     */
    CHASE_ROUND("chaseRound", 1.0, 2.0, SpecialHit.STAGGER_SECONDS),
    CHASE_OFF("chaseOff", 0.5, 1.6, SpecialHit.STAGGER_SECONDS),
    CHASE_LOW("chaseLow", 0.6, 0.4, SpecialHit.STAGGER_SECONDS);

    /** In place of a stun time: the target is thrown on its back and gets up again. */
    private static final float KNOCKDOWN = -1.0F;
    /** As long as Epic Fight's long stagger, which most of the chase's targets play. */
    private static final float STAGGER_SECONDS = 0.83F;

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

    /** The name of its part of the config: {@code special.<key>.damage} and {@code special.<key>.pushBlocks}. */
    public String key() {
        return key;
    }

    public double defaultDamage() {
        return defaultDamage;
    }

    public double defaultPush() {
        return defaultPush;
    }

    /** {@code special.<key>.blockDamage}: what blocking it costs, as a multiplier of what blocking a punch costs. */
    public double defaultBlockDamage() {
        return breaksBlockByDefault() ? 1.0 : blockDamage;
    }

    /** {@code special.<key>.breaksBlock}: a raised guard does not stop it. */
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

    /** The target bends over and stumbles back ({@code combat/Stuns.stagger}) in place of the short flinch. */
    public boolean staggers() {
        return stunSeconds == STAGGER_SECONDS;
    }

    /** Blocks per tick upward the target gets on top of the push: about a third of a block for a zombie. */
    public float lift() {
        return this == CHASE_UP ? 0.25F : 0.0F;
    }

    /** The push goes to the left of the player, and not away from him. */
    public boolean throwsToTheLeft() {
        return this == RETURN_HOOK;
    }

    /** False for a splash: the Focus goes into the enemy the move was meant for. */
    public boolean carriesFocus() {
        return this != GROUND_SPLASH && this != ELBOW_SPLASH;
    }
}
