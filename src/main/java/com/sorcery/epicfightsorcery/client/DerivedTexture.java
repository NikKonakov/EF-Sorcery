package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.function.UnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A picture worked out from one of the mod's files: its gray copy, its shadow. It is worked out when
 * the file is loaded, so there is no second file that could fall behind the first, and a resource
 * pack's version is followed too: Minecraft loads every registered texture again after a change of
 * packs.
 */
final class DerivedTexture extends SimpleTexture {
    private final UnaryOperator<NativeImage> work;

    private DerivedTexture(ResourceLocation file, UnaryOperator<NativeImage> work) {
        super(file);
        this.work = work;
    }

    /**
     * The derived picture of this file, made the first time it is asked for.
     *
     * @param name what is made of the file; one name always means the same work
     * @param work gives the file's own picture back, changed, or a new one
     */
    static ResourceLocation of(ResourceLocation file, String name, UnaryOperator<NativeImage> work) {
        TextureManager textures = Minecraft.getInstance().getTextureManager();
        ResourceLocation derived = file.withSuffix("/" + name);
        if (textures.getTexture(derived, null) == null) {
            textures.register(derived, new DerivedTexture(file, work));
        }
        return derived;
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager files) {
        TextureImage loaded = super.getTextureImage(files);
        try {
            NativeImage picture = loaded.getImage();
            NativeImage derived = work.apply(picture);
            if (derived == picture) {
                return loaded;
            }
            picture.close();
            return new TextureImage(loaded.getTextureMetadata(), derived);
        } catch (IOException missing) {
            // The picture carries this error itself, and the caller reports it as for any other texture.
            return loaded;
        }
    }
}
