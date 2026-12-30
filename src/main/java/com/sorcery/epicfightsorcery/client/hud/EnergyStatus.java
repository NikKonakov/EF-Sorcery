package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.ui.ArrangeScreen;
import com.sorcery.epicfightsorcery.combat.divergent.DivergentFistRules;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import com.sorcery.epicfightsorcery.energy.focus.CeModel;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import com.sorcery.epicfightsorcery.energy.focus.FocusSigns;
import com.sorcery.epicfightsorcery.energy.vow.StillCore;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import java.lang.ref.WeakReference;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * Everything a look of the energy display can show, read once for a frame. A look draws from
 * this and asks the game nothing itself, so all looks tell the same story.
 *
 * @param energy   the cursed energy the player holds
 * @param capacity how much fits; 0 for the moment in which a world is joined and its config is not there yet
 * @param reserve  the level cursed energy creeps back to out of combat
 * @param focus    the Focus, 0 to 1
 * @param blows    what a blow takes from the Focus and what it does with it
 * @param motion   whether the Focus is growing or was just spent; it counts as growing a little longer
 *                 after a doubled gain
 * @param press    whether the Focus is activated, the energy key was just pressed in vain, or a second impact is on its way
 * @param millis   the time, for everything that moves
 * @param calm     the player turned lightning flashes off: no white flash of a blow and no glint on a full Focus
 * @param awake    the player is in Epic Fight's battle mode, or has F7 open: a look that
 *                 rests outside a fight shows itself now
 * @param growth   how far the player has come: the frames show it
 * @param flow     where the energy ends, and whether a piece of it came, went or filled the pool just now
 * @param effort   how fast energy is spent, 0 to 1, falling back to 0 within a moment: the height of the fire
 */
