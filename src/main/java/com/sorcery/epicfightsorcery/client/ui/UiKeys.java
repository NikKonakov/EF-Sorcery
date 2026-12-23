package com.sorcery.epicfightsorcery.client.ui;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The keys of the interface. Players can rebind them under Options > Controls. */
public final class UiKeys {
    /**
     * Opens the screen on which every element of the mod's interface can be moved, sized and
     * hidden. Dragging needs a free mouse cursor, and in play the mouse turns the camera, so a
     * screen has to open first.
     * <p>
     * Default: F7, which vanilla and Epic Fight leave unused (docs/checks.md, section 2).
     * IN_GAME means it only counts while no screen is open. The name still says "move_hud"
     * because options.txt keeps a player's own choice of key under it.
     */
    public static final KeyMapping ARRANGE = new KeyMapping(
            "key.epicfight_sorcery.move_hud",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F7,
            "key.categories.epicfight_sorcery"
    );

    /**
     * Frees the mouse for the buttons on the windows of the test UI, and takes it back
     * ({@link WindowsScreen}).
     * <p>
     * Default: F8, next to F7, and unused like it (docs/checks.md, section 2). It is registered,
     * and asked, only in the development run, the only place where there are such windows.
     */
    public static final KeyMapping WINDOWS = new KeyMapping(
            "key.epicfight_sorcery.windows",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_F8,
            "key.categories.epicfight_sorcery"
    );

    private UiKeys() {
    }
}
