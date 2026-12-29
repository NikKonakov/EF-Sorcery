package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.combat.fist.FightingStyleRules;
import com.sorcery.epicfightsorcery.combat.fist.StyleLadderRules;
import com.sorcery.epicfightsorcery.core.data.StyleStep;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.CeTuning;
import com.sorcery.epicfightsorcery.energy.focus.WeaponTuning;

/**
 * What the blows of a Sorcerer would do with the Focus as it is now, for the energy display. It
 * asks the same rules the server uses for a real hit.
 *
 * @param parts      the cells of a full Focus: 2 to 8, by the step and the balance profile
 * @param firesFrom  how full the Focus has to be for the first blow, 0 to 1
 * @param ready      how many blows the Focus pays for right now
 * @param next       what the next blow takes, or null while none is ready
 * @param damage     what the Focus adds to the next blow; while none is ready, what it adds as soon as there is
 *                   enough for one. For a fist it is the damage of the second impact, before the target's
 *                   armor. For a weapon it is the added base damage: Epic Fight still multiplies it by the
 *                   strength of the move
 */
public record FocusBlows(int parts, float firesFrom, int ready, Share next, float damage) {

    /** A piece of the Focus, from the empty end: 0 to 1. */
    public record Share(float from, float to) {}

    /** Nothing is known, or nothing can be done with the Focus. */
    public static final FocusBlows NONE = new FocusBlows(1, 1.0F, 0, null, 0.0F);

    /**
     * Two amounts this close count as equal, as in {@code DivergentFistRules}: a third taken from
     * a full Focus leaves a hair less than two thirds.
     */
    private static final float ROUNDING = 0.0005F;

    /**
     * Bare hands: Divergent Fist at a step of the style ladder.
     * <p>
     * What is shown is the punch, which takes one cell at every step. From Mastery on a special move with energy takes
     * up to four, and hits harder for it; the display promises only the ordinary blow.
     *
     * @param focus     the Focus now, 0 to 1
     * @param strength  {@code CeModel.armorStrength} of the player
     * @param modifiers the numbers of the fighting style in use
     */
    public static FocusBlows ofFists(StyleStep step, float focus, float strength, FightingStyleRules.Modifiers modifiers,
                                     DivergentFistRules.Tuning tuning) {
        int parts = StyleLadderRules.cells(step, tuning.ladder());
        float firesFrom = DivergentFistRules.focusNeeded(step, tuning);
        DivergentFistRules.Plan punch = DivergentFistRules.planHit(step, focus, true, true, false, tuning);
        // The number is there also while the Focus is too low: then it is that of the least Focus that fires.
        float spent = DivergentFistRules.planHit(step, Math.max(focus, firesFrom), true, true, false, tuning).focusSpent();
        float damage = FightingStyleRules.impactDamage(DivergentFistRules.impactDamage(step, spent, strength, tuning), modifiers);
        if (!punch.fires()) {
            return new FocusBlows(parts, firesFrom, 0, null, damage);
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
        return new FocusBlows(parts, firesFrom, ready, next, damage);
    }

    /**
     * A weapon: the next hit with the energy key takes its cells ({@code steps.weaponHitCells}) and hits harder for them. The others stay.
     *
     * @param carrier what {@code FocusCharge.carrierOf} says about the weapon
     */
    public static FocusBlows ofWeapon(StyleStep step, float focus, float strength, CeModel.Carrier carrier,
                                      CeTuning tuning, WeaponTuning weapon, DivergentFistRules.Tuning fists) {
        int parts = StyleLadderRules.cells(step, fists.ladder());
        float firesFrom = DivergentFistRules.weaponFocusNeeded(step, fists);
        // The bonus of a charged hit does not grow with the magazine: it is worth the same at every step.
        float damage = CeModel.chargedHit(1.0F, strength, carrier, tuning, weapon).extraDamage();
        int ready = 0;
        // Asked by what is paid: a weapon sends no second impact, so its plan never says "fires".
        for (DivergentFistRules.Plan hit = DivergentFistRules.planWeaponHit(step, focus, false, fists); hit.focusSpent() > 0.0F && ready < parts;
                hit = DivergentFistRules.planWeaponHit(step, hit.focusLeft(), false, fists)) {
            ready++;
        }
        if (ready == 0) {
            return new FocusBlows(parts, firesFrom, 0, null, damage);
        }
        // The topmost cells that are full: after the hit exactly these are empty.
        float full = (float) Math.floor((focus + ROUNDING) * parts) / parts;
        return new FocusBlows(parts, firesFrom, ready, new Share(Math.max(0.0F, full - firesFrom), full), damage);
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

    /** The damage as the display writes it: "6", "4.5", and from 10 on whole numbers only. */
    public String damageText() {
        int tenths = Math.round(this.damage * 10.0F);
        if (tenths >= 100 || tenths % 10 == 0) {
            return Integer.toString(Math.round(this.damage));
        }
        return tenths / 10 + "." + tenths % 10;
    }
}
