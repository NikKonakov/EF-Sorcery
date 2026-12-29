package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.flash.FlashForesight;
import com.sorcery.epicfightsorcery.combat.special.PressDecision;
import com.sorcery.epicfightsorcery.combat.special.PressFacts;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialCharge;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.ZoneForm;
import com.sorcery.epicfightsorcery.combat.special.ZoneMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.dev.testui.TestSwitch;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import java.util.Optional;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * What the screen of a player with a full gauge says about his Focus: a special is a Black Flash only with its energy, unless it is the answer out of a
 * stance ({@link SpecialMove#waitsForABlow}) or a Zone special ({@link #iconInTheZone}). The server decides
 * ({@code combat/special/Strengthened.hasEnergyForABlackFlash}); this goes by what it has told.
 */
public final class FlashReady {
    private FlashReady() {}

    /** Is there enough Focus for a Black Flash with this move? @param move null for the last hit of a series */
    public static boolean hasFocusFor(Player player, @Nullable SpecialMove move) {
        return move == null ? SpecialCharge.holdsForTheLastHit(SorceryPlayers.view(player)) : isABlackFlash(player, move, true);
    }

    /**
     * On the run in the Zone the special without Focus is another one ({@link ZoneMove}): then the screen shows that one in place of the usual
     * one. Empty when it is not, and while a press gives the strengthened special ({@link #isStrengthenedNow}).
     */
    public static Optional<ResourceLocation> iconInTheZone(Player player, SpecialMove move) {
        return ZoneForm.shownNow(player, move).filter(there -> !isStrengthenedNow(player, move)).map(SpecialIcons::of);
    }

    /** The energy key is on and the Focus is enough: a press of the special key now gives the strengthened one. */
    public static boolean isStrengthenedNow(Player player, SpecialMove move) {
        return isKeyOn(player) && PressFacts.beforeItBegins(SorceryPlayers.view(player), move, true, false).comes().isEnergy();
    }

    /** There is enough Focus for it, and the energy key is on, or it needs none: a press of the special key now would bring it. */
    static boolean comesNow(Player player, SpecialMove move) {
        return iconInTheZone(player, move).isPresent() || isABlackFlash(player, move, isKeyOn(player));
    }

    /**
     * With its energy, would this one be a Black Flash? His gauge is full, and still will be when the blow lands ({@link FlashForesight#isPromised}). The frame of
     * the special's slot and the list of his moves ask this one question, so they cannot say two things.
     *
     * @param move null for the last hit of a series
     */
    public static boolean isPromised(PlayerPatch<?> patch, @Nullable SpecialMove move, FightingStyle style) {
        Player player = patch.getOriginal();
        if (isTakenAwayForATest(player, move)) {
            return false;
        }
        // Once he is free again it is a new press that has to be in time.
        List<SpecialHit> running = patch.getEntityState().canUseSkill() ? List.of() : SpecialAnimation.hitsRunning(patch);
        return FlashForesight.isPromised(SorceryPlayers.view(player).flash(), player.level().getGameTime(), move, style, running, SorceryConfig.SPECIAL::lengths);
    }

    /** A tester has switched this special's cell "Black Flash" off (F7, tab Specials): then the gauge waits for another blow. */
    private static boolean isTakenAwayForATest(Player player, @Nullable SpecialMove move) {
        return move != null && SpecialForms.isOff(player, move, SpecialCard.Form.BLACK_FLASH);
    }

    private static boolean isKeyOn(Player player) {
        return player.getData(SorceryAttachments.FOCUS_SIGNS).isKeyOn();
    }

    /** With a gauge that is full until the blow, which {@link #isPromised} asks. The server goes by the same rules ({@link PressDecision}). */
    private static boolean isABlackFlash(Player player, SpecialMove move, boolean keyOn) {
        return !isTakenAwayForATest(player, move) && (TestSwitch.FLASH_FOCUS.isChangedIn(player.getData(SorceryAttachments.CLIENT_TEST_PANEL))
            || PressFacts.beforeItBegins(SorceryPlayers.view(player), move, keyOn, true).comes() == PressDecision.Comes.BLACK_FLASH);
    }
}
