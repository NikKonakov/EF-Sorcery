package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;

/**
 * The switches of the effects on the tab "Effects" of the test menu, one for each group. They stand apart from the effects
 * because the menu makes its buttons before the game can load a class that draws.
 */
public final class EffectSwitches {
    private EffectSwitches() {}

    public static final ClientSwitch HITS = ClientSwitch.of("hits", "Hits", "The picture of a blow in the shape and the colour of its style, blue with Focus");
    public static final ClientSwitch FIRE = ClientSwitch.of("fire", "Fire", "Blue fire on the fists while the next blow carries Focus, and on the hand or foot that strikes; a special with Focus has a violet heart");
    public static final ClientSwitch AURA = ClientSwitch.of("aura", "Aura", "What cursed energy does round the body: blocks lift off while he takes his stance and run into his fists");
}
