package com.sorcery.epicfightsorcery.combat.special;

import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import com.sorcery.epicfightsorcery.registry.SorcerySpecials;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import yesman.epicfight.world.capabilities.entitypatch.player.ServerPlayerPatch;

/**
 * The Brawler's special out of a run in the Zone (the author, Dec 27): he stops, stamps, charges in a stance, bursts forward off the front leg and glides over the
 * floor. The player steers him meanwhile, and the fist at the end is the next Black Flash: it closes the gap that the one before has opened. With Focus the key gives
 * the slide or the vanishing sprint of everywhere, and outside the Zone too. What it shares with the other moves of the Zone is in {@link ZoneForm}.
 * <p>
 * Server only; how he is drawn, turned and moved is in {@link GlideAnimation} and {@link SpecialPaths#runsInTheZone}, the times in {@link ZoneGlideRules}.
 */
public final class ZoneGlide extends ZoneForm {

    /** Blocks to the enemy's middle at which the blow takes over. In the blow he goes on for as long as it takes to be at him. */
    private static final double STRIKES_FROM = 2.25;
    /** The front foot in the stance, seen from him, and how wide the floor breaks under it at the stamp and at the burst. */
    private static final double FOOT_AHEAD = 0.4;
    private static final double STAMP_BREAKS = 1.0;
    private static final double BURST_BREAKS = 1.5;

    private boolean stamped;
    private boolean strikes;

    ZoneGlide() {
        super(ZoneMove.GLIDE, SorcerySpecials.ZONE_GLIDE);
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
