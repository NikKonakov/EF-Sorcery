package com.sorcery.epicfightsorcery.client;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.registry.SorcerySounds;
import java.lang.ref.WeakReference;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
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
 * The music of the Zone, exactly as long as the Zone. Three slots that a resource pack fills ({@code docs/content/zone-music.md}):
 * <ul>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_START}, once, in the moment the Zone begins;</li>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_LOOP}, from the same moment on and again and again until it is over. It begins together with the
 *       first and not after it, so that there is no gap between two files;</li>
 *   <li>{@link SorcerySounds#ZONE_MUSIC_END}, once, while the second fades away.</li>
 * </ul>
 * Only the player in the Zone hears it, as loud as his Music slider says. The game's own music stops for it. A slot with no file is
 * silent, and with all three empty the game's own music just plays on.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ZoneMusic {

    public static final ClientSwitch SWITCH = ClientSwitch.of("zonemusic", "Zone music", "The music while you are in the Zone");

    /** The game's own music is asked this often to keep quiet: each time it puts its next piece off by a little longer than this. */
    private static final int HOLD_BACK_TICKS = 80;

    /** A portal makes a new player, of whom this client hears a moment later that he is in the Zone. */
    private static final int NEW_PLAYER_TICKS = 20;

    private static boolean isIn;
    private static int ticks;
    private static WeakReference<LocalPlayer> last = new WeakReference<>(null);
    private static int isNew;
    @Nullable
    private static Loop loop;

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
        if (player != last.get()) {
            last = new WeakReference<>(player);
            isNew = NEW_PLAYER_TICKS;
        }
        boolean now = player != null && SWITCH.isOn() && SorceryPlayers.view(player).inZone();
        if (!now && isIn && player != null && isNew-- > 0) {
            return;
        }
        if (now && !isIn) {
            begins(minecraft);
        } else if (!now && isIn) {
            ends(minecraft, player != null && player.isAlive());
        }
        isIn = now;
        if (now && hasMusic(minecraft) && ticks++ % HOLD_BACK_TICKS == 0) {
            minecraft.getMusicManager().stopPlaying();
        }
    }

    /** Music that never pauses, such as the dragon's, comes back at once when it is stopped. It is not chosen as long as the Zone's plays. */
    private static void onSelectMusic(SelectMusicEvent event) {
        if (isIn && event.getOriginalMusic() != null && event.getOriginalMusic().getMaxDelay() == 0 && hasMusic(Minecraft.getInstance())) {
            event.overrideMusic(null);
        }
    }

    private static void begins(Minecraft minecraft) {
        ticks = 0;
        fades();
        playOnce(minecraft, SorcerySounds.ZONE_MUSIC_START.get());
        if (hasFile(minecraft, SorcerySounds.ZONE_MUSIC_LOOP.get())) {
            loop = new Loop(SorcerySounds.ZONE_MUSIC_LOOP.get());
            minecraft.getSoundManager().play(loop);
        }
    }

    /** @param isHeard he is alive and still in the world: nothing plays over his death */
    private static void ends(Minecraft minecraft, boolean isHeard) {
        fades();
        if (isHeard && SWITCH.isOn()) {
            playOnce(minecraft, SorcerySounds.ZONE_MUSIC_END.get());
        }
    }

    private static void fades() {
        if (loop != null) {
            loop.fades = true;
            loop = null;
        }
    }

    private static void playOnce(Minecraft minecraft, SoundEvent slot) {
        if (hasFile(minecraft, slot)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forMusic(slot));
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

    /** Heard in his head and not from a place, again and again, until it is told to fade. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private static final float FADE_PER_TICK = 0.1F;

        private boolean fades;

        private Loop(SoundEvent slot) {
            super(slot, SoundSource.MUSIC, SoundInstance.createUnseededRandom());
            this.looping = true;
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
