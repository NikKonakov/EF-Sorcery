package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * What the skills of cursed energy cost and do. Section {@code energySkills}.
 * Read a value as {@code SorceryConfig.ENERGY_SKILLS.name.get()}, only while a world is running.
 */
public final class EnergySkillsConfig {
    public final ModConfigSpec.DoubleValue refillPauseSeconds;
    public final ModConfigSpec.DoubleValue keySoundAfterSeconds;
    public final ModConfigSpec.DoubleValue keySoundPauseSeconds;
    public final ModConfigSpec.BooleanValue startedGoOn;

    public final ModConfigSpec.BooleanValue outburstOn;
    public final EnergyPrice outburstPrice;
    public final ModConfigSpec.DoubleValue outburstReach;
    public final ModConfigSpec.DoubleValue outburstDegrees;
    public final ModConfigSpec.DoubleValue outburstPushBlocks;
    public final ModConfigSpec.DoubleValue outburstRestSeconds;

    public final ModConfigSpec.BooleanValue thornsOn;
    public final ModConfigSpec.BooleanValue thornsNeedsKey;
    public final EnergyPrice thornsPrice;
    public final ModConfigSpec.DoubleValue thornsShare;
    public final ModConfigSpec.DoubleValue thornsParryFactor;
    public final ModConfigSpec.DoubleValue thornsMost;
    public final ModConfigSpec.BooleanValue thornsParryKills;
    public final ModConfigSpec.DoubleValue thornsFlinchSeconds;
    public final ModConfigSpec.BooleanValue storedPulseOn;
    public final EnergyPrice storedPulsePrice;
    public final ModConfigSpec.DoubleValue storedPulseShare;
    public final ModConfigSpec.DoubleValue storedPulseMost;
    public final ModConfigSpec.DoubleValue storedPulseReach;
    public final ModConfigSpec.DoubleValue storedPulseDegrees;
    public final ModConfigSpec.DoubleValue storedPulseStunSeconds;
    public final ModConfigSpec.BooleanValue shockSlowOn;
    public final EnergyPrice shockSlowPrice;
    public final ModConfigSpec.DoubleValue shockSlowShare;
    public final ModConfigSpec.DoubleValue shockSlowSeconds;

    public final ModConfigSpec.BooleanValue breakFreeOn;
    public final EnergyPrice breakFreePrice;
    public final ModConfigSpec.DoubleValue breakFreeRestSeconds;
    public final ModConfigSpec.DoubleValue breakFreeMinStunSeconds;
    public final ModConfigSpec.DoubleValue breakFreeSteadySeconds;
    public final ModConfigSpec.BooleanValue breakFreeInTheAir;

    public final ModConfigSpec.BooleanValue quickLegsOn;
    public final EnergyPrice quickLegsPrice;
    public final ModConfigSpec.DoubleValue quickLegsBlocks;
    public final ModConfigSpec.DoubleValue quickLegsSpeed;
    public final ModConfigSpec.BooleanValue quickLegsDodges;
    public final EnergyPrice quickLegsDodgePrice;
    public final ModConfigSpec.DoubleValue quickLegsDodgeSpeed;
    public final ModConfigSpec.BooleanValue cursedRunOn;
    public final ModConfigSpec.DoubleValue cursedRunWaitSeconds;
    public final ModConfigSpec.DoubleValue cursedRunSpeed;
    public final ModConfigSpec.DoubleValue cursedRunSpeedBraced;
    public final ModConfigSpec.DoubleValue cursedRunBlocks;
    public final ModConfigSpec.DoubleValue cursedRunRestSeconds;
    public final ModConfigSpec.DoubleValue cursedRunCalmSeconds;

    public final ModConfigSpec.BooleanValue redirectOn;
    public final EnergyPrice redirectPrice;
    public final ModConfigSpec.DoubleValue redirectReach;
    public final ModConfigSpec.DoubleValue redirectSeconds;
    public final ModConfigSpec.DoubleValue redirectStunSeconds;

    public final ModConfigSpec.BooleanValue ricochetOn;
    public final EnergyPrice ricochetPrice;
    public final ModConfigSpec.DoubleValue ricochetReach;
    public final ModConfigSpec.DoubleValue ricochetShooterReach;
    public final ModConfigSpec.BooleanValue arrowCatchOn;
    public final ModConfigSpec.DoubleValue arrowCatchSeconds;
    public final ModConfigSpec.DoubleValue arrowCatchDamage;
    public final ModConfigSpec.DoubleValue arrowCatchStunSeconds;
    public final ModConfigSpec.BooleanValue scatterOn;
    public final ModConfigSpec.DoubleValue scatterDegrees;
    public final ModConfigSpec.DoubleValue scatterDamage;

    public final ModConfigSpec.BooleanValue pierceOn;
    public final EnergyPrice piercePrice;
    public final ModConfigSpec.DoubleValue pierceShare;
    public final ModConfigSpec.DoubleValue pierceMost;
    public final ModConfigSpec.DoubleValue pierceReach;
    public final ModConfigSpec.IntValue pierceTargets;
    public final ModConfigSpec.DoubleValue pierceFlinchSeconds;
    public final ModConfigSpec.BooleanValue crushingTouchOn;
    public final EnergyPrice crushingTouchPrice;
    public final ModConfigSpec.DoubleValue crushingTouchGuardTimes;
    public final ModConfigSpec.DoubleValue crushingTouchArmorIgnored;
    public final ModConfigSpec.BooleanValue phantomReachOn;
    public final EnergyPrice phantomReachPrice;
    public final ModConfigSpec.DoubleValue phantomReachBlocks;
    public final ModConfigSpec.BooleanValue implosionOn;
    public final EnergyPrice implosionPrice;
    public final ModConfigSpec.DoubleValue implosionHeapBlocks;
    public final ModConfigSpec.DoubleValue implosionStunSeconds;
    public final ModConfigSpec.BooleanValue instantPulseOn;
    public final EnergyPrice instantPulsePrice;
    public final ModConfigSpec.DoubleValue instantPulseReach;
    public final ModConfigSpec.DoubleValue instantPulseRestSeconds;
    public final ModConfigSpec.BooleanValue blastEscapeOn;
    public final EnergyPrice blastEscapePrice;
    public final ModConfigSpec.DoubleValue blastEscapeReach;
    public final ModConfigSpec.DoubleValue blastEscapePushBlocks;
    public final ModConfigSpec.DoubleValue blastEscapeRestSeconds;
    public final ModConfigSpec.BooleanValue phantomSlipOn;
    public final EnergyPrice phantomSlipPrice;
    public final ModConfigSpec.DoubleValue phantomSlipSeconds;
    public final ModConfigSpec.BooleanValue phantomWallOn;
    public final EnergyPrice phantomWallPrice;
    public final ModConfigSpec.DoubleValue phantomWallAfterSeconds;
    public final ModConfigSpec.BooleanValue wallCrushOn;
    public final EnergyPrice wallCrushPrice;
    public final ModConfigSpec.DoubleValue wallCrushStunSeconds;
    public final ModConfigSpec.DoubleValue wallCrushDamageShare;
    public final ModConfigSpec.BooleanValue anyBloodPaysOn;
    public final ModConfigSpec.IntValue anyBloodHits;
    public final ModConfigSpec.BooleanValue debtorsFuryOn;
    public final EnergyPrice debtorsFuryPrice;
    public final ModConfigSpec.DoubleValue debtorsFuryDamage;

    public final ModConfigSpec.BooleanValue rubbleOn;
    public final EnergyPrice rubblePrice;
    public final EnergyPrice rubbleChunkPrice;
    public final ModConfigSpec.DoubleValue rubbleChunkArmorSeconds;
    public final ModConfigSpec.DoubleValue rubbleSpeed;
    public final ModConfigSpec.DoubleValue rubbleWiderAtHand;
    public final ModConfigSpec.DoubleValue rubbleWiderFar;
    public final ModConfigSpec.DoubleValue rubbleWidestFrom;
    public final ModConfigSpec.DoubleValue rubbleStunSeconds;
    public final ModConfigSpec.DoubleValue rubblePushBlocks;
    public final ModConfigSpec.DoubleValue rubbleDropReach;
    public final ModConfigSpec.DoubleValue rubbleDropStunSeconds;

