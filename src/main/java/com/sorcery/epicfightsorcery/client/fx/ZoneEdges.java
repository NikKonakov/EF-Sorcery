package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;

/**
 * The start and the end of the Zone, heard by the player who is in it and by nobody else: it is his head that goes quiet. Both sounds are
 * short and have no tune, because the music of the Zone ({@code client/ZoneMusic}) begins in the same moment.
 */
final class ZoneEdges {
    private ZoneEdges() {}

    private static WeakReference<LocalPlayer> last = new WeakReference<>(null);
    private static Watch watch = new Watch();

    static void onClientTick() {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            return;
        }
        boolean isNew = player != last.get();
        if (isNew) {
            last = new WeakReference<>(player);
        }
        SoundMoment edge = watch.tick(isNew, player.isAlive(), SorceryPlayers.view(player).inZone());
        if (edge != null) {
            minecraft.getSoundManager().play(new SimpleSoundInstance(edge.asked().getId(), SoundSource.PLAYERS, 1.0F, 1.0F,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, 0.0, 0.0, 0.0, true));
        }
    }

    static void forgetAll() {
        last = new WeakReference<>(null);
        watch = new Watch();
    }

    /** Tells the two edges from what only looks like one: a portal, a death, a world that is loaded in the middle of a Zone. */
    static final class Watch {
        /** A portal and a respawn make a new player, of whom this client hears only a moment later that he is in the Zone. */
        static final int NEW_PLAYER_TICKS = 20;

        private boolean isIn;
        private int isNewFor;

        /** One tick. @return the edge that has just been crossed, or null */
        @Nullable
        SoundMoment tick(boolean isNew, boolean isAlive, boolean inZone) {
            if (isNew) {
                isNewFor = NEW_PLAYER_TICKS;
            }
            if (!isAlive) {
                isIn = false;
                return null;
            }
            if (isNewFor > 0) {
                isNewFor--;
                isIn |= inZone;
                return null;
            }
            if (inZone == isIn) {
                return null;
            }
            isIn = inZone;
            return inZone ? SoundMoment.ZONE_BEGINS : SoundMoment.ZONE_ENDS;
        }
    }
}
