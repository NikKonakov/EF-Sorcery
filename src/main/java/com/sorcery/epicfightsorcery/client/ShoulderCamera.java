package com.sorcery.epicfightsorcery.client;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.HudPositions;
import com.sorcery.epicfightsorcery.core.command.SorceryCommand;
import java.util.function.DoubleConsumer;
import javax.annotation.Nullable;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;
import net.neoforged.neoforge.common.NeoForge;
import yesman.epicfight.api.client.camera.EpicFightCameraAPI;
import yesman.epicfight.client.camera.EpicFightTpsCameraDisableState;
import yesman.epicfight.client.camera.EpicFightTpsCameraDisabledReason;
import yesman.epicfight.config.ClientConfig;

/**
 * The camera over the shoulder, set from the test menu on F7 (the author: "shift the camera slightly to the right and up,
 * as if over the shoulder", and in the test menu "right or left shoulder, camera zoom").
 * <p>
 * The camera itself is Epic Fight's own ("TPS"): it has the place beside, above and behind the head, the crosshair in the third
 * person, and the walls that pull it in. For bare hands it is off unless a player sets it to "Always" on Epic Fight's settings
 * screen. This class only sets those settings of Epic Fight, so what a tester chooses here is what that screen shows, and it is
 * written into Epic Fight's file. One thing is the mod's own: while this camera is on, <b>the body follows the crosshair</b>, as it
 * does in the plain third person and as every move of the mod was tuned. Epic Fight alone lets the mouse go round the figure and
 * turns him where he walks; that way is the switch "Body turns" off.
 * <p>
 * <b>The view is kept.</b> The game starts every session in the first person and keeps the view nowhere, so a camera left on here
 * would say "On" in the menu while he looks out of the eyes. The view he looked through last and the switch "Body turns"
 * are written into the mod's file of the screen's places when they change, and given back as he comes into a world
 * ({@link KeptView}). Not while Epic Fight's own option "camera auto switch" is on: then Epic Fight sets the view.
 * The camera's place is written there too, for the one thing Epic Fight's file cannot hold: a camera nearer than its nearest
 * step ({@link KeptPlace}).
 * <p>
 * All of it is for the development run, as the test menu is: a built jar leaves Epic Fight's camera and the game's view as the
 * player set them ({@link #isForThisRun}).
 * <p>
 * Client only. {@code dist = Dist.CLIENT} makes NeoForge load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ShoulderCamera {

    /** Whether the body turns with the crosshair. Read from the file as he comes into a world ({@link KeptView#BODY_ID}). */
    private static boolean bodyFollows = true;
    /** The view of the last tick in a world, to see it change; null while he is in none. */
    @Nullable
    private static CameraType seen;
    /** The camera's place of the last tick in a world, to see it change; null while he is in none. */
    @Nullable
    private static KeptPlace seenPlace;
    /**
     * What Epic Fight's setting was before this camera was switched on here, to give it back. Not saved: after a restart with the
     * camera left on, off gives what Epic Fight starts with, over the shoulder only while aiming.
     */
    private static ClientConfig.TPSActivationType before = ClientConfig.TPSActivationType.ON_AIMING;

    public ShoulderCamera() {
        if (isForThisRun()) {
            NeoForge.EVENT_BUS.addListener(ShoulderCamera::onClientTick);
            NeoForge.EVENT_BUS.addListener(ShoulderCamera::registerCommand);
        }
    }

    /** The one condition for all of this class, the kept view too: the development run, as for the test menu. */
    private static boolean isForThisRun() {
        return SorceryCommand.debugIsRegistered();
    }

    private static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) {
            seen = null;
            seenPlace = null;
            return;
        }
        keepThePlace();
        keepTheView(minecraft.options);
        if (isOn()) {
            // Said again in every tick: Epic Fight keeps this state until somebody takes it back, and another addon may.
            EpicFightCameraAPI.getInstance().setCouplingState(bodyFollows);
        }
    }

    /**
     * In the first tick in a world a camera nearer than Epic Fight's file takes comes back; after that every change of the place is
     * written down, whoever made it: the buttons of the test menu or Epic Fight's own screen.
     */
    private static void keepThePlace() {
        KeptPlace now = new KeptPlace(ClientConfig.cameraHorizontalLocation, ClientConfig.cameraVerticalLocation, ClientConfig.cameraZoom);
        if (seenPlace == null) {
            KeptPlace back = KeptPlace.toGiveBack(KeptPlace.ofWord(HudPositions.look(KeptPlace.ID)), now, ShoulderView.behindSteps(ShoulderView.KEPT_FROM));
            if (back != null) {
                place(back.beside(), back.above(), back.behind());
                now = back;
            }
        } else if (!now.equals(seenPlace)) {
            HudPositions.setLook(KeptPlace.ID, now.word());
            HudPositions.save();
        }
        seenPlace = now;
    }

    /** In the first tick in a world the kept view comes back; after that every change of the view is written down. */
    private static void keepTheView(Options options) {
        CameraType now = options.getCameraType();
        if (seen == null) {
            bodyFollows = KeptView.bodyFollows(HudPositions.look(KeptView.BODY_ID));
        }
        if (ClientConfig.autoPerspectiveSwithing) {
            // Epic Fight sets the view with battle mode: it is neither given back nor written down.
            seen = now;
            return;
        }
        if (seen == null) {
            KeptView back = KeptView.toGiveBack(KeptView.ofWord(HudPositions.look(KeptView.VIEW_ID)), KeptView.ofName(now.name()), false);
            if (back != null) {
                options.setCameraType(CameraType.valueOf(back.name()));
                // Read again: Epic Fight may answer a view it leaves out with another one.
                now = options.getCameraType();
            }
        } else if (now != seen) {
            KeptView view = KeptView.ofName(now.name());
            HudPositions.setLook(KeptView.VIEW_ID, view == null ? null : view.word());
            HudPositions.save();
        }
        seen = now;
    }

    /** Whether Epic Fight's camera over the shoulder is the third person now. */
    public static boolean isOn() {
        return ClientConfig.getTpsActivationType() == ClientConfig.TPSActivationType.ALWAYS;
    }

    /** Why the camera cannot be switched on, or null: Epic Fight keeps its own camera off beside a mod that brings one. */
    @Nullable
    public static String whyNot() {
        EpicFightTpsCameraDisabledReason reason = EpicFightTpsCameraDisableState.getReason();
        return reason == null ? null : "Epic Fight's camera is off beside the mod " + reason.getModName();
    }

    /** Why a button for the camera's place does nothing, or null. */
    @Nullable
    public static String whyNoPlace() {
        return isOn() ? whyNot() : "First switch the shoulder camera on";
    }

    /**
     * On: the third person from behind, over the shoulder, at the mod's place unless a player has chosen one. Off: what Epic Fight's
     * setting was before, which is over the shoulder only while aiming unless the player changed it.
     */
    public static void flip() {
        if (isOn()) {
            // While this camera still shows, Epic Fight takes the state back. In the first person it does not, and keeps the body
            // following, which changes nothing: without this camera Epic Fight asks the state only while he aims, and then he follows anyway.
            EpicFightCameraAPI.getInstance().setCouplingState(false);
            keep(before);
        } else {
            before = ClientConfig.getTpsActivationType();
            keep(ClientConfig.TPSActivationType.ALWAYS);
            Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK);
            if (ShoulderView.isEpicFightsOwn(ClientConfig.cameraHorizontalLocation, ClientConfig.cameraVerticalLocation)) {
                // Nobody has moved it yet: it begins at the mod's place and not a block beside him.
                place(ShoulderView.SHOULDER);
            }
        }
    }

    private static void keep(ClientConfig.TPSActivationType type) {
        // Epic Fight reads its file only when it is loaded and marks this field as its own; there is no other way to say it now.
        ClientConfig.tpsType = type;
        ClientConfig.TPS_TYPE.set(type);
        ClientConfig.TPS_TYPE.save();
    }

    public static boolean isLeft() {
        return ShoulderView.isLeft(ClientConfig.cameraHorizontalLocation);
    }

    /** Puts the camera over this shoulder, as far beside the head as it was. */
    public static void shoulder(boolean left) {
        place(ShoulderView.besideSteps(beside(), left), ClientConfig.cameraVerticalLocation, ClientConfig.cameraZoom);
    }

    public static boolean bodyFollows() {
        return bodyFollows;
    }

    public static void flipBody() {
        bodyFollows = !bodyFollows;
        HudPositions.setLook(KeptView.BODY_ID, KeptView.bodyWord(bodyFollows));
        HudPositions.save();
    }

    public static boolean isAt(ShoulderView.Place place) {
        return place.isAt(ClientConfig.cameraHorizontalLocation, ClientConfig.cameraVerticalLocation, ClientConfig.cameraZoom);
    }

    /** One of the places with a name, over the shoulder the camera is at. */
    public static void place(ShoulderView.Place place) {
        place(ShoulderView.besideSteps(place.beside(), isLeft()), ShoulderView.aboveSteps(place.above()), ShoulderView.behindSteps(place.behind()));
    }

    public static double beside() {
        return ShoulderView.beside(ClientConfig.cameraHorizontalLocation);
    }

    public static double above() {
        return ShoulderView.above(ClientConfig.cameraVerticalLocation);
    }

    public static double behind() {
        return ShoulderView.behind(ClientConfig.cameraZoom);
    }

    public static void beside(double blocks) {
        place(ShoulderView.besideSteps(blocks, isLeft()), ClientConfig.cameraVerticalLocation, ClientConfig.cameraZoom);
    }

    public static void above(double blocks) {
        place(ClientConfig.cameraHorizontalLocation, ShoulderView.aboveSteps(blocks), ClientConfig.cameraZoom);
    }

    public static void behind(double blocks) {
        place(ClientConfig.cameraHorizontalLocation, ClientConfig.cameraVerticalLocation, ShoulderView.behindSteps(blocks));
    }

    /**
     * Epic Fight reads its file only when the game starts, so the numbers are set in both places: the ones the camera asks in every
     * picture, and the ones in the file.
     */
    private static void place(int besideSteps, int aboveSteps, int behindSteps) {
        ClientConfig.cameraHorizontalLocation = besideSteps;
        ClientConfig.cameraVerticalLocation = aboveSteps;
        ClientConfig.cameraZoom = behindSteps;
        ClientConfig.CAMERA_HORIZONTAL_LOCATION.set(besideSteps);
        ClientConfig.CAMERA_VERTICAL_LOCATION.set(aboveSteps);
        ClientConfig.CAMERA_ZOOM.set(behindSteps);
        ClientConfig.CAMERA_ZOOM.save();
    }

    /**
     * Client commands, because all of this is the client's alone. NeoForge tries a typed command here first and sends it to the
     * server when the client does not know it, so every other {@code /sorcery test} word still reaches the server (as in
     * {@code client/dig/BattleDig}).
     */
    private static void registerCommand(RegisterClientCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> camera = Commands.literal("camera").executes(context -> say(context.getSource(), tried(ShoulderCamera::flip, whyNot())))
            .then(Commands.literal("left").executes(context -> say(context.getSource(), tried(() -> shoulder(true), whyNoPlace()))))
            .then(Commands.literal("right").executes(context -> say(context.getSource(), tried(() -> shoulder(false), whyNoPlace()))))
            .then(Commands.literal("body").executes(context -> say(context.getSource(), tried(ShoulderCamera::flipBody, whyNoPlace()))))
            .then(Commands.literal("close").executes(context -> say(context.getSource(), tried(() -> place(ShoulderView.CLOSE), whyNoPlace()))))
            .then(Commands.literal("shoulder").executes(context -> say(context.getSource(), tried(() -> place(ShoulderView.SHOULDER), whyNoPlace()))))
            .then(Commands.literal("high").executes(context -> say(context.getSource(), tried(() -> place(ShoulderView.HIGH), whyNoPlace()))))
            .then(number("behind", ShoulderCamera::behind))
            .then(number("beside", ShoulderCamera::beside))
            .then(number("above", ShoulderCamera::above));
        event.getDispatcher().register(Commands.literal("sorcery")
            .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.literal("test")
                .requires(source -> source.hasPermission(Commands.LEVEL_GAMEMASTERS))
                .then(camera)));
    }

    /** A word with a number of blocks after it. A number outside of what Epic Fight allows becomes the nearest one inside. */
    private static LiteralArgumentBuilder<CommandSourceStack> number(String word, DoubleConsumer set) {
        return Commands.literal(word).then(Commands.argument("blocks", DoubleArgumentType.doubleArg())
            .executes(context -> say(context.getSource(), tried(() -> set.accept(DoubleArgumentType.getDouble(context, "blocks")), whyNoPlace()))));
    }

    /** Does it unless something is in the way. @return what is so now, or why nothing happened */
    private static String tried(Runnable change, @Nullable String problem) {
        if (problem != null) {
            return problem + ".";
        }
        change.run();
        return now();
    }

    /** One short line that says what is so now. */
    static String now() {
        if (!isOn()) {
            return "The shoulder camera is off.";
        }
        // No numbers in the chat: the bars of the tab "View" show them.
        return "The shoulder camera is on: " + (isLeft() ? "left" : "right") + " shoulder, the body " + (bodyFollows ? "follows the crosshair." : "is free.");
    }

    private static int say(CommandSourceStack source, String line) {
        source.sendSuccess(() -> Component.literal(line), false);
        return 1;
    }
}