    public final ModConfigSpec.BooleanValue reboundOn;
    public final ModConfigSpec.BooleanValue reboundNeedsKey;
    public final EnergyPrice reboundPrice;
    public final ModConfigSpec.DoubleValue reboundBlocks;
    public final ModConfigSpec.DoubleValue reboundSpeed;
    public final ModConfigSpec.DoubleValue reboundWithinSeconds;
    public final ModConfigSpec.DoubleValue reboundStunSeconds;
    public final ModConfigSpec.BooleanValue reboundOffTheWall;
    public final ModConfigSpec.DoubleValue reboundHangSeconds;
    public final ModConfigSpec.DoubleValue reboundAgainSeconds;

    public final ModConfigSpec.BooleanValue borrowedTimeOn;
    public final EnergyPrice borrowedTimePrice;
    public final ModConfigSpec.BooleanValue borrowedTimeShots;
    public final ModConfigSpec.BooleanValue cursedJumpOn;
    public final EnergyPrice cursedJumpPrice;
    public final ModConfigSpec.DoubleValue cursedJumpLeastPrice;
    public final ModConfigSpec.DoubleValue cursedJumpFullSeconds;
    public final ModConfigSpec.DoubleValue cursedJumpLowestBlocks;
    public final ModConfigSpec.DoubleValue cursedJumpHighestBlocks;
    public final ModConfigSpec.DoubleValue cursedJumpAhead;
    public final ModConfigSpec.BooleanValue cursedJumpSoftLanding;
    public final ModConfigSpec.BooleanValue airPushesOn;
    public final ModConfigSpec.DoubleValue airPushesMost;
    public final EnergyPrice airPushPrice;
    public final ModConfigSpec.DoubleValue airPushBlocks;
    public final ModConfigSpec.DoubleValue airPushAhead;
    public final ModConfigSpec.BooleanValue airPushStopsFall;
    public final ModConfigSpec.BooleanValue airMasterOn;
    public final ModConfigSpec.DoubleValue airMasterMore;
    public final ModConfigSpec.DoubleValue airMasterFarther;
    public final ModConfigSpec.BooleanValue jumpAtEnemyOn;
    public final ModConfigSpec.DoubleValue jumpAtEnemyBlocks;
    public final ModConfigSpec.DoubleValue jumpAtEnemyHigherBy;
    public final ModConfigSpec.DoubleValue jumpAtEnemyDegrees;
    public final ModConfigSpec.DoubleValue jumpAtEnemyPunches;
    public final ModConfigSpec.DoubleValue jumpAtEnemyStunSeconds;
    public final ModConfigSpec.DoubleValue jumpAtEnemyPushBlocks;
    public final ModConfigSpec.IntValue borrowedTimeHits;
    public final ModConfigSpec.DoubleValue borrowedTimeSameEnemySeconds;
    public final ModConfigSpec.DoubleValue borrowedTimeHealth;
    public final ModConfigSpec.DoubleValue borrowedTimeRestSeconds;
    public final ModConfigSpec.BooleanValue wardingRingOn;
    public final EnergyPrice wardingRingPrice;
    public final ModConfigSpec.DoubleValue wardingRingSeconds;
    public final ModConfigSpec.DoubleValue wardingRingReach;
    public final ModConfigSpec.DoubleValue wardingRingRestSeconds;
    public final ModConfigSpec.BooleanValue energySurgeOn;
    public final EnergyPrice energySurgePrice;
    public final ModConfigSpec.DoubleValue energySurgeCells;
    public final ModConfigSpec.DoubleValue energySurgeRestSeconds;
    public final ModConfigSpec.BooleanValue surgeBackOn;
    public final EnergyPrice surgeBackPrice;
    public final ModConfigSpec.DoubleValue surgeBackPoints;
    public final ModConfigSpec.BooleanValue cursedPresenceOn;
    public final EnergyPrice cursedPresencePrice;
    public final ModConfigSpec.DoubleValue cursedPresenceHoldSeconds;
    public final ModConfigSpec.DoubleValue cursedPresenceReach;
    public final ModConfigSpec.DoubleValue cursedPresenceSeconds;
    public final ModConfigSpec.DoubleValue cursedPresenceBlocks;
    public final ModConfigSpec.DoubleValue cursedPresenceMostHealth;
    public final ModConfigSpec.DoubleValue cursedPresenceRestSeconds;
    public final ModConfigSpec.BooleanValue cursedShroudOn;
    public final EnergyPrice cursedShroudPrice;
    public final ModConfigSpec.DoubleValue cursedShroudSeconds;
    public final ModConfigSpec.DoubleValue cursedShroudDamage;
    public final ModConfigSpec.DoubleValue cursedShroudDamagePerCell;
    public final ModConfigSpec.DoubleValue cursedShroudRestSeconds;
    public final ModConfigSpec.BooleanValue cursedSenseOn;
    public final EnergyPrice cursedSensePrice;
    public final ModConfigSpec.DoubleValue cursedSenseSeconds;
    public final ModConfigSpec.DoubleValue cursedSenseReach;
    public final ModConfigSpec.DoubleValue cursedSenseTraceReach;
    public final ModConfigSpec.BooleanValue surfaceStrideOn;
    public final EnergyPrice surfaceStridePrice;
    public final ModConfigSpec.DoubleValue surfaceStrideLavaSeconds;
    public final ModConfigSpec.BooleanValue wallVaultOn;
    public final EnergyPrice wallVaultPrice;
    public final ModConfigSpec.DoubleValue wallVaultBlocks;
    public final ModConfigSpec.DoubleValue wallVaultAhead;
    public final ModConfigSpec.DoubleValue wallVaultReach;
    public final ModConfigSpec.BooleanValue skyHangOn;
    public final EnergyPrice skyHangPrice;
    public final ModConfigSpec.DoubleValue skyHangSeconds;
    public final ModConfigSpec.DoubleValue skyHangMost;
    public final ModConfigSpec.BooleanValue heavyGroundOn;
    public final EnergyPrice heavyGroundPrice;
    public final ModConfigSpec.DoubleValue heavyGroundFall;
    public final ModConfigSpec.DoubleValue heavyGroundReach;
    public final ModConfigSpec.DoubleValue heavyGroundSeconds;
    public final ModConfigSpec.DoubleValue heavyGroundSlower;
    public final ModConfigSpec.BooleanValue livingBombOn;
    public final EnergyPrice livingBombPrice;
    public final ModConfigSpec.DoubleValue livingBombSpeed;
    public final ModConfigSpec.DoubleValue livingBombReach;
    public final ModConfigSpec.DoubleValue livingBombSeconds;

    public final ModConfigSpec.BooleanValue afterimageFeintOn;
    public final EnergyPrice afterimageFeintPrice;
    public final ModConfigSpec.DoubleValue afterimageFeintSeconds;
    public final ModConfigSpec.DoubleValue afterimageFeintRestSeconds;
    public final ModConfigSpec.DoubleValue afterimageFeintLures;
    public final ModConfigSpec.DoubleValue afterimageFeintReach;
    public final ModConfigSpec.DoubleValue afterimageFeintStagger;

    public final ModConfigSpec.BooleanValue riskVowOn;
    public final ModConfigSpec.DoubleValue riskVowHealth;
    public final ModConfigSpec.DoubleValue riskVowPrice;
    public final ModConfigSpec.DoubleValue riskVowAttackSpeed;
    public final ModConfigSpec.BooleanValue noGuardVowOn;
    public final ModConfigSpec.DoubleValue noGuardVowGain;

    EnergySkillsConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("The skills of cursed energy: what the violet bar is spent on. Every price is a share of the full bar, 0 to 1.",
            "All numbers are first values and not balanced yet. With too little energy a skill does not come, and nothing is taken.",
            "Outburst, Thorns, the cursed dash, Ricochet, Pierce, the Rubble, the Rebound and the Redirect begin only with the skill key (mouse button 5 by default): it is a key of its own,",
            "not the energy key, and with energyKey.toggle a press switches it on and the next press off.").push("energySkills");
        refillPauseSeconds = file.track(builder
            .comment("Seconds after a payment in which the bar does not refill by itself. Hits still fill it.")
            .defineInRange("refillPauseSeconds", 5.0, 0.0, 600.0));
        keySoundAfterSeconds = file.track(builder
            .comment("The player hears his skill key light the energy on his forearms, and put it out. It is heard to go out only after",
                "it was lit for so many seconds, or a short press would be two sounds within a breath. 0 = every time.")
            .defineInRange("keySoundAfterSeconds", 0.35, 0.0, 5.0));
        keySoundPauseSeconds = file.track(builder
            .comment("So many seconds pass at least before the energy of the skill key is heard to be lit again, and the same before it is heard",
                "to go out again, or a key that is hammered would rattle. 0 = every time.")
            .defineInRange("keySoundPauseSeconds", 0.5, 0.0, 5.0));
        startedGoOn = file.track(builder
            .comment("true = a skill that was started goes on when the skill key comes up: the cursed sprint runs its way, a charged jump waits for the jump key alone,",
                "one press feeds the guard until it comes down, and a blow in which the key was on at any time pierces. false = the key has to be held all the while.")
            .define("startedGoOn", true));
        builder.comment("Outburst: the Zone out of the block with the skill key on. It reaches further, and everybody it meets is thrown on his back: time to get away.",
            "When it may come and its blow are the Zone's (style.guardZone); the damage of the energy in it is outburstEnergy in the balance profile.").push("outburst");
        outburstOn = file.track(builder
            .comment("false = Sorcerers do not have this skill; the Zone is always the plain one.")
            .define("outburstOn", true));
        outburstPrice = price(file, "outburst", 25.0, 0.2,
            "Its price in cursed energy, on top of a share of the full bar.");
        outburstReach = file.track(builder
            .comment("Blocks from him to the edge of an enemy's body. The plain Zone has style.guardZone.zoneReach.")
            .defineInRange("outburstReach", 4.0, 0.0, 16.0));
        outburstDegrees = file.track(builder
            .comment("How wide it sweeps, in degrees. 360 = all round him, whatever the style's plain Zone does.")
            .defineInRange("outburstDegrees", 360.0, 30.0, 360.0));
        outburstPushBlocks = file.track(builder
            .comment("How far it throws them away from him, in blocks.")
            .defineInRange("outburstPushBlocks", 3.5, 0.0, 16.0));
        outburstRestSeconds = file.track(builder
            .comment("Seconds from an Outburst to the next Zone or Outburst.")
            .defineInRange("outburstRestSeconds", 10.0, 0.0, 600.0));
        builder.pop();

        builder.comment("Thorns: with the skill key on, every blow the raised guard stops gives a part of itself back to whoever struck with his own hand. He flinches and is not pushed.",
            "A block never takes his last health, a parry may. It is no blow of the player: no Focus, no energy, no progress.").push("thorns");
        thornsOn = file.track(builder
            .comment("false = Sorcerers do not have this skill.")
            .define("thornsOn", true));
        thornsNeedsKey = file.track(builder
            .comment("true = the thorns are out only in a guard that the skill key feeds, so that he chooses when the block eats the bar. false = always.")
            .define("thornsNeedsKey", true));
        thornsPrice = price(file, "thorns", 2.0,
            "Its price for one blow, in cursed energy.");
        thornsShare = file.track(builder
            .comment("The share of the stopped blow that goes back: 0.25 = a quarter.")
            .defineInRange("thornsShare", 0.25, 0.0, 10.0));
        thornsParryFactor = file.track(builder
            .comment("A parry gives back so many times as much as a plain block.")
            .defineInRange("thornsParryFactor", 2.5, 0.0, 10.0));
        thornsMost = file.track(builder
            .comment("The most one blow gives back, in points of health (2 = one heart).")
            .defineInRange("thornsMost", 6.0, 0.0, 1000.0));
        thornsParryKills = file.track(builder
            .comment("true = the thorns of a parry may take the last health of whoever struck. A plain block always leaves him half a heart.")
            .define("thornsParryKills", true));
        thornsFlinchSeconds = file.track(builder
            .comment("Seconds whoever struck flinches at the thorns. It breaks a series of his and is too short to be a free blow for the player. 0 = he does not.")
            .defineInRange("thornsFlinchSeconds", 0.15, 0.0, 10.0));
        builder.pop();

