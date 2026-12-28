package com.sorcery.epicfightsorcery.special;

import com.sorcery.epicfightsorcery.combat.FloorWave;
import com.sorcery.epicfightsorcery.data.FightingStyle;
import com.sorcery.epicfightsorcery.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import com.sorcery.epicfightsorcery.testui.TestSwitch;
import com.sorcery.epicfightsorcery.testui.Testers;
import java.util.Optional;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's special out of a run in the Zone (the author, Dec 27): he stops, stamps, charges in a stance, bursts forward off the front leg and glides over the
 * floor. The player steers him meanwhile, and the fist at the end is the next Black Flash: it closes the gap that the one before has opened. Without Focus, and
 * outside the Zone, the key gives the slide or the vanishing sprint. What it shares with the other moves of the Zone is in {@link ZoneForm}.
 * <p>
 * Server only; how he is drawn, turned and moved is in {@link GlideAnimation} and {@link SpecialPaths#glidesUpTo}, the times in {@link ZoneGlideRules}.
 */
public final class ZoneGlide extends ZoneForm {

    /** Testers without this move. */
    private static final Testers OFF_FOR_TEST = new Testers();

    /** Blocks to the enemy's middle at which the blow takes over. In the blow he goes on for as long as it takes to be at him. */
    private static final double STRIKES_FROM = 2.1;
    private static final float UNTIL_THE_BLOW = 0.35F;
    /** The front foot in the stance, seen from him, and how wide the floor breaks under it at the stamp and at the burst. */
    private static final double FOOT_AHEAD = 0.4;
    private static final double STAMP_BREAKS = 1.0;
    private static final double BURST_BREAKS = 1.5;

    private boolean stamped;
    private boolean strikes;

    private ZoneGlide() {
        super(SpecialPhases.ZONE_GLIDE, UNTIL_THE_BLOW, ZoneGlideRules.SLIDE_STILL_RUNS, SorcerySpecials.ZONE_GLIDE);
    }

    /** For {@code testui/TestSwitch}. */
    public static boolean isOffForTest(ServerPlayer player) {
        return OFF_FOR_TEST.has(player);
    }

    public static void toggleForTest(ServerPlayer player) {
        OFF_FOR_TEST.toggle(player);
    }

    /** Would the slide be this one now, if it had Focus? Everywhere in the Zone (the author, playing: "the glide in the Zone does not work", it was the plain slide). */
    static boolean comes(ServerPlayerPatch patch) {
        ServerPlayer player = patch.getOriginal();
        return !isOffForTest(player) && isInALongEnoughZone(player, SpecialPhases.ZONE_GLIDE, UNTIL_THE_BLOW);
    }

    /** The player's own client, for what the screen says: a press on the run with Focus would be this one. */
    public static boolean isShown(Player player) {
        return isShown(player, FightingStyle.STEP_IN, TestSwitch.ZONE_GLIDE, SpecialPhases.ZONE_GLIDE, UNTIL_THE_BLOW);
    }

    /** The form of this special, when it is this one, or can still become it with Focus pressed right after the special key. */
    static Optional<StrengthenedForm> of(ServerPlayerPatch patch, SpecialCast cast) {
        return cast.move == SpecialMove.SLIDE && comes(patch) ? Optional.of(new ZoneGlide()) : Optional.empty();
    }

    @Override
    String words() {
        return "a stance and a glide in place of the slide";
    }

    @Override
    void goesOn(ServerPlayerPatch patch, SpecialCast cast, float time) {
        ServerPlayer player = patch.getOriginal();
        if (stands) {
            if (!stamped && time >= ZoneGlideRules.STAMPS - 0.001F) {
                stamped = true;
                breaksTheFloor(patch, STAMP_BREAKS);
            }
            if (time >= ZoneGlideRules.BURSTS - 0.001F) {
                breaksTheFloor(patch, BURST_BREAKS);
                hasStood(player);
            }
        } else if (!strikes) {
            boolean atHim = SpecialPaths.whoIsAhead(player, patch.getYRot(), STRIKES_FROM).filter(there -> there.blocks() <= STRIKES_FROM).isPresent();
            boolean atTheEnd = time >= ZoneGlideRules.STRIKES_AT_LAST - 0.001F;
            if (atHim || atTheEnd) {
                strikes = true;
                cast.tookOff = player.position();
                // The blow begins with the last pictures of the glide; from an earlier one the body needs a moment.
                plays(patch, cast, SorcerySpecials.ZONE_BLOW, atTheEnd ? null : 0.0F);
                FightLog.note(player, atHim ? "The glide is at somebody: the blow." : "Nobody was in the way of the glide.");
            }
        }
    }

    private static void breaksTheFloor(ServerPlayerPatch patch, double radius) {
        ServerPlayer player = patch.getOriginal();
        Vec3 foot = player.position().add(SpecialPaths.ahead(patch.getYRot()).scale(FOOT_AHEAD));
        FloorWave.crack(player, foot, radius);
    }
}
