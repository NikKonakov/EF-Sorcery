package com.sorcery.epicfightsorcery.cemoves;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import yesman.epicfight.registry.entries.EpicFightSounds;

/**
 * The sound of a blow stopped with the bare forearms (the author's picks of Dec 25): bone on bone, or another
 * one when cursed energy pays for the block.
 * <p>
 * Epic Fight's guard plays the clash of two weapons for every block, in the middle of its own method and before
 * it is known who pays. So the clash is held back while that method runs ({@code PlayLevelSoundEvent} is
 * NeoForge's event for every sound the server is about to send), and the right sound is played after it. A
 * weapon keeps its clash: {@link CeGuardSkill} does not come here for one.
 */
final class BlockSound {
    private BlockSound() {}

    /** True while the guard of a player with bare hands works out a blow. Server thread only. */
    private static boolean holdsBack;
    private static boolean clashed;

    /** Called once from the mod constructor, through {@link SorcererGuardSkill#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(BlockSound::onSound);
    }

    private static void onSound(PlayLevelSoundEvent.AtPosition event) {
        if (holdsBack && event.getSound() != null && event.getSound().value() == EpicFightSounds.CLASH.get()) {
            clashed = true;
            event.setCanceled(true);
        }
    }

    /**
     * Runs Epic Fight's guard and gives the block its sound, if it was one.
     *
     * @param guard         Epic Fight's own method
     * @param energyHasPaid asked after it: did cursed energy pay for this block, or a part of it?
     */
    static void during(ServerPlayer player, Runnable guard, BooleanSupplier energyHasPaid) {
        holdsBack = true;
        clashed = false;
        try {
            guard.run();
        } finally {
            holdsBack = false;
        }
        if (clashed) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(),
                (energyHasPaid.getAsBoolean() ? SorcerySounds.BLOCK_CHARGED : SorcerySounds.BLOCK_PLAIN).get(),
                player.getSoundSource(), 1.0F, 1.0F);
        }
    }
}