        builder.comment("Stored pulse, a variation of the Thorns: the guard hurts nobody while it stands and keeps a part of every blow it stops.",
            "As it comes down, all of it bursts out ahead at once. A stun in the guard loses it. With \"thornsNeedsKey\" and \"thornsParryFactor\" of the Thorns.").push("storedPulse");
        storedPulseOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("storedPulseOn", true));
        storedPulsePrice = price(file, "storedPulse", 5.0,
            "Its price for one blow it keeps, in cursed energy. The burst itself is free, and so is a blow once it holds the most.");
        storedPulseShare = file.track(builder
            .comment("The share of a stopped blow it keeps: 0.5 = half.")
            .defineInRange("storedPulseShare", 0.5, 0.0, 10.0));
        storedPulseMost = file.track(builder
            .comment("The most it holds, in points of health (2 = one heart). Everybody the burst meets takes all of it.")
            .defineInRange("storedPulseMost", 8.0, 0.0, 1000.0));
        storedPulseReach = file.track(builder
            .comment("Blocks the burst reaches ahead of him.")
            .defineInRange("storedPulseReach", 3.0, 0.0, 16.0));
        storedPulseDegrees = file.track(builder
            .comment("How wide the burst is, in degrees: 90 = a quarter of a circle, half of it on each side.")
            .defineInRange("storedPulseDegrees", 90.0, 0.0, 360.0));
        storedPulseStunSeconds = file.track(builder
            .comment("Seconds everybody it meets is bent over. 0 = they are not.")
            .defineInRange("storedPulseStunSeconds", 0.6, 0.0, 10.0));
        builder.pop();

        builder.comment("Shock slow, a variation of the Thorns: whoever strikes the guard takes no damage, but walks and strikes slower for a while.").push("shockSlow");
        shockSlowOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("shockSlowOn", true));
        shockSlowPrice = price(file, "shockSlow", 3.0,
            "Its price for one blow, in cursed energy.");
        shockSlowShare = file.track(builder
            .comment("How much slower he walks and strikes: 0.35 = a good third.")
            .defineInRange("shockSlowShare", 0.35, 0.0, 0.9));
        shockSlowSeconds = file.track(builder
            .comment("Seconds it lasts. Another blow at the guard begins them anew.")
            .defineInRange("shockSlowSeconds", 3.0, 0.0, 60.0));
        builder.pop();

        builder.comment("Breaking free: the dodge key in a stun or on the floor. Standing he dodges out of it, lying he jumps to his feet,",
            "in the air he catches himself. Then the skill rests.").push("breakFree");
        breakFreeOn = file.track(builder
            .comment("false = Sorcerers do not have this skill.")
            .define("breakFreeOn", true));
        breakFreePrice = price(file, "breakFree", 20.0, 0.1,
            "Its price in cursed energy, on top of a share of the full bar.");
        breakFreeRestSeconds = file.track(builder
            .comment("Seconds until he can break free again, so that it is no free card out of every situation. 0 = no rest.")
            .defineInRange("breakFreeRestSeconds", 30.0, 0.0, 3600.0));
        breakFreeMinStunSeconds = file.track(builder
            .comment("Seconds the stun must still last. Below it the key does nothing, so that a flinch does not eat so much of the bar.",
                "An ordinary blow of a mob stops a player for about 0.15 seconds, a heavy one for 0.75, a fall for 2.3.")
            .defineInRange("breakFreeMinStunSeconds", 0.4, 0.0, 10.0));
        breakFreeSteadySeconds = file.track(builder
            .comment("Seconds afterwards in which no blow stuns him again. The blows still hurt.")
            .defineInRange("breakFreeSteadySeconds", 1.0, 0.0, 10.0));
        breakFreeInTheAir = file.track(builder
            .comment("true = he can also break free while a blow has him in the air: his flight ends there and he comes down on his feet. false = only on the ground.")
            .define("breakFreeInTheAir", true));
        builder.pop();

        builder.comment("Cursed dash: with the skill key on, the dash of a bare-hand style goes farther and is over sooner.",
            "Its stamina and its rest are those of the plain dash. Its protection is over sooner too, because the whole dash is.").push("quickLegs");
        quickLegsOn = file.track(builder
            .comment("false = nobody has the cursed dash.")
            .define("quickLegsOn", true));
        quickLegsPrice = price(file, "quickLegs", 15.0,
            "The price of one cursed dash and of one cursed sprint, in cursed energy.");
        quickLegsBlocks = file.track(builder
            .comment("How many times as far as the style's plain dash it goes: 1.6 = a dash of 4 blocks becomes one of 6.4.")
            .defineInRange("quickLegsBlocks", 1.6, 1.0, 4.0));
        quickLegsSpeed = file.track(builder
            .comment("How many times as fast as the plain dash it plays: 1.4 = a dash of 0.4 seconds is over in under 0.3.")
            .defineInRange("quickLegsSpeed", 1.4, 1.0, 4.0));
        quickLegsDodges = file.track(builder
            .comment("false = nobody has the cursed dodges: the dodge to the left or right, straight or forward and aside, is quick. The same way, stamina, rest and protection as the plain dodge, only over sooner.",
                "The dodge back stays plain.")
            .define("quickLegsDodges", true));
        quickLegsDodgePrice = price(file, "quickLegsDodge", 10.0,
            "The price of one cursed dodge aside, in cursed energy.");
        quickLegsDodgeSpeed = file.track(builder
            .comment("How many times as fast as the plain dodge the quick one plays: 1.7 = he can strike back about 0.15 seconds sooner.")
            .defineInRange("quickLegsDodgeSpeed", 1.7, 1.0, 4.0));
        cursedRunOn = file.track(builder
            .comment("false = nobody has the cursed sprint: whoever runs and holds the skill key is faster for some blocks.",
                "It ends at a blow that hurts him, at whatever he does himself, when the key comes up or he stops. It does not come in the Zone after a Black Flash.")
            .define("cursedRunOn", true));
        cursedRunWaitSeconds = file.track(builder
            .comment("Seconds the skill key is held before the cursed sprint begins, so that the key and the dodge key right after it are a dash and nothing more. 0 = at once.")
            .defineInRange("cursedRunWaitSeconds", 0.25, 0.0, 5.0));
        cursedRunSpeed = file.track(builder
            .comment("The cursed sprint: how many times as fast as the plain run.")
            .defineInRange("cursedRunSpeed", 1.4, 1.0, 4.0));
        cursedRunSpeedBraced = file.track(builder
            .comment("The same for the style Powerhouse, which stays the slowest.")
            .defineInRange("cursedRunSpeedBraced", 1.25, 1.0, 4.0));
        cursedRunBlocks = file.track(builder
            .comment("Blocks one cursed sprint goes at most, over the floor. The way through the air counts too.")
            .defineInRange("cursedRunBlocks", 16.0, 1.0, 1000.0));
        cursedRunRestSeconds = file.track(builder
            .comment("Seconds from the end of one cursed sprint to the next.")
            .defineInRange("cursedRunRestSeconds", 8.0, 0.0, 600.0));
        cursedRunCalmSeconds = file.track(builder
            .comment("Seconds after a blow that hurt him in which no cursed sprint begins.")
            .defineInRange("cursedRunCalmSeconds", 1.0, 0.0, 60.0));
        builder.pop();

        builder.comment("Redirect: a parry with the skill key on leads the blow into the enemy beside the attacker. The two then fight each other for a while.",
            "Such a parry does not fill the Focus. With nobody beside the attacker it is the plain parry and nothing is paid.").push("redirect");
        redirectOn = file.track(builder
            .comment("false = nobody has this variation of the Ricochet.")
            .define("redirectOn", true));
        redirectPrice = price(file, "redirect", 25.0,
            "Its price in cursed energy.");
        redirectReach = file.track(builder
            .comment("Blocks between the attacker and the one beside him at most, body to body.")
            .defineInRange("redirectReach", 2.0, 0.0, 16.0));
        redirectSeconds = file.track(builder
            .comment("Seconds the two fight each other before they remember the player. 0 = the blow is led, and nothing more.")
            .defineInRange("redirectSeconds", 4.0, 0.0, 60.0));
        redirectStunSeconds = file.track(builder
            .comment("Seconds the one who took the blow staggers.")
            .defineInRange("redirectStunSeconds", 0.6, 0.0, 10.0));
        builder.pop();

        builder.comment("Ricochet: a parry of an arrow, of something thrown like a snowball, of a fireball or of a llama's spit with the skill key on sends it back to whoever shot it,",
            "or, when he cannot be seen, into the nearest enemy in front. It is as fast as it came. With nobody there the shot goes aside and nothing is paid.").push("ricochet");
        ricochetOn = file.track(builder
            .comment("false = Sorcerers do not have this skill.")
            .define("ricochetOn", true));
        ricochetPrice = price(file, "ricochet", 10.0,
            "Its price for one shot that flies back, in cursed energy.");
        ricochetReach = file.track(builder
            .comment("Blocks to the farthest enemy it is sent to when the shooter himself cannot be reached.")
            .defineInRange("ricochetReach", 16.0, 0.0, 64.0));
        ricochetShooterReach = file.track(builder
            .comment("Blocks to the farthest shooter it is sent back to. It is more than ricochetReach, because a ghast shoots from far away. 0 = always the nearest enemy.")
            .defineInRange("ricochetShooterReach", 48.0, 0.0, 128.0));
        builder.pop();

        builder.comment("The Arrow catch, a variation of Ricochet: a parried shot waits in an orb at his shoulder, and his next blow with the bare hand sends it off.",
            "No guard and no shield stops it. Price and reach are the values of Ricochet.").push("arrowCatch");
        arrowCatchOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("arrowCatchOn", true));
        arrowCatchSeconds = file.track(builder
            .comment("Seconds the shot waits before it falls apart.")
            .defineInRange("arrowCatchSeconds", 5.0, 0.5, 60.0));
        arrowCatchDamage = file.track(builder
            .comment("How many times its own damage the shot does.")
            .defineInRange("arrowCatchDamage", 2.5, 0.0, 20.0));
        arrowCatchStunSeconds = file.track(builder
            .comment("Seconds whoever it meets stands still. 0 = not at all.")
            .defineInRange("arrowCatchStunSeconds", 0.5, 0.0, 10.0));
        builder.pop();

        builder.comment("Scatter, a variation of Ricochet: the shot flies back as three needles side by side.", "Price and reach are the values of Ricochet.").push("scatter");
        scatterOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("scatterOn", true));
        scatterDegrees = file.track(builder
            .comment("Degrees between one needle and the next.")
            .defineInRange("scatterDegrees", 12.0, 0.0, 45.0));
        scatterDamage = file.track(builder
            .comment("How many times the damage of the shot each needle does. Close to him all three may meet the same enemy.")
            .defineInRange("scatterDamage", 0.5, 0.0, 10.0));
        builder.pop();

        builder.comment("Pierce: an ordinary attack with the skill key on goes through the enemy it hits, and the enemies beside him take a small share of it.",
            "They flinch and are not pushed, and it is no blow of the player: no Focus, no energy. With nobody beside him nothing is paid.").push("pierce");
        pierceOn = file.track(builder
            .comment("false = Sorcerers do not have this skill.")
            .define("pierceOn", true));
        piercePrice = price(file, "pierce", 1.0,
            "Its price for one point of damage the blow did, in cursed energy: with 1 a blow of 5 costs 5.");
        pierceShare = file.track(builder
            .comment("The share of the blow each of them takes: with 0.2 a blow of 10 gives each of them 2.")
            .defineInRange("pierceShare", 0.2, 0.0, 10.0));
        pierceMost = file.track(builder
            .comment("The most one of them takes from one blow, in points of health (2 = one heart).")
            .defineInRange("pierceMost", 4.0, 0.0, 1000.0));
        pierceReach = file.track(builder
            .comment("Blocks between the one he hit and an enemy beside him at most, body to body.")
            .defineInRange("pierceReach", 2.0, 0.0, 16.0));
        pierceTargets = file.track(builder
            .comment("How many of them one blow scratches at most, the nearest first.")
            .defineInRange("pierceTargets", 3, 1, 64));
        pierceFlinchSeconds = file.track(builder
            .comment("Seconds each of them flinches, so that nobody beside the target strikes him in the back of his blow. 0 = they do not.")
            .defineInRange("pierceFlinchSeconds", 0.25, 0.0, 10.0));
        builder.pop();

        builder.comment("Crushing touch, a variation of the Pierce: the blow stays with the one it hits, wears his guard down and goes past a part of his armor.").push("crushingTouch");
        crushingTouchOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("crushingTouchOn", true));
        crushingTouchPrice = price(file, "crushingTouch", 12.0,
            "Its price for one blow, in cursed energy.");
        crushingTouchGuardTimes = file.track(builder
            .comment("A guard loses so many times as much stamina to the blow, and a shield so many times as much durability.")
            .defineInRange("crushingTouchGuardTimes", 3.0, 1.0, 20.0));
        crushingTouchArmorIgnored = file.track(builder
            .comment("The share of the armor the blow goes past: 0.5 = half.")
            .defineInRange("crushingTouchArmorIgnored", 0.5, 0.0, 1.0));
        builder.pop();

        builder.comment("Phantom reach, a variation of the Pierce: a blow that would meet nobody grows a fist of energy and meets the enemy straight ahead.").push("phantomReach");
        phantomReachOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("phantomReachOn", true));
        phantomReachPrice = price(file, "phantomReach", 6.0,
            "Its price for one blow that meets somebody this way, in cursed energy.");
        phantomReachBlocks = file.track(builder
            .comment("Blocks it reaches past the fist.")
            .defineInRange("phantomReachBlocks", 2.5, 0.0, 16.0));
        builder.pop();

        builder.comment("Implosion, a variation of the Outburst: it pulls everybody it meets into one heap in front of the player and stuns them there. Nobody falls.",
            "Its reach and its rest are those of the Outburst.").push("implosion");
        implosionOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("implosionOn", true));
        implosionPrice = price(file, "implosion", 25.0, 0.2,
            "Its price in cursed energy, on top of a share of the full bar.");
        implosionHeapBlocks = file.track(builder
            .comment("Where the heap is: so many blocks ahead of the player.")
            .defineInRange("implosionHeapBlocks", 1.5, 0.5, 8.0));
        implosionStunSeconds = file.track(builder
            .comment("Seconds everybody in it is stunned.")
            .defineInRange("implosionStunSeconds", 1.2, 0.0, 10.0));
        builder.pop();

        builder.comment("Instant pulse, a variation of the Outburst: the special key in the raised guard gives it at any time, without a blow at the guard before.").push("instantPulse");
        instantPulseOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("instantPulseOn", true));
        instantPulsePrice = price(file, "instantPulse", 25.0, 0.2,
            "Its price in cursed energy, on top of a share of the full bar.");
        instantPulseReach = file.track(builder
            .comment("How far it reaches, in blocks from him to the edge of an enemy.")
            .defineInRange("instantPulseReach", 3.0, 0.5, 16.0));
        instantPulseRestSeconds = file.track(builder
            .comment("Seconds from one to the next Zone, with energy or without.")
            .defineInRange("instantPulseRestSeconds", 14.0, 0.0, 600.0));
        builder.pop();

        builder.comment("Blast escape, a variation of breaking free: a wave throws the enemies round him back. It hurts nobody.").push("blastEscape");
        blastEscapeOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("blastEscapeOn", true));
        blastEscapePrice = price(file, "blastEscape", 20.0, 0.1,
            "Its price in cursed energy, on top of a share of the full bar.");
        blastEscapeReach = file.track(builder
            .comment("How far the wave reaches, in blocks.")
            .defineInRange("blastEscapeReach", 2.5, 0.5, 16.0));
        blastEscapePushBlocks = file.track(builder
            .comment("How far it throws them, in blocks.")
            .defineInRange("blastEscapePushBlocks", 2.5, 0.0, 16.0));
        blastEscapeRestSeconds = file.track(builder
            .comment("Seconds until he can break free again. It is longer than without the wave.")
            .defineInRange("blastEscapeRestSeconds", 40.0, 0.0, 3600.0));
        builder.pop();

        builder.comment("Phantom slip, a variation of breaking free: for a moment he goes through the bodies round him, and they through him. Blows still meet him.",
            "Its rest is that of breaking free.").push("phantomSlip");
        phantomSlipOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("phantomSlipOn", true));
        phantomSlipPrice = price(file, "phantomSlip", 20.0, 0.1,
            "Its price in cursed energy, on top of a share of the full bar.");
        phantomSlipSeconds = file.track(builder
            .comment("Seconds in which nobody is in his way.")
            .defineInRange("phantomSlipSeconds", 0.8, 0.0, 10.0));
        builder.pop();

        builder.comment("Rubble: from standing, the special key with the skill key on tears a stone out of the ground. He heaves it over his head, charges it and throws it:",
            "about four seconds, and any blow that hurts him breaks it off. It hits hard and goes through a raised guard. The Trickster does not have it.",
            "The ground keeps its blocks. Its damage is in the balance profile: rubbleBlock and rubbleChunk.").push("rubble");
        rubbleOn = file.track(builder
            .comment("false = Sorcerers do not have this skill.")
            .define("rubbleOn", true));
        rubblePrice = price(file, "rubble", 30.0,
            "Its price with one block, in cursed energy. It goes when the charge begins.");
        rubbleChunkPrice = price(file, "rubbleChunk", 30.0, 0.15,
            "The price of the big chunk in cursed energy, on top of a share of the full bar.");
        rubbleChunkArmorSeconds = file.track(builder
            .comment("The last seconds before the throw in which a blow does not stop the big chunk any more, nor stagger or push him. 1.4 = since the energy goes into the stone.")
            .defineInRange("rubbleChunkArmorSeconds", 1.4, 0.0, 4.0));
        rubbleSpeed = file.track(builder
            .comment("How fast the stone flies, in blocks a second. With 16 it comes about 15 blocks far on level ground.")
            .defineInRange("rubbleSpeed", 16.0, 1.0, 60.0));
        rubbleWiderAtHand = file.track(builder
            .comment("How much wider than the stone it hits an enemy right before the thrower, in blocks on each side.")
            .defineInRange("rubbleWiderAtHand", 0.25, 0.0, 4.0));
        rubbleWiderFar = file.track(builder
            .comment("The same from far away. Between the two it grows evenly.")
            .defineInRange("rubbleWiderFar", 0.5, 0.0, 4.0));
        rubbleWidestFrom = file.track(builder
            .comment("Blocks of flight after which it is as wide as from far away.")
            .defineInRange("rubbleWidestFrom", 8.0, 0.0, 64.0));
        rubbleStunSeconds = file.track(builder
            .comment("Seconds whoever it meets is bent over, on his feet.")
            .defineInRange("rubbleStunSeconds", 2.0, 0.0, 10.0));
        rubblePushBlocks = file.track(builder
            .comment("How far it pushes him, in blocks, for an enemy of a zombie's weight.")
            .defineInRange("rubblePushBlocks", 1.2, 0.0, 16.0));
        rubbleDropReach = file.track(builder
            .comment("Broken off by a blow, the stone in his hands falls on whoever struck him, if he stands so near, in blocks. It does no damage. 0 = it only falls to pieces.")
            .defineInRange("rubbleDropReach", 4.0, 0.0, 16.0));
        rubbleDropStunSeconds = file.track(builder
            .comment("Seconds whoever it falls on is bent over.")
            .defineInRange("rubbleDropStunSeconds", 1.0, 0.0, 10.0));
        builder.pop();

        builder.comment("Rebound: an enemy whom a blow sent flying and whom a wall stops comes back from the wall, bent over, in front of the fists.",
            "It comes only if the skill key was on in the blow or is on at the wall. One series gives one bounce. In the open nothing happens and nothing is paid.").push("rebound");
        reboundOn = file.track(builder
            .comment("false = nobody has this skill.")
            .define("reboundOn", true));
        reboundNeedsKey = file.track(builder
            .comment("true = it asks for the skill key, so that no wall eats the bar unasked. false = it works by itself.")
            .define("reboundNeedsKey", true));
        reboundPrice = price(file, "rebound", 20.0,
            "Its price for one bounce, in cursed energy.");
        reboundBlocks = file.track(builder
            .comment("How far he comes back from the wall, in blocks, for an enemy of a zombie's weight.")
            .defineInRange("reboundBlocks", 2.5, 0.0, 16.0));
        reboundSpeed = file.track(builder
            .comment("How fast he must fly when the wall stops him, in blocks a second. A zombie walks at about 2, a thrown one flies at 8 and more.")
            .defineInRange("reboundSpeed", 5.0, 0.0, 100.0));
        reboundWithinSeconds = file.track(builder
            .comment("Seconds after the blow in which a wall still sends him back.")
            .defineInRange("reboundWithinSeconds", 1.5, 0.0, 10.0));
        reboundStunSeconds = file.track(builder
            .comment("Seconds he is bent over after the bounce, open to the next blow.")
            .defineInRange("reboundStunSeconds", 0.8, 0.0, 10.0));
        reboundOffTheWall = file.track(builder
            .comment("true = the wall holds him for a moment, as a blow does, and then he flies straight away from it; no wall sends him back again before he has stood for a while.",
                "false = he comes back the way he came, at once, and again after the next blow.")
            .define("reboundOffTheWall", true));
        reboundHangSeconds = file.track(builder
            .comment("Seconds his picture is held at the wall, times the strength of the hit-stop. The player is not held. 0 = he flies off at once.")
            .defineInRange("reboundHangSeconds", 0.15, 0.0, 2.0));
        reboundAgainSeconds = file.track(builder
            .comment("So many seconds he has to stand on his feet, free of any stun, before a wall may send him back again.")
            .defineInRange("reboundAgainSeconds", 1.0, 0.0, 60.0));
        builder.pop();

        builder.comment("The Phantom wall, a variation of Rebound: when no wall stops an enemy the player has thrown, a seal in the air sends him back.",
            "How far he comes back, how long he is bent over and how fast he must fly are the values of Rebound.").push("phantomWall");
        phantomWallOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("phantomWallOn", true));
        phantomWallPrice = price(file, "phantomWall", 25.0,
            "Its price for one bounce in the open, in cursed energy. At a real wall the price is that of Rebound.");
        phantomWallAfterSeconds = file.track(builder
            .comment("Seconds he flies before the seal stands in his way. A real wall that near comes first.")
            .defineInRange("phantomWallAfterSeconds", 0.15, 0.05, 2.0));
        builder.pop();

        builder.comment("The Wall crush, a variation of Rebound: a wall does not send the thrown enemy back but holds him, and hurts him once more.").push("wallCrush");
        wallCrushOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("wallCrushOn", true));
        wallCrushPrice = price(file, "wallCrush", 30.0,
            "Its price in cursed energy.");
        wallCrushStunSeconds = file.track(builder
            .comment("Seconds he is pressed to the wall, bent over and open to blows.")
            .defineInRange("wallCrushStunSeconds", 2.0, 0.0, 10.0));
        wallCrushDamageShare = file.track(builder
            .comment("What the wall does to him, as a share of what the hardest blow of the throw did: 1.0 = as much again, twice as much in all. Armor does not help.")
            .defineInRange("wallCrushDamageShare", 1.0, 0.0, 10.0));
        builder.pop();

        builder.comment("Borrowed time: a blow that would kill a Sorcerer leaves him standing, and his bar of cursed energy becomes a clock that runs down.",
            "If he lands his blows on the one who struck him, or kills him, before the bar is empty, he lives. If not, he dies of that blow after all.",
            "No blow kills him meanwhile, but every blow of an enemy adds one to the blows he owes.").push("borrowedTime");
        borrowedTimeOn = file.track(builder
            .comment("false = nobody has this skill. It pays by itself: nobody presses a key in time for the blow that kills him.")
            .define("borrowedTimeOn", true));
        borrowedTimePrice = price(file, "borrowedTime", 10.0,
            "The cursed energy the debt takes each second, the same for everybody: with 10 a bar of 100 is ten seconds, a bar of 50 five.",
            "A full bar is the longest a debt can hang, and nothing fills the bar meanwhile. The bar must hold one second of it, or the blow kills as ever.");
        borrowedTimeShots = file.track(builder
            .comment("true = the arrow or the trident of a living enemy gives him time too, to run to the shooter. false = only a blow of his own hand.")
            .define("borrowedTimeShots", true));
        borrowedTimeHits = file.track(builder
            .comment("Blows of his own hand on the one who struck him that pay the debt. Every blow he takes meanwhile adds one.")
            .defineInRange("borrowedTimeHits", 3, 1, 20));
        borrowedTimeSameEnemySeconds = file.track(builder
            .comment("Seconds in which one enemy adds one blow to the debt and not more. A slime hurts by its touch, in every tick. 0 = every blow counts.")
            .defineInRange("borrowedTimeSameEnemySeconds", 1.0, 0.0, 10.0));
        borrowedTimeHealth = file.track(builder
            .comment("The health he keeps when the debt is paid, in points: 4 = two hearts.")
            .defineInRange("borrowedTimeHealth", 4.0, 1.0, 1000.0));
        borrowedTimeRestSeconds = file.track(builder
            .comment("Seconds until it can save him again.")
            .defineInRange("borrowedTimeRestSeconds", 120.0, 0.0, 36000.0));
        builder.pop();

        builder.comment("Any blood pays, a variation of Borrowed time: explosions, magic and every shot give him time too, and blows on any enemy pay the debt.",
            "Nobody's death pays it at once. Clock, health and rest are the values of Borrowed time.").push("anyBloodPays");
        anyBloodPaysOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("anyBloodPaysOn", true));
        anyBloodHits = file.track(builder
            .comment("Blows of his own hand on enemies that pay the debt, whoever they are. Every blow he takes meanwhile adds one.")
            .defineInRange("anyBloodHits", 5, 1, 20));
        builder.pop();

        builder.comment("Debtor's fury, a variation of Borrowed time: the clock runs faster, and while it runs his blows are harder and cost no stamina.").push("debtorsFury");
        debtorsFuryOn = file.track(builder
            .comment("false = Sorcerers do not have this variation.")
            .define("debtorsFuryOn", true));
        debtorsFuryPrice = price(file, "debtorsFury", 20.0,
            "The cursed energy the debt takes each second, in place of that of Borrowed time.");
        debtorsFuryDamage = file.track(builder
            .comment("How many times the damage his own blows do while he owes.")
            .defineInRange("debtorsFuryDamage", 1.4, 1.0, 10.0));
        builder.pop();

        builder.comment("The Warding ring: with the skill key and the sneak key the special key draws a ring on the ground round him, in place of the stance of his style.",
            "The first blow or shot that would hit him in it is parried by itself, from every side, and no harmful effect stays on him there.").push("wardingRing");
        wardingRingOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("wardingRingOn", true));
        wardingRingPrice = price(file, "wardingRing", 30.0,
            "Its price in cursed energy.");
        wardingRingSeconds = file.track(builder
            .comment("Seconds the ring lies on the ground, also after it has parried.")
            .defineInRange("wardingRingSeconds", 6.0, 0.5, 60.0));
        wardingRingReach = file.track(builder
            .comment("From its middle to its edge, in blocks. He has to stand inside.")
            .defineInRange("wardingRingReach", 3.0, 1.0, 8.0));
        wardingRingRestSeconds = file.track(builder
            .comment("Seconds until he can draw the next one, from the moment this one is drawn.")
            .defineInRange("wardingRingRestSeconds", 14.0, 0.0, 600.0));
        builder.pop();

        builder.comment("The Energy surge: with the skill key a quick tap of the energy key turns cursed energy into Focus.").push("energySurge");
        energySurgeOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("energySurgeOn", true));
        energySurgePrice = price(file, "energySurge", 25.0,
            "Its price in cursed energy.");
        energySurgeCells = file.track(builder
            .comment("Cells of Focus it gives.")
            .defineInRange("energySurgeCells", 1.0, 0.0, 10.0));
        energySurgeRestSeconds = file.track(builder
            .comment("Seconds until the next one, in both directions.")
            .defineInRange("energySurgeRestSeconds", 4.0, 0.0, 600.0));
        surgeBackOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this variation.")
            .define("surgeBackOn", true));
        surgeBackPrice = price(file, "surgeBack", 0.0,
            "Its price in cursed energy.");
        surgeBackPoints = file.track(builder
            .comment("Its variation Surge back: cursed energy for each cell of Focus it burns. It burns the whole Focus.")
            .defineInRange("surgeBackPoints", 20.0, 0.0, 1000.0));
        builder.pop();

        builder.comment("The Cursed presence: he stands still with the skill key on and holds the energy key. Creepers near him lose their fuse, weak mobs stumble back. No damage.").push("cursedPresence");
        cursedPresenceOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("cursedPresenceOn", true));
        cursedPresencePrice = price(file, "cursedPresence", 20.0,
            "Its price in cursed energy.");
        cursedPresenceHoldSeconds = file.track(builder
            .comment("Seconds he has to hold the energy key.")
            .defineInRange("cursedPresenceHoldSeconds", 0.5, 0.0, 5.0));
        cursedPresenceReach = file.track(builder
            .comment("How far it reaches, in blocks.")
            .defineInRange("cursedPresenceReach", 5.0, 1.0, 16.0));
        cursedPresenceSeconds = file.track(builder
            .comment("Seconds in which they stumble and a creeper cannot swell.")
            .defineInRange("cursedPresenceSeconds", 1.5, 0.1, 10.0));
        cursedPresenceBlocks = file.track(builder
            .comment("How far a weak mob is pushed back, in blocks.")
            .defineInRange("cursedPresenceBlocks", 2.0, 0.0, 8.0));
        cursedPresenceMostHealth = file.track(builder
            .comment("Only a mob with no more health than this when it is unhurt stumbles.")
            .defineInRange("cursedPresenceMostHealth", 20.0, 1.0, 1000.0));
        cursedPresenceRestSeconds = file.track(builder
            .comment("Seconds until the next one.")
            .defineInRange("cursedPresenceRestSeconds", 20.0, 0.0, 600.0));
        builder.pop();

        builder.comment("The Cursed shroud: he sneaks with the skill key on. For a moment blasts and magic do little to him and nothing moves him.").push("cursedShroud");
        cursedShroudOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("cursedShroudOn", true));
        cursedShroudPrice = price(file, "cursedShroud", 25.0,
            "Its price in cursed energy.");
        cursedShroudSeconds = file.track(builder
            .comment("Seconds it lasts.")
            .defineInRange("cursedShroudSeconds", 0.8, 0.1, 10.0));
        cursedShroudDamage = file.track(builder
            .comment("The share of the damage of a blast or of magic that still reaches him: 0.25 = a quarter.")
            .defineInRange("cursedShroudDamage", 0.25, 0.0, 1.0));
        cursedShroudDamagePerCell = file.track(builder
            .comment("So much damage kept off gives one cell of Focus. 0 = none.")
            .defineInRange("cursedShroudDamagePerCell", 8.0, 0.0, 1000.0));
        cursedShroudRestSeconds = file.track(builder
            .comment("Seconds until the next one.")
            .defineInRange("cursedShroudRestSeconds", 15.0, 0.0, 600.0));
        builder.pop();

        builder.comment("The Cursed sense: two quick taps of the skill key show him who is near through walls, and the way to the nearest Cursed mob.").push("cursedSense");
        cursedSenseOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("cursedSenseOn", true));
        cursedSensePrice = price(file, "cursedSense", 10.0,
            "Its price in cursed energy.");
        cursedSenseSeconds = file.track(builder
            .comment("Seconds he sees them.")
            .defineInRange("cursedSenseSeconds", 3.0, 0.5, 60.0));
        cursedSenseReach = file.track(builder
            .comment("How far he sees through walls, in blocks. The sixteen nearest are shown.")
            .defineInRange("cursedSenseReach", 24.0, 1.0, 64.0));
        cursedSenseTraceReach = file.track(builder
            .comment("How far away the nearest Cursed mob may be to show him the way, in blocks.")
            .defineInRange("cursedSenseTraceReach", 64.0, 0.0, 128.0));
        builder.pop();

        builder.comment("The Surface stride: whoever sprints with the skill key on runs over water and fights on it. Lava holds him for a moment.").push("surfaceStride");
        surfaceStrideOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("surfaceStrideOn", true));
        surfaceStridePrice = price(file, "surfaceStride", 2.5,
            "Its price in cursed energy for each second he stands or runs on a fluid.");
        surfaceStrideLavaSeconds = file.track(builder
            .comment("Seconds lava holds him, enough for one hop. Then it lets him in until he has stood on ground or water again.")
            .defineInRange("surfaceStrideLavaSeconds", 0.5, 0.0, 10.0));
        builder.pop();

        builder.comment("The Wall vault: in the air beside a wall the jump key with the skill key on is a kick off it. The first blow out of it throws an enemy down.").push("wallVault");
        wallVaultOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("wallVaultOn", true));
        wallVaultPrice = price(file, "wallVault", 10.0,
            "Its price in cursed energy.");
        wallVaultBlocks = file.track(builder
            .comment("How much higher the kick carries him, in blocks.")
            .defineInRange("wallVaultBlocks", 1.6, 0.2, 8.0));
        wallVaultAhead = file.track(builder
            .comment("His speed away from the wall, in blocks a tick.")
            .defineInRange("wallVaultAhead", 0.35, 0.0, 2.0));
        wallVaultReach = file.track(builder
            .comment("An enemy so near where the wall throws him: he flies over him and comes down behind his back. 0 = never.")
            .defineInRange("wallVaultReach", 5.0, 0.0, 16.0));
        builder.pop();

        builder.comment("The Sky hang: a blow in the air with the skill key on holds him and the enemy he has thrown up in the air for a moment.").push("skyHang");
        skyHangOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("skyHangOn", true));
        skyHangPrice = price(file, "skyHang", 8.0,
            "Its price in cursed energy for each blow.");
        skyHangSeconds = file.track(builder
            .comment("Seconds in which both of them do not fall.")
            .defineInRange("skyHangSeconds", 0.5, 0.05, 5.0));
        skyHangMost = file.track(builder
            .comment("How many blows hold him up before he has to touch the ground.")
            .defineInRange("skyHangMost", 3.0, 0.0, 20.0));
        builder.pop();

        builder.comment("The Heavy ground: he lands from a height with the skill key on, and the ground round him slows enemies and keeps them from jumping.").push("heavyGround");
        heavyGroundOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("heavyGroundOn", true));
        heavyGroundPrice = price(file, "heavyGround", 20.0,
            "Its price in cursed energy.");
        heavyGroundFall = file.track(builder
            .comment("He has to come down from so high at least, in blocks: an ordinary jump on the spot is lower.")
            .defineInRange("heavyGroundFall", 1.5, 0.0, 64.0));
        heavyGroundReach = file.track(builder
            .comment("How far it reaches, in blocks.")
            .defineInRange("heavyGroundReach", 3.5, 1.0, 16.0));
        heavyGroundSeconds = file.track(builder
            .comment("Seconds it lies there.")
            .defineInRange("heavyGroundSeconds", 4.0, 0.5, 60.0));
        heavyGroundSlower = file.track(builder
            .comment("How much slower enemies walk in it: 0.5 = half as fast.")
            .defineInRange("heavyGroundSlower", 0.5, 0.0, 0.95));
        builder.pop();

        builder.comment("The Living bomb: with the skill key on the second impact in an enemy who is thrown through the air makes everybody round him stagger. No damage.").push("livingBomb");
        livingBombOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("livingBombOn", true));
        livingBombPrice = price(file, "livingBomb", 15.0,
            "Its price in cursed energy. Nothing is paid when nobody stands there.");
        livingBombSpeed = file.track(builder
            .comment("He counts as thrown from this speed, in blocks a second, or when he is over the ground.")
            .defineInRange("livingBombSpeed", 3.0, 0.0, 40.0));
        livingBombReach = file.track(builder
            .comment("How far round him it reaches, in blocks.")
            .defineInRange("livingBombReach", 3.0, 0.5, 16.0));
        livingBombSeconds = file.track(builder
            .comment("Seconds they stagger.")
            .defineInRange("livingBombSeconds", 0.6, 0.1, 5.0));
        builder.pop();

        builder.comment("The Afterimage feint: the dodge back with the skill key on leaves an image of him, and the mobs that were after him go for it. No damage.").push("afterimageFeint");
        afterimageFeintOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("afterimageFeintOn", true));
        afterimageFeintPrice = price(file, "afterimageFeint", 20.0,
            "Its price in cursed energy.");
        afterimageFeintSeconds = file.track(builder
            .comment("Seconds the image stands when nobody strikes it.")
            .defineInRange("afterimageFeintSeconds", 2.0, 0.1, 30.0));
        afterimageFeintRestSeconds = file.track(builder
            .comment("Seconds until it can come again.")
            .defineInRange("afterimageFeintRestSeconds", 12.0, 0.0, 600.0));
        afterimageFeintLures = file.track(builder
            .comment("Mobs that are after him go for the image from up to so many blocks away.")
            .defineInRange("afterimageFeintLures", 16.0, 0.0, 64.0));
        afterimageFeintReach = file.track(builder
            .comment("How far round the image its burst reaches when somebody strikes it, in blocks.")
            .defineInRange("afterimageFeintReach", 2.5, 0.5, 16.0));
        afterimageFeintStagger = file.track(builder
            .comment("Seconds those in the burst stagger.")
            .defineInRange("afterimageFeintStagger", 0.6, 0.1, 5.0));
        builder.pop();

        builder.comment("The Risk vow: always on for whoever has chosen it. Close to death his skills are cheaper and his bare hands faster.",
            "Its variation, the No-guard vow, comes in place of that: he cannot block any more, and his blows and dodges give more.").push("riskVow");
        riskVowOn = file.track(builder
            .comment("true = every Sorcerer who has chosen it in the skill tree has this skill.")
            .define("riskVowOn", true));
        riskVowHealth = file.track(builder
            .comment("He is close to death below this share of his health.")
            .defineInRange("riskVowHealth", 0.35, 0.0, 1.0));
        riskVowPrice = file.track(builder
            .comment("What the skills that come with the skill key cost him then, as a share of their price.")
            .defineInRange("riskVowPrice", 0.5, 0.0, 1.0));
        riskVowAttackSpeed = file.track(builder
            .comment("How many times as fast his bare hands strike then.")
            .defineInRange("riskVowAttackSpeed", 1.15, 1.0, 3.0));
        noGuardVowOn = file.track(builder
            .comment("true = whoever has the Risk vow can choose the No-guard vow in place of it.")
            .define("noGuardVowOn", true));
        noGuardVowGain = file.track(builder
            .comment("How many times as much a blow or a dodge gives him without a guard: gauge of Black Flash, Focus and cursed energy.")
            .defineInRange("noGuardVowGain", 1.35, 1.0, 5.0));
        builder.pop();

        builder.comment("The cursed jump: with the skill key the jump key is held, and the jump comes when it is let go. The longer it is held,",
            "the higher the jump and the more it costs. A tap is the plain jump. It protects from nothing; the ground breaks only in the picture.").push("cursedJump");
        cursedJumpOn = file.track(builder
            .comment("true = every Sorcerer has this skill.")
            .define("cursedJumpOn", true));
        cursedJumpPrice = price(file, "cursedJump", 25.0,
            "Its price for a full charge, in cursed energy.");
        cursedJumpLeastPrice = file.track(builder
            .comment("What the shortest charge costs, as a share of that price. Between the two the price grows with the charge.")
            .defineInRange("cursedJumpLeastPrice", 0.4, 0.0, 1.0));
        cursedJumpFullSeconds = file.track(builder
            .comment("Seconds from the beginning of the charge until it is full. The key has been down for half a second by then: a fifth, so that a tap stays",
                "a plain jump, and the time he takes to go down into the crouch.")
            .defineInRange("cursedJumpFullSeconds", 0.8, 0.05, 4.0));
        cursedJumpLowestBlocks = file.track(builder
            .comment("How high he comes when he lets go at once, in blocks. A plain jump is 1.25.")
            .defineInRange("cursedJumpLowestBlocks", 3.0, 0.5, 40.0));
        cursedJumpHighestBlocks = file.track(builder
            .comment("How high a full charge takes him, in blocks.")
            .defineInRange("cursedJumpHighestBlocks", 6.0, 0.5, 40.0));
        cursedJumpAhead = file.track(builder
            .comment("His speed ahead as he leaves the ground, in blocks a tick. What the movement keys add in the air comes on top.")
            .defineInRange("cursedJumpAhead", 0.15, 0.0, 2.0));
        cursedJumpSoftLanding = file.track(builder
            .comment("true = the height this jump gave him does not hurt as he comes down. Of a fall to a lower place only the blocks below the place he jumped from count.",
                "false = it hurts as any fall.")
            .define("cursedJumpSoftLanding", true));
        airPushesOn = file.track(builder
            .comment("true = in the air, after a jump of his own, the jump key with the skill key is a push off the air; after a cursed jump the jump key alone. A blow that hurts him takes those he has left, the ground gives them back.")
            .define("airPushesOn", true));
        airPushesMost = file.track(builder
            .comment("How many pushes one jump gives. Rounded to a whole number.")
            .defineInRange("airPushesMost", 2.0, 0.0, 20.0));
        airPushPrice = price(file, "airPush", 10.0,
            "The price of one push, in cursed energy.");
        airPushBlocks = file.track(builder
            .comment("How much higher one push takes him, in blocks. A plain jump is 1.25.")
            .defineInRange("airPushBlocks", 1.2, 0.0, 20.0));
        airPushAhead = file.track(builder
            .comment("What a push adds to his speed in the way his movement keys point, in blocks a tick. Nobody gets faster than a sprinting jump by it.")
            .defineInRange("airPushAhead", 0.1, 0.0, 1.0));
        airPushStopsFall = file.track(builder
            .comment("true = a push takes away the fall before it, so a fall from any height is harmless with one push near the floor.",
                "false = the blocks below the place he jumped from still count.")
            .define("airPushStopsFall", false));
        airMasterOn = file.track(builder
            .comment("true = every Sorcerer who has chosen the Air master in the skill tree has it: more pushes in one jump, and farther ones.")
            .define("airMasterOn", true));
        airMasterMore = file.track(builder
            .comment("How many pushes an Air master has more. Rounded to a whole number together with those of everybody.")
            .defineInRange("airMasterMore", 1.0, 0.0, 20.0));
        airMasterFarther = file.track(builder
            .comment("How many times as much one of his pushes adds to his speed ahead, and how many times a sprinting jump is the fastest they make him.")
            .defineInRange("airMasterFarther", 1.5, 1.0, 5.0));
        jumpAtEnemyOn = file.track(builder
            .comment("true = with an enemy who stands higher at the crosshair the cursed jump takes him there, and he strikes once. The blow is one plain punch, and a guard stops it.")
            .define("jumpAtEnemyOn", true));
        jumpAtEnemyBlocks = file.track(builder
            .comment("How far away such an enemy may stand, level, in blocks.")
            .defineInRange("jumpAtEnemyBlocks", 6.0, 0.0, 16.0));
        jumpAtEnemyHigherBy = file.track(builder
            .comment("How much higher his feet have to stand at least, in blocks. At most as high as the charge goes.")
            .defineInRange("jumpAtEnemyHigherBy", 1.0, 0.0, 16.0));
        jumpAtEnemyDegrees = file.track(builder
            .comment("How far from the middle of the crosshair he may be, in degrees.")
            .defineInRange("jumpAtEnemyDegrees", 12.0, 0.0, 90.0));
        jumpAtEnemyPunches = file.track(builder
            .comment("The damage of the blow, in plain punches of the player's fighting style.")
            .defineInRange("jumpAtEnemyPunches", 1.0, 0.0, 10.0));
        jumpAtEnemyStunSeconds = file.track(builder
            .comment("How long the enemy stumbles, in seconds. The stagger is never shorter than its drawing, 0.8.")
            .defineInRange("jumpAtEnemyStunSeconds", 0.8, 0.0, 10.0));
        jumpAtEnemyPushBlocks = file.track(builder
            .comment("How far the enemy steps back, in blocks.")
            .defineInRange("jumpAtEnemyPushBlocks", 1.0, 0.0, 10.0));
        builder.pop();
        builder.pop();
    }

    /** {@link #refillPauseSeconds} in game ticks. Like {@link SorceryConfig#ceTuning()}, call it only while a world is running. */
    public int refillPauseTicks() {
        return (int) Math.round(refillPauseSeconds.get() * CeTuning.TICKS_PER_SECOND);
    }

    /** The price of a skill that costs points alone. */
    private static EnergyPrice price(ConfigFile file, String skill, double points, String... comment) {
        return new EnergyPrice(points(file, skill, points, comment), null);
    }

    /** The price of a skill that costs points and a share of the full bar. */
    private static EnergyPrice price(ConfigFile file, String skill, double points, double share, String... comment) {
        return new EnergyPrice(points(file, skill, points, comment), file.track(file.builder()
            .comment("The share of the full bar it costs on top: 0.1 = a tenth.")
            .defineInRange(skill + "PriceShare", share, 0.0, 1.0)));
    }

    /** The balance profile multiplies the whole price ({@link ProfileNumber#SKILL_PRICE_FACTOR}). */
    private static ModConfigSpec.DoubleValue points(ConfigFile file, String skill, double points, String... comment) {
        return file.track(file.builder().comment(comment).defineInRange(skill + "PricePoints", points, 0.0, 1000.0));
    }
}
