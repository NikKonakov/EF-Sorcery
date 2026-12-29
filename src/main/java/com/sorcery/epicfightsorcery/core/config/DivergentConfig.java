package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Divergent Fist, the steps of the style ladder, and how long an enemy is held while the answer to him runs. Sections
 * {@code divergent}, {@code steps} and {@code hold}.
 * Read a value as {@code SorceryConfig.DIVERGENT.name.get()}, only while a world is running.
 */
public final class DivergentConfig {
    // ---- hold: an enemy is stunned while the answer to him runs (combat/rules/HoldStun) ----
    public final ModConfigSpec.DoubleValue holdAfterBlockSeconds;
    public final ModConfigSpec.DoubleValue holdAfterHitSeconds;
    public final ModConfigSpec.DoubleValue holdLongestAttackSeconds;
    public final ModConfigSpec.DoubleValue holdMostInARowSeconds;
    public final ModConfigSpec.DoubleValue holdTurnSeconds;
    public final ModConfigSpec.DoubleValue holdReachBlocks;

    // ---- divergent fist ----
    public final ModConfigSpec.DoubleValue delaySeconds;
    // The damage of an impact is in the profiles (energyDamage per step). The price of a punch is 1 divided by steps.impacts<Step>,
    // and the least Focus for it is steps.lagMinFocus.
    public final ModConfigSpec.DoubleValue stunSeconds;

    // ---- the style ladder: Lag, Echo, Rhythm, Mastery (build plan block 2; not in the design doc) ----
    public final ModConfigSpec.DoubleValue lagMinFocus;
    public final ModConfigSpec.IntValue impactsLag;
    public final ModConfigSpec.IntValue impactsEcho;
    public final ModConfigSpec.IntValue impactsRhythm;
    public final ModConfigSpec.IntValue impactsMastery;
    public final ModConfigSpec.IntValue echoKills;
    public final ModConfigSpec.IntValue rhythmKillsPerSpecial;
    public final ModConfigSpec.DoubleValue rhythmKillSeconds;
    public final ModConfigSpec.IntValue masteryCleanKills;
    public final ModConfigSpec.IntValue combatMinutes;

    DivergentConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Divergent Fist, the bare-hand style of a Sorcerer: a second impact of cursed energy a moment after the fist lands.").push("divergent");
        delaySeconds = file.track(builder
            .comment("Divergent Fist: seconds between the fist landing and the second impact. 1.0 s is 20 game ticks.",
                "The author's word of Dec 21: 'a second or some short time after the hit'. The design doc's 0.3 s fell",
                "together with the punch in play, because a punch stuns for about that long by itself.",
                "The key was delaySeconds until then; the new name makes an old config file take the new default.")
            .defineInRange("impactDelaySeconds", 1.0, 0.05, 10.0));
        stunSeconds = file.track(builder
            .comment("Seconds the second impact stuns its target (an Epic Fight short stun). 0 = no stun.",
                "The stun is what the second impact is for (the author, Dec 21). 0.8 s is about as long as Epic Fight's own",
                "long stun, so it can be told from a punch's flinch. Not in the design doc. Playtest value: second guess.",
                "The key was stunSeconds (0.6) until Dec 21; the new name makes an old config file take the new default.")
            .defineInRange("impactStunSeconds", 0.8, 0.0, 5.0));
        builder.pop();

