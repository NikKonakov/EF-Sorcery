package com.sorcery.epicfightsorcery.client.feat;

import com.sorcery.epicfightsorcery.client.book.BookIcon;
import com.sorcery.epicfightsorcery.feat.Feat;
import com.sorcery.epicfightsorcery.fist.StyleLadder;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * The toast for a feat: the small panel that slides in at the top right, like the one for a
 * vanilla advancement (roadmap step 2.3). It shows the book's icon, "Trial passed" and the
 * feat's name for five seconds.
 * <p>
 * A toast is an object Minecraft asks to draw itself every frame until it answers HIDE.
 */
public final class FeatToast implements Toast {

    /** The panel behind vanilla's advancement toasts. It belongs to the game, so it follows resource packs. */
    private static final ResourceLocation BACKGROUND_SPRITE = ResourceLocation.withDefaultNamespace("toast/advancement");

    /**
     * Stand-in sound: vanilla's "challenge complete". The mod has no sound of its own for a feat
     * yet; sounds are the presentation side's work (docs/agent-coordination.md). Swap it here.
     */
    private static final SoundEvent STAND_IN_SOUND = SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;

    /** How long the toast stays, in milliseconds, before the player's accessibility setting scales it. */
    private static final double SHOW_MILLIS = 5000.0;

    private static final Component TITLE = Component.translatable("toast.epicfight_sorcery.feat");
    private static final Component STEP_TITLE = Component.translatable("toast.epicfight_sorcery.style_step");
    private static final int TITLE_COLOR = 0xFFFFFF00;
    private static final int NAME_COLOR = 0xFFFFFFFF;

    private final Component title;
    private final Component name;
    private boolean playedSound;

    private FeatToast(Component title, Component name) {
        this.title = title;
        this.name = name;
    }

    /**
     * Queues a toast for the feat with this id. Minecraft shows queued toasts one below the other. For a step of the style it
     * names the step, as the title on the screen and the chat do, and not the trial that opened it.
     */
    public static void show(ResourceLocation feat) {
        FeatToast toast = StyleLadder.stepOf(feat).map(step -> new FeatToast(STEP_TITLE, Component.translatable(StyleLadder.nameKey(step))))
            .orElseGet(() -> new FeatToast(TITLE, Component.translatable(Feat.nameKey(feat))));
        Minecraft.getInstance().getToasts().addToast(toast);
    }

    @Override
    public Toast.Visibility render(GuiGraphics graphics, ToastComponent toasts, long timeSinceLastVisible) {
        graphics.blitSprite(BACKGROUND_SPRITE, 0, 0, width(), height());
        BookIcon.draw(graphics, 8, 8);

        Font font = toasts.getMinecraft().font;
        graphics.drawString(font, title, 30, 7, TITLE_COLOR, false);
        graphics.drawString(font, name, 30, 18, NAME_COLOR, false);

        if (!playedSound && timeSinceLastVisible > 0L) {
            playedSound = true;
            // forUI plays a sound at full volume with no position in the world.
            toasts.getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(STAND_IN_SOUND, 1.0F, 1.0F));
        }

        boolean timeIsUp = timeSinceLastVisible >= SHOW_MILLIS * toasts.getNotificationDisplayTimeMultiplier();
        return timeIsUp ? Toast.Visibility.HIDE : Toast.Visibility.SHOW;
    }
}
