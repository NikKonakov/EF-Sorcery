package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.special.SpecialCharge;
import com.sorcery.epicfightsorcery.special.SpecialIcons;
import com.sorcery.epicfightsorcery.special.SpecialMove;
import com.sorcery.epicfightsorcery.special.ZoneGlide;
import com.sorcery.epicfightsorcery.special.ZoneShadow;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

/**
 * What the screen of a player with a full gauge says about his Focus: a special is a Black Flash only with its energy, unless it is the answer out of a
 * stance ({@link SpecialMove#waitsForABlow}) or a move of the Zone ({@link #iconInTheZone}). The server decides
 * ({@code special/Strengthened.hasEnergyForABlackFlash}); this goes by what it has told.
 */
public final class FlashReady {
    private FlashReady() {}

    /** Is there enough Focus for a Black Flash with this move? @param move null for the last hit of a series */
    public static boolean hasFocusFor(Player player, @Nullable SpecialMove move) {
        return move != null && comesWithoutFocus(player, move) || SpecialCharge.holdsForABlackFlash(SorceryPlayers.view(player), move);
    }

    /**
     * On the run in the Zone the special without Focus is another one ({@link ZoneGlide}, {@link ZoneShadow}): then the screen shows that one in place of the usual
     * one. Empty when it is not, and while a press gives the strengthened special ({@link #isStrengthenedNow}).
     */
    public static Optional<ResourceLocation> iconInTheZone(Player player, SpecialMove move) {
        ResourceLocation icon = move == SpecialMove.SLIDE && ZoneGlide.isShown(player) ? SpecialIcons.zoneGlide()
            : move == SpecialMove.CHASE_START && ZoneShadow.isShownWithSomebody(player) ? SpecialIcons.zoneShadow() : null;
        return Optional.ofNullable(icon).filter(there -> !isStrengthenedNow(player, move));
    }

    /** The energy key is on and the Focus is enough: a press of the special key now gives the strengthened one. */
    public static boolean isStrengthenedNow(Player player, SpecialMove move) {
        return isKeyOn(player) && SpecialCharge.holdsForABlackFlash(SorceryPlayers.view(player), move);
    }

    /** There is enough Focus for it, and the energy key is on, or it needs none: a press of the special key now would bring it. */
    static boolean comesNow(Player player, SpecialMove move) {
        return iconInTheZone(player, move).isPresent() || hasFocusFor(player, move) && (comesWithoutFocus(player, move) || isKeyOn(player));
    }

    private static boolean isKeyOn(Player player) {
        return player.getData(SorceryAttachments.FOCUS_SIGNS).isKeyOn();
    }

    private static boolean comesWithoutFocus(Player player, SpecialMove move) {
        return move.waitsForABlow() || TestSwitch.FLASH_FOCUS.isChangedIn(player.getData(SorceryAttachments.CLIENT_TEST_PANEL));
    }
}
