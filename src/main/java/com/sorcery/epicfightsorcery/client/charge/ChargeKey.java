package com.sorcery.epicfightsorcery.client.charge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** The key a Sorcerer holds to charge the Buffer. Players can rebind it under Options > Controls. */
public final class ChargeKey {

    /**
     * Default: Z, the key docs/checks.md (section 2) found free in vanilla, Epic Fight and the
     * addons it lists. It is a plain key mapping and not Epic Fight's own key type, so it also
     * works outside battle mode. IN_GAME means the key only counts while no screen is open.
     */
    public static final KeyMapping CHARGE = new KeyMapping(
            "key.epicfight_sorcery.charge",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_Z,
            "key.categories.epicfight_sorcery"
    );

    private ChargeKey() {
    }
}
