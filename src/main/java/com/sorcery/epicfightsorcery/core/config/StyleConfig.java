package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.defense.DefenseMove;
import com.sorcery.epicfightsorcery.combat.defense.DefenseNumbers;
import com.sorcery.epicfightsorcery.combat.fist.BlowPauseRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import java.util.EnumMap;
import java.util.Map;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The four fighting styles of the bare hands: hits, pauses, block, dash and dodge. Section {@code style}. In the file the styles have
 * the names from before they had their own: {@code itadori} is Step-in, {@code todo} Braced, {@code mahito} Folding.
 * Read a value as {@code SorceryConfig.STYLE.name.get()}, only while a world is running.
 */
public final class StyleConfig {
    // ---- bare-hand fighting styles (not in the design doc) ----
    private static final String FINISHER_STUN_COMMENT =
        "Seconds the target can do nothing after the last hit of this style's ground combo, at least hold.afterHitSeconds. 0 = the clip's own Epic Fight stun stays.";
    private static final String HIT_STOP_STYLE_COMMENT =
        "Multiplier on every hit-stop of this style's bare hands (section hitStop). Above 1 = heavier, below 1 = sharper.";
    private static final String FINISHER_KNOCKBACK_COMMENT =
        "Blocks the last hit of this style's ground combo pushes a zombie-weight target over flat ground. 0 = no push.";

    public final ModConfigSpec.DoubleValue hitPauseSeconds;
    public final ModConfigSpec.DoubleValue hitsDownTo;
    public final ModConfigSpec.DoubleValue hitBoxTimes;
    public final ModConfigSpec.DoubleValue foldingMeetsBeside;
    public final ModConfigSpec.DoubleValue lightFlyTimes;
    public final ModConfigSpec.DoubleValue killingBlowTimes;
    public final ModConfigSpec.DoubleValue seriesEndlagSeconds;
    public final ModConfigSpec.BooleanValue seriesGesture;
    public final ModConfigSpec.BooleanValue idleScenes;
    public final ModConfigSpec.IntValue idleVariationRound;
    public final ModConfigSpec.DoubleValue idleAfkSeconds;
    public final ModConfigSpec.IntValue idleAfkSceneRound;
    public final ModConfigSpec.DoubleValue idleEnemyBlocks;
    public final ModConfigSpec.DoubleValue idleLookDegrees;
    public final ModConfigSpec.IntValue changeRelics;
    public final ModConfigSpec.DoubleValue dodgeRestTimes;
    public final ModConfigSpec.DoubleValue answerSeconds;
    public final ModConfigSpec.DoubleValue blockAnswerSeconds;
    public final ModConfigSpec.DoubleValue punishReach;
    public final ModConfigSpec.DoubleValue punishFlinchSeconds;
    public final ModConfigSpec.DoubleValue punishParryStunSeconds;
    public final ModConfigSpec.DoubleValue punishStamina;
    public final ModConfigSpec.BooleanValue punishAfterParry;
    public final ModConfigSpec.DoubleValue zoneReach;
    public final ModConfigSpec.DoubleValue zoneDegrees;
    public final ModConfigSpec.DoubleValue zoneStunSeconds;
    public final ModConfigSpec.DoubleValue zonePushBlocks;
    public final ModConfigSpec.DoubleValue zoneRestSeconds;
    public final ModConfigSpec.DoubleValue sprintNextHitSeconds;
    public final ModConfigSpec.DoubleValue sprintAimDegrees;
    public final ModConfigSpec.DoubleValue sprintAimBlocks;
    public final ModConfigSpec.DoubleValue sprintAimFollowDegrees;
    public final ModConfigSpec.DoubleValue sprintAimFixedSeconds;
    public final ModConfigSpec.DoubleValue divergentFinisherStun;
    public final ModConfigSpec.DoubleValue divergentFinisherKnockback;
    public final ModConfigSpec.DoubleValue divergentDodgeWalksFrom;
    public final ModConfigSpec.DoubleValue stepInAttackSpeed;
    public final ModConfigSpec.DoubleValue stepInFinisherStun;
    public final ModConfigSpec.DoubleValue stepInFinisherKnockback;
    public final ModConfigSpec.DoubleValue stepInHitStop;
    public final ModConfigSpec.IntValue stepInDashCrackBlocks;
    public final ModConfigSpec.IntValue stepInSideDodges;
    public final ModConfigSpec.DoubleValue bracedAttackSpeed;
    public final ModConfigSpec.DoubleValue bracedFinisherStun;
    public final ModConfigSpec.DoubleValue bracedFinisherKnockback;
    public final ModConfigSpec.DoubleValue bracedHitStop;
    public final ModConfigSpec.DoubleValue bracedSeriesHitStop;
    public final ModConfigSpec.DoubleValue bracedLastHold;
    /** The splash of his last ground hit, and the cracks under his attack in the air ({@code combat/fist/HitSplash}). */
    public final ModConfigSpec.DoubleValue bracedSplashRadius;
    // What only the block and the dash of this style do (combat/defense/StyleDefense).
    public final ModConfigSpec.DoubleValue bracedShoveBlocks;
    public final ModConfigSpec.DoubleValue bracedShoveRestSeconds;
    public final ModConfigSpec.DoubleValue bracedBargeBlocks;
    public final ModConfigSpec.DoubleValue bracedRamMissSeconds;
    public final ModConfigSpec.DoubleValue bracedRamBlockDamage;
    public final ModConfigSpec.DoubleValue bracedRamLateBlockDamage;
    public final ModConfigSpec.DoubleValue bracedRamLatePushBlocks;
    public final ModConfigSpec.DoubleValue foldingAttackSpeed;
    public final ModConfigSpec.DoubleValue foldingFinisherStun;
    public final ModConfigSpec.DoubleValue foldingFinisherKnockback;
    public final ModConfigSpec.DoubleValue foldingHitStop;
    public final ModConfigSpec.DoubleValue foldingGiveWayBlocks;
    /** The double dodge: how long the second one may follow, its price, and when it begins to protect. */
    public final ModConfigSpec.DoubleValue foldingRunDownSeconds;
    public final ModConfigSpec.DoubleValue foldingRunDownPushBlocks;
    public final ModConfigSpec.DoubleValue foldingSecondWindow;
    public final ModConfigSpec.DoubleValue foldingSecondStamina;
    public final ModConfigSpec.DoubleValue foldingSecondOpen;
    /** Read it through {@link #secondDodgeBlocks}. */
    private final Map<DefenseMove, ModConfigSpec.DoubleValue> foldingSecondBlocks = new EnumMap<>(DefenseMove.class);

