package com.sorcery.epicfightsorcery.client.ui;

import net.minecraft.client.gui.navigation.CommonInputs;

/**
 * A key held down arrives again and again. Enter and Space press the button that has the
 * keyboard's focus, so on a screen of switches they count once until they are let go.
 */
public final class HeldKey {
    private static final int NONE = -1;
    private int held = NONE;

    /** True when this is Enter or Space arriving again without having been let go. */
    public boolean repeats(int keyCode) {
        if (!CommonInputs.selected(keyCode)) {
            return false;
        }
        boolean again = this.held == keyCode;
        this.held = keyCode;
        return again;
    }

    public void released(int keyCode) {
        if (keyCode == this.held) {
            this.held = NONE;
        }
    }
}
