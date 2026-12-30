package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.ui.HudSpots;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.core.config.ProfileNumber;
import com.sorcery.epicfightsorcery.core.config.SorceryConfig;
import com.sorcery.epicfightsorcery.core.data.SorceryPlayers;
import com.sorcery.epicfightsorcery.core.data.SorceryView;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;

/**
 * What only the player himself is told, at the edge of his picture, with the camera in his eyes or behind his shoulder: his heart
 * at low health, the side a blow came from, that his cursed energy runs out, that his Focus is full, the gauge of Black Flash, that he is in
 * the Zone, a new step, and the push of his own heavy blow. Crimson is his body, violet his energy, blue his Focus.
 * <p>
 * It lies under the interface, and the middle of the picture stays free but for the sparks before a Black Flash.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class ScreenSigns {

    private static final double TICK = 0.05;
    /** The share of the pool below which spending shows that it runs out. */
    private static final float RUNS_OUT = 0.20F;
    private static final float EMPTY = 0.01F;
    private static final double RUNS_OUT_LASTS = 1.4;
    private static final double EMPTY_LASTS = 0.6;
    private static final double FULL_LASTS = 1.0;
    private static final double SIDE_LASTS = 0.6;
    private static final double RING_LASTS = 0.5;
    /** A blow from closer to straight ahead than this, in degrees, needs no mark: he sees who struck. */
    private static final float SEEN_AHEAD = 40.0F;
    /** How far the picture goes in with his own heavy blow, for each twentieth of a second. */
    private static final double[] PUSH = {0.055, 0.085, 0.060, 0.035, 0.018, 0.008};

    private static final ScreenEdge EDGE = new ScreenEdge();
    private static final LowHealthSign HEART = new LowHealthSign();
    private static final ZoneWire WIRE = new ZoneWire();
    private static final EdgeLightning LIGHTNING = new EdgeLightning();
    /** Counts on in every tick that is not paused. */
    private static long ticks;
    /** When each sign began, in ticks. */
    private static double runsOutFrom = Double.NEGATIVE_INFINITY;
    private static double emptyFrom = Double.NEGATIVE_INFINITY;
    private static double fullFrom = Double.NEGATIVE_INFINITY;
    private static double sideFrom = Double.NEGATIVE_INFINITY;
    private static double stepFrom = Double.NEGATIVE_INFINITY;
    private static double pushFrom = Double.NEGATIVE_INFINITY;
    /** Where the last blow came from, seen from the middle of the picture. */
    private static double sideX;
    private static double sideY;
    /** Whom the numbers of the tick before belong to; after a respawn or in another world he is a new object. */
    @Nullable private static LocalPlayer known;
    /** His numbers had come from the server: a client that knows nothing yet takes the pool for full and the Focus for empty. */
    private static boolean knownNumbers;
    private static float lastEnergy;
    private static float lastFocus;
    private static int lastHurt;

    public ScreenSigns() {
        UiBuilder.element("screen_signs")
            .name("ui.epicfight_sorcery.screen_signs")
            .wholeScreen(HudSpots.BARS)
            .above(VanillaGuiLayers.CAMERA_OVERLAYS)
            .shownWhen(() -> Minecraft.getInstance().player != null)
            .draw((graphics, size) -> render(graphics))
            .register();
        NeoForge.EVENT_BUS.addListener(ScreenSigns::onClientTick);
        NeoForge.EVENT_BUS.addListener(ScreenSigns::onFieldOfView);
    }

    /** His own blow was one of the heavy ones. */
    static void heavyBlow() {
        pushFrom = now(0.0F);
    }

    /** He has reached a new step. */
    static void newStep() {
        stepFrom = now(0.0F);
    }

    /** How much of its colours the world has lost, 0 to 1. */
    static float lostColors() {
        return EffectSwitches.COLORS.isOn() ? (float) HEART.lostColors() : 0.0F;
    }

    private static double now(float partialTick) {
        return ticks + partialTick;
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        if (player == null || minecraft.isPaused()) {
            if (player == null) {
                known = null;
                HEART.forget();
            }
            return;
        }
        ticks++;
        boolean hurts = !player.isCreative() && !player.isSpectator();
        HEART.update(hurts ? player.getHealth() / Math.max(1.0F, player.getMaxHealth()) : 1.0F, TICK);

        SorceryView view = SorceryPlayers.view(player);
        float capacity = SorceryConfig.SPEC.isLoaded() ? SorceryConfig.BALANCE.number(ProfileNumber.CE_CAPACITY) : 0.0F;
        float energy = view.isSorcerer() && capacity > 0.0F ? view.cursedEnergy() / capacity : 1.0F;
        if (known == player) {
            if (knownNumbers && energy < lastEnergy && energy < RUNS_OUT) {
                if (energy > EMPTY) {
                    runsOutFrom = now(0.0F);
                } else if (lastEnergy > EMPTY) {
                    emptyFrom = now(0.0F);
                }
            }
            if (knownNumbers && view.focus() >= 1.0F && lastFocus < 1.0F) {
                fullFrom = now(0.0F);
            }
            if (player.hurtTime > lastHurt) {
                blowFrom(player, player.getLastDamageSource());
            }
        }
        known = player;
        knownNumbers = view.isSorcerer();
        lastEnergy = energy;
        lastFocus = view.focus();
        lastHurt = player.hurtTime;
    }

    private static void blowFrom(LocalPlayer player, @Nullable DamageSource source) {
        Vec3 place = source == null ? null : source.getSourcePosition();
        if (place == null) {
            return; // A fall, hunger, poison.
        }
        Vec3 there = place.subtract(player.position());
        if (there.horizontalDistanceSqr() < 0.01) {
            return;
        }
        // To the right of where the picture looks is above 0.
        float angle = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-there.x, there.z)) - Minecraft.getInstance().gameRenderer.getMainCamera().getYRot());
        if (Math.abs(angle) > SEEN_AHEAD) {
            sideX = Math.sin(Math.toRadians(angle));
            sideY = -Math.cos(Math.toRadians(angle));
            sideFrom = now(0.0F);
        }
    }

    private static void render(GuiGraphics graphics) {
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        double now = now(partialTick);
        double seconds = now * TICK;
        EDGE.begin(graphics);
        if (EffectSwitches.HEART.isOn() && HEART.edge() > 0.02) {
            EDGE.closes(EffectColors.BLOOD, HEART.edge(), HEART.deep());
        }
        // The picture before and in a Black Flash is black, red and white.
        if (EffectSwitches.ENERGY_EDGE.isOn() && !BlackFlashView.isGrey()) {
            energy(share(now, runsOutFrom, RUNS_OUT_LASTS), share(now, emptyFrom, EMPTY_LASTS), share(now, fullFrom, FULL_LASTS), seconds);
        }
        if (known != null) {
            boolean isDark = BlackFlashSparks.isDark(partialTick);
            if (!isDark && !BlackFlashView.isGrey()) {
                double zone = EffectSwitches.ZONE_WIRE.isOn() ? FlashSigns.secondsOfTheZone(known, partialTick) : 0.0;
                boolean calm = !BlackFlashView.showsHardPictures();
                double ink = FlashSigns.inTheCorners(known, partialTick);
                if (EffectSwitches.ONE_LIGHTNING.isOn()) {
                    LIGHTNING.draw(EDGE, zone, ink, seconds, calm);
                } else {
                    WIRE.draw(EDGE, zone, seconds, calm);
                    if (ink > 0.0) {
                        EDGE.bolts(ink, seconds);
                    }
                }
            }
            BlackFlashSparks.overThePicture(EDGE, partialTick);
        }
        double side = share(now, sideFrom, SIDE_LASTS);
        if (EffectSwitches.SIDE.isOn() && side < 1.0) {
            EDGE.bow(EffectColors.BLOOD, side < 0.2 ? 1.0 : 1.0 - Math.pow((side - 0.2) / 0.8, 1.4), sideX, sideY);
        }
        double step = share(now, stepFrom, RING_LASTS);
        if (EffectSwitches.NEW_STEP.isOn() && step < 1.0) {
            EDGE.ring(EffectColors.STEP_YELLOW, 0.8 * Math.pow(1.0 - step, 0.7), 1.5 - 0.55 * step);
        }
        EDGE.end(graphics);
    }

    /** Each of the three from 0, when it begins, to 1, when it is over. */
    private static void energy(double runsOut, double empty, double full, double seconds) {
        if (runsOut < 1.0) {
            // The less there is left, the lower the fire.
            double power = Math.pow(1.0 - runsOut, 0.7) * (0.45 + 0.55 * Math.min(1.0F, lastEnergy / RUNS_OUT)) * (0.9 + 0.1 * Math.sin(seconds * 9.0));
            EDGE.tongues(ScreenEdge.Side.BOTTOM, EffectColors.CURSED_ENERGY, power, 0.34, 11.0, true, seconds);
            EDGE.tongues(ScreenEdge.Side.LEFT, EffectColors.CURSED_ENERGY, power * 0.7, 0.10, 9.0, false, seconds);
            EDGE.tongues(ScreenEdge.Side.RIGHT, EffectColors.CURSED_ENERGY, power * 0.7, 0.10, 9.0, false, seconds);
        }
        if (empty < 1.0) {
            EDGE.tongues(ScreenEdge.Side.BOTTOM, EffectColors.ASH, 0.5 * Math.sin(Math.PI * empty), 0.20, 9.0, true, seconds);
        }
        if (full < 1.0) {
            double power = Math.min(1.0, full * 6.0) * (1.0 - Math.max(0.0, full - 0.45) / 0.55);
            EDGE.tongues(ScreenEdge.Side.BOTTOM, EffectColors.FOCUS, power, 0.40, 11.0, true, seconds);
        }
    }

    private static double share(double now, double from, double lasts) {
        return Math.min(1.0, (now - from) * TICK / lasts);
    }

    /** With a beat of the heart and with his own heavy blow the picture goes a little way in. The game's setting for distortions turns it down. */
    private static void onFieldOfView(ViewportEvent.ComputeFov event) {
        double in = EffectSwitches.HEART.isOn() ? HEART.push() : 0.0;
        double twentieths = now((float) event.getPartialTick()) - pushFrom;
        if (EffectSwitches.PUSH.isOn() && twentieths >= 0.0 && twentieths < PUSH.length) {
            in += PUSH[(int) twentieths];
        }
        in += BlackFlashView.push((float) event.getPartialTick());
        in *= Minecraft.getInstance().options.screenEffectScale().get();
        // The hand keeps its size: it is drawn with an angle of its own.
        if (in > 0.0 && event.usedConfiguredFov()) {
            double half = Math.toRadians(event.getFOV() / 2.0);
            event.setFOV(2.0 * Math.toDegrees(Math.atan(Math.tan(half) * (1.0 - 2.0 * in))));
        }
    }
}
