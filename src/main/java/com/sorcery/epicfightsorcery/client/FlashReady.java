package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.ZoneGlide;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import javax.annotation.Nullable;
import net.minecraft.world.entity.player.Player;

/**
 * What the screen of a player with a full gauge says about his Focus: a special is a Black Flash only with its energy, unless it is the answer out of a
 * stance ({@link SpecialMove#waitsForABlow}). The server decides
 * ({@code special/Strengthened.hasEnergyForABlackFlash}); this goes by what it has told.
 */
public final class FlashReady {
    private FlashReady() {}

    /** Is there enough Focus for a Black Flash with this move? @param move null for the last hit of a series */
    public static boolean hasFocusFor(Player player, @Nullable SpecialMove move) {
        return move != null && comesWithoutFocus(player, move) || SpecialCharge.holdsForABlackFlash(SorceryPlayers.view(player), move);
    }

    /** On the run in the Zone the special with Focus is the glide, and the Focus is there ({@link ZoneGlide}): then the screen shows that one in place of the slide. */
    public static boolean isTheZoneGlide(Player player, SpecialMove move) {
        return move == SpecialMove.SLIDE && ZoneGlide.isShown(player) && hasFocusFor(player, move);
    }

    /** There is enough Focus for it, and the energy key is on: a press of the special key now would bring it. */
    static boolean comesNow(Player player, SpecialMove move) {
        return hasFocusFor(player, move) && (comesWithoutFocus(player, move) || player.getData(SorceryAttachments.FOCUS_SIGNS).isKeyOn());
    }

    private static boolean comesWithoutFocus(Player player, SpecialMove move) {
        return move.waitsForABlow() || TestSwitch.FLASH_FOCUS.isChangedIn(player.getData(SorceryAttachments.CLIENT_TEST_PANEL));
    }
}
