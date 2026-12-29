package com.sorcery.epicfightsorcery.core.config;

import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.FocusGainRules;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Cursed energy and the Focus: what armor takes, where the energy comes from, how the Focus fills and drains, the key that puts it
 * into a blow, what counts as a real fight, and the energy in a weapon. Sections {@code armor}, {@code ce}, {@code focus},
 * {@code energyKey}, {@code combat} and {@code weapon}.
 * Read a value as {@code SorceryConfig.ENERGY.name.get()}, only while a world is running.
 */
public final class EnergyConfig {
    // ---- armor: the price of being a Sorcerer ----
    public final ModConfigSpec.IntValue armorFreePoints;
    public final ModConfigSpec.IntValue armorFullPenaltyPoints;
    public final ModConfigSpec.DoubleValue armorMaxPenalty;

    // ---- ce: where cursed energy comes from ----
    // What a hit gives, dealt or taken, is in the profiles (section "profile").
    public final ModConfigSpec.DoubleValue regenOutOfCombat;
    public final ModConfigSpec.DoubleValue regenToReserve;
    public final ModConfigSpec.DoubleValue capacity;
    public final ModConfigSpec.DoubleValue reserve;

    // ---- focus ----
    public final ModConfigSpec.DoubleValue focusLeakCellsPerSecond;
    public final ModConfigSpec.DoubleValue focusHoldSeconds;
    public final ModConfigSpec.DoubleValue focusBattleModeCells;
    public final ModConfigSpec.DoubleValue focusBattleModeWindupSeconds;
    public final ModConfigSpec.DoubleValue focusBattleModeSlow;
    public final ModConfigSpec.DoubleValue focusGainBlow;
    public final ModConfigSpec.DoubleValue focusGainParry;
    public final ModConfigSpec.DoubleValue focusGainDodge;
    public final ModConfigSpec.DoubleValue focusGainBlock;
    public final ModConfigSpec.DoubleValue focusGainWeaponShare;
    public final ModConfigSpec.DoubleValue focusGainMixSeconds;
    public final ModConfigSpec.DoubleValue focusGainMixed;
    public final ModConfigSpec.DoubleValue focusGainDefenceOnly;
    public final ModConfigSpec.BooleanValue focusGainSpawnerMobs;
    public final ModConfigSpec.DoubleValue keyPressLastsSeconds;
    public final ModConfigSpec.BooleanValue keyToggle;
    public final ModConfigSpec.DoubleValue combatLingerAfterKillSeconds;
    public final ModConfigSpec.DoubleValue combatThreatRadius;

    // ---- combat: what counts as a real fight (step 2.2; not in the design doc's key list yet) ----
    public final ModConfigSpec.DoubleValue combatNearRadius;
    public final ModConfigSpec.DoubleValue combatMemorySeconds;

    // ---- weapon ----
    public final ModConfigSpec.IntValue weaponExtraDurabilityLoss;

