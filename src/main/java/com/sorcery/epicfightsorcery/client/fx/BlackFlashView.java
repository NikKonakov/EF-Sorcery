package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.shaders.AbstractUniform;
import com.mojang.logging.LogUtils;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import javax.annotation.Nullable;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.GL11;
import org.slf4j.Logger;

/**
 * The picture while a Black Flash holds the two fighters. They become black figures with a bright edge. For the two themselves the
 * world goes too: one picture as if on paper, one of light on black, and then it stands grey and nearly dark until they are let go. Only what
 * is red stays red, and red light falls from the place of the blow; so the bolts are the brightest thing in it. Everybody
 * else sees the world as it is, for only the two are held. Where sparks have announced the blow ({@link BlackFlashSparks}), the pictures of
 * paper and of light stand before it, and the blow begins at once with the grey one.
 * <p>
 * It changes the picture of the world before the effects are drawn, so rings and bolts keep their colours. Which pixels belong to
 * a fighter it learns from how far away they are: whatever stands in the box round his body.
 * <p>
 * The first picture of every world is drawn with it too, and nobody sees that ({@link #drawUnseen}).
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class BlackFlashView {

    private static final double TICKS_PER_SECOND = 20.0;
    /** Seconds of one picture of the flickering edge. */
    private static final double FLICKER = 0.05;
    /** The share of the hold after which the colours come back, and how long that takes in seconds. */
    private static final double BACK_FROM = 0.9;
    private static final double COMES_BACK = 0.3;
    /** With so much of its colours the world is no longer grey. */
    private static final double HARDLY_GREY = 0.5;
    private static final double LINES_FOR = 0.4;
    private static final double LINES_AT_FIRST = 0.6;
    /** An even number of pictures, so that the edge then stands in red. */
    private static final double FLICKERS_FOR = 0.401;
    /** Arms and legs reach out of the box of a body, by so many blocks. The floor under it is not he. */
    private static final double REACHES_OUT = 0.55;
    private static final double OVER_THE_FLOOR = 0.03;
    /** The share of the picture that is cut off at each side when the camera has come nearest. */
    private static final double COMES_NEARER = 0.05;

    /**
     * The Black Flash that is seen now. A new one takes its place, but that of two others never takes the place of his own.
     *
     * @param announced its hard pictures have stood before the blow already ({@link BlackFlashSparks})
     */
    private record Flash(Entity attacker, Entity target, Vec3 place, double hold, double from, boolean his, boolean announced) {}

    private static final Logger LOGGER = LogUtils.getLogger();

    @Nullable private static ShaderInstance shader;
    /** The graphics card has drawn with this shader since the world was entered ({@link #drawUnseen}). */
    private static boolean hasDrawn;
    @Nullable private static Flash flash;
    /** In the picture that is being drawn. */
    private static boolean greyNow;
    private static boolean onPaperNow;
    private static boolean onBlackNow;
    /** Client ticks while the game was not paused. */
    private static long ticks;

    public BlackFlashView(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> PictureShader.register(event, "black_flash", loaded -> {
            shader = loaded;
            hasDrawn = false;
        }));
        NeoForge.EVENT_BUS.addListener(BlackFlashView::onClientTick);
        // After the game's own particles, which go grey with the world, and before the effects of this mod, which are the bright ones.
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, BlackFlashView::onRenderLevel);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            flash = null;
            hasDrawn = false;
            BlackFlashMark.forgetAll();
        });
    }

    /** @param hold seconds the two are held */
    static void begins(Entity attacker, Entity target, Vec3 place, double hold, float partialTick) {
        Entity viewer = Minecraft.getInstance().player;
        boolean his = viewer == attacker || viewer == target;
        if (his || flash == null || !flash.his()) {
            flash = new Flash(attacker, target, place, hold, ticks + partialTick, his, BlackFlashSparks.announced(attacker.getId()));
        }
    }

    /** Has this one struck a Black Flash, and are the two still held? Nothing on him is blue or violet then. */
    static boolean isHeldBy(Entity attacker, float partialTick) {
        return flash != null && flash.attacker() == attacker && seconds(flash, partialTick) < flash.hold();
    }

    /**
     * Nothing blue or violet is drawn on this one now: he strikes a Black Flash, or the picture of the player at this computer is dark because of one. That
     * picture is black, red and white.
     */
    static boolean hidesEnergy(Entity somebody, float partialTick) {
        return isHeldBy(somebody, partialTick) || greyNow;
    }

    /** False with the game's setting against lightning flashes. */
    static boolean showsHardPictures() {
        return !Minecraft.getInstance().options.hideLightningFlash().get();
    }

    /** The share of the picture that is cut off at each side: slowly nearer for as long as the two are held. */
    static double push(float partialTick) {
        if (flash == null || !flash.his() || !EffectSwitches.FLASH_VIEW.isOn()) {
            return 0.0;
        }
        double held = seconds(flash, partialTick) / Math.max(flash.hold(), 0.01);
        return held < 1.0 ? COMES_NEARER * Math.pow(Math.max(0.0, held), 0.7) : 0.0;
    }

    /** Seconds in which the game was not paused. */
    static double now(float partialTick) {
        return (ticks + partialTick) / TICKS_PER_SECOND;
    }

    /** Is the world grey for the player at this computer? Whatever an effect takes from the ground is grey then too. */
    public static boolean isGrey() {
        return greyNow;
    }

    /** Does he see the first of the two hard pictures of outlines? */
    public static boolean isOnPaper() {
        return onPaperNow;
    }

    public static boolean isOnBlack() {
        return onBlackNow;
    }

    private static double seconds(Flash flash, float partialTick) {
        return (ticks + partialTick - flash.from()) / TICKS_PER_SECOND;
    }

    private static void onClientTick(ClientTickEvent.Pre event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.isPaused()) {
            return;
        }
        ticks++;
        BlackFlashSparks.onClientTick();
        if (flash != null && (flash.target().level() != minecraft.level || seconds(flash, 0.0F) > flash.hold() * BACK_FROM + COMES_BACK)) {
            flash = null;
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        greyNow = false;
        onPaperNow = false;
        onBlackNow = false;
        if (shader == null || !EffectSwitches.FLASH_VIEW.isOn()) {
            return;
        }
        if (!hasDrawn) {
            drawUnseen(shader);
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        if (flash == null || !flash.his()) {
            BlackFlashSparks.Picture before = BlackFlashSparks.picture(partialTick);
            if (before != null) {
                boolean grey = before.look() == BlackFlashSparks.Look.GREY;
                show(shader, event, partialTick, before.fighter(), before.enemy(), before.place(), before.look() == BlackFlashSparks.Look.PAPER ? 0.0 : grey ? 2.0 : 1.0,
                    true, before.back(), grey ? 0.0 : LINES_AT_FIRST, 0.0);
            }
            if (before != null || flash == null) {
                return;
            }
        }
        double seconds = seconds(flash, partialTick);
        // The game's setting against lightning flashes takes the two hard pictures away, and the flicker of the edge.
        boolean calm = !showsHardPictures();
        // Its edge flickers only as the blow lands: for the whole of a long hold it would tire the eyes.
        boolean hasHardPictures = !calm && flash.his() && !flash.announced();
        double each = EffectSwitches.SPARKS_LAST.value();
        double afterThem = hasHardPictures ? seconds - 2.0 * each : seconds;
        double look = calm ? 2.0 : afterThem < 0.0 ? seconds / each : 2.0 + Math.min(afterThem, FLICKERS_FOR) / FLICKER;
        show(shader, event, partialTick, flash.attacker(), flash.target(), flash.place(), look, flash.his(),
            Mth.clamp((seconds - flash.hold() * BACK_FROM) / COMES_BACK, 0.0, 1.0), LINES_AT_FIRST * Mth.clamp(1.0 - afterThem / LINES_FOR, 0.0, 1.0),
            calm || !flash.his() || !EffectSwitches.FLASH_TORN.isOn() ? 0.0 : FlashLook.torn(seconds));
    }

    /**
     * The picture as it is, once through the shader: neither the world nor a figure changes. A graphics card may prepare a shader only when something is
     * first drawn with it, and the game stands still for that long. The first dark picture comes a moment before the blow, and while the player's own game
     * stands the server has him a step behind and lets the fist end before the enemy. Here it happens while the world is still loading.
     */
    private static void drawUnseen(ShaderInstance shader) {
        // Waits for the graphics card before and after, or the time in the log would leave out its part.
        GL11.glFinish();
        long began = Util.getNanos();
        nobodyIn(shader);
        shader.safeGetUniform("Look").set(2.0F);
        shader.safeGetUniform("World").set(0.0F);
        shader.safeGetUniform("Back").set(1.0F);
        shader.safeGetUniform("Lines").set(0.0F);
        shader.safeGetUniform("Torn").set(0.0F);
        PictureShader.change(shader, true);
        GL11.glFinish();
        hasDrawn = true;
        LOGGER.info("Black Flash: the dark picture was drawn once, unseen. The first drawing took {} ms", (Util.getNanos() - began) / 1_000_000L);
    }

    /** Has the shader been drawn with, so that its first use is not in a fight? */
    public static boolean isReady() {
        return hasDrawn;
    }

    /** @param look which picture it is, as in the shader; the others are its {@code World}, {@code Back}, {@code Lines} and {@code Torn} */
    private static void show(ShaderInstance shader, RenderLevelStageEvent event, float partialTick, Entity attacker, Entity target, Vec3 place, double look, boolean world, double back, double lines, double torn) {
        greyNow = world && back < HARDLY_GREY;
        onPaperNow = world && look < 1.0;
        onBlackNow = world && look >= 1.0 && look < 2.0;
        placeOf(shader, event, partialTick, attacker, target, place);
        shader.safeGetUniform("Look").set((float) look);
        shader.safeGetUniform("World").set(world ? 1.0F : 0.0F);
        shader.safeGetUniform("Back").set((float) back);
        shader.safeGetUniform("Lines").set((float) lines);
        shader.safeGetUniform("Torn").set((float) torn);
        PictureShader.change(shader, true);
    }

    /** For a shader that finds figures ({@code shaders/include/figures.glsl}): boxes that end before they begin, so nothing stands in them. */
    static void nobodyIn(ShaderInstance shader) {
        for (String fighter : new String[] {"One", "Other"}) {
            set(shader.safeGetUniform(fighter + "Low"), 1.0, 1.0, 1.0);
            set(shader.safeGetUniform(fighter + "High"), -1.0, -1.0, -1.0);
        }
    }

    /**
     * Tells such a shader where the two fighters stand, and where in the picture the blow is.
     *
     * @return how far before the eyes the blow is, in blocks
     */
    static double placeOf(ShaderInstance shader, RenderLevelStageEvent event, float partialTick, Entity attacker, Entity target, Vec3 place) {
        Vec3 eye = event.getCamera().getPosition();
        Matrix4f toPicture = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        Vector4f center = toPicture.transform(new Vector4f((float) (place.x - eye.x), (float) (place.y - eye.y), (float) (place.z - eye.z), 1.0F));
        shader.safeGetUniform("Center").set(0.5F + 0.5F * center.x / Math.max(center.w, 0.01F), 0.5F + 0.5F * center.y / Math.max(center.w, 0.01F));
        shader.safeGetUniform("ToWorld").set(toPicture.invert(new Matrix4f()));
        box(target, eye, partialTick, "OneLow", "OneHigh", shader);
        box(attacker, eye, partialTick, "OtherLow", "OtherHigh", shader);
        return center.w;
    }

    private static void box(Entity fighter, Vec3 eye, float partialTick, String low, String high, ShaderInstance shader) {
        AABB body = fighter.getBoundingBox().move(HitStopClient.shownAt(fighter, partialTick).subtract(fighter.position())).move(eye.reverse());
        set(shader.safeGetUniform(low), body.minX - REACHES_OUT, body.minY + OVER_THE_FLOOR, body.minZ - REACHES_OUT);
        set(shader.safeGetUniform(high), body.maxX + REACHES_OUT, body.maxY + REACHES_OUT, body.maxZ + REACHES_OUT);
    }

    static void set(AbstractUniform uniform, double x, double y, double z) {
        uniform.set((float) x, (float) y, (float) z);
    }
}
