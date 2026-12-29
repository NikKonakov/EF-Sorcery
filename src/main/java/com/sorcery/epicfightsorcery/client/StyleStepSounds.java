package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.combat.rules.FloorWave;
import com.sorcery.epicfightsorcery.combat.stance.Footfalls;
import com.sorcery.epicfightsorcery.effects.sound.StyleSteps;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import yesman.epicfight.api.animation.AnimationPlayer;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;

/**
 * The step of a Sorcerer in the walk and run of his fighting style is heard when the foot comes down in the clip,
 * with the sound of the block and as loud as the game's own. The clip goes faster with the player, and
 * the steps with it.
 * <p>
 * Every client does it for every player it draws, from the clip it shows, so nobody has to send anything and the sound
 * fits what is seen. It is at most a tick early.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class StyleStepSounds {

    // The numbers of the game's own step: Entity.playStepSound and playMuffledStepSound.
    private static final float LOUD = 0.15F;
    private static final float MUFFLED = 0.05F;
    private static final float MUFFLED_PITCH = 0.8F;

    /** One entry per player this client draws; it goes with the player. */
    private static final Map<Player, Look> LAST = new WeakHashMap<>();

    /** Where the clip was a tick ago. */
    private record Look(Footfalls clip, float at) {}

    public StyleStepSounds() {
        NeoForge.EVENT_BUS.addListener(StyleStepSounds::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (!player.level().isClientSide()) {
            return;
        }
        PlayerPatch<?> patch = StyleSteps.replaceTheGamesStep(player) ? EpicFightCapabilities.getPlayerPatch(player) : null;
        AnimationPlayer playing = patch == null ? null : patch.getAnimator().getPlayerFor(null);
        if (playing == null || playing.getAnimation().get().isLinkAnimation()) {
            LAST.remove(player);
            return;
        }
        Footfalls clip = StyleSteps.footfallsOf(patch);
        Look last = LAST.put(player, new Look(clip, playing.getElapsedTime()));
        // Two looks at one moment are one: the clip stands still while a hit holds the picture.
        float from = last != null && last.clip == clip ? last.at : playing.getPrevElapsedTime();
        if (clip.between(playing.getAnimation().get().getTotalTime(), from, playing.getElapsedTime(), playing.isReversed()) > 0
                && player.onGround() && !player.isSilent()) {
            tread(player);
        }
    }

    /**
     * What the game does in {@code Entity.playStepSound}, for this client alone: snow, carpet and moss lie on the block below. The
     * block is asked of {@link FloorWave#blockAt}: on a cracked floor Epic Fight's stand-in lies there, which would sound like stone
     * whatever the floor is.
     */
    private static void tread(Player player) {
        BlockPos below = player.getOnPos();
        BlockPos above = below.above();
        BlockState lies = FloorWave.blockAt(player.level(), above);
        if (lies.is(BlockTags.INSIDE_STEP_SOUND_BLOCKS)) {
            play(player, above, LOUD, 1.0F);
        } else if (lies.is(BlockTags.COMBINATION_STEP_SOUND_BLOCKS)) {
            play(player, above, LOUD, 1.0F);
            play(player, below, MUFFLED, MUFFLED_PITCH);
        } else {
            play(player, below, LOUD, 1.0F);
        }
    }

    private static void play(Player player, BlockPos at, float loud, float pitch) {
        Level level = player.level();
        BlockState block = FloorWave.blockAt(level, at);
        if (block.isAir()) {
            return;
        }
        SoundType sound = block.getSoundType(level, at, player);
        level.playLocalSound(player.getX(), player.getY(), player.getZ(), sound.getStepSound(), SoundSource.PLAYERS,
            sound.getVolume() * loud, sound.getPitch() * pitch, false);
    }
}
