package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.shaders.AbstractUniform;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import com.sorcery.epicfightsorcery.client.hitstop.HitStopClient;
import javax.annotation.Nullable;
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

/**
 * The picture while a Black Flash holds the two fighters. They become black figures with a bright edge. For the two themselves the
 * world goes too: one picture as if on paper, one of light on black, and then it stands dark red until they are let go. Everybody
 * else sees the world as it is, for only the two are held.
 * <p>
 * It changes the picture of the world before the effects are drawn, so rings and bolts keep their colours. Which pixels belong to
 * a fighter it learns from how far away they are: whatever stands in the box round his body.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class BlackFlashView {

    private static final double TICKS_PER_SECOND = 20.0;
    /** Seconds of each of the two hard pictures at the start. */
    private static final double HARD_PICTURE = 0.05;
    /** The share of the hold after which the colours come back, and how long that takes in seconds. */
    private static final double BACK_FROM = 0.9;
    private static final double COMES_BACK = 0.3;
    private static final double LINES_FOR = 0.4;
    /** Arms and legs reach out of the box of a body, by so many blocks. The floor under it is not he. */
    private static final double REACHES_OUT = 0.55;
    private static final double OVER_THE_FLOOR = 0.03;
    /** The share of the picture that is cut off at each side when the camera has come nearest. */
    private static final double COMES_NEARER = 0.05;

    /** The Black Flash that is seen now. A new one takes its place, but that of two others never takes the place of his own. */
    private record Flash(Entity attacker, Entity target, Vec3 place, double hold, double from, boolean his) {}

    @Nullable private static ShaderInstance shader;
    @Nullable private static Flash flash;
    /** Client ticks while the game was not paused. */
    private static long ticks;

    public BlackFlashView(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> PictureShader.register(event, "black_flash", loaded -> shader = loaded));
        NeoForge.EVENT_BUS.addListener(BlackFlashView::onClientTick);
        // After the colours that go near death, or his dark red would turn grey.
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, BlackFlashView::onRenderLevel);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> {
            flash = null;
            BlackFlashMark.forgetAll();
        });
    }

    /** @param hold seconds the two are held */
    static void begins(Entity attacker, Entity target, Vec3 place, double hold, float partialTick) {
        Entity viewer = Minecraft.getInstance().player;
        boolean his = viewer == attacker || viewer == target;
        if (his || flash == null || !flash.his()) {
            flash = new Flash(attacker, target, place, hold, ticks + partialTick, his);
        }
    }

    /** Has this one struck a Black Flash, and are the two still held? Nothing on him is blue or violet then. */
    static boolean isHeldBy(Entity attacker, float partialTick) {
        return flash != null && flash.attacker() == attacker && seconds(flash, partialTick) < flash.hold();
    }

    /** The share of the picture that is cut off at each side: slowly nearer for as long as the two are held. */
    static double push(float partialTick) {
        if (flash == null || !flash.his() || !EffectSwitches.FLASH_VIEW.isOn()) {
            return 0.0;
        }
        double held = seconds(flash, partialTick) / Math.max(flash.hold(), 0.01);
        return held < 1.0 ? COMES_NEARER * Math.pow(Math.max(0.0, held), 0.7) : 0.0;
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
        if (flash != null && (flash.target().level() != minecraft.level || seconds(flash, 0.0F) > flash.hold() * BACK_FROM + COMES_BACK)) {
            flash = null;
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS || flash == null || shader == null || !EffectSwitches.FLASH_VIEW.isOn()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        double seconds = seconds(flash, partialTick);
        // The game's setting against lightning flashes takes the two hard pictures away, and the flicker of the edge.
        boolean calm = Minecraft.getInstance().options.hideLightningFlash().get();
        double look = calm ? 2.0 : seconds / HARD_PICTURE;
        if (!flash.his()) {
            look = calm ? 2.0 : 2.0 + look;
        }
        Vec3 eye = event.getCamera().getPosition();
        Matrix4f toPicture = new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        Vector4f center = toPicture.transform(new Vector4f((float) (flash.place().x - eye.x), (float) (flash.place().y - eye.y), (float) (flash.place().z - eye.z), 1.0F));
        shader.safeGetUniform("Center").set(0.5F + 0.5F * center.x / Math.max(center.w, 0.01F), 0.5F + 0.5F * center.y / Math.max(center.w, 0.01F));
        shader.safeGetUniform("ToWorld").set(toPicture.invert(new Matrix4f()));
        box(flash.target(), eye, partialTick, "OneLow", "OneHigh", shader);
        box(flash.attacker(), eye, partialTick, "OtherLow", "OtherHigh", shader);
        shader.safeGetUniform("Look").set((float) look);
        shader.safeGetUniform("World").set(flash.his() ? 1.0F : 0.0F);
        shader.safeGetUniform("Back").set((float) Mth.clamp((seconds - flash.hold() * BACK_FROM) / COMES_BACK, 0.0, 1.0));
        shader.safeGetUniform("Lines").set((float) (0.6 * Mth.clamp(1.0 - seconds / LINES_FOR, 0.0, 1.0)));
        PictureShader.change(shader, true);
    }

    private static void box(Entity fighter, Vec3 eye, float partialTick, String low, String high, ShaderInstance shader) {
        AABB body = fighter.getBoundingBox().move(HitStopClient.shownAt(fighter, partialTick).subtract(fighter.position())).move(eye.reverse());
        set(shader.safeGetUniform(low), body.minX - REACHES_OUT, body.minY + OVER_THE_FLOOR, body.minZ - REACHES_OUT);
        set(shader.safeGetUniform(high), body.maxX + REACHES_OUT, body.maxY + REACHES_OUT, body.maxZ + REACHES_OUT);
    }

    private static void set(AbstractUniform uniform, double x, double y, double z) {
        uniform.set((float) x, (float) y, (float) z);
    }
}
