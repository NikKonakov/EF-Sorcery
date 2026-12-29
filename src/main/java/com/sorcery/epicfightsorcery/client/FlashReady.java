package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.combat.flash.FlashForesight;
import com.sorcery.epicfightsorcery.combat.special.PressDecision;
import com.sorcery.epicfightsorcery.combat.special.PressFacts;
import com.sorcery.epicfightsorcery.combat.special.SpecialAnimation;
import com.sorcery.epicfightsorcery.combat.special.SpecialCard;
import com.sorcery.epicfightsorcery.combat.special.SpecialForms;
import com.sorcery.epicfightsorcery.combat.special.SpecialHit;
import com.sorcery.epicfightsorcery.combat.special.SpecialIcons;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.ZoneForm;
import com.sorcery.epicfightsorcery.combat.special.ZoneMove;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.util.List;
import java.util.Optional;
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

    /** With the energy key on, would this special be a Black Flash at this moment? The stamps of the slot ask ({@link SealStamps}). */
    static boolean isReady(PlayerPatch<?> patch, SealStamps.Way way, FightingStyle style) {
        Player player = patch.getOriginal();
        return way.zone().isPresent() ? iconInTheZone(player, way.move()).isPresent() && isLocked(player)
            : isABlackFlash(player, way.move(), true) && isPromised(patch, way.move(), style);
    }

    /** Would a press of the special key be one now? The energy key is on or this one needs none, and his gauge is still full when the blow lands. */
    static boolean comesNow(PlayerPatch<?> patch, SpecialMove move, FightingStyle style) {
        Player player = patch.getOriginal();
        // A Zone special comes only when the Zone lasts until its blow, and the gauge stays full for as long as the Zone lasts.
        return iconInTheZone(player, move).isPresent() ? isLocked(player) : isABlackFlash(player, move, isKeyOn(player)) && isPromised(patch, move, style);
    }

    private static boolean isLocked(Player player) {
        return SorceryPlayers.view(player).flash().isLocked(player.level().getGameTime());
    }

    /** Is the whole price on its card there, and not only the one cell of a late second impact? For the beads of its price. */
    static boolean hasFocusFor(Player player, SpecialMove move) {
        PressDecision.Comes comes = comesWithTheKeyOn(player, move);
        return comes.isEnergy() && (comes != PressDecision.Comes.A_LATE_IMPACT || !SpecialCard.of(move).turnsWithFocus());
    }

    private static PressDecision.Comes comesWithTheKeyOn(Player player, SpecialMove move) {
        return PressFacts.beforeItBegins(SorceryPlayers.view(player), move, true, false).comes();
    }

    /**
     * On the run in the Zone the special without Focus is another one ({@link ZoneMove}): then the screen shows that one in place of the usual
     * one. Empty when it is not, and while a press gives the special of everywhere with energy, be it only its late second impact.
     */
    public static Optional<ResourceLocation> iconInTheZone(Player player, SpecialMove move) {
        return ZoneForm.shownNow(player, move).filter(there -> !isKeyOn(player) || !comesWithTheKeyOn(player, move).isEnergy()).map(SpecialIcons::of);
    }

    /** The energy key is on and the Focus is enough: a press of the special key now gives the strengthened one. */
    public static boolean isStrengthenedNow(Player player, SpecialMove move) {
        return isKeyOn(player) && hasFocusFor(player, move);
    }

    /**
     * With its energy, would this one be a Black Flash? His gauge is full, and still will be when the blow lands ({@link FlashForesight#isPromised}). The glow of
     * the slot and its stamps ask this one question, so they cannot say two things.
     */
    private static boolean isPromised(PlayerPatch<?> patch, SpecialMove move, FightingStyle style) {
        Player player = patch.getOriginal();
        if (isTakenAwayForATest(player, move)) {
            return false;
        }
        // Once he is free again it is a new press that has to be in time.
        List<SpecialHit> running = patch.getEntityState().canUseSkill() ? List.of() : SpecialAnimation.hitsRunning(patch);
        return FlashForesight.isPromised(SorceryPlayers.view(player).flash(), player.level().getGameTime(), move, style, running, SorceryConfig.SPECIAL::lengths);
    }

    /** A tester has switched this special's cell "Black Flash" off (F7, tab Specials): then the gauge waits for another blow. */
    private static boolean isTakenAwayForATest(Player player, SpecialMove move) {
        return SpecialForms.isOff(player, move, SpecialCard.Form.BLACK_FLASH);
    }

    private static boolean isKeyOn(Player player) {
        return player.getData(SorceryAttachments.FOCUS_SIGNS).isKeyOn();
    }

    /** With a gauge that is full until the blow, which {@link #isPromised} asks. The server goes by the same rules ({@link PressDecision}). */
    private static boolean isABlackFlash(Player player, SpecialMove move, boolean keyOn) {
        return !isTakenAwayForATest(player, move) && PressFacts.beforeItBegins(SorceryPlayers.view(player), move, keyOn, true).comes() == PressDecision.Comes.BLACK_FLASH;
    }
}
