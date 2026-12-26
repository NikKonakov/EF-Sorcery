package com.sorcery.epicfightsorcery.energy;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CursedEnergy;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The skills of cursed energy (the author, Dec 26): what a Sorcerer spends the violet bar on. One constant for each, with its
 * name, its switch and its price, so that who has a skill and what it costs is asked in one place.
 * <p>
 * Today every Sorcerer has every skill that is switched on. The author plans three slots to choose them into; {@link #has} is
 * the one method that changes then.
 */
public enum EnergySkill {
    /** The Zone out of the block with energy: further, and everybody falls ({@link Outburst}). */
    OUTBURST("Outburst", SorceryConfig.ENERGY_SKILLS.outburstOn, SorceryConfig.ENERGY_SKILLS.outburstPrice),
    /** In the block a part of each blow goes back to whoever struck ({@link Thorns}). The price is for one blow. */
    THORNS("Thorns", SorceryConfig.ENERGY_SKILLS.thornsOn, SorceryConfig.ENERGY_SKILLS.thornsPrice),
    /** The dodge key in a stun or on the floor puts him back into the fight, and then it rests ({@link BreakFree}). */
    BREAK_FREE("Breaking free", SorceryConfig.ENERGY_SKILLS.breakFreeOn, SorceryConfig.ENERGY_SKILLS.breakFreePrice),
    /** The dash with energy: farther and over sooner ({@link QuickLegs}). */
    QUICK_LEGS("Quick legs", SorceryConfig.ENERGY_SKILLS.quickLegsOn, SorceryConfig.ENERGY_SKILLS.quickLegsPrice),
    /** A parry with energy leads the blow into the enemy beside the attacker ({@link Redirect}). */
    REDIRECT("Redirect", SorceryConfig.ENERGY_SKILLS.redirectOn, SorceryConfig.ENERGY_SKILLS.redirectPrice),
    /** A wall sends a thrown enemy back to his fists ({@link Rebound}). The price is for one bounce. */
    REBOUND("Rebound", SorceryConfig.ENERGY_SKILLS.reboundOn, SorceryConfig.ENERGY_SKILLS.reboundPrice),
    /** A blow that would kill gives him time to earn his life back ({@link BorrowedTime}). The price is for one second of that time: the bar is its clock. */
    BORROWED_TIME("Borrowed time", SorceryConfig.ENERGY_SKILLS.borrowedTimeOn, SorceryConfig.ENERGY_SKILLS.borrowedTimePrice);

    private final String shownName;
    private final ModConfigSpec.BooleanValue on;
    private final ModConfigSpec.DoubleValue price;

    EnergySkill(String shownName, ModConfigSpec.BooleanValue on, ModConfigSpec.DoubleValue price) {
        this.shownName = shownName;
        this.on = on;
        this.price = price;
    }

    /** As a tester reads it in the fight log and on the test panel. */
    public String shownName() {
        return this.shownName;
    }

    /**
     * Both sides. Is this skill his? Until a player can choose his skills, every Sorcerer has every skill the server has
     * switched on. On the server a tester also has the ones he tries ({@link SkillTrials}); his own client does not hear of
     * a trial, and needs none for the two skills that can be tried, which run on the server alone.
     */
    public boolean has(Player player) {
        return SorceryPlayers.isSorcerer(player) && (this.on.get() || player instanceof ServerPlayer tester && SkillTrials.isOn(tester, this));
    }

    /** For {@code testui/TestSwitch}: this tester tries the skill. */
    public boolean isTried(ServerPlayer player) {
        return SkillTrials.isOn(player, this);
    }

    /** For {@code testui/TestSwitch}: begins or ends his trial. */
    public void toggleTrial(ServerPlayer player) {
        SkillTrials.toggle(player, this);
    }

    /** Its price as a share of the full bar. */
    public float price() {
        return this.price.get().floatValue();
    }

    /** Server. Does his bar hold the price? Asks only. */
    public boolean canPay(ServerPlayer player) {
        return CursedEnergy.canPay(player, this.price());
    }

    /** Both sides, for the player's own client too: does the bar hold the price, as far as this side knows it? */
    public boolean seemsPayable(Player player) {
        return CeModel.canPay(SorceryPlayers.view(player).cursedEnergy(), CeModel.priceOf(this.price(), SorceryConfig.ceTuning()));
    }

    /**
     * Server. A skill that comes in place of a plain move while the skill key is on ({@link SkillKey}): does it come now?
     * Takes the price if it does.
     */
    public boolean takesWithTheKey(ServerPlayer player) {
        return EnergyRules.comes(has(player), SkillKey.isOn(player), canPay(player)) && pay(player);
    }

    /** Server. Takes the price, or nothing when he has too little. */
    public boolean pay(ServerPlayer player) {
        return CursedEnergy.spend(player, this.price(), this.shownName);
    }
}