        builder.comment("The style ladder: how well a Sorcerer knows the bare-hand style. The steps Lag, Echo, Rhythm and Mastery; Black Flash after them holds as many as Mastery.",
            "Every Sorcerer starts at Lag and every move works from Lag. A higher step splits one full Focus into more",
            "second impacts, and the energy of the whole Focus grows with the step (profile.<name>.energy<Step>).",
            "The price of one punch is 1 divided by the impacts of the step. With less in the Focus, the punch takes nothing.",
            "A punch sends its energy only with the energy key (section energyKey); without it the punch is plain.",
            "The progress is one for all fighting styles, and only a real fight counts (section combat).",
            "All of these are first guesses of the plan of 2026-12-21; nobody has measured them in game.").push("steps");
        lagMinFocus = file.track(builder
            .comment("Lag: how full the Focus must be for a punch to carry energy (1.0 = completely full). The punch then takes",
                "all that is there. 0.9 leaves a few seconds of the Focus's leak once its hold (focus.holdSeconds) is over.",
                "It only matters while Lag holds one impact per Focus. This was divergent.sparkMinFocus until 2026-12-22.")
            .defineInRange("lagMinFocus", 0.9, 0.01, 1.0));
        impactsLag = file.track(builder
            .comment("Lag: second impacts one full Focus holds. 1 = a punch takes the whole Focus.")
            .defineInRange("impactsLag", 1, 1, 10));
        impactsEcho = file.track(builder
            .comment("Echo: second impacts one full Focus holds. 2 = a punch takes half of it, and two stuns can overlap.")
            .defineInRange("impactsEcho", 2, 1, 10));
        impactsRhythm = file.track(builder
            .comment("Rhythm: second impacts one full Focus holds.")
            .defineInRange("impactsRhythm", 3, 1, 10));
        impactsMastery = file.track(builder
            .comment("Mastery: second impacts one full Focus holds.")
            .defineInRange("impactsMastery", 4, 1, 10));
        echoKills = file.track(builder
            .comment("Echo opens after this many kills by the second impact, counted at Lag.")
            .defineInRange("echoKills", 10, 1, 10000));
        rhythmKillsPerSpecial = file.track(builder
            .comment("Rhythm opens at Echo after this many kills with each special of the style: with five specials and 3,",
                "that is 15 kills. Each special has its own count; more kills with one do not help another, and no count",
                "goes back.")
            .defineInRange("rhythmKillsPerSpecial", 3, 1, 1000));
        rhythmKillSeconds = file.track(builder
            .comment("An enemy who dies within this many seconds after a special hit him counts as killed by it, whatever he",
                "died of: a fall after a push is that push's kill. The newest special that hit him gets it. 0 = only who",
                "dies of the blow itself.")
            .defineInRange("rhythmKillSeconds", 5.0, 0.0, 60.0));
        masteryCleanKills = file.track(builder
            .comment("Mastery opens after this many clean kills of a Cursed mob at Rhythm: the Sorcerer kills it with the bare",
                "hands or their second impact and loses no health to anything from the mob's first attack to the kill.")
            .defineInRange("masteryCleanKills", 1, 1, 1000));
        combatMinutes = file.track(builder
            .comment("The second way to each step: this many minutes of real combat at the step before it. 0 = this way is off.")
            .defineInRange("combatMinutes", 60, 0, 100000));
        builder.pop();

        builder.comment("An enemy is held in a stun while the answer to him runs: after his blow was blocked or parried, and between",
            "the punches of a series. It always ends by itself, also when the answer is broken off or never comes.",
            "How long a parry holds is guard.parry.stunSeconds, the last hit of a series style.<name>.finisherStunSeconds.",
            "All numbers are first guesses for the playtest.").push("hold");
        holdAfterBlockSeconds = file.track(builder
            .comment("Seconds a mob is held after a plain block, the time to begin an answer. Keep it below the parry's. 0 = off.")
            .defineInRange("afterBlockSeconds", 0.6, 0.0, 5.0));
        holdAfterHitSeconds = file.track(builder
            .comment("Seconds a bare-hand punch holds a mob; the last hit of a series at least as long. It covers the pause in which",
                "the player chooses the next punch or a special (style.hitPauseSeconds): keep it 0.3 above that number.",
                "An attack in the air holds 0.2 longer, because its pause begins with the landing.",
                "0 = Epic Fight's own flinch, about 0.15.")
            .defineInRange("afterHitSeconds", 0.8, 0.0, 5.0));
        holdLongestAttackSeconds = file.track(builder
            .comment("An attack begun while he is held holds him until it lands, but no longer than this many seconds. 0 = attacks do not prolong.",
                "A hold by a block, a parry or the blow that answers one goes on only for the next hit of the series and for a counter.",
                "Final Blow, the slowest special, lands 2.2 after the press.")
            .defineInRange("longestAnswerSeconds", 2.3, 0.0, 5.0));
        holdMostInARowSeconds = file.track(builder
            .comment("After this many seconds of being held he gets his turn, whatever the player does: in that turn no second impact and",
                "no other stun of the mod reaches him, but he can be thrown down. Three slow punches of the Powerhouse",
                "with the whole pause after each, and then a special, take about 4.4.")
            .defineInRange("mostInARowSeconds", 6.0, 0.5, 30.0));
        holdTurnSeconds = file.track(builder
            .comment("His turn: for so many seconds nothing in this section holds the mob, after the last hit of a series, a special or the limit above.",
                "Bare-hand punches still hurt him then but do not hold him. It ends early when his own blow arrives.")
            .defineInRange("turnSeconds", 1.2, 0.3, 30.0));
        holdReachBlocks = file.track(builder
            .comment("An attack holds only whoever is in front of the player and at most this many blocks away. A special out of a sprint holds as far as it goes.")
            .defineInRange("holdReachBlocks", 4.0, 1.0, 16.0));
        builder.pop();
    }

    /**
     * The numbers of the style ladder as plain values, for
     * {@link com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules}. Like {@link SorceryConfig#ceTuning()}, call
     * it only while a world is running.
     */
    public StyleLadderRules.Tuning styleLadderTuning() {
        return new StyleLadderRules.Tuning(
            impactsLag.get(),
            impactsEcho.get(),
            impactsRhythm.get(),
            impactsMastery.get(),
            lagMinFocus.get().floatValue(),
            echoKills.get(),
            rhythmKillsPerSpecial.get(),
            rhythmKillSeconds.get().floatValue(),
            masteryCleanKills.get(),
            combatMinutes.get());
    }
}
