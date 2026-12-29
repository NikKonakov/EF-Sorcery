package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * The music of the Zone, exactly as long as the Zone. Three slots, filled with the mod's own piece "Still Point". A
 * resource pack puts a player's own music in its place ({@code docs/content/zone-music.md}):
 * <ul>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_START}, once, in the moment the Zone begins;</li>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_LOOP}, from the same moment on and again and again until it is over. It begins together with the
 *       first and not after it, so that there is no gap between two files;</li>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_END}, once, while the second fades away.</li>
 * </ul>
 * Only the player in the Zone hears it, as loud as his Music slider says. The game's own music stops for it. A slot that a
 * pack has emptied is silent, and with all three empty the game's own music just plays on. When each piece plays is {@link ZoneMusicCue}.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ZoneMusic {

    public static final ClientSwitch SWITCH = ClientSwitch.of("zonemusic", "Zone music", "The music while you are in the Zone");

    /** The game's own music is asked this often to keep quiet: each time it puts its next piece off by a little longer than this. */
    private static final int HOLD_BACK_TICKS = 80;

    private static final ZoneMusicCue CUE = new ZoneMusicCue();
    private static int ticks;
    private static WeakReference<LocalPlayer> last = new WeakReference<>(null);
    /** What was started and not yet told to fade. A piece that has run out may still stand here until the next one begins. */
    private static final List<Piece> PLAYING = new ArrayList<>();

    public ZoneMusic() {
        NeoForge.EVENT_BUS.addListener(ZoneMusic::onClientTick);
        NeoForge.EVENT_BUS.addListener(ZoneMusic::onSelectMusic);
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        LocalPlayer player = minecraft.player;
        boolean isNew = player != last.get();
        if (isNew) {
            last = new WeakReference<>(player);
        }
        boolean mayHear = player != null && player.isAlive() && SWITCH.isOn();
        switch (CUE.tick(mayHear, isNew, player != null && SorceryPlayers.view(player).inZone())) {
            case BEGINS -> {
                ticks = 0;
                fades();
                play(minecraft, SorcerySounds.ZONE_MUSIC_START.get(), false);
                play(minecraft, SorcerySounds.ZONE_MUSIC_LOOP.get(), true);
            }
            case ENDS -> {
                fades();
                play(minecraft, SorcerySounds.ZONE_MUSIC_END.get(), false);
            }
            case IS_CUT -> fades();
            case NOTHING -> {
            }
        }
        if (CUE.plays() && hasMusic(minecraft) && ticks++ % HOLD_BACK_TICKS == 0) {
            minecraft.getMusicManager().stopPlaying();
        }
    }

    /** Music that never pauses, such as the dragon's, comes back at once when it is stopped. It is not chosen as long as the Zone's plays. */
    private static void onSelectMusic(SelectMusicEvent event) {
        if (CUE.plays() && event.getOriginalMusic() != null && event.getOriginalMusic().getMaxDelay() == 0 && hasMusic(Minecraft.getInstance())) {
            event.overrideMusic(null);
        }
    }

    /** All of it, the start and an end piece too: a player's own may be longer than the Zone, and the switch silences everything. */
    private static void fades() {
        PLAYING.forEach(piece -> piece.fades = true);
        PLAYING.clear();
    }

    private static void play(Minecraft minecraft, SoundEvent slot, boolean isLoop) {
        if (hasFile(minecraft, slot)) {
            Piece piece = new Piece(slot, isLoop);
            PLAYING.add(piece);
            minecraft.getSoundManager().play(piece);
        }
    }

    private static boolean hasMusic(Minecraft minecraft) {
        return hasFile(minecraft, SorcerySounds.ZONE_MUSIC_START.get()) || hasFile(minecraft, SorcerySounds.ZONE_MUSIC_LOOP.get());
    }

    /** Asked before it is played: the game writes a warning about a sound with no file. */
    private static boolean hasFile(Minecraft minecraft, SoundEvent slot) {
        WeighedSoundEvents files = minecraft.getSoundManager().getSoundEvent(slot.getLocation());
        return files != null && files.getWeight() > 0;
    }

    /** Heard in his head and not from a place, once or again and again, until it is told to fade. */
    private static final class Piece extends AbstractTickableSoundInstance {
        private static final float FADE_PER_TICK = 0.1F;

        private boolean fades;

        private Piece(SoundEvent slot, boolean isLoop) {
            super(slot, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = isLoop;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
        }

        @Override
        public void tick() {
            if (this.fades) {
                this.volume -= FADE_PER_TICK;
                if (this.volume <= 0.0F) {
                    stop();
                }
            }
        }
    }
}