    EnergyConfig(ConfigFile file) {
        ModConfigSpec.Builder builder = file.builder();

        builder.comment("Cursed energy weakens in armor heavier than leather.").push("armor");
        armorFreePoints = file.track(builder
            .comment("Armor points up to which cursed energy keeps full strength (a full leather set has 7).")
            .defineInRange("freePoints", 7, 0, 30));
        armorFullPenaltyPoints = file.track(builder
            .comment("Armor points at which the penalty is at its maximum (a full diamond set has 20).")
            .defineInRange("fullPenaltyPoints", 20, 1, 30));
        armorMaxPenalty = file.track(builder
            .comment("Share of cursed energy strength lost at fullPenaltyPoints. 0.70 leaves 30%.")
            .defineInRange("maxPenalty", 0.70, 0.0, 1.0));
        builder.pop();

        builder.comment("Where cursed energy comes from.").push("ce");
        regenOutOfCombat = file.track(builder
            .comment("Cursed energy regenerated per second out of combat, from ce.reserve up to ce.capacity: the slow part.",
                "Slow on purpose, so that leaving a fight or waiting before one to fill the pool is not worth the time.",
                "0.1 = almost 12 minutes from 30 to 100. In a fight nothing regenerates. Playtest value: first guess.")
            .defineInRange("regenOutOfCombat", 0.1, 0.0, 1000.0));
        regenToReserve = file.track(builder
            .comment("Cursed energy regenerated per second out of combat while it is below ce.reserve: the fast part.",
                "1.5 = 20 seconds from empty to a reserve of 30. Never slower than ce.regenOutOfCombat.",
                "Not in the design doc; the author's decision of Dec 20. Playtest value: first guess.")
            .defineInRange("regenToReserve", 1.5, 0.0, 1000.0));
        capacity = file.track(builder
            .comment("The most cursed energy a Sorcerer can hold. 100 is five full Focus charges at the default cost.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("capacity", 100.0, 0.0, 100000.0));
        reserve = file.track(builder
            .comment("The reserve a Cursed Relic gives for good, and every Sorcerer has: out of combat, cursed energy",
                "below this amount comes back fast (ce.regenToReserve); above it only slowly (ce.regenOutOfCombat).",
                "Eating a relic or awakening fills the pool to it once.")
            .defineInRange("reserve", 30.0, 0.0, 100000.0));
        builder.pop();

        builder.comment("The Focus holds energy for a blow. It is measured from 0 (empty) to 1 (full). Since Dec 25 it is earned",
            "in the fight (focus.gain) and no longer charged with a key: chargeSpeedInCombat, chargeSpeedOutOfCombat and",
            "ceCostFull are gone.",
            "Until December 2026 it was called the Buffer and this section was named 'buffer'. An old 'buffer' section",
            "is not read: the game removes it from this file and the numbers here start from the defaults.").push("focus");
        focusLeakCellsPerSecond = file.track(builder
            .comment("Cells of the Focus that leak away per second. Slow by design. Playtest value: first guess.")
            .defineInRange("leakCellsPerSecond", 0.08, 0.0, 8.0));
        focusHoldSeconds = file.track(builder
            .comment("Seconds the Focus keeps its level before it starts to leak (leakCellsPerSecond). Counted from the last gain:",
                "a blow, parry, dodge or block that filled it (focus.gain), the battle-mode stance's charge or a command.",
                "Spending a part of it does not start the time again. 0 = the leak starts at once, as it did until Dec 21.",
                "The author's word of Dec 21: 'I charged it, and I have 20 seconds of grace'. It is the same for every",
                "Sorcerer; whether it should belong to a technique stage instead is open (roadmap question 70).")
            .defineInRange("holdSeconds", 20.0, 0.0, 3600.0));
        focusBattleModeCells = file.track(builder
            .comment("To how many cells the Focus is filled by the stance a Sorcerer takes on entering Epic Fight's battle mode.",
                "1.0 = one punch with energy. It is given at the end of the stance's wind-up (battleModeWindupSeconds) and takes no",
                "cursed energy. In one fight it is given once. With nothing to give the stance is only shown: half as long, half as",
                "slow, in a fight not slow at all, and the next move ends it. It can be taken again and again by leaving and",
                "entering battle mode. 0 switches the stance off.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: first guess.")
            .defineInRange("battleModeCells", 1.0, 0.0, 8.0));
        focusBattleModeWindupSeconds = file.track(builder
            .comment("Seconds the stance's wind-up lasts after a Sorcerer enters battle mode, before it charges the Focus.",
                "For this time the Sorcerer is slowed by battleModeSlow. Losing health before the end cancels the stance,",
                "with no charge. With bare hands it lasts at least as long as the style's own way into the stance is shown",
                "(the Brawler: 2 seconds, the others about 1.6). 0 = at once, with nothing to see.",
                "Not in the design doc; asked for by the author after the first play-test.",
                "Playtest value: first guess.")
            .defineInRange("battleModeWindupSeconds", 1.5, 0.0, 60.0));
        focusBattleModeSlow = file.track(builder
            .comment("Share of the movement speed a Sorcerer loses during the stance's wind-up. 0.8 leaves a fifth of the speed,",
                "1.0 holds the Sorcerer in place, 0 does not slow at all.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: first guess.")
            .defineInRange("battleModeSlow", 0.8, 0.0, 1.0));
        builder.comment("Good fighting fills the Focus (the author's idea of Dec 24 and 25): every good action gives a part of a cell.",
            "A cell fills as fast at every step of the style ladder. The balance profile multiplies all of them (economy.focusGainFactor).",
            "First guesses, not played yet.").push("gain");
        focusGainBlow = file.track(builder
            .comment("A blow of his own that lands and takes health. Once for a swing, however many enemies it meets, and once",
                "for a special. A blow that carried energy itself gives nothing. 0.24 = about four blows for a cell.")
            .defineInRange("blowCells", 0.24, 0.0, 8.0));
        focusGainParry = file.track(builder
            .comment("A parry of a real opponent's blow, an arrow too. The switch for it is guard.parry.chargesFocus.")
            .defineInRange("parryCells", 0.60, 0.0, 8.0));
        focusGainDodge = file.track(builder
            .comment("A blow he slipped with a dash or a dodge: it would have hit the place he left. Once for each dodge.")
            .defineInRange("dodgeCells", 0.48, 0.0, 8.0));
        focusGainBlock = file.track(builder
            .comment("A blow stopped by the raised guard. Only the first blow after the guard went up counts.")
            .defineInRange("blockCells", 0.16, 0.0, 8.0));
        focusGainWeaponShare = file.track(builder
            .comment("The part of 'blowCells' a blow with a weapon gives. 0.5 = half: the bare hand stays the best carrier.")
            .defineInRange("weaponShare", 0.5, 0.0, 1.0));
        focusGainMixSeconds = file.track(builder
            .comment("Seconds for which a blow remembers the last defence, and a defence the last blow. Whoever did both within",
                "this time attacks and defends in turn, and gets more ('mixed').")
            .defineInRange("mixSeconds", 6.0, 0.0, 600.0));
        focusGainMixed = file.track(builder
            .comment("The factor for every piece while he attacks and defends in turn. 2.0 = doubled.")
            .defineInRange("mixed", 2.0, 0.0, 100.0));
        focusGainDefenceOnly = file.track(builder
            .comment("The factor for a parry, dodge or block with no blow of his own before it. 0.25 = a quarter.")
            .defineInRange("defenceOnly", 0.25, 0.0, 100.0));
        focusGainSpawnerMobs = file.track(builder
            .comment("true = mobs out of a spawner fill the Focus too. It holds one bar at most and drains, so nobody can store it.",
                "Cursed energy and the steps of the style still get nothing from them.")
            .define("spawnerMobs", true));
        builder.pop();
        builder.pop();

        builder.comment("The energy key (until Dec 25 the Charge key; mouse button 4 by default): it puts the energy of the Focus",
            "into the next blow. Held, every blow gets energy. Specials only from the step special.energyFrom on. Left alone, everything is plain and the Focus stays.").push("energyKey");
        keyPressLastsSeconds = file.track(builder
            .comment("Seconds a short press waits for a blow or special before it goes out. A second press in that time takes it back.",
                "First guess, not played yet.")
            .defineInRange("pressLastsSeconds", 3.0, 0.0, 600.0));
        keyToggle = file.track(builder
            .comment("true = a press turns the energy on and the next press turns it off, with no time limit and no holding:",
                "for a laptop, or for whoever cannot hold a key and click at the same time. The skill key (section energySkills) follows it too.")
            .define("toggle", false));
        builder.pop();

        builder.comment("What counts as a real fight. A fight with a mob starts when that mob attacks the player.").push("combat");
        combatNearRadius = file.track(builder
            .comment("How close, in blocks, a mob the player is fighting must stay. Farther away, the fight with it is over.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("nearRadius", 16.0, 1.0, 128.0));
        combatMemorySeconds = file.track(builder
            .comment("Seconds a fight stays open after the last blow between the player and the mob, in either direction.",
                "Not in the design doc. Playtest value: first guess.")
            .defineInRange("memorySeconds", 10.0, 0.05, 600.0));
        combatLingerAfterKillSeconds = file.track(builder
            .comment("Seconds the player stays in combat after a mob they were fighting has died, so that a kill in the middle",
                "of a group does not end combat at once. Until then combat ended on the very tick of the kill.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: his number.")
            .defineInRange("lingerAfterKillSeconds", 10.0, 0.0, 600.0));
        combatThreatRadius = file.track(builder
            .comment("After the last fight is over, the player stays in combat for as long as a mob that is after them (it has",
                "the player as its target) is within this many blocks. Such a mob does not start combat, and this time",
                "does not count as combat time for the style ladder. 0 switches it off.",
                "Not in the design doc; asked for by the author after the first play-test. Playtest value: his number.")
            .defineInRange("threatRadius", 15.0, 0.0, 128.0));
        builder.pop();

        builder.comment("A weapon infused with cursed energy, compared with fists.").push("weapon");
        weaponExtraDurabilityLoss = file.track(builder
            .comment("Extra durability a weapon loses on a charged hit. Playtest value: first guess.")
            .defineInRange("extraDurabilityLoss", 2, 0, 1000));
        builder.pop();
    }

    /** {@code energyKey.pressLastsSeconds} in game ticks. Like {@link SorceryConfig#ceTuning()}, call it only while a world is running. */
    public int energyKeyPressTicks() {
        return (int) Math.round(keyPressLastsSeconds.get() * CeTuning.TICKS_PER_SECOND);
    }

    /**
     * What good fighting gives the Focus, as plain values for {@link FocusGainRules}. Like {@link SorceryConfig#ceTuning()},
     * call it only while a world is running.
     */
    public FocusGainRules.Tuning focusGainTuning() {
        return new FocusGainRules.Tuning(
            focusGainBlow.get().floatValue(),
            focusGainParry.get().floatValue(),
            focusGainDodge.get().floatValue(),
            focusGainBlock.get().floatValue(),
            focusGainWeaponShare.get().floatValue(),
            (int) Math.round(focusGainMixSeconds.get() * CeTuning.TICKS_PER_SECOND),
            focusGainMixed.get().floatValue(),
            focusGainDefenceOnly.get().floatValue());
    }
}
