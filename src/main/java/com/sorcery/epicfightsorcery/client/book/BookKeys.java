package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The key that opens the book. Players can rebind it under Options > Controls. */
public final class BookKeys {

    /**
     * Default: B. Epic Fight 21.17.3 uses K, Y, R, G and Left Alt, and vanilla
     * leaves B free. Roadmap step 0.2 should confirm it on the Controls screen.
     * IN_GAME means the key only counts while no screen is open.
     */
    public static final KeyMapping OPEN_BOOK = new KeyMapping(
            "key.epicfight_sorcery.open_book",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_B,
            "key.categories.epicfight_sorcery"
    );

    private BookKeys() {
    }
}
