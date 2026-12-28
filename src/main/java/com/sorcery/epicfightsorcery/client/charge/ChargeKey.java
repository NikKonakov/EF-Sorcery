package com.sorcery.epicfightsorcery.client.charge;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import org.lwjgl.glfw.GLFW;

/** The key a Sorcerer holds to charge the Focus. Players can rebind it under Options > Controls. */
public final class ChargeKey {

    /**
     * Default: mouse button 4, the side button under the thumb that browsers use for "back".
     * The author moved it there from Z after playing: a charge has to be held while the other
     * fingers move and attack. docs/agents/checks.md (section 2) found the button free in vanilla,
     * Epic Fight and the addons it lists. Vanilla's Controls screen calls it "Button 4".
     * <p>
     * It is a plain key mapping and not Epic Fight's own key type, so it also works outside
     * battle mode. IN_GAME means it only counts while no screen is open.
     */
    public static final KeyMapping CHARGE = new KeyMapping(
            "key.epicfight_sorcery.charge",
            KeyConflictContext.IN_GAME,
            InputConstants.Type.MOUSE,
            GLFW.GLFW_MOUSE_BUTTON_4,
            "key.categories.epicfight_sorcery"
    );

    private ChargeKey() {
    }
}
