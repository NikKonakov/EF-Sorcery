package com.sorcery.epicfightsorcery.progress.awakening;

import com.sorcery.epicfightsorcery.combat.rules.CombatTracker;
import com.sorcery.epicfightsorcery.combat.rules.MeleeHits;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryData;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.energy.focus.CursedEnergy;
import com.sorcery.epicfightsorcery.energy.focus.FocusCharge;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Step 3 of the awakening: a Human who has eaten a Cursed Relic becomes a
 * Sorcerer by killing a hostile mob in melee while at or below half health.
 * <p>
 * Everything here runs on the server. The player only sees the result: a
 * title, a sound and a flash.
 */
public final class Awakening {

    /** How long the title fades in, stays and fades out, in ticks (20 ticks = 1 second). */
    private static final int TITLE_FADE_IN_TICKS = 10;
    private static final int TITLE_STAY_TICKS = 60;
    private static final int TITLE_FADE_OUT_TICKS = 20;

    /** Volume and pitch of the awakening sound. 1.0 is the sound as recorded. */
    private static final float SOUND_VOLUME = 1.0F;
    private static final float SOUND_PITCH = 1.2F;

    private Awakening() {
    }

    /** NeoForge fires this when any living entity dies. */
    public static void onLivingDeath(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        // getEntity() is whoever is responsible for the damage.
        if (source.getEntity() instanceof ServerPlayer player && isAwakeningKill(player, event.getEntity(), source)) {
            awaken(player);
        }
    }

    /**
     * The awakening rules, each one from the design doc (sections 3 and 9):
     * a relic was eaten, the victim is a hostile mob, the killing blow is the
     * player's own melee hit, the player can be in a real fight (not creative,
     * not peaceful; debug mode lifts that) and the player is at or below the health limit.
     */
    static boolean isAwakeningKill(ServerPlayer player, LivingEntity victim, DamageSource source) {
        SorceryData data = SorceryPlayers.get(player);
        if (data.isSorcerer() || !data.hasEatenRelic()) {
            return false;
        }
        // "Enemy" is the vanilla marker for hostile mobs. Players do not carry it.
        if (!(victim instanceof Enemy)) {
            return false;
        }
        if (!MeleeHits.isBlowOf(source, player)) {
            return false;
        }
        if (!CombatTracker.canFight(player)) {
            return false;
        }
        double healthLimit = player.getMaxHealth() * SorceryConfig.WORLD.awakeningHpFraction.get();
        return player.getHealth() <= healthLimit;
    }

    private static void awaken(ServerPlayer player) {
        // The same call the book's path choice and /sorcery path use: path Sorcerer plus
        // Reinforcement. The player data sends the change to clients on the next tick.
        boolean becameOne = SorceryPlayers.get(player).awaken();
        // A Sorcerer starts with the reserve of cursed energy (step 2.4). After a relic it is
        // usually there already; this covers the case that it was spent or set by command.
        CursedEnergy.fillToReserve(player);
        if (becameOne) {
            // And with a full Focus that does not drain until it is used (the new rules of the Focus).
            FocusCharge.firstFocus(player);
        }

        // A title in the middle of the screen. The timing packet goes first
        // so it applies to this title.
        player.connection.send(new ClientboundSetTitlesAnimationPacket(
                TITLE_FADE_IN_TICKS, TITLE_STAY_TICKS, TITLE_FADE_OUT_TICKS));
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                Component.translatable("subtitle.epicfight_sorcery.awakening")));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("title.epicfight_sorcery.awakening")));

        ServerLevel level = player.serverLevel();
        // "null" as the first argument means everyone nearby hears it, the player included.
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, SOUND_VOLUME, SOUND_PITCH);
        // FLASH is the short white burst of a firework. One particle at chest height.
        level.sendParticles(ParticleTypes.FLASH, player.getX(), player.getY() + 1.0, player.getZ(),
                1, 0.0, 0.0, 0.0, 0.0);
    }
}
