package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.data.SorceryView;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorceryAttachments;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.testui.TestPanel;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import com.sorcery.epicfightsorcery.testui.Testers;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's special out of a run in the Zone (the author, Dec 27): he stops, stamps, charges in a stance, bursts forward off the front leg and glides over the
 * floor. The player steers him meanwhile, and the fist at the end is the next Black Flash: it closes the gap that the one before has opened, and it lengthens the
 * Zone. In the Zone the special with Focus is always this one, also when Focus is pressed a moment after it; when the Black Flash is not ready as the fist lands, it is a
 * heavy blow with the energy of every special. Outside the Zone the key gives the slide or the vanishing sprint.
 * <p>
 * In the stance everything breaks him off, and that is its risk. So the Zone's clock stands meanwhile, but only for a stance that ends in the burst: one that is
 * broken off has cost its time.
 * <p>
 * Server only; how he is drawn, turned and moved is in {@link GlideAnimation} and {@link SpecialPaths#glidesUpTo}, the times in {@link ZoneGlideRules}.
 */
public final class ZoneGlide extends StrengthenedForm {

    /** Testers without this move, and testers whose Zone runs on in the stance. */
    private static final Testers OFF_FOR_TEST = new Testers();
    private static final Testers CLOCK_RUNS_FOR_TEST = new Testers();

    /** Blocks to the enemy's middle at which the blow takes over. In the blow he goes on for as long as it takes to be at him. */
    private static final double STRIKES_FROM = 2.1;
    /** The glide, the blow, and a tick or two for the connection, over the seconds that are set. */
    private static final float SPARE_SECONDS = 0.35F;
    /** The front foot in the stance, seen from him, and how wide the floor breaks under it at the stamp and at the burst. */
    private static final double FOOT_AHEAD = 0.4;
    private static final double STAMP_BREAKS = 1.0;
    private static final double BURST_BREAKS = 1.5;
    /** Seconds of blending out of the first steps of the slide. */
    private static final float TURNS_BLEND = 0.05F;

    private enum Stage { STANDS, GLIDES, STRIKES }

    private Stage stage = Stage.STANDS;
    private boolean stamped;
    private boolean theZoneWaits;
    private int stoodTicks;
    /** The game time at which a late press has made it of the slide. */
    private long turnedAt = Long.MIN_VALUE;

    private ZoneGlide() {}

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean doesTheClockRunForTest(ServerPlayer player) {
        return CLOCK_RUNS_FOR_TEST.has(player);
    }

    public static void toggleClockForTest(ServerPlayer player) {
        CLOCK_RUNS_FOR_TEST.toggle(player);
    }

    /**
     * Would the slide be this one now, if it had Focus? Everywhere in the Zone, so that he can rely on it (the author, playing: "the glide in the Zone does not
     * work", it was the plain slide): the next Black Flash need not be ready yet, it goes on getting ready in the stance. Not when the Zone would be over before
     * the blow.
     */
    static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return !isOffForTest(player) && Zone.lastsFor(player, ZoneGlideRules.ticks(secondsOfTheZone(doesTheClockRunForTest(player))));
    }

    /** The player's own client, for what the screen says: a press on the run with Focus would be this one. */
    public static boolean isShown(Player player) {
        SorceryView view = SorceryPlayers.view(player);
        TestPanel.Snapshot switches = player.getData(SorceryAttachments.CLIENT_TEST_PANEL);
        return view.fightingStyle() == FightingStyle.STEP_IN && !TestSwitch.ZONE_GLIDE.isChangedIn(switches)
            && view.zone().secondsLeft(player.level().getGameTime()) >= secondsOfTheZone(TestSwitch.ZONE_WAITS.isChangedIn(switches));
    }

    /** Both sides. So much of the Zone it needs from the press on. @param clockRuns the Zone does not wait in the stance */
    public static float secondsOfTheZone(boolean clockRuns) {
        Lengths lengths = SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE);
        return (clockRuns ? lengths.windUp() : 0.0F) + lengths.attack() + SPARE_SECONDS;
    }

    /** The form of this special, when it is this one, or can still become it with Focus pressed right after the special key. */
    static Optional<StrengthenedForm> of(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.move == SpecialMove.SLIDE && comes(patch) ? Optional.of(new ZoneGlide()) : Optional.empty();
    }

    @Override
    void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
        if (!on) {
            return;
        }
        clip = SorcerySpecials.ZONE_GLIDE;
        cast.part = SpecialCast.Part.NEW;
        begins(patch.getOriginal());
    }

    private void begins(ServerPlayer player) {
        theZoneWaits = !doesTheClockRunForTest(player);
        if (theZoneWaits) {
            // The burst or the end of the special lets it go on; a little more than the stance, so that a slow tick does not.
            Zone.waits(player, ZoneGlideRules.ticks(SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE).windUp() + 1.0F));
        }
        FightLog.note(player, "In the Zone: a stance and a glide in place of the slide." + (theZoneWaits ? " The Zone waits." : ""));
    }

    /** Two keys are seldom pressed in the same moment. As long as the slide is still a run, the Focus makes the glide of it. */
    @Override
    boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
        return !on && cast.part == SpecialCast.Part.MOVE && timeWhenItComes(player, cast) <= ZoneGlideRules.SLIDE_STILL_RUNS
            && Zone.lastsFor(player, ZoneGlideRules.ticks(secondsOfTheZone(doesTheClockRunForTest(player))));
    }

    @Override
    boolean hasItsOwnTime() {
        return true;
    }

    @Override
    void isPressedLate(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        turnedAt = now(player);
        plays(patch, cast, SorcerySpecials.ZONE_GLIDE, TURNS_BLEND);
        player.setSprinting(false);
        begins(player);
    }

    /** A blow that is no Black Flash, because the next one was not ready yet or the Zone has had all of its own: it carries the energy as every special does. */
    @Override
    boolean isUselessOn(ServerPlayerPatch patch, SpecialCast cast, LivingEntity target) {
        return !BlackFlash.isLandingOn(patch.getOriginal(), target);
    }

    /** Its blow has not come yet. */
    @Override
    boolean hasHit() {
        return false;
    }

    @Override
    void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        // In the tick in which the slide has turned into it, the time is still the one of the slide.
        if (cast.part != SpecialCast.Part.NEW || turnedAt == now(player)) {
            return;
        }
        switch (stage) {
            case STANDS -> {
                stoodTicks++;
                if (!stamped && time >= ZoneGlideRules.STAMPS - 0.001F) {
                    stamped = true;
                    breaksTheFloor(patch, STAMP_BREAKS);
                }
                if (time >= ZoneGlideRules.BURSTS - 0.001F) {
                    stage = Stage.GLIDES;
                    breaksTheFloor(patch, BURST_BREAKS);
                    if (theZoneWaits) {
                        Zone.goesOn(player, 0);
                    }
                }
            }
            case GLIDES -> {
                boolean atHim = SpecialPaths.whoIsAhead(player, patch.getYRot(), STRIKES_FROM).filter(there -> there.blocks() <= STRIKES_FROM).isPresent();
                boolean atTheEnd = time >= ZoneGlideRules.STRIKES_AT_LAST - 0.001F;
                if (atHim || atTheEnd) {
                    stage = Stage.STRIKES;
                    cast.tookOff = player.position();
                    // The blow begins with the last pictures of the glide; from an earlier one the body needs a moment.
                    plays(patch, cast, SorcerySpecials.ZONE_BLOW, atTheEnd ? null : 0.0F);
                    FightLog.note(player, atHim ? "The glide is at somebody: the blow." : "Nobody was in the way of the glide.");
                }
            }
            case STRIKES -> { }
        }
    }

    private static void breaksTheFloor(ServerPlayerPatch patch, double radius) {
        ServerPlayer player = patch.getOriginal();
        Vec3 foot = player.position().add(SpecialPaths.ahead(patch.getYRot()).scale(FOOT_AHEAD));
        FloorWave.crack(player, foot, radius);
    }

    /** Broken off in the stance: the Zone has waited for nothing. */
    @Override
    void isOver(ServerPlayer player, SpecialCast cast) {
        if (stage == Stage.STANDS && theZoneWaits && cast.part == SpecialCast.Part.NEW) {
            theZoneWaits = false;
            Zone.goesOn(player, stoodTicks);
            FightLog.note(player, "The stance was broken off: its time is taken from the Zone.");
        }
    }

    /** In the stance it is his risk. From the burst on nothing stops him. */
    @Override
    Protection protection(ServerPlayerPatch patch, float time) {
        return stage == Stage.STANDS ? Protection.NONE : Protection.CANNOT_BE_BROKEN_OFF;
    }
}
