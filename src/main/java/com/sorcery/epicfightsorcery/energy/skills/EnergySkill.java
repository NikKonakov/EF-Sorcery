package com.sorcery.epicfightsorcery.energy.skills;

import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import java.util.Locale;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The skills of cursed energy: what a Sorcerer spends the violet bar on. One constant for each, with its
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
    /** The dash with energy: farther and over sooner ({@link QuickLegs}). Or, in its place, a faster run ({@link CursedRun}). */
    QUICK_LEGS("Cursed dash", SorceryConfig.ENERGY_SKILLS.quickLegsOn, SorceryConfig.ENERGY_SKILLS.quickLegsPrice),
    /** Kept as an idea, off in the game: a parry with energy leads the blow into the enemy beside the attacker ({@link Redirect}). */
    REDIRECT("Redirect", SorceryConfig.ENERGY_SKILLS.redirectOn, SorceryConfig.ENERGY_SKILLS.redirectPrice),
    /** A parry of a shot sends it into the nearest enemy ({@link Ricochet}). The price is for one shot that flies back. */
    RICOCHET("Ricochet", SorceryConfig.ENERGY_SKILLS.ricochetOn, SorceryConfig.ENERGY_SKILLS.ricochetPrice),
    /** An ordinary attack goes through its target and scratches the enemies beside him ({@link Pierce}). The price is for one point of the blow's damage. */
    PIERCE("Pierce", SorceryConfig.ENERGY_SKILLS.pierceOn, SorceryConfig.ENERGY_SKILLS.piercePrice),
    /** He tears a stone out of the ground and throws it, from standing in place of the special ({@link Rubble}). The price is for one block. */
    RUBBLE("Rubble", SorceryConfig.ENERGY_SKILLS.rubbleOn, SorceryConfig.ENERGY_SKILLS.rubblePrice),
    /** A wall sends a thrown enemy back to his fists ({@link Rebound}). The price is for one bounce. */
    REBOUND("Rebound", SorceryConfig.ENERGY_SKILLS.reboundOn, SorceryConfig.ENERGY_SKILLS.reboundPrice),
    /** A blow that would kill gives him time to earn his life back ({@link BorrowedTime}). The price is for one second of that time: the bar is its clock. */
    BORROWED_TIME("Borrowed time", SorceryConfig.ENERGY_SKILLS.borrowedTimeOn, SorceryConfig.ENERGY_SKILLS.borrowedTimePrice),
    /** Held, the jump key charges a jump that goes higher the longer he holds it ({@link CursedJump}). The price is for a full charge. */
    CURSED_JUMP("Cursed jump", SorceryConfig.ENERGY_SKILLS.cursedJumpOn, SorceryConfig.ENERGY_SKILLS.cursedJumpPrice);

    private final String shownName;
    private final ModConfigSpec.BooleanValue on;
    private final ModConfigSpec.DoubleValue price;

    EnergySkill(String shownName, ModConfigSpec.BooleanValue on, ModConfigSpec.DoubleValue price) {
        this.shownName = shownName;
        this.on = on;
        this.price = price;
    }

    /** The end of its keys in the lang file: the book names it and says what sets it off ({@code client/book/EnergyView}). */
    public String id() {
        return this.name().toLowerCase(Locale.ROOT);
    }

    /** Does it need the skill key ({@link SkillKey}), or does it come by itself or with another one? */
    public boolean comesWithTheKey() {
        return this != BREAK_FREE && this != REBOUND && this != BORROWED_TIME;
    }

    /** As a tester reads it in the fight log and on the test panel. */
    public String shownName() {
        return this.shownName;
    }

    /**
     * Both sides. Is this skill his? Until a player can choose his skills, every Sorcerer has every skill the server has
     * switched on. A tester can have one the other way round ({@link SkillTrials}), and his own client hears of that. Every skill is decided on the
     * server; the client asks for its keys, the icons and the book.
     */
    public boolean has(Player player) {
        return SorceryPlayers.isSorcerer(player) && this.isOnFor(player);
    }

    /** Both sides. Does this style know the skill at all? The Trickster tears nothing out of the ground. */
    public boolean suits(FightingStyle style) {
        return this != RUBBLE || style != FightingStyle.FOLDING;
    }

    /** The same without asking whether he is a Sorcerer yet, for {@code dev/testui/TestSwitch} too. */
    public boolean isOnFor(Player player) {
        return this.on.get() != SkillTrials.isTurned(player, this);
    }

    /** For {@code dev/testui/TestSwitch}: takes the skill from this tester, or lets him try it, and back. */
    public void turn(ServerPlayer player) {
        SkillTrials.turn(player, this);
    }

    /** For {@code dev/testui/TestSwitch}: whether he has it the other way round from the server now. */
    public boolean isTurned(ServerPlayer player) {
        return SkillTrials.isTurned(player, this);
    }

    /** Its price as a share of the full bar. */
    public float price() {
        return this.price.get().floatValue();
    }

    /** Server. Does his bar hold the price? Asks only. */
    public boolean canPay(ServerPlayer player) {
        return this.canPay(player, 1.0F);
    }

    /** The same for a skill whose price is for one of something, such as a point of damage: does the bar hold it so many times? */
    public boolean canPay(ServerPlayer player, float times) {
        return CursedEnergy.canPay(player, this.price() * times);
    }

    /** Both sides, for the player's own client too: does the bar hold the price, as far as this side knows it? */
    public boolean seemsPayable(Player player) {
        return this.seemsPayable(player, 1.0F);
    }

    /** The same for a part of the price or for more than one. */
    public boolean seemsPayable(Player player, float times) {
        return CeModel.canPay(SorceryPlayers.view(player).cursedEnergy(), CeModel.priceOf(this.price() * times, SorceryConfig.ceTuning()));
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
        return this.pay(player, 1.0F);
    }

    /** Server. Takes the price so many times over ({@link #canPay(ServerPlayer, float)}), or nothing. */
    public boolean pay(ServerPlayer player, float times) {
        return CursedEnergy.spend(player, this.price() * times, this.shownName);
    }
}
