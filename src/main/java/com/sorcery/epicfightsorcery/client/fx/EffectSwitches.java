package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;

/**
 * The switches of the effects on the tab "Effects" of the test menu, one for each group. They stand apart from the effects
 * because the menu makes its buttons before the game can load a class that draws.
 */
public final class EffectSwitches {
    private EffectSwitches() {}

    public static final ClientSwitch HITS = ClientSwitch.of("hits", "Hits", "The picture of a blow in the shape and the colour of its style, blue with Focus");
}
