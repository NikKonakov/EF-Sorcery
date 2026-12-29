package com.sorcery.epicfightsorcery.effects.sound;

import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;

/** Ends a sound of a player before its file is over, because what it tells of has been broken off. */
public final class SoundStop {
    private SoundStop() {}

    /**
     * Server. For the player and everybody who sees him. The packet names the sound and not the player, so the same sound of another
     * Sorcerer near by stops too; that is rare and costs nothing but the sound.
     */
    public static void stop(ServerPlayer player, SoundEvent sound) {
        // "And send" = to the player too, not only to those who see him.
        player.serverLevel().getChunkSource().broadcastAndSend(player, new ClientboundStopSoundPacket(sound.getLocation(), player.getSoundSource()));
    }
}
