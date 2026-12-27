package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.fist.PhaseClock.Lengths;
import com.sorcery.epicfightsorcery.flash.FlashGauge;
import com.sorcery.epicfightsorcery.flash.Zone;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.testui.Testers;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's special out of a run in the Zone (the author, Dec 27): he stops, stamps, charges in a stance, bursts forward off the front leg and glides over the
 * floor. The player steers him meanwhile, and the fist at the end is the next Black Flash: it closes the gap that the one before has opened, and it lengthens the
 * Zone. It is there only while that Black Flash is ready and the special has Focus. At any other time the key gives the slide or the vanishing sprint.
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

    private enum Stage { STANDS, GLIDES, STRIKES }

    private Stage stage = Stage.STANDS;
    private boolean stamped;
    private boolean theZoneWaits;
    private int stoodTicks;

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

    /** Would the slide be this one now, if it had Focus? Not when the Zone would be over before its blow. */
    static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        if (isOffForTest(player) || !player.onGround() || !Zone.isIn(player)) {
            return false;
        }
        Lengths lengths = SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE);
        float runs = (doesTheClockRunForTest(player) ? lengths.windUp() : 0.0F) + lengths.attack() + SPARE_SECONDS;
        return Zone.lastsFor(player, ZoneGlideRules.ticks(runs)) && BlackFlash.staysReadyFor(player, ZoneGlideRules.ticks(lengths.windUp() + lengths.attack() + SPARE_SECONDS));
    }

    /** The form of this special, when it is this one. */
    static Optional<StrengthenedForm> of(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.move == SpecialMove.SLIDE && Strengthened.hasEnergyForABlackFlash(patch.getOriginal(), cast) && comes(patch) ? Optional.of(new ZoneGlide()) : Optional.empty();
    }

    @Override
    void takesOver(ServerPlayerPatch patch, SpecialCast cast) {
        ServerPlayer player = patch.getOriginal();
        clip = SorcerySpecials.ZONE_GLIDE;
        cast.part = SpecialCast.Part.NEW;
        theZoneWaits = !doesTheClockRunForTest(player);
        if (theZoneWaits) {
            // The burst or the end of the special lets it go on; a little more than the stance, so that a slow tick does not.
            Zone.waits(player, ZoneGlideRules.ticks(SorceryConfig.SPECIAL.lengths(SpecialPhases.ZONE_GLIDE).windUp() + 1.0F));
        }
        FightLog.note(player, "In the Zone, and the next Black Flash is ready: a stance and a glide in place of the slide." + (theZoneWaits ? " The Zone waits." : ""));
    }

    /** It looks different from the first picture on. */
    @Override
    boolean isInTime(ServerPlayer player, SpecialCast cast, boolean beforeTheLastBlow) {
        return false;
    }

    /** Its blow has not come yet. */
    @Override
    boolean hasHit() {
        return false;
    }

    @Override
    void tick(ServerPlayerPatch patch, SpecialCast cast, float time) {
        if (cast.part != SpecialCast.Part.NEW) {
            return;
        }
        ServerPlayer player = patch.getOriginal();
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
