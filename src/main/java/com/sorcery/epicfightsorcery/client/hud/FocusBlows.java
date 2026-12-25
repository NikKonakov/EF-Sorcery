package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.ce.CeModel;
import com.sorcery.epicfightsorcery.ce.CeTuning;
import com.sorcery.epicfightsorcery.ce.WeaponTuning;
import com.sorcery.epicfightsorcery.data.StyleStep;
import com.sorcery.epicfightsorcery.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.technique.DivergentFistRules;

/**
 * What the blows of a Sorcerer would do with the Focus as it is now, for the energy display. It
 * asks the same rules the server uses for a real hit.
 *
 * @param parts      the equal parts of a full Focus; a bare fist spends one of them per punch
 * @param firesFrom  how full the Focus has to be for the first blow, 0 to 1. It is below 1 at Lag,
 *                   although the punch then takes everything
 * @param ready      how many blows the Focus pays for right now
 * @param next       what the next blow takes, or null while none is ready
 * @param strongest  what the strongest blow the player has takes, or null while none is ready
 * @param damage     what the Focus adds to that strongest blow. For a fist it is the damage of the
 *                   second impact, before the target's armor. For a weapon it is the added base
 *                   damage: Epic Fight still multiplies it by the strength of the move. 0 without a blow
 */
public record FocusBlows(int parts, float firesFrom, int ready, Share next, Share strongest, float damage) {

    /** A piece of the Focus, from the empty end: 0 to 1. */
    public record Share(float from, float to) {}

    /** Nothing is known, or nothing can be done with the Focus. */
    public static final FocusBlows NONE = new FocusBlows(1, 1.0F, 0, null, null, 0.0F);

    /**
     * Two amounts this close count as equal, as in {@code DivergentFistRules}: a third taken from
     * a full Focus leaves a hair less than two thirds.
     */
    private static final float ROUNDING = 0.0005F;

    /**
     * Bare hands: Divergent Fist at a step of the style ladder.
     * <p>
     * The strongest blow is the style's special move, once specials carry energy (from Mastery on): it takes the
     * whole Focus. Before that it is the punch. In Mahito's style the line shows the punch at every
     * step: his leaps take a third of a full Focus each, which it does not show yet.
     *
     * @param focus     the Focus now, 0 to 1
     * @param strength  {@code CeModel.armorStrength} of the player
     * @param modifiers the numbers of the fighting style in use
     * @param special   a special move of the style may take the whole Focus at this step
     */
    public static FocusBlows ofFists(StyleStep step, float focus, float strength, FightingStyleRules.Modifiers modifiers,
                                     boolean special, DivergentFistRules.Tuning tuning) {
        int parts = StyleLadderRules.impacts(step, tuning.ladder());
        float firesFrom = DivergentFistRules.focusNeeded(step, tuning);
        DivergentFistRules.Plan punch = DivergentFistRules.planHit(step, focus, true, true, false, tuning);
        if (!punch.fires()) {
            return new FocusBlows(parts, firesFrom, 0, null, null, 0.0F);
        }
        // Counted by hitting until the rules say no: that is right for every config, also for one
        // that lets Lag fire more than once.
        int ready = 0;
        for (DivergentFistRules.Plan hit = punch; hit.fires() && ready < parts;
                hit = DivergentFistRules.planHit(step, hit.focusLeft(), true, true, false, tuning)) {
            ready++;
        }
        // Marked as a whole part, although a punch takes its price from the top of the fill: what
        // the player counts are parts, and after the punch exactly this one is no longer ready.
        Share next = parts == 1 ? new Share(0.0F, Math.min(1.0F, focus)) : new Share((ready - 1.0F) / parts, Math.min((float) ready / parts, Math.min(1.0F, focus + ROUNDING)));
        float spent = special ? DivergentFistRules.planSpecial(step, focus, true, true, tuning).focusSpent() : punch.focusSpent();
        Share strongest = spent > punch.focusSpent() ? new Share(0.0F, Math.min(1.0F, focus)) : next;
        float damage = FightingStyleRules.impactDamage(DivergentFistRules.impactDamage(step, spent, strength, tuning), modifiers);
        return new FocusBlows(parts, firesFrom, ready, next, strongest, damage);
    }

    /**
     * A weapon: the next hit with the energy key takes the whole Focus and hits harder for it. An almost full
     * Focus is enough, as for Lag's punch; below that nothing is ready.
     *
     * @param carrier what {@code FocusCharge.carrierOf} says about the weapon
     */
    public static FocusBlows ofWeapon(float focus, float strength, CeModel.Carrier carrier,
                                      CeTuning tuning, WeaponTuning weapon, DivergentFistRules.Tuning fists) {
        float firesFrom = DivergentFistRules.weaponFocusNeeded(fists);
        float spent = DivergentFistRules.planWeaponHit(focus, false, fists).focusSpent();
        if (!(spent > 0.0F)) {
            return new FocusBlows(1, firesFrom, 0, null, null, 0.0F);
        }
        Share all = new Share(0.0F, Math.min(1.0F, focus));
        float damage = CeModel.chargedHit(spent, strength, carrier, tuning, weapon).extraDamage();
        return new FocusBlows(1, firesFrom, 1, all, all, damage);
    }

    /**
     * Where the marks on the Focus belong, 0 to 1, from the empty end: between the parts, and for
     * an undivided Focus at the point the punch fires from.
     */
    public float[] marks() {
        if (this.parts == 1) {
            return this.firesFrom > 0.0F && this.firesFrom < 1.0F ? new float[] {this.firesFrom} : new float[0];
        }
        float[] marks = new float[this.parts - 1];
        for (int mark = 1; mark < this.parts; mark++) {
            marks[mark - 1] = (float) mark / this.parts;
        }
        return marks;
    }

    /**
     * The same with no blow marked: for a player whose energy key is off. His next blow takes nothing, so no
     * share of the Focus is golden and the number of the damage is a dash. How many blows the Focus would pay
     * for stays, because that is what lights the display up.
     */
    public FocusBlows plain() {
        return new FocusBlows(this.parts, this.firesFrom, this.ready, this.next, null, this.damage);
    }

    /** The damage as the display writes it: "6", "4.5", and from 10 on whole numbers only; "-" while no blow is ready. */
    public String damageText() {
        if (this.strongest == null) {
            return "-";
        }
        int tenths = Math.round(this.damage * 10.0F);
        if (tenths >= 100 || tenths % 10 == 0) {
            return Integer.toString(Math.round(this.damage));
        }
        return tenths / 10 + "." + tenths % 10;
    }
}
