package com.sorcery.epicfightsorcery.client.book;

import com.sorcery.epicfightsorcery.client.hud.CeHudLayout;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Your own cursed energy and Focus as they are at this moment, for the fire on the Cursed Energy
 * page: the same values the HUD bars show.
 * <p>
 * They are not in {@code BookState}, because they change many times a second in a fight, and a new
 * {@code BookState} makes the book build its buttons again.
 *
 * @param held     the cursed energy you hold
 * @param capacity the most you can hold; 0 for a moment while a world is joined
 * @param focus    how full the Focus is, 0 to 1
 */
record ClientEnergy(float held, float capacity, float focus) {

    private static final ClientEnergy NONE = new ClientEnergy(0.0F, 0.0F, 0.0F);

    static ClientEnergy now() {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            return NONE;
        }
        SorceryView view = SorceryPlayers.view(player);
        float capacity = SorceryConfig.SPEC.isLoaded() ? SorceryConfig.BALANCE.number(ProfileNumber.CE_CAPACITY) : 0.0F;
        return new ClientEnergy(view.cursedEnergy(), capacity, view.focus());
    }

    /** How full the cursed energy is, 0 to 1. */
    float fullness() {
        return CeHudLayout.fraction(this.held, this.capacity);
    }
}
