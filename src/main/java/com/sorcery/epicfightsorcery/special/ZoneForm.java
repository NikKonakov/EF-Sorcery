package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import com.sorcery.epicfightsorcery.testui.Testers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a style's ordinary special out of a run becomes in the Zone: a stance in which he charges for long, and then one blow that is the next Black Flash and so
 * lengthens the Zone. {@link ZoneGlide} is the Brawler's and {@link ZoneShadow} the Trickster's. The same for all of them:
 * <ul>
 *   <li>It asks for no Focus and takes none (the author, playing: "it works when the attack is not strengthened"). With Focus the key gives the strengthened special
 *       that it gives everywhere. So unlike every other special its blow is a Black Flash without Focus too, when the next one is ready.</li>
 *   <li>In the Zone the player can rely on it: the next Black Flash need not be ready yet, it goes on getting ready in the stance. A blow that is none all the same
 *       is an ordinary one. Only when the Zone would be over before the blow the special of outside the Zone comes.</li>
 *   <li>In the stance everything breaks him off, and that is its risk. So the Zone's clock stands meanwhile, but only for a stance that ends in the blow: one that
 *       is broken off has cost its time.</li>
 * </ul>
 */
public abstract class ZoneForm extends StrengthenedForm {

    /** Testers whose Zone runs on in the stance. */
    private static final Testers CLOCK_RUNS_FOR_TEST = new Testers();

    private final SpecialPhases phases;
    private final float untilTheBlow;
    private final AnimationAccessor<? extends ZoneStanceAnimation> stance;

    /** He stands and charges. */
    boolean stands = true;
    private boolean theZoneWaits;
    private int stoodTicks;

    /**
     * @param untilTheBlow seconds after its attack until the blow has landed, and a tick or two for the connection
     */
    ZoneForm(SpecialPhases phases, float untilTheBlow, AnimationAccessor<? extends ZoneStanceAnimation> stance) {
        this.phases = phases;
        this.untilTheBlow = untilTheBlow;
        this.stance = stance;
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean doesTheClockRunForTest(ServerPlayer player) {
        return CLOCK_RUNS_FOR_TEST.has(player);
    }

    public static void toggleClockForTest(ServerPlayer player) {
        CLOCK_RUNS_FOR_TEST.toggle(player);
    }

    /** So much of the Zone it needs from the press on. @param clockRuns the Zone does not wait in the stance */
    static float secondsOfTheZone(SpecialPhases phases, float untilTheBlow, boolean clockRuns) {
        Lengths lengths = SorceryConfig.SPECIAL.lengths(phases);
        return (clockRuns ? lengths.windUp() : 0.0F) + lengths.attack() + untilTheBlow;
    }

    /** Server. Does the Zone last until its blow? */
    static boolean isInALongEnoughZone(ServerPlayer player, SpecialPhases phases, float untilTheBlow) {
        return Zone.lastsFor(player, ticks(secondsOfTheZone(phases, untilTheBlow, doesTheClockRunForTest(player))));
    }

    /** The same as the player's own client knows it, for what the screen says. */
    static boolean isShown(Player player, FightingStyle style, TestSwitch move, SpecialPhases phases, float untilTheBlow) {
        SorceryView view = SorceryPlayers.view(player);
        TestPanel.Snapshot switches = player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
        return view.fightingStyle() == style && !move.isChangedIn(switches)
            && view.zone().secondsLeft(player.level().getGameTime()) >= secondsOfTheZone(phases, untilTheBlow, TestSwitch.ZONE_WAITS.isChangedIn(switches));
    }

    private static int ticks(float seconds) {
        return (int) Math.ceil(seconds * 20.0F - 0.001F);
    }

    /** For the fight log: what comes, and in place of what. */
    abstract String words();

    /** The stance begins in this tick, its clip is chosen and not sent yet. */
    void begins(ServerPlayerPatch patch, SpecialCast cast) {}

    @Override
    final void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
        clip = stance;
        cast.part = SpecialCast.Part.NEW;
        begins(patch, cast);
        theZoneStands(patch.getOriginal());
    }

    private void theZoneStands(ServerPlayer player) {
        theZoneWaits = !doesTheClockRunForTest(player);
        if (theZoneWaits) {
            // The blow or the end of the special lets it go on; a little more than the stance, so that a slow tick does not.
            Zone.waits(player, ticks(SorceryConfig.SPECIAL.lengths(phases).windUp() + 1.0F));
        }
        FightLog.note(player, "In the Zone: " + words() + "." + (theZoneWaits ? " The Zone waits." : ""));
    }

    @Override
    final boolean isABlackFlashWithoutFocus() {
        return true;
    }

    /** Its blow has not come yet. */
    @Override
    final boolean hasHit() {
        return false;
    }

    @Override
    final void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        if (cast.part != SpecialCast.Part.NEW) {
            return;
        }
        if (stands) {
            stoodTicks++;
        }
        goesOn(patch, cast, time);
    }

    /** Every tick of it. */
    abstract void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time);

    /** He has stood: from here on the Zone's clock runs again, and it has cost him nothing. */
    final void hasStood(ServerPlayer player) {
        stands = false;
        if (theZoneWaits) {
            theZoneWaits = false;
            Zone.goesOn(player, 0);
        }
    }

    /** Broken off in the stance: the Zone has waited for nothing. */
    @Override
    final void isOver(ServerPlayer player, SpecialCast cast) {
        if (stands && theZoneWaits && cast.part == SpecialCast.Part.NEW) {
            theZoneWaits = false;
            Zone.goesOn(player, stoodTicks);
            FightLog.note(player, "The stance was broken off: its time is taken from the Zone.");
        }
    }

    /** In the stance it is his risk. From then on nothing stops him. */
    @Override
    final Protection protection(ServerPlayerPatch patch, float time) {
        return stands ? Protection.NONE : Protection.CANNOT_BE_BROKEN_OFF;
    }
}
