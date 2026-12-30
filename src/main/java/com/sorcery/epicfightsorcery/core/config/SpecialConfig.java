package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.combat.special.ChaseRules;
import com.sorcery.epicfightsorcery.combat.special.LariatRules;
import com.sorcery.epicfightsorcery.combat.special.PutAside;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialCooldown;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPhases;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The special moves: what each blow does, how long the phases last, cooldowns, and the numbers of single moves. Section
 * {@code special}. The damage is in {@link BalanceConfig}.
 * Read a value as {@code SorceryConfig.SPECIAL.name.get()}, only while a world is running.
 */
public final class SpecialConfig {
    /** Seconds. The Trickster's stance in the Zone is longer than any phase of another special. */
    private static final double LONGEST_WIND_UP = 5.0;

    // ---- special moves of the fighting styles (build plan block 3; not in the design doc) ----
    /** Push and what it does to a block, for every blow; a move that is put aside ({@link PutAside}) has its start values and no line here. Read them through {@link #push} and the methods beside it. The damage is in {@link BalanceConfig#damages}. */
    final Map<SpecialHit, ModConfigSpec.DoubleValue> push = new EnumMap<>(SpecialHit.class);
    /** Only for a blow that throws its target up. */
    private final Map<SpecialHit, ModConfigSpec.DoubleValue> lift = new EnumMap<>(SpecialHit.class);
    private final Map<SpecialHit, ModConfigSpec.DoubleValue> blockDamage = new EnumMap<>(SpecialHit.class);
    private final Map<SpecialHit, ModConfigSpec.BooleanValue> breaksBlock = new EnumMap<>(SpecialHit.class);
    /** How long the phases of every special last. Read them through {@link #lengths} and {@link #attackBlocks}. */
    private final Map<SpecialPhases, PhaseKeys> phaseKeys = new EnumMap<>(SpecialPhases.class);

