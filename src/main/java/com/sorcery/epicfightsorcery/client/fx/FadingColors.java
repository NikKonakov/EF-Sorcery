package com.sorcery.epicfightsorcery.client.fx;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.sorcery.epicfightsorcery.EpicFightSorcery;
import java.io.IOException;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Near death the world loses its colours, and the effects do not: it is done when the world and everybody in it are drawn and
 * the effects are not yet. What the colours of the effects say has to be read best in that moment. How much says
 * {@link ScreenSigns}.
 * <p>
 * A shader reads the picture out of a copy and writes it back in grey. The game's own chain of such shaders would also wipe
 * out how far away everything is, and then every effect would be seen through walls and bodies.
 */
@Mod(value = EpicFightSorcery.MOD_ID, dist = Dist.CLIENT)
public final class FadingColors {

    private static final float HARDLY = 0.01F;

    @Nullable private static ShaderInstance shader;
    /** The copy; as large as the picture. */
    @Nullable private static RenderTarget copy;

    public FadingColors(IEventBus modBus) {
        modBus.addListener(FadingColors::onRegisterShaders);
        NeoForge.EVENT_BUS.addListener(FadingColors::onRenderLevel);
    }

    private static void onRegisterShaders(RegisterShadersEvent event) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, "fading_colors"), DefaultVertexFormat.POSITION_TEX), loaded -> shader = loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("The shader fading_colors is missing or broken", exception);
        }
    }

    private static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRIPWIRE_BLOCKS || shader == null) {
            return;
        }
        float grey = ScreenSigns.lostColors();
        if (grey > HARDLY) {
            fade(shader, Minecraft.getInstance().getMainRenderTarget(), grey);
        }
    }

    private static void fade(ShaderInstance shader, RenderTarget picture, float grey) {
        if (copy == null) {
            copy = new TextureTarget(picture.width, picture.height, false, Minecraft.ON_OSX);
        } else if (copy.width != picture.width || copy.height != picture.height) {
            copy.resize(picture.width, picture.height, Minecraft.ON_OSX);
        }
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, picture.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copy.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, picture.width, picture.height, 0, 0, copy.width, copy.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        picture.bindWrite(false);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, copy.getColorTextureId());
        shader.safeGetUniform("Grey").set(grey);
        BufferBuilder corners = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        corners.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
        corners.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F);
        corners.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
        corners.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(corners.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
