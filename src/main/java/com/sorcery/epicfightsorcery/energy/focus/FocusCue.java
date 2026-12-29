package com.sorcery.epicfightsorcery.energy.focus;

/**
 * What the ring at the crosshair says ({@code client/hud/FocusCueSign}): can the energy key open the next part of the special he
 * is in, at this moment? A special asks for energy once, when it begins, so mostly it cannot, and nothing is shown. Where a press
 * during the special is used by the special itself, the player has to be told, or he presses and sees nothing follow. That is
 * the Trickster's chase: after its plain leaps each further leap opens with the key ({@code combat/special/ChaseState}). And it is every special that a
 * press in time still makes a strengthened one ({@code combat/special/Strengthened}).
 * <p>
 * The server decides and tells his own client ({@code combat/special/ChasePayload}), so the ring promises nothing the key would not do.
 * Travels as its place in this list.
 */
public enum FocusCue {
    /** Nothing waits for the key. */
    NONE,
    /** A press of the energy key would open the next part: the Focus holds its price. */
    OPEN,
    /** The key is on and pays it: the special key gives the next leap now, or the special he is in goes on strengthened. */
    TAKEN;

    /**
     * @param waitsForKey   a part of the running special follows with the energy key and not without it
     * @param keyPaysIt     the key is on, and the Focus holds the price
     * @param focusCouldPay with the key on the Focus would hold the price: he has the step for it, and enough
     */
    public static FocusCue of(boolean waitsForKey, boolean keyPaysIt, boolean focusCouldPay) {
        if (!waitsForKey) {
            return NONE;
        }
        return keyPaysIt ? TAKEN : focusCouldPay ? OPEN : NONE;
    }
}
