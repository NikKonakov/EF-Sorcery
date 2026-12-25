package com.sorcery.epicfightsorcery.client.hud;

import com.sorcery.epicfightsorcery.client.EmptySlotClient;
import com.sorcery.epicfightsorcery.client.ui.HudBox;
import com.sorcery.epicfightsorcery.client.ui.UiBuilder;
import com.sorcery.epicfightsorcery.client.ui.UiPlace;
import com.sorcery.epicfightsorcery.client.ui.UiSize;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import yesman.epicfight.api.utils.math.Vec2i;
import yesman.epicfight.config.ClientConfig;

/**
 * Draws the empty slot ({@code hotbar/EmptySlot}) beside the hotbar, for whoever has one.
 * {@link EmptySlotPlace} works out where, {@link EmptySlotPicture} is the drawing. It is an element
 * of the interface like the bars, so a player whose hotbar looks different can move it with F7.
 */
public final class EmptySlotCell {
    private EmptySlotCell() {}

    /** Epic Fight's stamina bar, and how far below its set place it is drawn while it is seen ({@code BattleModeGui}). */
    private static final int STAMINA_WIDTH = 118;
    private static final int STAMINA_HEIGHT = 4;
    private static final int STAMINA_LOWER = 4;

    /** Called once, from {@link EmptySlotClient}. */
    public static void register() {
        UiBuilder.element("empty_slot")
            .name("ui.epicfight_sorcery.empty_slot")
            .about("ui.epicfight_sorcery.empty_slot.about")
            .size(EmptySlotPlace.WIDTH, EmptySlotPlace.HEIGHT)
            .place(EmptySlotCell::usualPlace)
            .shownWhen(EmptySlotClient::isThere)
            .above(VanillaGuiLayers.HOTBAR)
            .draw(EmptySlotCell::draw)
            .register();
    }

    private static UiPlace.Corner usualPlace(UiSize screen, UiSize element) {
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        boolean rightHanded = player == null || player.getMainArm() == HumanoidArm.RIGHT;
        boolean offhand = !rightHanded && !player.getOffhandItem().isEmpty();
        boolean indicator = rightHanded && minecraft.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR;
        Vec2i stamina = ClientConfig.getStaminaPosition();
        return EmptySlotPlace.on(screen, element, offhand, indicator,
            new HudBox(stamina.x, stamina.y + STAMINA_LOWER, STAMINA_WIDTH, STAMINA_HEIGHT));
    }

    private static void draw(GuiGraphics graphics, UiSize size) {
        PixelGrid picture = EmptySlotPicture.of(EmptySlotClient.isChosen());
        // drawManaged sends all the small rectangles to the graphics card at once.
        graphics.drawManaged(() -> picture.draw(graphics::fill, 0, 0));
    }
}
