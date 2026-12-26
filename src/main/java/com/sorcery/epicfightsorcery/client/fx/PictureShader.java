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
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Lets a shader change the whole picture of the world in the middle of drawing it. The shader reads the picture out of a copy and
 * writes it back.
 * <p>
 * The game's own chain of such shaders would also wipe out how far away everything is, and then every effect that is drawn later
 * would be seen through walls and bodies.
 */
final class PictureShader {
    private PictureShader() {}

    /** The copy, as large as the picture: its colours, and how far away everything is. */
    @Nullable private static RenderTarget copy;

    /** @param name of its files in {@code shaders/core} */
    static void register(RegisterShadersEvent event, String name, Consumer<ShaderInstance> loaded) {
        try {
            event.registerShader(new ShaderInstance(event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(EpicFightSorcery.MOD_ID, name), DefaultVertexFormat.POSITION_TEX), loaded);
        } catch (IOException exception) {
            throw new IllegalStateException("The shader " + name + " is missing or broken", exception);
        }
    }

    /**
     * Changes what is drawn so far. The shader has its own numbers already; {@code Sampler0} are the colours.
     *
     * @param asksHowFar it reads the distances too, as {@code Sampler1}
     */
    static void change(ShaderInstance shader, boolean asksHowFar) {
        RenderTarget picture = Minecraft.getInstance().getMainRenderTarget();
        RenderTarget copied = copyOf(picture);
        GlStateManager._glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, picture.frameBufferId);
        GlStateManager._glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, copied.frameBufferId);
        GlStateManager._glBlitFrameBuffer(0, 0, picture.width, picture.height, 0, 0, copied.width, copied.height, GL11.GL_COLOR_BUFFER_BIT, GL11.GL_NEAREST);
        if (asksHowFar) {
            copied.copyDepthFrom(picture);
            RenderSystem.setShaderTexture(1, copied.getDepthTextureId());
        }
        picture.bindWrite(false);

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableBlend();
        RenderSystem.setShader(() -> shader);
        RenderSystem.setShaderTexture(0, copied.getColorTextureId());
        BufferBuilder corners = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        corners.addVertex(-1.0F, -1.0F, 0.0F).setUv(0.0F, 0.0F);
        corners.addVertex(1.0F, -1.0F, 0.0F).setUv(1.0F, 0.0F);
        corners.addVertex(1.0F, 1.0F, 0.0F).setUv(1.0F, 1.0F);
        corners.addVertex(-1.0F, 1.0F, 0.0F).setUv(0.0F, 1.0F);
        BufferUploader.drawWithShader(corners.buildOrThrow());
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }

    private static RenderTarget copyOf(RenderTarget picture) {
        if (copy == null) {
            copy = new TextureTarget(picture.width, picture.height, true, Minecraft.ON_OSX);
        } else if (copy.width != picture.width || copy.height != picture.height) {
            copy.resize(picture.width, picture.height, Minecraft.ON_OSX);
        }
        // The distances can only be copied between two of the same kind, and another mod may have asked for the other one.
        if (picture.isStencilEnabled() && !copy.isStencilEnabled()) {
            copy.enableStencil();
        }
        return copy;
    }
}
