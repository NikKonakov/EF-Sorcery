package com.sorcery.epicfightsorcery.client.hud;

/**
 * The cursed energy counted in full Focus charges, for the round looks: 57 of 100 at a price of
 * 20 is two whole charges of five and most of a third. Cut like this the level can be read
 * without a number, and the most a Sorcerer can hold is the number of parts.
 *
 * @param charges how many full charges the pool holds, for example 5; not always a whole number
 * @param level   how many charges are in it now, for example 2.85
 */
record EnergyParts(float charges, float level) {

    /** With more parts than this no lines are drawn between them: they would only be noise. */
    static final int MOST_LINES = 8;
    /** Two levels this close count as equal, so a pool of exactly 40 is two whole charges. */
    private static final float ROUNDING = 0.0005F;

    static EnergyParts of(EnergyStatus status) {
        float capacity = status.capacity();
        float price = status.chargePrice();
        // No price, no charges: then the whole pool is one part.
        float charges = capacity > 0.0F && price > 0.0F ? capacity / price : 1.0F;
        return new EnergyParts(charges, CeHudLayout.fraction(status.energy(), capacity) * charges);
    }

    /** The parts, the last one smaller when the charges are not a whole number. */
    int count() {
        return Math.max(1, (int) Math.ceil(this.charges - ROUNDING));
    }

    boolean hasLines() {
        return this.count() <= MOST_LINES;
    }

    boolean isEmpty() {
        return !(this.level > 0.0F);
    }

    boolean isFull() {
        return this.level >= this.charges - ROUNDING;
    }

    /** How many charges are complete: enough for this many full Focuses. */
    int whole() {
        return this.isFull() ? this.count() : (int) (this.level + ROUNDING);
    }

    /** How much of the part that is filling is there, 0 to 1; 0 while no part is only partly full. */
    float begun() {
        // The last part is smaller than a charge when the charges are not a whole number.
        return this.isFull() ? 0.0F : Math.max(0.0F, this.level - this.whole()) / Math.min(1.0F, this.charges - this.whole());
    }

    /** Where the line after so many charges stands, as a share of the pool. */
    float line(int after) {
        return Math.min(1.0F, after / this.charges);
    }

    /**
     * Up to where a band is filled, 0 to 1. A part that is not complete stays two pixels short of
     * its line, so "nearly three" never looks like three.
     *
     * @param length how many pixels long the band is
     */
    float upTo(float length) {
        if (this.isFull()) {
            return 1.0F;
        }
        float exact = this.level / this.charges;
        return this.begun() > 0.0F ? Math.max(this.line(this.whole()), Math.min(exact, this.line(this.whole() + 1) - 2.2F / length)) : exact;
    }
}
