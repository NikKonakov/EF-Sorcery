package com.sorcery.epicfightsorcery.client.testui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The key of the test UI. Players can rebind it under Options > Controls. */
public final class TestUiKeys {
    /**
     * Opens the screen on which the test panel, the two bars and the combat label can be
     * dragged. Dragging needs a free mouse cursor, and in play the mouse turns the camera, so a
     * screen has to open first.
     * <p>
     * Default: F7, which vanilla and Epic Fight leave unused. IN_GAME means it only counts
     * while no screen is open.
     */
    public static final KeyMapping MOVE_HUD = new KeyMapping(
            "key.epicfight_sorcery.move_hud",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F7,
            "key.categories.epicfight_sorcery"
    );

    private TestUiKeys() {
    }
}