    // ---- block, dash and dodge of the fighting styles (not in the design doc) ----
    /** Read them through {@link #defense}. */
    private final Map<FightingStyle, DefenseKeys> defenseKeys = new EnumMap<>(FightingStyle.class);
    private final Map<FightingStyle, SprintKeys> sprintKeys = new EnumMap<>(FightingStyle.class);

    /**
     * The hit out of a sprint of one style. The start values are those the clip was drawn with, so with them it plays as drawn.
     *
     * @param windUp seconds from the click until the hit can land
     * @param blocks how far he goes until the end of the blow with nobody in the way
     * @param stun   seconds the enemy it lands on is stunned where he stands
     */
    public record SprintKeys(ModConfigSpec.DoubleValue windUp, ModConfigSpec.DoubleValue blocks, ModConfigSpec.DoubleValue stun) {
        /** 1 = he goes as far as drawn, 2 = twice as far. */
        public float longer() {
            return (float) (blocks.get() / blocks.getDefault());
        }
    }

    /** The config values of one style's {@link DefenseNumbers}, in the same order. */
    private record DefenseKeys(ModConfigSpec.DoubleValue blockCost, ModConfigSpec.DoubleValue guardWalk,
                               ModConfigSpec.DoubleValue dashStamina, ModConfigSpec.DoubleValue dodgeStamina,
                               ModConfigSpec.DoubleValue dashProtected, ModConfigSpec.DoubleValue dodgeProtected,
                               ModConfigSpec.DoubleValue dodgeRest, ModConfigSpec.DoubleValue dashRest,
                               ModConfigSpec.DoubleValue dashBlocks, ModConfigSpec.DoubleValue slantBlocks, ModConfigSpec.DoubleValue asideBlocks, ModConfigSpec.DoubleValue backBlocks,
                               ModConfigSpec.DoubleValue answerStun, ModConfigSpec.DoubleValue answerPush) {}

    StyleConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Bare-hand fighting styles of a Sorcerer: /sorcery style <base|brawler|powerhouse|trickster>.",
            "All damage of the styles is in the balance profile: profile.<name>.damage.",
            "attackSpeed: how fast the bare hands swing (only clips that follow attack speed change); 1.0 changes nothing.",
            "  The style 'divergent' is the baseline and has none.",
            "Every style, 'divergent' too, also sets what the LAST hit of its ground combo does to the target:",
            "finisherStunSeconds: how long the target can do nothing after that hit, at least hold.afterHitSeconds. 0 = the style sets no stun and the",
            "  clip's own Epic Fight stun stays (for a punch that is hold.afterHitSeconds).",
            "finisherKnockbackBlocks: how far that hit pushes the target away, in blocks, on flat ordinary ground and for a",
            "  target as heavy as a zombie. Lighter targets go further, heavier ones less far, and knockback resistance",
            "  shortens it, as with every Epic Fight push. Epic Fight has no push distance of its own, only a push strength;",
            "  the mod works the strength out from this distance (calculated from vanilla's ground friction, not measured).",
            "  The push comes with the stun: a target that cannot be stunned is not pushed either. 0 = no push.",
            "All numbers are first guesses for the playtest, and what each style means is the author's to change.",
            "The finisher numbers were proposed to the author on 2026-12-21 and are not confirmed by him.").push("style");
        hitPauseSeconds = file.track(builder.comment("The pause after every ordinary hit and after a special that hit, in seconds: the fighter stands in the struck pose while the player decides.",
            "In it the next hit, a special, a dodge, a block, a jump and crouching start at once; walking waits until it is over. After the last hit of a series seriesEndlagSeconds comes first.",
            "It is not an endlag, the punishment for a special that missed. 0 = the arm comes back as soon as the next hit may start; a special and a sprint hit still stand for half a second.")
            .defineInRange("hitPauseSeconds", 0.5, 0.0, BlowPauseRules.LONGEST));
        hitsDownTo = file.track(builder.comment("Every hit and special of the bare hands reaches down to so many blocks above the floor, as wide and as far as drawn: a slime or a silverfish",
            "in front of the fighter is met without a look down. 2 = as drawn, and most blows go over whoever is lower than a block.")
            .defineInRange("hitsReachDownToBlocks", 0.1, 0.0, 2.0));
        hitBoxTimes = file.track(builder.comment("Size of the hit boxes of the ordinary hits of all four styles, on the ground, out of a run and in the air, and of the blows after a block, a parry or a dodge.",
            "1.0 = as drawn. Larger, a hit also meets who stands a little beside the fist; behind the fighter it never meets more than at 1.0. Of the specials only the Powerhouse's Lariat follows it.",
            "The Zone and all others have areas of their own.")
            .defineInRange("hitBoxTimes", 1.0, 0.75, 1.5));
        foldingMeetsBeside = file.track(builder.comment("The Trickster's series, blocks: somebody whose middle is up to so far beside his line of sight is met by all four hits. His steps",
            "end beside such a one instead of carrying him past, and the third hit reaches so far to the left. 0 = as before, his steps carry him past such a one.")
            .defineInRange("tricksterMeetsBesideBlocks", 0.9, 0.0, 1.2));
        lightFlyTimes = file.track(builder.comment("Nobody whom a blow throws flies more than so many times as far as a zombie, however light he is: slimes, silverfish, chickens.",
            "Epic Fight alone sends the smallest slime twenty times as far. A blow after which the attack goes on throws nobody further than a zombie.")
            .defineInRange("lightFliesAtMostTimes", 1.5, 1.0, 20.0));
        killingBlowTimes = file.track(builder.comment("An enemy who dies of the closing blow of a special, or of the last hit of a series, flies so many times as far as that blow",
            "throws a living one, and falls: one to two blocks at least, eight at most. Nothing changes for a living enemy. 0 = he falls where he stands.")
            .defineInRange("killingBlowThrowsTimes", 1.5, 0.0, 5.0));
        seriesEndlagSeconds = file.track(builder.comment("What the last hit of a series costs, in seconds: so long the fighter stands in the struck pose and can do nothing, whether it landed or not.",
            "Only the special that follows a last hit that landed may come sooner. It is the first part of the pause above and is not added to it. 0 = none.",
            "An enemy who was hit is held for at least hold.afterHitSeconds. Up to about 0.45 the fighter is free again before that is over.")
            .defineInRange("seriesEndlagSeconds", 0.4, 0.0, BlowPauseRules.LONGEST));
        seriesGesture = file.track(builder.comment("After the last hit of a series, when the player presses nothing: a short gesture of the fighting style (the Brawler hops twice, the Powerhouse rolls his shoulders).",
            "Every key and every blow breaks it off at once. It is only drawn. false = he goes straight back to his stance.")
            .define("seriesGesture", true));
        builder.comment("What a fighter with bare hands does when the player lets him stand. It is only drawn; a step, a blow or a key breaks it off at once.").push("idle");
        idleScenes = file.track(builder.comment("A habit of the style now and then, and another way of standing for a player who is away: arms folded, hands on the belt.",
            "false = he stays in his stance for as long as he stands.")
            .define("scenes", true));
        idleVariationRound = file.track(builder.comment("Which round of the stance is a habit of the style; it is this one or the next. A round lasts five to six seconds.")
            .defineInRange("variationRound", 4, 1, 100));
        idleAfkSeconds = file.track(builder.comment("How long a fighter stands before he puts his guard away, in seconds. He finishes the round of his stance first.",
            "Looking round counts as being there and begins the wait anew.")
            .defineInRange("afkSeconds", 30.0, 1.0, 3600.0));
        idleAfkSceneRound = file.track(builder.comment("While he is away: which round of that stance is a small scene, like kicking the ground; it is this one or the next. A round lasts six to eight seconds.")
            .defineInRange("afkSceneRound", 3, 1, 100));
        idleEnemyBlocks = file.track(builder.comment("With an enemy this near, in blocks, he stays in his guard. One who is after somebody counts from twice as far.")
            .defineInRange("enemyBlocks", 12.0, 0.0, 64.0));
        idleLookDegrees = file.track(builder.comment("How far the player has to turn his view before it counts as looking round, in degrees.")
            .defineInRange("lookDegrees", 30.0, 1.0, 180.0));
        builder.pop();
        changeRelics = file.track(builder.comment("Cursed Relics that a change of the fighting style in the book uses up. The first choice, at the step Rhythm, is free.",
            "0 = a change costs nothing and is always open.")
            .defineInRange("changeRelics", 1, 0, 64));
        dodgeRestTimes = file.track(builder.comment("Multiplier on the rest of every dash and every dodge of every style, 'dashBackAfterSeconds' and 'dodgeBackAfterSeconds' there. 1.0 = as written there.",
            "The next dash or dodge has it. The test menu on F7 sets it, 'Dodge rest' on the tab Config.")
            .defineInRange("dodgeRestTimes", 1.0, 0.0, 10.0));
        answerSeconds = file.track(builder.comment("How long the style's counter is open, in seconds: after a parry on the special key, after a blow that was dodged on the attack key. 0 = no counter.",
            "Every style has a section 'defense': its block, its dash and its dodge on Epic Fight's dodge key, and what the counter does.")
            .defineInRange("answerSeconds", 1.0, 0.0, 5.0));
        blockAnswerSeconds = file.track(builder.comment("How long after a blocked blow a key counts with the block key still held, in seconds: the attack key is the Punish, the special key the Zone.",
            "It counts from when the player hears the blow. A key pressed before it is worth nothing. 0 = neither of the two.")
            .defineInRange("answerAfterBlockSeconds", 0.6, 0.0, 1.0));
        builder.comment("The Punish: the attack key with the block key still held, after a blocked blow. A quick light blow, and the guard stays up.",
            "The same for every style. Its damage stands with the other blows, 'punish'.").push("punish");
        punishReach = file.track(builder.comment("Blocks from him to the edge of the enemy's body. It meets one enemy, the nearest in front of him.")
            .defineInRange("punishReach", 2.0, 0.0, 10.0));
        punishFlinchSeconds = file.track(builder.comment("Seconds the enemy flinches. A longer stun he is in already stays.")
            .defineInRange("punishFlinchSeconds", 0.4, 0.0, 5.0));
        punishParryStunSeconds = file.track(builder.comment("Seconds the enemy is stunned by the Punish that follows a parry by itself. It ends the longer stagger of the parry.",
            "Only the next hit of the series and the counter hold him until they land. Every special finds him free again.")
            .defineInRange("punishStunAfterParrySeconds", 0.3, 0.0, 5.0));
        punishStamina = file.track(builder.comment("Stamina it costs, besides what the blocked blow has cost. A full bar is 15 at Lag and 20 at Black Flash. Not for the one that follows a parry.")
            .defineInRange("punishStamina", 0.0, 0.0, 100.0));
        punishAfterParry = file.track(builder.comment("Does a parry with bare hands play the Punish by itself, at whoever struck, if he is that near? Also after a mere tap of the block key. Anything else he does comes in its place.")
            .define("punishAfterParry", true));
        builder.pop();
        builder.comment("The Zone: the special key after a blocked blow, with the block key still held. A small sweep for everybody close around him, and room to get away.",
            "The same for every style. Until it lands, blows hurt him but do not break it off. Its damage stands with the other blows, 'zone'. Not the Zone after a Black Flash.").push("guardZone");
        zoneReach = file.track(builder.comment("Blocks from him to the edge of an enemy's body.")
            .defineInRange("zoneReach", 2.0, 0.0, 10.0));
        zoneDegrees = file.track(builder.comment("How far round it goes, in degrees: 180 = the half in front of him, 360 = all round.")
            .defineInRange("zoneDegrees", 360.0, 0.0, 360.0));
        zoneStunSeconds = file.track(builder.comment("Seconds everybody it meets is stunned; slimes stand still for as long.")
            .defineInRange("zoneStunSeconds", 0.5, 0.0, 5.0));
        zonePushBlocks = file.track(builder.comment("How far it pushes them away from him, in blocks. Slimes stay where they are.")
            .defineInRange("zonePushBlocks", 1.0, 0.0, 10.0));
        zoneRestSeconds = file.track(builder.comment("Seconds from one Zone to the next. In between the special key does nothing in the block, and the guard stays up. The Punish never rests.")
            .defineInRange("zoneRestSeconds", 3.0, 0.0, 60.0));
        builder.pop();
        builder.comment("The hit out of a sprint, the same for every style: it closes the distance and opens no series at once.",
            "Its wind-up and its distance belong to each style, section 'sprint' there.").push("sprint");
        sprintNextHitSeconds = file.track(builder.comment("Seconds after the contact until the next hit, a special or a step. A dodge, a block and the leap after a knee of the Trickster that landed may come sooner.")
            .defineInRange("nextHitSeconds", 0.45, 0.0, BlowPauseRules.LONGEST));
        sprintAimDegrees = file.track(builder.comment("The ordinary hit out of a sprint turns to an enemy by itself: how wide in front of the player's look one is found, in degrees",
            "(90 = 45 to each side). Of several it takes the one nearest to where he looks. Not for a blow with energy. 0 = it never does.")
            .defineInRange("aimDegrees", 90.0, 0.0, 360.0));
        sprintAimBlocks = file.track(builder.comment("How near that enemy has to be at the press, in blocks from middle to middle.")
            .defineInRange("aimBlocks", 4.5, 0.0, 10.0));
        sprintAimFollowDegrees = file.track(builder.comment("In the wind-up the body goes after him when he steps aside, up to so many degrees to each side of where he was at the press.")
            .defineInRange("aimFollowDegrees", 45.0, 0.0, 180.0));
        sprintAimFixedSeconds = file.track(builder.comment("So many seconds before the blow the direction is fixed: whoever steps aside then is missed.")
            .defineInRange("aimFixedSeconds", 0.15, 0.0, 1.0));
        builder.pop();
        builder.comment("Base, the default style: holds its ground. A middling stun, and a side kick that pushes the enemy out of reach.").push("divergent");
        divergentFinisherStun = file.track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.6, 0.0, 5.0));
        divergentFinisherKnockback = file.track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 2.5, 0.0, 10.0));
        divergentDodgeWalksFrom = file.track(builder.comment("Seconds from the start of a dodge until a held movement key moves him again: until then he gathers himself, and that is seen.",
                "A hit, a special, a block, a jump and another dodge do not wait for it. 0 = he walks on as soon as he is free, after about 0.36.")
            .defineInRange("dodgeWalksFromSeconds", 0.56, 0.0, 1.0));
        sprint(file, FightingStyle.DIVERGENT, 0.65, 4.05);
        defense(file, FightingStyle.DIVERGENT);
        builder.pop();
        builder.comment("Brawler: close-range pressure. Faster hits, each a little weaker. The last hit barely moves the target, so the next combo can start at once.").push("itadori");
        stepInAttackSpeed = file.track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 1.15, 0.1, 10.0));
        stepInFinisherStun = file.track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.5, 0.0, 5.0));
        stepInFinisherKnockback = file.track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 0.2, 0.0, 10.0));
        stepInHitStop = file.track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 0.8, 0.0, 5.0));
        stepInSideDodges = file.track(builder.comment("How many dodges he has. Only those aside may follow each other: back, or past an enemy, he dodges when none is missing.",
                "Each one that he uses comes back after defense.dodgeBackAfterSeconds, one after the other.")
            .defineInRange("sideDodges", 2, 1, 5));
        stepInDashCrackBlocks = file.track(builder.comment("The dash breaks the floor under the foot that pushes him off: how many blocks, the more the deeper. They close again. 0 = none.",
                "Only a picture: it hurts nobody and breaks no block.")
            .defineInRange("dashCrackBlocks", 6, 0, 9));
        sprint(file, FightingStyle.STEP_IN, 0.65, 4.05);
        defense(file, FightingStyle.STEP_IN);
        builder.pop();
        builder.comment("Powerhouse: heavy hits. Slower, each one stronger. The last hit stuns longest and sends the target flying.").push("todo");
        bracedAttackSpeed = file.track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 0.85, 0.1, 10.0));
        bracedFinisherStun = file.track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 1.0, 0.0, 5.0));
        bracedFinisherKnockback = file.track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 3.0, 0.0, 10.0));
        bracedHitStop = file.track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 1.3, 0.0, 5.0));
        bracedSeriesHitStop = file.track(builder.comment("The same for the first three hits of his series, in place of the number above: his fist goes through the enemy, and the picture stops while it is in him.",
                "2.6 = 0.13 seconds.")
            .defineInRange("seriesHitStop", 2.6, 0.0, 10.0));
        bracedLastHold = file.track(builder.comment("And how many seconds the picture is held at the last one at least. Never longer than at a special.")
            .defineInRange("lastHoldSeconds", 0.23, 0.0, 1.0));
        bracedSplashRadius = file.track(builder.comment("The last hit of the ground combo and the attack in the air crack the floor: how many blocks around the fist.",
                "From 1.5 on it is loud and stones fly. 0 = no splash and no cracks.")
            .defineInRange("splashRadius", 1.4, 0.0, 8.0));
        bracedShoveBlocks = file.track(builder.comment("After a blocked blow he shoves away whoever stands close in front: how many blocks. 0 = no shove.")
            .defineInRange("shoveBlocks", 1.2, 0.0, 10.0));
        bracedShoveRestSeconds = file.track(builder.comment("Seconds in which the same enemy is not shoved again, by the block or by the dash.")
            .defineInRange("shoveRestSeconds", 2.0, 0.0, 60.0));
        bracedBargeBlocks = file.track(builder.comment("His dash pushes whoever stands in its way aside: how many blocks. 0 = no push.")
            .defineInRange("bargeBlocks", 1.5, 0.0, 10.0));
        builder.comment("His hit out of a sprint has three stages: the ram, which throws; if that meets nobody he drags himself on for half a second and",
            "can still meet somebody, late and weakly; and if that meets nobody either he rolls over his shoulder and lies open.").push("ram");
        bracedRamBlockDamage = file.track(builder.comment("What the ram costs whoever blocks it: as many times what blocking an ordinary punch costs.")
            .defineInRange("blockDamage", 3.0, 0.0, 20.0));
        bracedRamLateBlockDamage = file.track(builder.comment("The same when it meets him late.")
            .defineInRange("lateBlockDamage", 1.2, 0.0, 20.0));
        bracedRamLatePushBlocks = file.track(builder.comment("How many blocks a late one pushes him away. He keeps his feet, and is stunned until the Powerhouse can move again himself.")
            .defineInRange("latePushBlocks", 1.3, 0.0, 10.0));
        builder.pop();
        bracedRamMissSeconds = file.track(builder.comment("His hit out of a sprint met nobody, not even late: he rolls over his shoulder and can do nothing for so many seconds.",
                "0 = no roll, and no second try before it: he stops in the pose of the blow as after a hit.")
            .defineInRange("ramMissSeconds", 1.02, 0.0, BlowPauseRules.LONGEST));
        sprint(file, FightingStyle.BRACED, 0.45, 3.0);
        defense(file, FightingStyle.BRACED);
        builder.pop();
        builder.comment("Trickster: the second impact first. Weaker fists, a stronger second impact. The last hit sends the target back two blocks",
            "and leaves it standing, so that a leap can follow (special.chase).").push("mahito");
        foldingAttackSpeed = file.track(builder.comment("Multiplier on the bare hands' attack speed in this style. 1.0 = unchanged.").defineInRange("attackSpeed", 1.0, 0.1, 10.0));
        foldingFinisherStun = file.track(builder.comment(FINISHER_STUN_COMMENT).defineInRange("finisherStunSeconds", 0.8, 0.0, 5.0));
        foldingFinisherKnockback = file.track(builder.comment(FINISHER_KNOCKBACK_COMMENT).defineInRange("finisherKnockbackBlocks", 2.0, 0.0, 10.0));
        foldingHitStop = file.track(builder.comment(HIT_STOP_STYLE_COMMENT).defineInRange("hitStopStrength", 1.0, 0.0, 5.0));
        foldingGiveWayBlocks = file.track(builder.comment("How many blocks a blocked blow takes him back. 0 = he stands.")
            .defineInRange("giveWayBlocks", 0.9, 0.0, 10.0));
        foldingRunDownSeconds = file.track(builder.comment("His dash forward runs through enemies no higher than the belt, like slimes that are not big: for so many seconds they can do nothing.",
                "No damage. 0 = they stop him like anybody else.")
            .defineInRange("runDownSeconds", 0.8, 0.0, 5.0));
        foldingRunDownPushBlocks = file.track(builder.comment("How many blocks they slide out of his way, counted for a body as heavy as a zombie.")
            .defineInRange("runDownPushBlocks", 0.6, 0.0, 10.0));
        builder.comment("The dodge key again, with a direction held, right after a dash or dodge: a second dash, a cartwheel aside,",
            "or back over the hands.").push("secondDodge");
        foldingSecondWindow = file.track(builder.comment("Seconds after he is free again in which the next dash or dodge is the second of a pair. 0 = there is none.")
            .defineInRange("secondWindowSeconds", 0.35, 0.0, 3.0));
        foldingSecondStamina = file.track(builder.comment("Multiplier on the stamina of the second one. With less stamina than that it does not begin.")
            .defineInRange("secondStamina", 1.25, 0.0, 10.0));
        foldingSecondOpen = file.track(builder.comment("Seconds at the start of the second one in which he can still be hit. After that he is protected until defense.dodgeProtectedSeconds, or dashProtectedSeconds, are over.")
            .defineInRange("secondOpenSeconds", 0.10, 0.0, 2.0));
        foldingSecondBlocks.put(DefenseMove.DASH, file.track(builder.comment("How many blocks the second dash goes. The start value of these three is what the move was drawn with.")
            .defineInRange("secondDashBlocks", 3.6, 0.5, 8.0)));
        ModConfigSpec.DoubleValue aside = file.track(builder.comment("How many blocks the cartwheel goes.").defineInRange("secondAsideBlocks", 2.3, 0.2, 6.0));
        foldingSecondBlocks.put(DefenseMove.LEFT, aside);
        foldingSecondBlocks.put(DefenseMove.RIGHT, aside);
        foldingSecondBlocks.put(DefenseMove.BACK, file.track(builder.comment("How many blocks he goes back over the hands.")
            .defineInRange("secondBackBlocks", 2.8, 0.2, 6.0)));
        builder.pop();
        sprint(file, FightingStyle.FOLDING, 0.65, 4.05);
        defense(file, FightingStyle.FOLDING);
        builder.pop();
        builder.pop();
    }

    /** The hit out of a sprint of this style. The numbers are asked while the clip plays. */
    public SprintKeys sprintOf(FightingStyle style) {
        return sprintKeys.get(style);
    }

    /** How a style blocks, dashes, dodges and answers. */
    public DefenseNumbers defense(FightingStyle style) {
        DefenseKeys keys = defenseKeys.get(style);
        return new DefenseNumbers(keys.blockCost.get().floatValue(), keys.guardWalk.get().floatValue(),
            keys.dashStamina.get().floatValue(), keys.dodgeStamina.get().floatValue(),
            keys.dashProtected.get().floatValue(), keys.dodgeProtected.get().floatValue(),
            keys.dodgeRest.get().floatValue(), keys.dashRest.get().floatValue(),
            keys.dashBlocks.get().floatValue(), keys.slantBlocks.get().floatValue(), keys.asideBlocks.get().floatValue(), keys.backBlocks.get().floatValue(),
            keys.answerStun.get().floatValue(), keys.answerPush.get().floatValue());
    }

    /** How long this dash or dodge needs to come back, with the multiplier for all of them. */
    public float restSeconds(FightingStyle style, DefenseMove move) {
        DefenseKeys keys = defenseKeys.get(style);
        return (float) ((move.isDodge() ? keys.dodgeRest : keys.dashRest).get() * dodgeRestTimes.get());
    }

    /** How many blocks this dash or dodge goes; {@link DefenseNumbers#blocks} has it with the rest. */
    public ModConfigSpec.DoubleValue defenseBlocks(FightingStyle style, DefenseMove move) {
        DefenseKeys keys = defenseKeys.get(style);
        return switch (move) {
            case DASH -> keys.dashBlocks;
            case SLANT_LEFT, SLANT_RIGHT -> keys.slantBlocks;
            case LEFT, RIGHT -> keys.asideBlocks;
            case BACK -> keys.backBlocks;
        };
    }

    /** How many blocks the second dash or dodge of Folding goes. */
    public ModConfigSpec.DoubleValue secondDodgeBlocks(DefenseMove move) {
        return foldingSecondBlocks.get(move.withoutSlant());
    }

    /**
     * What the last hit of a style's ground combo does, read from the config.
     */
    public FightingStyleRules.Finisher finisher(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> new FightingStyleRules.Finisher(
                divergentFinisherStun.get().floatValue(),
                divergentFinisherKnockback.get().floatValue());
            case STEP_IN -> new FightingStyleRules.Finisher(
                stepInFinisherStun.get().floatValue(),
                stepInFinisherKnockback.get().floatValue());
            case BRACED -> new FightingStyleRules.Finisher(
                bracedFinisherStun.get().floatValue(),
                bracedFinisherKnockback.get().floatValue());
            case FOLDING -> new FightingStyleRules.Finisher(
                foldingFinisherStun.get().floatValue(),
                foldingFinisherKnockback.get().floatValue());
        };
    }

    /** A style's multiplier on every hit-stop of its bare hands. The default style has none: 1. */
    public float hitStopStrength(FightingStyle style) {
        return switch (style) {
            case DIVERGENT -> 1.0F;
            case STEP_IN -> stepInHitStop.get().floatValue();
            case BRACED -> bracedHitStop.get().floatValue();
            case FOLDING -> foldingHitStop.get().floatValue();
        };
    }

    /** Defines the section "defense" of one style. */
    private void sprint(ConfigFile file, FightingStyle style, double windUp, double blocks) {
        ModConfigSpec.Builder builder = file.builder();
        builder.comment("The hit out of a sprint of this style. With the start values it plays as it was drawn.").push("sprint");
        sprintKeys.put(style, new SprintKeys(
            file.track(builder.comment("Seconds from the click until the hit can land. With somebody near it is shorter by up to two fifths, for the Powerhouse by up to 60%.")
                .defineInRange("windUpSeconds", windUp, 0.05, BlowPauseRules.LONGEST)),
            file.track(builder.comment("Blocks he covers by the end of the blow when nobody is in the way; he brakes a little further. He stops at the first one who is.",
                "The specials out of a sprint have a distance of their own (special.phases, attackBlocks and runUpSpeed).")
                // Not "sprintBlocks": a file with the way of the older clips would shorten the new strides.
                .defineInRange("chargeBlocks", blocks, 0.5, 10.0)),
            file.track(builder.comment("Seconds the enemy it lands on is stunned: he stays on his feet where he stands, so the series can go on (the author, Dec 26;",
                "it threw him on his back before, where no ordinary hit lands). Long enough for the next hit after style.sprint.nextHitSeconds.",
                "It is a hold like that of every punch: the next attack keeps him until it lands, hold.mostInARowSeconds ends it and then it is",
                "his turn, so a run, a hit and a run again do not keep him for ever. 0 = no stun.")
                .defineInRange("sprintStunSeconds", 1.0, 0.0, 5.0))));
        builder.pop();
    }

    private void defense(ConfigFile file, FightingStyle style) {
        ModConfigSpec.Builder builder = file.builder();
        DefenseNumbers first = DefenseNumbers.defaultsOf(style);
        builder.comment("Block, dash and dodge of this style with bare hands, and its counter. First guesses, to be tuned in the game.").push("defense");
        defenseKeys.put(style, new DefenseKeys(
            file.track(builder.comment("Multiplier on the stamina a blocked blow costs. 1.0 = Epic Fight's price.")
                .defineInRange("blockCost", ConfigFile.asWritten(first.blockCost()), 0.0, 10.0)),
            file.track(builder.comment("How fast he walks behind his guard, as a share of his walk. Epic Fight's own is 0.5.")
                .defineInRange("guardWalk", ConfigFile.asWritten(first.guardWalk()), 0.0, 1.0)),
            file.track(builder.comment("Stamina of the dash: the dodge key with forward held. A full bar is 15 at Lag and 20 at Black Flash.")
                .defineInRange("dashStamina", ConfigFile.asWritten(first.dashStamina()), 0.0, 100.0)),
            file.track(builder.comment("Stamina of a dodge: the dodge key with left, right, back or nothing held.")
                .defineInRange("dodgeStamina", ConfigFile.asWritten(first.dodgeStamina()), 0.0, 100.0)),
            file.track(builder.comment("Seconds from the start of the dash in which no blow can hurt him.")
                .defineInRange("dashProtectedSeconds", ConfigFile.asWritten(first.dashProtectedSeconds()), 0.0, 2.0)),
            file.track(builder.comment("Seconds from the start of a dodge in which no blow can hurt him.")
                .defineInRange("dodgeProtectedSeconds", ConfigFile.asWritten(first.dodgeProtectedSeconds()), 0.0, 2.0)),
            file.track(builder.comment("Seconds until a dodge is back, from its end on. 0 = at once.")
                .defineInRange("dodgeBackAfterSeconds", ConfigFile.asWritten(first.dodgeRestSeconds()), 0.0, 30.0)),
            file.track(builder.comment("Seconds until the dash is back, from its end on. 0 = at once. The Trickster can't dodge in that time either, but for the second one right after it.")
                .defineInRange("dashBackAfterSeconds", ConfigFile.asWritten(first.dashRestSeconds()), 0.0, 30.0)),
            file.track(builder.comment("How many blocks the dash goes. With an enemy in the way it ends in front of him, whatever this says; only Braced goes on through.",
                    "It starts as far as the hit out of a run (sprint.chargeBlocks), so that from there he can strike or only come closer.")
                // Not "dashBlocks": a file with the shorter dashes of before would keep them.
                .defineInRange("dashForwardBlocks", ConfigFile.asWritten(first.dashBlocks()), 0.5, 8.0)),
            file.track(builder.comment("How many blocks the dodge forward and aside goes forward; it goes as far aside. Price, rest and protection are those of a dodge aside.",
                    "The start value of these three is what the move was drawn with; far from it the feet slide.")
                .defineInRange("dodgeSlantBlocks", ConfigFile.asWritten(first.slantBlocks()), 0.2, 6.0)),
            file.track(builder.comment("How many blocks a dodge to the left or right goes.")
                .defineInRange("dodgeAsideBlocks", ConfigFile.asWritten(first.asideBlocks()), 0.2, 6.0)),
            file.track(builder.comment("How many blocks the dodge back goes: the dodge key with back or nothing held.")
                .defineInRange("dodgeBackBlocks", ConfigFile.asWritten(first.backBlocks()), 0.2, 6.0)),
            file.track(builder.comment("Seconds the counter holds its target. 0 = like any punch.")
                .defineInRange("answerStunSeconds", ConfigFile.asWritten(first.answerStunSeconds()), 0.0, 5.0)),
            file.track(builder.comment("Blocks the counter pushes its target. 0 = no push.")
                .defineInRange("answerPushBlocks", ConfigFile.asWritten(first.answerPushBlocks()), 0.0, 10.0))));
        builder.pop();
    }
}
