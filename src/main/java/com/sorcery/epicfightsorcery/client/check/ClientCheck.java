package com.sorcery.epicfightsorcery.client.check;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.HeldKeys;
import com.sorcery.epicfightsorcery.combat.special.SpecialMove;
import com.sorcery.epicfightsorcery.combat.special.SpecialPress;
import com.sorcery.epicfightsorcery.dev.fightlog.FightLog;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderFrameEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import yesman.epicfight.client.world.capabilites.entitypatch.player.LocalPlayerPatch;
import yesman.epicfight.world.capabilities.EpicFightCapabilities;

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
    /** So many lines of the fight log are told with a problem. */
    private static final int LAST_LINES = 12;
    /** In the folder of the game. */
    private static final String PICTURES = "pictures";
    /** From the side: the camera looks at a place so many blocks before him and above his feet, turned by so many degrees from his view. */
    private static final double SIDE_AHEAD = 0.8;
    private static final double SIDE_HIGH = 1.0;
    private static final float SIDE_TURNED = 80.0F;
    private static final float SIDE_DOWN = 8.0F;

    /**
     * One thing to do or to wait for.
     *
     * @param what      for the log
     * @param mostTicks after so many it counts as missed, and the next one begins
     * @param isDone    asked once a tick; what a step does, it does in the first question
     */
    private record Step(String what, int mostTicks, BooleanSupplier isDone) {}

    /**
     * @param fromTheSide with the player and whom he fights beside each other, and without the interface
     * @param isRight     asked after each frame: the first one of which this is so is taken
     */
    private record Picture(String name, boolean fromTheSide, BooleanSupplier isRight) {}

    /** What the next frame shows again once the picture from the side is taken. */
    private record View(Entity camera, CameraType type, boolean hidesInterface) {}

    private final Deque<Step> steps = new ArrayDeque<>();
    private final Set<KeyMapping> held = new HashSet<>();
    /** Ticks since the first step in the list began. */
    private int waited;
    private boolean begun;
    private int taken;
    private int problems;
    /** Milliseconds: when the last frame began, and the longest time between two since the first step in the list began. */
    private long lastFrame;
    private long longestGap;
    /** One is taken with each frame. */
    private final Deque<Picture> wanted = new ArrayDeque<>();
    @Nullable private View usual;

    public ClientCheck() {
        if (FMLEnvironment.production || !Boolean.getBoolean(PROPERTY)) {
            return;
        }
        NeoForge.EVENT_BUS.addListener(this::beforeTick);
        NeoForge.EVENT_BUS.addListener(this::beforeFrame);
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

    /** Waits until this is so, or so long. It may well not happen. */
    void waits(int mostTicks, BooleanSupplier isSo) {
        steps.add(new Step("what may happen", mostTicks + 1, () -> isSo.getAsBoolean() || waited >= mostTicks));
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

    /** A picture of the whole window, as the player sees it. */
    void picture(String name) {
        pictures(name, false);
    }

    /** The same, and one from the side in the next frame. */
    void pictures(String name) {
        pictures(name, true);
    }

    private void pictures(String name, boolean alsoFromTheSide) {
        run("a picture: " + name, () -> {
            // What the game itself announces would lie over the corner.
            Minecraft.getInstance().getToasts().clear();
            String numbered = "%03d-%s".formatted(++taken, name);
            wanted.add(new Picture(numbered, false, () -> true));
            if (alsoFromTheSide) {
                wanted.add(new Picture(numbered + "-side", true, () -> true));
            }
        });
        until("the picture " + name, 100, wanted::isEmpty);
    }

    /** A picture of something that stands for a few frames only: of the first frame that shows it. Ticks are too slow to wait for that. */
    void pictureOf(String name, int mostTicks, BooleanSupplier isShown) {
        run("a picture as soon as it is there: " + name, () -> wanted.add(new Picture("%03d-%s".formatted(++taken, name), false, isShown)));
        until("the picture " + name, mostTicks, wanted::isEmpty);
        // One that never came must not stand before the next ones.
        run("no picture left over", wanted::clear);
    }

    void problem(String what) {
        problems++;
        LOGGER.error("Client check: {}", what);
        tellsWhatHappened();
    }

    /** What the server has done last and what he does now: a move that did not come is only understood from that. */
    private static void tellsWhatHappened() {
        LocalPlayerPatch patch = EpicFightCapabilities.getCachedLocalPlayerPatch();
        if (patch != null) {
            LOGGER.info("Client check: he plays {}, may use a skill {}, stands at {}, and the special key gives {}",
                patch.getAnimator().getPlayerFor(null).getRealAnimation().registryName(), patch.getEntityState().canUseSkill(), patch.getOriginal().position(),
                SpecialPress.moveNow(patch, HeldKeys.now()).map(SpecialMove::words).orElse("nothing"));
        }
        try {
            List<String> lines = Files.readAllLines(FMLPaths.GAMEDIR.get().resolve("logs").resolve(FightLog.FILE_NAME));
            lines.subList(Math.max(0, lines.size() - LAST_LINES), lines.size()).forEach(line -> LOGGER.info("Client check: the fight log: {}", line));
        } catch (IOException e) {
            LOGGER.info("Client check: there is no fight log to read");
        }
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
                LOGGER.info("Client check: the longest gap between two frames since then was {} ms", longestGap);
            }
            steps.removeFirst();
            waited = 0;
            longestGap = 0L;
        }
        // Closing a screen lets every key go, so they are put down anew.
        held.forEach(key -> key.setDown(true));
    }

    /** The camera of the game stands behind whatever it belongs to. For one frame that is a place between the two. */
    private void beforeFrame(RenderFrameEvent.Pre event) {
        long now = Util.getMillis();
        longestGap = Math.max(longestGap, now - lastFrame);
        lastFrame = now;
        Minecraft minecraft = Minecraft.getInstance();
        if (wanted.isEmpty() || !wanted.getFirst().fromTheSide() || minecraft.player == null || minecraft.level == null) {
            return;
        }
        usual = new View(minecraft.getCameraEntity(), minecraft.options.getCameraType(), minecraft.options.hideGui);
        LivingEntity player = minecraft.player;
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        Vec3 middle = player.getPosition(partialTick).add(Vec3.directionFromRotation(0.0F, player.getYRot()).scale(SIDE_AHEAD));
        Marker place = new Marker(EntityType.MARKER, minecraft.level);
        place.moveTo(middle.x, middle.y + SIDE_HIGH - minecraft.player.getEyeHeight(), middle.z, player.getYRot() + SIDE_TURNED, SIDE_DOWN);
        place.setOldPosAndRot();
        minecraft.setCameraEntity(place);
        minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        minecraft.options.hideGui = true;
    }

    private void afterFrame(RenderFrameEvent.Post event) {
        if (wanted.isEmpty() || !wanted.getFirst().isRight().getAsBoolean()) {
            return;
        }
        Picture picture = wanted.removeFirst();
        takes(picture.name());
        if (usual != null) {
            Minecraft.getInstance().setCameraEntity(usual.camera());
            Minecraft.getInstance().options.setCameraType(usual.type());
            Minecraft.getInstance().options.hideGui = usual.hidesInterface();
            // At once, and not with the next frame: a tick between the two would turn the player to what this camera looks at.
            Minecraft.getInstance().gameRenderer.getMainCamera().setup(usual.camera().level(), usual.camera(), !usual.type().isFirstPerson(), usual.type().isMirrored(),
                event.getPartialTick().getGameTimeDeltaPartialTick(false));
            usual = null;
        }
    }

    private void takes(String name) {
        File file = new File(new File(Minecraft.getInstance().gameDirectory, PICTURES), name + ".png");
        file.getParentFile().mkdirs();
        try (NativeImage image = Screenshot.takeScreenshot(Minecraft.getInstance().getMainRenderTarget())) {
            image.writeToFile(file);
        } catch (IOException exception) {
            problem("could not save the picture " + name + ": " + exception);
        }
    }

    private void finish() {
        LOGGER.info("Client check finished: {} pictures, {} problems", taken, problems);
        Minecraft.getInstance().stop();
    }
}
