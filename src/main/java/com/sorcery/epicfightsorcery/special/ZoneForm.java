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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import yesman.epicfight.api.animation.AnimationManager.AnimationAccessor;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * What a style's special out of a run becomes in the Zone, with Focus: a stance in which he charges for long, and then one blow that is the next Black Flash and so
 * lengthens the Zone. {@link ZoneGlide} is the Brawler's and {@link ZoneShadow} the Trickster's. The same for all of them:
 * <ul>
 *   <li>In the Zone the player can rely on it: the next Black Flash need not be ready yet, it goes on getting ready in the stance. A blow that is none all the same
 *       carries the energy of every special, as a late second impact. Only when the Zone would be over before the blow the ordinary special comes.</li>
 *   <li>Focus pressed a moment after the special key makes it of the ordinary special, as long as that one is still a run.</li>
 *   <li>In the stance everything breaks him off, and that is its risk. So the Zone's clock stands meanwhile, but only for a stance that ends in the blow: one that
 *       is broken off has cost its time.</li>
 * </ul>
 */
public abstract class ZoneForm extends StrengthenedForm {

    /** Testers whose Zone runs on in the stance. */
    private static final Testers CLOCK_RUNS_FOR_TEST = new Testers();
    /** Seconds of blending out of the first steps of the ordinary special. */
    private static final float TURNS_BLEND = 0.05F;

    private final SpecialPhases phases;
    private final float untilTheBlow;
    private final float stillRuns;
    private final AnimationAccessor<? extends ZoneStanceAnimation> stance;

    /** He stands and charges. */
    boolean stands = true;
    private boolean theZoneWaits;
    private int stoodTicks;
    /** The game time at which a late press has made it of the ordinary special. */
    private long turnedAt = Long.MIN_VALUE;

    /**
     * @param untilTheBlow seconds after its attack until the blow has landed, and a tick or two for the connection
     * @param stillRuns    seconds in the clip of the ordinary special until which that one can still turn into this
     */
    ZoneForm(SpecialPhases phases, float untilTheBlow, float stillRuns, AnimationAccessor<? extends ZoneStanceAnimation> stance) {
        this.phases = phases;
        this.untilTheBlow = untilTheBlow;
        this.stillRuns = stillRuns;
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
        if (!on) {
            return;
        }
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

    /** Two keys are seldom pressed in the same moment. As long as the ordinary special is still a run, the Focus makes this one of it. */
    @Override
    boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
        return !on && cast.part == SpecialCast.Part.MOVE && timeWhenItComes(player, cast) <= stillRuns && isInALongEnoughZone(player, phases, untilTheBlow);
    }

    @Override
    final boolean hasItsOwnTime() {
        return true;
    }

    @Override
    final void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        turnedAt = now(player);
        begins(patch, cast);
        plays(patch, cast, stance, TURNS_BLEND);
        player.setSprinting(false);
        theZoneStands(player);
    }

    /** A blow that is no Black Flash, because the next one was not ready yet or the Zone has had all of its own: it carries the energy as every special does. */
    @Override
    final boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        return !BlackFlash.isLandingOn(patch.getOriginal(), target);
    }

    /** Its blow has not come yet. */
    @Override
    final boolean hasHit() {
        return false;
    }

    @Override
    final void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        // In the tick in which the ordinary special has turned into it, the time is still the one of that.
        if (cast.part != SpecialCast.Part.NEW || turnedAt == now(patch.getOriginal())) {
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
