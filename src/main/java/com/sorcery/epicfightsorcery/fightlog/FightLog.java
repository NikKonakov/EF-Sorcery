package com.sorcery.epicfightsorcery.fightlog;

import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.config.SorceryConfig;
import com.sorcery.epicfightsorcery.data.SorceryData;
import com.sorcery.epicfightsorcery.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.testui.TestUi;
import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import org.slf4j.Logger;

/**
 * The fight log (the author's request of 2026-12-22): what a fight did, line by line, for a
 * tester. "Punch 2: 3.8 to Zombie", "Second impact: 6.0 to Zombie, stun 0.8 s, 1.0 s after
 * punch", "Zombie hit you: 3.0". It takes the place of the damage lines the mod used to write
 * into the chat.
 * <p>
 * A line goes to two places:
 * <ul>
 *   <li>the player's screen, as a part of the HUD that shows the last few lines
 *       ({@code client/testui/FightLogHud});</li>
 *   <li>a file, {@code logs/epicfight_sorcery-fight.log} in the game's folder, with the details
 *       the screen has no room for: the clip's name, the game time, cursed energy and Focus,
 *       the stage, the style and the balance profile. See {@link FightLogFile} for its size limit.</li>
 * </ul>
 * <p>
 * Both only for a player with debug mode on, by the same rule as the test panel
 * ({@link TestUi#shows}): nothing is sent to and nothing is written about anybody else.
 * <p>
 * The log only reads. Every caller hands it a finished line after its own rule is done, and no
 * rule of the mod may ask the log anything. The words are in {@link FightLogText} and in the
 * text class of the feature the line is about.
 * <p>
 * Everything here runs on the server thread, except {@link #onLine}, which runs on a client.
 */
public final class FightLog {
    private FightLog() {}

    private static final Logger LOGGER = LogUtils.getLogger();

    /** The file's name in the game's "logs" folder. */
    public static final String FILE_NAME = "epicfight_sorcery-fight.log";

    private static final DateTimeFormatter CLOCK = DateTimeFormatter.ofPattern("HH:mm:ss");

    /** Made on first use: on a server where nobody has debug mode on, no file is ever made. */
    private static FightLogFile file;
    /** Set when writing failed once, so that a full disk gives one warning and not one per hit. */
    private static boolean fileFailed;
    /** How many lines were sent to a screen since the game started, and the last of them. Only tests read these. */
    private static int shownCount;
    private static String lastShown = "";

    /** Called by {@code SorceryPayloads} when NeoForge collects the mod's packets. */
    public static void registerPayloads(PayloadRegistrar registrar) {
        // playToClient: this packet only ever travels from the server to a client.
        registrar.playToClient(FightLogPayload.TYPE, FightLogPayload.STREAM_CODEC, FightLog::onLine);
    }

    /**
     * True when this player gets the log right now. A caller that has to read the game to build
     * its line asks this first, so that for everybody else a hit costs nothing extra.
     */
    public static boolean reaches(ServerPlayer player) {
        return TestUi.shows(player);
    }

    /**
     * Adds a line to this player's log: on their screen and in the file.
     *
     * @param shown  the short line for the screen, from {@link FightLogText}
     * @param detail what only the file gets: the long sentence and the numbers; may be empty
     */
    public static void add(ServerPlayer player, String shown, String detail) {
        if (!reaches(player)) {
            return;
        }
        String line = FightLogLines.fit(shown);
        PacketDistributor.sendToPlayer(player, new FightLogPayload(line));
        shownCount++;
        lastShown = line;
        write(player, shown, detail);
    }

    /** Adds a line to the file only: something worth knowing afterwards that would only be in the way on the screen. */
    public static void note(ServerPlayer player, String detail) {
        if (reaches(player)) {
            write(player, "", detail);
        }
    }

    /** How many lines were sent to players' screens since the game started. For tests. */
    public static int shownCount() {
        return shownCount;
    }

    /** The line sent to a screen last, or empty. For tests. */
    public static String lastShown() {
        return lastShown;
    }

    private static void write(ServerPlayer player, String shown, String detail) {
        if (fileFailed) {
            return;
        }
        SorceryData data = SorceryPlayers.get(player);
        String state = FightLogText.state(data.getCursedEnergy(), data.getFocus(),
            data.getStyleStep().id(), data.getFightingStyle().shownName(), SorceryConfig.BALANCE.profile().id());
        String line = FightLogText.fileLine(LocalTime.now().format(CLOCK), player.level().getGameTime(),
            player.getGameProfile().getName(), shown, detail == null || detail.isEmpty() ? state : detail + " | " + state);
        try {
            if (file == null) {
                file = new FightLogFile(FMLPaths.GAMEDIR.get().resolve("logs").resolve(FILE_NAME), FightLogFile.LIMIT_BYTES);
            }
            file.append(line);
        } catch (IOException | RuntimeException e) {
            // The screen's lines go on; only the file is given up, until the game is started again.
            fileFailed = true;
            LOGGER.warn("Could not write the Sorcery fight log's file; it is not tried again in this run", e);
        }
    }

    /**
     * Runs on the client, on the main thread, when a line arrives: it joins the lines the HUD draws.
     * <p>
     * This method uses no client-only class, so it is safe to load on a dedicated server, where
     * it is registered but never called.
     */
    private static void onLine(FightLogPayload payload, IPayloadContext context) {
        FightLogLines.ON_THIS_CLIENT.add(payload.line(), System.currentTimeMillis());
    }
}
