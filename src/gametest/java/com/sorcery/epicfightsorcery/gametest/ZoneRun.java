package com.sorcery.epicfightsorcery.gametest;

import static com.sorcery.epicfightsorcery.gametest.SpecialMoveGameTests.plays;

import com.sorcery.epicfightsorcery.combat.flash.FlashGauge;
import com.sorcery.epicfightsorcery.combat.flash.FlashMove;
import com.sorcery.epicfightsorcery.combat.flash.Zone;
import com.sorcery.epicfightsorcery.combat.special.SpecialRules;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.gametest.framework.GameTestHelper;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.api.animation.types.ActionAnimation;
import yesman.epicfight.gameasset.Animations;

/** One press of the special key at the end of a run in the Zone, and what came of it: for the tests of the moves that the Zone makes of it ({@code combat/special/ZoneForm}). */
abstract class ZoneRun {
    static final int NEVER = -1;
    /** Blocks over the floor at the end of a jump on the run: he runs all the same. */
    private static final double HOP = 0.3;

    final FormFight fight;
    private final SpecialMoveGameTests.Traveller traveller = new SpecialMoveGameTests.Traveller();
    private final List<? extends AnimationAccessor<? extends ActionAnimation>> clips;
    /** The energy key is down before the special and stays down. */
    boolean withFocus;
    /** The tick after the special in which it is tapped; 0 = never. */
    int focusAt;
    boolean outOfAHop;
    int zoneAtThePress;
    int zoneAtTheEnd;
    int flashes;

    /** @param clips those that move him */
    ZoneRun(GameTestHelper helper, String name, FightingStyle style, List<? extends AnimationAccessor<? extends ActionAnimation>> clips) {
        this.clips = clips;
        fight = new FormFight(helper, name, style).withAFullGauge();
        // The stand-in is the same in every round, and the one before has left him in its clip.
        fight.patch.playAnimationInstantly(Animations.EMPTY_ANIMATION);
        fight.player.setYRot(0.0F);
        fight.patch.setModelYRot(0.0F, false);
        fight.patch.preTick();
        Zone.clear(fight.player);
    }

    int zone() {
        return SorceryPlayers.get(fight.player).getZoneTicksLeft();
    }

    void inTheZone() {
        Zone.flashLanded(fight.player, Optional.of(FlashMove.FINAL_BLOW), 0.0F);
        for (int tick = 0; tick < 5 && !Zone.isIn(fight.player); tick++) {
            Zone.tick(fight.player);
        }
    }

    /** Until no further Black Flash comes before it has ended. */
    void fillsTheZone() {
        for (int more = 0; more < 10 && !Zone.isFull(fight.player); more++) {
            Zone.flashLanded(fight.player, Optional.of(FlashMove.FINAL_BLOW), 0.0F);
        }
        fight.helper.assertTrue(Zone.isFull(fight.player), "ten Black Flashes did not fill the Zone");
    }

    void runs() {
        fight.player.setSprinting(true);
        for (int tick = 0; tick <= SpecialRules.SPRINT_TICKS; tick++) {
            fight.patch.preTick();
            fight.patch.preTickServer();
        }
    }

    /** Is this one playing, and not only blended into? */
    final boolean isIn(AnimationAccessor<? extends ActionAnimation> clip) {
        return plays(fight.patch, clip) && !fight.patch.getAnimator().getPlayerFor(null).getAnimation().get().isLinkAnimation();
    }

    /** Seconds in the clip that plays. */
    final float time() {
        return fight.patch.getAnimator().getPlayerFor(null).getElapsedTime();
    }

    /** After everything of a tick: what the test wants to know. */
    abstract void sees(int tick);

    /** @param eachTick what else happens, after everything of this tick */
    void presses(int ticks, Runnable eachTick) {
        if (withFocus) {
            FocusCharge.setKeyHeld(fight.player, true);
        } else {
            TestPlayers.letTheEnergyKeyGo(fight.player);
        }
        zoneAtThePress = zone();
        if (outOfAHop) {
            fight.player.setPos(fight.player.position().add(0.0, HOP, 0.0));
            fight.player.setOnGround(false);
        }
        ChaseGameTests.press(fight.patch);
        fight.goesOn(ticks, tick -> {
            if (tick == focusAt) {
                FocusCharge.setKeyHeld(fight.player, true);
            } else if (focusAt != 0 && tick == focusAt + 1) {
                FocusCharge.setKeyHeld(fight.player, false);
            }
            clips.stream().filter(clip -> plays(fight.patch, clip)).findFirst().ifPresent(clip -> traveller.go(fight.patch, clip.get()));
            Zone.tick(fight.player);
            FlashGauge.tick(fight.player);
            sees(tick);
            flashes = Math.max(flashes, Zone.flashes(fight.player));
            eachTick.run();
        });
        zoneAtTheEnd = zone();
    }

    /** @param seen by the test itself */
    final void ends(String what, String seen, boolean right, List<String> wrong) {
        String all = String.format(Locale.ROOT, "%s: %s; Zone %d at the press, %d at the end; %d flashes; stands %s from the start", what, seen, zoneAtThePress, zoneAtTheEnd, flashes,
            fight.player.position().subtract(SpecialMoveGameTests.RUNWAY));
        Zone.clear(fight.player);
        fight.isOver(all, right, wrong);
    }
}
