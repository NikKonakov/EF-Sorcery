package com.sorcery.epicfightsorcery.client.book;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The key that opens the book. Players can rebind it under Options > Controls. */
public final class BookKeys {

    /**
     * Default: H. Epic Fight 21.17.3 uses K, Y, R, G and Left Alt, and vanilla
     * leaves H free. The first default was B; the author changed it on Dec 20,
     * after playing, because Minecraft toggles its narrator on Ctrl+B and Left
     * Ctrl is the sprint key, so the book opened while sprinting switched the
     * narrator on (docs/checks.md, section 2).
     * IN_GAME means the key only counts while no screen is open.
     */
    public static final KeyMapping OPEN_BOOK = new KeyMapping(
            "key.epicfight_sorcery.open_book",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_H,
            "key.categories.epicfight_sorcery"
    );

    private BookKeys() {
    }
}
