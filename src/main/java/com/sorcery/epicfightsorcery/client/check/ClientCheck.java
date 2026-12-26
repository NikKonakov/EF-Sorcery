package com.sorcery.epicfightsorcery.client.check;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.io.File;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * Plays the game by itself for a minute and stops it, so that GitHub can see whether a client starts, draws and does not crash. The other
 * checks start only a server, which draws nothing. {@link ClientCheckStory} says what is done; this class does it, one step after the
 * other, presses the keys and takes the pictures.
 * <p>
 * It is there only in the run {@code clientCheck} ({@code ./gradlew runClientCheck}), which sets {@link #PROPERTY}; in every other game
 * and in a built jar it does nothing. A crash stops the run by itself. Whatever did not happen in time is written into the log as an
 * error, and {@code tools/ci/check_server_log.py --client} reads it there.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ClientCheck {

    private static final String PROPERTY = "epicfight_sorcery.clientCheck";
    private static final Logger LOGGER = LogUtils.getLogger();
    /** In the folder of the game. */
    private static final String PICTURES = "pictures";

    /**
     * One thing to do or to wait for.
     *
     * @param what      for the log
     * @param mostTicks after so many it counts as missed, and the next one begins
     * @param isDone    asked once a tick; what a step does, it does in the first question
     */
    private record Step(String what, int mostTicks, BooleanSupplier isDone) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private final Set<KeyMapping> held = new HashSet<>();
    /** Ticks since the first step in the list began. */
    private int waited;
    private boolean begun;
    private int taken;
    private int problems;
    /** Taken when the frame that is being drawn is complete. */
    @Nullable private String wantedPicture;

    public ClientCheck() {
        if (FMLEnvironment.production || !Boolean.getBoolean(PROPERTY)) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(this::beforeTick);
        NeoForge.EVENT_BUS.addListener(this::afterFrame);
    }

    // =====================================================================
    // What the story is written with
    // =====================================================================

    void run(String what, Runnable action) {
        steps.add(new Step(what, 0, () -> {
            LOGGER.info("Client check: {}", what);
            action.run();
            return true;
        }));
    }

    void pause(int ticks) {
        steps.add(new Step("a pause", ticks + 1, () -> waited >= ticks));
    }

    /** Waits until this is so. When it does not happen, the check fails and goes on all the same: the rest may say why. */
    void until(String what, int mostTicks, BooleanSupplier isSo) {
        steps.add(new Step(what, mostTicks, isSo));
    }

    /** The key goes down and stays down. Every key with the same button goes with it, as in the game. */
    void hold(KeyMapping key) {
        run("holds " + key.getName(), () -> {
            KeyMapping.click(key.getKey());
            Arrays.stream(Minecraft.getInstance().options.keyMappings).filter(other -> other.getKey().equals(key.getKey())).forEach(held::add);
        });
    }

    void letGo(KeyMapping key) {
        run("lets go of " + key.getName(), () -> held.removeIf(other -> {
            boolean same = other.getKey().equals(key.getKey());
            if (same) {
                other.setDown(false);
            }
            return same;
        }));
    }

    void tap(KeyMapping key) {
        hold(key);
        pause(2);
        letGo(key);
    }

    /** As typed into the chat, without the slash. */
    void command(String command) {
        run("/" + command, () -> Minecraft.getInstance().player.connection.sendCommand(command));
    }

    /** A picture of the whole window. */
    void picture(String name) {
        run("a picture: " + name, () -> wantedPicture = "%02d-%s".formatted(++taken, name));
        until("the picture " + name, 100, () -> wantedPicture == null);
    }

    void problem(String what) {
        problems++;
        LOGGER.error("Client check: {}", what);
    }

    // =====================================================================
    // How it runs
    // =====================================================================

    private void beforeTick(ClientTickEvent.Pre event) {
        if (Minecraft.getInstance().getOverlay() != null) {
            return; // Still loading.
        }
        if (!begun) {
            begun = true;
            // Not in the constructor: the game has no options and no keys yet then.
            ClientCheckStory.write(this);
            run("the end", this::finish);
        }
        while (!steps.isEmpty()) {
            Step step = steps.getFirst();
            if (!step.isDone().getAsBoolean()) {
                if (++waited <= step.mostTicks()) {
                    break;
                }
                problem("waited " + step.mostTicks() + " ticks in vain for " + step.what());
            }
            steps.removeFirst();
            waited = 0;
        }
        // Closing a screen lets every key go, so they are put down anew.
        held.forEach(key -> key.setDown(true));
    }

    private void afterFrame(RenderFrameEvent.Post event) {
        if (wantedPicture == null) {
            return;
        }
        File file = new File(new File(Minecraft.getInstance().gameDirectory, PICTURES), wantedPicture + ".png");
        file.getParentFile().mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            image.writeToFile(file);
        } catch (IOException exception) {
            problem("could not save the picture " + wantedPicture + ": " + exception);
        }
        wantedPicture = null;
    }

    private void finish() {
        LOGGER.info("Client check finished: {} pictures, {} problems", taken, problems);
        Minecraft.getInstance().stop();
    }
}
