package com.sorcery.epicfightsorcery.combat.guard;

import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import yesman.epicfight.registry.entries.EpicFightSounds;

/**
 * The sound of a blow stopped with the bare forearms: bone on bone, or another
 * one when cursed energy pays for the block. And the sound of a guard that breaks, whatever he blocks with.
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
    /** True while any guard of a Sorcerer works out a blow, and whether Epic Fight's sound of a broken guard came in that time. */
    private static boolean listens;
    private static boolean broke;
    /** As far as Epic Fight's own sound of a broken guard is heard: three times the usual 16 blocks. No louder for that. */
    static final float HEARD_FAR = 3.0F;

    /** Called once from the mod constructor, through {@link SorcererSkills#init}. */
    static void init() {
        NeoForge.EVENT_BUS.addListener(BlockSound::onSound);
    }

    private static void onSound(PlayLevelSoundEvent.AtPosition event) {
        // A game with its own server fires this for what the client plays too.
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (holdsBack && event.getSound() != null && event.getSound().value() == EpicFightSounds.CLASH.get()) {
            clashed = true;
            event.setCanceled(true);
        }
        if (listens && event.getSound() != null && event.getSound().value() == EpicFightSounds.NEUTRALIZE_MOBS.get()) {
            broke = true;
            event.setCanceled(true);
        }
    }

    /**
     * Runs Epic Fight's guard, with arms or a weapon. A guard that breaks in it is heard to break like glass, in the place of Epic
     * Fight's own sound for it. That sound is how this is known: Epic Fight tells nobody else that the guard broke.
     *
     * @return whether it broke
     */
    static boolean mayBreak(ServerPlayer player, Runnable guard) {
        boolean listened = listens;
        boolean hadBroken = broke;
        listens = true;
        broke = false;
        boolean brokeNow;
        try {
            guard.run();
        } finally {
            brokeNow = broke;
            listens = listened;
            broke = hadBroken;
        }
        if (brokeNow) {
            player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), SorcerySounds.BLOCK_BROKEN.get(),
                player.getSoundSource(), HEARD_FAR, 1.0F);
        }
        return brokeNow;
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