    /** The config values of one special's phases. Null: the endlags of a movement that cannot fail, attackBlocks for a move that is no dash, and goesOn for one after which all comes at once. */
    private record PhaseKeys(ModConfigSpec.DoubleValue windUp, ModConfigSpec.DoubleValue attack,
                             ModConfigSpec.DoubleValue afterHit, @Nullable ModConfigSpec.DoubleValue afterBlock,
                             @Nullable ModConfigSpec.DoubleValue afterMiss, @Nullable ModConfigSpec.DoubleValue attackBlocks,
                             @Nullable ModConfigSpec.DoubleValue goesOn) {}
    /** Seconds before a special that prolongs a combo or waits for a blow may be used again. Read them through {@link #cooldownSeconds}. */
    public final Map<SpecialMove, ModConfigSpec.DoubleValue> cooldowns = new EnumMap<>(SpecialMove.class);
    /** Read it through {@link #energyFrom}. */
    private final ModConfigSpec.EnumValue<StyleStep> energyFrom;
    private final ModConfigSpec.DoubleValue runUpSpeed;
    public final ModConfigSpec.DoubleValue waveRadius;
    public final ModConfigSpec.DoubleValue elbowSafeFall;
    private final ModConfigSpec.DoubleValue brokenBlockSeconds;
    private final ModConfigSpec.DoubleValue dropkickBrokenSeconds;
    public final ModConfigSpec.DoubleValue dropkickBrokenPush;
    public final ModConfigSpec.DoubleValue dropkickChaseBlocks;
    public final ModConfigSpec.DoubleValue hammerRadius;
    private final ModConfigSpec.DoubleValue hammerCatchUp;
    public final ModConfigSpec.DoubleValue rareStanceChance;
    public final ModConfigSpec.DoubleValue uppercutHeight;
    public final ModConfigSpec.DoubleValue stompRadius;
    public final ModConfigSpec.DoubleValue crowdShare;
    public final ModConfigSpec.DoubleValue stompHop;
    public final ModConfigSpec.DoubleValue topRadius;
    public final ModConfigSpec.DoubleValue lastBlowReach;
    public final ModConfigSpec.DoubleValue closeReach;
    public final ModConfigSpec.DoubleValue pushReach;
    public final ModConfigSpec.DoubleValue lariatBlocks;
    public final ModConfigSpec.DoubleValue axeRadius;
    public final ModConfigSpec.DoubleValue axeMissHurts;
    public final ModConfigSpec.DoubleValue minStaminaToStart;
    public final ModConfigSpec.DoubleValue staminaInTheZone;
    public final ModConfigSpec.DoubleValue backKickStamina;
    private final Map<SpecialCard.Effort, ModConfigSpec.DoubleValue> stamina = new EnumMap<>(SpecialCard.Effort.class);
    public final ModConfigSpec.DoubleValue notReadySoundSeconds;
    public final ModConfigSpec.DoubleValue finalBlowBreakOffSeconds;
    public final ModConfigSpec.DoubleValue finalBlowFeintSeconds;
    private final ModConfigSpec.DoubleValue returnCatchUp;
    public final ModConfigSpec.DoubleValue headbuttCrack;
    public final ModConfigSpec.DoubleValue headbuttBrokenCrack;
    public final ModConfigSpec.DoubleValue headbuttKillStun;
    // What follows a hit of the Powerhouse's series (combat/special/FollowUps).
    public final ModConfigSpec.DoubleValue followUpCatchUp;
    public final ModConfigSpec.DoubleValue powerhouseStunSeconds;
    public final ModConfigSpec.DoubleValue shoveWallSeconds;
    public final ModConfigSpec.DoubleValue sweepReach;
    public final ModConfigSpec.DoubleValue sweepOthersPush;
    public final ModConfigSpec.DoubleValue braceWaitSeconds;
    public final ModConfigSpec.DoubleValue braceOpenSeconds;
    public final ModConfigSpec.DoubleValue roundReach;
    public final ModConfigSpec.DoubleValue afterDodgeSeconds;
    public final ModConfigSpec.DoubleValue afterDodgeStep;
    public final ModConfigSpec.DoubleValue runMissLongerSeconds;
    public final ModConfigSpec.DoubleValue shoveWallWithinSeconds;
    // The Powerhouse's blow on the ground with Focus (combat/special/PowerhouseForms, combat/special/GroundWave).
    public final ModConfigSpec.DoubleValue chargedSplashBlocks;
    public final ModConfigSpec.DoubleValue chargedWaveBlocks;
    public final ModConfigSpec.DoubleValue chargedWaveSeconds;
    public final ModConfigSpec.DoubleValue chargedPushBlocks;
    // The Trickster's chase. Read them through chaseLimits and chaseCatchUp.
    private final ModConfigSpec.IntValue chaseLeaps;
    private final ModConfigSpec.IntValue chaseLeapsUncharged;
    private final ModConfigSpec.DoubleValue chasePauseSeconds;
    private final ModConfigSpec.DoubleValue chaseCatchUp;
    private final ModConfigSpec.BooleanValue chaseSteered;

    SpecialConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("The special moves of the bare-hand fighting styles, one part for each blow.",
            "Their damage is in the balance profile: profile.<name>.damage.",
            "pushBlocks: how far a zombie-weight target slides over flat ground.",
            "All of these are calculated first guesses; nobody has measured them in game.").push("special");
        energyFrom = file.track(builder
            .comment("The step of the style ladder from which specials can carry cursed energy, in every style: LAG, ECHO, RHYTHM or MASTERY.",
                "Before it the energy key strengthens ordinary blows only: a special is plain, takes nothing from the Focus and sends no second",
                "impact, and the Trickster has only his plain leaps (chase.leapsUncharged) and no long rush. The author's rule: MASTERY.")
            .defineEnum("energyFrom", StyleStep.MASTERY));
        for (SpecialHit hit : SpecialHit.values()) {
            if (PutAside.is(hit)) {
                continue;
            }
            builder.push(hit.key());
            push.put(hit, file.track(builder.comment("Blocks this blow pushes its target. 0 = no push.")
                .defineInRange("pushBlocks", hit.defaultPush(), 0.0, 20.0)));
            if (hit.defaultLift() > 0.0) {
                lift.put(hit, file.track(builder.comment("Blocks this blow throws its target up, a heavier one than a zombie less high. 0 = not at all.",
                    "While it flies, the push carries it further than over the floor: nearly twice as far at 0.3 blocks, three to four times at 1.5.",
                    "A fall of more than 3 blocks hurts.")
                    .defineInRange("liftBlocks", hit.defaultLift(), 0.0, 10.0)));
            }
            // Called "blockDamage" and "breaksBlock" until Dec 26, as "twoHandPushReach" was "pushReach": a file from before would keep the numbers of then.
            blockDamage.put(hit, file.track(builder.comment("What a block of this blow costs the blocker, as a multiplier. 1.0 = like a punch.")
                .defineInRange("blockCostsTimes", hit.defaultBlockDamage(), 0.0, 20.0)));
            breaksBlock.put(hit, file.track(builder.comment("true = this blow goes through a raised guard as if it were not there, a parry included.")
                .define("goesThroughAGuard", hit.breaksBlockByDefault())));
            builder.pop();
        }
        builder.comment("How long the phases of every special last, in real seconds. The clip is played slower or faster to fit.",
            "windUpSeconds: from the press until the attack begins. The enemy can see it coming.",
            "attackSeconds: from there until the blow can hit nobody any more.",
            "endlagHitSeconds, endlagBlockSeconds, endlagMissSeconds: how long he stands open after that. No hit, no dodge, no",
            "  block until it is over. Block and miss are the punishment; it is never shorter than half a second in the struck",
            "  pose and the way back out of it, or than the clip in which he loses his balance. After a hit he has to be on his feet, and then comes the pause",
            "  (style.hitPauseSeconds), in which he is free. He is never free before the held picture of the hit moves again (section hitStop).",
            "goesOnSeconds: only for two moves: after a hit what goes on with the fight comes so soon after the attack, everything else when endlagHitSeconds",
            "  is over. After the Trickster's leap out of a run it is the next leap; after the kick of the Brawler's slide the next hit, a dodge or a block.",
            "attackBlocks: only for the moves out of a sprint: blocks from the take-off to the end of the attack, with nobody in",
            "  the way. In the wind-up before it he runs on at about runUpSpeed, and that comes on top.",
            "First guesses, to be tuned in the game.").push("phases");
        runUpSpeed = file.track(builder.comment("How fast he runs on in the wind-up of a special out of a sprint, in blocks per second. A sprint is 5.6.")
            .defineInRange("runUpSpeed", 5.6, 0.0, 20.0));
        for (SpecialPhases phases : SpecialPhases.values()) {
            if (PutAside.is(phases)) {
                continue;
            }
            builder.push(phases.key());
            Lengths lengths = phases.defaults();
            phaseKeys.put(phases, new PhaseKeys(
                file.seconds("windUpSeconds", lengths.windUp(), LONGEST_WIND_UP),
                file.seconds("attackSeconds", lengths.attack()),
                file.seconds("endlagHitSeconds", lengths.endlagHit()),
                phases.canFail() ? file.seconds("endlagBlockSeconds", lengths.endlagBlock()) : null,
                phases.canFail() ? file.seconds("endlagMissSeconds", lengths.endlagMiss()) : null,
                phases.isDash() ? file.track(builder.defineInRange("attackBlocks", ConfigFile.asWritten(phases.defaultAttackBlocks()), 0.5, 20.0)) : null,
                phases.goesOnSeconds() > 0.0F ? file.seconds("goesOnSeconds", phases.goesOnSeconds()) : null));
            builder.pop();
        }
        builder.pop();
        builder.comment("Seconds before a special that prolongs a combo or waits for a blow may be used again, for each of these moves its own. It starts",
            "when the move begins, also when the move meets nobody, is blocked or is broken off. Until then the key gives nothing for a move that",
            "prolongs a combo; from standing, and for one that waits for a blow, it gives the special without a direction.",
            "0 = no cooldown. A change counts at once, for a cooldown that is running too.").push("cooldown");
        for (SpecialMove move : SpecialCooldown.MOVES) {
            cooldowns.put(move, file.track(builder.defineInRange(cooldownKey(move), SpecialCooldown.DEFAULT_SECONDS, 0.0, 60.0)));
        }
        builder.pop();
        notReadySoundSeconds = file.track(builder
            .comment("A press of the special key for a special that still waits for its cooldown is heard by the player as two dull knocks. So many seconds",
                "pass at least before it is heard again, or a key that is hammered in a series would rattle. 0 = at every such press.")
            .defineInRange("notReadySoundSeconds", 0.5, 0.0, 5.0));
        waveRadius = file.track(builder
            .comment("Blocks from the middle of the Powerhouse's blows on the floor (standing, and the elbow drop) within which their splash reaches enemies.")
            .defineInRange("waveRadius", 3.0, 0.0, 16.0));
        elbowSafeFall = file.track(builder
            .comment("Blocks of a fall that do not hurt whoever lands on an enemy with his elbow. What is above that hurts as always,",
                "and with nobody hit all of it does.")
            .defineInRange("elbowSafeFall", 12.0, 0.0, 1000.0));
        stompRadius = file.track(builder
            .comment("Blocks from the middle of the Trickster's stomp on the floor within which its splash reaches enemies.")
            .defineInRange("stompRadius", 2.5, 0.0, 16.0));
        stompHop = file.track(builder
            .comment("Blocks the Trickster hops up in the air before he drops onto the floor with feet and fists, less under a low ceiling.",
                "That much of the fall does not hurt him, the rest does as always.")
            .defineInRange("stompHopBlocks", 1.5, 0.5, 6.0));
        topRadius = file.track(builder
            .comment("Blocks from the Trickster to the edge of an enemy's body within which his spinning top reaches. Drawn, his feet go round at 1.0 to 1.2.")
            .defineInRange("topRadius", 1.4, 0.5, 8.0));
        lastBlowReach = file.track(builder
            .comment("In a special of several blows only the last one kills; the others leave half a heart. When it lands on somebody, everybody else they have left with that",
                "dies of it too, up to so many blocks from the player, if he sees them and they do not block. 0 = only whom the blow itself meets.",
                "The Trickster's spinning top goes on past them, so its last kick takes them wherever they are, whether it lands or not.")
            .defineInRange("lastBlowTakesOthersBlocks", 3.5, 0.0, 16.0));
        closeReach = file.track(builder
            .comment("Blocks from where the Brawler begins his Liver Blow or his Rising Knee to the edge of an enemy's body in front of him within which it reaches.",
                "With nobody there the key gives no Liver Blow. Both go up to 0.7 further than drawn to be there.")
            .defineInRange("closeReach", 1.5, 0.5, 6.0));
        pushReach = file.track(builder
            .comment("Blocks from Base, when his push with both hands arrives, to the edge of a body in front of him that it still moves. Everybody there is pushed,",
                "and whoever stands right beside him up to four fifths of that away. Drawn, the palms come 0.9 blocks ahead of him.")
            .defineInRange("twoHandPushReach", 1.8, 0.5, 6.0));
        lariatBlocks = file.track(builder
            .comment("Blocks the Powerhouse flies in his Lariat, from the press until his foot is on the floor. Somebody nearer makes it shorter. Until Dec 27 it was 2.3,",
                "with a wind-up of 0.38 seconds (phases.lariatFar.windUpSeconds).")
            .defineInRange("lariatBlocks", LariatRules.WAY, 1.0, 5.0));
        axeRadius = file.track(builder
            .comment("Blocks round the place where the heel of Base's kick in the air comes down within which the floor hurts other enemies.")
            .defineInRange("axeKickRadius", 2.0, 0.0, 16.0));
        axeMissHurts = file.track(builder
            .comment("Health this kick costs Base when it meets nobody but the floor; 1 is half a heart. It never takes the last half heart.")
            .defineInRange("axeKickMissHurts", 1.0, 0.0, 20.0));
        minStaminaToStart = file.track(builder
            .comment("With so much stamina any special may begin, whatever it costs: it takes what is there and leaves the bar empty. With less he has to wait.",
                "A special that costs less than this begins with its price. One that the Focus pays for never asks.")
            .defineInRange("minStaminaToStart", 1.0, 0.0, 100.0));
        for (SpecialCard.Effort effort : SpecialCard.Effort.values()) {
            stamina.put(effort, file.track(builder
                .comment("Stamina a special costs without Focus: " + effort.inWords() + ". Heavy armor makes it dearer, the Zone cheaper. 0 = free.")
                .defineInRange(effort.key(), effort.usual(), 0.0, 100.0)));
        }
        staminaInTheZone = file.track(builder
            .comment("The same for the moves that only the Zone has, before blackFlash.zone.staminaCostFactor.")
            .defineInRange("staminaInTheZone", 2.0, 0.0, 100.0));
        backKickStamina = file.track(builder
            .comment("The same for Base's kick to the side alone: as much as his dodge, because no blow finds him while he rolls. 0 = free.")
            .defineInRange("backKickStamina", 1.5, 0.0, 100.0));
        finalBlowBreakOffSeconds = file.track(builder
            .comment("The block key breaks the wind-up of the Brawler's Final Blow off until so many seconds before the fist goes.",
                "0 = until it goes. As much as the wind-up lasts (phases.finalBlowWeight.windUpSeconds) = never.")
            .defineInRange("finalBlowBreakOffSeconds", 0.2, 0.0, 10.0));
        finalBlowFeintSeconds = file.track(builder
            .comment("Seconds in which the Brawler is open after he has broken Final Blow off: he can't block, dodge or strike, and any blow staggers him.",
                "A block key that is still down raises the guard after it. 0 = he blocks at once.")
            .defineInRange("finalBlowFeintSeconds", 0.4, 0.0, 3.0));
        returnCatchUp = file.track(builder
            .comment("Blocks the first step of Base's Return Blow goes further than drawn, to reach an enemy whom the hit before has pushed away.",
                "After the last hit of the series, which pushes 2.5 blocks, it takes about 2.")
            .defineInRange("returnCatchUpBlocks", 2.0, 0.0, 5.0));
        crowdShare = file.track(builder
            .comment("What every enemy after the first one gets of the Trickster's stomp and spinning top: this part of the damage,",
                "the stagger and the push, and he is not thrown. 1.0 = as much as the first one, the throw too. A crowd is the Powerhouse's work.",
                "The same part of the damage gets whoever stands beside the enemy the Brawler's Counter Barrage answers; its last blow throws him all the same.")
            .defineInRange("crowdShare", 0.4, 0.0, 1.0));
        uppercutHeight = file.track(builder
            .comment("Blocks the Brawler leaps up in his Rising Uppercut, less under a ceiling. How high the enemy flies is uppercutFromBelow.liftBlocks.")
            .defineInRange("uppercutHeight", 2.2, 0.5, 8.0));
        rareStanceChance = file.track(builder
            .comment("How often the Brawler takes a rare stance when he waits for a blow (Counter Barrage), 0 to 1. All rare ones share",
                "this number evenly. Only the picture differs.")
            .defineInRange("rareStanceChance", 0.15, 0.0, 1.0));
        brokenBlockSeconds = file.track(builder
            .comment("Seconds whoever blocked staggers on the spot when the Trickster's stomp or spinning top breaks his block. Without a block it throws him.",
                "Long enough for a leap or a hit that follows at once.")
            .defineInRange("brokenBlockSeconds", 1.3, 0.1, 5.0));
        dropkickBrokenSeconds = file.track(builder
            .comment("Seconds whoever blocked staggers back when the Powerhouse's dropkick breaks his block. In this time he cannot block, and the",
                "Powerhouse runs after him: the second blow lands about 1.9 seconds after the kick.")
            .defineInRange("dropkickBrokenBlockSeconds", 2.0, 0.1, 5.0));
        dropkickBrokenPush = file.track(builder
            .comment("Blocks he staggers back in that time, a heavier one than a zombie less far.")
            .defineInRange("dropkickBrokenPushBlocks", 8.5, 0.0, 20.0));
        dropkickChaseBlocks = file.track(builder
            .comment("The Powerhouse runs after him by himself when he will be no further away than this. 0 = he never does.")
            .defineInRange("dropkickChaseBlocks", 7.0, 0.0, 10.0));
        hammerRadius = file.track(builder
            .comment("Blocks round the place where the Powerhouse's two hands come down from above within which the splash reaches enemies.")
            .defineInRange("hammerRadius", 2.0, 0.0, 16.0));
        hammerCatchUp = file.track(builder
            .comment("The last hit of the Powerhouse's series throws the enemy back. The special after it, both hands from above, goes at most so",
                "many blocks further than drawn to reach the enemy.")
            .defineInRange("hammerCatchUpBlocks", 2.5, 0.0, 10.0));
        headbuttCrack = file.track(builder
            .comment("Blocks round the Trickster's foot in which the floor breaks under his headbutt. Only a picture, no block changes. 0 = none.")
            .defineInRange("headbuttCrackBlocks", 1.0, 0.0, 8.0));
        headbuttBrokenCrack = file.track(builder
            .comment("The same round an enemy whose block the headbutt has broken. He falls over there.")
            .defineInRange("headbuttBrokenCrackBlocks", 3.0, 0.0, 8.0));
        headbuttKillStun = file.track(builder
            .comment("When the headbutt after the last hit kills, the body goes into the ground, and everybody hostile in the broken floor staggers for so many seconds.")
            .defineInRange("headbuttKillStunSeconds", 0.5, 0.1, 5.0));
        followUpCatchUp = file.track(builder
            .comment("Blocks the Powerhouse's special after a hit goes further than drawn, to reach an enemy whom the hit has pushed away.")
            .defineInRange("followUpCatchUpBlocks", 1.0, 0.0, 5.0));
        powerhouseStunSeconds = file.track(builder
            .comment("Seconds an enemy is stunned by the two specials of the Powerhouse that leave him on his feet in the middle of a series,",
                "the shoulder shove and the side sweep. The other specials stagger for 0.83. The limit hold.mostInARowSeconds still counts.")
            .defineInRange("powerhouseStunSeconds", 1.2, 0.1, 5.0));
        shoveWallSeconds = file.track(builder
            .comment("Seconds an enemy is stunned when the Powerhouse's shoulder shove or the Trickster's kick from behind sends him into a wall. Once for each blow.",
                "The limit hold.mostInARowSeconds still counts, so late in a long series it is shorter.")
            .defineInRange("shoveWallSeconds", 2.0, 0.1, 10.0));
        sweepReach = file.track(builder
            .comment("Blocks from the middle of the Powerhouse to the edge of a body that his side sweep still reaches.",
                "Everybody there is hit, from straight ahead round one side to a little behind him.")
            .defineInRange("sweepReachBlocks", 2.1, 0.5, 8.0));
        sweepOthersPush = file.track(builder
            .comment("Blocks the side sweep in the middle of a series sends everybody to the side whom it does not leave near the Powerhouse.",
                "Whoever his last hit was about stays near. After a dodge nobody stays, and all of them go as far as pushBlocks of the side sweep says.")
            .defineInRange("sweepOthersPushBlocks", 5.0, 0.0, 12.0));
        braceWaitSeconds = file.track(builder
            .comment("Seconds the Powerhouse stands braced and waits for a blow, after a quarter of a second in which he sets himself.",
                "The first blow from the front that a guard could stop starts his answer. When none comes he is free again.")
            .defineInRange("braceWaitSeconds", 0.94, 0.1, 5.0));
        braceOpenSeconds = file.track(builder
            .comment("Seconds he stands open after that wait when nobody struck and he had not hit anybody before it. Right after a hit it is a quarter of a second.")
            .defineInRange("braceOpenSeconds", 0.5, 0.1, 5.0));
        roundReach = file.track(builder
            .comment("Blocks within which an enemy has to stand in front of the Trickster, so that he can go round him: for the kick from behind and for his dash.",
                "With nobody so near the key gives the special without a direction.")
            .defineInRange("roundReachBlocks", 3.0, 1.0, 5.0));
        afterDodgeSeconds = file.track(builder
            .comment("The special key after a dodge to the left or right gives the special to that side, at once with its blow and at the enemy: until so many seconds",
                "after the end of the dodge. A press in the dodge counts too, and no direction has to be held. 0 = only that press.")
            .defineInRange("afterDodgeSeconds", 0.4, 0.0, 2.0));
        afterDodgeStep = file.track(builder
            .comment("Blocks he steps up to the enemy at most in that special. The dodge has taken him away from him.")
            .defineInRange("afterDodgeStepBlocks", 1.5, 0.0, 4.0));
        runMissLongerSeconds = file.track(builder
            .comment("So many seconds longer he stands open after a special out of a sprint that met nobody, in all four styles: on top of endlagMissSeconds of the",
                "part of that move in special.phases. 0 = only that. Drawn for up to half a second; with more he does it more slowly.")
            .defineInRange("runMissLongerSeconds", 0.5, 0.0, 1.0));
        shoveWallWithinSeconds = file.track(builder
            .comment("For so many seconds after that blow a wall counts. 0 = never.")
            .defineInRange("shoveWallWithinSeconds", 0.6, 0.0, 5.0));
        builder.comment("What Focus adds to the Powerhouse's blow on the ground, from the step special.energyFrom on. All of these are first guesses.").push("charged");
        chargedSplashBlocks = file.track(builder
            .comment("Blocks the splash reaches further (waveRadius). Heavy armor makes it less.").defineInRange("splashBlocks", 2.0, 0.0, 16.0));
        chargedWaveBlocks = file.track(builder
            .comment("Blocks the wave runs further than a plain splash. Heavy armor makes it less.").defineInRange("waveBlocks", 4.0, 0.0, 16.0));
        chargedWaveSeconds = file.track(builder
            .comment("Seconds the wave needs to its edge.").defineInRange("waveSeconds", 0.4, 0.05, 5.0));
        chargedPushBlocks = file.track(builder
            .comment("Blocks the wave pushes an enemy.").defineInRange("pushBlocks", 2.0, 0.0, 20.0));
        builder.pop();
        builder.comment("The Trickster's chase: a hit has landed, the key is pressed, he leaps after the enemy; when the leap lands he may",
            "leap again. After a combo hit it goes forward, after the knee out of a sprint up, after the kick in the air",
            "down, and never the same way twice in a row. How soon the same leap may come again: special.cooldown.").push("chase");
        chaseLeaps = file.track(builder
            .comment("Leaps in one chase when each of them is paid: special.energyFrom is reached, the energy key is on and the Focus holds",
                "the cell for it when the leap begins.",
                "The last of them lays the enemy down, the others leave him standing.")
            .defineInRange("leaps", 3, 1, 10));
        chaseLeapsUncharged = file.track(builder
            .comment("How many of them are plain: they need neither the energy key nor the Focus, and take nothing.",
                "Before the step special.energyFrom these are all he has. An ordinary hit that lands opens them anew.")
            .defineInRange("leapsUncharged", 1, 0, 10));
        chasePauseSeconds = file.track(builder
            .comment("A chase is forgotten after this many seconds without a landed hit. When it is over (its last leap, a miss,",
                "a blow you take), the next ordinary hit that lands begins a new one. A leap without a hit before it (out of a run)",
                "begins one only this many seconds after the last leap began.")
            .defineInRange("pauseSeconds", 2.0, 0.0, 60.0));
        chaseCatchUp = file.track(builder
            .comment("Blocks a leap travels at most further than drawn to reach an enemy who has been pushed away.")
            .defineInRange("catchUpBlocks", 2.5, 0.0, 10.0));
        chaseSteered = file.track(builder
            .comment("After a combo hit the movement key held with the special picks the leap: left or right goes round the enemy,",
                "back pushes off him. false = always the leap forward.")
            .define("movementKeys", true));
        builder.pop();
        builder.pop();
    }

    /** The part of a blow that weakens in a crowd which everybody after the first enemy gets ({@link SpecialHit#weakensInACrowd}, {@code SpecialAims.answerEverybodyInFront}). */
    public float crowdShare() {
        return crowdShare.get().floatValue();
    }

    /** The blocks a special move's blow pushes a zombie-weight target. */
    public float push(SpecialHit hit) {
        return ConfigFile.number(push.get(hit), (float) hit.defaultPush());
    }

    /** The blocks a special move's blow throws a zombie-weight target up; 0 for most of them. */
    public float lift(SpecialHit hit) {
        return ConfigFile.number(lift.get(hit), (float) hit.defaultLift());
    }

    /** Blocks a special after a hit of the Powerhouse goes further than drawn. */
    public float followUpCatchUp() {
        return followUpCatchUp.get().floatValue();
    }

    /** Blocks Base's Return Blow goes further than drawn after an enemy. */
    public float returnCatchUp() {
        return returnCatchUp.get().floatValue();
    }

    /** What a block of this blow costs the blocker, as a multiplier of what a punch costs him. */
    public float blockDamage(SpecialHit hit) {
        return ConfigFile.number(blockDamage.get(hit), (float) hit.defaultBlockDamage());
    }

    /** Does this blow go through a raised guard? */
    public boolean breaksBlock(SpecialHit hit) {
        ModConfigSpec.BooleanValue breaks = breaksBlock.get(hit);
        return breaks == null ? hit.breaksBlockByDefault() : breaks.get();
    }

    /** How long whoever keeps his feet staggers when this blow has broken his block ({@link SpecialHit#staggersWhoeverBlocks}). */
    public float brokenBlockSeconds(SpecialHit hit) {
        return (hit == SpecialHit.DROPKICK ? dropkickBrokenSeconds : brokenBlockSeconds).get().floatValue();
    }

    /** How long the phases of a special last. */
    public Lengths lengths(SpecialPhases phases) {
        PhaseKeys keys = phaseKeys.get(phases);
        if (keys == null) {
            return phases.defaults();
        }
        float afterHit = ConfigFile.number(keys.afterHit(), 0.0F);
        return new Lengths(ConfigFile.number(keys.windUp(), 0.0F), ConfigFile.number(keys.attack(), 0.0F), afterHit,
            ConfigFile.number(keys.afterBlock(), afterHit), ConfigFile.number(keys.afterMiss(), afterHit));
    }

    /** The setting for the wind-up of a special, for {@code dev/testui/TestDial}. */
    public ModConfigSpec.DoubleValue windUp(SpecialPhases phases) {
        return phaseKeys.get(phases).windUp();
    }

    /** Seconds after a hit of this special from which what goes on with the fight may follow already ({@link SpecialPhases#goesOnSeconds}). */
    public float goesOnSeconds(SpecialPhases phases) {
        PhaseKeys keys = phaseKeys.get(phases);
        return keys == null ? phases.goesOnSeconds() : ConfigFile.number(keys.goesOn(), 0.0F);
    }

    /** Blocks a special out of a sprint covers from its take-off to the end of its attack when nobody is in the way. */
    public float attackBlocks(SpecialPhases phases) {
        PhaseKeys keys = phaseKeys.get(phases);
        return keys == null ? phases.defaultAttackBlocks() : ConfigFile.number(keys.attackBlocks(), 0.0F);
    }

    /** "return_blow" becomes "returnBlowSeconds". */
    private String cooldownKey(SpecialMove move) {
        String[] words = move.id().split("_");
        StringBuilder key = new StringBuilder(words[0]);
        for (int word = 1; word < words.length; word++) {
            key.append(Character.toUpperCase(words[word].charAt(0))).append(words[word].substring(1));
        }
        return key.append("Seconds").toString();
    }

    /** Seconds before this special may be used again; 0 for every one that has no cooldown ({@link SpecialCooldown#MOVES}). */
    public double cooldownSeconds(SpecialMove move) {
        ModConfigSpec.DoubleValue seconds = cooldowns.get(move);
        return seconds == null ? 0.0 : seconds.get();
    }

    /** What this special costs in stamina without Focus, before armor, the balance profile and the Zone. */
    public float staminaOf(SpecialMove move) {
        // The oldest of these keys stays in players' files, and he rolls in this kick as in no other.
        return (move == SpecialMove.BACK_KICK ? backKickStamina : stamina.get(SpecialCard.of(move).effort())).get().floatValue();
    }

    /** From this step of the style ladder on a special may carry energy, whatever the style. */
    public StyleStep energyFrom() {
        return energyFrom.get();
    }

    /** Blocks per second in the wind-up of a special out of a sprint. */
    public float runUpSpeed() {
        return runUpSpeed.get().floatValue();
    }

    /** The numbers of the Trickster's chase, for {@link ChaseRules}. */
    public ChaseRules.Limits chaseLimits() {
        return new ChaseRules.Limits(chaseLeaps.get(), chaseLeapsUncharged.get(),
            (int) Math.round(chasePauseSeconds.get() * 20.0),
            chaseSteered.get());
    }

    /** How many blocks further than drawn a leap of the chase goes after the enemy. Asked on the player's client too. */
    public float chaseCatchUp() {
        return chaseCatchUp.get().floatValue();
    }

    /** The same for the blow with both hands after the last hit of the Powerhouse's series. */
    public float hammerCatchUp() {
        return hammerCatchUp.get().floatValue();
    }
}
