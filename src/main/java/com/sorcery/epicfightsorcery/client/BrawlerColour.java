package com.sorcery.epicfightsorcery.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.sorcery.epicfightsorcery.client.ui.ClientSwitch;
import com.sorcery.epicfightsorcery.core.data.FightingStyle;
import net.minecraft.resources.ResourceLocation;

/**
 * The Brawler is raspberry. He was red, and his blows were taken for a Black Flash, which is black and red.
 * <p>
 * While the author tries it, the pictures of the interface stay red in their files and are turned as they are loaded, so that one
 * switch shows both. Once it is decided the files themselves get the colour, and this class goes.
 */
public final class BrawlerColour {
    private BrawlerColour() {}

    /** Off for every player: to compare. */
    public static final ClientSwitch RED = ClientSwitch.offUntilAsked("redbrawler", "Red Brawler", "The Brawler as he was: his blows without Focus, his icons and his page in the book are red. Off, all of it is raspberry");

    /** A picture that belongs to this style: the Brawler's in his colour, any other as it is. */
    public static ResourceLocation of(ResourceLocation picture, FightingStyle style) {
        return turns(style) ? raspberry(picture) : picture;
    }

    /** Whether the pictures of this style are turned as they are loaded: the Brawler's, unless the switch asks for his red. */
    static boolean turns(FightingStyle style) {
        return style == FightingStyle.STEP_IN && !RED.isOn();
    }

    /** The icon of a special. Only the Brawler's have red in them, so nobody has to say whose it is. */
    public static ResourceLocation ofIcon(ResourceLocation icon) {
        return RED.isOn() ? icon : raspberry(icon);
    }

    /** The picture with its red turned, whatever the switch says. */
    public static ResourceLocation raspberry(ResourceLocation picture) {
        return DerivedTexture.of(picture, "raspberry", BrawlerColour::turned);
    }

    private static NativeImage turned(NativeImage picture) {
        picture.applyToAllPixels(IconLook::raspberry);
        return picture;
    }
}
