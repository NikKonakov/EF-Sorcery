package com.sorcery.epicfightsorcery.client.fx;

import com.sorcery.epicfightsorcery.EpicFightSorcery;
import javax.annotation.Nullable;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Near death the world loses its colours, and the effects do not: it is done when the world and everybody in it are drawn and
 * the effects are not yet. What the colours of the effects say has to be read best in that moment. How much says
 * {@link ScreenSigns}.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class FadingColors {

    private static final float HARDLY = 0.01F;

    @Nullable private static ShaderInstance shader;

    public FadingColors(IEventBus modBus) {
        modBus.addListener((RegisterShadersEvent event) -> PictureShader.register(event, "fading_colors", loaded -> shader = loaded));
        NeoForge.EVENT_BUS.addListener(FadingColors::onRenderLevel);
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        float grey = event.getStage() == RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS ? ScreenSigns.lostColors() : 0.0F;
        if (shader != null && grey > HARDLY) {
            shader.safeGetUniform("Grey").set(grey);
            PictureShader.change(shader, false);
        }
    }
}
