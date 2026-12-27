package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Keeps the effects that are seen right now and draws them, all in one go, after the game's own particles.
 * <p>
 * They are no vanilla particles for one reason: a particle waits for the next tick before it is seen, up to a twentieth of a
 * second, and the picture of a blow has to stand there in the very frame in which the fighters are held.
 * <p>
 * Everything here runs on the game's main client thread. {@code dist = Dist.CLIENT} makes NeoForge
 * load this class only on a game client.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class DrawnEffects {

    private static final float TICKS_PER_SECOND = 20.0F;
    /** More at once than any fight shows. Beyond that no new one begins, so nothing can pile up. */
    private static final int MOST = 256;

    /** @param from the moment it began, in ticks like {@link #ticks} */
    private record Running(DrawnEffect effect, double from) {}

    private static final List<Running> RUNNING = new ArrayList<>();
    /** Have begun since the last picture. One effect may start another while it is drawn, and the list above must not change then. */
    private static final List<Running> BEGUN = new ArrayList<>();
    /** Client ticks while the game was not paused. */
    private static long ticks;

    public DrawnEffects() {
        NeoForge.EVENT_BUS.addListener(DrawnEffects::onClientTick);
        NeoForge.EVENT_BUS.addListener(DrawnEffects::afterParticles);
        NeoForge.EVENT_BUS.addListener(DrawnEffects::onLoggingOut);
    }

    /**
     * @param partialTick of the picture in which it begins
     * @return false when there are too many already, and it is not drawn
     */
    static boolean start(DrawnEffect effect, float partialTick) {
        return RUNNING.size() + BEGUN.size() < MOST && BEGUN.add(new Running(effect, ticks + partialTick));
    }

    /** Is somebody still in the world that is drawn, and alive? Else the effects at his body end. */
    static boolean isThere(Entity somebody) {
        return !somebody.isRemoved() && somebody.isAlive() && somebody.level() == Minecraft.getInstance().level;
    }

    /** "Pre", as in {@code client/hitstop/HitStopClient}: the tick and the picture after it have the same time. */
    private static void onClientTick(ClientTickEvent.Pre event) {
        if (!Minecraft.getInstance().isPaused()) {
            ticks++;
        }
    }

    private static void afterParticles(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        RUNNING.addAll(BEGUN);
        BEGUN.clear();
        if (RUNNING.isEmpty()) {
            return;
        }
        float partialTick = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buffers = Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer corners = buffers.getBuffer(EffectSheet.RENDER_TYPE);
        Brush brush = new Brush(corners, event.getCamera());
        RUNNING.removeIf(running -> !running.effect().draw(brush, Math.max(0.0F, (float) (ticks + partialTick - running.from()) / TICKS_PER_SECOND), partialTick));
        buffers.endBatch(EffectSheet.RENDER_TYPE);
        brush.finish(buffers);
    }

    /** Leaving a world: the places of its effects mean nothing in the next one. */
    private static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        RUNNING.clear();
        BEGUN.clear();
    }
}