public record EnergyStatus(float energy, float capacity, float reserve, float focus, FocusBlows blows,
                           EnergyMotion.Now motion, FocusPress.Now press, long millis, boolean calm, boolean awake,
                           Growth growth, EnergyFlow.Now flow, float effort) {

    private static final EnergyMotion MOTION = new EnergyMotion();
    private static final FocusPress PRESS = new FocusPress();
    private static final EnergyFlow FLOW = new EnergyFlow();
    private static final BlowEffort EFFORT = new BlowEffort();
    private static final Growth.News STYLE = new Growth.News();
    private static final Growth.News ENERGY = new Growth.News();
    /** Whose Focus {@link #MOTION} has seen. After a respawn or in another world it is a new object. */
    private static WeakReference<LocalPlayer> seen = new WeakReference<>(null);

    /** The state of the player at this computer. */
    public static EnergyStatus now() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        SorceryView view = SorceryPlayers.view(player);
        // A server config has no values for a moment while a world is joined.
        boolean configReady = SorceryConfig.SPEC.isLoaded();
        long millis = Util.getMillis();
        if (seen.get() != player) {
            seen = new WeakReference<>(player);
            // The dead player's full Focus and the new one's empty one are not a blow.
            MOTION.forget();
            PRESS.forget();
            FLOW.forget();
            EFFORT.forget();
            STYLE.forget();
            ENERGY.forget();
        }
        // What only the server knows: is the energy key on for what he does now or next, was the last gain a doubled one.
        FocusSigns signs = player.getData(SorceryAttachments.FOCUS_SIGNS);
        FocusBlows blows = configReady ? blows(player, view) : FocusBlows.NONE;
        EnergyMotion.Now motion = MOTION.update(view.focus(), millis);
        float pool = CeHudLayout.fraction(view.cursedEnergy(), configReady ? SorceryConfig.BALANCE.number(ProfileNumber.CE_CAPACITY) : 0.0F);
        float effort = EFFORT.update(motion, view.focus(), pool, millis);
        if (signs.isDoubledNews(millis)) {
            // A doubled piece flashes longer than a plain one: the display stays bright as while the Focus grows.
            motion = new EnergyMotion.Now(true, motion.flash(), motion.spentUpTo(), motion.fading());
        }
        return new EnergyStatus(
            view.cursedEnergy(),
            configReady ? SorceryConfig.BALANCE.number(ProfileNumber.CE_CAPACITY) : 0.0F,
            configReady ? CeModel.shareOf(StillCore.reserveShare(player), SorceryConfig.ceTuning()) : 0.0F,
            view.focus(),
            blows,
            motion,
            press(signs, PRESS.update(signs.isKeyOn(), blows.ready() > 0, motion.flash(), secondImpactSeconds(player, configReady), millis), millis),
            millis,
            minecraft.options.hideLightningFlash().get(),
            minecraft.screen instanceof ArrangeScreen || inBattleMode(player),
            new Growth(STYLE.update(Growth.stylePlace(view.styleStep()), millis), ENERGY.update(energyPlace(view), millis)),
            FLOW.update(pool, millis),
            effort);
    }

    private static FocusPress.Now press(FocusSigns signs, FocusPress.Now press, long millis) {
        return FocusCueSign.TOO_LITTLE.isOn() ? press.with(signs, millis) : press;
    }

    private static int energyPlace(SorceryView view) {
        return view.progress().map(progress -> Growth.energyPlace(progress.ceSteps())).orElse(Growth.News.UNKNOWN);
    }

    private static boolean inBattleMode(LocalPlayer player) {
        PlayerPatch<?> patch = EpicFightCapabilities.getEntityPatch(player, PlayerPatch.class);
        return patch != null && patch.isEpicFightMode();
    }

    /** How long after a punch its second impact lands; 0 with a weapon, which has none. */
    private static float secondImpactSeconds(LocalPlayer player, boolean configReady) {
        return configReady && FocusCharge.carrierOf(player.getMainHandItem()) == CeModel.Carrier.FIST
            ? SorceryConfig.divergentTuning().delaySeconds() : 0.0F;
    }

    private static FocusBlows blows(LocalPlayer player, SorceryView view) {
        float strength = CeModel.armorStrength(player.getArmorValue(), SorceryConfig.ceTuning());
        CeModel.Carrier carrier = FocusCharge.carrierOf(player.getMainHandItem());
        if (carrier != CeModel.Carrier.FIST) {
            return FocusBlows.ofWeapon(view.styleStep(), view.focus(), strength, carrier,
                SorceryConfig.ceTuning(), SorceryConfig.weaponTuning(), SorceryConfig.divergentTuning());
        }
        // In the Zone an ordinary attack with energy is free, so one is always ready.
        float counts = view.inZone() && SorceryConfig.FLASH.strengthenedFree.get()
            ? Math.max(view.focus(), DivergentFistRules.focusNeeded(view.styleStep(), SorceryConfig.divergentTuning())) : view.focus();
        return FocusBlows.ofFists(view.styleStep(), counts, strength,
            SorceryConfig.styleModifiers(view.fightingStyle()), SorceryConfig.divergentTuning());
    }

    /** The Focus is completely full. */
    public boolean isFull() {
        return this.focus >= 1.0F;
    }

    /** A blow is ready. */
    public boolean isReady() {
        return this.blows.ready() > 0;
    }

    /** The energy key is on and the next blow gets energy. */
    public boolean isArmed() {
        return this.press.armed() >= 0.0F;
    }

    /** The piece of the Focus the next blow will take, for the golden line; null while the next blow is a plain one. */
    public FocusBlows.Share golden() {
        return this.isArmed() ? this.blows.next() : null;
    }

    /** The piece of the Focus that a refused press, or a part of a special that did not come, is short of; null while there is nothing to tell. */
    public FocusBlows.Share missing() {
        float needed = this.press.needed() > 0.0F ? this.press.needed() : this.blows.firesFrom();
        return this.press.refused() >= 0.0F && this.focus < needed ? new FocusBlows.Share(this.focus, needed) : null;
    }

    /** How full the pool is, 0 to 1. */
    public float energyShare() {
        return CeHudLayout.fraction(this.energy, this.capacity);
    }

    /** The pool is full, or the config holds less than there is. */
    public boolean isPoolFull() {
        return this.energyShare() >= 1.0F;
    }

    /** Seconds, starting again every hour so that a float stays exact enough to move smoothly. */
    public float seconds() {
        return this.millis % 3_600_000L / 1000.0F;
    }
}
