package com.sorcery.epicfightsorcery;

import com.sorcery.epicfightsorcery.ce.FocusCharge;
import com.sorcery.epicfightsorcery.ce.FocusGain;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.combat.Airborne;
import com.sorcery.epicfightsorcery.combat.CombatTracker;
import com.sorcery.epicfightsorcery.cooldown.Cooldowns;
import com.sorcery.epicfightsorcery.dummy.TrainingDummy;
import com.sorcery.epicfightsorcery.energy.BorrowedTime;
import com.sorcery.epicfightsorcery.energy.CursedJump;
import com.sorcery.epicfightsorcery.energy.CursedRun;
import com.sorcery.epicfightsorcery.energy.EnergyPanel;
import com.sorcery.epicfightsorcery.energy.Pierce;
import com.sorcery.epicfightsorcery.energy.Rebound;
import com.sorcery.epicfightsorcery.energy.Redirect;
import com.sorcery.epicfightsorcery.energy.Ricochet;
import com.sorcery.epicfightsorcery.energy.Rubble;
import com.sorcery.epicfightsorcery.energy.SkillTrials;
import com.sorcery.epicfightsorcery.energy.StartedSkills;
import com.sorcery.epicfightsorcery.energy.Thorns;
import com.sorcery.epicfightsorcery.fist.MountedLanding;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.FlashStep;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.hotbar.EmptySlot;
import com.sorcery.epicfightsorcery.technique.DivergentFist;
import com.sorcery.epicfightsorcery.technique.TimedHit;
import com.sorcery.epicfightsorcery.weapon.RushBehind;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Switches on roadmap milestone M2, "Fight rules and Cursed Energy". It is one call in the mod
 * constructor; each M2 step adds its line here, so the entry point does not change again.
 */
final class SorceryFightSetup {
    private SorceryFightSetup() {}

    static void init() {
        // Step 2.2: who is in a real fight, and combat time per step of the style ladder.
        CombatTracker.register(NeoForge.EVENT_BUS);
        // Who was thrown off the floor by a blow, and has not jumped.
        Airborne.register(NeoForge.EVENT_BUS);
        // Step 2.4: cursed energy from hits, and its slow regeneration out of combat.
        CursedEnergy.register(NeoForge.EVENT_BUS);
        // Step 2.6: charging the Focus, its leak, and the charged hit.
        FocusCharge.register(NeoForge.EVENT_BUS);
        // The new rules of the Focus, first step: good fighting fills it.
        FocusGain.register(NeoForge.EVENT_BUS);
        // Steps 3.2 and 3.3: Divergent Fist's second impact. It is switched on here, with the
        // fight rules, because the charged hit above asks it how much of the Focus a hit takes.
        DivergentFist.register(NeoForge.EVENT_BUS);
        // The timed hit of Mastery: a tap of the energy key as the fist touches lands that
        // impact at once. After Divergent Fist, whose waiting impact it takes.
        TimedHit.register(NeoForge.EVENT_BUS);
        // Build plan block 2: the style ladder. It counts what a Sorcerer does in a fight toward
        // the next step (Lag, Echo, Rhythm, Mastery) and opens it.
        StyleLadder.register(NeoForge.EVENT_BUS);
        // The gauge of Black Flash: blows that land, parries and dodged blows fill it, a blow he takes lowers it.
        FlashGauge.register(NeoForge.EVENT_BUS);
        Zone.register(NeoForge.EVENT_BUS);
        FlashStep.register(NeoForge.EVENT_BUS);
        // The styles' landing clip is for a player on foot; a rider keeps Epic Fight's reaction.
        MountedLanding.register(NeoForge.EVENT_BUS);
        // The Trickster's two daggers: behind the enemy only after a kick that landed.
        RushBehind.register();
        // The empty hotbar slot for bare hands.
        EmptySlot.register(NeoForge.EVENT_BUS);
        // The skills of cursed energy. The Outburst, the cursed dash and breaking free have no event of their own:
        // the Zone, the dash and the dodge key ask them.
        Thorns.register();
        Ricochet.register();
        Pierce.register();
        CursedRun.register();
        StartedSkills.register();
        CursedJump.register();
        Rubble.register();
        Redirect.register();
        Rebound.register();
        BorrowedTime.register();
        EnergyPanel.register();
        // Everything that has to wait, in one list: told to the player's client, for the icons, the test panel and "No cooldowns".
        Cooldowns.register(NeoForge.EVENT_BUS);
        SkillTrials.register();
        // A testing tool, not a game feature: the training dummy of /sorcery dummy reports
        // the hits, second impacts and stuns it takes.
        TrainingDummy.register(NeoForge.EVENT_BUS);
    }
}
