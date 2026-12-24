package com.sorcery.epicfightsorcery.client;

import java.io.IOException;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * A picture of the mod without its colors. It is worked out when the picture is loaded, so there is
 * no second file that could fall behind the first, and a resource pack's version turns gray too:
 * Minecraft loads every registered texture again after a change of packs.
 */
final class GrayTexture extends SimpleTexture {

    /** @param colored the file to read */
    GrayTexture(ResourceLocation colored) {
        super(colored);
    }

    @Override
    protected TextureImage getTextureImage(ResourceManager files) {
        TextureImage picture = super.getTextureImage(files);
        try {
            picture.getImage().applyToAllPixels(GrayTexture::gray);
        } catch (IOException missing) {
            // The picture carries this error itself, and the caller reports it as for any other texture.
        }
        return picture;
    }

    /** The same lightness without the color, for the eye: green counts most, blue least. Red is the lowest byte here. */
    static int gray(int abgr) {
        int red = abgr & 255;
        int green = abgr >> 8 & 255;
        int blue = abgr >> 16 & 255;
        int light = Math.round(0.299F * red + 0.587F * green + 0.114F * blue);
        return abgr & 0xFF000000 | light << 16 | light << 8 | light;
    }
}
